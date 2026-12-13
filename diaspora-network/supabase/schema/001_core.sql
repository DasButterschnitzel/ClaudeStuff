-- =====================================================================
-- 001_core.sql — extensions, enums, reference data, core tables
-- Target: Supabase Postgres 15+ (Lovable Cloud)
-- Principle: every table has RLS enabled (see 002_rls.sql); no table is
-- readable or writable without an explicit policy.
-- =====================================================================

create extension if not exists pg_trgm with schema extensions;

-- ---------- Enums ----------------------------------------------------
do $$ begin
  create type public.app_role as enum ('user','moderator','admin','super_admin');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.community_visibility as enum ('public','private','hidden');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.community_role as enum ('owner','admin','moderator','member');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.membership_status as enum ('active','pending','banned');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.post_visibility as enum ('public','followers','community');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.conversation_type as enum ('direct','group','community');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.participant_status as enum ('active','request','left','declined');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.event_visibility as enum ('public','community','private');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.event_mode as enum ('in_person','online','hybrid');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.rsvp_status as enum ('going','interested','not_going');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.report_status as enum ('open','in_review','actioned','dismissed');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.report_target as enum ('user','post','comment','message','community','event','event_comment','business');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.report_reason as enum (
    'harassment','hate','spam','scam','impersonation','violence','sexual_content',
    'child_safety','self_harm','illegal','privacy','misinformation','other');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.moderation_action_type as enum (
    'warn','remove_content','restore_content','restrict','suspend','ban','lift_restriction','dismiss_report');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.appeal_status as enum ('open','upheld','reversed');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.business_status as enum ('pending','approved','rejected','suspended');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.account_status as enum ('active','restricted','suspended','banned');
exception when duplicate_object then null; end $$;

-- ---------- Reference data: cities (approximate public centroids) ---
create table if not exists public.cities (
  id            text primary key,                 -- slug, e.g. 'berlin'
  name          text not null,
  country_code  char(2) not null,
  lat           double precision not null,
  lng           double precision not null,
  timezone      text not null default 'Europe/Berlin',
  is_launch_city boolean not null default false,
  created_at    timestamptz not null default now()
);
create index if not exists cities_country_idx on public.cities(country_code);

-- ---------- Profiles ------------------------------------------------
create table if not exists public.profiles (
  id                 uuid primary key references auth.users(id) on delete cascade,
  username           text not null unique
                     check (username ~ '^[a-z0-9_.]{3,30}$'),   -- always lowercase
  display_name       text not null check (char_length(display_name) between 1 and 60),
  bio                text check (char_length(bio) <= 500),
  avatar_url         text,
  cover_url          text,
  city_id            text references public.cities(id) on delete set null,
  languages          text[] not null default '{}',
  interests          text[] not null default '{}',
  profile_visibility text not null default 'members'
                     check (profile_visibility in ('public','members')),
  is_verified        boolean not null default false,   -- set by admins only
  is_demo            boolean not null default false,   -- synthetic demo data flag
  age_confirmed_at   timestamptz,                      -- 18+ self-declaration
  onboarding_completed boolean not null default false,
  referred_by        uuid references public.profiles(id) on delete set null,
  created_at         timestamptz not null default now(),
  updated_at         timestamptz not null default now()
);
create index if not exists profiles_city_idx on public.profiles(city_id);
create index if not exists profiles_username_trgm on public.profiles using gin (username extensions.gin_trgm_ops);
create index if not exists profiles_display_trgm on public.profiles using gin (display_name extensions.gin_trgm_ops);

