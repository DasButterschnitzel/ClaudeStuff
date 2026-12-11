# Hodi: Financial Model (narrative)

**Operator:** Butterweiche Media ([OPERATOR_LEGAL_NAME], legal form unknown)
**Prepared:** 2026-12-11
**Workbook:** [`hodi-financial-model.xlsx`](hodi-financial-model.xlsx) (same folder)

> **Read this first.** Every figure below is a **model output computed from assumptions**. None of it is a forecast, a measured result or traction. As of 2026-12-11 Hodi has **no users, no revenue, no team beyond the owner, no partners and no investors**.
>
> Each input in the workbook is flagged **SOURCED** (URL plus access date), **ASSUMPTION** (a judgement to validate) or **UNVERIFIED estimate** (a public price that could not be checked in this session). Change the inputs on the `Assumptions` sheet and every other sheet recalculates.

---

## 1. What the model is for

The model answers four questions:

1. **Running cost by scale.** What does it cost per month to run Hodi at 1k, 10k, 50k, 100k, 250k, 500k and 1M registered users?
2. **Revenue by scale.** What could it earn at each scale, under conservative, realistic and optimistic monetisation assumptions? The model only uses revenue streams that fit Hodi's privacy and safety rules (see [`monetization-strategy.md`](monetization-strategy.md)).
3. **Five-year funding need.** What does a realistic five-year path look like, sized to the market-research SOM? How much money does it need, and what does EU expansion add?
4. **Inputs to validate.** Which assumptions move the result most, and so should be tested first in the Berlin pilot?

---

## 2. How the workbook is built

| Sheet | Contents |
|---|---|
| `Read Me` | Purpose, caveats, colour key. |
| `Assumptions` | **Every input**, in sections 1–9. Each row has: ID, unit, value(s), flag, source or rationale, URL, and access date / verification status. Inputs are blue on a light-blue fill. |
| `Scenarios` | Monthly P&L at 7 scale points × 3 scenarios, with the formula logic written next to each row. It has two people options: **owner-only** (owner draw plus freelance moderation and support) and **small team** (a salaried staff table). A summary sits at the top, including the first scale point that breaks even. |
| `5-Year Plan` | Realistic case for 2027–2031 in two versions. **Case A** is Germany only. **Case B** adds NL+BE from year 3 and France from year 4. The UK is excluded. Also shows the incremental effect of EU expansion, cumulative cash, the peak funding need, and a check against the SOM. |
| `Unit Economics` | CAC by channel, blended CAC, per-MAU revenue, cost and contribution, LTV/CAC, and benchmarks (Nextdoor, Facebook Europe ARPU). |
| `Sources` | Every external source, with its URL, date and verification status. |

**Driver logic:**

- **Users.** Registered users × MAU% = MAU. MAU × DAU/MAU = DAU.
- **Revenue.** Each stream is driven by MAU, DAU or registered users. Each stream is switched on by a feature gate (a minimum user scale in `Scenarios`, or a go-live year in the 5-year plan).
- **Backend.** Costed at Supabase list prices:
  - Pro plan, plus a compute instance looked up from an MAU ladder (with read replicas from 150k MAU), minus the included compute credit.
  - Auth MAU overage, database disk, file storage, egress (split cached / uncached), Realtime connections and messages, Edge Function invocations.
  - Point-in-time-recovery (PITR) backups from 10k registered users, plus a custom domain.
- **Other tech.** Lovable plan, Resend email tiers, FCM (free), OpenFreeMap (free) with an optional MapTiler fallback switch, domains, tooling and safety tooling.
- **Operations.**
  - Moderation: paid FTE = MAX(minimum, DAU ÷ DAU-per-moderator), starting at 5k registered users.
  - Support: paid FTE = MAU ÷ MAU-per-agent, starting at 10k registered users.
  - Compliance overhead: DPO, accounting, insurance and a legal retainer. It doubles at 100k registered users.
  - Payment and ad-ops fees.
  - Acquisition spend: sign-ups × paid share × blended CAC.
