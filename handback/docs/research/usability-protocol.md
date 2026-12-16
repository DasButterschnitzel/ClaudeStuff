# Usability protocol: 10 buyers (planned, not run)

Status: **NOT RUN.** No participant has seen the app. The numbers below are targets, not results.

## Who
10 adults who in the last 12 months returned a borrowed or rented space themselves: holiday-flat guests (3), people who ran an event in a community hall or school room (3), people who moved out of a rented flat (2), and people who staged a home or film location (2). At least 3 use large text or a screen reader daily; at least 2 read a right-to-left language; at least 2 test on a tablet. Participants are paid for their time; nobody who works on Handback takes part.

## Setup
QA build (`release/out/handback-qa-TEST-SIGNED.apk`) on the participant's own phone, **airplane mode on**. Sessions are moderated in person or by video, 45 minutes, think-aloud, no help unless the participant is stuck for 2 minutes. Photos are of the participant's own room or the built-in example; nothing is uploaded.

## Tasks and targets
| # | Task | Success target | Time target (median) |
|---|---|---|---|
| 1 | In the example hall, mark one returned chair from Home | 10/10 | < 30 s |
| 2 | Start a job from one photo and pin 3 items (one with quantity 6) | ≥ 9/10 | < 4 min |
| 3 | Reuse an item already pinned in another angle instead of making a duplicate | ≥ 8/10 | < 1 min |
| 4 | Record that 1 of the 6 is missing, with a reason, then undo a wrong +1 | ≥ 9/10 | < 1 min |
| 5 | Compare a before and after photo and say whether the chairs are back (they must not think the app checked it) | ≥ 9/10 say "I decided" | < 2 min |
| 6 | Hand over: make the PDF and find which item is missing in it; cover a face before sharing | ≥ 9/10 | < 3 min |
| 7 | Close the job with the exception and then reopen it | ≥ 8/10 | < 1 min |

Also record: SUS (target ≥ 80), any moment the participant believes the app verified something automatically (target 0), any privacy surprise when previewing an export (target 0), TalkBack completion of tasks 1 and 4 (target 3/3 screen-reader users).

## What would count as failure
Any participant losing a job, a count going wrong, a blocked item shown as returned, or a private note in an export. Each of these stops the release.

## Output
`docs/research/usability-results.md`, one row per participant and task, with quotes. The `usability_10_buyers` gate in `release/gates.json` stays UNTESTED until that file exists.
