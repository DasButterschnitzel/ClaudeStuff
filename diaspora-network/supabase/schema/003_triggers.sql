-- =====================================================================
-- 003_triggers.sql — server-side business rules.
-- Clients can never bypass these (they run inside Postgres).
-- `app.internal` = 'on' marks trusted internal writes made by SECURITY
-- DEFINER functions (RPCs), which may set protected columns.
-- =====================================================================

create or replace function private.is_internal()
returns boolean language sql stable as $$
  -- Trusted contexts only: an RPC that explicitly switched app.internal on,
  -- or a caller with no end-user JWT role at all (service_role key, SQL
  -- console, migrations). Anonymous API callers (role 'anon') also have a
  -- null auth.uid(), so they are explicitly NOT internal.
  select coalesce(current_setting('app.internal', true), '') = 'on'
      or (auth.uid() is null and coalesce(auth.role(), '') not in ('anon', 'authenticated'));
$$;

create or replace function public.set_updated_at()
returns trigger language plpgsql as $$
begin new.updated_at := now(); return new; end $$;

do $$
declare t text;
begin
  foreach t in array array['profiles','communities','posts','comments','events','businesses',
                           'event_attendees','reports','user_settings','profile_heritage'] loop
    execute format('drop trigger if exists trg_%1$s_updated_at on public.%1$s', t);
    execute format('create trigger trg_%1$s_updated_at before update on public.%1$s
                    for each row execute function public.set_updated_at()', t);
  end loop;
end $$;

-- ---------- New user bootstrap --------------------------------------
create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  base_username text;
  final_username text;
  dname text;
begin
  base_username := lower(regexp_replace(coalesce(new.raw_user_meta_data->>'username', ''), '[^a-zA-Z0-9_.]', '', 'g'));
  if char_length(base_username) < 3 then
    base_username := 'member' || substr(replace(new.id::text, '-', ''), 1, 6);
  end if;
  base_username := substr(base_username, 1, 24);
  final_username := base_username;
  while exists (select 1 from public.profiles where username = final_username) loop
    final_username := base_username || floor(random() * 9000 + 1000)::int::text;
  end loop;

  dname := coalesce(nullif(trim(new.raw_user_meta_data->>'display_name'), ''),
                    nullif(trim(new.raw_user_meta_data->>'full_name'), ''),
                    nullif(trim(new.raw_user_meta_data->>'name'), ''),
                    final_username);

  insert into public.profiles (id, username, display_name, avatar_url, age_confirmed_at, is_demo)
  values (new.id, final_username, substr(dname, 1, 60),
          nullif(new.raw_user_meta_data->>'avatar_url', ''),
          -- 18+ self-declaration ticked on the sign-up form
          case when coalesce(new.raw_user_meta_data->>'age_confirmed', '') = 'true' then now() end,
          -- is_demo comes only from server-controlled app metadata (never from
          -- client-supplied user metadata), so users cannot flag themselves.
          coalesce((new.raw_app_meta_data->>'is_demo')::boolean, false));
  insert into public.user_settings (user_id) values (new.id);
  insert into public.account_restrictions (user_id) values (new.id);
  insert into public.user_roles (user_id, role) values (new.id, 'user');
  return new;
end $$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created after insert on auth.users
  for each row execute function public.handle_new_user();

-- ---------- Profiles: protected columns ------------------------------
create or replace function public.protect_profile()
returns trigger language plpgsql as $$
begin
  new.username := lower(new.username);
  if private.is_internal() or private.is_admin(auth.uid()) then return new; end if;
  new.id := old.id;
  new.is_verified := old.is_verified;
  new.is_demo := old.is_demo;
  new.created_at := old.created_at;
  -- the 18+ declaration is write-once and timestamped by the server
  if old.age_confirmed_at is not null then new.age_confirmed_at := old.age_confirmed_at;
  elsif new.age_confirmed_at is not null then new.age_confirmed_at := now(); end if;
  if old.referred_by is not null then new.referred_by := old.referred_by; end if;
  if new.referred_by = new.id then new.referred_by := null; end if;
  return new;
end $$;
drop trigger if exists trg_profiles_protect on public.profiles;
create trigger trg_profiles_protect before update on public.profiles
  for each row execute function public.protect_profile();

-- Heritage tags require a current explicit consent record.
create or replace function public.check_heritage_consent()
returns trigger language plpgsql security definer set search_path = public as $$
declare ok boolean;
begin
  if cardinality(new.tags) = 0 then return new; end if;
  select granted into ok from public.consent_records
   where user_id = new.user_id and purpose = 'heritage_affiliations'
   order by created_at desc limit 1;
  if coalesce(ok, false) is false then
    raise exception 'CONSENT_REQUIRED: explicit consent is required before saving heritage affiliations'
      using errcode = 'P0001';
  end if;
  return new;
end $$;
drop trigger if exists trg_heritage_consent on public.profile_heritage;
create trigger trg_heritage_consent before insert or update on public.profile_heritage
  for each row execute function public.check_heritage_consent();

create or replace function public.on_consent_record()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if new.purpose = 'heritage_affiliations' and new.granted = false then
    delete from public.profile_heritage where user_id = new.user_id;  -- withdrawal erases the data
  end if;
  if new.purpose = 'push_notifications' and new.granted = false then
    delete from public.push_tokens where user_id = new.user_id;
  end if;
  return new;
end $$;
drop trigger if exists trg_consent_after on public.consent_records;
create trigger trg_consent_after after insert on public.consent_records
  for each row execute function public.on_consent_record();

-- ---------- Follows & blocks ----------------------------------------
create or replace function public.before_follow()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if private.is_internal() then return new; end if;
  if not private.can_post(new.follower_id) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot follow people right now' using errcode = 'P0001';
  end if;
  if private.is_blocked_between(new.follower_id, new.followee_id) then
    raise exception 'BLOCKED: you cannot follow this account' using errcode = 'P0001';
  end if;
  perform private.enforce_rate_limit(new.follower_id, 'follow', 100, interval '1 hour');
  return new;
end $$;
drop trigger if exists trg_follow_before on public.follows;
create trigger trg_follow_before before insert on public.follows
  for each row execute function public.before_follow();

create or replace function public.after_follow()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  perform private.notify_user(new.followee_id, 'follow', new.follower_id, 'profile', new.follower_id);
  return new;
end $$;
drop trigger if exists trg_follow_after on public.follows;
create trigger trg_follow_after after insert on public.follows
  for each row execute function public.after_follow();

create or replace function public.after_block()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  delete from public.follows
   where (follower_id = new.blocker_id and followee_id = new.blocked_id)
      or (follower_id = new.blocked_id and followee_id = new.blocker_id);
  -- Pending message requests from the blocked user are declined.
  update public.conversation_participants cp set status = 'declined'
    from public.conversations c
   where c.id = cp.conversation_id and c.type = 'direct'
     and cp.user_id = new.blocker_id and cp.status = 'request'
     and exists (select 1 from public.conversation_participants o
                  where o.conversation_id = c.id and o.user_id = new.blocked_id);
  return new;
end $$;
drop trigger if exists trg_block_after on public.blocks;
create trigger trg_block_after after insert on public.blocks
  for each row execute function public.after_block();

-- ---------- Communities ---------------------------------------------
create or replace function public.before_community()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    if private.is_internal() then return new; end if;
    if not private.can_create(auth.uid()) then
      raise exception 'ACCOUNT_RESTRICTED: your account cannot create communities right now' using errcode = 'P0001';
    end if;
    perform private.enforce_rate_limit(auth.uid(), 'create_community', 3, interval '1 day');
    new.created_by := auth.uid();
    new.is_verified := false;
    new.is_demo := false;
    new.member_count := 0;
    new.removed_at := null;
    return new;
  end if;
  -- UPDATE
  if private.is_internal() then return new; end if;
  new.id := old.id;
  new.created_by := old.created_by;
  new.member_count := old.member_count;
  new.is_demo := old.is_demo;
  new.created_at := old.created_at;
  if not private.is_staff(auth.uid()) then
    new.is_verified := old.is_verified;
    new.removed_at := old.removed_at;
  end if;
  return new;
end $$;
drop trigger if exists trg_community_before on public.communities;
create trigger trg_community_before before insert or update on public.communities
  for each row execute function public.before_community();

create or replace function public.after_community_insert()
returns trigger language plpgsql security definer set search_path = public as $$
declare conv uuid; prev text := coalesce(current_setting('app.internal', true), '');
begin
  perform set_config('app.internal', 'on', true);
  insert into public.conversations (type, title, community_id, created_by)
  values ('community', new.name, new.id, new.created_by) returning id into conv;
  if new.created_by is not null then
    insert into public.community_members (community_id, user_id, role, status)
    values (new.id, new.created_by, 'owner', 'active')
    on conflict (community_id, user_id) do nothing;
  end if;
  perform set_config('app.internal', prev, true);
  return new;
end $$;
drop trigger if exists trg_community_after_insert on public.communities;
create trigger trg_community_after_insert after insert on public.communities
  for each row execute function public.after_community_insert();

-- ---------- Community membership ------------------------------------
create or replace function public.before_member_insert()
returns trigger language plpgsql security definer set search_path = public as $$
declare c record;
begin
  if private.is_internal() then return new; end if;
  select visibility, requires_approval, removed_at into c from public.communities where id = new.community_id;
  if not found or c.removed_at is not null then
    raise exception 'NOT_FOUND: community not found' using errcode = 'P0001';
  end if;
  if c.visibility = 'hidden' then
    raise exception 'INVITE_ONLY: this community can only be joined with an invite link' using errcode = 'P0001';
  end if;
  if not private.can_post(auth.uid()) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot join communities right now' using errcode = 'P0001';
  end if;
  perform private.enforce_rate_limit(auth.uid(), 'join_community', 30, interval '1 hour');
  new.user_id := auth.uid();
  new.role := 'member';
  new.joined_at := now();
  new.status := case when c.visibility = 'private' or c.requires_approval then 'pending' else 'active' end;
  return new;
end $$;
drop trigger if exists trg_member_before_insert on public.community_members;
create trigger trg_member_before_insert before insert on public.community_members
  for each row execute function public.before_member_insert();

create or replace function public.block_member_update()
returns trigger language plpgsql as $$
begin
  if private.is_internal() then return new; end if;
  raise exception 'FORBIDDEN: use the membership functions to change roles or status' using errcode = 'P0001';
end $$;
drop trigger if exists trg_member_before_update on public.community_members;
create trigger trg_member_before_update before update on public.community_members
  for each row execute function public.block_member_update();

create or replace function public.after_member_change()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  cid uuid := coalesce(new.community_id, old.community_id);
  conv uuid;
  admin_id uuid;
  cname text;
  prev text := coalesce(current_setting('app.internal', true), '');
begin
  perform set_config('app.internal', 'on', true);
  update public.communities
     set member_count = (select count(*) from public.community_members
                          where community_id = cid and status = 'active')
   where id = cid;

  select id into conv from public.conversations where community_id = cid;
  select name into cname from public.communities where id = cid;

  if tg_op in ('INSERT','UPDATE') and new.status = 'active' then
    if conv is not null then
      insert into public.conversation_participants (conversation_id, user_id, status)
      values (conv, new.user_id, 'active')
      on conflict (conversation_id, user_id) do update set status = 'active';
    end if;
  elsif conv is not null then
    update public.conversation_participants set status = 'left'
     where conversation_id = conv and user_id = coalesce(new.user_id, old.user_id);
  end if;

  if tg_op = 'INSERT' and new.status = 'pending' then
    for admin_id in select user_id from public.community_members
                     where community_id = cid and status = 'active' and role in ('owner','admin','moderator') loop
      perform private.notify_user(admin_id, 'join_request', new.user_id, 'community', cid,
                                 jsonb_build_object('community_name', cname));
    end loop;
  elsif tg_op = 'UPDATE' and old.status = 'pending' and new.status = 'active' then
    perform private.notify_user(new.user_id, 'join_approved', auth.uid(), 'community', cid,
                               jsonb_build_object('community_name', cname));
  end if;

  perform set_config('app.internal', prev, true);
  return coalesce(new, old);
end $$;
drop trigger if exists trg_member_after on public.community_members;
create trigger trg_member_after after insert or update or delete on public.community_members
  for each row execute function public.after_member_change();

-- ---------- Posts ---------------------------------------------------
create or replace function public.before_post()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    if private.is_internal() then return new; end if;
    new.author_id := auth.uid();
    if not private.can_post(new.author_id) then
      raise exception 'ACCOUNT_RESTRICTED: your account cannot post right now' using errcode = 'P0001';
    end if;
    perform private.enforce_rate_limit(new.author_id, 'post', 10, interval '10 minutes');
    if private.contains_blocked_link(new.body) then
      raise exception 'BLOCKED_LINK: this post contains a link that is not allowed' using errcode = 'P0001';
    end if;
    if new.city_id is null and new.community_id is null then
      select city_id into new.city_id from public.profiles where id = new.author_id;
    end if;
    if new.community_id is not null then
      select city_id into new.city_id from public.communities where id = new.community_id;
    end if;
    new.is_pinned := false;
    new.comment_count := 0;
    new.reaction_count := 0;
    new.is_demo := false;
    new.removed_at := null;
    new.removed_reason := null;
    new.edited_at := null;
    return new;
  end if;
  -- UPDATE
  if private.is_internal() then return new; end if;
  new.id := old.id;
  new.author_id := old.author_id;
  new.community_id := old.community_id;
  new.comment_count := old.comment_count;
  new.reaction_count := old.reaction_count;
  new.is_demo := old.is_demo;
  new.created_at := old.created_at;
  new.shared_post_id := old.shared_post_id;
  if not private.is_staff(auth.uid()) then
    new.removed_at := old.removed_at;
    new.removed_reason := old.removed_reason;
  end if;
  if new.is_pinned is distinct from old.is_pinned
     and not (old.community_id is not null and private.can_moderate_community(old.community_id, auth.uid())) then
    new.is_pinned := old.is_pinned;
  end if;
  if new.body is distinct from old.body then
    if auth.uid() <> old.author_id then new.body := old.body;
    else
      if private.contains_blocked_link(new.body) then
        raise exception 'BLOCKED_LINK: this post contains a link that is not allowed' using errcode = 'P0001';
      end if;
      new.edited_at := now();
    end if;
  end if;
  if new.visibility is distinct from old.visibility and auth.uid() <> old.author_id then
    new.visibility := old.visibility;
  end if;
  return new;
end $$;
drop trigger if exists trg_post_before on public.posts;
create trigger trg_post_before before insert or update on public.posts
  for each row execute function public.before_post();

-- ---------- Comments ------------------------------------------------
create or replace function public.before_comment()
returns trigger language plpgsql security definer set search_path = public as $$
declare p record;
begin
  if tg_op = 'UPDATE' then
    if private.is_internal() then return new; end if;
    new.id := old.id; new.post_id := old.post_id; new.author_id := old.author_id;
    new.parent_id := old.parent_id; new.is_demo := old.is_demo; new.created_at := old.created_at;
    if not private.is_staff(auth.uid()) then new.removed_at := old.removed_at; end if;
    if new.body is distinct from old.body and auth.uid() <> old.author_id then new.body := old.body; end if;
    return new;
  end if;
  if private.is_internal() then return new; end if;
  new.author_id := auth.uid();
  new.is_demo := false;
  new.removed_at := null;
  if not private.can_post(new.author_id) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot comment right now' using errcode = 'P0001';
  end if;
  select author_id, community_id into p from public.posts where id = new.post_id;
  if private.is_blocked_between(new.author_id, p.author_id) then
    raise exception 'BLOCKED: you cannot comment on this post' using errcode = 'P0001';
  end if;
  if p.community_id is not null and not private.is_community_member(p.community_id, new.author_id) then
    raise exception 'MEMBERS_ONLY: join the community to comment' using errcode = 'P0001';
  end if;
  if private.contains_blocked_link(new.body) then
    raise exception 'BLOCKED_LINK: this comment contains a link that is not allowed' using errcode = 'P0001';
  end if;
  perform private.enforce_rate_limit(new.author_id, 'comment', 30, interval '5 minutes');
  return new;
end $$;
drop trigger if exists trg_comment_before on public.comments;
create trigger trg_comment_before before insert or update on public.comments
  for each row execute function public.before_comment();

create or replace function public.after_comment()
returns trigger language plpgsql security definer set search_path = public as $$
declare post_author uuid; parent_author uuid; prev text := coalesce(current_setting('app.internal', true), '');
begin
  -- counters are protected columns: update them as a trusted internal write
  perform set_config('app.internal', 'on', true);
  if tg_op = 'INSERT' then
    update public.posts set comment_count = comment_count + 1 where id = new.post_id
      returning author_id into post_author;
    perform private.notify_user(post_author, 'comment', new.author_id, 'post', new.post_id,
                               jsonb_build_object('comment_id', new.id, 'excerpt', left(new.body, 120)));
    if new.parent_id is not null then
      select author_id into parent_author from public.comments where id = new.parent_id;
      if parent_author is distinct from post_author then
        perform private.notify_user(parent_author, 'reply', new.author_id, 'post', new.post_id,
                                   jsonb_build_object('comment_id', new.id, 'excerpt', left(new.body, 120)));
      end if;
    end if;
  elsif tg_op = 'DELETE' then
    update public.posts set comment_count = greatest(comment_count - 1, 0) where id = old.post_id;
  end if;
  perform set_config('app.internal', prev, true);
  return coalesce(new, old);
end $$;
drop trigger if exists trg_comment_after on public.comments;
create trigger trg_comment_after after insert or delete on public.comments
  for each row execute function public.after_comment();

-- ---------- Reactions -----------------------------------------------
create or replace function public.before_reaction()
returns trigger language plpgsql security definer set search_path = public as $$
declare a uuid;
begin
  if private.is_internal() then return new; end if;
  new.user_id := auth.uid();
  if not private.can_post(new.user_id) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot react right now' using errcode = 'P0001';
  end if;
  select author_id into a from public.posts where id = new.post_id;
  if private.is_blocked_between(new.user_id, a) then
    raise exception 'BLOCKED: you cannot react to this post' using errcode = 'P0001';
  end if;
  if tg_op = 'INSERT' then
    perform private.enforce_rate_limit(new.user_id, 'reaction', 120, interval '10 minutes');
  end if;
  return new;
end $$;
drop trigger if exists trg_reaction_before on public.reactions;
create trigger trg_reaction_before before insert or update on public.reactions
  for each row execute function public.before_reaction();

create or replace function public.after_reaction()
returns trigger language plpgsql security definer set search_path = public as $$
declare a uuid; prev text := coalesce(current_setting('app.internal', true), '');
begin
  perform set_config('app.internal', 'on', true);
  if tg_op = 'INSERT' then
    update public.posts set reaction_count = reaction_count + 1 where id = new.post_id returning author_id into a;
    if not exists (select 1 from public.notifications
                    where user_id = a and type = 'reaction' and actor_id = new.user_id and entity_id = new.post_id) then
      perform private.notify_user(a, 'reaction', new.user_id, 'post', new.post_id, jsonb_build_object('reaction', new.type));
    end if;
  elsif tg_op = 'DELETE' then
    update public.posts set reaction_count = greatest(reaction_count - 1, 0) where id = old.post_id;
  end if;
  perform set_config('app.internal', prev, true);
  return coalesce(new, old);
end $$;
drop trigger if exists trg_reaction_after on public.reactions;
create trigger trg_reaction_after after insert or delete on public.reactions
  for each row execute function public.after_reaction();

-- ---------- Messaging -----------------------------------------------
create or replace function public.before_message()
returns trigger language plpgsql security definer set search_path = public as $$
declare ctype public.conversation_type; other uuid; other_status public.participant_status;
begin
  if tg_op = 'UPDATE' then
    if private.is_internal() then return new; end if;
    if auth.uid() is distinct from old.sender_id then
      raise exception 'FORBIDDEN' using errcode = 'P0001';
    end if;
    new.id := old.id; new.conversation_id := old.conversation_id; new.sender_id := old.sender_id;
    new.created_at := old.created_at; new.is_demo := old.is_demo; new.reply_to_id := old.reply_to_id;
    if old.deleted_at is not null then return old; end if;
    if new.deleted_at is not null then new.body := null; new.deleted_at := now();
    elsif new.body is distinct from old.body then
      if private.contains_blocked_link(new.body) then
        raise exception 'BLOCKED_LINK: this message contains a link that is not allowed' using errcode = 'P0001';
      end if;
      new.edited_at := now();
    end if;
    return new;
  end if;

  if private.is_internal() then return new; end if;
  new.sender_id := auth.uid();
  new.is_demo := false; new.deleted_at := null; new.edited_at := null;
  if not private.can_post(new.sender_id) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot send messages right now' using errcode = 'P0001';
  end if;
  if not private.is_conversation_participant(new.conversation_id, new.sender_id, false) then
    raise exception 'NOT_A_PARTICIPANT: accept the message request first' using errcode = 'P0001';
  end if;
  select type into ctype from public.conversations where id = new.conversation_id;
  if ctype = 'direct' then
    select user_id, status into other, other_status from public.conversation_participants
     where conversation_id = new.conversation_id and user_id <> new.sender_id limit 1;
    if private.is_blocked_between(new.sender_id, other) or other_status = 'declined' then
      raise exception 'BLOCKED: you cannot message this person' using errcode = 'P0001';
    end if;
    -- While a request is pending, the requester may send at most 3 messages.
    if other_status = 'request' and (select count(*) from public.messages
         where conversation_id = new.conversation_id and sender_id = new.sender_id) >= 3 then
      raise exception 'REQUEST_PENDING: wait until your message request is accepted' using errcode = 'P0001';
    end if;
  end if;
  if private.contains_blocked_link(new.body) then
    raise exception 'BLOCKED_LINK: this message contains a link that is not allowed' using errcode = 'P0001';
  end if;
  perform private.enforce_rate_limit(new.sender_id, 'message', 60, interval '1 minute');
  return new;
end $$;
drop trigger if exists trg_message_before on public.messages;
create trigger trg_message_before before insert or update on public.messages
  for each row execute function public.before_message();

create or replace function public.after_message()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  update public.conversations set last_message_at = new.created_at where id = new.conversation_id;
  -- the sender has implicitly read up to their own message
  update public.conversation_participants set last_read_at = new.created_at
   where conversation_id = new.conversation_id and user_id = new.sender_id;
  return new;
end $$;
drop trigger if exists trg_message_after on public.messages;
create trigger trg_message_after after insert on public.messages
  for each row execute function public.after_message();

create or replace function public.protect_participant()
returns trigger language plpgsql as $$
begin
  if private.is_internal() then return new; end if;
  if auth.uid() is distinct from old.user_id then
    raise exception 'FORBIDDEN' using errcode = 'P0001';
  end if;
  new.conversation_id := old.conversation_id; new.user_id := old.user_id;
  new.role := old.role; new.status := old.status; new.joined_at := old.joined_at;
  return new;
end $$;
drop trigger if exists trg_participant_protect on public.conversation_participants;
create trigger trg_participant_protect before update on public.conversation_participants
  for each row execute function public.protect_participant();

-- ---------- Events --------------------------------------------------
create or replace function public.before_event()
returns trigger language plpgsql security definer set search_path = public as $$
declare c record;
begin
  if tg_op = 'INSERT' then
    if private.is_internal() then return new; end if;
    new.organizer_id := auth.uid();
    if not private.can_create(new.organizer_id) then
      raise exception 'ACCOUNT_RESTRICTED: your account cannot create events right now' using errcode = 'P0001';
    end if;
    if new.community_id is not null and not private.can_moderate_community(new.community_id, new.organizer_id) then
      raise exception 'FORBIDDEN: only community admins and moderators can create community events' using errcode = 'P0001';
    end if;
    perform private.enforce_rate_limit(new.organizer_id, 'create_event', 10, interval '1 day');
    if private.contains_blocked_link(new.description) then
      raise exception 'BLOCKED_LINK: this event contains a link that is not allowed' using errcode = 'P0001';
    end if;
    new.going_count := 0; new.interested_count := 0;
    new.is_featured := false; new.is_demo := false; new.removed_at := null;
  else
    if private.is_internal() then return new; end if;
    new.id := old.id; new.organizer_id := old.organizer_id; new.community_id := old.community_id;
    new.going_count := old.going_count; new.interested_count := old.interested_count;
    new.is_demo := old.is_demo; new.created_at := old.created_at;
    if not private.is_staff(auth.uid()) then
      new.is_featured := old.is_featured; new.removed_at := old.removed_at;
    end if;
  end if;
  -- Approximate coordinates from the city centroid when no venue pin is given.
  if new.city_id is not null and (new.lat is null or new.lng is null) and new.mode <> 'online' then
    select lat, lng into c from public.cities where id = new.city_id;
    new.lat := c.lat; new.lng := c.lng;
  end if;
  return new;
end $$;
drop trigger if exists trg_event_before on public.events;
create trigger trg_event_before before insert or update on public.events
  for each row execute function public.before_event();

-- Tell people going to / interested in an upcoming event when the organiser
-- cancels or deletes it. Account deletion notifies in delete_my_account()
-- (internal context, skipped here); moderation removals use removed_at.
create or replace function public.notify_event_cancelled()
returns trigger language plpgsql security definer set search_path = public as $$
declare ev public.events%rowtype; why text; a record;
begin
  if tg_op = 'UPDATE' then
    if not (old.status = 'scheduled' and new.status = 'cancelled') then return new; end if;
    ev := new; why := 'cancelled';
  else
    if private.is_internal() or old.status <> 'scheduled' then return old; end if;
    ev := old; why := 'deleted';
  end if;
  if ev.removed_at is null and coalesce(ev.ends_at, ev.starts_at + interval '6 hours') > now() then
    for a in select user_id from public.event_attendees
              where event_id = ev.id and status in ('going','interested') loop
      perform private.notify_user(a.user_id, 'event_cancelled', ev.organizer_id, 'event', ev.id,
                                  jsonb_build_object('event_title', ev.title, 'reason', why));
    end loop;
  end if;
  return coalesce(new, old);
end $$;
drop trigger if exists trg_event_cancelled_notify on public.events;
create trigger trg_event_cancelled_notify after update of status on public.events
  for each row execute function public.notify_event_cancelled();
-- BEFORE DELETE: attendee rows are removed by the cascade afterwards.
drop trigger if exists trg_event_deleted_notify on public.events;
create trigger trg_event_deleted_notify before delete on public.events
  for each row execute function public.notify_event_cancelled();

create or replace function public.before_rsvp()
returns trigger language plpgsql security definer set search_path = public as $$
declare e record; going integer;
begin
  if private.is_internal() then return new; end if;
  new.user_id := auth.uid();
  if new.status <> 'not_going' and not private.can_post(new.user_id) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot RSVP right now' using errcode = 'P0001';
  end if;
  select status, capacity, starts_at, ends_at, removed_at into e from public.events where id = new.event_id;
  if e.status = 'cancelled' or e.removed_at is not null then
    raise exception 'EVENT_UNAVAILABLE: this event is cancelled' using errcode = 'P0001';
  end if;
  if coalesce(e.ends_at, e.starts_at + interval '6 hours') < now() then
    raise exception 'EVENT_ENDED: this event has already ended' using errcode = 'P0001';
  end if;
  if new.status = 'going' and e.capacity is not null and (tg_op = 'INSERT' or old.status <> 'going') then
    select count(*) into going from public.event_attendees where event_id = new.event_id and status = 'going';
    if going >= e.capacity then
      raise exception 'EVENT_FULL: this event has reached its capacity' using errcode = 'P0001';
    end if;
  end if;
  if tg_op = 'INSERT' then
    perform private.enforce_rate_limit(new.user_id, 'rsvp', 60, interval '1 hour');
  end if;
  return new;
end $$;
drop trigger if exists trg_rsvp_before on public.event_attendees;
create trigger trg_rsvp_before before insert or update on public.event_attendees
  for each row execute function public.before_rsvp();

create or replace function public.after_rsvp()
returns trigger language plpgsql security definer set search_path = public as $$
declare eid uuid := coalesce(new.event_id, old.event_id); org uuid; etitle text;
        prev text := coalesce(current_setting('app.internal', true), '');
begin
  perform set_config('app.internal', 'on', true);
  update public.events set
    going_count = (select count(*) from public.event_attendees where event_id = eid and status = 'going'),
    interested_count = (select count(*) from public.event_attendees where event_id = eid and status = 'interested')
  where id = eid returning organizer_id, title into org, etitle;
  perform set_config('app.internal', prev, true);
  if tg_op = 'INSERT' and new.status = 'going' then
    perform private.notify_user(org, 'rsvp', new.user_id, 'event', eid, jsonb_build_object('event_title', etitle));
  end if;
  return coalesce(new, old);
end $$;
drop trigger if exists trg_rsvp_after on public.event_attendees;
create trigger trg_rsvp_after after insert or update or delete on public.event_attendees
  for each row execute function public.after_rsvp();

create or replace function public.before_event_comment()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if private.is_internal() then return new; end if;
  new.author_id := auth.uid(); new.is_demo := false; new.removed_at := null;
  if not private.can_post(new.author_id) then
    raise exception 'ACCOUNT_RESTRICTED: your account cannot comment right now' using errcode = 'P0001';
  end if;
  if private.contains_blocked_link(new.body) then
    raise exception 'BLOCKED_LINK: this comment contains a link that is not allowed' using errcode = 'P0001';
  end if;
  perform private.enforce_rate_limit(new.author_id, 'comment', 30, interval '5 minutes');
  return new;
end $$;
drop trigger if exists trg_event_comment_before on public.event_comments;
create trigger trg_event_comment_before before insert on public.event_comments
  for each row execute function public.before_event_comment();

-- ---------- Businesses ----------------------------------------------
create or replace function public.before_business()
returns trigger language plpgsql security definer set search_path = public as $$
declare c record;
begin
  if tg_op = 'INSERT' then
    if private.is_internal() then return new; end if;
    if not private.can_create(auth.uid()) then
      raise exception 'ACCOUNT_RESTRICTED' using errcode = 'P0001';
    end if;
    perform private.enforce_rate_limit(auth.uid(), 'submit_business', 5, interval '1 day');
    new.submitted_by := auth.uid();
    new.owner_id := auth.uid();
    new.status := case when private.is_staff(auth.uid()) then new.status else 'pending' end;
    new.is_verified := false; new.is_featured := false; new.is_demo := false;
  else
    if private.is_internal() then return new; end if;
    new.id := old.id; new.submitted_by := old.submitted_by; new.is_demo := old.is_demo;
    new.created_at := old.created_at;
    if not private.is_staff(auth.uid()) then
      new.status := old.status; new.is_verified := old.is_verified;
      new.is_featured := old.is_featured; new.owner_id := old.owner_id;
      -- material changes to an approved listing go back to review
      if old.status = 'approved' and (new.name, new.category, coalesce(new.description, ''), coalesce(new.website, ''),
            coalesce(new.instagram, ''), coalesce(new.address, ''), coalesce(new.phone, ''))
         is distinct from (old.name, old.category, coalesce(old.description, ''), coalesce(old.website, ''),
            coalesce(old.instagram, ''), coalesce(old.address, ''), coalesce(old.phone, '')) then
        new.status := 'pending';
      end if;
    end if;
  end if;
  if new.city_id is not null and (new.lat is null or new.lng is null) then
    select lat, lng into c from public.cities where id = new.city_id;
    new.lat := c.lat; new.lng := c.lng;
  end if;
  return new;
end $$;
drop trigger if exists trg_business_before on public.businesses;
create trigger trg_business_before before insert or update on public.businesses
  for each row execute function public.before_business();

-- ---------- Reports (DSA notice & action) ---------------------------
create or replace function public.before_report()
returns trigger language plpgsql security definer set search_path = public as $$
declare snap jsonb; owner uuid;
begin
  if tg_op = 'UPDATE' then
    if private.is_internal() then return new; end if;
    if not private.is_staff(auth.uid()) then raise exception 'FORBIDDEN' using errcode = 'P0001'; end if;
    new.reporter_id := old.reporter_id; new.target_type := old.target_type; new.target_id := old.target_id;
    new.snapshot := old.snapshot; new.created_at := old.created_at;
    return new;
  end if;
  if private.is_internal() then return new; end if;
  new.reporter_id := auth.uid();
  new.status := 'open'; new.assigned_to := null; new.resolution_note := null;
  perform private.enforce_rate_limit(new.reporter_id, 'report', 20, interval '1 hour');

  case new.target_type
    when 'post' then
      select author_id, jsonb_build_object('body', body, 'community_id', community_id, 'created_at', created_at)
        into owner, snap from public.posts where id = new.target_id;
    when 'comment' then
      select author_id, jsonb_build_object('body', body, 'post_id', post_id, 'created_at', created_at)
        into owner, snap from public.comments where id = new.target_id;
    when 'event_comment' then
      select author_id, jsonb_build_object('body', body, 'event_id', event_id, 'created_at', created_at)
        into owner, snap from public.event_comments where id = new.target_id;
    when 'message' then
      -- Only a participant can report a message; the snapshot is the
      -- reported message itself (secrecy of communications: moderators see
      -- only what the reporter chose to submit).
      if not exists (select 1 from public.messages m
                      where m.id = new.target_id
                        and private.is_conversation_participant(m.conversation_id, new.reporter_id)) then
        raise exception 'NOT_FOUND' using errcode = 'P0001';
      end if;
      select m.sender_id, jsonb_build_object('body', m.body, 'conversation_id', m.conversation_id, 'created_at', m.created_at,
               'attachments', coalesce((select jsonb_agg(a.storage_path) from public.message_attachments a where a.message_id = m.id), '[]'::jsonb))
        into owner, snap from public.messages m where m.id = new.target_id;
    when 'user' then
      select id, jsonb_build_object('username', username, 'display_name', display_name, 'bio', bio, 'avatar_url', avatar_url)
        into owner, snap from public.profiles where id = new.target_id;
    when 'community' then
      select created_by, jsonb_build_object('name', name, 'description', description, 'slug', slug)
        into owner, snap from public.communities where id = new.target_id;
    when 'event' then
      select organizer_id, jsonb_build_object('title', title, 'description', description, 'starts_at', starts_at)
        into owner, snap from public.events where id = new.target_id;
    when 'business' then
      select owner_id, jsonb_build_object('name', name, 'description', description, 'slug', slug)
        into owner, snap from public.businesses where id = new.target_id;
  end case;
  if snap is null then raise exception 'NOT_FOUND: reported item not found' using errcode = 'P0001'; end if;
  if owner = new.reporter_id then raise exception 'INVALID: you cannot report your own content' using errcode = 'P0001'; end if;
  new.target_user_id := owner;
  new.snapshot := snap;
  return new;
end $$;
drop trigger if exists trg_report_before on public.reports;
create trigger trg_report_before before insert or update on public.reports
  for each row execute function public.before_report();

create or replace function public.before_appeal()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'UPDATE' then
    if private.is_internal() then return new; end if;
    if not private.is_staff(auth.uid()) then raise exception 'FORBIDDEN' using errcode = 'P0001'; end if;
    return new;
  end if;
  if private.is_internal() then return new; end if;
  new.user_id := auth.uid(); new.status := 'open'; new.resolver_id := null; new.resolution_note := null; new.resolved_at := null;
  -- Internal complaint handling (DSA Art. 20) is open to the affected user
  -- AND to the person who filed the notice that led to the decision.
  if not exists (select 1 from public.moderation_actions ma
                  where ma.id = new.moderation_action_id
                    and (ma.target_user_id = new.user_id
                         or exists (select 1 from public.reports r
                                     where r.id = ma.report_id and r.reporter_id = new.user_id))) then
    raise exception 'NOT_FOUND: you can only appeal decisions about your own content or your own reports' using errcode = 'P0001';
  end if;
  perform private.enforce_rate_limit(new.user_id, 'appeal', 5, interval '1 day');
  return new;
end $$;
drop trigger if exists trg_appeal_before on public.appeals;
create trigger trg_appeal_before before insert or update on public.appeals
  for each row execute function public.before_appeal();

-- ---------- Misc ownership guards -----------------------------------
create or replace function public.force_owner_user_id()
returns trigger language plpgsql as $$
begin
  if private.is_internal() then return new; end if;
  new.user_id := auth.uid();
  return new;
end $$;
do $$
declare t text;
begin
  foreach t in array array['consent_records','push_tokens','saved_posts','profile_heritage'] loop
    execute format('drop trigger if exists trg_%1$s_owner on public.%1$s', t);
    execute format('create trigger trg_%1$s_owner before insert on public.%1$s
                    for each row execute function public.force_owner_user_id()', t);
  end loop;
end $$;

create or replace function public.before_feedback()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if private.is_internal() then return new; end if;
  new.user_id := auth.uid(); new.status := 'new';
  perform private.enforce_rate_limit(new.user_id, 'feedback', 10, interval '1 day');
  return new;
end $$;
drop trigger if exists trg_feedback_before on public.feedback;
create trigger trg_feedback_before before insert on public.feedback
  for each row execute function public.before_feedback();

create or replace function public.protect_notification()
returns trigger language plpgsql as $$
begin
  if private.is_internal() then return new; end if;
  new.id := old.id; new.user_id := old.user_id; new.type := old.type; new.actor_id := old.actor_id;
  new.entity_type := old.entity_type; new.entity_id := old.entity_id; new.data := old.data;
  new.created_at := old.created_at;
  return new;
end $$;
drop trigger if exists trg_notification_protect on public.notifications;
create trigger trg_notification_protect before update on public.notifications
  for each row execute function public.protect_notification();

-- ---------- Attachment rows disappear with unsent / removed messages ----
create or replace function public.after_message_erased()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  -- Unsent, removed or erased messages lose their images too. A photo-only
  -- message has no text, so the deletion timestamp is what counts (F-29).
  if (new.deleted_at is not null and old.deleted_at is null)
     or (new.body is null and old.body is not null) then
    delete from public.message_attachments where message_id = new.id;
  end if;
  return new;
end $$;
-- Invitations to private events: the invitee is told (type event_invite);
-- an organiser can send at most 100 invitations a day.
create or replace function public.notify_event_invite()
returns trigger language plpgsql security definer set search_path = public as $$
declare ev public.events%rowtype;
begin
  if private.is_internal() then return new; end if;
  perform private.enforce_rate_limit(auth.uid(), 'event_invite', 100, interval '1 day');
  select * into ev from public.events where id = new.event_id;
  if found and ev.removed_at is null and ev.status = 'scheduled' then
    perform private.notify_user(new.user_id, 'event_invite', new.invited_by, 'event', new.event_id,
                                jsonb_build_object('event_title', ev.title, 'starts_at', ev.starts_at));
  end if;
  return new;
end $$;
drop trigger if exists trg_event_invite_notify on public.event_invites;
create trigger trg_event_invite_notify after insert on public.event_invites
  for each row execute function public.notify_event_invite();

drop trigger if exists trg_message_erased on public.messages;
create trigger trg_message_erased after update of body, deleted_at on public.messages
  for each row execute function public.after_message_erased();

-- ---------- Blocked links on every user-editable text / URL field -------
-- (posts, comments on insert and messages are also checked in their own
-- triggers; these cover profile/community/event/business fields, group
-- titles and comment edits)
do $$
declare r record;
begin
  for r in select * from (values
      ('profiles',      'insert or update', array['display_name','bio']),
      ('communities',   'insert or update', array['name','tagline','description','rules']),
      ('events',        'insert or update', array['title','description','venue_name','online_url','ticket_url']),
      ('businesses',    'insert or update', array['name','description','website','instagram','address']),
      ('conversations', 'insert or update', array['title']),
      ('comments',      'update',           array['body']),
      ('announcements', 'insert or update', array['title','body'])
    ) as t(tbl, ops, cols)
  loop
    execute format('drop trigger if exists trg_%1$s_links on public.%1$s', r.tbl);
    execute format('create trigger trg_%1$s_links before %2$s on public.%1$s
                    for each row execute function private.reject_blocked_links(%3$s)',
                   r.tbl, r.ops, (select string_agg(quote_literal(c), ', ') from unnest(r.cols) c));
  end loop;
end $$;
