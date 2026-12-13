-- =====================================================================
-- 008_demo_seed.sql — SYNTHETIC DEMO CONTENT (pre-launch preview only)
--
-- * Every row is flagged is_demo = true and the UI shows a "Demo" badge.
-- * Personas are fictional. They are not based on real people, were not
--   scraped from anywhere, use reserved *.invalid e-mail addresses and have
--   NO password: nobody can sign in as them.
-- * Businesses are fictional sample listings, not real shops.
-- * Remove everything before public launch:  select public.purge_demo_data();
--   (launch checklist item LC-DATA-01).
-- Idempotent: does nothing if demo personas already exist.
-- =====================================================================
do $seed$
declare
  u uuid[] := array[]::uuid[];
  names text[][] := array[
    ['demo_amara',  'Amara (demo)',  'berlin',    'Product designer, jollof diplomat. Demo account with sample content.'],
    ['demo_kwame',  'Kwame (demo)',  'frankfurt', 'Finance by day, Afrobeats DJ by night. Demo account with sample content.'],
    ['demo_fatou',  'Fatou (demo)',  'hamburg',   'Nurse, newcomer helper, always has a good tailor tip. Demo account.'],
    ['demo_tendai', 'Tendai (demo)', 'cologne',   'Master''s student at a Cologne university. Demo account with sample content.'],
    ['demo_lina',   'Lina (demo)',   'munich',    'Food blogger exploring the diaspora kitchens of Europe. Demo account.'],
    ['demo_yusuf',  'Yusuf (demo)',  'stuttgart', 'Engineer and dad of two. Demo account with sample content.'],
    ['demo_chioma', 'Chioma (demo)', 'berlin',    'Founder, community organizer. Demo account with sample content.'],
    ['demo_jonas',  'Jonas (demo)',  'frankfurt', 'Ally, salsa & afro-house fan, learning Twi. Demo account.']
  ];
  i integer; uid uuid; c uuid[] := array[]::uuid[]; cid uuid; p uuid[] := array[]::uuid[]; pid uuid; e uuid;
