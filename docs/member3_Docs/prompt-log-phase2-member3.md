PayLink — Phase 2 AI Prompt Log — Menna (Member 3)

**Author: Menna — Member 3, Biller Catalog and External Integrations**

**Updated: 13 December 2026**

This section quotes my actual messages from the PayLink Claude conversation verbatim
(including spelling; I wrote in Franco-Arabic, an English meaning is given in brackets).
Pasted build output is described, not quoted. Answer summaries are paraphrases. The
tool is Claude (claude.ai); the model shown is the configured model, Claude Opus 5.5,
and the model that served an individual reply may have differed. Verdicts describe what
I checked and what happened, not TA approval. Commits whose code came mostly from the
AI say so in the commit message ("using Claude Opus 5.5"). Every cycle has three
commits: failing tests (red), code (green), clean-up (refactor).

## 1. Entries

| Date | Author | Stage | Tool and model | Prompt | Summary of answer | Verdict and why |
| --- | --- | --- | --- | --- | --- | --- |
| 13 Dec 2026 | Menna | Onboarding | Claude (claude.ai); Claude Opus 5.5 | "delwa2ty ana member 3 msh fahma eh elly member 1 ,2 amaloh f awza afham w kaman el hetta bta3t en feh kaza branch ana msh fahma el mafrod enta aref eh elmatlob menny zay ma mab3otlak f khaleny afham elawel ba3den nshof shoghly" [I am Member 3, I don't understand what Members 1 and 2 did or the branches; explain first, then my work] | Explained the four parts with an everyday analogy, Members 1 and 2's code and the ports they left for me (`BillerGateway`, `BillerCatalog`, `handleBillerResult`), the main / develop / feature-branch / pull-request flow with a diagram, and my requirements from the brief (FR-6–8, 13–15, the three billers, timeouts, retries, ElectroCo v2). | Accepted: I asked for understanding before code. |
| 13 Dec 2026 | Menna | Context | Claude (claude.ai); Claude Opus 5.5 | "la ana msh sandra ana member 3" [no, I am not Sandra, I am Member 3] | The chat had been used by Member 2 before; the AI switched to my scope and reminded me to commit on my own laptop and keep my own log. | Accepted. |
| 13 Dec 2026 | Menna | Git | Claude (claude.ai); Claude Opus 5.5 | "ya3ny ashan ashtaghal lazem sandra t commit f develop ?" [so to work, must Sandra commit to develop?] | No: Sandra's work must be merged into `develop` by a pull request; my code needs her ports. Gave two options: wait for the merge, or branch from `origin/feature/payments`. | Accepted the second option ("tamam khalena f elhal el tany"): created `feature/billers` from `origin/feature/payments`; `clean verify` gave BUILD SUCCESS on my laptop. |
| 13 Dec 2026 | Menna | Code / TDD cycle 1 (catalog, FR-6, 7, 15) | Claude (claude.ai); Claude Opus 5.5 | "yalla" [let's go] | Billers, services and input fields following the Phase 1 ERD (V20), the foreign keys Member 2 asked for, starting fee rules, `DatabaseBillerCatalog` as `@Primary`, test-only services 9001/9002 for Member 2's database tests. | Accepted after running: red 23 failing, green 23 passing, full build green (commits `55bd71c`, `f59ece4`, `3ba781b`). **Fixed:** the AI said "23 errors"; Maven showed 2 failures + 21 errors (both mean "not implemented"). |
| 13 Dec 2026 | Menna | Git | Claude (claude.ai); Claude Opus 5.5 | "yaany paste feen" [paste where exactly?] | My `git status` showed `src/src/`: the folder had been pasted inside `src`. The AI gave `Remove-Item -Recurse -Force src\src`, a picture of the right place (next to `pom.xml`) and a one-line `Copy-Item` command used for every later step. | **Fixed:** the AI's first paste instruction was ambiguous; no wrong file was committed because I checked `git status` first. |
| 13 Dec 2026 | Menna | Code / TDD cycle 2 (fake billers) | Claude (claude.ai); Claude Opus 5.5 | "hnkamel delwa2ty + ma3ndesh docker" [let's continue now; I don't have Docker] | Fake ElectroCo (JSON), AquaCo (slow SOAP XML, own codes, refuses more than the bill) and TopUpNet (accepts, calls back later), with a control endpoint to act out hard cases #2, #3 and #6; XML parser refuses doctypes (XXE). | Accepted after running: red 29 failing, green 29 passing (`de529ac`, `669b4e9`, `3bf212f`). The AI also started the whole application on PostgreSQL and called the fake billers over HTTP. |
| 13 Dec 2026 | Menna | Code / TDD cycle 3 (Adapter + Factory, FR-13, 15) | Claude (claude.ai); Claude Opus 5.5 | "yalla" | Three adapters behind one `BillerAdapter` interface, `BillerAdapterFactory`, `BillerIntegrationGateway` as `@Primary`, 10-second HTTP timeout; Member 2's `PaymentFlowIT` now uses a test adapter instead of a test gateway. | Accepted after running: red 22 failing, green 22 passing (`9ab1d07`, `4be2512`, `9c686b5`). End to end on PostgreSQL: ElectroCo completed, AquaCo 205 refused and released, TopUpNet pending, slow ElectroCo Unknown. |
| 13 Dec 2026 | Menna | Code / TDD cycle 4 (bill inquiry, FR-7, 8) | Claude (claude.ai); Claude Opus 5.5 | "elly ba3dooo" [what's next] | `GET /api/billers` and `POST /api/billers/inquiry` (amount, Member 2's fee, total), input checked against the catalog before any biller call, own security rules and error answers. | Accepted after running: red 19 of 40 failing (only the new tests), green 40 passing (`25c46ad`, `1b08669`, `67a6bb4`). On the running app: 350 + 2.50 = 352.50; 50 + 1.00 = 51.00; wrong meter 400; unknown meter 404. |
| 13 Dec 2026 | Menna | Code / TDD cycle 5 (callbacks, FR-14) | Claude (claude.ai); Claude Opus 5.5 | "elly ba3dooo" | `POST /api/callbacks/topupnet` protected by an HMAC-SHA256 signature, `biller_callbacks` table (V21, ERD) with a unique index so only the first callback counts, fake TopUpNet calling back by itself. | Accepted after running: red 15 failing, green 22 passing (`26605f6`, `dd119cd`, `34d8463`). Hard case #6 on PostgreSQL: two callbacks, payment completed once, wallet charged once, second row marked duplicate and logged; forged callback 401. |
| 13 Dec 2026 | Menna | Code / TDD cycle 6 (re-query, FR-13) | Claude (claude.ai); Claude Opus 5.5 | "yalla" | Unknown payments asked about again after 1, 5 and 15 minutes (at most 3), then left for reconciliation; `checkStatus` on every adapter; retry columns of `payments` written with SQL and a version check. | **Fixed before delivery:** the AI's real-database run showed money settled while the payment stayed Unknown, because Member 2's `handleBillerResult` has no transaction when called from a scheduled job (`LazyInitializationException`). My `PaymentServiceUpdates` now opens the transaction. After the fix: Unknown → Completed on the first re-query. Red 17 failing, green 38 passing (`e442194`, `128b2c6`, `3a0ba17`). |
| 13 Dec 2026 | Menna | Team | Claude (claude.ai); Claude Opus 5.5 | "tb el hetta bta3t sandra etsalahet walla la2" [so was Sandra's part fixed or not?] | Fixed for every call that goes through my code (callbacks, retries), not in Sandra's method itself; Member 4's reconciliation could hit it. Wrote a message for Sandra with the one-line fix. | **Pending:** message sent to Sandra; she should add `@Transactional` to `handleBillerResult`. |
| 13 Dec 2026 | Menna | Code / TDD cycle 7 (ElectroCo v2 change request) | Claude (claude.ai); Claude Opus 5.5 | "yalla" | `RestElectroCoV2Api`: v2 field names, pounds↔piasters (a part of a piaster refused, never rounded), every request signed (method + path + body); fake ElectroCo v2; version chosen by one setting. | Accepted after running: red 11 failing while `ElectroCoAdapterTest` stayed 11/11 — the adapter did not change; green 22 passing (`9963da4`, `9352ef1`, `0442b23`). On the running app all ElectroCo calls went through v2; unsigned call 401. |
| 13 Dec 2026 | Menna | Code / TDD cycle 8 (admin, FR-6) | Claude (claude.ai); Claude Opus 5.5 | "done" | Admin endpoints to add, edit, disable and enable billers, services and input fields, written to Member 1's audit log; a biller without an adapter answers 503 instead of crashing. | **Fixed before delivery:** the AI's real-database run showed that `audit_logs` stores JSONB, so plain-text values failed; values are now JSON. Red 12 failing, green 21 passing (`459dbd9`, `df7ab28`, `0703472`). |
| 13 Dec 2026 | Menna | Git | Claude (claude.ai); Claude Opus 5.5 | (Pasted `git log --oneline -30` output that had opened the pager, with the next command typed into it) | Explained the pager (`q` to leave it, or `git --no-pager log`). | Accepted. |
| 13 Dec 2026 | Menna | Integration tests | Claude (claude.ai); Claude Opus 5.5 | "ma3ndesh docker" [I don't have Docker] | Database tests (`BillerCatalogPersistenceIT`, changed `PaymentFlowIT`) compile in my build; message for Member 1 with the commands. | **Pending:** result to be added after Member 1 runs them. |

## 2. AI suggestions fixed or changed

| # | What the AI suggested | What was wrong | Fix |
| --- | --- | --- | --- |
| 1 | "Paste the src folder into the project" | Ambiguous: it was pasted inside `src` (`src/src`) | Removed it; every later step used an exact `Copy-Item` command |
| 2 | Red step "Errors: 23" | Maven reported 2 failures + 21 errors | Wording corrected; both mean the code is missing |
| 3 | Retry calling Member 2's `handleBillerResult` directly | Outside a web request it fails after the wallet is settled | `@Transactional` in my `PaymentServiceUpdates`; message to Sandra |
| 4 | Audit values as plain text | `audit_logs.old_value/new_value` are JSONB | Values written as JSON (`CatalogAuditValues`) |
| 5 | Inquiry for a biller without an adapter | Unhandled exception (500) | Answers 503 "not answering right now" (test added) |

## 3. Deviations from the Phase 1 design

| Design | Implementation | Reason |
| --- | --- | --- |
| Billers called over the network | Fake billers run inside the application under `/mock/**` (switch off with `paylink.mock-billers.enabled=false`) | The brief asks for simulators; adapters still call them over real HTTP |
| `PAYMENTS.retry_count`, `next_retry_at` | Written by `JdbcUnknownPayments` with SQL and a version check | Member 2's `Payment` class has no setters for them; the version check keeps her `@Version` safe |
| ERD `BILLER_CALLBACKS` | As designed, plus a unique index on the first callback per payment | Two callbacks arriving at the same moment must not both count |

## 4. Evidence of improved prompting

**Sequence 1 — understanding before code.** My first message asked to understand the
team's work and Git before starting ("khaleny afham elawel ba3den nshof shoghly"). The
AI explained before writing code, and every step afterwards came with what each file
and command does.

**Sequence 2 — checking before committing.** From cycle 1 on I sent `git status` before
every commit. That caught the `src/src` mistake before it was committed, and in every
later step it showed exactly which files changed (for example that cycle 7 added files
without modifying the ElectroCo adapter).

**Sequence 3 — asking whether a problem was really solved.** When the AI reported the
transaction problem in Sandra's code, I asked whether it was fixed or not. The answer
separated what my code fixed from what only Sandra can fix, and turned it into a
message for her instead of an unseen risk.
