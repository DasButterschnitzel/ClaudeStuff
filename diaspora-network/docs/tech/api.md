# Hodi — API reference (Supabase / Lovable Cloud)

Hodi has no custom REST server. Web and Android clients talk to the shared Supabase backend through `@supabase/supabase-js` v2:

- **PostgREST** for table reads/writes (always filtered by Row Level Security),
- **RPC** (`supabase.rpc(name, args)`) for operations that need several writes or extra checks,
- **Storage** for images,
- **Realtime** for messages, notifications, comments and RSVPs,
- **Auth** for sign-up, sign-in, password reset, Google OAuth.

Only the project URL and the **publishable (anon) key** are shipped to clients. The `service_role` key is never used in client code. All examples assume a signed-in session unless marked *public*.

Helper predicates used by RLS (`is_staff`, `has_role`, `is_blocked_between`, …) live in the `private` schema, which the Data API does not expose: clients cannot call them. Roles are read from the `user_roles` table (own rows only). The callable surface is exactly the `public` functions listed in `database-schema.md` → Functions.

Errors raised by the database carry a machine-readable prefix in `error.message`; clients should map them to friendly copy:

| prefix | meaning | suggested UI copy |
|---|---|---|
| `RATE_LIMITED` | sliding-window limit hit | "You're doing that a lot. Try again in a few minutes." |
| `ACCOUNT_RESTRICTED` | suspended/restricted/banned account, or the 18+ declaration is missing | "Your account can't do this right now. See Settings → Account status." |
| `BLOCKED` | a block exists between users | "You can't interact with this account." |
| `BLOCKED_LINK` | link to a blocked domain | "That link isn't allowed on Hodi." |
| `CONSENT_REQUIRED` | heritage tags without consent | open the consent sheet |
| `INVITE_ONLY` | hidden community without invite | "This community is invite-only." |
| `EVENT_FULL` / `EVENT_ENDED` / `EVENT_UNAVAILABLE` | RSVP not possible | "This event is full / over / no longer available." |
| `REQUEST_PENDING` | message request not yet accepted, or 3-message cap reached | "Wait for them to say Karibu." |
| `DM_CLOSED` | recipient's DM policy or a declined request | "This person isn't accepting messages from you." |
| `MEMBERS_ONLY` / `NOT_A_PARTICIPANT` | not a member / participant | "Join the community first." / "You're not in this conversation." |
| `GROUP_FULL` | a group chat would exceed 100 people | "Groups can have up to 100 people." |
| `INVALID_INVITE` | expired or used-up invite code | "This invite link has expired." |
| `INVALID` / `INVALID_ACTION` / `NOT_FOUND` | bad input / unknown action / missing row | generic validation message |
| `FORBIDDEN` / `UNAUTHENTICATED` | missing rights / no session | generic / redirect to sign-in |

## 1. Auth

```ts
// Sign up — no phone number. 18+ and terms consent are recorded right after.
const { data, error } = await supabase.auth.signUp({
  email, password,
  // age_confirmed: only when the 18+ box is ticked; the server stamps profiles.age_confirmed_at
  // (write-once, server time). Posting, reacting, joining, RSVPs and follows need it.
  options: { data: { username, display_name, age_confirmed: 'true' }, emailRedirectTo: `${origin}/auth/callback` },
});
// after the session exists (email confirmed):
await supabase.from('consent_records').insert([
  { purpose: 'terms', version: TERMS_VERSION, granted: true, source: 'web' },
  { purpose: 'privacy', version: PRIVACY_VERSION, granted: true, source: 'web' },
  { purpose: 'age_18_plus', version: '1', granted: true, source: 'web' },
]);
await supabase.from('profiles').update({ age_confirmed_at: new Date().toISOString() }).eq('id', user.id);

await supabase.auth.signInWithPassword({ email, password });
await supabase.auth.resetPasswordForEmail(email, { redirectTo: `${origin}/auth/reset-password` });
await supabase.auth.updateUser({ password: newPassword });
await supabase.auth.signInWithOAuth({ provider: 'google' }); // optional, needs owner-configured OAuth client
```

A database trigger (`handle_new_user`) creates `profiles`, `user_settings`, `account_restrictions` and the base `user` role for every new auth user. Usernames are normalised to `^[a-z0-9_.]{3,30}$` and made unique.

## 2. Profiles & settings