begin
  if exists (select 1 from public.profiles where is_demo and username = 'demo_amara') then
    raise notice 'demo seed already present, skipping';
    return;
  end if;
  perform set_config('app.internal', 'on', true);

  -- ---------- personas (no password, reserved domain) ----------
  for i in 1 .. array_length(names, 1) loop
    uid := gen_random_uuid();
    insert into auth.users (id, email, raw_user_meta_data, raw_app_meta_data)
    values (uid, names[i][1] || '@demo.invalid',
            jsonb_build_object('username', names[i][1], 'display_name', names[i][2]),
            jsonb_build_object('is_demo', true));
    update public.profiles set bio = names[i][4], city_id = names[i][3], onboarding_completed = true,
           languages = array['en'], interests = array['events','food','music']
     where id = uid;
    u := u || uid;
  end loop;

  -- ---------- communities ----------
  insert into public.communities (slug, name, tagline, description, category, visibility, requires_approval, city_id, country_code, created_by, rules, is_demo)
  values
   ('demo-afro-professionals-berlin', 'Afro Professionals Berlin', 'Careers, mentoring and after-work meetups.',
    'A space for African and diaspora professionals in Berlin to share jobs, mentor each other and meet after work. Everyone is welcome.',
    'professional', 'public', false, 'berlin', 'DE', u[7], '1. Be kind. 2. No spam or MLM. 3. Job posts need a salary range.', true),
   ('demo-frankfurt-afrobeats', 'Frankfurt Afrobeats Collective', 'Nights out, DJs and dance classes in Rhine-Main.',
    'We share Afrobeats, Amapiano and Afro-house events across Frankfurt, Offenbach and Mainz.',
    'music', 'public', false, 'frankfurt', 'DE', u[2], 'Respect everyone on and off the dance floor.', true),
   ('demo-hamburg-newcomers', 'Hamburg Newcomers Help Desk', 'Anmeldung, housing, doctors: ask anything.',
    'Just arrived in Hamburg? Ask about registration, housing, health insurance and finding your way. No legal advice, but lots of lived experience.',
    'newcomers', 'public', false, 'hamburg', 'DE', u[3], 'Never share ID documents or bank details in posts.', true),
   ('demo-nrw-african-students', 'NRW African Students Network', 'Study groups, internships and Friday hangouts.',
    'Students from Cologne, Düsseldorf, Bonn, Aachen and the Ruhr area.',
    'university', 'public', false, 'cologne', 'DE', u[4], 'Students and alumni welcome.', true),
   ('demo-munich-food-culture', 'Munich Food & Culture Club', 'Supper clubs, markets and recipe swaps.',
    'From suya to injera: we cook, eat and explore together in Munich.',
    'food', 'public', false, 'munich', 'DE', u[5], 'Credit the cook!', true),
   ('demo-stuttgart-family-saturdays', 'Stuttgart Family Saturdays', 'Playdates, heritage language circles, picnics.',
    'Parents raising kids between cultures in the Stuttgart region.',
    'family', 'private', true, 'stuttgart', 'DE', u[6], 'Members are approved by the organizers. No photos of children without consent.', true),
   ('demo-women-in-tech-circle', 'Women in Tech Circle', 'A private circle for women of African heritage in tech.',
    'Private, approval-only space for peer support, salary transparency and referrals.',
    'professional', 'private', true, 'berlin', 'DE', u[1], 'What is shared here stays here.', true);

  select array_agg(id order by created_at, slug) into c from public.communities where is_demo;

  -- memberships (owner rows were created by the community trigger)
  insert into public.community_members (community_id, user_id, role, status)
  select cm.cid, cm.uid, cm.role::public.community_role, 'active'
  from (values
    ((select id from public.communities where slug='demo-afro-professionals-berlin'), u[1], 'admin'),
    ((select id from public.communities where slug='demo-afro-professionals-berlin'), u[2], 'member'),
    ((select id from public.communities where slug='demo-afro-professionals-berlin'), u[8], 'member'),
    ((select id from public.communities where slug='demo-frankfurt-afrobeats'), u[8], 'moderator'),
    ((select id from public.communities where slug='demo-frankfurt-afrobeats'), u[1], 'member'),
    ((select id from public.communities where slug='demo-frankfurt-afrobeats'), u[4], 'member'),
    ((select id from public.communities where slug='demo-hamburg-newcomers'), u[4], 'member'),
    ((select id from public.communities where slug='demo-hamburg-newcomers'), u[6], 'member'),
    ((select id from public.communities where slug='demo-nrw-african-students'), u[2], 'member'),
    ((select id from public.communities where slug='demo-munich-food-culture'), u[1], 'member'),
    ((select id from public.communities where slug='demo-munich-food-culture'), u[3], 'member'),
    ((select id from public.communities where slug='demo-stuttgart-family-saturdays'), u[3], 'member'),
    ((select id from public.communities where slug='demo-women-in-tech-circle'), u[7], 'admin')
  ) as cm(cid, uid, role)
  on conflict do nothing;

  -- follows
  insert into public.follows (follower_id, followee_id)
  values (u[1],u[7]),(u[7],u[1]),(u[2],u[8]),(u[8],u[2]),(u[3],u[4]),(u[4],u[1]),(u[5],u[1]),(u[6],u[3]),(u[8],u[1])
  on conflict do nothing;

  -- ---------- events (relative dates so the demo never goes stale) ----------
  insert into public.events (title, description, category, starts_at, ends_at, mode, venue_name, city_id, community_id, organizer_id, visibility, capacity, price_info, is_demo)
  values
   ('After-work mixer: careers in climate tech', 'Short lightning talks, then drinks and conversation. Bring business cards or just yourself.',
    'professional', date_trunc('day', now()) + interval '3 days 18 hours 30 minutes', date_trunc('day', now()) + interval '3 days 21 hours',
    'in_person', 'Demo venue, Kreuzberg', 'berlin', (select id from public.communities where slug='demo-afro-professionals-berlin'), u[7], 'public', 80, 'Free', true),
   ('Amapiano & Afrobeats Night', 'Three DJs, one dance floor. 18+. Door policy: respect.',
    'party', date_trunc('day', now()) + interval '6 days 22 hours', date_trunc('day', now()) + interval '7 days 4 hours',
    'in_person', 'Demo club, Ostend', 'frankfurt', (select id from public.communities where slug='demo-frankfurt-afrobeats'), u[2], 'public', 250, '12 € at the door', true),
   ('Newcomer Q&A: Anmeldung, insurance, housing', 'Volunteers share what worked for them. Not legal advice.',
    'meetup', date_trunc('day', now()) + interval '9 days 17 hours', date_trunc('day', now()) + interval '9 days 19 hours',
    'in_person', 'Demo community centre, St. Georg', 'hamburg', (select id from public.communities where slug='demo-hamburg-newcomers'), u[3], 'public', 40, 'Free', true),
   ('Study night + jollof', 'Bring your laptop; we bring the food.',
    'students', date_trunc('day', now()) + interval '12 days 18 hours', null,
    'in_person', 'Demo library café', 'cologne', (select id from public.communities where slug='demo-nrw-african-students'), u[4], 'public', null, 'Free', true),
   ('Supper club: West African street food', 'Six courses, one long table, recipes to take home.',
    'food', date_trunc('day', now()) + interval '16 days 19 hours', date_trunc('day', now()) + interval '16 days 23 hours',
    'in_person', 'Demo kitchen, Glockenbach', 'munich', (select id from public.communities where slug='demo-munich-food-culture'), u[5], 'public', 24, '35 € incl. food', true),
   ('Online: salary transparency session', 'Members-only online session.',
    'online', date_trunc('day', now()) + interval '20 days 19 hours', date_trunc('day', now()) + interval '20 days 20 hours',
    'online', null, null, (select id from public.communities where slug='demo-women-in-tech-circle'), u[7], 'community', null, 'Free', true);

  update public.events set online_url = 'https://example.invalid/meeting' where is_demo and mode = 'online';
  -- approximate pins: city centroid plus a small deterministic offset (no real venues)
  update public.events ev set lat = ci.lat + ((abs(hashtext(ev.title)) % 100) - 50) / 5000.0,
                              lng = ci.lng + ((abs(hashtext(reverse(ev.title))) % 100) - 50) / 3000.0
    from public.cities ci where ci.id = ev.city_id and ev.is_demo and ev.mode <> 'online';

  insert into public.event_attendees (event_id, user_id, status)
  select e.id, x.uid, x.st::public.rsvp_status
  from public.events e
  join (values
    ('After-work mixer: careers in climate tech', u[1], 'going'), ('After-work mixer: careers in climate tech', u[2], 'interested'),
    ('After-work mixer: careers in climate tech', u[8], 'going'),
    ('Amapiano & Afrobeats Night', u[8], 'going'), ('Amapiano & Afrobeats Night', u[1], 'going'), ('Amapiano & Afrobeats Night', u[4], 'interested'),
    ('Newcomer Q&A: Anmeldung, insurance, housing', u[6], 'going'),
    ('Study night + jollof', u[2], 'interested'),
    ('Supper club: West African street food', u[1], 'going'), ('Supper club: West African street food', u[3], 'going')
  ) as x(title, uid, st) on x.title = e.title
  where e.is_demo
  on conflict do nothing;

  -- ---------- posts ----------
  insert into public.posts (author_id, community_id, body, visibility, city_id, is_demo, created_at) values
   (u[7], (select id from public.communities where slug='demo-afro-professionals-berlin'),
    'Karibu to everyone who joined this week! Introduce yourself below: name, field, and one thing you want to learn this year.', 'community', 'berlin', true, now() - interval '2 hours'),
   (u[1], (select id from public.communities where slug='demo-afro-professionals-berlin'),
    'We are hiring a junior UX researcher (Berlin, hybrid, 48–55k). Happy to refer anyone from this group, DM me.', 'community', 'berlin', true, now() - interval '5 hours'),
   (u[2], (select id from public.communities where slug='demo-frankfurt-afrobeats'),
    'Set list for Saturday is locked. Expect a two-hour Amapiano block after midnight. Who is coming?', 'community', 'frankfurt', true, now() - interval '1 day'),
   (u[3], (select id from public.communities where slug='demo-hamburg-newcomers'),
    'PSA: the Bürgeramt appointment portal releases new slots early in the morning. Check before 8 am!', 'community', 'hamburg', true, now() - interval '3 hours'),
   (u[4], (select id from public.communities where slug='demo-nrw-african-students'),
    'Anyone else writing their thesis this semester? Let''s do a weekly accountability call.', 'community', 'cologne', true, now() - interval '20 hours'),
   (u[5], (select id from public.communities where slug='demo-munich-food-culture'),
    'Found plantain at a market stall near the Viktualienmarkt today. Recipe swap thread: share your best kelewele.', 'community', 'munich', true, now() - interval '7 hours'),
   (u[1], null, 'First week on Hodi. Love that I can find events without joining 40 group chats.', 'public', 'berlin', true, now() - interval '30 minutes'),
   (u[8], null, 'Learning Twi with an app and a very patient friend. Me da wo ase!', 'public', 'frankfurt', true, now() - interval '9 hours'),
   (u[6], null, 'Looking for weekend football for 8–10 year olds in Stuttgart. Recommendations welcome.', 'public', 'stuttgart', true, now() - interval '1 day 4 hours'),
   (u[3], null, 'Reminder: you never have to share your phone number to chat here. Use message requests.', 'public', 'hamburg', true, now() - interval '2 days'),
   (u[7], null, 'Organizers: you can now pin event announcements in your community. Try it.', 'followers', 'berlin', true, now() - interval '4 hours'),
   (u[7], (select id from public.communities where slug='demo-women-in-tech-circle'),
    'Salary survey results are in the pinned doc for members. Thank you for contributing anonymously.', 'community', 'berlin', true, now() - interval '6 hours');

  select array_agg(id order by created_at desc) into p from public.posts where is_demo;

  insert into public.comments (post_id, author_id, body, is_demo)
  select x.pid, x.uid, x.body, true from (values
    ((select id from public.posts where is_demo and body like 'Karibu to everyone%'), u[1], 'Amara, product design. This year: learning to give better feedback.'),
    ((select id from public.posts where is_demo and body like 'Karibu to everyone%'), u[8], 'Jonas, data engineer and long-time ally. Here for the mentoring!'),
    ((select id from public.posts where is_demo and body like 'Set list for%'), u[1], 'Coming with three friends!'),
    ((select id from public.posts where is_demo and body like 'PSA: the Bürgeramt%'), u[6], 'Can confirm, this worked for me.'),
    ((select id from public.posts where is_demo and body like 'First week on Hodi%'), u[7], 'Karibu!'),
    ((select id from public.posts where is_demo and body like 'Looking for weekend football%'), u[3], 'Ask in the Family Saturdays group, a few parents organise this.')
  ) as x(pid, uid, body);

  insert into public.reactions (post_id, user_id, type)
  select p2.id, r.uid, r.t from public.posts p2
  cross join lateral (values (u[1],'love'),(u[2],'fire'),(u[3],'clap'),(u[8],'love')) as r(uid, t)
  where p2.is_demo and p2.visibility in ('public','community') and r.uid <> p2.author_id
    and (p2.community_id is null or exists (select 1 from public.community_members m
         where m.community_id = p2.community_id and m.user_id = r.uid and m.status = 'active'))
  on conflict do nothing;

  -- keep engagement counters consistent with the inserted rows
  update public.posts po set
    comment_count  = (select count(*) from public.comments cm where cm.post_id = po.id and cm.removed_at is null),
    reaction_count = (select count(*) from public.reactions r where r.post_id = po.id)
  where po.is_demo;

  -- ---------- businesses (fictional sample listings) ----------
  insert into public.businesses (slug, name, category, description, city_id, status, submitted_by, owner_id, is_demo, opening_hours)
  values
   ('demo-mama-kitchen-berlin', 'Sample: West African Kitchen', 'restaurant', 'Fictional demo listing to show how the directory works.', 'berlin', 'approved', u[7], u[7], true, '{"mon-fri":"12:00-22:00","sat":"14:00-23:00"}'),
   ('demo-afro-grocery-frankfurt', 'Sample: Afro-Caribbean Grocery', 'grocery', 'Fictional demo listing: plantain, yam, spices, hair care.', 'frankfurt', 'approved', u[2], u[2], true, null),
   ('demo-braids-studio-hamburg', 'Sample: Braids & Natural Hair Studio', 'hair_beauty', 'Fictional demo listing for a hair studio.', 'hamburg', 'approved', u[3], u[3], true, null),
   ('demo-tailor-cologne', 'Sample: Wax-Print Tailor', 'fashion', 'Fictional demo listing for a tailor.', 'cologne', 'approved', u[4], u[4], true, null),
   ('demo-barber-munich', 'Sample: Fade Masters Barber', 'barber', 'Fictional demo listing for a barber shop.', 'munich', 'approved', u[5], u[5], true, null),
   ('demo-pending-catering', 'Sample: Event Catering (pending review)', 'restaurant', 'Fictional listing waiting for moderation.', 'stuttgart', 'pending', u[6], u[6], true, null);

  update public.businesses b set lat = ci.lat + ((abs(hashtext(b.slug)) % 100) - 50) / 5000.0,
                                lng = ci.lng + ((abs(hashtext(reverse(b.slug))) % 100) - 50) / 3000.0
    from public.cities ci where ci.id = b.city_id and b.is_demo;

  -- ---------- preview announcement ----------
  insert into public.announcements (title, body, city_id, is_active)
  values ('Welcome to the Hodi preview', 'This is a pre-launch preview. Content marked "Demo" is sample data and will be removed before launch.', null, true);

  perform set_config('app.internal', '', true);
  raise notice 'demo seed inserted: % personas, % communities', array_length(u, 1), array_length(c, 1);
end
$seed$;
