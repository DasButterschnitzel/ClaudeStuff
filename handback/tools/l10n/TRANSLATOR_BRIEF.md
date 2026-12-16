# Translator brief: Handback

Everything produced with this brief is an **LLM translation that no native speaker has reviewed**. Say so in the
header comment of every strings file. Never claim review, testing or research that did not happen.

## The product in one paragraph

Handback is a paid, fully offline Android app for people who borrow a space for a day (a community hall, a
classroom, a holiday flat) and must leave it exactly as they found it. Before moving things, they photograph the
room and tap numbered yellow markers onto the photo: "Folding chairs ×12 → two rows facing the stage". While
tidying up, a list shows only what is still left to put back, with a big number ("4 left"); they tap +1 or "All
back". Things that cannot be found are marked **missing** with a reason. They can compare before/after photos, hand
over a printable checklist to a helper, and close the job. No account, no ads, no tracking, one purchase.

## Glossary (keep these consistent)

| English | Meaning | Note |
|---|---|---|
| Handback | Brand name | Never translate or transliterate, in any script. |
| put back / put things back | Return objects to their original place | The core action. Natural, everyday verb. |
| missing (status) | The user looked and could not return these units | Never the same as returned. Not "lost" in a blaming sense. |
| left (as in "4 left") | Still to put back | Short; appears under a big number. |
| job | One restoration for one occasion | Not employment. Think "task/project/assignment". |
| angle / view | A reference photo taken from one standpoint ("From the stage") | |
| mark (noun) | A numbered pin on a photo | |
| item | A thing (or a group of identical things) to put back | |
| task | A photo-free to-do like "Return the key to the host" | Ticked by hand. |
| host | The person or organisation who lent the space | Polite, neutral. |
| hand over | Give the checklist/summary/job file to a helper or the host | |
| job file / snapshot | An exported copy of a job; it does not sync | |
| venue template | A reusable copy of a venue's rooms and items with fresh counts | |
| black out | Cover part of a photo with an opaque patch before sharing | |
| exceptions | Missing items accepted when closing | |

Tone: calm, plain, friendly second person (use the informal "you" where that is normal for apps in the language,
e.g. German "du"; use the form that local Android apps normally use). Short. No exclamation marks.

## Android strings rules (app/src/main/res/values-XX/strings.xml)

1. Translate **every** `<string>` and `<plurals>` in `app/src/main/res/values/strings.xml` except those marked
   `translatable="false"` (do not include them). Keep the same `name` attributes and the same order.
2. Placeholders must survive exactly: `%1$s`, `%2$d`, `%1$d` (you may reorder them in the sentence, never change
   their numbers or types). In `<plurals>`, the `other` item must contain `%d`; `one`/`zero`/`two` may contain it.
3. Plural `quantity` values: use exactly the categories listed for your language in `tools/l10n/registry.json`
   (`plurals` field), and no others. Languages with only `other` have a single item.
4. Apostrophes: use the typographic ’ or the language's own quotes („…“, «…», 「…」). A plain ' must be
   written `\'`. Never start a value with `@` or `?`. Keep `\n\n` paragraph breaks in `privacy_page_body`.
5. Keep `#%1$d`, `+1`, `·` separators and `…` as they are, unless your language's typography needs a different
   separator. Text like `%1$s · %2$s` joins a room and a zone.
6. First line after the XML declaration: `<!-- <play code>. LLM translation, not reviewed by a native speaker. -->`
7. Use the script given in the registry (`script`): Serbian in Cyrillic, Punjabi in Gurmukhi, zh-CN Simplified,
   zh-TW and zh-HK Traditional (zh-HK with Hong Kong written conventions), Hebrew and Persian and Urdu and Arabic
   right-to-left text without any direction marks (the app adds isolation itself).

## Store files (store/<play code>/)

Translate from `store/en-US/` (and use `store/de-DE/` as a second reference). Same facts and claims only; add
nothing. Keep the disclaimers (comparison is not an automatic check or proof; job files are snapshots that don't
sync; offline, no internet permission, no account, no ads, no tracking; one purchase, no subscription). No
superlatives, no rankings, no competitor names, no prices.

| File | Limit | Notes |
|---|---|---|
| title.txt | 30 characters | "Handback: " + a short natural form of "Put things back". If it doesn't fit, shorten the phrase. One line, no trailing newline needed. |
| short.txt | 80 characters | Meaning: "Mark where things belong and check what still needs to go back." |
| full.txt | 4000 characters | Keep the structure and bullet list. Section headings may be in capitals if that is normal in the language. |
| release-notes.txt | 500 characters | |
| feature-tagline.txt | 32 characters | Shown large on the feature graphic: "Put things back". |
| alt-text.json | same keys as en-US | Plain descriptive sentences. |
| captions.srt | identical timings | Short on-screen captions for a 24-second video. |
| video-title.txt | 100 characters | |
| video-description.txt | | |
| keywords-research.md | | Start with: `Status: no keyword research was done for this locale.` Then list 4–8 search phrases a native user might plausibly type, under the heading "Unvalidated candidates (LLM-suggested)". Do not claim anything was observed or measured. |
| experiment/short-alt.txt | 80 characters | Variant meaning: "Pin where things go on your photos, then count them back room by room." |
| experiment/README.md | | May stay in English: copy store/en-US/experiment/README.md. |

## Checking your work

Run `python3 tools/l10n/l10n.py check --only <your play codes, comma separated>` from the `handback/` directory and
fix every error. Do not run Gradle (other work shares the build directory). Do not edit any file outside your own
`values-XX` directories and `store/<code>` directories. Do not commit.
