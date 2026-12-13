-- =====================================================================
-- 004_rls.sql — Row Level Security. Default deny: RLS is enabled on every
-- table; only the policies below grant access. Writes that need more than
-- "is it mine?" go through triggers (003) or RPCs (005).
-- =====================================================================

do $$
declare t text;
begin
  foreach t in array array[
    'cities','profiles','user_settings','profile_heritage','user_roles','account_restrictions',
    'follows','blocks','communities','community_members','community_invites',
    'posts','post_media','comments','reactions','saved_posts',
    'conversations','conversation_participants','messages','message_attachments',
    'events','event_attendees','event_invites','event_comments','businesses',
    'notifications','push_tokens','reports','moderation_actions','appeals','blocked_domains',
    'audit_logs','consent_records','feature_flags','announcements','feedback','rate_limit_events'] loop
    execute format('alter table public.%I enable row level security', t);
  end loop;
end $$;

-- Drop all existing policies in public schema for idempotent re-runs
do $$
declare r record;
begin
  for r in select schemaname, tablename, policyname from pg_policies where schemaname = 'public' loop
    execute format('drop policy if exists %I on %I.%I', r.policyname, r.schemaname, r.tablename);
  end loop;
end $$;

-- ---------- cities (public reference data) --------------------------
create policy cities_read on public.cities for select to anon, authenticated using (true);
create policy cities_admin_write on public.cities for all to authenticated
  using (private.is_admin(auth.uid())) with check (private.is_admin(auth.uid()));

-- ---------- profiles -------------------------------------------------
create policy profiles_read_members on public.profiles for select to authenticated
  using (id = auth.uid() or private.is_staff(auth.uid()) or not private.is_blocked_between(auth.uid(), id));
create policy profiles_read_public on public.profiles for select to anon
  using (profile_visibility = 'public');
create policy profiles_update_own on public.profiles for update to authenticated
  using (id = auth.uid() or private.is_admin(auth.uid()))
  with check (id = auth.uid() or private.is_admin(auth.uid()));
-- inserts happen only via handle_new_user(); deletes via auth.users cascade

-- ---------- user_settings (owner only) --------------------------------
create policy settings_own_read on public.user_settings for select to authenticated using (user_id = auth.uid());
create policy settings_own_update on public.user_settings for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- ---------- profile_heritage (special-category, consent-gated) -------
create policy heritage_read on public.profile_heritage for select to authenticated
  using (user_id = auth.uid()
         or (visibility in ('members','public') and not private.is_blocked_between(auth.uid(), user_id)));
create policy heritage_insert on public.profile_heritage for insert to authenticated with check (user_id = auth.uid());
create policy heritage_update on public.profile_heritage for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy heritage_delete on public.profile_heritage for delete to authenticated using (user_id = auth.uid());

-- ---------- roles & restrictions (read own; writes via RPC) ----------
create policy roles_read on public.user_roles for select to authenticated
  using (user_id = auth.uid() or private.is_admin(auth.uid()));
create policy restrictions_read on public.account_restrictions for select to authenticated
  using (user_id = auth.uid() or private.is_staff(auth.uid()));

-- ---------- follows / blocks ----------------------------------------
create policy follows_read on public.follows for select to authenticated using (true);
create policy follows_insert on public.follows for insert to authenticated
  with check (follower_id = auth.uid() and private.can_post(auth.uid()));
create policy follows_delete on public.follows for delete to authenticated
  using (follower_id = auth.uid() or followee_id = auth.uid());

create policy blocks_read on public.blocks for select to authenticated using (blocker_id = auth.uid());
create policy blocks_insert on public.blocks for insert to authenticated with check (blocker_id = auth.uid());
create policy blocks_delete on public.blocks for delete to authenticated using (blocker_id = auth.uid());

-- ---------- communities ----------------------------------------------
create policy communities_read on public.communities for select to authenticated
  using ((removed_at is null and (visibility in ('public','private') or private.has_any_membership(id, auth.uid())))
         or private.is_staff(auth.uid()));
create policy communities_read_anon on public.communities for select to anon
  using (removed_at is null and visibility = 'public');
create policy communities_insert on public.communities for insert to authenticated
  with check (auth.uid() is not null);
create policy communities_update on public.communities for update to authenticated
  using (private.can_admin_community(id, auth.uid())) with check (private.can_admin_community(id, auth.uid()));
