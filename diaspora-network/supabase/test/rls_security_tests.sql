-- =====================================================================
-- rls_security_tests.sql — adversarial authorization tests.
-- Runs entirely inside ONE transaction and always ends with an exception
-- ("TEST RESULT: ...") so every row it created is rolled back. Safe to run
-- against a live database. Impersonation works exactly like PostgREST:
-- SET ROLE authenticated/anon + request.jwt.claims.
-- =====================================================================
do $tests$
declare
  alice uuid := gen_random_uuid(); bob uuid := gen_random_uuid(); carol uuid := gen_random_uuid();
  dave uuid := gen_random_uuid(); erin uuid := gen_random_uuid(); frank uuid := gen_random_uuid();
  grp uuid; sess_ok boolean := false;
  pub_comm uuid; priv_comm uuid; post_pub uuid; post_priv uuid; post_followers uuid; post_x uuid;
  conv uuid; msg uuid; ev uuid; rep uuid; act uuid; app uuid; biz uuid; inv_code text;
  n integer; b boolean; t text; j jsonb; failed boolean; ev2 uuid; ev3 uuid; ev4 uuid; m2 uuid; m3 uuid;
  passed integer := 0;
  results text[] := '{}';
begin
  -- ---------- setup (as postgres / service context) ----------
  insert into auth.users (id, email, raw_user_meta_data) values
    (alice, 'alice-' || alice || '@test.invalid', '{"username":"Alice_T","display_name":"Alice","age_confirmed":"true"}'),
    (bob,   'bob-'   || bob   || '@test.invalid', '{"username":"bob_t","display_name":"Bob","age_confirmed":"true"}'),
    (carol, 'carol-' || carol || '@test.invalid', '{"username":"carol_t","display_name":"Carol","age_confirmed":"true"}'),
    (dave,  'dave-'  || dave  || '@test.invalid', '{"username":"dave_mod","display_name":"Dave","age_confirmed":"true"}'),
    (erin,  'erin-'  || erin  || '@test.invalid', '{"username":"erin_admin","display_name":"Erin","age_confirmed":"true"}');
  insert into public.user_roles (user_id, role) values (dave, 'moderator'), (erin, 'moderator'), (erin, 'admin');
  update public.profiles set city_id = 'berlin' where id in (alice, bob, carol);

  select count(*) into n from public.profiles where id in (alice, bob, carol, dave, erin);
  if n <> 5 then raise exception 'FAIL setup: profiles not auto-created (%)', n; end if;
  select username into t from public.profiles where id = alice;
  if t <> 'alice_t' then raise exception 'FAIL setup: username not normalised (%)', t; end if;
  results := array_append(results, 'T00 signup bootstrap creates profile/settings/role, lowercases username'::text); passed := passed + 1;

  -- ---------- helper: act as alice ----------
  execute 'set local role authenticated';
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);

  -- T01 privilege escalation via profile update
  update public.profiles set is_verified = true, display_name = 'Alice A' where id = alice;
  select is_verified into b from public.profiles where id = alice;
  if b then raise exception 'FAIL T01: user could set is_verified'; end if;
  results := array_append(results, 'T01 cannot self-verify'::text); passed := passed + 1;

  -- T02 role escalation
  failed := false;
  begin insert into public.user_roles (user_id, role) values (alice, 'admin');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T02: user granted self admin'; end if;
  failed := false;
  begin perform public.admin_set_role(alice, 'admin', true);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T02b: admin_set_role allowed for normal user'; end if;
  results := array_append(results, 'T02 cannot grant self roles'::text); passed := passed + 1;

  -- T03 other users' private settings
  select count(*) into n from public.user_settings where user_id = bob;
  if n <> 0 then raise exception 'FAIL T03: can read other user settings'; end if;
  results := array_append(results, 'T03 user_settings are owner-only'::text); passed := passed + 1;

  -- T04 create public + private community
  insert into public.communities (slug, name, category, visibility, city_id)
    values ('test-pub-' || substr(alice::text,1,8), 'Test Public', 'city', 'public', 'berlin') returning id into pub_comm;
  insert into public.communities (slug, name, category, visibility, city_id)
    values ('test-priv-' || substr(alice::text,1,8), 'Test Private', 'faith', 'private', 'berlin') returning id into priv_comm;
  select count(*) into n from public.community_members where community_id = pub_comm and user_id = alice and role = 'owner';
  if n <> 1 then raise exception 'FAIL T04: creator not owner'; end if;
  select count(*) into n from public.conversation_participants cp join public.conversations c on c.id = cp.conversation_id
   where c.community_id = pub_comm and cp.user_id = alice and cp.status = 'active';
  if n <> 1 then raise exception 'FAIL T04b: community chat not created'; end if;
  insert into public.posts (body, visibility, community_id) values ('secret faith group post', 'community', priv_comm) returning id into post_priv;
  insert into public.posts (body, visibility) values ('hello berlin', 'public') returning id into post_pub;
  insert into public.posts (body, visibility) values ('followers only', 'followers') returning id into post_followers;
  results := array_append(results, 'T04 community creation: owner membership + community chat'::text); passed := passed + 1;

  -- ---------- act as bob ----------
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  insert into public.community_members (community_id, user_id) values (pub_comm, bob);
  select status::text into t from public.community_members where community_id = pub_comm and user_id = bob;
  if t <> 'active' then raise exception 'FAIL T05: public join not active (%)', t; end if;
  select member_count into n from public.communities where id = pub_comm;
  if n <> 2 then raise exception 'FAIL T05c: member_count not maintained on join (%)', n; end if;
  insert into public.community_members (community_id, user_id, role, status) values (priv_comm, bob, 'owner', 'active');
  select role::text || '/' || status::text into t from public.community_members where community_id = priv_comm and user_id = bob;
  if t <> 'member/pending' then raise exception 'FAIL T05b: private join not forced to member/pending (%)', t; end if;
  results := array_append(results, 'T05 joins: public=active, private=pending, role forced to member'::text); passed := passed + 1;

  -- T06 pending member cannot read private posts, cannot post
  select count(*) into n from public.posts where id = post_priv;
  if n <> 0 then raise exception 'FAIL T06: pending member reads private post'; end if;
  failed := false;
  begin insert into public.posts (body, visibility, community_id) values ('x', 'community', priv_comm);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T06b: pending member posted into private community'; end if;
  results := array_append(results, 'T06 private community content hidden from pending members'::text); passed := passed + 1;

  -- T07 self-promotion blocked
  failed := false;
  begin update public.community_members set role = 'admin' where community_id = pub_comm and user_id = bob;
  exception when others then failed := true; end;
  select role::text into t from public.community_members where community_id = pub_comm and user_id = bob;
  if t <> 'member' then raise exception 'FAIL T07: member self-promoted'; end if;
  failed := false;
  begin perform public.manage_community_member(pub_comm, alice, 'remove');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T07b: member removed the owner'; end if;
  results := array_append(results, 'T07 members cannot change roles or remove owner'::text); passed := passed + 1;

  -- T08 followers-only visibility
  select count(*) into n from public.posts where id = post_followers;
  if n <> 0 then raise exception 'FAIL T08: non-follower sees followers-only post'; end if;
  insert into public.follows (follower_id, followee_id) values (bob, alice);
  select count(*) into n from public.posts where id = post_followers;
  if n <> 1 then raise exception 'FAIL T08b: follower cannot see followers-only post'; end if;
  results := array_append(results, 'T08 followers-only posts'::text); passed := passed + 1;

  -- ---------- alice approves bob ----------
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  perform public.manage_community_member(priv_comm, bob, 'approve');
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select count(*) into n from public.posts where id = post_priv;
  if n <> 1 then raise exception 'FAIL T09: approved member cannot read private post'; end if;
  select count(*) into n from public.notifications where user_id = bob and type = 'join_approved';
  if n <> 1 then raise exception 'FAIL T09b: join_approved notification missing'; end if;
  results := array_append(results, 'T09 approval grants access + notifies'::text); passed := passed + 1;

  -- ---------- carol: outsider ----------
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  select count(*) into n from public.posts where id = post_priv;
  if n <> 0 then raise exception 'FAIL T10: outsider reads private post'; end if;
  select count(*) into n from public.community_members where community_id = priv_comm;
  if n <> 0 then raise exception 'FAIL T10b: outsider reads private member list'; end if;
  select count(*) into n from public.posts where id = post_pub;
  if n <> 1 then raise exception 'FAIL T10c: outsider cannot read public post'; end if;
  results := array_append(results, 'T10 outsiders: no private posts/member lists, public posts visible'::text); passed := passed + 1;

  -- T11 messaging: alice -> bob (bob follows alice, so alice->bob needs bob's acceptance? bob follows alice
  -- => recipient (bob) follows sender (alice) => direct to inbox)
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  conv := public.start_direct_conversation(bob);
  select status::text into t from public.conversation_participants where conversation_id = conv and user_id = bob;
  if t is distinct from 'request' then raise exception 'FAIL T11: recipient of a cold DM should be in request state (%)', t; end if;
  insert into public.messages (conversation_id, body) values (conv, 'hi bob, carol here') returning id into msg;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select my_status::text into t from public.get_inbox() where conversation_id = conv;
  if t <> 'request' then raise exception 'FAIL T11b: cold DM not a request (%)', t; end if;
  select count(*) into n from public.messages where conversation_id = conv;
  if n <> 1 then raise exception 'FAIL T11c: recipient cannot preview request'; end if;
  failed := false;
  begin insert into public.messages (conversation_id, body) values (conv, 'reply before accept');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T11d: replied before accepting'; end if;
  perform public.respond_message_request(conv, true);
  insert into public.messages (conversation_id, body) values (conv, 'karibu carol!');
  results := array_append(results, 'T11 cold DMs land as requests; reply only after accept'::text); passed := passed + 1;

  -- T12 third party cannot read the DM
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from public.messages where conversation_id = conv;
  if n <> 0 then raise exception 'FAIL T12: third party reads DM'; end if;
  select count(*) into n from public.conversations where id = conv;
  if n <> 0 then raise exception 'FAIL T12b: third party sees conversation'; end if;
  failed := false;
  begin insert into public.messages (conversation_id, body) values (conv, 'injected');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T12c: third party injected message'; end if;
  results := array_append(results, 'T12 DMs invisible and unwritable for non-participants'::text); passed := passed + 1;

  -- T13 staff cannot read private messages either (secrecy of communications)
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  select count(*) into n from public.messages where conversation_id = conv;
  if n <> 0 then raise exception 'FAIL T13: admin reads private messages'; end if;
  results := array_append(results, 'T13 admins cannot browse private messages'::text); passed := passed + 1;

  -- T14 block: bob blocks carol
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  insert into public.blocks (blocker_id, blocked_id) values (bob, carol);
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into public.messages (conversation_id, body) values (conv, 'are you there?');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T14: blocked user can still message'; end if;
  select count(*) into n from public.profiles where id = bob;
  if n <> 0 then raise exception 'FAIL T14b: blocked user sees blocker profile'; end if;
  failed := false;
  begin perform public.start_direct_conversation(bob);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T14c: blocked user can start DM'; end if;
  failed := false;
  begin insert into public.follows (follower_id, followee_id) values (carol, bob);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T14d: blocked user can follow'; end if;
  -- probing third-party blocks is not possible
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  if private.is_blocked_between(bob, carol) then raise exception 'FAIL T14e: third party can probe blocks'; end if;
  results := array_append(results, 'T14 blocking stops messages, profile view, DMs, follows; blocks not probeable'::text); passed := passed + 1;

  -- T15 rate limiting (alice already made 3 posts; limit 10 / 10 min)
  failed := false;
  begin
    for n in 1..10 loop insert into public.posts (body) values ('spam ' || n); end loop;
  exception when others then failed := (sqlerrm like 'RATE_LIMITED%'); end;
  if not failed then raise exception 'FAIL T15: post rate limit not enforced'; end if;
  results := array_append(results, 'T15 post rate limit'::text); passed := passed + 1;

  -- T16 heritage data needs explicit consent; private by default
  failed := false;
  begin insert into public.profile_heritage (user_id, tags) values (alice, array['Ghanaian']);
  exception when others then failed := (sqlerrm like 'CONSENT_REQUIRED%'); end;
  if not failed then raise exception 'FAIL T16: heritage saved without consent'; end if;
  insert into public.consent_records (user_id, purpose, version, granted) values (alice, 'heritage_affiliations', 'v1', true);
  insert into public.profile_heritage (user_id, tags) values (alice, array['Ghanaian']);
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select count(*) into n from public.profile_heritage where user_id = alice;
  if n <> 0 then raise exception 'FAIL T16b: private heritage visible to others'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  insert into public.consent_records (user_id, purpose, version, granted) values (alice, 'heritage_affiliations', 'v1', false);
  select count(*) into n from public.profile_heritage where user_id = alice;
  if n <> 0 then raise exception 'FAIL T16c: consent withdrawal did not erase heritage'; end if;
  results := array_append(results, 'T16 heritage: consent-gated, private default, erased on withdrawal'::text); passed := passed + 1;

  -- T17 events, RSVP and attendee privacy
  insert into public.events (title, starts_at, city_id, visibility, capacity)
    values ('Afrobeats Night Test', now() + interval '3 days', 'berlin', 'public', 1) returning id into ev;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  insert into public.event_attendees (event_id, user_id, status) values (ev, bob, 'going');
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into public.event_attendees (event_id, user_id, status) values (ev, dave, 'going');
  exception when others then failed := (sqlerrm like 'EVENT_FULL%'); end;
  if not failed then raise exception 'FAIL T17: capacity not enforced'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  select count(*) into n from public.event_attendees where event_id = ev;
  if n <> 0 then raise exception 'FAIL T17b: non-attendee sees attendee list'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from public.event_attendees where event_id = ev;
  if n <> 1 then raise exception 'FAIL T17c: organizer cannot see attendees'; end if;
  select going_count into n from public.events where id = ev;
  if n <> 1 then raise exception 'FAIL T17d: going_count not maintained'; end if;
  results := array_append(results, 'T17 events: capacity, attendee privacy, counters'::text); passed := passed + 1;

  -- T18 reporting + moderation + appeal (DSA flow)
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  insert into public.reports (target_type, target_id, reason, details) values ('post', post_pub, 'harassment', 'test') returning id into rep;
  select snapshot->>'body' into t from public.reports where id = rep;
  if t <> 'hello berlin' then raise exception 'FAIL T18: report snapshot missing'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select count(*) into n from public.reports where id = rep;
  if n <> 0 then raise exception 'FAIL T18b: others read a report'; end if;
  failed := false;
  begin perform public.mod_resolve_report(rep, 'remove_content', 'harassment', 'Removed: targeted harassment.');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T18c: non-staff resolved report'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  act := public.mod_resolve_report(rep, 'remove_content', 'Community Guidelines §2 Harassment', 'Removed after review: targeted harassment.');
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  select count(*) into n from public.posts where id = post_pub;
  if n <> 0 then raise exception 'FAIL T18d: removed post still visible'; end if;
  select count(*) into n from public.notifications where user_id = carol and type = 'report_update';
  if n <> 1 then raise exception 'FAIL T18e: reporter not informed'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from public.moderation_actions where id = act;
  if n <> 1 then raise exception 'FAIL T18f: affected user cannot see statement of reasons'; end if;
  insert into public.appeals (moderation_action_id, body) values (act, 'This was a friendly greeting, please review.') returning id into app;
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  failed := false;
  begin perform public.mod_resolve_appeal(app, true, 'self review');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T18g: moderator reviewed own decision'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  perform public.mod_resolve_appeal(app, true, 'Context shows no harassment.');
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  select count(*) into n from public.posts where id = post_pub;
  if n <> 1 then raise exception 'FAIL T18h: reversed appeal did not restore post'; end if;
  results := array_append(results, 'T18 report -> snapshot -> human decision w/ reasons -> appeal by other moderator -> restore'::text); passed := passed + 1;

  -- T19 staff-only RPCs
  failed := false;
  begin j := public.admin_stats();
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T19: admin_stats open to users'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  j := public.admin_stats();
  if j ? 'users_total' is false then raise exception 'FAIL T19b: admin_stats broken'; end if;
  results := array_append(results, 'T19 admin RPCs staff-only'::text); passed := passed + 1;

  -- T20 suspension blocks writing and ends sessions
  execute 'reset role';
  begin insert into auth.sessions (id, user_id) values (gen_random_uuid(), carol); sess_ok := true;
  exception when others then sess_ok := false; end;
  execute 'set local role authenticated';
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  perform public.mod_take_action('user', carol, 'suspend', 'Community Guidelines §5 Spam', 'Suspended 7 days for spam.', 7);
  if sess_ok then
    execute 'reset role';
    select count(*) into n from auth.sessions where user_id = carol;
    execute 'set local role authenticated';
    if n <> 0 then raise exception 'FAIL T20b: sessions survive suspension'; end if;
  end if;
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into public.posts (body) values ('I am suspended');
  exception when others then failed := (sqlerrm like 'ACCOUNT_RESTRICTED%'); end;
  if not failed then raise exception 'FAIL T20: suspended user can post'; end if;
  results := array_append(results, 'T20 suspended accounts cannot post'::text); passed := passed + 1;

  -- T21 businesses moderated before publication
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  insert into public.businesses (slug, name, category, city_id, status, is_verified, is_featured)
    values ('test-biz-' || substr(bob::text,1,8), 'Mama Africa Shop', 'grocery', 'berlin', 'approved', true, true) returning id into biz;
  select status::text || '/' || is_verified::text || '/' || is_featured::text into t from public.businesses where id = biz;
  if t <> 'pending/false/false' then raise exception 'FAIL T21: business self-approved (%)', t; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from public.businesses where id = biz;
  if n <> 0 then raise exception 'FAIL T21b: pending business visible'; end if;
  results := array_append(results, 'T21 business listings pending until reviewed; no self-verification/featuring'::text); passed := passed + 1;

  -- T22 hidden membership
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  perform public.set_membership_hidden(priv_comm, true);
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  -- alice is owner -> moderators still see it
  select count(*) into n from public.community_members where community_id = priv_comm and user_id = bob;
  if n <> 1 then raise exception 'FAIL T22: owner cannot see hidden member'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  results := array_append(results, 'T22 members can hide their membership'::text); passed := passed + 1;

  -- T25 counters maintained through protected columns (comments, reactions)
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  insert into public.comments (post_id, body) values (post_pub, 'Karibu!');
  insert into public.reactions (post_id, type) values (post_pub, 'love');
  select comment_count || '/' || reaction_count into t from public.posts where id = post_pub;
  if t <> '1/1' then raise exception 'FAIL T25: counters not maintained (%)', t; end if;
  failed := false;
  update public.posts set reaction_count = 9999 where id = post_pub;
  select reaction_count into n from public.posts where id = post_pub;
  if n = 9999 then raise exception 'FAIL T25b: counters writable by clients'; end if;
  results := array_append(results, 'T25 engagement counters maintained server-side and not client-writable'::text); passed := passed + 1;

  -- T26 storage policies (chat media only for participants; own folder only)
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into storage.objects (bucket_id, name, owner) values ('avatars', bob::text || '/evil.png', carol);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T26: wrote into another user avatar folder'; end if;
  insert into storage.objects (bucket_id, name, owner) values ('avatars', carol::text || '/me.png', carol);
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into storage.objects (bucket_id, name, owner) values ('chat-media', conv::text || '/x.png', alice);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T26b: non-participant uploaded chat media'; end if;
  execute 'reset role';
  insert into storage.objects (bucket_id, name, owner) values ('chat-media', conv::text || '/photo.png', bob);
  execute 'set local role authenticated';
  select count(*) into n from storage.objects where bucket_id = 'chat-media' and name like conv::text || '/%';
  if n <> 0 then raise exception 'FAIL T26c: non-participant reads chat media'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select count(*) into n from storage.objects where bucket_id = 'chat-media' and name like conv::text || '/%';
  if n <> 1 then raise exception 'FAIL T26d: participant cannot read chat media'; end if;
  results := array_append(results, 'T26 storage: own-folder writes, chat media participants-only'::text); passed := passed + 1;

  -- T27 read receipts cannot be bypassed through the participants table
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  failed := false;
  begin select last_read_at::text into t from public.conversation_participants where conversation_id = conv and user_id = bob;
  exception when insufficient_privilege then failed := true; end;
  if not failed then raise exception 'FAIL T27: other participants can read last_read_at directly'; end if;
  select count(*) into n from public.conversation_participants where conversation_id = conv;
  if n < 1 then raise exception 'FAIL T27b: participants list not readable'; end if;
  results := array_append(results, 'T27 read receipts only via reciprocal RPC (column privileges)'::text); passed := passed + 1;

  -- T28 reporter can appeal a dismissal; reversal reopens the report (DSA Art. 20)
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  -- carol is suspended (T20) but reporting/appealing must stay possible? reports need can_post -> use alice
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  insert into public.reports (target_type, target_id, reason, details) values ('user', dave, 'spam', 'test dismissal') returning id into rep;
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  act := public.mod_resolve_report(rep, 'dismiss_report', 'Community Guidelines', 'No violation found.');
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from public.moderation_actions where id = act;
  if n <> 1 then raise exception 'FAIL T28: reporter cannot see decision on own report'; end if;
  insert into public.appeals (moderation_action_id, body) values (act, 'Please look again, this is spam.') returning id into app;
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  perform public.mod_resolve_appeal(app, true, 'Agree, reopening.');
  execute 'reset role';
  select status::text into t from public.reports where id = rep;
  execute 'set local role authenticated';
  if t <> 'open' then raise exception 'FAIL T28b: report not reopened (%)', t; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into public.appeals (moderation_action_id, body) values (act, 'I am not involved in this at all.');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T28c: unrelated user appealed'; end if;
  results := array_append(results, 'T28 notice submitters can appeal decisions on their reports'::text); passed := passed + 1;

  -- T29 avatars cannot be enumerated by listing the bucket
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from storage.objects where bucket_id = 'avatars' and name like carol::text || '/%';
  if n <> 0 then raise exception 'FAIL T29: other users avatars listable'; end if;
  results := array_append(results, 'T29 public buckets not listable beyond own folder'::text); passed := passed + 1;


  -- T30 18+ self-declaration required before posting; write-once, server-timestamped
  execute 'reset role';
  insert into auth.users (id, email, raw_user_meta_data) values
    (frank, 'frank-' || frank || '@test.invalid', '{"username":"frank_t","display_name":"Frank"}');
  execute 'set local role authenticated';
  perform set_config('request.jwt.claims', json_build_object('sub', frank, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into public.posts (body) values ('not confirmed yet');
  exception when others then failed := (sqlerrm like 'ACCOUNT_RESTRICTED%'); end;
  if not failed then raise exception 'FAIL T30: posted without the 18+ declaration'; end if;
  update public.profiles set age_confirmed_at = '2001-01-01' where id = frank;
  select age_confirmed_at > now() - interval '1 minute' into b from public.profiles where id = frank;
  if not coalesce(b, false) then raise exception 'FAIL T30b: 18+ declaration not server-timestamped'; end if;
  update public.profiles set age_confirmed_at = null where id = frank;
  select age_confirmed_at is not null into b from public.profiles where id = frank;
  if not b then raise exception 'FAIL T30c: 18+ declaration could be cleared'; end if;
  insert into public.posts (body) values ('now I can post');
  results := array_append(results, 'T30 18+ declaration gates posting; write-once, server-timestamped'::text); passed := passed + 1;

  -- T31 group chats: consent rules, invitees cannot read history before accepting, admin-only adds, size cap
  insert into public.follows (follower_id, followee_id) values (frank, erin);           -- frank follows erin -> joins directly
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  update public.user_settings set dm_policy = 'everyone', show_typing = true where user_id = dave;   -- dave accepts anyone
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  update public.user_settings set dm_policy = 'following_only' where user_id = alice;  -- alice: only people she follows
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  grp := public.create_group_conversation('Test group', array[dave, frank, alice, carol]);
  select string_agg(u || '=' || st, ',' order by u) into t from (
    select case cp.user_id when dave then 'dave' when frank then 'frank' when alice then 'alice' when carol then 'carol' else 'erin' end u,
           cp.status::text st
      from public.conversation_participants cp where cp.conversation_id = grp) x;
  if t <> 'carol=request,dave=active,erin=active,frank=active' then raise exception 'FAIL T31: wrong group statuses (%)', t; end if;
  insert into public.messages (conversation_id, body) values (grp, 'welcome to the group');
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  select count(*) into n from public.messages where conversation_id = grp;
  if n <> 0 then raise exception 'FAIL T31b: pending group invitee reads group messages'; end if;
  select my_status::text into t from public.get_inbox() where conversation_id = grp;
  if t is distinct from 'request' then raise exception 'FAIL T31c: group invite not in inbox (%)', t; end if;
  select count(*) into n from public.get_inbox() where conversation_id = grp and last_message_body is null and last_message_sender is null;
  if n <> 1 then raise exception 'FAIL T31c2: group invitee sees the latest message in the inbox'; end if;
  perform public.respond_message_request(grp, true);
  select count(*) into n from public.messages where conversation_id = grp;
  if n <> 1 then raise exception 'FAIL T31d: accepted invitee cannot read group'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  failed := false;
  begin perform public.add_group_members(grp, array[bob]);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T31e: non-admin member added people'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  n := public.add_group_members(grp, array[alice]);
  if n <> 0 then raise exception 'FAIL T31f: added someone who only accepts people they follow'; end if;
  failed := false;
  begin grp := public.create_group_conversation('Too big', array(select gen_random_uuid() from generate_series(1, 100)));
  exception when others then failed := (sqlerrm like 'GROUP_FULL%'); end;
  if not failed then raise exception 'FAIL T31g: group size cap not enforced'; end if;
  results := array_append(results, 'T31 group chats: DM consent rules, no history before accepting, admin-only adds, 100 cap'::text); passed := passed + 1;

  -- T32 internal helpers are not part of the public API; typing status only for shared conversations
  select count(*) into n from pg_proc p join pg_namespace ns on ns.oid = p.pronamespace
   where ns.nspname = 'public' and p.proname in ('is_staff','has_role','is_community_member','has_any_membership',
         'is_blocked_between','is_event_attendee','can_view_attendee','is_following','enforce_rate_limit','notify_user','is_internal');
  if n <> 0 then raise exception 'FAIL T32: % helper(s) still in the exposed public schema', n; end if;
  if not public.typing_allowed(dave) then raise exception 'FAIL T32b: typing status hidden from a fellow group member'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  if public.typing_allowed(dave) then raise exception 'FAIL T32c: typing status visible to a stranger'; end if;
  results := array_append(results, 'T32 helper predicates not exposed via the API; typing status scoped'::text); passed := passed + 1;

  -- T33 blocked links rejected on every edit path
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  failed := false;
  begin update public.profiles set bio = 'see https://grabify.link/abc' where id = alice;
  exception when others then failed := (sqlerrm like 'BLOCKED_LINK%'); end;
  if not failed then raise exception 'FAIL T33: blocked link in bio'; end if;
  failed := false;
  begin update public.communities set description = 'join www.iplogger.org now' where id = pub_comm;
  exception when others then failed := (sqlerrm like 'BLOCKED_LINK%'); end;
  if not failed then raise exception 'FAIL T33b: blocked link in community description'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  failed := false;
  begin update public.businesses set website = 'https://2no.co/x' where id = biz;
  exception when others then failed := (sqlerrm like 'BLOCKED_LINK%'); end;
  if not failed then raise exception 'FAIL T33c: blocked link in business website'; end if;
  failed := false;
  begin update public.comments set body = 'edited: https://grabify.link/zz' where post_id = post_pub and author_id = bob;
  exception when others then failed := (sqlerrm like 'BLOCKED_LINK%'); end;
  if not failed then raise exception 'FAIL T33d: blocked link via comment edit'; end if;
  update public.profiles set bio = 'Karibu! https://example.org' where id = bob;   -- ordinary links still fine
  results := array_append(results, 'T33 blocked links rejected in bios, descriptions, URLs and edits'::text); passed := passed + 1;

  -- T34 suspended accounts cannot react, RSVP, join or follow, but can still block and report
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into public.reactions (post_id, type) values (post_pub, 'love');
  exception when others then failed := (sqlerrm like 'ACCOUNT_RESTRICTED%'); end;
  if not failed then raise exception 'FAIL T34: suspended user reacted'; end if;
  failed := false;
  begin insert into public.event_attendees (event_id, user_id, status) values (ev, carol, 'interested');
  exception when others then failed := (sqlerrm like 'ACCOUNT_RESTRICTED%'); end;
  if not failed then raise exception 'FAIL T34b: suspended user RSVPd'; end if;
  failed := false;
  begin insert into public.community_members (community_id, user_id) values (pub_comm, carol);
  exception when others then failed := (sqlerrm like 'ACCOUNT_RESTRICTED%'); end;
  if not failed then raise exception 'FAIL T34c: suspended user joined a community'; end if;
  failed := false;
  begin insert into public.follows (follower_id, followee_id) values (carol, alice);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T34d: suspended user followed someone'; end if;
  insert into public.blocks (blocker_id, blocked_id) values (carol, dave);
  insert into public.reports (target_type, target_id, reason, details) values ('user', frank, 'spam', 'still able to report');
  results := array_append(results, 'T34 suspended: no reactions/RSVPs/joins/follows; blocking and reporting still work'::text); passed := passed + 1;

  -- T35 post images readable only by people who can see the post
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  insert into public.post_media (post_id, storage_path) values (post_priv, alice::text || '/faith.png');
  execute 'reset role';
  insert into storage.objects (bucket_id, name, owner) values
    ('post-media', alice::text || '/faith.png', alice), ('post-media', alice::text || '/draft.png', alice);
  execute 'set local role authenticated';
  select count(*) into n from storage.objects where bucket_id = 'post-media' and name like alice::text || '/%';
  if n <> 2 then raise exception 'FAIL T35: uploader cannot read own files (%)', n; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select count(*) into n from storage.objects where bucket_id = 'post-media' and name like alice::text || '/%';
  if n <> 1 then raise exception 'FAIL T35b: community member should see exactly the attached image (%)', n; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', frank, 'role', 'authenticated')::text, true);
  select count(*) into n from storage.objects where bucket_id = 'post-media' and name like alice::text || '/%';
  if n <> 0 then raise exception 'FAIL T35c: outsider reads private-community image'; end if;
  results := array_append(results, 'T35 post images follow post visibility'::text); passed := passed + 1;

  -- T36 Realtime channel authorization (typing/presence on conversation:<id>)
  if to_regclass('realtime.messages') is not null and to_regprocedure('realtime.topic()') is not null then
    perform set_config('realtime.topic', 'conversation:' || grp, true);
    perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
    insert into realtime.messages (topic, extension, payload, event) values ('conversation:' || grp, 'broadcast', '{"typing":true}', 'typing');
    select count(*) into n from realtime.messages where topic = 'conversation:' || grp;
    if n < 1 then raise exception 'FAIL T36: group member cannot read own channel'; end if;
    perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
    select count(*) into n from realtime.messages where topic = 'conversation:' || grp;
    if n <> 0 then raise exception 'FAIL T36b: outsider can listen to a conversation channel'; end if;
    failed := false;
    begin insert into realtime.messages (topic, extension, payload, event) values ('conversation:' || grp, 'broadcast', '{}', 'typing');
    exception when others then failed := true; end;
    if not failed then raise exception 'FAIL T36c: outsider can send on a conversation channel'; end if;
    perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
    perform set_config('realtime.topic', 'conversation:not-a-uuid', true);
    select count(*) into n from realtime.messages;
    if n <> 0 then raise exception 'FAIL T36d: malformed topic grants access'; end if;
    perform set_config('realtime.topic', '', true);
    results := array_append(results, 'T36 realtime typing channels: participants only'::text); passed := passed + 1;
  else
    results := array_append(results, 'T36 SKIPPED (no realtime schema)'::text);
  end if;

  -- T37 organiser cancels or deletes an upcoming event: people going/interested are told
  execute 'set local role authenticated';
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  insert into public.events (title, starts_at, city_id) values ('T37 cancel me', now() + interval '3 days', 'berlin') returning id into ev2;
  insert into public.events (title, starts_at, city_id) values ('T37 delete me', now() + interval '4 days', 'berlin') returning id into ev3;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  insert into public.event_attendees (event_id, user_id, status) values (ev2, alice, 'going'), (ev3, alice, 'interested');
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  insert into public.event_attendees (event_id, user_id, status) values (ev2, dave, 'not_going');
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  update public.events set status = 'cancelled' where id = ev2;
  update public.events set title = 'T37 cancelled, renamed' where id = ev2;
  delete from public.events where id = ev3;
  execute 'reset role';
  select count(*) into n from public.notifications where user_id = alice and type = 'event_cancelled' and entity_id = ev2 and data->>'reason' = 'cancelled';
  if n <> 1 then raise exception 'FAIL T37: going attendee not told about cancellation (%)', n; end if;
  select count(*) into n from public.notifications where user_id = alice and type = 'event_cancelled' and entity_id = ev3 and data->>'reason' = 'deleted';
  if n <> 1 then raise exception 'FAIL T37b: interested attendee not told about deletion (%)', n; end if;
  select count(*) into n from public.notifications where user_id = dave and type = 'event_cancelled' and entity_id = ev2;
  if n <> 0 then raise exception 'FAIL T37c: not-going attendee notified'; end if;
  execute 'set local role authenticated';
  results := array_append(results, 'T37 event cancellation/deletion notifies going + interested only, once'::text); passed := passed + 1;

  -- T38 blocked-accounts list: only my own blocks, never who blocked me
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select count(*) into n from public.get_my_blocked_accounts() where blocked_id = carol and username = 'carol_t';
  if n <> 1 then raise exception 'FAIL T38: blocker cannot see the account they blocked'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  select count(*) into n from public.get_my_blocked_accounts() where blocked_id = bob;
  if n <> 0 then raise exception 'FAIL T38b: blocked user learns who blocked them'; end if;
  select count(*) into n from public.get_my_blocked_accounts();
  if n <> 1 then raise exception 'FAIL T38c: blocked list has wrong rows (%)', n; end if;
  execute 'set local role anon';
  perform set_config('request.jwt.claims', json_build_object('role', 'anon')::text, true);
  failed := false;
  begin select count(*) into n from public.get_my_blocked_accounts();
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T38d: anon can call get_my_blocked_accounts'; end if;
  execute 'set local role authenticated';
  results := array_append(results, 'T38 blocked-accounts list shows only my own blocks'::text); passed := passed + 1;

  -- T39 hidden community membership is not revealed through the community chat's participant list
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  insert into public.community_members (community_id, user_id) values (pub_comm, dave);
  perform public.set_membership_hidden(pub_comm, true);
  select count(*) into n from public.conversation_participants cp join public.conversations c on c.id = cp.conversation_id
   where c.community_id = pub_comm and cp.user_id = dave;
  if n <> 1 then raise exception 'FAIL T39: hidden member cannot see own chat membership'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  select count(*) into n from public.conversation_participants cp join public.conversations c on c.id = cp.conversation_id
   where c.community_id = pub_comm and cp.user_id = dave;
  if n <> 0 then raise exception 'FAIL T39b: hidden member listed in community chat to another member'; end if;
  select count(*) into n from public.conversation_participants cp join public.conversations c on c.id = cp.conversation_id
   where c.community_id = pub_comm and cp.user_id = bob;
  if n <> 1 then raise exception 'FAIL T39c: member cannot see own participation'; end if;
  select count(*) into n from public.get_read_receipts((select id from public.conversations where community_id = pub_comm)) r where r.user_id = dave;
  if n <> 0 then raise exception 'FAIL T39e: hidden member revealed through read receipts'; end if;
  select count(*) into n from public.get_read_receipts((select id from public.conversations where community_id = pub_comm)) r where r.user_id = alice;
  if n <> 1 then raise exception 'FAIL T39f: read receipts of visible members missing (%)', n; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from public.conversation_participants cp join public.conversations c on c.id = cp.conversation_id
   where c.community_id = pub_comm and cp.user_id = dave;
  if n <> 1 then raise exception 'FAIL T39d: community owner cannot see hidden member in chat'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  delete from public.community_members where community_id = pub_comm and user_id = dave;
  results := array_append(results, 'T39 hidden memberships stay hidden in community chat participant lists'::text); passed := passed + 1;

  -- T40 the meeting link of an online event is only for people going/interested and the organiser
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  insert into public.events (title, starts_at, mode, online_url) values ('T40 online meetup', now() + interval '5 days', 'online', 'https://meet.example.invalid/t40') returning id into ev2;
  if public.get_event_online_url(ev2) is distinct from 'https://meet.example.invalid/t40' then raise exception 'FAIL T40: organiser cannot read the meeting link'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  failed := false;
  begin perform online_url from public.events where id = ev2;
  exception when insufficient_privilege then failed := true; end;
  if not failed then raise exception 'FAIL T40b: meeting link readable directly from the events table'; end if;
  select count(*) into n from public.events where id = ev2;
  if n <> 1 then raise exception 'FAIL T40c: public online event not readable without its link'; end if;
  if public.get_event_online_url(ev2) is not null then raise exception 'FAIL T40d: meeting link given to someone without an RSVP'; end if;
  insert into public.event_attendees (event_id, user_id, status) values (ev2, bob, 'not_going');
  if public.get_event_online_url(ev2) is not null then raise exception 'FAIL T40e: meeting link given to someone not going'; end if;
  update public.event_attendees set status = 'interested' where event_id = ev2 and user_id = bob;
  if public.get_event_online_url(ev2) is distinct from 'https://meet.example.invalid/t40' then raise exception 'FAIL T40f: interested attendee cannot read the meeting link'; end if;
  execute 'set local role anon';
  perform set_config('request.jwt.claims', json_build_object('role', 'anon')::text, true);
  failed := false;
  begin perform public.get_event_online_url(ev2);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T40g: anon can call get_event_online_url'; end if;
  execute 'set local role authenticated';
  results := array_append(results, 'T40 online meeting links only for organiser and going/interested'::text); passed := passed + 1;

  -- T41 search: Demo flag present; events of someone I blocked are not found (carol blocked dave in T35)
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  insert into public.events (title, starts_at, city_id) values ('T41 zebra findable', now() + interval '6 days', 'berlin') returning id into ev3;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  if jsonb_array_length(public.search_all('T41 zebra')->'events') <> 1 then raise exception 'FAIL T41: event not found by search'; end if;
  if not ((public.search_all('T41 zebra')->'events'->0) ? 'is_demo') then raise exception 'FAIL T41b: search results lack is_demo'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', carol, 'role', 'authenticated')::text, true);
  if jsonb_array_length(public.search_all('T41 zebra')->'events') <> 0 then raise exception 'FAIL T41c: search shows events of a blocked organiser'; end if;
  results := array_append(results, 'T41 search carries the Demo flag and respects blocks'::text); passed := passed + 1;

  -- T42 private event invitations: invitee is notified and can see the event; others cannot
  -- (bob is a regular member; dave and erin are staff, who may see every event)
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  insert into public.events (title, starts_at, city_id, visibility) values ('T42 private dinner', now() + interval '7 days', 'berlin', 'private') returning id into ev4;
  insert into public.event_invites (event_id, user_id, invited_by) values (ev4, alice, erin);
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  failed := false;
  begin insert into public.event_invites (event_id, user_id, invited_by) values (ev4, bob, bob);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T42: non-organiser can invite to a private event'; end if;
  select count(*) into n from public.events where id = ev4;
  if n <> 0 then raise exception 'FAIL T42b: uninvited user sees a private event'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  select count(*) into n from public.events where id = ev4;
  if n <> 1 then raise exception 'FAIL T42c: invitee cannot see the private event'; end if;
  select count(*) into n from public.notifications where user_id = alice and type = 'event_invite' and entity_id = ev4 and data->>'event_title' = 'T42 private dinner';
  if n <> 1 then raise exception 'FAIL T42d: invitee not notified (%)', n; end if;
  results := array_append(results, 'T42 private event invitations: organiser-only, invitee notified and admitted'::text); passed := passed + 1;

  -- T43 chat images: only attached images of messages that still exist are visible to
  -- participants; unsending or removing a photo-only message hides the image (F-29)
  execute 'reset role';
  insert into storage.objects (bucket_id, name, owner) values
    ('chat-media', grp::text || '/t43.webp', erin), ('chat-media', grp::text || '/t43-loose.webp', erin),
    ('chat-media', grp::text || '/t43-frank.webp', frank);
  execute 'set local role authenticated';
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  insert into public.messages (conversation_id, body) values (grp, null) returning id into m2;
  insert into public.message_attachments (message_id, storage_path, mime_type) values (m2, grp::text || '/t43.webp', 'image/webp');
  perform set_config('request.jwt.claims', json_build_object('sub', frank, 'role', 'authenticated')::text, true);
  select count(*) into n from storage.objects where bucket_id = 'chat-media' and name = grp::text || '/t43.webp';
  if n <> 1 then raise exception 'FAIL T43: participant cannot open an attached image'; end if;
  select count(*) into n from storage.objects where bucket_id = 'chat-media' and name = grp::text || '/t43-loose.webp';
  if n <> 0 then raise exception 'FAIL T43b: participant opens an upload that is not attached to any message'; end if;
  insert into public.messages (conversation_id, body) values (grp, 'look at this') returning id into m3;
  failed := false;
  begin
    insert into public.message_attachments (message_id, storage_path, mime_type) values (m3, grp::text || '/t43-loose.webp', 'image/webp');
  exception when others then failed := true;
  end;
  if not failed then raise exception 'FAIL T43c: attached someone else''s upload to own message'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  update public.messages set deleted_at = now() where id = m2;
  select count(*) into n from public.message_attachments where message_id = m2;
  if n <> 0 then raise exception 'FAIL T43d: unsent photo-only message keeps its attachment'; end if;
  select count(*) into n from storage.objects where bucket_id = 'chat-media' and name = grp::text || '/t43.webp';
  if n <> 1 then raise exception 'FAIL T43e: uploader cannot open (and so delete) their own file'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', frank, 'role', 'authenticated')::text, true);
  select count(*) into n from storage.objects where bucket_id = 'chat-media' and name = grp::text || '/t43.webp';
  if n <> 0 then raise exception 'FAIL T43f: unsent image still visible to another participant'; end if;
  insert into public.messages (conversation_id, body) values (grp, null) returning id into m3;
  insert into public.message_attachments (message_id, storage_path, mime_type) values (m3, grp::text || '/t43-frank.webp', 'image/webp');
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  perform public.mod_take_action('message', m3, 'remove_content', 'Community Guidelines §2 Harassment', 'Removed after review.');
  perform set_config('request.jwt.claims', json_build_object('sub', erin, 'role', 'authenticated')::text, true);
  select count(*) into n from storage.objects where bucket_id = 'chat-media' and name = grp::text || '/t43-frank.webp';
  if n <> 0 then raise exception 'FAIL T43g: image of a removed photo-only message still visible to participants'; end if;
  results := array_append(results, 'T43 chat images: attached-only, own uploads only, hidden when unsent or removed'::text); passed := passed + 1;

  -- T23 data export + account deletion
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  j := public.export_my_data();
  if jsonb_array_length(j->'posts') < 3 then raise exception 'FAIL T23: export incomplete'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub', bob, 'role', 'authenticated')::text, true);
  perform public.delete_my_account();
  execute 'reset role';
  select count(*) into n from public.profiles where id = bob;
  if n <> 0 then raise exception 'FAIL T23b: account not deleted'; end if;
  select count(*) into n from public.messages where conversation_id = conv and sender_id is null and body is null;
  if n < 1 then raise exception 'FAIL T23c: deleted user messages not erased'; end if;
  select count(*) into n from public.rate_limit_events where user_id = bob;
  if n <> 0 then raise exception 'FAIL T23d: rate-limit rows keep deleted user id'; end if;
  -- alice deletes her account: her communities pass to the next admin/member
  execute 'set local role authenticated';
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  insert into public.community_members (community_id, user_id) values (pub_comm, dave);
  insert into public.event_attendees (event_id, user_id, status) values (ev, dave, 'interested');
  perform set_config('request.jwt.claims', json_build_object('sub', alice, 'role', 'authenticated')::text, true);
  perform public.delete_my_account();
  execute 'reset role';
  select count(*) into n from public.community_members where community_id = pub_comm and user_id = dave and role = 'owner';
  if n <> 1 then raise exception 'FAIL T23e: community not handed over to remaining member'; end if;
  select count(*) into n from public.events where id = ev;
  if n <> 0 then raise exception 'FAIL T23f: deleted organiser events remain'; end if;
  select count(*) into n from public.notifications where user_id = dave and type = 'event_cancelled' and entity_id = ev;
  if n <> 1 then raise exception 'FAIL T23g: attendees not told the event is cancelled'; end if;
  results := array_append(results, 'T23 GDPR export + deletion (messages erased, ids scrubbed, communities handed over, events removed)'::text); passed := passed + 1;

  -- T24 anonymous visitors
  execute 'set local role anon';
  perform set_config('request.jwt.claims', json_build_object('role', 'anon')::text, true);
  select count(*) into n from public.posts;
  if n <> 0 then raise exception 'FAIL T24: anon reads posts'; end if;
  select count(*) into n from public.communities where id = priv_comm;
  if n <> 0 then raise exception 'FAIL T24b: anon reads private community'; end if;
  select count(*) into n from public.communities where id = pub_comm;
  if n <> 1 then raise exception 'FAIL T24c: anon cannot read public community'; end if;
  select count(*) into n from public.profiles where id = alice;
  if n <> 0 then raise exception 'FAIL T24d: anon reads members-only profile'; end if;
  failed := false;
  begin insert into public.posts (body) values ('anon post');
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T24e: anon inserted post'; end if;
  failed := false;
  begin j := public.purge_demo_data();
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T24f: anon can call purge_demo_data'; end if;
  failed := false;
  begin j := public.admin_stats();
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T24g: anon can call admin_stats'; end if;
  if private.is_internal() then raise exception 'FAIL T24h: anon treated as internal/trusted (app.internal=%, role=%, uid=%)', current_setting('app.internal', true), auth.role(), auth.uid(); end if;
  failed := false;
  begin insert into public.feature_flags (key, enabled) values ('evil_flag', true);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T24i: anon wrote feature flag'; end if;
  results := array_append(results, 'T24 anonymous: public communities/events only; no admin/purge RPCs; never trusted'::text); passed := passed + 1;

  execute 'reset role';
  raise exception 'TEST RESULT: % passed%', passed, E'\n - ' || array_to_string(results, E'\n - ');
end
$tests$;
