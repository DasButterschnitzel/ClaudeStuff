-- =====================================================================
-- 005_rpc.sql — server-side API (Postgres functions exposed via
-- supabase.rpc()). Each SECURITY DEFINER function authorises the caller
-- explicitly before doing anything.
-- =====================================================================

create or replace function private._require_auth()
returns uuid language plpgsql stable as $$
begin
  if auth.uid() is null then raise exception 'UNAUTHENTICATED' using errcode = 'P0001'; end if;
  return auth.uid();
end $$;

create or replace function private._require_staff()
returns uuid language plpgsql stable security definer set search_path = public as $$
begin
  if not private.is_staff(auth.uid()) then raise exception 'FORBIDDEN: staff only' using errcode = 'P0001'; end if;
  return auth.uid();
end $$;

-- ---------------------------------------------------------------------
-- Communities
-- ---------------------------------------------------------------------
create or replace function public.join_community_with_invite(p_code text)
returns uuid language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_auth(); inv record;
begin
  select * into inv from public.community_invites where code = p_code;
  if not found or (inv.expires_at is not null and inv.expires_at < now())
     or (inv.max_uses is not null and inv.uses >= inv.max_uses) then
    raise exception 'INVALID_INVITE: this invite link is invalid or has expired' using errcode = 'P0001';
  end if;
  if exists (select 1 from public.community_members where community_id = inv.community_id and user_id = me and status = 'banned') then
    raise exception 'FORBIDDEN: you cannot join this community' using errcode = 'P0001';
  end if;
  if not private.can_post(me) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot join communities right now' using errcode = 'P0001';
  end if;
  perform private.enforce_rate_limit(me, 'join_community', 30, interval '1 hour');
  perform set_config('app.internal', 'on', true);
  insert into public.community_members (community_id, user_id, role, status)
  values (inv.community_id, me, 'member', 'active')
  on conflict (community_id, user_id) do update set status = 'active'
    where public.community_members.status = 'pending';
  update public.community_invites set uses = uses + 1 where id = inv.id;
  perform set_config('app.internal', '', true);
  return inv.community_id;
end $$;

-- p_action: approve | reject | remove | ban | unban | make_member | make_moderator | make_admin | transfer_ownership
create or replace function public.manage_community_member(p_community uuid, p_user uuid, p_action text)
returns void language plpgsql security definer set search_path = public as $$
declare
  me uuid := private._require_auth();
  my_role public.community_role := private.community_role_of(p_community, me);
  staff boolean := private.is_staff(me);
  target record;
begin
  select * into target from public.community_members where community_id = p_community and user_id = p_user;
  if not found and p_action <> 'ban' then raise exception 'NOT_FOUND: membership not found' using errcode = 'P0001'; end if;
  if p_user = me and p_action <> 'transfer_ownership' then
    raise exception 'INVALID: you cannot change your own membership this way' using errcode = 'P0001';
  end if;
  if found and target.role = 'owner' and not staff then
    raise exception 'FORBIDDEN: the owner cannot be changed' using errcode = 'P0001';
  end if;

  if p_action in ('approve','reject','remove','ban','unban') then
    if not (staff or my_role in ('owner','admin','moderator')) then
      raise exception 'FORBIDDEN' using errcode = 'P0001';
    end if;
    if found and target.role in ('admin','moderator') and not (staff or my_role = 'owner'
         or (my_role = 'admin' and target.role = 'moderator')) then
      raise exception 'FORBIDDEN: you cannot moderate a fellow admin' using errcode = 'P0001';
    end if;
  elsif p_action in ('make_member','make_moderator') then
    if not (staff or my_role in ('owner','admin')) then raise exception 'FORBIDDEN' using errcode = 'P0001'; end if;
  elsif p_action in ('make_admin','transfer_ownership') then
    if not (staff or my_role = 'owner') then raise exception 'FORBIDDEN: owner only' using errcode = 'P0001'; end if;
  else
    raise exception 'INVALID_ACTION' using errcode = 'P0001';
  end if;

  perform set_config('app.internal', 'on', true);
  case p_action
    when 'approve' then
      update public.community_members set status = 'active', joined_at = now()
       where community_id = p_community and user_id = p_user and status = 'pending';
    when 'reject' then
      delete from public.community_members where community_id = p_community and user_id = p_user and status = 'pending';
    when 'remove' then
      delete from public.community_members where community_id = p_community and user_id = p_user;
    when 'ban' then
      insert into public.community_members (community_id, user_id, role, status)
      values (p_community, p_user, 'member', 'banned')
      on conflict (community_id, user_id) do update set status = 'banned', role = 'member';
    when 'unban' then
      delete from public.community_members where community_id = p_community and user_id = p_user and status = 'banned';
    when 'make_member' then
      update public.community_members set role = 'member' where community_id = p_community and user_id = p_user and status = 'active';
    when 'make_moderator' then
      update public.community_members set role = 'moderator' where community_id = p_community and user_id = p_user and status = 'active';
    when 'make_admin' then
      update public.community_members set role = 'admin' where community_id = p_community and user_id = p_user and status = 'active';
    when 'transfer_ownership' then
      if target.status <> 'active' then raise exception 'INVALID: new owner must be an active member' using errcode = 'P0001'; end if;
      update public.community_members set role = 'admin' where community_id = p_community and role = 'owner';
      update public.community_members set role = 'owner' where community_id = p_community and user_id = p_user;
  end case;
  perform private.write_audit('community.' || p_action, 'community', p_community::text, jsonb_build_object('user', p_user));
  perform set_config('app.internal', '', true);
end $$;

create or replace function public.set_membership_hidden(p_community uuid, p_hidden boolean)
returns void language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_auth();
begin
  perform set_config('app.internal', 'on', true);
  update public.community_members set is_hidden = p_hidden where community_id = p_community and user_id = me;
  perform set_config('app.internal', '', true);
end $$;
grant execute on function public.set_membership_hidden(uuid, boolean) to authenticated;

-- ---------------------------------------------------------------------
-- Messaging
-- ---------------------------------------------------------------------
create or replace function public.start_direct_conversation(p_other uuid)
returns uuid language plpgsql security definer set search_path = public as $$
declare
  me uuid := private._require_auth();
  conv uuid;
  policy text;
  recipient_status public.participant_status;
