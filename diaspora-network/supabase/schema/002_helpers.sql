-- =====================================================================
-- 002_helpers.sql — SECURITY DEFINER helper predicates used by RLS.
-- They bypass RLS internally (to avoid policy recursion) but only ever
-- return booleans / roles about the *given* ids, never row data.
-- =====================================================================

create or replace function public.has_role(_uid uuid, _role public.app_role)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.user_roles where user_id = _uid and role = _role);
$$;

create or replace function public.is_staff(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.user_roles
                 where user_id = _uid and role in ('moderator','admin','super_admin'));
$$;

create or replace function public.is_admin(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.user_roles
                 where user_id = _uid and role in ('admin','super_admin'));
$$;

-- Account standing. 'restricted' may post/reply but not create communities,
-- events or cold DMs. 'suspended'/'banned' may only read. Expired
-- suspensions count as active.
create or replace function public.account_status_of(_uid uuid)
returns public.account_status language sql stable security definer set search_path = public as $$
  select coalesce(
    (select case when r.status in ('suspended','restricted') and r.until is not null and r.until < now()
                 then 'active'::public.account_status else r.status end
       from public.account_restrictions r where r.user_id = _uid),
    'active'::public.account_status);
$$;

create or replace function public.can_post(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select _uid is not null and public.account_status_of(_uid) in ('active','restricted');
$$;

create or replace function public.can_create(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select _uid is not null and public.account_status_of(_uid) = 'active';
$$;

create or replace function public.is_blocked_between(_a uuid, _b uuid)
returns boolean language sql stable security definer set search_path = public as $$
  -- Only answers for pairs that include the caller (or for internal /
  -- staff calls), so it cannot be used to probe third parties' blocks.
  select _a is not null and _b is not null
     and (auth.uid() is null or auth.uid() in (_a, _b) or public.is_staff(auth.uid()))
     and exists (
    select 1 from public.blocks
     where (blocker_id = _a and blocked_id = _b) or (blocker_id = _b and blocked_id = _a));
$$;

create or replace function public.is_following(_follower uuid, _followee uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.follows where follower_id = _follower and followee_id = _followee);
$$;

create or replace function public.community_role_of(_cid uuid, _uid uuid)
returns public.community_role language sql stable security definer set search_path = public as $$
  select role from public.community_members
   where community_id = _cid and user_id = _uid and status = 'active';
$$;

create or replace function public.is_community_member(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.community_members
                  where community_id = _cid and user_id = _uid and status = 'active');
$$;

create or replace function public.has_any_membership(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.community_members
                  where community_id = _cid and user_id = _uid and status in ('active','pending'));
$$;

create or replace function public.can_moderate_community(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select public.is_staff(_uid) or exists (
    select 1 from public.community_members
     where community_id = _cid and user_id = _uid and status = 'active'
       and role in ('owner','admin','moderator'));
$$;

create or replace function public.can_admin_community(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select public.is_staff(_uid) or exists (
    select 1 from public.community_members
     where community_id = _cid and user_id = _uid and status = 'active'
       and role in ('owner','admin'));
$$;

-- Content (posts, member list, events) of a community is visible to
-- everyone signed in when public; members only when private/hidden.
create or replace function public.can_view_community_content(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.communities c
     where c.id = _cid and c.removed_at is null
       and (c.visibility = 'public'
            or public.is_community_member(_cid, _uid)
            or public.is_staff(_uid)));
$$;

create or replace function public.is_conversation_participant(_conv uuid, _uid uuid, _include_requests boolean default true)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.conversation_participants
     where conversation_id = _conv and user_id = _uid
       and (status = 'active' or (_include_requests and status = 'request')));
$$;

create or replace function public.is_event_attendee(_event uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.event_attendees
                  where event_id = _event and user_id = _uid and status = 'going');
$$;

create or replace function public.is_event_manager(_event uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.events e
     where e.id = _event
       and (e.organizer_id = _uid
            or public.is_staff(_uid)
            or (e.community_id is not null and public.can_moderate_community(e.community_id, _uid))));
$$;

-- Whether `_viewer` may see that `_attendee` RSVP'd to `_event`.
-- Combines the event's attendee_visibility with the attendee's own setting.
create or replace function public.can_view_attendee(_event uuid, _attendee uuid, _viewer uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select case
    when _viewer = _attendee then true
    when public.is_event_manager(_event, _viewer) then true
    when public.is_blocked_between(_viewer, _attendee) then false
    else coalesce((
      select case
        when s.event_attendance_visibility = 'only_me' then false
        when e.attendee_visibility = 'organizer_only' then false
        when e.attendee_visibility = 'public' and s.event_attendance_visibility = 'everyone' then true
        else public.is_event_attendee(_event, _viewer)
      end
      from public.events e
      left join public.user_settings s on s.user_id = _attendee
      where e.id = _event), false)
  end;
$$;

-- Rate limiting: records the action and raises if the limit is exceeded.
create or replace function public.enforce_rate_limit(_uid uuid, _action text, _max integer, _window interval)
returns void language plpgsql security definer set search_path = public as $$
declare n integer;
begin
  if _uid is null or public.is_staff(_uid) then return; end if;
  select count(*) into n from public.rate_limit_events
   where user_id = _uid and action = _action and created_at > now() - _window;
  if n >= _max then
    raise exception 'RATE_LIMITED: too many % actions, please slow down', _action
      using errcode = 'P0001';
  end if;
  insert into public.rate_limit_events(user_id, action) values (_uid, _action);
end $$;

-- Returns true if the text contains a link to a blocked domain.
create or replace function public.contains_blocked_link(_text text)
returns boolean language sql stable security definer set search_path = public as $$
  select _text is not null and exists (
    select 1 from public.blocked_domains d
     where _text ~* ('(https?://|www\.)([a-z0-9-]+\.)*' || regexp_replace(d.domain, '\.', '\\.', 'g') || '(/|\s|$|[?#])'));
$$;

create or replace function public.write_audit(_action text, _entity_type text, _entity_id text, _details jsonb default '{}'::jsonb)
returns void language sql security definer set search_path = public as $$
  insert into public.audit_logs(actor_id, action, entity_type, entity_id, details)
  values (auth.uid(), _action, _entity_type, _entity_id, coalesce(_details,'{}'::jsonb));
$$;

create or replace function public.notify_user(_user uuid, _type text, _actor uuid, _entity_type text, _entity_id uuid, _data jsonb default '{}'::jsonb)
returns void language plpgsql security definer set search_path = public as $$
begin
  if _user is null or _user = _actor then return; end if;
  if _actor is not null and public.is_blocked_between(_user, _actor) then return; end if;
  insert into public.notifications(user_id, type, actor_id, entity_type, entity_id, data)
  values (_user, _type, _actor, _entity_type, _entity_id, coalesce(_data,'{}'::jsonb));
end $$;

-- Helper functions are internal: revoke from the public API surface where
-- they are not needed by clients directly.
revoke execute on function public.enforce_rate_limit(uuid, text, integer, interval) from public, anon, authenticated;
revoke execute on function public.write_audit(text, text, text, jsonb) from public, anon, authenticated;
revoke execute on function public.notify_user(uuid, text, uuid, text, uuid, jsonb) from public, anon, authenticated;