-- Per-user privacy & notification preferences (1:1)
create table if not exists public.user_settings (
  user_id                     uuid primary key references public.profiles(id) on delete cascade,
  dm_policy                   text not null default 'requests'
                              check (dm_policy in ('everyone','requests','following_only')),
  show_read_receipts          boolean not null default true,
  show_typing                 boolean not null default true,
  discoverable                boolean not null default true,   -- appear in people search
  event_attendance_visibility text not null default 'attendees'
                              check (event_attendance_visibility in ('everyone','attendees','only_me')),
  notify_push                 jsonb not null default '{"messages":true,"follows":true,"comments":true,"reactions":false,"events":true,"communities":true}'::jsonb,
  notify_email                jsonb not null default '{"product":false,"safety":true}'::jsonb,
  locale                      text not null default 'en',
  theme                       text not null default 'system' check (theme in ('system','light','dark')),
  reduced_motion              boolean not null default false,
  last_active_at              timestamptz,                     -- private; used for aggregate DAU/WAU only
  updated_at                  timestamptz not null default now()
);

-- Voluntary cultural / heritage affiliations (e.g. "Ghanaian", "Afro-German").
-- Potentially special-category data under GDPR Art. 9 (may reveal ethnic
-- origin): kept out of `profiles`, stored only after explicit consent
-- (consent_records.purpose = 'heritage_affiliations'), private by default,
-- never used for ad targeting or recommendations without consent.
create table if not exists public.profile_heritage (
  user_id    uuid primary key references public.profiles(id) on delete cascade,
  tags       text[] not null default '{}' check (cardinality(tags) <= 10),
  visibility text not null default 'private' check (visibility in ('private','members','public')),
  updated_at timestamptz not null default now()
);

-- Platform roles live in their own table (never on profiles) to avoid
-- privilege escalation through profile updates.
create table if not exists public.user_roles (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references auth.users(id) on delete cascade,
  role       public.app_role not null,
  granted_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  unique (user_id, role)
);