begin
  if p_other = me then raise exception 'INVALID: you cannot message yourself' using errcode = 'P0001'; end if;
  if not exists (select 1 from public.profiles where id = p_other) then
    raise exception 'NOT_FOUND' using errcode = 'P0001';
  end if;
  if private.is_blocked_between(me, p_other) then
    raise exception 'BLOCKED: you cannot message this person' using errcode = 'P0001';
  end if;
  if not private.can_post(me) then
    raise exception 'ACCOUNT_RESTRICTED' using errcode = 'P0001';
  end if;

  select c.id into conv from public.conversations c
   where c.type = 'direct'
     and exists (select 1 from public.conversation_participants a where a.conversation_id = c.id and a.user_id = me)
     and exists (select 1 from public.conversation_participants b where b.conversation_id = c.id and b.user_id = p_other)
   limit 1;
  if conv is not null then
    perform set_config('app.internal', 'on', true);
    update public.conversation_participants set status = 'active'
     where conversation_id = conv and user_id = me and status = 'left';
    perform set_config('app.internal', '', true);
    return conv;
  end if;

  select dm_policy into policy from public.user_settings where user_id = p_other;
  if policy = 'following_only' and not private.is_following(p_other, me) then
    raise exception 'DM_CLOSED: this person only accepts messages from people they follow' using errcode = 'P0001';
  end if;
  recipient_status := case
    when policy = 'everyone' or private.is_following(p_other, me) then 'active'
    else 'request' end;
  -- Cold outreach (requests) is rate limited more strictly; restricted accounts cannot cold-DM.
  if recipient_status = 'request' then
    if not private.can_create(me) then raise exception 'ACCOUNT_RESTRICTED' using errcode = 'P0001'; end if;
    perform private.enforce_rate_limit(me, 'message_request', 20, interval '1 day');
  end if;

  perform set_config('app.internal', 'on', true);
  insert into public.conversations (type, created_by) values ('direct', me) returning id into conv;
  insert into public.conversation_participants (conversation_id, user_id, status) values (conv, me, 'active');
  insert into public.conversation_participants (conversation_id, user_id, status) values (conv, p_other, recipient_status);
  if recipient_status = 'request' then
    perform private.notify_user(p_other, 'message_request', me, 'conversation', conv);
  end if;
  perform set_config('app.internal', '', true);
  return conv;
end $$;

-- Group invites follow the same consent rules as direct messages:
--   * invitee follows the inviter, or accepts DMs from everyone -> joins
--   * invitee accepts message requests -> 'request' (sees only the group
--     title until they accept; counts against the daily request limit)
--   * invitee only accepts people they follow -> skipped
-- Blocked pairs are always skipped. Groups hold at most 100 people.
create or replace function private.group_invite_status(_inviter uuid, _invitee uuid)
returns public.participant_status language sql stable security definer set search_path = public as $$
  select case
    when private.is_following(_invitee, _inviter) then 'active'::public.participant_status
    when s.dm_policy = 'everyone' then 'active'::public.participant_status
    when s.dm_policy = 'following_only' then null
    else 'request'::public.participant_status end
    from public.user_settings s where s.user_id = _invitee;
$$;

create or replace function private.add_people_to_group(_conv uuid, _inviter uuid, _members uuid[], _title text)
returns integer language plpgsql security definer set search_path = public as $$
declare m uuid; st public.participant_status; cur public.participant_status; added integer := 0; total integer;
begin
  foreach m in array coalesce(_members, '{}') loop
    continue when m is null or m = _inviter or private.is_blocked_between(_inviter, m);
    st := private.group_invite_status(_inviter, m);
    continue when st is null;                                   -- unknown user or closed DMs
    select status into cur from public.conversation_participants where conversation_id = _conv and user_id = m;
    continue when cur in ('active', 'request', 'declined');     -- already in, invited, or said no
    -- someone who left is only re-added with their consent
    if cur = 'left' then st := 'request'; end if;
    select count(*) into total from public.conversation_participants
     where conversation_id = _conv and status in ('active', 'request');
    if total >= 100 then raise exception 'GROUP_FULL: groups are limited to 100 people' using errcode = 'P0001'; end if;
    if st = 'request' then
      if not private.can_create(_inviter) then raise exception 'ACCOUNT_RESTRICTED' using errcode = 'P0001'; end if;
      perform private.enforce_rate_limit(_inviter, 'message_request', 20, interval '1 day');
    end if;
    insert into public.conversation_participants (conversation_id, user_id, status)
    values (_conv, m, st)
    on conflict (conversation_id, user_id) do update set status = excluded.status, joined_at = now();
    perform private.notify_user(m, case when st = 'request' then 'group_invite' else 'group_added' end, _inviter,
                                'conversation', _conv, jsonb_build_object('title', _title));
    added := added + 1;
  end loop;
  return added;
end $$;

create or replace function public.create_group_conversation(p_title text, p_members uuid[])
returns uuid language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_auth(); conv uuid; t text := left(trim(coalesce(p_title, '')), 80);
begin
  if not private.can_create(me) then raise exception 'ACCOUNT_RESTRICTED' using errcode = 'P0001'; end if;
  if char_length(t) < 1 then raise exception 'INVALID: title required' using errcode = 'P0001'; end if;
  if cardinality(p_members) > 99 then raise exception 'GROUP_FULL: groups are limited to 100 people' using errcode = 'P0001'; end if;
  perform private.enforce_rate_limit(me, 'create_group', 10, interval '1 day');
  perform set_config('app.internal', 'on', true);
  insert into public.conversations (type, title, created_by) values ('group', t, me) returning id into conv;
  insert into public.conversation_participants (conversation_id, user_id, role, status) values (conv, me, 'owner', 'active');
  perform private.add_people_to_group(conv, me, p_members, t);
  perform set_config('app.internal', '', true);
  return conv;
end $$;

-- Returns how many people were added or invited.
drop function if exists public.add_group_members(uuid, uuid[]);
create or replace function public.add_group_members(p_conversation uuid, p_members uuid[])
returns integer language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_auth(); t text; n integer;
begin
  select c.title into t from public.conversation_participants cp join public.conversations c on c.id = cp.conversation_id
   where cp.conversation_id = p_conversation and cp.user_id = me and cp.status = 'active'
     and cp.role in ('owner','admin') and c.type = 'group';
  if not found then raise exception 'FORBIDDEN' using errcode = 'P0001'; end if;
  if not private.can_post(me) then raise exception 'ACCOUNT_RESTRICTED' using errcode = 'P0001'; end if;
  perform set_config('app.internal', 'on', true);
  n := private.add_people_to_group(p_conversation, me, p_members, t);
  perform set_config('app.internal', '', true);
  return n;
end $$;

create or replace function public.respond_message_request(p_conversation uuid, p_accept boolean)
returns void language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_auth();
begin
  perform set_config('app.internal', 'on', true);
  update public.conversation_participants
     set status = case when p_accept then 'active'::public.participant_status else 'declined'::public.participant_status end,
         last_read_at = now()
   where conversation_id = p_conversation and user_id = me and status = 'request';
  if not found then raise exception 'NOT_FOUND: no pending request' using errcode = 'P0001'; end if;
  perform set_config('app.internal', '', true);
end $$;

create or replace function public.leave_conversation(p_conversation uuid)
returns void language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_auth(); ctype public.conversation_type;
begin
  select type into ctype from public.conversations where id = p_conversation;
  if ctype = 'community' then
    raise exception 'INVALID: leave the community to leave its chat' using errcode = 'P0001';
  end if;
  perform set_config('app.internal', 'on', true);
  update public.conversation_participants set status = 'left'
   where conversation_id = p_conversation and user_id = me;
  perform set_config('app.internal', '', true);
end $$;

create or replace function public.mark_conversation_read(p_conversation uuid)
returns void language sql security invoker as $$
  update public.conversation_participants set last_read_at = now()
   where conversation_id = p_conversation and user_id = auth.uid();
$$;

