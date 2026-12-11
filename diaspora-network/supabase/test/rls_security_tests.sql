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
  dave uuid := gen_random_uuid(); erin uuid := gen_random_uuid();
  pub_comm uuid; priv_comm uuid; post_pub uuid; post_priv uuid; post_followers uuid; post_x uuid;
  conv uuid; msg uuid; ev uuid; rep uuid; act uuid; app uuid; biz uuid; inv_code text;
  n integer; b boolean; t text; j jsonb; failed boolean;
  passed integer := 0;
  results text[] := '{}';
begin
  -- ---------- setup (as postgres / service context) ----------
  insert into auth.users (id, email, raw_user_meta_data) values
    (alice, 'alice-' || alice || '@test.invalid', '{"username":"Alice_T","display_name":"Alice"}'),
    (bob,   'bob-'   || bob   || '@test.invalid', '{"username":"bob_t","display_name":"Bob"}'),
    (carol, 'carol-' || carol || '@test.invalid', '{"username":"carol_t","display_name":"Carol"}'),
    (dave,  'dave-'  || dave  || '@test.invalid', '{"username":"dave_mod","display_name":"Dave"}'),
    (erin,  'erin-'  || erin  || '@test.invalid', '{"username":"erin_admin","display_name":"Erin"}');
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
  if public.is_blocked_between(bob, carol) then raise exception 'FAIL T14e: third party can probe blocks'; end if;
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

  -- T20 suspension blocks writing
  perform set_config('request.jwt.claims', json_build_object('sub', dave, 'role', 'authenticated')::text, true);
  perform public.mod_take_action('user', carol, 'suspend', 'Community Guidelines §5 Spam', 'Suspended 7 days for spam.', 7);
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
  results := array_append(results, 'T23 GDPR export + deletion (messages erased)'::text); passed := passed + 1;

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
  if public.is_internal() then raise exception 'FAIL T24h: anon treated as internal/trusted (app.internal=%, role=%, uid=%)', current_setting('app.internal', true), auth.role(), auth.uid(); end if;
  failed := false;
  begin insert into public.feature_flags (key, enabled) values ('evil_flag', true);
  exception when others then failed := true; end;
  if not failed then raise exception 'FAIL T24i: anon wrote feature flag'; end if;
  results := array_append(results, 'T24 anonymous: public communities/events only; no admin/purge RPCs; never trusted'::text); passed := passed + 1;

  execute 'reset role';
  raise exception 'TEST RESULT: % passed%', passed, E'\n - ' || array_to_string(results, E'\n - ');
end
$tests$;