```ts
supabase.from('profiles').select('*').eq('username', name).single();          // RLS: public / members / blocks
supabase.from('profiles').update({ display_name, bio, city_id, languages, interests, profile_visibility }).eq('id', me);
supabase.from('user_settings').select('*').eq('user_id', me).single();         // owner only
supabase.from('user_settings').update({ dm_policy: 'requests', show_read_receipts: false, discoverable: true }).eq('user_id', me);

// Optional heritage tags (special-category-adjacent): consent first, private by default
await supabase.from('consent_records').insert({ purpose: 'heritage_affiliations', version: '1', granted: true, source: 'web' });
await supabase.from('profile_heritage').upsert({ user_id: me, tags: ['Ghanaian', 'Afro-German'], visibility: 'private' });
// withdrawing consent deletes the tags server-side:
await supabase.from('consent_records').insert({ purpose: 'heritage_affiliations', version: '1', granted: false, source: 'web' });
```

Follow / block:

```ts
supabase.from('follows').insert({ follower_id: me, followee_id: other });
supabase.from('follows').delete().match({ follower_id: me, followee_id: other });
supabase.from('blocks').insert({ blocker_id: me, blocked_id: other });   // removes follows both ways, declines pending DM requests
supabase.rpc('get_my_blocked_accounts');   // [{ blocked_id, username, display_name, avatar_url, blocked_at }] (profiles RLS hides blocked users, so don't embed profiles)
supabase.from('blocks').delete().eq('blocker_id', me).eq('blocked_id', other);   // unblock
```

## 3. Feed & posts

```ts
// tabs: 'following' | 'local' | 'discover' | 'community' | 'profile'; keyset pagination by created_at
const { data: posts } = await supabase.rpc('get_feed', {
  p_tab: 'local', p_before: cursor ?? null, p_limit: 20, p_city: 'berlin', p_community: null, p_author: null,
});
// then hydrate authors/media/my reactions in one round-trip each:
supabase.from('profiles').select('id, username, display_name, avatar_url, is_verified').in('id', authorIds);
supabase.from('post_media').select('*').in('post_id', postIds);
supabase.from('reactions').select('post_id, type').eq('user_id', me).in('post_id', postIds);

supabase.from('posts').insert({ body, visibility: 'public' });                       // author_id forced server-side
supabase.from('posts').insert({ body, visibility: 'community', community_id });       // members only
supabase.from('post_media').insert({ post_id, storage_path: `${me}/${uuid}.webp`, width, height, alt_text });
supabase.from('comments').insert({ post_id, body, parent_id: null });
supabase.from('reactions').upsert({ post_id, user_id: me, type: 'fire' });
supabase.from('saved_posts').insert({ post_id });                                    // user_id forced
```

Counters (`comment_count`, `reaction_count`) are maintained by triggers and cannot be written by clients.

## 4. Communities

```ts
supabase.from('communities').select('*').eq('slug', slug).single();      // hidden ones only for members
supabase.from('communities').insert({ slug, name, tagline, description, category, visibility, requires_approval, city_id });
// creator becomes owner, community chat is created automatically
supabase.from('community_members').insert({ community_id, user_id: me });  // public: active; private: pending (join request)
supabase.from('community_members').delete().match({ community_id, user_id: me }); // leave
await supabase.rpc('manage_community_member', { p_community, p_user, p_action: 'approve' });
// actions: approve | reject | remove | ban | unban | make_member | make_moderator | make_admin | transfer_ownership
await supabase.rpc('set_membership_hidden', { p_community, p_hidden: true });
await supabase.rpc('join_community_with_invite', { p_code });             // returns community id
supabase.from('community_invites').insert({ community_id, max_uses: 50, expires_at });  // admins+
```

## 5. Messaging