-- Inbox: one row per conversation the caller is in (active or request).
create or replace function public.get_inbox()
returns table (
  conversation_id uuid, type public.conversation_type, title text, avatar_url text, community_id uuid,
  my_status public.participant_status, muted_until timestamptz, last_message_at timestamptz,
  last_message_body text, last_message_sender uuid, unread_count bigint,
  other_user_id uuid, other_username text, other_display_name text, other_avatar_url text, other_is_verified boolean)
language sql stable security definer set search_path = public as $$
  select c.id, c.type,
         coalesce(c.title, op.display_name) as title,
         coalesce(c.avatar_url, op.avatar_url, cm.avatar_url),
         c.community_id, me.status, me.muted_until, c.last_message_at,
         -- group invitees cannot read the group before accepting: no preview
         case when me.status = 'request' and c.type <> 'direct' then null else lm.body end,
         case when me.status = 'request' and c.type <> 'direct' then null else lm.sender_id end,
         (select count(*) from public.messages m
           where m.conversation_id = c.id and m.created_at > coalesce(me.last_read_at, 'epoch')
             and m.sender_id is distinct from auth.uid() and m.deleted_at is null
             and not private.is_blocked_between(auth.uid(), m.sender_id)),
         op.id, op.username, op.display_name, op.avatar_url, op.is_verified
    from public.conversation_participants me
    join public.conversations c on c.id = me.conversation_id
    left join public.communities cm on cm.id = c.community_id
    left join lateral (
      select p.* from public.conversation_participants o join public.profiles p on p.id = o.user_id
       where c.type = 'direct' and o.conversation_id = c.id and o.user_id <> auth.uid() limit 1) op on true
    left join lateral (
      select m.body, m.sender_id from public.messages m
       where m.conversation_id = c.id and m.deleted_at is null
         and not private.is_blocked_between(auth.uid(), m.sender_id)
       order by m.created_at desc limit 1) lm on true
   where me.user_id = auth.uid() and me.status in ('active','request')
     and not (c.type = 'direct' and op.id is not null and private.is_blocked_between(auth.uid(), op.id))
   order by coalesce(c.last_message_at, c.created_at) desc;
$$;

-- Read receipts are reciprocal: you only see others' receipts if you share yours.
create or replace function public.get_read_receipts(p_conversation uuid)
returns table (user_id uuid, last_read_at timestamptz)
language sql stable security definer set search_path = public as $$
  select cp.user_id, cp.last_read_at
    from public.conversation_participants cp
    join public.user_settings s on s.user_id = cp.user_id
   where cp.conversation_id = p_conversation
     and private.is_conversation_participant(p_conversation, auth.uid(), false)
     and cp.user_id <> auth.uid() and cp.status = 'active'
     and private.can_see_participant(p_conversation, cp.user_id, auth.uid())
     and s.show_read_receipts
     and coalesce((select show_read_receipts from public.user_settings where user_id = auth.uid()), false);
$$;

-- Typing indicators are only shown for users who allow them.
create or replace function public.typing_allowed(p_user uuid)
returns boolean language sql stable security definer set search_path = public as $$
  -- answers only about people the caller shares an active conversation with
  select coalesce((select show_typing from public.user_settings where user_id = p_user), false)
     and exists (select 1 from public.conversation_participants a
                   join public.conversation_participants b on b.conversation_id = a.conversation_id
                  where a.user_id = auth.uid() and a.status = 'active'
                    and b.user_id = p_user and b.status = 'active');
$$;

-- ---------------------------------------------------------------------
-- Feed (SECURITY INVOKER: posts RLS applies). Returns posts table rows so
-- PostgREST resource embedding works:
--   supabase.rpc('get_feed', {...}).select('*, author:profiles!posts_author_id_fkey(*), post_media(*)')
-- p_tab: 'following' | 'local' | 'discover' | 'community' | 'profile'
-- ---------------------------------------------------------------------
create or replace function public.get_feed(
  p_tab text default 'discover', p_before timestamptz default null, p_limit integer default 20,
  p_city text default null, p_community uuid default null, p_author uuid default null)
returns setof public.posts language sql stable security invoker as $$
  select p.* from public.posts p
   where p.removed_at is null
     and (p_before is null or p.created_at < p_before)
     and case p_tab
       when 'following' then
         p.author_id = auth.uid()
         or exists (select 1 from public.follows f where f.follower_id = auth.uid() and f.followee_id = p.author_id)
         or (p.community_id is not null and private.is_community_member(p.community_id, auth.uid()))
       when 'local' then
         p.city_id = coalesce(p_city, (select city_id from public.profiles where id = auth.uid()))
         and (p.visibility = 'public'
              or (p.community_id is not null and exists (select 1 from public.communities c
                                                         where c.id = p.community_id and c.visibility = 'public')))
       when 'community' then p.community_id = p_community
       when 'profile' then p.author_id = p_author and (p.community_id is null or p.author_id = auth.uid()
                             or private.can_view_community_content(p.community_id, auth.uid()))
       else
         p.visibility = 'public'
         or (p.community_id is not null and exists (select 1 from public.communities c
                                                    where c.id = p.community_id and c.visibility = 'public'))
     end
   order by case when p_tab = 'community' then p.is_pinned else false end desc, p.created_at desc
   limit least(greatest(coalesce(p_limit, 20), 1), 50);
$$;

-- ---------------------------------------------------------------------
-- Map & discovery
-- ---------------------------------------------------------------------
-- Items for the community map. Communities are placed at their city
-- centroid with a small deterministic offset (never at a private address).
create or replace function public.get_map_items(p_kinds text[] default array['community','event','business'])
returns table (kind text, id uuid, title text, subtitle text, category text, slug text,
               city_id text, lat double precision, lng double precision, starts_at timestamptz,
               member_count integer, is_featured boolean)
language sql stable security invoker as $$
  select 'community', c.id, c.name, c.tagline, c.category, c.slug, c.city_id,
         ci.lat + ((abs(hashtext(c.id::text)) % 200) - 100) / 4000.0,
         ci.lng + ((abs(hashtext(reverse(c.id::text))) % 200) - 100) / 2500.0,
         null::timestamptz, c.member_count, false
    from public.communities c join public.cities ci on ci.id = c.city_id
   where 'community' = any(coalesce(p_kinds, array['community','event','business'])) and c.removed_at is null and c.visibility in ('public','private')
  union all
  select 'event', e.id, e.title, e.venue_name, e.category, null, e.city_id, e.lat, e.lng, e.starts_at, e.going_count, e.is_featured
    from public.events e
   where 'event' = any(coalesce(p_kinds, array['community','event','business'])) and e.removed_at is null and e.status = 'scheduled'
     and coalesce(e.ends_at, e.starts_at + interval '6 hours') > now()
     and e.lat is not null and e.lng is not null
  union all
  select 'business', b.id, b.name, b.address, b.category, b.slug, b.city_id, b.lat, b.lng, null, null, b.is_featured
    from public.businesses b
   where 'business' = any(coalesce(p_kinds, array['community','event','business'])) and b.status = 'approved' and b.lat is not null and b.lng is not null;
$$;

