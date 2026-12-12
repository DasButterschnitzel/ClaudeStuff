-- =====================================================================
-- 006_storage_realtime.sql — Storage buckets + policies, Realtime.
-- Path conventions:
--   avatars/<user_id>/<file>            public read
--   covers/<user_id>/<file>             public read (profile/community/event/business covers)
--   post-media/<user_id>/<file>         signed URLs, readable by those who can see the post
--   chat-media/<conversation_id>/<file> signed URLs, conversation participants only
-- =====================================================================

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types) values
  ('avatars',    'avatars',    true,  5242880,  array['image/jpeg','image/png','image/webp']),
  ('covers',     'covers',     true,  8388608,  array['image/jpeg','image/png','image/webp']),
  ('post-media', 'post-media', false, 10485760, array['image/jpeg','image/png','image/webp','image/gif']),
  ('chat-media', 'chat-media', false, 10485760, array['image/jpeg','image/png','image/webp','image/gif'])
on conflict (id) do update set public = excluded.public, file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

do $$
declare r record;
begin
  for r in select policyname from pg_policies where schemaname = 'storage' and tablename = 'objects'
             and policyname like 'hodi_%' loop
    execute format('drop policy if exists %I on storage.objects', r.policyname);
  end loop;
end $$;

-- Public image buckets: anyone may read; users write only into their own folder.
-- Public buckets serve files by URL without any policy. The SELECT policy
-- only governs listing, so users may list their own folder but nobody can
-- enumerate everyone's avatars.
create policy hodi_public_read on storage.objects for select to authenticated
  using (bucket_id in ('avatars','covers') and (storage.foldername(name))[1] = auth.uid()::text);
create policy hodi_public_insert on storage.objects for insert to authenticated
  with check (bucket_id in ('avatars','covers') and (storage.foldername(name))[1] = auth.uid()::text);
create policy hodi_public_update on storage.objects for update to authenticated
  using (bucket_id in ('avatars','covers') and (storage.foldername(name))[1] = auth.uid()::text);
create policy hodi_public_delete on storage.objects for delete to authenticated
  using (bucket_id in ('avatars','covers') and (storage.foldername(name))[1] = auth.uid()::text);

-- Post media: an image is readable by whoever may see the post it is
-- attached to (post_media and posts RLS apply inside the subquery), plus
-- the uploader's own folder (needed between upload and publishing).
-- Written only into the author's folder.
create policy hodi_post_media_read on storage.objects for select to authenticated
  using (bucket_id = 'post-media'
         and ((storage.foldername(name))[1] = auth.uid()::text
              or exists (select 1 from public.post_media pm where pm.storage_path = objects.name)));
create policy hodi_post_media_insert on storage.objects for insert to authenticated
  with check (bucket_id = 'post-media' and (storage.foldername(name))[1] = auth.uid()::text);
create policy hodi_post_media_delete on storage.objects for delete to authenticated
  using (bucket_id = 'post-media' and (storage.foldername(name))[1] = auth.uid()::text);

-- Chat media: only participants of the conversation in the first path segment.
create or replace function private.chat_path_conversation(_name text)
returns uuid language plpgsql immutable as $$
begin
  return ((storage.foldername(_name))[1])::uuid;
exception when others then return null;
end $$;

-- Participants may open an image only while it is attached to a message that
-- has not been unsent or removed (F-29); the uploader can always open their own
-- file (needed between upload and sending, and to delete it).
create or replace function private.chat_media_attached(_name text)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.message_attachments a
                   join public.messages m on m.id = a.message_id
                  where a.storage_path = _name and m.deleted_at is null
                    and m.conversation_id = private.chat_path_conversation(_name));
$$;
create policy hodi_chat_media_read on storage.objects for select to authenticated
  using (bucket_id = 'chat-media'
         and (owner = auth.uid()
              or (private.is_conversation_participant(private.chat_path_conversation(name), auth.uid())
                  and private.chat_media_attached(name))));
create policy hodi_chat_media_insert on storage.objects for insert to authenticated
  with check (bucket_id = 'chat-media'
              and private.is_conversation_participant(private.chat_path_conversation(name), auth.uid(), false));
create policy hodi_chat_media_delete on storage.objects for delete to authenticated
  using (bucket_id = 'chat-media' and owner = auth.uid());
-- Staff may view a chat image only when a participant reported the message
-- it belongs to (the path is recorded in the report snapshot).
create policy hodi_chat_media_reported on storage.objects for select to authenticated
  using (bucket_id = 'chat-media' and private.is_staff(auth.uid())
         and exists (select 1 from public.reports r
                      where r.target_type = 'message'
                        and r.snapshot -> 'attachments' ? storage.objects.name));

-- ---------- Realtime -------------------------------------------------
-- postgres_changes respect RLS, so subscribers only receive rows they may read.
do $$
begin
  alter publication supabase_realtime drop table public.conversation_participants;
exception when others then null;
end $$;
do $$
declare t text;
begin
  -- conversation_participants is deliberately NOT published (column
  -- privileges hide last_read_at; clients refetch get_inbox on new messages).
  foreach t in array array['messages','notifications','comments','event_attendees'] loop
    begin
      execute format('alter publication supabase_realtime add table public.%I', t);
    exception when duplicate_object then null;
    end;
  end loop;
end $$;
alter table public.messages replica identity full;
alter table public.notifications replica identity full;

-- ---------------------------------------------------------------------
-- Realtime Authorization for broadcast/presence (typing indicators, F-11).
-- Clients join  supabase.channel(`conversation:${id}`, { config: { private: true } })
-- and only ACTIVE participants of that conversation may receive or send on it.
-- (Message rows themselves arrive via postgres_changes, which applies table RLS.)
-- Skipped where the Realtime schema is absent.
-- ---------------------------------------------------------------------
create or replace function private.topic_conversation(_topic text)
returns uuid language plpgsql immutable as $$
begin
  if _topic like 'conversation:%' then
    return substr(_topic, 14)::uuid;
  end if;
  return null;
exception when others then
  return null;
end $$;
revoke all on function private.topic_conversation(text) from public;
grant execute on function private.topic_conversation(text) to authenticated, service_role;

do $rt$
begin
  if to_regclass('realtime.messages') is null or to_regprocedure('realtime.topic()') is null then
    raise notice 'realtime.messages / realtime.topic() not present: Realtime authorization policies skipped';
    return;
  end if;
  execute 'drop policy if exists hodi_conversation_channel_read on realtime.messages';
  execute 'drop policy if exists hodi_conversation_channel_write on realtime.messages';
  execute $p$create policy hodi_conversation_channel_read on realtime.messages
             for select to authenticated
             using (realtime.messages.extension in ('broadcast', 'presence')
                    and private.is_conversation_participant(private.topic_conversation(realtime.topic()), auth.uid(), false))$p$;
  execute $p$create policy hodi_conversation_channel_write on realtime.messages
             for insert to authenticated
             with check (realtime.messages.extension in ('broadcast', 'presence')
                         and private.is_conversation_participant(private.topic_conversation(realtime.topic()), auth.uid(), false))$p$;
end $rt$;
