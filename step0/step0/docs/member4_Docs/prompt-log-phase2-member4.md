# Prompt log - Phase 2 - Member 4 (Youssef)

Notifications, Reconciliation and DevOps. Tool: Claude (Claude Opus 5.5) in the Claude app.
The long handover prompt is saved as `docs/member4_Docs/handover-prompt-member4.md` (not included yet).

| Date | Author | Stage | Tool and model | Prompt | Summary of answer | Verdict (accepted, fixed, rejected) and why |
| --- | --- | --- | --- | --- | --- | --- |
| 2026-12-13 | Youssef | Planning | Claude Opus 5.5 | "Using this two prompts, I have also attached the project brief For (Advanced Software Engineering) Subject, I am member 4 [...] Reviewing the prompts carefully (Especially the one starting with (prompt for Member 4)), tell me exactly what should I do and let's finish my part to finish this project. Important Rule: Make the work seem like a college student made it don't complex anything if not needed" (+ handover prompt, brief PDF, repo link) | Cloned the repo, checked branches, ERD, migrations, security orders and the pom; listed my scope, gaps, 5 questions and a 7-cycle plan. Found that the brief wants the prompt log in `/docs/prompt-log.md`. | Accepted the plan. Fixed: the AI first planned to compile code itself, but Maven Central is blocked in its workspace, so the build must run on my laptop. |
| 2026-12-13 | Youssef | Setup | Claude Opus 5.5 | "1.First of all, I am now Member 4 and my name is Youssef 2. OK 3.The one that is needed from me as member 4 for this project 4.Yes, the laptop running this is having Docker 5.OK Tests run: 442, Failures: 0, Errors: 0, Skipped: 0 BUILD SUCCESS" | Added RabbitMQ, springdoc 3.2.0 and JaCoCo (report only) to the pom so all libraries are downloaded once. | Accepted. Changed: the JaCoCo 70% gate is not switched on yet, because we must first measure the current domain coverage. |