-- Aggregate, anonymous-safe activity per city (landing page globe).
create or replace function public.get_city_activity()
returns table (city_id text, name text, country_code char(2), lat double precision, lng double precision,
               communities bigint, upcoming_events bigint, members bigint)
language sql stable security definer set search_path = public as $$
  select ci.id, ci.name, ci.country_code, ci.lat, ci.lng,
         (select count(*) from public.communities c where c.city_id = ci.id and c.removed_at is null and c.visibility = 'public'),
         (select count(*) from public.events e where e.city_id = ci.id and e.removed_at is null and e.visibility = 'public'
             and e.status = 'scheduled' and e.starts_at > now()),
         -- small counts are suppressed (k-anonymity, k = 10) so the public
         -- landing page never reveals that a handful of people live somewhere
         (select case when count(*) < 10 then 0 else count(*) end from public.profiles p where p.city_id = ci.id)
    from public.cities ci
   order by ci.name;
$$;
grant execute on function public.get_city_activity() to anon;

create or replace function public.search_all(p_query text)
returns jsonb language plpgsql stable security definer set search_path = public as $$
declare me uuid := private._require_auth(); q text := trim(coalesce(p_query, ''));
begin
  if char_length(q) < 2 then return jsonb_build_object('profiles','[]'::jsonb,'communities','[]'::jsonb,'events','[]'::jsonb,'businesses','[]'::jsonb); end if;
  q := '%' || replace(replace(q, '%', ''), '_', '\_') || '%';
  return jsonb_build_object(
    'profiles', coalesce((select jsonb_agg(x) from (
        select p.id, p.username, p.display_name, p.avatar_url, p.city_id, p.is_verified, p.is_demo
          from public.profiles p join public.user_settings s on s.user_id = p.id
         where (p.username ilike q or p.display_name ilike q)
           and (s.discoverable or p.id = me) and not private.is_blocked_between(me, p.id)
         order by p.is_verified desc, p.display_name limit 8) x), '[]'::jsonb),
    'communities', coalesce((select jsonb_agg(x) from (
        select c.id, c.slug, c.name, c.tagline, c.category, c.visibility, c.city_id, c.member_count, c.avatar_url, c.is_verified, c.is_demo
          from public.communities c
         where c.removed_at is null and (c.visibility in ('public','private') or private.has_any_membership(c.id, me))
           and (c.name ilike q or c.tagline ilike q or c.description ilike q)
         order by c.member_count desc limit 8) x), '[]'::jsonb),
    'events', coalesce((select jsonb_agg(x) from (
        select e.id, e.title, e.starts_at, e.city_id, e.venue_name, e.cover_url, e.category, e.going_count, e.is_demo
          from public.events e
         where e.removed_at is null and e.status = 'scheduled' and e.visibility = 'public'
           and not private.is_blocked_between(me, e.organizer_id)
           and coalesce(e.ends_at, e.starts_at) > now() - interval '6 hours'
           and (e.title ilike q or e.description ilike q or e.venue_name ilike q)
         order by e.starts_at limit 8) x), '[]'::jsonb),
    'businesses', coalesce((select jsonb_agg(x) from (
        select b.id, b.slug, b.name, b.category, b.city_id, b.logo_url, b.is_verified, b.is_featured, b.is_demo
          from public.businesses b
         where b.status = 'approved' and (b.name ilike q or b.description ilike q)
         order by b.is_verified desc, b.name limit 8) x), '[]'::jsonb));
end $$;

create or replace function public.touch_last_active()
returns void language sql security definer set search_path = public as $$
  update public.user_settings set last_active_at = now()
   where user_id = auth.uid() and (last_active_at is null or last_active_at < now() - interval '5 minutes');
$$;

-- ---------------------------------------------------------------------
-- GDPR: data export (Art. 15/20) and account deletion (Art. 17)
-- ---------------------------------------------------------------------
create or replace function public.export_my_data()
returns jsonb language plpgsql stable security definer set search_path = public as $$
declare me uuid := private._require_auth();
begin
  return jsonb_build_object(
    'exported_at', now(),
    'profile', (select to_jsonb(p) from public.profiles p where id = me),
    'settings', (select to_jsonb(s) from public.user_settings s where user_id = me),
    'heritage_affiliations', (select to_jsonb(h) from public.profile_heritage h where user_id = me),
    'roles', (select coalesce(jsonb_agg(role), '[]') from public.user_roles where user_id = me),
    'consents', (select coalesce(jsonb_agg(to_jsonb(c) order by created_at), '[]') from public.consent_records c where user_id = me),
    'following', (select coalesce(jsonb_agg(followee_id), '[]') from public.follows where follower_id = me),
    'followers', (select coalesce(jsonb_agg(follower_id), '[]') from public.follows where followee_id = me),
    'blocked', (select coalesce(jsonb_agg(blocked_id), '[]') from public.blocks where blocker_id = me),
    'communities', (select coalesce(jsonb_agg(to_jsonb(m)), '[]') from public.community_members m where user_id = me),
    'posts', (select coalesce(jsonb_agg(to_jsonb(p) order by created_at), '[]') from public.posts p where author_id = me),
    'comments', (select coalesce(jsonb_agg(to_jsonb(c) order by created_at), '[]') from public.comments c where author_id = me),
    'reactions', (select coalesce(jsonb_agg(to_jsonb(r)), '[]') from public.reactions r where user_id = me),
    'saved_posts', (select coalesce(jsonb_agg(post_id), '[]') from public.saved_posts where user_id = me),
    'post_media', (select coalesce(jsonb_agg(jsonb_build_object('post_id', pm.post_id, 'bucket', 'post-media', 'path', pm.storage_path, 'alt_text', pm.alt_text)), '[]')
                     from public.post_media pm join public.posts p on p.id = pm.post_id where p.author_id = me),
    'event_comments', (select coalesce(jsonb_agg(to_jsonb(ec) order by created_at), '[]') from public.event_comments ec where author_id = me),
    'conversations', (select coalesce(jsonb_agg(jsonb_build_object('conversation_id', cp.conversation_id, 'type', cv.type, 'title', cv.title,
                        'role', cp.role, 'status', cp.status, 'joined_at', cp.joined_at, 'last_read_at', cp.last_read_at, 'muted_until', cp.muted_until)), '[]')
                        from public.conversation_participants cp join public.conversations cv on cv.id = cp.conversation_id where cp.user_id = me),
    'message_attachments_sent', (select coalesce(jsonb_agg(jsonb_build_object('message_id', a.message_id, 'bucket', 'chat-media', 'path', a.storage_path)), '[]')
                        from public.message_attachments a join public.messages m on m.id = a.message_id where m.sender_id = me),
    'community_invites_created', (select coalesce(jsonb_agg(jsonb_build_object('community_id', community_id, 'created_at', created_at, 'uses', uses)), '[]')
                        from public.community_invites where created_by = me),
    'feedback', (select coalesce(jsonb_agg(jsonb_build_object('category', category, 'body', body, 'created_at', created_at)), '[]') from public.feedback where user_id = me),
    'files_note', 'Images are listed by storage path. Download them from the app while signed in (avatars/covers are public URLs; post and chat images via signed links).',
    'messages_sent', (select coalesce(jsonb_agg(jsonb_build_object('conversation_id', conversation_id, 'body', body, 'created_at', created_at) order by created_at), '[]')
                        from public.messages where sender_id = me),
    'events_organised', (select coalesce(jsonb_agg(to_jsonb(e)), '[]') from public.events e where organizer_id = me),
    'rsvps', (select coalesce(jsonb_agg(to_jsonb(a)), '[]') from public.event_attendees a where user_id = me),
    'businesses', (select coalesce(jsonb_agg(to_jsonb(b)), '[]') from public.businesses b where submitted_by = me or owner_id = me),
    'reports_filed', (select coalesce(jsonb_agg(jsonb_build_object('target_type', target_type, 'reason', reason, 'status', status, 'created_at', created_at)), '[]')
                        from public.reports where reporter_id = me),
    'moderation_decisions', (select coalesce(jsonb_agg(jsonb_build_object('action', action, 'policy_ground', policy_ground, 'reason', reason, 'created_at', created_at)), '[]')
                        from public.moderation_actions where target_user_id = me),
    'appeals', (select coalesce(jsonb_agg(to_jsonb(a)), '[]') from public.appeals a where user_id = me),
    'notifications', (select coalesce(jsonb_agg(to_jsonb(n) order by created_at desc), '[]') from (select * from public.notifications where user_id = me order by created_at desc limit 500) n),
    'push_devices', (select coalesce(jsonb_agg(jsonb_build_object('platform', platform, 'created_at', created_at)), '[]') from public.push_tokens where user_id = me)
  );