create policy communities_delete on public.communities for delete to authenticated
  using (private.community_role_of(id, auth.uid()) = 'owner' or private.is_admin(auth.uid()));

create policy members_read on public.community_members for select to authenticated
  using (user_id = auth.uid()
         or (status = 'active' and not is_hidden and private.can_view_community_content(community_id, auth.uid()))
         or private.can_moderate_community(community_id, auth.uid()));
create policy members_join on public.community_members for insert to authenticated
  with check (user_id = auth.uid());
create policy members_leave on public.community_members for delete to authenticated
  using (user_id = auth.uid() and status <> 'banned' and role <> 'owner');

create policy invites_read on public.community_invites for select to authenticated
  using (private.can_moderate_community(community_id, auth.uid()));
create policy invites_insert on public.community_invites for insert to authenticated
  with check (created_by = auth.uid() and private.can_moderate_community(community_id, auth.uid()));
create policy invites_delete on public.community_invites for delete to authenticated
  using (private.can_moderate_community(community_id, auth.uid()));

-- ---------- posts & co -----------------------------------------------
create policy posts_read on public.posts for select to authenticated
  using (
    author_id = auth.uid()
    or private.is_staff(auth.uid())
    or (removed_at is null
        and not private.is_blocked_between(auth.uid(), author_id)
        and ( (visibility = 'public')
           or (visibility = 'followers' and private.is_following(auth.uid(), author_id))
           or (visibility = 'community' and private.can_view_community_content(community_id, auth.uid())) ))
  );
create policy posts_insert on public.posts for insert to authenticated
  with check (author_id = auth.uid()
              and (community_id is null or private.is_community_member(community_id, auth.uid())));
create policy posts_update on public.posts for update to authenticated
  using (author_id = auth.uid() or private.is_staff(auth.uid())
         or (community_id is not null and private.can_moderate_community(community_id, auth.uid())))
  with check (true);
create policy posts_delete on public.posts for delete to authenticated
  using (author_id = auth.uid() or private.is_staff(auth.uid())
         or (community_id is not null and private.can_moderate_community(community_id, auth.uid())));

create policy post_media_read on public.post_media for select to authenticated
  using (exists (select 1 from public.posts p where p.id = post_id));   -- inherits posts RLS
create policy post_media_insert on public.post_media for insert to authenticated
  with check (exists (select 1 from public.posts p where p.id = post_id and p.author_id = auth.uid())
              and storage_path like auth.uid()::text || '/%');
create policy post_media_delete on public.post_media for delete to authenticated
  using (exists (select 1 from public.posts p where p.id = post_id and p.author_id = auth.uid()));

create policy comments_read on public.comments for select to authenticated
  using (exists (select 1 from public.posts p where p.id = post_id)
         and (author_id = auth.uid() or private.is_staff(auth.uid())
              or (removed_at is null and not private.is_blocked_between(auth.uid(), author_id))));
create policy comments_insert on public.comments for insert to authenticated
  with check (author_id = auth.uid() and exists (select 1 from public.posts p where p.id = post_id));
create policy comments_update on public.comments for update to authenticated
  using (author_id = auth.uid() or private.is_staff(auth.uid())) with check (true);
create policy comments_delete on public.comments for delete to authenticated
  using (author_id = auth.uid() or private.is_staff(auth.uid())
         or exists (select 1 from public.posts p where p.id = post_id
                    and (p.author_id = auth.uid()
                         or (p.community_id is not null and private.can_moderate_community(p.community_id, auth.uid())))));

create policy reactions_read on public.reactions for select to authenticated
  using (exists (select 1 from public.posts p where p.id = post_id));
create policy reactions_insert on public.reactions for insert to authenticated
  with check (user_id = auth.uid() and exists (select 1 from public.posts p where p.id = post_id));
create policy reactions_update on public.reactions for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy reactions_delete on public.reactions for delete to authenticated using (user_id = auth.uid());

create policy saved_read on public.saved_posts for select to authenticated using (user_id = auth.uid());
create policy saved_insert on public.saved_posts for insert to authenticated
  with check (user_id = auth.uid() and exists (select 1 from public.posts p where p.id = post_id));
create policy saved_delete on public.saved_posts for delete to authenticated using (user_id = auth.uid());

-- ---------- messaging (participants only; staff have NO read access) -
create policy conversations_read on public.conversations for select to authenticated
  using (private.is_conversation_participant(id, auth.uid()));