```ts
const { data: conversationId } = await supabase.rpc('start_direct_conversation', { p_other: userId });
// becomes a message request ("Send a Hodi") unless the recipient follows you or allows everyone
const { data: inbox } = await supabase.rpc('get_inbox');   // includes my_status ('active'|'request'), unread_count, other user
// group/community invitations (my_status 'request'): last_message_body/sender are null until accepted
// community chats: members who hid their membership are not listed as participants (except to themselves, staff, community moderators)
await supabase.rpc('respond_message_request', { p_conversation, p_accept: true }); // "Karibu"
supabase.from('messages').select('*').eq('conversation_id', id).order('created_at', { ascending: false }).limit(50);
supabase.from('messages').insert({ conversation_id: id, body, reply_to_id });
supabase.from('messages').update({ body: null }).eq('id', messageId);      // unsend (own message)
await supabase.rpc('mark_conversation_read', { p_conversation: id });
const { data: receipts } = await supabase.rpc('get_read_receipts', { p_conversation: id }); // reciprocal setting
// Groups: max 100 people (GROUP_FULL). Each invitee gets the same consent rules as a DM:
// 'active' if they follow the inviter or allow everyone, a 'request' otherwise (they can't read
// the group until they accept), and nobody is added whose dm_policy is 'following_only'
// unless they follow the inviter. Blocked users are skipped silently.
const { data: groupId } = await supabase.rpc('create_group_conversation', { p_title, p_members: [a, b, c] });
const { data: added } = await supabase.rpc('add_group_members', { p_conversation, p_members }); // integer: how many were added (owners/admins only)
await supabase.rpc('leave_conversation', { p_conversation });
supabase.from('conversation_participants').update({ muted_until }).match({ conversation_id, user_id: me });

// Realtime: new messages (RLS-filtered). conversation_participants is NOT published: refetch get_inbox().
supabase.channel(`conv:${id}`)
  .on('postgres_changes', { event: 'INSERT', schema: 'public', table: 'messages', filter: `conversation_id=eq.${id}` }, onMessage)
  .subscribe();
// Typing (ephemeral broadcast). Only show the other person's typing if rpc('typing_allowed', { p_user: other })
// is true (requires an active shared conversation and their show_typing setting).
const ch = supabase.channel(`conversation:${id}`); ch.send({ type: 'broadcast', event: 'typing', payload: { user: me } });
```

Attachments: upload to `chat-media/<conversation_id>/<uuid>.<ext>` (participants only), insert `message_attachments`, display with `createSignedUrl(path, 3600)`.

Messages are encrypted in transit (TLS) and at rest by the hosting provider. **They are not end-to-end encrypted** and the product must not claim so.

## 6. Events

```ts
// online_url is not selectable (column privileges): name the columns, select('*') fails with 42501
const EVENT_COLUMNS = 'id, title, description, cover_url, category, starts_at, ends_at, timezone, mode, venue_name, address, city_id, lat, lng, ticket_url, price_info, capacity, community_id, organizer_id, visibility, attendee_visibility, status, going_count, interested_count, is_featured, is_demo, removed_at, created_at, updated_at';
supabase.from('events').select(EVENT_COLUMNS).gte('starts_at', new Date().toISOString()).eq('city_id', city).order('starts_at').range(0, 19);
supabase.rpc('get_event_online_url', { p_event: id });  // text | null: organiser, event managers, staff, and going/interested attendees only
supabase.from('events').insert({ title, description, category, starts_at, ends_at, mode, venue_name, address, city_id, capacity, visibility, attendee_visibility, online_url }).select(EVENT_COLUMNS);
supabase.from('event_attendees').upsert({ event_id, user_id: me, status: 'going' });   // EVENT_FULL when capacity reached
supabase.from('event_attendees').select('user_id, status, profiles(username, display_name, avatar_url)').eq('event_id', id); // per attendee_visibility
supabase.from('events').update({ status: 'cancelled' }).eq('id', id);                    // organizer; going + interested get event_cancelled (reason 'cancelled')
supabase.from('events').delete().eq('id', id);                                           // organizer; attendees get event_cancelled (reason 'deleted')
supabase.from('event_comments').insert({ event_id, body });
// private events: event managers invite people; the invitee gets an event_invite notification
supabase.from('event_invites').insert({ event_id, user_id, invited_by: me });   // blocked people refused; 100/day → RATE_LIMITED
supabase.from('event_invites').select('user_id, created_at').eq('event_id', id);  // managers see all, invitees their own row
supabase.from('event_invites').delete().eq('event_id', id).eq('user_id', user);
```

`.ics` export is generated client-side from the event row (no server endpoint).

## 7. Map, search, discovery

```ts
supabase.rpc('get_map_items', { p_kinds: ['community', 'event', 'business'] }); // public; no user locations ever
supabase.rpc('get_city_activity');                                              // public; member counts < 10 shown as 0
supabase.rpc('search_all', { p_query: 'afrobeats' });                           // profiles (discoverable only), communities, events, businesses; every row has is_demo; blocked people and their events left out
supabase.from('cities').select('*').order('name');                              // public
```

Communities are placed at the city centroid plus a deterministic offset; events use their venue pin or the centroid.

## 8. Businesses

```ts
supabase.from('businesses').insert({ slug, name, category, description, city_id, address, website, instagram }); // status forced to 'pending'
supabase.from('businesses').select('*').eq('status', 'approved').eq('city_id', city);
```

## 9. Notifications