end $$;

-- Deletes the auth user; all personal rows cascade. Messages keep their
-- row for the other participants but lose the sender (sender_id -> null)
-- and their body is erased. Storage files are deleted by the client
-- before calling this (see docs/tech/api.md); orphans are swept by an
-- admin cleanup job.
create or replace function public.delete_my_account()
returns void language plpgsql security definer set search_path = public, auth as $$
declare me uuid := private._require_auth(); c record; heir uuid;
begin
  perform set_config('app.internal', 'on', true);
  -- messages stay for the other participants but lose text and attachments
  delete from public.message_attachments where message_id in (select id from public.messages where sender_id = me);
  update public.messages set body = null, deleted_at = now() where sender_id = me;
  -- content the user organised goes with them; people going to an upcoming
  -- event are told it is cancelled
  for c in select a.user_id, e.id as event_id, e.title from public.events e
             join public.event_attendees a on a.event_id = e.id
            where e.organizer_id = me and a.user_id <> me and a.status in ('going','interested')
              and e.removed_at is null and e.status = 'scheduled' and e.starts_at > now() loop
    perform private.notify_user(c.user_id, 'event_cancelled', null, 'event', c.event_id,
                                jsonb_build_object('event_title', c.title, 'reason', 'organiser_left'));
  end loop;
  delete from public.events where organizer_id = me;
  delete from public.businesses where owner_id = me or (owner_id is null and submitted_by = me);
  -- communities they own: hand over to the longest-standing admin > moderator > member, else delete
  for c in select community_id from public.community_members where user_id = me and role = 'owner' loop
    select user_id into heir from public.community_members
     where community_id = c.community_id and user_id <> me and status = 'active'
     order by case role when 'admin' then 1 when 'moderator' then 2 else 3 end, joined_at
     limit 1;
    if heir is null then
      delete from public.communities where id = c.community_id;
    else
      update public.community_members set role = 'owner' where community_id = c.community_id and user_id = heir;
      update public.communities set created_by = heir where id = c.community_id;
      perform private.notify_user(heir, 'community_ownership', null, 'community', c.community_id, '{}'::jsonb);
    end if;
  end loop;
  -- remove the remaining raw identifiers that have no foreign key
  delete from public.rate_limit_events where user_id = me;
  update public.audit_logs set actor_id = null where actor_id = me;
  insert into public.audit_logs(actor_id, action, entity_type, entity_id, details)
  values (null, 'account.deleted', 'profile', null, jsonb_build_object('at', now()));
  delete from auth.users where id = me;
  perform set_config('app.internal', '', true);
end $$;

-- ---------------------------------------------------------------------
-- Trust & safety (staff). Every decision writes a moderation_action with
-- a statement of reasons (DSA Art. 17), notifies the affected user, and
-- is appealable (DSA Art. 20). No decision is automated.
-- ---------------------------------------------------------------------
create or replace function private._apply_moderation(
  p_target_type public.report_target, p_target_id uuid, p_action public.moderation_action_type,
  p_policy text, p_reason text, p_report uuid, p_suspend_days integer)
returns uuid language plpgsql security definer set search_path = public as $$
declare
  me uuid := private._require_staff();
  target_user uuid;
  act uuid;
  until_ts timestamptz;
