# Closed testing requirement

Google Play requires **new personal developer accounts** to run a closed test with **at least 12 opted-in testers for at least 14 consecutive days** before they can apply for production access. Organisation accounts are exempt. Check the current numbers in Play Console, because Google has changed them before (it was 20 testers until late 2024).

| Item | State |
|---|---|
| Account type (personal / organisation) | unknown: owner |
| Closed-test track created | NOT DONE (no upload authorized) |
| Upload key / Play App Signing | BLOCKED: no verified upload identity; the bundle in `release/out/` is unsigned |
| 12 testers recruited and opted in | NOT DONE |
| 14 days elapsed | NOT STARTED |
| Production access application | NOT DONE |

Test plan for the closed test: install from Play, run `docs/research/usability-protocol.md` tasks 1–6 offline (airplane mode), collect crashes from Play Console vitals (Handback has no crash reporter of its own).