```ts
supabase.from('notifications').select('*').order('created_at', { ascending: false }).limit(30);
supabase.from('notifications').update({ read_at: new Date().toISOString() }).is('read_at', null);
supabase.channel('notif').on('postgres_changes', { event: 'INSERT', schema: 'public', table: 'notifications', filter: `user_id=eq.${me}` }, cb).subscribe();
supabase.from('push_tokens').upsert({ token, platform: 'android' });   // FCM token from @capacitor/push-notifications
// notifications.type: follow, comment, reply, reaction, rsvp, join_request, join_approved, message_request,
// group_invite, group_added, event_cancelled, event_invite, community_ownership, report_update, moderation,
// appeal_decision, business_review (render unknown types generically).
```

Notification types written by the backend: `follow`, `comment`, `reply`, `reaction`, `message_request`, `group_invite`, `group_added`, `join_request`, `join_approved`, `rsvp`, `event_cancelled` (`data.event_title`, `data.reason` = `cancelled` | `deleted` | `organiser_left`; the event no longer exists unless the reason is `cancelled`), `event_invite` (`entity_id` = event, `data.event_title`, `data.starts_at`), `community_ownership`, `business_review`, `report_update`, `moderation`, `appeal_decision`. Push delivery requires an FCM server integration (Edge Function) and the owner's Firebase project — see `docs/tech/deployment.md` (blocked until credentials exist).

## 10. Safety, privacy & GDPR

```ts
supabase.from('reports').insert({ target_type: 'post', target_id, reason: 'harassment', details,
  illegal_content_notice: false });         // snapshot of the content is stored server-side
supabase.from('reports').select('*').eq('reporter_id', me);                    // "My reports"
supabase.from('moderation_actions').select('*').eq('target_user_id', me);       // statements of reasons
supabase.from('appeals').insert({ moderation_action_id, body });
const { data: exportJson } = await supabase.rpc('export_my_data');             // download as JSON
await supabase.rpc('delete_my_account');                                       // irreversible; delete own storage files first
supabase.from('feedback').insert({ category: 'bug', body, page: location.pathname });
```

Before `delete_my_account`, the client removes the user's files from `avatars/<uid>/`, `covers/<uid>/` and `post-media/<uid>/` via `storage.from(bucket).remove(paths)`. A scheduled cleanup for orphaned files is listed as a follow-up in the launch checklist.

## 11. Staff / Admin Center (`/admin`)

All of these are `SECURITY DEFINER` and check the caller's role server-side (`private.is_staff` / `private.has_role`); hiding the UI is not the protection. A moderator can never resolve an appeal against their own decision (only a different moderator, or a super admin).

```ts
supabase.rpc('admin_stats');                                     // users, DAU proxies, open reports, pending businesses...
supabase.rpc('admin_list_users', { p_query, p_limit: 50, p_offset: 0 });
supabase.from('reports').select('*').eq('status', 'open').order('created_at');
supabase.rpc('mod_resolve_report', { p_report, p_action: 'remove_content', p_policy: 'Community Guidelines §2', p_reason: 'Statement of reasons…', p_suspend_days: null });
supabase.rpc('mod_take_action', { p_target_type: 'user', p_target_id, p_action: 'suspend', p_policy, p_reason, p_suspend_days: 7 });
supabase.rpc('mod_set_report_status', { p_report, p_status: 'in_review' });
supabase.rpc('mod_resolve_appeal', { p_appeal, p_reverse: true, p_note });
supabase.rpc('admin_set_role', { p_user, p_role: 'moderator', p_grant: true });
supabase.rpc('admin_set_verified', { p_kind: 'community', p_id, p_verified: true });
supabase.rpc('admin_review_business', { p_business, p_status: 'approved', p_note });
supabase.rpc('admin_set_featured', { p_kind: 'event', p_id, p_featured: true });   // must render "Promoted"/"Sponsored"
supabase.from('feature_flags').update({ enabled: true }).eq('key', 'group_chats');
supabase.from('announcements').insert({ title, body, city_id: null });
supabase.from('audit_logs').select('*').order('created_at', { ascending: false }).limit(100);
```

Server-only (SQL console / service role): `bootstrap_super_admin(email)`, `purge_demo_data()`, `run_retention()`.

## 12. Pagination & limits

- Lists use keyset pagination (`created_at < cursor`) or `.range()` with page size ≤ 50; `get_feed` caps `p_limit` at 50.
- Text limits are enforced by `CHECK` constraints (posts 5,000 chars, comments/event comments 2,000, messages 4,000, bios 500, community descriptions 4,000).
- Image uploads are limited per bucket (5–10 MB, image MIME types only); clients should downscale to ≤ 2048 px and convert to WebP before upload.