begin
  if p_policy is null or p_reason is null or char_length(trim(p_reason)) < 5 then
    raise exception 'INVALID: a policy ground and a reason are required (statement of reasons)' using errcode = 'P0001';
  end if;
  perform set_config('app.internal', 'on', true);

  target_user := case p_target_type
    when 'post' then (select author_id from public.posts where id = p_target_id)
    when 'comment' then (select author_id from public.comments where id = p_target_id)
    when 'event_comment' then (select author_id from public.event_comments where id = p_target_id)
    when 'message' then (select sender_id from public.messages where id = p_target_id)
    when 'user' then p_target_id
    when 'community' then (select created_by from public.communities where id = p_target_id)
    when 'event' then (select organizer_id from public.events where id = p_target_id)
    when 'business' then (select owner_id from public.businesses where id = p_target_id)
  end;

  if p_action in ('remove_content','restore_content') then
    case p_target_type
      when 'post' then update public.posts set removed_at = case when p_action = 'remove_content' then now() end,
                         removed_reason = case when p_action = 'remove_content' then p_policy end where id = p_target_id;
      when 'comment' then update public.comments set removed_at = case when p_action = 'remove_content' then now() end where id = p_target_id;
      when 'event_comment' then update public.event_comments set removed_at = case when p_action = 'remove_content' then now() end where id = p_target_id;
      when 'message' then if p_action = 'remove_content' then update public.messages set body = null, deleted_at = now() where id = p_target_id; end if;
      when 'community' then update public.communities set removed_at = case when p_action = 'remove_content' then now() end where id = p_target_id;
      when 'event' then update public.events set removed_at = case when p_action = 'remove_content' then now() end where id = p_target_id;
      when 'business' then update public.businesses set status = case when p_action = 'remove_content' then 'suspended'::public.business_status else 'approved'::public.business_status end where id = p_target_id;
      when 'user' then null;
    end case;
  elsif p_action in ('restrict','suspend','ban','lift_restriction') then
    if target_user is null then raise exception 'NOT_FOUND: no account to act on' using errcode = 'P0001'; end if;
    if private.is_staff(target_user) and not private.has_role(me, 'super_admin') then
      raise exception 'FORBIDDEN: staff accounts can only be actioned by a super admin' using errcode = 'P0001';
    end if;
    until_ts := case when p_action in ('restrict','suspend') and p_suspend_days is not null
                     then now() + make_interval(days => p_suspend_days) end;
    insert into public.account_restrictions (user_id, status, until, reason, updated_by, updated_at)
    values (target_user,
            case p_action when 'restrict' then 'restricted' when 'suspend' then 'suspended'
                          when 'ban' then 'banned' else 'active' end::public.account_status,
            until_ts, p_reason, me, now())
    on conflict (user_id) do update set status = excluded.status, until = excluded.until,
      reason = excluded.reason, updated_by = excluded.updated_by, updated_at = now();
    -- End active sessions (refresh tokens) so every device signs in again and
    -- sees the restriction. Signing in stays possible: the person must be able
    -- to read the statement of reasons and appeal (DSA Art. 17/20). RLS keeps
    -- suspended/banned accounts read-only regardless.
    if p_action in ('suspend','ban') then
      begin
        delete from auth.sessions where user_id = target_user;
      exception when undefined_table or insufficient_privilege then null;
      end;
    end if;
  end if;

  insert into public.moderation_actions (moderator_id, action, target_type, target_id, target_user_id, report_id,
                                         policy_ground, reason, automated, expires_at)
  values (me, p_action, p_target_type, p_target_id, target_user, p_report, p_policy, p_reason, false, until_ts)
  returning id into act;

  if p_action <> 'dismiss_report' then
    perform private.notify_user(target_user, 'moderation', null, 'moderation_action', act,
      -- Statement of reasons (DSA Art. 17(3)): decision + scope/duration, facts,
      -- automation used, ground, redress.
      jsonb_build_object('action', p_action, 'policy_ground', p_policy, 'reason', p_reason,
                         'target_type', p_target_type, 'target_id', p_target_id,
                         'expires_at', until_ts, 'territorial_scope', 'all regions where Hodi is available',
                         'triggered_by', case when p_report is null then 'own_initiative' else 'user_notice' end,
                         'automated_detection', false, 'automated_decision', false,
                         'appealable', true,
                         'redress', 'You can appeal this decision free of charge in Settings > Account status within 6 months. '
                                    || 'You may also turn to a certified out-of-court dispute settlement body (DSA Art. 21) or to the courts.'));
  end if;
  perform private.write_audit('moderation.' || p_action, p_target_type::text, p_target_id::text,
                             jsonb_build_object('moderation_action', act, 'report', p_report, 'policy', p_policy));
  perform set_config('app.internal', '', true);
  return act;
end $$;
revoke execute on function private._apply_moderation(public.report_target, uuid, public.moderation_action_type, text, text, uuid, integer) from public, anon, authenticated;

create or replace function public.mod_resolve_report(
  p_report uuid, p_action public.moderation_action_type, p_policy text, p_reason text, p_suspend_days integer default null)
returns uuid language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_staff(); r record; act uuid;
begin
  select * into r from public.reports where id = p_report;
  if not found then raise exception 'NOT_FOUND' using errcode = 'P0001'; end if;
  act := private._apply_moderation(r.target_type, r.target_id, p_action, p_policy, p_reason, p_report, p_suspend_days);
  perform set_config('app.internal', 'on', true);
  update public.reports set status = case when p_action = 'dismiss_report' then 'dismissed' else 'actioned' end::public.report_status,
         assigned_to = me, resolution_note = p_reason
   where id = p_report;
  -- Inform the reporter of the outcome (DSA Art. 16(5)) without exposing private details.
  perform private.notify_user(r.reporter_id, 'report_update', null, 'report', p_report,
    jsonb_build_object('outcome', case when p_action = 'dismiss_report' then 'no_violation_found' else 'action_taken' end));
  perform set_config('app.internal', '', true);
  return act;
end $$;

create or replace function public.mod_take_action(
  p_target_type public.report_target, p_target_id uuid, p_action public.moderation_action_type,
  p_policy text, p_reason text, p_suspend_days integer default null)
returns uuid language plpgsql security definer set search_path = public as $$
begin
  perform private._require_staff();
  return private._apply_moderation(p_target_type, p_target_id, p_action, p_policy, p_reason, null, p_suspend_days);
end $$;

create or replace function public.mod_set_report_status(p_report uuid, p_status public.report_status)
returns void language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_staff();
begin
  perform set_config('app.internal', 'on', true);
  update public.reports set status = p_status, assigned_to = me where id = p_report;
  perform set_config('app.internal', '', true);
end $$;

create or replace function public.mod_resolve_appeal(p_appeal uuid, p_reverse boolean, p_note text)
returns void language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_staff(); a record; act record;
begin
  select * into a from public.appeals where id = p_appeal and status = 'open';
  if not found then raise exception 'NOT_FOUND: open appeal not found' using errcode = 'P0001'; end if;
  select * into act from public.moderation_actions where id = a.moderation_action_id;
  if act.moderator_id = me and not private.has_role(me, 'super_admin') then
    raise exception 'FORBIDDEN: appeals must be reviewed by a different moderator' using errcode = 'P0001';
  end if;
  if p_reverse then
    if act.action = 'remove_content' then
      perform private._apply_moderation(act.target_type, act.target_id, 'restore_content', act.policy_ground,
                                       'Reversed on appeal: ' || coalesce(p_note, ''), act.report_id, null);
    elsif act.action in ('restrict','suspend','ban') then
      perform private._apply_moderation('user', act.target_user_id, 'lift_restriction', act.policy_ground,
                                       'Reversed on appeal: ' || coalesce(p_note, ''), act.report_id, null);
    elsif act.action = 'dismiss_report' and act.report_id is not null then
      -- the reporter's complaint succeeded: the report goes back to the queue
      perform set_config('app.internal', 'on', true);
      update public.reports set status = 'open', resolution_note = 'Reopened on appeal: ' || coalesce(p_note, '')
       where id = act.report_id;
    end if;
  end if;
  perform set_config('app.internal', 'on', true);
  update public.appeals set status = case when p_reverse then 'reversed' else 'upheld' end::public.appeal_status,
         resolver_id = me, resolution_note = p_note, resolved_at = now()
   where id = p_appeal;
  perform private.notify_user(a.user_id, 'appeal_decision', null, 'appeal', p_appeal,
    jsonb_build_object('outcome', case when p_reverse then 'reversed' else 'upheld' end, 'note', p_note));
  perform set_config('app.internal', '', true);
end $$;

