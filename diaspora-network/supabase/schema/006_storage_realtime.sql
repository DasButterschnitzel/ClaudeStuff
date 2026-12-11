-- =====================================================================
-- 006_storage_realtime.sql — Storage buckets + policies, Realtime.
-- Path conventions:
--   avatars/<user_id>/<file>            public read
--   covers/<user_id>/<file>             public read (profile/community/event/business covers)
--   post-media/<user_id>/<file>         signed URLs, any signed-in user may read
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
create policy hodi_public_read on storage.objects for select to anon, authenticated
  using (bucket_id in ('avatars','covers'));
create policy hodi_public_insert on storage.objects for insert to authenticated
  with check (bucket_id in ('avatars','covers') and (storage.foldername(name))[1] = auth.uid()::text);
create policy hodi_public_update on storage.objects for update to authenticated
  using (bucket_id in ('avatars','covers') and (storage.foldername(name))[1] = auth.uid()::text);
create policy hodi_public_delete on storage.objects for delete to authenticated
  using (bucket_id in ('avatars','covers') and (storage.foldername(name))[1] = auth.uid()::text);

-- Post media: readable by signed-in users (unguessable paths, signed URLs);
-- written only into the author's folder.
create policy hodi_post_media_read on storage.objects for select to authenticated
  using (bucket_id = 'post-media');
create policy hodi_post_media_insert on storage.objects for insert to authenticated
  with check (bucket_id = 'post-media' and (storage.foldername(name))[1] = auth.uid()::text);
create policy hodi_post_media_delete on storage.objects for delete to authenticated
  using (bucket_id = 'post-media' and (storage.foldername(name))[1] = auth.uid()::text);

-- Chat media: only participants of the conversation in the first path segment.
create or replace function public.chat_path_conversation(_name text)
returns uuid language plpgsql immutable as $$
begin
  return ((storage.foldername(_name))[1])::uuid;
exception when others then return null;
end $$;

create policy hodi_chat_media_read on storage.objects for select to authenticated
  using (bucket_id = 'chat-media'
         and public.is_conversation_participant(public.chat_path_conversation(name), auth.uid()));
create policy hodi_chat_media_insert on storage.objects for insert to authenticated
  with check (bucket_id = 'chat-media'
              and public.is_conversation_participant(public.chat_path_conversation(name), auth.uid(), false));
create policy hodi_chat_media_delete on storage.objects for delete to authenticated
  using (bucket_id = 'chat-media' and owner = auth.uid());

-- ---------- Realtime -------------------------------------------------
-- postgres_changes respect RLS, so subscribers only receive rows they may read.
do $$
declare t text;
begin
  foreach t in array array['messages','conversation_participants','notifications','comments','event_attendees'] loop
    begin
      execute format('alter publication supabase_realtime add table public.%I', t);
    exception when duplicate_object then null;
    end;
  end loop;
end $$;
alter table public.messages replica identity full;
alter table public.conversation_participants replica identity full;
alter table public.notifications replica identity full;
