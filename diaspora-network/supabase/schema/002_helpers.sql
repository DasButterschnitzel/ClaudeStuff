-- =====================================================================
-- 002_helpers.sql — SECURITY DEFINER helper predicates used by RLS.
-- They bypass RLS internally (to avoid policy recursion) but only ever
-- return booleans / roles about the *given* ids, never row data.
--
-- They live in the `private` schema, which the Data API (PostgREST) does
-- NOT expose: RLS policies and triggers can call them, but a client cannot
-- call e.g. is_community_member(<someone>, <hidden community>) over the API
-- to probe other people's memberships, RSVPs, blocks or staff status.
-- =====================================================================

create schema if not exists private;
revoke all on schema private from public;
grant usage on schema private to anon, authenticated, service_role;

create or replace function private.has_role(_uid uuid, _role public.app_role)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.user_roles where user_id = _uid and role = _role);
$$;

create or replace function private.is_staff(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.user_roles
                 where user_id = _uid and role in ('moderator','admin','super_admin'));
$$;

create or replace function private.is_admin(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.user_roles
                 where user_id = _uid and role in ('admin','super_admin'));
$$;

-- Account standing. 'restricted' may post/reply but not create communities,
-- events or cold DMs. 'suspended'/'banned' may only read. Expired
-- suspensions count as active.
create or replace function private.account_status_of(_uid uuid)
returns public.account_status language sql stable security definer set search_path = public as $$
  select coalesce(
    (select case when r.status in ('suspended','restricted') and r.until is not null and r.until < now()
                 then 'active'::public.account_status else r.status end
       from public.account_restrictions r where r.user_id = _uid),
    'active'::public.account_status);
$$;