-- ---------------------------------------------------------------------
-- Administration
-- ---------------------------------------------------------------------
create or replace function public.admin_stats()
returns jsonb language plpgsql stable security definer set search_path = public as $$
begin
  perform private._require_staff();
  return jsonb_build_object(
    'users_total', (select count(*) from public.profiles where not is_demo),
    'users_demo', (select count(*) from public.profiles where is_demo),
    'users_new_7d', (select count(*) from public.profiles where created_at > now() - interval '7 days' and not is_demo),
    'dau', (select count(*) from public.user_settings where last_active_at > now() - interval '1 day'),
    'wau', (select count(*) from public.user_settings where last_active_at > now() - interval '7 days'),
    'mau', (select count(*) from public.user_settings where last_active_at > now() - interval '30 days'),
    'posts_7d', (select count(*) from public.posts where created_at > now() - interval '7 days'),
    'messages_7d', (select count(*) from public.messages where created_at > now() - interval '7 days'),
    'communities_total', (select count(*) from public.communities where removed_at is null),
    'events_upcoming', (select count(*) from public.events where removed_at is null and starts_at > now()),
    'rsvps_7d', (select count(*) from public.event_attendees where created_at > now() - interval '7 days'),
    'reports_open', (select count(*) from public.reports where status in ('open','in_review')),
    'appeals_open', (select count(*) from public.appeals where status = 'open'),
    'businesses_pending', (select count(*) from public.businesses where status = 'pending'),
    'signups_by_day', (select coalesce(jsonb_agg(jsonb_build_object('day', d, 'count', n) order by d), '[]') from (
        select date_trunc('day', created_at)::date d, count(*) n from public.profiles
         where created_at > now() - interval '30 days' and not is_demo group by 1) s)
  );
end $$;

create or replace function public.admin_list_users(p_query text default null, p_limit integer default 50, p_offset integer default 0)
returns table (id uuid, username text, display_name text, avatar_url text, city_id text, is_verified boolean,
               is_demo boolean, created_at timestamptz, last_active_at timestamptz,
               status public.account_status, restriction_until timestamptz, roles public.app_role[])
language plpgsql stable security definer set search_path = public as $$
begin
  perform private._require_staff();
  return query
  select p.id, p.username, p.display_name, p.avatar_url, p.city_id, p.is_verified, p.is_demo, p.created_at,
         s.last_active_at, private.account_status_of(p.id), r.until,
         array(select ur.role from public.user_roles ur where ur.user_id = p.id)
    from public.profiles p
    left join public.user_settings s on s.user_id = p.id
    left join public.account_restrictions r on r.user_id = p.id
   where p_query is null or p.username ilike '%' || p_query || '%' or p.display_name ilike '%' || p_query || '%'
   order by p.created_at desc
   limit least(coalesce(p_limit, 50), 200) offset greatest(coalesce(p_offset, 0), 0);
end $$;

create or replace function public.admin_set_role(p_user uuid, p_role public.app_role, p_grant boolean)
returns void language plpgsql security definer set search_path = public as $$
declare me uuid := private._require_auth();
begin
  if p_role in ('admin','super_admin') and not private.has_role(me, 'super_admin') then
    raise exception 'FORBIDDEN: super admin only' using errcode = 'P0001';
  end if;
  if p_role = 'moderator' and not private.is_admin(me) then
    raise exception 'FORBIDDEN: admin only' using errcode = 'P0001';
  end if;
  if p_role = 'user' then raise exception 'INVALID' using errcode = 'P0001'; end if;
  if p_grant then
    insert into public.user_roles (user_id, role, granted_by) values (p_user, p_role, me) on conflict do nothing;
  else
    if p_user = me and p_role = 'super_admin' then raise exception 'INVALID: cannot remove your own super admin role' using errcode = 'P0001'; end if;
    delete from public.user_roles where user_id = p_user and role = p_role;
  end if;
  perform private.write_audit(case when p_grant then 'role.grant' else 'role.revoke' end, 'profile', p_user::text,
                             jsonb_build_object('role', p_role));
end $$;

create or replace function public.admin_set_verified(p_kind text, p_id uuid, p_verified boolean)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not private.is_admin(auth.uid()) then raise exception 'FORBIDDEN' using errcode = 'P0001'; end if;
  perform set_config('app.internal', 'on', true);
  case p_kind
    when 'profile' then update public.profiles set is_verified = p_verified where id = p_id;
    when 'community' then update public.communities set is_verified = p_verified where id = p_id;
    when 'business' then update public.businesses set is_verified = p_verified where id = p_id;
    else raise exception 'INVALID' using errcode = 'P0001';
  end case;
  perform private.write_audit('verify.' || p_kind, p_kind, p_id::text, jsonb_build_object('verified', p_verified));
  perform set_config('app.internal', '', true);
end $$;

create or replace function public.admin_review_business(p_business uuid, p_status public.business_status, p_note text default null)
returns void language plpgsql security definer set search_path = public as $$
declare owner uuid; bname text;
begin
  perform private._require_staff();
  perform set_config('app.internal', 'on', true);
  update public.businesses set status = p_status where id = p_business returning owner_id, name into owner, bname;
  perform private.notify_user(owner, 'business_review', null, 'business', p_business,
                             jsonb_build_object('status', p_status, 'name', bname, 'note', p_note));
  perform private.write_audit('business.' || p_status, 'business', p_business::text, jsonb_build_object('note', p_note));
  perform set_config('app.internal', '', true);
end $$;

create or replace function public.admin_set_featured(p_kind text, p_id uuid, p_featured boolean)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not private.is_admin(auth.uid()) then raise exception 'FORBIDDEN' using errcode = 'P0001'; end if;
  perform set_config('app.internal', 'on', true);
  case p_kind
    when 'event' then update public.events set is_featured = p_featured where id = p_id;
    when 'business' then update public.businesses set is_featured = p_featured where id = p_id;
    else raise exception 'INVALID' using errcode = 'P0001';
  end case;
  perform private.write_audit('featured.' || p_kind, p_kind, p_id::text, jsonb_build_object('featured', p_featured));
  perform set_config('app.internal', '', true);
end $$;

-- Owner-only bootstrap: run once from the SQL console after signing up.
--   select public.bootstrap_super_admin('owner@example.com');
create or replace function public.bootstrap_super_admin(p_email text)
returns void language plpgsql security definer set search_path = public, auth as $$
declare uid uuid;
begin
  select id into uid from auth.users where lower(email) = lower(p_email);
  if uid is null then raise exception 'NOT_FOUND: sign up with this email first'; end if;
  insert into public.user_roles (user_id, role) values (uid, 'super_admin'), (uid, 'admin'), (uid, 'moderator')
  on conflict do nothing;
  insert into public.audit_logs (actor_id, action, entity_type, entity_id) values (null, 'role.bootstrap_super_admin', 'profile', uid::text);
end $$;
revoke execute on function public.bootstrap_super_admin(text) from public, anon, authenticated;

create or replace function public.purge_demo_data()
returns jsonb language plpgsql security definer set search_path = public, auth as $$
declare n_users integer; n_comm integer; n_events integer; n_biz integer;
begin
  -- Only a super admin, or a trusted server context (SQL console / service role).
  if not (private.has_role(auth.uid(), 'super_admin')
          or (auth.uid() is null and coalesce(auth.role(), '') not in ('anon', 'authenticated'))) then
    raise exception 'FORBIDDEN' using errcode = 'P0001';
  end if;
  delete from public.events where is_demo; get diagnostics n_events = row_count;
  delete from public.communities where is_demo; get diagnostics n_comm = row_count;
  delete from public.businesses where is_demo; get diagnostics n_biz = row_count;
  delete from auth.users where id in (select id from public.profiles where is_demo); get diagnostics n_users = row_count;
  insert into public.audit_logs (actor_id, action, details)
  values (auth.uid(), 'demo.purge', jsonb_build_object('users', n_users, 'communities', n_comm, 'events', n_events, 'businesses', n_biz));
  return jsonb_build_object('users', n_users, 'communities', n_comm, 'events', n_events, 'businesses', n_biz);