create policy participants_read on public.conversation_participants for select to authenticated
  using (private.is_conversation_participant(conversation_id, auth.uid())
         and private.can_see_participant(conversation_id, user_id, auth.uid()));
create policy participants_update_own on public.conversation_participants for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

create policy messages_read on public.messages for select to authenticated
  using (private.is_conversation_participant(conversation_id, auth.uid()));
create policy messages_insert on public.messages for insert to authenticated
  with check (sender_id = auth.uid() and private.is_conversation_participant(conversation_id, auth.uid(), false));
create policy messages_update_own on public.messages for update to authenticated
  using (sender_id = auth.uid()) with check (sender_id = auth.uid());

create policy attachments_read on public.message_attachments for select to authenticated
  using (exists (select 1 from public.messages m where m.id = message_id));   -- inherits messages RLS
-- Only your own upload, in the conversation's folder, on your own message that
-- is still there (otherwise an unsent or removed image could be re-attached, F-29).
create policy attachments_insert on public.message_attachments for insert to authenticated
  with check (exists (select 1 from public.messages m
                      where m.id = message_id and m.sender_id = auth.uid() and m.deleted_at is null
                        and storage_path like m.conversation_id::text || '/%')
              and exists (select 1 from storage.objects o
                           where o.bucket_id = 'chat-media' and o.name = storage_path and o.owner = auth.uid()));

-- ---------- events ----------------------------------------------------
create policy events_read on public.events for select to authenticated
  using (
    organizer_id = auth.uid()
    or private.is_staff(auth.uid())
    or (removed_at is null
        and not private.is_blocked_between(auth.uid(), organizer_id)
        and ( visibility = 'public'
           or (visibility = 'community' and private.is_community_member(community_id, auth.uid()))
           or (visibility = 'private' and (exists (select 1 from public.event_invites i
                                                    where i.event_id = events.id and i.user_id = auth.uid())
                                           or private.is_event_attendee(events.id, auth.uid())
                                           or (community_id is not null and private.can_moderate_community(community_id, auth.uid()))))))
  );
create policy events_read_anon on public.events for select to anon
  using (removed_at is null and visibility = 'public');
create policy events_insert on public.events for insert to authenticated
  with check (organizer_id = auth.uid());
create policy events_update on public.events for update to authenticated
  using (private.is_event_manager(id, auth.uid())) with check (true);
create policy events_delete on public.events for delete to authenticated
  using (organizer_id = auth.uid() or private.is_admin(auth.uid()));

create policy attendees_read on public.event_attendees for select to authenticated
  using (private.can_view_attendee(event_id, user_id, auth.uid()));
create policy attendees_insert on public.event_attendees for insert to authenticated
  with check (user_id = auth.uid() and exists (select 1 from public.events e where e.id = event_id));
create policy attendees_update on public.event_attendees for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy attendees_delete on public.event_attendees for delete to authenticated
  using (user_id = auth.uid() or private.is_event_manager(event_id, auth.uid()));

create policy invites_ev_read on public.event_invites for select to authenticated
  using (user_id = auth.uid() or private.is_event_manager(event_id, auth.uid()));
create policy invites_ev_insert on public.event_invites for insert to authenticated
  with check (invited_by = auth.uid() and private.is_event_manager(event_id, auth.uid())
              and not private.is_blocked_between(auth.uid(), user_id));
create policy invites_ev_delete on public.event_invites for delete to authenticated
  using (user_id = auth.uid() or private.is_event_manager(event_id, auth.uid()));

create policy ev_comments_read on public.event_comments for select to authenticated
  using (exists (select 1 from public.events e where e.id = event_id)
         and (author_id = auth.uid() or private.is_staff(auth.uid())
              or (removed_at is null and not private.is_blocked_between(auth.uid(), author_id))));
create policy ev_comments_insert on public.event_comments for insert to authenticated
  with check (author_id = auth.uid() and exists (select 1 from public.events e where e.id = event_id));
create policy ev_comments_delete on public.event_comments for delete to authenticated
  using (author_id = auth.uid() or private.is_event_manager(event_id, auth.uid()));

-- ---------- businesses -------------------------------------------------
create policy businesses_read on public.businesses for select to authenticated
  using (status = 'approved' or submitted_by = auth.uid() or owner_id = auth.uid() or private.is_staff(auth.uid()));
create policy businesses_read_anon on public.businesses for select to anon using (status = 'approved');
create policy businesses_insert on public.businesses for insert to authenticated
  with check (auth.uid() is not null);