-- Posting, commenting, reacting, RSVPing, joining and following need an
-- account in good standing AND the 18+ self-declaration (age_confirmed_at,
-- set at sign-up or in onboarding). Blocking, reporting, appeals, data
-- export and deletion stay available to everyone.
create or replace function private.can_post(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select _uid is not null
     and private.account_status_of(_uid) in ('active','restricted')
     and exists (select 1 from public.profiles where id = _uid and age_confirmed_at is not null);
$$;

create or replace function private.can_create(_uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select private.can_post(_uid) and private.account_status_of(_uid) = 'active';
$$;

create or replace function private.is_blocked_between(_a uuid, _b uuid)
returns boolean language sql stable security definer set search_path = public as $$
  -- Only answers for pairs that include the caller (or for internal /
  -- staff calls), so it cannot be used to probe third parties' blocks.
  select _a is not null and _b is not null
     and (auth.uid() is null or auth.uid() in (_a, _b) or private.is_staff(auth.uid()))
     and exists (
    select 1 from public.blocks
     where (blocker_id = _a and blocked_id = _b) or (blocker_id = _b and blocked_id = _a));
$$;

create or replace function private.is_following(_follower uuid, _followee uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.follows where follower_id = _follower and followee_id = _followee);
$$;

create or replace function private.community_role_of(_cid uuid, _uid uuid)
returns public.community_role language sql stable security definer set search_path = public as $$
  select role from public.community_members
   where community_id = _cid and user_id = _uid and status = 'active';
$$;

create or replace function private.is_community_member(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.community_members
                  where community_id = _cid and user_id = _uid and status = 'active');
$$;

create or replace function private.has_any_membership(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.community_members
                  where community_id = _cid and user_id = _uid and status in ('active','pending'));
$$;

create or replace function private.can_moderate_community(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select private.is_staff(_uid) or exists (
    select 1 from public.community_members
     where community_id = _cid and user_id = _uid and status = 'active'
       and role in ('owner','admin','moderator'));
$$;

create or replace function private.can_admin_community(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select private.is_staff(_uid) or exists (
    select 1 from public.community_members
     where community_id = _cid and user_id = _uid and status = 'active'
       and role in ('owner','admin'));
$$;

-- Content (posts, member list, events) of a community is visible to
-- everyone signed in when public; members only when private/hidden.
create or replace function private.can_view_community_content(_cid uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.communities c
     where c.id = _cid and c.removed_at is null
       and (c.visibility = 'public'
            or private.is_community_member(_cid, _uid)
            or private.is_staff(_uid)));
$$;

-- A pending DM request lets the recipient read the request (so they can
-- decide). A pending GROUP invite does not: invitees see only the group
-- title in their inbox until they accept, so nobody can be pulled into a
-- group's history without consent.
create or replace function private.is_conversation_participant(_conv uuid, _uid uuid, _include_requests boolean default true)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.conversation_participants cp
      join public.conversations c on c.id = cp.conversation_id
     where cp.conversation_id = _conv and cp.user_id = _uid
       and (cp.status = 'active'
            or (_include_requests and cp.status = 'request' and c.type = 'direct')));
$$;

-- Community chats: a member who hid their community membership is not
-- listed as a chat participant to other members (staff and community
-- moderators still see them). Their own messages still show their name.
create or replace function private.can_see_participant(_conv uuid, _uid uuid, _viewer uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select _uid = _viewer
      or not exists (
           select 1 from public.conversations c
             join public.community_members m on m.community_id = c.community_id and m.user_id = _uid
            where c.id = _conv and c.type = 'community' and m.is_hidden)
      or exists (
           select 1 from public.conversations c
            where c.id = _conv and c.community_id is not null
              and private.can_moderate_community(c.community_id, _viewer));
$$;

create or replace function private.is_event_attendee(_event uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.event_attendees
                  where event_id = _event and user_id = _uid and status = 'going');
$$;

create or replace function private.is_event_manager(_event uuid, _uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.events e
     where e.id = _event
       and (e.organizer_id = _uid
            or private.is_staff(_uid)
            or (e.community_id is not null and private.can_moderate_community(e.community_id, _uid))));
$$;

-- Whether `_viewer` may see that `_attendee` RSVP'd to `_event`.
-- Combines the event's attendee_visibility with the attendee's own setting.
create or replace function private.can_view_attendee(_event uuid, _attendee uuid, _viewer uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select case
    when _viewer = _attendee then true
    when private.is_event_manager(_event, _viewer) then true
    when private.is_blocked_between(_viewer, _attendee) then false
    else coalesce((
      select case
        when s.event_attendance_visibility = 'only_me' then false
        when e.attendee_visibility = 'organizer_only' then false
        when e.attendee_visibility = 'public' and s.event_attendance_visibility = 'everyone' then true
        else private.is_event_attendee(_event, _viewer)
      end
      from public.events e
      left join public.user_settings s on s.user_id = _attendee
      where e.id = _event), false)
  end;
$$;

-- Rate limiting: records the action and raises if the limit is exceeded.
create or replace function private.enforce_rate_limit(_uid uuid, _action text, _max integer, _window interval)
returns void language plpgsql security definer set search_path = public as $$
declare n integer;
begin
  if _uid is null or private.is_staff(_uid) then return; end if;
  select count(*) into n from public.rate_limit_events
   where user_id = _uid and action = _action and created_at > now() - _window;
  if n >= _max then
    raise exception 'RATE_LIMITED: too many % actions, please slow down', _action
      using errcode = 'P0001';
  end if;
  insert into public.rate_limit_events(user_id, action) values (_uid, _action);
end $$;

-- Returns true if the text contains a link to a blocked domain.
create or replace function private.contains_blocked_link(_text text)
returns boolean language sql stable security definer set search_path = public as $$
  select _text is not null and exists (
    select 1 from public.blocked_domains d
     where _text ~* ('(https?://|www\.)([a-z0-9-]+\.)*' || regexp_replace(d.domain, '\.', '\\.', 'g') || '(/|\s|$|[?#])'));
$$;

-- Generic trigger: rejects blocked-domain links in the columns named in the
-- trigger arguments, on insert and whenever one of them changes. URL-type
-- values without a scheme ("spam.example/x") are checked too.
create or replace function private.reject_blocked_links()
returns trigger language plpgsql security definer set search_path = public as $$
declare col text; v text; nj jsonb := to_jsonb(new); oj jsonb;
begin
  if private.is_internal() then return new; end if;
  if tg_op = 'UPDATE' then oj := to_jsonb(old); end if;
  foreach col in array tg_argv loop
    v := nj ->> col;
    continue when v is null or (oj is not null and v is not distinct from oj ->> col);
    if private.contains_blocked_link(v) or private.contains_blocked_link('http://' || v) then
      raise exception 'BLOCKED_LINK: % contains a link that is not allowed', col using errcode = 'P0001';
    end if;
  end loop;
  return new;
end $$;

create or replace function private.write_audit(_action text, _entity_type text, _entity_id text, _details jsonb default '{}'::jsonb)
returns void language sql security definer set search_path = public as $$
  insert into public.audit_logs(actor_id, action, entity_type, entity_id, details)
  values (auth.uid(), _action, _entity_type, _entity_id, coalesce(_details,'{}'::jsonb));
$$;

create or replace function private.notify_user(_user uuid, _type text, _actor uuid, _entity_type text, _entity_id uuid, _data jsonb default '{}'::jsonb)
returns void language plpgsql security definer set search_path = public as $$
begin
  if _user is null or _user = _actor then return; end if;
  if _actor is not null and private.is_blocked_between(_user, _actor) then return; end if;
  insert into public.notifications(user_id, type, actor_id, entity_type, entity_id, data)
  values (_user, _type, _actor, _entity_type, _entity_id, coalesce(_data,'{}'::jsonb));
end $$;

-- Helper functions are internal: revoke from the public API surface where
-- they are not needed by clients directly.
revoke execute on function private.enforce_rate_limit(uuid, text, integer, interval) from public, anon, authenticated;
revoke execute on function private.write_audit(text, text, text, jsonb) from public, anon, authenticated;
revoke execute on function private.notify_user(uuid, text, uuid, text, uuid, jsonb) from public, anon, authenticated;
