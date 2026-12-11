# Hodi — project knowledge (mirrored into Lovable "Project knowledge")

Hodi is a social network for African and African-diaspora communities across Europe (open to everyone). Built by Butterweiche Media (Germany). Name: Swahili "Hodi" = "May I come in?" said at a door; the host answers "Karibu" (welcome). Tagline: "Say Hodi. Find your people." Product language: English (UI copy is English; i18n-ready strings).

## Non-negotiable engineering rules
- React 18 + Vite + TypeScript SPA, react-router-dom BrowserRouter, TanStack Query, Tailwind + shadcn/ui. No SSR. The same build is packaged into an Android app with Capacitor (WebView, https://localhost origin) — so: no server-only features, use `env(safe-area-inset-*)`, `100dvh`, touch targets >= 44px, no hover-only interactions, handle offline/network errors gracefully.
- Backend = Lovable Cloud (Supabase). The database schema, RLS policies, triggers, storage buckets and RPC functions ALREADY EXIST and are maintained outside the Lovable agent (source of truth: repo `diaspora-network/supabase/schema/*.sql`). NEVER create, alter or drop tables, policies, functions or buckets via migrations. If something is missing, say so in your reply instead of creating it.
- Never rely on frontend checks for authorization. RLS/RPCs enforce everything; the UI just reflects it and surfaces errors. Server errors use prefixes like `RATE_LIMITED:`, `BLOCKED:`, `ACCOUNT_RESTRICTED:`, `MEMBERS_ONLY:`, `EVENT_FULL:`, `CONSENT_REQUIRED:` — map them to friendly toasts (strip the prefix).
- No decorative non-functional buttons. Every visible control must work or be clearly marked "Coming soon". No hardcoded fake data shown as real. No fake testimonials, fake user counts, fake partner logos, or stock portraits presented as users.
- Every list has loading (skeleton), empty (designed, helpful CTA), error (retry) and success states. Paginate with cursors (created_at / starts_at), 20 items per page.
- Privacy: never ask for phone numbers; never require ethnicity, nationality, immigration status or religion. Heritage affiliations are optional, private by default and need explicit consent (consent_records purpose 'heritage_affiliations') before saving. Users are never placed on the map; only communities (city-level), public events and approved businesses are.
- No third-party trackers/analytics. Google Sign-In script loads only when the user clicks it. Map tiles from OpenFreeMap (https://tiles.openfreemap.org/styles/positron and /styles/dark... with OSM attribution) via maplibre-gl.
- Accessibility: WCAG 2.1 AA contrast, visible focus rings, aria labels on icon buttons, prefers-reduced-motion respected (also user setting `reduced_motion`), all motion optional.
- Performance: lazy-load routes, three.js and maplibre only where used; WebGL only if supported and device is capable (navigator.hardwareConcurrency >= 4, no reduced motion), else 2D fallback.

## Brand / design system ("Doorway" direction)
- Colors: Ink #15110E, Paper #FBF6EE, Sand #F1E7D8, Indigo #2D2A86 (brand), Ember #E8552E (accent, large/decorative), Ember-600 #C2401C (primary buttons, white text), Saffron #F5B700 (highlights), Palm #1D7A5A (success), Clay #B5532F, Danger #B42318. Dark mode: bg #0F0D14, surface #1A1722, elevated #242030, text #F6EFE6, muted #B9AFA3, primary Ember #F0643A, indigo tint #8E8BF0.
- Type: Display "Bricolage Grotesque" (700/800, tight tracking -0.02em), UI/body "Instrument Sans", editorial accent "Instrument Serif" italic (sparingly). Large editorial headings; strong hierarchy.
- Shape language: the arch/doorway. Arch-masked imagery (border-radius 999px 999px 24px 24px), rounded 20px cards, 14px inputs, pill buttons. Subtle adire-inspired line/dot patterns (abstract, low-contrast) for empty states and headers only — never safari, tribal or flag clichés.
- Motion: "door opening" reveals (clip-path arch), spring micro-interactions (framer-motion), 150–300ms, disabled under reduced motion.
- Logo: arch doorway (Ember stroke) with a Saffron dot inside, on Indigo rounded square. Wordmark: "hodi" lowercase in Bricolage Grotesque 800.
- Footer / about / settings show "Built by Butterweiche Media" with a logo slot (`/brand/butterweiche-media-logo.svg` placeholder until the owner supplies the original file).
- Admin area is branded "Butterweiche Media Admin Center".