create policy businesses_update on public.businesses for update to authenticated
  using (owner_id = auth.uid() or private.is_staff(auth.uid())) with check (true);
create policy businesses_delete on public.businesses for delete to authenticated
  using (owner_id = auth.uid() or private.is_admin(auth.uid()));

-- ---------- notifications & push --------------------------------------
create policy notifications_read on public.notifications for select to authenticated using (user_id = auth.uid());
create policy notifications_update on public.notifications for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy notifications_delete on public.notifications for delete to authenticated using (user_id = auth.uid());

create policy push_read on public.push_tokens for select to authenticated using (user_id = auth.uid());
create policy push_insert on public.push_tokens for insert to authenticated with check (user_id = auth.uid());
create policy push_update on public.push_tokens for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy push_delete on public.push_tokens for delete to authenticated using (user_id = auth.uid());

-- ---------- trust & safety ---------------------------------------------
create policy reports_read on public.reports for select to authenticated
  using (reporter_id = auth.uid() or private.is_staff(auth.uid()));
create policy reports_insert on public.reports for insert to authenticated with check (reporter_id = auth.uid());
create policy reports_update on public.reports for update to authenticated
  using (private.is_staff(auth.uid())) with check (private.is_staff(auth.uid()));

create policy modactions_read on public.moderation_actions for select to authenticated
  using (target_user_id = auth.uid() or private.is_staff(auth.uid())
         or exists (select 1 from public.reports r where r.id = report_id and r.reporter_id = auth.uid()));

create policy appeals_read on public.appeals for select to authenticated
  using (user_id = auth.uid() or private.is_staff(auth.uid()));
create policy appeals_insert on public.appeals for insert to authenticated with check (user_id = auth.uid());
create policy appeals_update on public.appeals for update to authenticated
  using (private.is_staff(auth.uid())) with check (private.is_staff(auth.uid()));

create policy blocked_domains_read on public.blocked_domains for select to authenticated using (private.is_staff(auth.uid()));
create policy blocked_domains_write on public.blocked_domains for all to authenticated
  using (private.is_admin(auth.uid())) with check (private.is_admin(auth.uid()));

create policy audit_read on public.audit_logs for select to authenticated using (private.is_admin(auth.uid()));

-- ---------- consent, flags, announcements, feedback -------------------
create policy consent_read on public.consent_records for select to authenticated using (user_id = auth.uid());
create policy consent_insert on public.consent_records for insert to authenticated with check (user_id = auth.uid());

create policy flags_read on public.feature_flags for select to anon, authenticated using (true);
create policy flags_write on public.feature_flags for all to authenticated
  using (private.is_admin(auth.uid())) with check (private.is_admin(auth.uid()));

create policy announcements_read on public.announcements for select to authenticated
  using ((is_active and starts_at <= now() and (ends_at is null or ends_at > now())) or private.is_admin(auth.uid()));
create policy announcements_write on public.announcements for all to authenticated
  using (private.is_admin(auth.uid())) with check (private.is_admin(auth.uid()));

create policy feedback_read on public.feedback for select to authenticated
  using (user_id = auth.uid() or private.is_admin(auth.uid()));
create policy feedback_insert on public.feedback for insert to authenticated with check (user_id = auth.uid());
create policy feedback_update on public.feedback for update to authenticated
  using (private.is_admin(auth.uid())) with check (private.is_admin(auth.uid()));

-- rate_limit_events: no policies => no client access at all.

-- Column privileges: other participants must not learn my last_read_at or
-- muted_until (read receipts are only exposed reciprocally through
-- get_read_receipts(); my own values come from get_inbox()).
revoke select on public.conversation_participants from anon, authenticated;
grant select (conversation_id, user_id, role, status, joined_at) on public.conversation_participants to authenticated;

-- events.online_url (the meeting link of online and hybrid events) is only for
-- the organiser, event managers, staff and people going or interested; they
-- read it with get_event_online_url(). All other columns stay readable under
-- the events RLS policies. Clients must therefore name their columns
-- (`select *` on events is refused with 42501).
revoke select on public.events from anon, authenticated;
grant select (id, title, description, cover_url, category, starts_at, ends_at, timezone, mode,
              venue_name, address, city_id, lat, lng, ticket_url, price_info, capacity,
              community_id, organizer_id, visibility, attendee_visibility, status,
              going_count, interested_count, is_featured, is_demo, removed_at, created_at, updated_at)
  on public.events to anon, authenticated;