end $$;

-- Explicit grants for client-callable RPCs
grant execute on function public.join_community_with_invite(text) to authenticated;
grant execute on function public.manage_community_member(uuid, uuid, text) to authenticated;
grant execute on function public.start_direct_conversation(uuid) to authenticated;
grant execute on function public.create_group_conversation(text, uuid[]) to authenticated;
grant execute on function public.add_group_members(uuid, uuid[]) to authenticated;
grant execute on function public.typing_allowed(uuid) to authenticated;
grant execute on function public.respond_message_request(uuid, boolean) to authenticated;
grant execute on function public.leave_conversation(uuid) to authenticated;
grant execute on function public.mark_conversation_read(uuid) to authenticated;
grant execute on function public.get_inbox() to authenticated;
grant execute on function public.get_read_receipts(uuid) to authenticated;
grant execute on function public.get_feed(text, timestamptz, integer, text, uuid, uuid) to authenticated;
grant execute on function public.get_map_items(text[]) to anon, authenticated;
grant execute on function public.search_all(text) to authenticated;
grant execute on function public.export_my_data() to authenticated;
grant execute on function public.delete_my_account() to authenticated;
grant execute on function public.touch_last_active() to authenticated;
revoke execute on function public.delete_my_account() from anon;
revoke execute on function public.export_my_data() from anon;

-- ---------------------------------------------------------------------
-- Retention job (server-only). Periods are PROPOSALS pending owner/DPO
-- sign-off (docs/legal/drafts/data-retention-policy.md). Schedule daily,
-- e.g. with pg_cron:  select cron.schedule('hodi-retention', '17 3 * * *', 'select public.run_retention()');
-- ---------------------------------------------------------------------
create or replace function public.run_retention()
returns jsonb language plpgsql security definer set search_path = public as $$
declare n_rl int; n_notif int; n_snap int; n_posts int; n_comments int; n_audit int; n_fb int;
begin
  if not (auth.uid() is null and coalesce(auth.role(), '') not in ('anon', 'authenticated')) then
    raise exception 'FORBIDDEN' using errcode = 'P0001';
  end if;
  perform set_config('app.internal', 'on', true);
  delete from public.rate_limit_events where created_at < now() - interval '2 days'; get diagnostics n_rl = row_count;
  delete from public.notifications where (read_at is not null and created_at < now() - interval '180 days')
                                      or created_at < now() - interval '365 days'; get diagnostics n_notif = row_count;
  -- evidence copies are cleared 12 months after a report was closed
  update public.reports set snapshot = null
   where snapshot is not null and status in ('actioned','dismissed') and updated_at < now() - interval '12 months';
  get diagnostics n_snap = row_count;
  -- removed content is purged 6 months after removal unless an appeal is still open
  delete from public.posts p where p.removed_at < now() - interval '6 months'
     and not exists (select 1 from public.moderation_actions ma join public.appeals ap on ap.moderation_action_id = ma.id
                      where ma.target_type = 'post' and ma.target_id = p.id and ap.status = 'open');
  get diagnostics n_posts = row_count;
  delete from public.comments c where c.removed_at < now() - interval '6 months'; get diagnostics n_comments = row_count;
  delete from public.audit_logs where created_at < now() - interval '3 years'; get diagnostics n_audit = row_count;
  delete from public.feedback where status = 'done' and created_at < now() - interval '2 years'; get diagnostics n_fb = row_count;
  perform set_config('app.internal', '', true);
  return jsonb_build_object('rate_limit_events', n_rl, 'notifications', n_notif, 'report_snapshots_cleared', n_snap,
                            'removed_posts', n_posts, 'removed_comments', n_comments, 'audit_logs', n_audit, 'feedback', n_fb);
end $$;

-- Accounts I blocked, with just enough to recognise and unblock them.
-- (profiles RLS hides blocked users from the blocker as well.)
create or replace function public.get_my_blocked_accounts()
returns table (blocked_id uuid, username text, display_name text, avatar_url text, blocked_at timestamptz)
language sql stable security definer set search_path = public as $$
  select b.blocked_id, p.username, p.display_name, p.avatar_url, b.created_at
    from public.blocks b left join public.profiles p on p.id = b.blocked_id
   where b.blocker_id = auth.uid()
   order by b.created_at desc;
$$;

-- Meeting link of an online/hybrid event, for the organiser, event managers,
-- staff and people whose RSVP is going or interested. Everyone else gets null.
create or replace function public.get_event_online_url(p_event uuid)
returns text language sql stable security definer set search_path = public as $$
  select e.online_url from public.events e
   where e.id = p_event and auth.uid() is not null
     and ( private.is_event_manager(e.id, auth.uid())
        or ( e.removed_at is null and e.status = 'scheduled'
             and not private.is_blocked_between(auth.uid(), e.organizer_id)
             and exists (select 1 from public.event_attendees a
                          where a.event_id = e.id and a.user_id = auth.uid()
                            and a.status in ('going','interested'))));
$$;

-- ---------------------------------------------------------------------
-- Least-privilege EXECUTE grants. PostgreSQL grants EXECUTE to PUBLIC by
-- default; remove that for every function in both schemas, then grant back
-- exactly what each role needs. (`private` is not exposed by the Data API at
-- all; its grants matter only for RLS policies and triggers.) (Every RPC also checks auth itself — this
-- is defence in depth.)
-- ---------------------------------------------------------------------
do $grants$
declare f record;
begin
  for f in
    select p.oid::regprocedure as sig, p.proname
      from pg_proc p join pg_namespace n on n.oid = p.pronamespace
     where n.nspname in ('public', 'private') and p.prokind = 'f'
       and pg_get_function_result(p.oid) <> 'trigger'
  loop
    execute format('revoke execute on function %s from public, anon', f.sig);
    if f.proname in ('enforce_rate_limit', 'write_audit', 'notify_user', '_apply_moderation',
                     'group_invite_status', 'add_people_to_group',
                     'bootstrap_super_admin', 'purge_demo_data', 'run_retention') then
      execute format('revoke execute on function %s from authenticated', f.sig);
    else
      execute format('grant execute on function %s to authenticated', f.sig);
    end if;
    execute format('grant execute on function %s to service_role', f.sig);
    -- Read-only predicates used inside RLS policies that anonymous visitors
    -- evaluate, plus the two public read RPCs.
    if f.proname in ('has_role', 'is_staff', 'is_admin', 'is_blocked_between', 'is_following',
                     'community_role_of', 'is_community_member', 'has_any_membership',
                     'can_view_community_content', 'can_moderate_community', 'can_admin_community',
                     'is_event_attendee', 'is_event_manager', 'can_view_attendee',
                     'is_conversation_participant', 'account_status_of', 'is_internal',
                     'get_city_activity', 'get_map_items') then
      execute format('grant execute on function %s to anon', f.sig);
    end if;
  end loop;
end
$grants$;