create table if not exists public.account_restrictions (
  user_id    uuid primary key references public.profiles(id) on delete cascade,
  status     public.account_status not null default 'active',
  until      timestamptz,
  reason     text,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

-- ---------- Social graph -------------------------------------------
create table if not exists public.follows (
  follower_id uuid not null references public.profiles(id) on delete cascade,
  followee_id uuid not null references public.profiles(id) on delete cascade,
  created_at  timestamptz not null default now(),
  primary key (follower_id, followee_id),
  check (follower_id <> followee_id)
);
create index if not exists follows_followee_idx on public.follows(followee_id);

create table if not exists public.blocks (
  blocker_id uuid not null references public.profiles(id) on delete cascade,
  blocked_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  check (blocker_id <> blocked_id)
);
create index if not exists blocks_blocked_idx on public.blocks(blocked_id);

-- ---------- Communities ---------------------------------------------
create table if not exists public.communities (
  id               uuid primary key default gen_random_uuid(),
  slug             text not null unique check (slug ~ '^[a-z0-9-]{3,60}$'),
  name             text not null check (char_length(name) between 3 and 80),
  tagline          text check (char_length(tagline) <= 140),
  description      text check (char_length(description) <= 4000),
  category         text not null default 'other' check (category in (
                     'city','country','culture','university','professional','creative','sports',
                     'food','music','newcomers','family','business','language','faith','other')),
  visibility       public.community_visibility not null default 'public',
  requires_approval boolean not null default false,
  city_id          text references public.cities(id) on delete set null,
  country_code     char(2),
  avatar_url       text,
  cover_url        text,
  rules            text check (char_length(rules) <= 4000),
  created_by       uuid references public.profiles(id) on delete set null,
  member_count     integer not null default 0,
  is_verified      boolean not null default false,
  is_demo          boolean not null default false,
  removed_at       timestamptz,
  created_at       timestamptz not null default now(),
  updated_at       timestamptz not null default now()
);
create index if not exists communities_city_idx on public.communities(city_id);
create index if not exists communities_category_idx on public.communities(category);
create index if not exists communities_name_trgm on public.communities using gin (name extensions.gin_trgm_ops);

create table if not exists public.community_members (
  community_id uuid not null references public.communities(id) on delete cascade,
  user_id      uuid not null references public.profiles(id) on delete cascade,
  role         public.community_role not null default 'member',
  status       public.membership_status not null default 'active',
  -- Membership of e.g. faith or heritage communities can reveal special-
  -- category data: members can hide their membership from member lists.
  is_hidden    boolean not null default false,
  joined_at    timestamptz not null default now(),
  primary key (community_id, user_id)
);
create index if not exists community_members_user_idx on public.community_members(user_id);

create table if not exists public.community_invites (
  id           uuid primary key default gen_random_uuid(),
  community_id uuid not null references public.communities(id) on delete cascade,
  code         text not null unique default substr(md5(gen_random_uuid()::text), 1, 18),
  created_by   uuid references public.profiles(id) on delete set null,
  expires_at   timestamptz,
  max_uses     integer check (max_uses is null or max_uses > 0),
  uses         integer not null default 0,
  created_at   timestamptz not null default now()
);

-- ---------- Posts, comments, reactions ------------------------------
create table if not exists public.posts (
  id             uuid primary key default gen_random_uuid(),
  author_id      uuid not null references public.profiles(id) on delete cascade,
  community_id   uuid references public.communities(id) on delete cascade,
  body           text not null default '' check (char_length(body) <= 5000),
  visibility     public.post_visibility not null default 'public',
  city_id        text references public.cities(id) on delete set null,
  shared_post_id uuid references public.posts(id) on delete set null,
  event_id       uuid,  -- FK added after events table
  is_pinned      boolean not null default false,
  comment_count  integer not null default 0,
  reaction_count integer not null default 0,
  is_demo        boolean not null default false,
  removed_at     timestamptz,
  removed_reason text,
  created_at     timestamptz not null default now(),
  updated_at     timestamptz not null default now(),
  edited_at      timestamptz,
  check ((visibility = 'community') = (community_id is not null))
);
create index if not exists posts_created_idx on public.posts(created_at desc);
create index if not exists posts_author_idx on public.posts(author_id, created_at desc);
create index if not exists posts_community_idx on public.posts(community_id, created_at desc);
create index if not exists posts_city_idx on public.posts(city_id, created_at desc);

create table if not exists public.post_media (
  id           uuid primary key default gen_random_uuid(),
  post_id      uuid not null references public.posts(id) on delete cascade,
  storage_path text not null,            -- bucket 'post-media'
  width        integer,
  height       integer,
  alt_text     text check (char_length(alt_text) <= 300),
  position     smallint not null default 0,
  created_at   timestamptz not null default now()
);
create index if not exists post_media_post_idx on public.post_media(post_id);

create table if not exists public.comments (
  id         uuid primary key default gen_random_uuid(),
  post_id    uuid not null references public.posts(id) on delete cascade,
  author_id  uuid not null references public.profiles(id) on delete cascade,
  parent_id  uuid references public.comments(id) on delete set null,  -- replies survive a deleted parent
  body       text not null check (char_length(body) between 1 and 2000),
  is_demo    boolean not null default false,
  removed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists comments_post_idx on public.comments(post_id, created_at);

create table if not exists public.reactions (
  post_id    uuid not null references public.posts(id) on delete cascade,
  user_id    uuid not null references public.profiles(id) on delete cascade,
  type       text not null default 'love' check (type in ('love','fire','laugh','clap','pray','wow')),
  created_at timestamptz not null default now(),
  primary key (post_id, user_id)
);

create table if not exists public.saved_posts (
  user_id    uuid not null references public.profiles(id) on delete cascade,
  post_id    uuid not null references public.posts(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, post_id)
);

-- ---------- Messaging -----------------------------------------------
create table if not exists public.conversations (
  id              uuid primary key default gen_random_uuid(),
  type            public.conversation_type not null,
  title           text check (char_length(title) <= 80),
  avatar_url      text,
  community_id    uuid unique references public.communities(id) on delete cascade,
  created_by      uuid references public.profiles(id) on delete set null,
  last_message_at timestamptz,
  created_at      timestamptz not null default now(),
  check ((type = 'community') = (community_id is not null))
);

create table if not exists public.conversation_participants (
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  user_id         uuid not null references public.profiles(id) on delete cascade,
  role            text not null default 'member' check (role in ('owner','admin','member')),
  status          public.participant_status not null default 'active',
  last_read_at    timestamptz,
  muted_until     timestamptz,
  joined_at       timestamptz not null default now(),
  primary key (conversation_id, user_id)
);
create index if not exists conv_participants_user_idx on public.conversation_participants(user_id, status);

create table if not exists public.messages (
  id              uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id       uuid references public.profiles(id) on delete set null,
  body            text check (char_length(body) <= 4000),
  reply_to_id     uuid references public.messages(id) on delete set null,
  is_demo         boolean not null default false,
  created_at      timestamptz not null default now(),
  edited_at       timestamptz,
  deleted_at      timestamptz
);
create index if not exists messages_conv_idx on public.messages(conversation_id, created_at desc);

create table if not exists public.message_attachments (
  id           uuid primary key default gen_random_uuid(),
  message_id   uuid not null references public.messages(id) on delete cascade,
  storage_path text not null,             -- bucket 'chat-media', path '<conversation_id>/<file>'
  mime_type    text not null check (mime_type in ('image/jpeg','image/png','image/webp','image/gif')),
  width        integer,
  height       integer,
  created_at   timestamptz not null default now()
);
create index if not exists message_attachments_msg_idx on public.message_attachments(message_id);

-- ---------- Events --------------------------------------------------
create table if not exists public.events (
  id                  uuid primary key default gen_random_uuid(),
  title               text not null check (char_length(title) between 3 and 120),
  description         text check (char_length(description) <= 6000),
  cover_url           text,
  category            text not null default 'meetup' check (category in (
                        'meetup','party','festival','food','culture','professional','business','sports',
                        'students','language','faith','family','online','other')),
  starts_at           timestamptz not null,
  ends_at             timestamptz,
  timezone            text not null default 'Europe/Berlin',
  mode                public.event_mode not null default 'in_person',
  venue_name          text check (char_length(venue_name) <= 160),
  address             text check (char_length(address) <= 300),
  city_id             text references public.cities(id) on delete set null,
  lat                 double precision,
  lng                 double precision,
  online_url          text check (online_url is null or online_url ~* '^https://'),
  ticket_url          text check (ticket_url is null or ticket_url ~* '^https://'),
  price_info          text check (char_length(price_info) <= 120),
  capacity            integer check (capacity is null or capacity > 0),
  community_id        uuid references public.communities(id) on delete cascade,
  organizer_id        uuid references public.profiles(id) on delete set null,
  visibility          public.event_visibility not null default 'public',
  attendee_visibility text not null default 'attendees'
                      check (attendee_visibility in ('public','attendees','organizer_only')),
  status              text not null default 'scheduled' check (status in ('scheduled','cancelled')),
  going_count         integer not null default 0,
  interested_count    integer not null default 0,
  is_featured         boolean not null default false,   -- paid/promoted: must be labelled "Promoted"
  is_demo             boolean not null default false,
  removed_at          timestamptz,
  created_at          timestamptz not null default now(),
  updated_at          timestamptz not null default now(),
  check (ends_at is null or ends_at >= starts_at),
  check (visibility <> 'community' or community_id is not null)
);
create index if not exists events_starts_idx on public.events(starts_at);
create index if not exists events_city_idx on public.events(city_id, starts_at);
create index if not exists events_community_idx on public.events(community_id, starts_at);
create index if not exists events_title_trgm on public.events using gin (title extensions.gin_trgm_ops);

do $$ begin
  alter table public.posts add constraint posts_event_fk
    foreign key (event_id) references public.events(id) on delete set null;
exception when duplicate_object then null; end $$;

create table if not exists public.event_attendees (
  event_id   uuid not null references public.events(id) on delete cascade,
  user_id    uuid not null references public.profiles(id) on delete cascade,
  status     public.rsvp_status not null default 'going',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (event_id, user_id)
);
create index if not exists event_attendees_user_idx on public.event_attendees(user_id);

create table if not exists public.event_invites (
  event_id   uuid not null references public.events(id) on delete cascade,
  user_id    uuid not null references public.profiles(id) on delete cascade,
  invited_by uuid references public.profiles(id) on delete set null,
  created_at timestamptz not null default now(),
  primary key (event_id, user_id)
);

create table if not exists public.event_comments (
  id         uuid primary key default gen_random_uuid(),
  event_id   uuid not null references public.events(id) on delete cascade,
  author_id  uuid not null references public.profiles(id) on delete cascade,
  body       text not null check (char_length(body) between 1 and 2000),
  is_demo    boolean not null default false,
  removed_at timestamptz,
  created_at timestamptz not null default now()
);
create index if not exists event_comments_event_idx on public.event_comments(event_id, created_at);

-- ---------- Business directory (basic, moderated) -------------------
create table if not exists public.businesses (
  id            uuid primary key default gen_random_uuid(),
  slug          text not null unique check (slug ~ '^[a-z0-9-]{3,80}$'),
  name          text not null check (char_length(name) between 2 and 120),
  category      text not null check (category in (
                  'restaurant','grocery','hair_beauty','barber','fashion','events','photography',
                  'music','professional_services','community_org','church_faith','health','other')),
  description   text check (char_length(description) <= 3000),
  city_id       text references public.cities(id) on delete set null,
  address       text check (char_length(address) <= 300),
  lat           double precision,
  lng           double precision,
  phone         text check (char_length(phone) <= 40),
  website       text check (website is null or website ~* '^https?://'),
  instagram     text check (char_length(instagram) <= 60),
  opening_hours jsonb,
  logo_url      text,
  cover_url     text,
  owner_id      uuid references public.profiles(id) on delete set null,
  submitted_by  uuid references public.profiles(id) on delete set null,
  status        public.business_status not null default 'pending',
  is_verified   boolean not null default false,
  is_featured   boolean not null default false,   -- paid placement: must be labelled "Sponsored"
  is_demo       boolean not null default false,
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now()
);
create index if not exists businesses_city_idx on public.businesses(city_id, status);
create index if not exists businesses_name_trgm on public.businesses using gin (name extensions.gin_trgm_ops);

-- ---------- Notifications & push ------------------------------------
create table if not exists public.notifications (
  id          uuid primary key default gen_random_uuid(),
  user_id     uuid not null references public.profiles(id) on delete cascade,
  type        text not null,  -- follow, comment, reply, reaction, join_request, join_approved, rsvp, moderation, report_update, announcement, message_request, group_invite, group_added, event_cancelled, event_invite, community_ownership, business_review, appeal_decision
  actor_id    uuid references public.profiles(id) on delete set null,
  entity_type text,
  entity_id   uuid,
  data        jsonb not null default '{}'::jsonb,
  read_at     timestamptz,
  created_at  timestamptz not null default now()
);
create index if not exists notifications_user_idx on public.notifications(user_id, created_at desc);

create table if not exists public.push_tokens (
  id           uuid primary key default gen_random_uuid(),
  user_id      uuid not null references public.profiles(id) on delete cascade,
  token        text not null unique,
  platform     text not null check (platform in ('android','web')),
  created_at   timestamptz not null default now(),
  last_seen_at timestamptz not null default now()
);
create index if not exists push_tokens_user_idx on public.push_tokens(user_id);

-- ---------- Trust & safety ------------------------------------------
create table if not exists public.reports (
  id               uuid primary key default gen_random_uuid(),
  reporter_id      uuid references public.profiles(id) on delete set null,
  target_type      public.report_target not null,
  target_id        uuid not null,
  target_user_id   uuid references public.profiles(id) on delete set null,
  reason           public.report_reason not null,
  details          text check (char_length(details) <= 2000),
  illegal_content_notice boolean not null default false,   -- DSA Art. 16 notice
  snapshot         jsonb,                                   -- evidence copy at report time
  status           public.report_status not null default 'open',
  assigned_to      uuid references public.profiles(id) on delete set null,
  resolution_note  text,
  created_at       timestamptz not null default now(),
  updated_at       timestamptz not null default now()
);
create index if not exists reports_status_idx on public.reports(status, created_at);
create index if not exists reports_target_idx on public.reports(target_type, target_id);

create table if not exists public.moderation_actions (
  id             uuid primary key default gen_random_uuid(),
  moderator_id   uuid references public.profiles(id) on delete set null,
  action         public.moderation_action_type not null,
  target_type    public.report_target not null,
  target_id      uuid not null,
  target_user_id uuid references public.profiles(id) on delete set null,
  report_id      uuid references public.reports(id) on delete set null,
  policy_ground  text not null,        -- which guideline was violated (DSA Art. 17 statement of reasons)
  reason         text not null,        -- human-readable explanation shown to the user
  automated      boolean not null default false,
  expires_at     timestamptz,
  created_at     timestamptz not null default now()
);
create index if not exists moderation_actions_target_user_idx on public.moderation_actions(target_user_id, created_at desc);

create table if not exists public.appeals (
  id                   uuid primary key default gen_random_uuid(),
  moderation_action_id uuid not null references public.moderation_actions(id) on delete cascade,
  user_id              uuid not null references public.profiles(id) on delete cascade,
  body                 text not null check (char_length(body) between 10 and 3000),
  status               public.appeal_status not null default 'open',
  resolver_id          uuid references public.profiles(id) on delete set null,
  resolution_note      text,
  created_at           timestamptz not null default now(),
  resolved_at          timestamptz,
  unique (moderation_action_id, user_id)
);

create table if not exists public.blocked_domains (
  domain     text primary key,
  reason     text,
  created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
  id          bigint generated always as identity primary key,
  actor_id    uuid,
  action      text not null,
  entity_type text,
  entity_id   text,
  details     jsonb not null default '{}'::jsonb,
  created_at  timestamptz not null default now()
);
create index if not exists audit_logs_created_idx on public.audit_logs(created_at desc);

-- ---------- Consent, flags, announcements, feedback -----------------
create table if not exists public.consent_records (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles(id) on delete cascade,
  purpose    text not null check (purpose in (
               'terms','privacy','age_18_plus','heritage_affiliations','push_notifications',
               'marketing_email','analytics')),
  version    text not null,
  granted    boolean not null,
  source     text not null default 'web' check (source in ('web','android')),
  created_at timestamptz not null default now()
);
create index if not exists consent_records_user_idx on public.consent_records(user_id, purpose, created_at desc);

create table if not exists public.feature_flags (
  key         text primary key check (key ~ '^[a-z0-9_]{2,60}$'),
  enabled     boolean not null default false,
  description text,
  updated_by  uuid references auth.users(id) on delete set null,
  updated_at  timestamptz not null default now()
);

create table if not exists public.announcements (
  id         uuid primary key default gen_random_uuid(),
  title      text not null check (char_length(title) <= 120),
  body       text not null check (char_length(body) <= 2000),
  city_id    text references public.cities(id) on delete set null,  -- null = everyone
  starts_at  timestamptz not null default now(),
  ends_at    timestamptz,
  is_active  boolean not null default true,
  created_by uuid references public.profiles(id) on delete set null,
  created_at timestamptz not null default now()
);

create table if not exists public.feedback (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid references public.profiles(id) on delete set null,
  category   text not null default 'general' check (category in ('general','bug','idea','safety','other')),
  body       text not null check (char_length(body) between 3 and 3000),
  page       text,
  status     text not null default 'new' check (status in ('new','triaged','done')),
  created_at timestamptz not null default now()
);

-- Simple, per-user action log used for rate limiting
create table if not exists public.rate_limit_events (
  id         bigint generated always as identity primary key,
  user_id    uuid not null,
  action     text not null,
  created_at timestamptz not null default now()
);
create index if not exists rate_limit_events_idx on public.rate_limit_events(user_id, action, created_at desc);