- **People.** Owner draw (owner-only option), or SUM(FTE × salary) × (1 + employer on-costs) (small-team option).

**Verification of the file.** The workbook was generated with Python/openpyxl. It was then recalculated with LibreOffice 24.2 headless (`soffice --headless --calc --convert-to xlsx`). All **2,177 formulas computed with 0 errors** (#REF!, #NAME?, #VALUE!, #DIV/0!) and 0 empty results. The delivered file is the recalculated version: it keeps every formula and also stores the computed values, so viewers that don't recalculate still show numbers. The file is also set to recalculate fully when opened in Excel.

---

## 3. Verification status of prices (important)

On 2026-12-11 no vendor price could be verified:

- Direct fetching of `supabase.com/pricing` and `lovable.dev/pricing` failed because the hosts could not be resolved from the sandbox network.
- The shared web-search budget for the session was already used up.

Following the brief, prices therefore come from prior knowledge of the vendors' last-known list prices (around 2025). Each is flagged **UNVERIFIED estimate** and carries the URL to check.

| Item | Value used | Status | Check at |
|---|---|---|---|
| Supabase Pro plan | USD 25/month, incl. USD 10 compute credit, 100k MAU, 8 GB disk, 250 GB egress + 250 GB cached egress, 100 GB storage | UNVERIFIED estimate (fetch attempted, host blocked) | https://supabase.com/pricing |
| Supabase overages | MAU USD 0.00325; disk USD 0.125/GB; egress USD 0.09/GB (cached USD 0.03/GB); storage USD 0.021/GB; Realtime USD 10 per 1,000 peak connections and USD 2.50 per million messages; Edge Functions USD 2 per million | UNVERIFIED estimate | same |
| Supabase compute add-ons | Micro USD 10, Small 15, Medium 60, Large 110, XL 210, 2XL 410, 4XL 960, 8XL 1,870 per month | UNVERIFIED estimate. The MAU thresholds per tier are an ASSUMPTION. | https://supabase.com/docs/guides/platform/compute-add-ons |
| Supabase add-ons | PITR USD 100/month; custom domain USD 10/month | UNVERIFIED estimate | https://supabase.com/pricing |
| Lovable | Pro USD 25/month (Business reportedly ~USD 50). Lovable Cloud is usage-based, reportedly with a free monthly Cloud allowance. | UNVERIFIED estimate (fetch attempted, host blocked) | https://lovable.dev/pricing |
| Google Play developer registration | USD 25 one-off | UNVERIFIED estimate. Secondary support: `docs/legal/compliance-assessment.md` §10 cites USD 25 [S]. | https://support.google.com/googleplay/android-developer/answer/6112435 |
| Firebase Cloud Messaging | free | UNVERIFIED estimate | https://firebase.google.com/pricing |
| Resend (email) | Free 3,000/month; Pro USD 20 for 50k; Scale USD 90 for 100k; beyond that USD 0.90 per 1,000 (planning value) | UNVERIFIED estimate | https://resend.com/pricing |
| Postmark (alternative, reference only) | ~USD 15 for 10k emails | UNVERIFIED estimate | https://postmarkapp.com/pricing |
| OpenFreeMap | free, no key, no SLA (the app already uses it) | UNVERIFIED estimate | https://openfreemap.org |
| MapTiler (fallback, switched off) | Flex USD 25 for 500k requests; Unlimited USD 295 for 5M; overage USD 0.10 per 1,000 (planning value). The free plan is non-commercial. | UNVERIFIED estimate | https://www.maptiler.com/cloud/pricing/ |
| Domains | €100/year for ~5 domains | UNVERIFIED estimate. No domain availability has been verified (`naming-study.md` §6). | registrar |
| Trademarks | DPMA €290 (3 classes); EUIPO €1,050 (3 classes) | UNVERIFIED estimate | dpma.de, euipo.europa.eu |
| Card and Play fees | Stripe ~1.5% + €0.25 (EEA cards); Play service fee on subscriptions ~15%. Both feed blended ASSUMPTION rates (2.5% B2B, 10% supporters). | UNVERIFIED estimate | stripe.com/de/pricing, Play Console Help |

**Two caveats on the backend:**

1. **Lovable Cloud billing.** Hodi's backend runs on **Lovable Cloud** (managed Supabase). Lovable bills Cloud usage itself, so actual invoices may differ from Supabase list prices. The model uses Supabase list prices as a proxy. Before scale, compare Lovable Cloud billing with a directly contracted Supabase project in an EU region. This is also legal review item L9 in the compliance assessment.
2. **Infrastructure is not the risk.** Section 6 shows that even doubling every USD price changes the 100k-user result by only about €700/month.

---

## 4. Key assumptions (summary)

All of these are **ASSUMPTIONS** unless marked otherwise. Full detail, with rationale, is on the `Assumptions` sheet.

| Driver | Conservative | Realistic | Optimistic |
|---|---|---|---|
| MAU as % of registered | 30% | 40% | 50% |
| DAU / MAU | 12% | 20% | 30% |
| Organisers as % of MAU × paid conversion × price/month | 2% × 3% × €9 | 3% × 6% × €12 | 4% × 10% × €15 |
| Business listings per 1k registered × featured share × price/month | 5 × 5% × €19 | 8 × 10% × €29 | 12 × 15% × €39 |
| Tickets per MAU per month × avg price × take rate (from 10k registered) | 0.02 × €15 × 3% | 0.05 × €18 × 4% | 0.10 × €22 × 5% |
| Ads (from 25k registered): impressions per DAU per day × fill × net CPM | 3 × 30% × €1.50 | 4 × 50% × €3 | 6 × 70% × €6 |
| Supporter conversion × gross price/month | 0.5% × €2.99 | 1% × €3.99 | 2% × €4.99 |
| Sponsored programmes: deals per 10k MAU × €/month (from 10k registered) | 0.3 × €1,000 | 1.0 × €1,500 | 2.0 × €2,000 |
| DAU per paid moderator FTE | 10,000 | 15,000 | 25,000 |
| MAU per paid support FTE | 50,000 | 80,000 | 120,000 |
| Share of sign-ups that cost money | 50% | 30% | 15% |
| Blended CAC per paid/field sign-up (computed) | €18.30 | €7.81 | €3.71 |

**Single-value inputs used in all scenarios:**

- FX: €0.86 per USD.
- VAT: 19%. Revenue is shown net of VAT.
- Freelance FTE-month: €4,000 (€25/h × 160 h).
- Owner draw: €2,500/month.
- Employer on-costs: 22%.
- Salaries: MD €70k, developer €70k, community/growth €48k, trust & safety lead €55k, partnerships €55k, ops/finance €52k.
- Compliance overhead: €1,000/month (DPO €250, accounting €300, insurance €150, legal €300). It doubles from 100k registered users.

**Small-team staffing by scale point (FTE):**

| Scale | Staff | Total FTE |
|---|---|---|
| 1k | MD 1, developer 1, community 0.5 | 2.5 |
| 100k | MD 1, developer 2, community 1.5, trust & safety 1, partnerships 1, ops 0.5 | 7 |
| 1M | MD 1, developer 5, community 3, trust & safety 2, partnerships 3, ops 2 | 16 |

Moderators and support agents are costed separately, because they scale with DAU and MAU.

---

## 5. Results by scenario (model outputs, € per month, net of VAT)

*These are outputs of the assumptions in section 4, not forecasts. Scale points above ~100k registered users would require markets beyond Germany: the German SAM is 0.30–0.49m smartphone-using adults aged 18–45 (`market-research.md` §8.3).*

### 5.1 Realistic

| Registered users | MAU | Revenue | Tech & infra | Total costs (owner-only) | Total costs (small team) | P/L owner-only | P/L small team |
|---|---|---|---|---|---|---|---|
| 1,000 | 400 | €37 | €120 | €4,091 | €18,264 | −€4,054 | −€18,227 |
| 10,000 | 4,000 | €1,197 | €234 | €6,844 | €26,254 | −€5,648 | −€25,057 |
| 50,000 | 20,000 | €6,712 | €748 | €11,327 | €46,088 | −€4,615 | −€39,376 |
| 100,000 | 40,000 | €13,424 | €1,019 | €17,335 | €57,332 | −€3,911 | −€43,908 |
| 250,000 | 100,000 | €33,561 | €1,888 | €30,072 | €85,065 | +€3,489 | −€51,504 |
| 500,000 | 200,000 | €67,122 | €3,998 | €50,011 | €125,388 | +€17,110 | −€58,266 |
| 1,000,000 | 400,000 | €134,244 | €8,116 | €83,930 | €177,302 | +€50,313 | −€43,058 |

**Realistic cost structure at four scale points (€/month):**

| Line | 1k | 10k | 100k | 1M |
|---|---|---|---|---|
| Backend (Supabase proxy; USD in brackets) | €30 ($35) | €125 ($145) | €566 ($658) | €6,648 ($7,730) |
| Other tech (Lovable, email, maps, domains, tooling, safety) | €90 | €109 | €453 | €1,468 |
| **Tech & infra subtotal** | **€120** | **€234** | **€1,019** | **€8,116** |
| Moderation | €0 (owner) | €1,000 | €2,133 | €21,333 |
| User support | €0 (owner) | €200 | €2,000 | €20,000 |
| Compliance & admin | €1,000 | €1,000 | €2,000 | €2,000 |
| Payment fees & ad ops | €2 | €36 | €656 | €6,556 |
| Community & growth (acquisition) | €468 | €1,874 | €7,028 | €23,425 |
| Owner draw (owner-only option) | €2,500 | €2,500 | €2,500 | €2,500 |
| Salaried team (small-team option) | €16,673 | €21,909 | €42,497 | €95,872 |

**Realistic revenue mix at 100k registered (€13,424/month):**

| Stream | €/month | Share |
|---|---|---|
| Sponsored community programmes (B2B) | €6,000 | 45% |
| Featured business listings | €2,320 | 17% |
| Contextual ads | €1,459 | 11% |
| Ticketing | €1,440 | 11% |
| Supporter memberships | €1,341 | 10% |
| Organiser subscriptions | €864 | 6% |

Revenue per MAU is about **€0.34/month (€4.03/year)**.

### 5.2 Conservative

| Registered | MAU | Revenue | Costs owner-only | Costs small team | P/L owner-only | P/L small team |
|---|---|---|---|---|---|---|
| 1,000 | 300 | €9 | €5,451 | €19,624 | −€5,442 | −€19,615 |
| 10,000 | 3,000 | €218 | €12,298 | €31,707 | −€12,080 | −€31,489 |
| 50,000 | 15,000 | €1,166 | €24,676 | €59,437 | −€23,510 | −€58,271 |
| 100,000 | 30,000 | €2,332 | €36,769 | €76,765 | −€34,437 | −€74,434 |
| 250,000 | 75,000 | €5,829 | €61,613 | €116,605 | −€55,784 | −€110,776 |
| 500,000 | 150,000 | €11,658 | €95,931 | €171,308 | −€84,273 | −€159,650 |
| 1,000,000 | 300,000 | €23,316 | €141,733 | €235,104 | −€118,416 | −€211,788 |

In the conservative case, paid and field acquisition (blended €18.30 per sign-up, 50% of sign-ups) costs far more than users ever return. In that world the operator would stop paying for growth. Even without acquisition spend, the conservative case does not break even at any scale point.

### 5.3 Optimistic

| Registered | MAU | Revenue | Costs owner-only | Costs small team | P/L owner-only | P/L small team |
|---|---|---|---|---|---|---|
| 1,000 | 500 | €112 | €3,737 | €17,911 | −€3,625 | −€17,799 |
| 10,000 | 5,000 | €3,971 | €5,474 | €24,883 | −€1,503 | −€20,912 |
| 50,000 | 25,000 | €25,602 | €9,249 | €44,010 | +€16,353 | −€18,407 |
| 100,000 | 50,000 | €51,204 | €14,905 | €54,902 | +€36,299 | −€3,697 |
| 250,000 | 125,000 | €128,011 | €28,536 | €83,528 | +€99,475 | +€44,483 |
| 500,000 | 250,000 | €256,022 | €51,405 | €126,781 | +€204,618 | +€129,241 |
| 1,000,000 | 500,000 | €512,045 | €95,649 | €189,021 | +€416,396 | +€323,024 |

Optimistic revenue per MAU is about **€1.02/month (€12.29/year)**. That is roughly Nextdoor-level: Nextdoor's platform ARPU is USD 3.31 per weekly active user per quarter, about €11.39/year at the model's FX (SOURCED via `market-research.md` §8.5).

---

## 6. Break-even discussion

| Scenario | First scale point with break-even: owner-only | First scale point with break-even: small team |
|---|---|---|
| Conservative | not reached up to 1M | not reached up to 1M |
| Realistic | 250,000 registered (but owner-only is **not credible** above ~25k MAU) | **not reached up to 1M** |
| Optimistic | 50,000 registered | 250,000 registered |

How to read this:

1. **Infrastructure is cheap. People, moderation and acquisition are expensive.** In the realistic case, tech and infrastructure cost about €0.03 per MAU per month at 100k registered users. That is 6% of costs in the owner-only option and 2% in the small-team option. Hosting choices (Lovable Cloud vs direct Supabase) matter for control and data location, not for viability.
2. **Two different businesses.** A **lean, owner-operated** Hodi with freelance moderation and support stays slightly loss-making between 50k and 100k registered users in the realistic base (−€4.6k to −€3.9k a month). It turns positive from about **50k registered users** only if growth is fully organic (section 9). A **salaried team** of 7 FTE at 100k users needs about **€57k/month** of revenue. At realistic monetisation (€0.34 per MAU per month), that requires about **170k MAU, roughly 420k registered users**, and costs keep rising with scale. In the realistic case the small team never catches up within 1M registered users. The loss narrows only after acquisition spend falls away: −€19.6k/month at 1M registered users excluding acquisition.
3. **Germany alone cannot reach break-even for a team.** The market-research SOM for Germany is 30–49k registered users plus about 15% allies, so roughly 35–56k. That is far below every small-team break-even point. Even the optimistic case needs about 250k registered users for a salaried team, which means France and/or the UK.
4. **Revenue needed per MAU.** For a 7-FTE salaried team to break even at 100k registered users (40k MAU), revenue would need to reach about **€1.43 per MAU per month (€17/year)**. That is about 4× the realistic case, about 1.4× the optimistic case, and above Nextdoor's per-WAU ARPU.

---

## 7. Unit economics (Unit Economics sheet)

**CAC by channel (realistic; all assumptions):**

| Channel | Assumed cost | Assumed sign-ups | CAC per sign-up |
|---|---|---|---|
| Community ambassadors | €150 fixed stipend per ambassador per month (never per sign-up) | 25 per month | **€6.00** |
| Events | €400 per co-hosted event | 30 | **€13.33** |
| Campus | €250 per activation | 40 | **€6.25** |
| Paid social (interest/contextual targeting only) | — | — | **€5.00** |
| Referral invite codes | no cash rewards (organic) | — | €0.00 |

- **Blended CAC.** Using the channel mix 35/25/30/10, the blended CAC is **€7.81 per paid/field sign-up**. With 30% of sign-ups costing money, that is **€2.34 per sign-up overall**.
- **CAC per active user.** Only 40% of sign-ups become MAU, so a paid/field-acquired MAU costs about **€19.52**.
- **Lifetime value.** Realistic contribution per MAU at 100k registered users is €0.19/month. At 7% monthly churn (14.3-month life), lifetime contribution is about **€2.72**.

| | Conservative | Realistic | Optimistic |
|---|---|---|---|
| LTV / CAC (paid/field-acquired users) | negative | **0.14** | 2.29 |
| LTV / blended CAC (incl. organic) | negative | **0.46** | 15.3 |
| CAC payback (months) | never | ~103 | ~9 |

**Implication.** On realistic assumptions, **paid and field acquisition does not pay back on monetisation alone**. Growth has to come mainly from organisers bringing their existing communities, invite codes and the media company's content. Field channels should be treated as community investment with tight budgets, not as a scalable funnel. This is why the growth strategy is organiser-first (see [`../growth/growth-strategy.md`](../growth/growth-strategy.md)).

---

## 8. Five-year plan (realistic; annual €; model output)

**Assumptions behind the plan:**

- **Users.** Year-end registered users follow a **target path** shaped to the SOM in `market-research.md` §8.4. By year 5:
  - Germany (incl. allies): 50,000
  - NL+BE: 17,000 (entry year 3)
  - France: 23,000 (entry year 4)
  - Total: **90,000 registered**; year-end MAU **36,000** (the workbook checks this against the SOM ranges of 80–102k registered and 30–45k MAU).
- **Go-live years by revenue stream:**
  - Year 1: supporters, featured listings
  - Year 2: organiser subscriptions, sponsored programmes
  - Year 3: ticketing, contextual ads
- **People.** Two plans:
  - **Lean:** owner draw plus 0.5–2 freelance FTE.
  - **Small team:** 1.5 FTE in Y1 rising to 7 FTE in Y5.

### Case A: Germany only

| | Y1 2027 | Y2 2028 | Y3 2029 | Y4 2030 | Y5 2031 |
|---|---|---|---|---|---|
| Registered (year end) | 4,000 | 15,000 | 28,000 | 40,000 | 50,000 |
| MAU (average) | 800 | 3,800 | 8,600 | 13,600 | 18,000 |
| Revenue | €879 | €11,999 | €34,635 | €54,771 | €72,492 |
| Total costs: lean | €110,022 | €139,948 | €176,648 | €196,385 | €196,483 |
| Total costs: small team | €170,702 | €358,408 | €512,628 | €580,345 | €580,443 |
| P/L: lean | −€109,143 | −€127,950 | −€142,013 | −€141,613 | −€123,991 |
| P/L: small team | −€169,823 | −€346,410 | −€477,993 | −€525,573 | −€507,951 |

Peak funding need over 5 years (most negative cumulative result): **€0.64m (lean)** and **€2.03m (small team)**.

Year 1 costs include about €23k of one-off set-up costs:

- lawyer review of T&C, privacy notice and DSA policies
- DPIA
- messaging (NI-ICS) legal opinion
- trademarks
- pen test
- accessibility audit
- company formation, if needed
- Google Play fee

### Case B: Germany + NL/BE + France (UK excluded)

| | Y1 2027 | Y2 2028 | Y3 2029 | Y4 2030 | Y5 2031 |
|---|---|---|---|---|---|
| Registered (year end) | 4,000 | 15,000 | 32,000 | 56,000 | 90,000 |
| Revenue | €879 | €11,999 | €37,857 | €70,881 | €117,598 |
| Total costs: lean | €110,022 | €139,948 | €226,756 | €310,909 | €359,252 |
| Total costs: small team | €170,702 | €358,408 | €562,736 | €694,869 | €743,212 |
| P/L: lean | −€109,143 | −€127,950 | −€188,900 | −€240,028 | −€241,654 |
| P/L: small team | −€169,823 | −€346,410 | −€524,880 | −€623,988 | −€625,614 |

Peak funding need: **€0.91m (lean)** and **€2.29m (small team)**.

### What changes with EU expansion (Case B minus Case A)

| | Y3 2029 | Y4 2030 | Y5 2031 |
|---|---|---|---|
| Additional registered users (year end) | +4,000 | +16,000 | +40,000 |
| Additional revenue | +€3,222 | +€16,109 | +€45,106 |
| Additional costs: country community managers, entry one-offs, acquisition, launches, moderation, support | +€50,108 | +€114,524 | +€162,769 |
| Change in P/L | −€46,886 | −€98,415 | −€117,663 |

Within five years, and on realistic assumptions, **EU expansion increases the loss**. New-country cohorts are young, and per-country fixed costs (local community managers, localisation, legal review, launch budgets) arrive before revenue. Expansion is still strategically necessary, because Germany alone cannot carry a team (section 6). But it has to be **partner-led and lean per country** (see [`../growth/eu-expansion.md`](../growth/eu-expansion.md)).

**The same plan on optimistic inputs (sensitivity run):**

| | Lean | Small team |
|---|---|---|
| Germany only | Profitable from Y4 (+€22.5k), Y5 +€82.7k; peak funding need about **€0.21m** | Still loses about €0.30m in Y5; peak funding need about **€1.49m** |
| Germany + EU | Y5 +€124.5k | Still loses about €0.26m in Y5 |

---

## 9. Sensitivities

**Method:** each input below was changed one at a time on the realistic case (or in the stated combination), the workbook was regenerated and recalculated in LibreOffice, and the outputs were read back. Monthly P/L at 100k registered users.

| Change vs realistic base | Revenue at 100k | P/L owner-only at 100k | P/L small team at 1M | First break-even: owner-only / small team | Peak 5-yr funding, DE lean |
|---|---|---|---|---|---|
| **Base** | €13,424 | −€3,911 | −€43,058 | 250k / none | €644,710 |
| All USD vendor prices ×2 (FX 1.72) | €13,424 | −€4,592 | −€50,656 | 250k / none | €657,075 |
| Egress per MAU ×3 | €13,424 | −€4,468 | −€48,631 | 250k / none | €652,046 |
| Ads CPM ×2 (€6) | €14,884 | −€2,744 | −€31,385 | 250k / none | €630,632 |
| **No B2B sponsorship** | €7,424 | −€9,761 | −€101,558 | none / none | €721,930 |
| **Sponsorship ×2** (2 deals per 10k MAU) | €19,424 | **+€1,939** | **+€15,442** | **100k / 1M** | €567,490 |
| DAU/MAU 30% (vs 20%) | €14,154 | −€4,437 | −€48,325 | 250k / none | €644,489 |
| MAU 30% of registered | €10,648 | −€5,383 | −€57,414 | 500k / none | €670,658 |
| MAU 50% of registered | €16,200 | −€2,447 | −€28,703 | 250k / none | €624,662 |
| Moderation twice as heavy (7.5k DAU per FTE) | €13,424 | −€6,044 | −€64,392 | 500k / none | €661,158 |
| FTE-month cost €5,000 | €13,424 | −€4,944 | −€53,392 | 250k / none | €746,740 |
| Supporter conversion 2% | €14,766 | −€2,704 | −€30,988 | 250k / none | €628,487 |
| Organiser conversion 10% at €15 | €14,360 | −€2,998 | −€33,932 | 250k / none | €632,664 |
| **All growth organic** (paid share 0) | €13,424 | **+€3,117** | −€19,633 | **50k** / none | €527,585 |
| Owner draw €0 | €13,424 | −€1,411 | −€43,058 | 250k / none | €494,710 |
| **Combined:** sponsorship ×2 + CPM ×2 + supporters 2% + paid share 15% | €22,225 | **+€7,827** | **+€50,898** | **50k / 1M** | €478,626 |

**What moves the needle:**

1. **B2B sponsored programmes.** The largest single lever, and the most uncertain one: it depends on sales capacity and on partners that **do not exist today**.
2. **How much growth must be bought.** Organic, organiser-led growth turns the lean case positive from 50k registered users.
3. **People costs.** Owner draw, freelance rates and team size.
4. **Moderation intensity.** A safety-critical community cannot cut this freely.

**What barely matters:** infrastructure pricing, egress volumes and FX. Higher DAU/MAU slightly *worsens* the realistic result, because moderation cost scales with DAU faster than contextual ad revenue does.

---

## 10. Comparison with the market-research revenue pool

`market-research.md` §8.5 sketched a year-5 revenue range of **€0.4–1.0m/year** at SOM scale (30–45k MAU). That range was itself a hypothesis mix: €6–10 per MAU from ads and listings, 3% premium at €4.99, €0.07m ticketing, and 5–15 B2B partners at €15–30k.

The model's **realistic** case is materially lower: about **€0.12m/year** in Case B, year 5 (29k average MAU). The **optimistic** case is about **€0.44m/year** at 36k MAU (€12.29 per MAU per year), the bottom of that range.

The difference is deliberate:

- The realistic case assumes lower supporter conversion (1%, not 3%).
- It assumes lower ad yield from contextual-only inventory and fewer sponsor deals.
- It keeps essential features free.

Treat the research range as an **optimistic-case outcome** until the Berlin pilot produces real conversion data.

---

## 11. Honest conclusion

1. **Germany-only Hodi is not a venture-scale business.**
   - **Market size.** The German SAM is 0.30–0.49m adults and the five-year German SOM is about 35–56k registered users.
   - **Revenue.** At realistic monetisation that yields **€70–80k a year**. At optimistic monetisation it yields about **€0.2–0.3m a year**.
   - **Costs.** Neither covers a salaried team.
   - **Scale of the whole pool.** The full local-network revenue pool estimated for DE+NL+BE+FR is about **USD 23m/year** (`market-research.md` §8.5: Nextdoor-like ARPU × the whole SAM). A venture-backed company would need to capture a large share of a pool that small, which no comparable niche network has done.
2. **On realistic assumptions, Hodi works as a lean, mission-driven media-company asset, not as a stand-alone venture.** It needs to be owner-operated or run by a very small team with freelance moderation, grow mainly organically, and share costs with Butterweiche Media's editorial and events work. This matches the market research's own conclusion (`market-research.md` §8.5).
3. **What would need to be true for a venture case.** Most of the following must hold, and each can be tested:
   - **Monetisation at or above the optimistic case**, about **€12–17 per MAU per year**: Nextdoor-level ARPU on contextual-only ads, organiser tools, ticketing and labelled sponsorship, with no data sales and no special-category targeting.
   - **Pan-European reach of roughly 250k+ registered users**, which requires France and the UK. France has about 2.67m Sub-Saharan-heritage people. England & Wales has 1.74m Black African and Mixed White/Black African people, plus 1.14m Afro-Caribbean. In the UK, the Online Safety Act duties must be met first (`compliance-assessment.md` §7.2).
   - **Mostly organic growth.** More than 70% of sign-ups would need to come through organisers, invite codes and content.
   - **A repeatable B2B sponsorship engine**, about 2+ deals per 10k MAU: employers, universities, remittance/fintech, travel. **None exist today.**
   - **Pilot evidence.** More than 15% of reached users becoming weekly actives in the 90-day Berlin pilot (`market-research.md` §8.4), plus measured organiser conversion.
4. **Funding implication** (no funding exists or is assumed in the model):
   - **Lean Germany-only plan:** about **€0.5–0.65m** over five years (€0.49m with no owner draw; €0.21m on optimistic inputs).
   - **Salaried-team plan:** about **€2.0–2.3m** with no break-even inside five years on realistic inputs.
   - Non-dilutive and diaspora-founder programmes fit the lean path better than venture capital (`funding-landscape.md` §3). One time-critical item: INVEST applications must be filed by 31 Dec 2026.

---

## 12. Limitations and next steps

- **Verify every UNVERIFIED price**, then replace the values on the `Assumptions` sheet:
  - Supabase, Lovable and Lovable Cloud billing
  - Resend
  - MapTiler
  - Play fee
  - DPMA/EUIPO fees
  - Stripe/Play fees
  - FX
- **Replace assumptions with pilot data** as it arrives, in this order of impact:
  1. sponsorship demand (letters of intent, not assumptions)
  2. organic vs paid sign-up share
  3. MAU% and DAU/MAU
  4. moderation workload per DAU
  5. supporter, organiser and featured-listing conversion
- **Get quotes** for the DPO, insurance, the lawyer review and the pen test.
- **Model gaps:**
  - The model is steady-state monthly for the scale points and annual for the plan.
  - It ignores working capital, corporate tax, VAT timing and depreciation.
  - Revenue and costs in the plan are computed on average users per year.
- **The UK option is costed but excluded** from all totals: €15k readiness, about €0.50 per age check and a €3k/year UK representative, all assumptions.
