PayLink — Phase 2 AI Prompt Log — Sandra Fahmy (Member 2)

**Author: Sandra Fahmy — Member 2, Payment Processing, Fees and Fraud**

**Updated: 17 December 2026**

This section quotes my actual messages from the PayLink Claude conversation verbatim
(including spelling). Long messages are shortened and marked "excerpt"; pasted build
output is described, not quoted. Answer summaries are paraphrases. The tool is Claude
(claude.ai); the model shown is the configured model, Claude Opus 5.5, and the model that
served an individual reply may have differed. Verdicts describe what I checked and what
happened, not TA approval. Commits whose code came mostly from the AI say so in the
commit message ("using Claude Opus 5.5").

## 1. Entries

| Date | Author | Stage | Tool and model | Prompt | Summary of answer | Verdict and why |
| --- | --- | --- | --- | --- | --- | --- |
| 8 Dec 2026 | Sandra Fahmy | Scope analysis | Claude (claude.ai); Claude Opus 5.5 | (Excerpt; attached the brief, the Phase 1 repository and Member 1's code) "i gave you the assignment file as well to know what should be done aand identify our scope first before working on member2's" | Listed my requirements (FR-9–11, 16–20, 24), tables, endpoints, tests and patterns; found six integration problems in Member 1's code (hard-coded 40% commission, no temporary suspension, rollback of the Rejected state, no platform wallet, migration number clashes, integration tests never run). | Accepted after checking against the brief; sent to Member 1, who fixed all six in PR #4. |
| 8 Dec 2026 | Sandra Fahmy | Planning / Git | Claude (claude.ai); Claude Opus 5.5 | "i informed member1 and he is working on his problems now and i send member2 and 3 their responsibilities to start working on it should we wait for them right? plus how can i make the branch right like them ?" | Advised not to wait (use interfaces with fake versions for billers and notifications); gave the commands to create `feature/payments` from `develop`. | Accepted: branch created from `develop` at Member 1's merge commit. |
| 10 Dec 2026 | Sandra Fahmy | Code / TDD cycle 1 (Strategy) | Claude (claude.ai); Claude Opus 5.5 | "okay this is after member one made his updates lets start our work" | Fee strategies (fixed, percentage, tiered, promotion) as three TDD steps: failing tests, implementation, refactor (`MoneyRules`). | Accepted after running: red 20 failing, green 20 passing, refactor 20 passing, 0 Checkstyle violations (commits `3e93a88`, `32a01c1`, `f494993`). |
| 10 Dec 2026 | Sandra Fahmy | Build | Claude (claude.ai); Claude Opus 5.5 | (Pasted the Maven output of the green step) | Noticed Maven printed "Nothing to compile - all classes are up to date": the AI's test command had no `clean`, so old compiled classes could have been tested. | **Fixed:** the AI's instruction was incomplete; every later test command uses `mvnw clean test` / `clean verify`. |
| 12 Dec 2026 | Sandra Fahmy | Code / TDD cycle 2 (State) | Claude (claude.ai); Claude Opus 5.5 | "okay lets complete" | Payment state machine: tests, simple `if` version, then the State pattern (one class per state). | Accepted after running: 16/16 before and after the refactor (commits `b0f0a7c`, `8668b8a`, `21fc4cf`). |
| 12 Dec 2026 | Sandra Fahmy | Debugging | Claude (claude.ai); Claude Opus 5.5 | (Pasted `clean verify` output with 20 failing fee tests and `git log`) | Diagnosed that the cycle 1 skeleton files had been copied over the finished fee code and committed in `b0f0a7c`; the AI's filtered test command (`-Dtest=PaymentLifecycleTest`) had hidden the failures. Restored the files from `f494993`. | **Fixed:** restore commit `a48d6a4`. Process changed: read `git status` before every `git add`, and run the full `clean verify` in every step, not only filtered tests. |
| 12 Dec 2026 | Sandra Fahmy | Code / TDD cycle 3 (Chain of Responsibility) | Claude (claude.ai); Claude Opus 5.5 | "okay lets continue with third cycle" | Fraud and limit checks: tests, one method with four `if`s, then a chain of four check classes. | Accepted after running: 15/15 before and after; full build 226 tests green. |
| 12 Dec 2026 | Sandra Fahmy | Learning | Claude (claude.ai); Claude Opus 5.5 | "okay i dont just want you to give m steps to go through i want explanation of every step to understand what iam actually doing" | Switched to explaining every step (what each file and command does, why the tests fail first) with a check question after each step. | Accepted: better prompting — I asked for understanding, not only instructions. |
| 12 Dec 2026 | Sandra Fahmy | Code / cycle 4 (database) | Claude (claude.ai); Claude Opus 5.5 | "lets gooooo" | `payments` and `payment_events` tables (V10), `Payment` entity using the State pattern, repository with daily-total and velocity queries, database test. The AI ran V1–V10 on a real PostgreSQL and cross-checked every entity field against the table. | Accepted after running: 11/11 unit tests, full build 237 green. **Fixed before delivery:** the AI's first database test expected the duplicate-key error at `flush()`, but with IDENTITY ids Hibernate inserts at `save()`; the test was corrected. |
| 12 Dec 2026 | Sandra Fahmy | Team dependency | Claude (claude.ai); Claude Opus 5.5 | "member 3 and 4 didnt finish anything yet" | No foreign key from `payments.service_id` / `fee_rules.service_id` to Member 3's table yet; wrote the exact `ALTER TABLE` for Member 3; proposed migration ranges (Member 2 V10–V19, Member 3 V20–V29, Member 4 V30+). | Accepted; messages sent to Members 3 and 4. |
| 12 Dec 2026 | Sandra Fahmy | Requirements check | Claude (claude.ai); Claude Opus 5.5 | "does the assignment requires a real db?" | Quoted the brief (section 3.4, Phase 2 deliverables): yes — a relational database, migrations, and integration tests for the API and database; CI does not run them yet. | Accepted: asked Member 4 for PostgreSQL in CI; Member 1 (who has Docker) will run my integration tests. |
| 12 Dec 2026 | Sandra Fahmy | Code / TDD cycle 5 (Factory, FR-24) | Claude (claude.ai); Claude Opus 5.5 | "done" | `fee_rules`, `promotions`, `system_settings` (V11) with the brief's starting values; `FeeStrategyFactory`; fee and settings services reading the database on every call; refactor to a `SettingKey` enum. | Accepted after running: 17/17, full build 254 green. **Changed on purpose:** promotions use the biller code instead of the ERD's `biller_id`, because Member 3's table does not exist yet. |
| 12 Dec 2026 | Sandra Fahmy | Code / TDD cycle 6 (payment service) | Claude (claude.ai); Claude Opus 5.5 | "i finished 5 lets do 6" | Whole payment flow (idempotency, fee, fraud checks, hold, biller call, settle/release, callbacks) behind ports for Members 1, 3 and 4, with tests for hard cases 1, 2, 3, 4, 6 and our side of 5. | **Fixed:** the AI's first refactor (step 3) would have notified the customer twice when a second "pending" callback arrived. A new test reproduced it (it fails with the bug, passes with the fix); 18/18 after the fix, full build 272 green. |
| 12 Dec 2026 | Sandra Fahmy | Planning | Claude (claude.ai); Claude Opus 5.5 | "i think i should continue after member 3 and 4 finish" | Advised not to wait: my ports are what Members 3 and 4 build against, and only the final end-to-end check needs their code. | Accepted: continued the same day. |
| 12 Dec 2026 | Sandra Fahmy | Code / cycle 7 (REST API) | Claude (claude.ai); Claude Opus 5.5 | "nah lets finish all today" | 10 endpoints (quote, pay, status, history, support search, admin fees, promotions and settings) and a separate security configuration for my URLs only. The AI could not compile the security file in its environment. | Accepted after my `clean verify` compiled it: 294 tests, 0 Checkstyle violations. |
| 12 Dec 2026 | Sandra Fahmy | Integration tests | Claude (claude.ai); Claude Opus 5.5 | "ok done" | Database tests for fees and settings, and whole payments on the real database (including two payments at the same moment); the clean-up SQL was run on PostgreSQL first; a message for Member 1 with the commands. | **Pending:** compiles in my build; result to be added after Member 1 runs the 14 database tests. **Result (added 17 Dec):** the tests ran on PostgreSQL in Member 4's CI (run #79 on `feature/notifications-devops`): `PaymentPersistenceIT` 5/5 and `FeeSettingsPersistenceIT` 4/4 passed; `PaymentFlowIT` 5/5 passed after Member 4 added one clean-up line for his new `notifications` table (the failure was in `cleanUp()`, not in the payment logic). |
| 17 Dec 2026 | Sandra Fahmy | Coordination / Git | Claude (claude.ai); Claude Opus 5.5 | (Excerpt; pasted Member 4's team message) "HI ITS ME SANDRA MEMBER 2 [...] LETS DO MY WORK" | Checked the repository: nothing merged into `develop` yet, `feature/payments` is 22 commits ahead and merges without conflicts. Steps: open the PR `feature/payments` -> `develop`, ask a teammate to review, merge with a merge commit (not squash, because Members 3 and 4 built on my commits), then review Member 4's change to `PaymentFlowIT`. Also noted that `handleBillerResult` still has no `@Transactional` (other modules call it through `PaymentUpdates`). | Accepted: opened PR #7 (`feature/payments` -> `develop`). |
| 17 Dec 2026 | Sandra Fahmy | Pull request | Claude (claude.ai); Claude Opus 5.5 | (Screenshot of PR #7, "Files changed", `PaymentFlowIT.cleanUp()`; no text) | Explained that this is my own PR, so I cannot approve it; a teammate must review it. The `notifications` clean-up line must **not** be added here: the table only exists in Member 4's branch (V30), so my test would fail; the line comes with Member 4's PR. | Accepted: PR #7 left unchanged, waiting for a teammate's review. |
| 17 Dec 2026 | Sandra Fahmy | Documentation | Claude (claude.ai); Claude Opus 5.5 | "update my prompt log reliably" | Added the 17 Dec entries, quoting my messages from the chat, and added the integration-test result to the 12 Dec entry that was still pending. | Accepted after reading the entries against the chat. |

## 2. AI suggestions fixed or changed

| # | What the AI suggested | What was wrong | Fix |
| --- | --- | --- | --- |
| 1 | Test command without `clean` | Maven reused old compiled classes ("Nothing to compile") | Always `clean test` / `clean verify` |
| 2 | Filtered test command only (`-Dtest=...`) per step | Hid 20 failing fee tests after a wrong copy, which then got committed | Restore commit `a48d6a4`; full `clean verify` and `git status` before every commit |
| 3 | Database test expecting the duplicate-key error at `flush()` | With IDENTITY ids the insert happens at `save()` | Test expects the error from `save()` + `flush()` together |
| 4 | Payment service refactor (cycle 6, step 3) | Second "pending" callback would notify the customer twice | New test `shouldChangeNothingWhenStillPendingAnswerArrives`; code fixed |
| 5 | ERD: `promotions.biller_id` → `billers` | Member 3's table does not exist yet | Store `biller_code` (unique code), documented in the Strategy note |

## 3. Evidence of improved prompting

**Sequence 1 — from instructions to understanding.** In cycles 1 and 2 I mostly
followed the steps and asked practical questions ("where should i paste it exactly?").
During cycle 3 I asked for an explanation of every step instead, and from then on each
step came with what the files do, why the tests must fail first, what each command does,
and a check question, which I answered (for example, that adding a `cancel()` action
after the cycle 4 refactor needs only one line using `changeState`).

**Sequence 2 — checking instead of trusting.** After the fee code was overwritten, I sent
the full build output and `git log` instead of a short description. That let the AI
find the exact cause (the wrong commit and the filtered test command) and restore the
right files from the right commit, instead of guessing.
