# WORK-LOG.MD — AI Action Log

> **Project:** Java Chat System
> **Location:** `docs/ai/work-log.md` (one global file shared by all features)
> **Rule:** The AI MUST update this file for every important action (see Rule 3 in `rule.md`).

---

## 1. LOGGING RULES (READ BEFORE WRITING ANY ENTRY)

1. **Append-only.** Add new entries ONLY at the end of the `## 4. LOG ENTRIES` section, directly above the `APPEND NEW ENTRIES` marker comment. NEVER edit, delete, or reorder existing entries. To correct a mistake, add a new entry.
2. **One entry = one line.** Never split an entry across multiple lines.
3. **Entry format (exact):**
   ```
   [DD/MM/YYYY HH:MM] | <ACTION_TYPE> | <feature-name> | <details>
   ```
   - Use exactly one space on each side of every `|`. Do NOT pad or align columns.
   - `<ACTION_TYPE>` MUST be one of the types in section 2. Do NOT invent new types.
   - `<feature-name>` MUST match the feature folder name (kebab-case) in `docs/<area>/ai/` or `docs/ai/` (see rule.md Rule 6). For actions that belong to no feature, use `setup` (project initialization) or `global` (anything else).
   - `<details>` MUST be written in English, concise, and specific (file paths, error messages, reasons).
4. **Timestamps MUST be real.** Use the real current local time in 24-hour format. If you can run commands, get it from the system (for example `date '+%d/%m/%Y %H:%M'`). If you cannot access a clock, ASK the user for the current date and time. NEVER guess or invent a timestamp.
5. **Daily headings.** Group entries under a heading `### [DD/MM/YYYY]`. When the date changes, add a new heading at the end of the log.
6. **Session boundaries.** Every session MUST begin with a `SESSION_START` entry and end with a `SESSION_END` entry.
7. **Progress table.** Update the table in section 5 whenever a feature's status changes. If you start a feature that is not in the table, add a new row for it.

---

## 2. ACTION TYPES

| Type | Meaning | Related rule |
|---|---|---|
| `SESSION_START` | A new working session begins | Rule 3 |
| `SESSION_END` | The working session ends (include a short result summary) | Rule 3 |
| `PLAN_CREATED` | `plan.md` created for a feature | Rule 1 |
| `PLAN_UPDATED` | `plan.md` updated because the approach changed (include iteration number and reason) | Rule 1 |
| `PLAN_APPROVED` | The user approved the plan; coding may start | Rule 7 |
| `QUESTION` | A question or assumption was raised with the user before or during coding | Rule 9 |
| `CODE_START` | Started writing code for a feature | Rule 1 |
| `CODE_DONE` | Finished writing code for a feature | Rule 5 |
| `FILE_CREATED` | A new file was created (include path) | Rule 3 |
| `FILE_MODIFIED` | An existing file was changed (include path and what changed) | Rule 3, 11 |
| `VERIFIED` | Success criteria from `plan.md` were checked (include what was checked and the result) | Rule 12 |
| `BUG_FOUND` | A bug or error was found (include the error message) | Rule 3 |
| `BUG_FIXED` | A bug was fixed (include how) | Rule 3 |
| `DECISION` | An important technical decision was made (include the reason) | Rule 3 |
| `NOTE` | An unrelated issue (for example dead code or a bug outside the scope) was noticed and intentionally NOT changed | Rule 11 |
| `REFUSED` | A request was refused because it violates a rule (for example WebSocket) and an alternative was proposed | Rule 8 |
| `BLOCKED` | Work is blocked by an unresolved problem | Rule 3 |
| `DOC_CREATED` | A documentation file was created (for example `<feature-name>.md`) | Rule 2 |
| `COMMIT_REMINDER` | The user was reminded to make a separate commit | Rule 4 |

---

## 3. TEMPLATE ENTRIES (REFERENCE ONLY — DO NOT COPY THE PLACEHOLDERS INTO THE LOG)

<!--
[DD/MM/YYYY HH:MM] | SESSION_START | <feature-name> | <session goal>
[DD/MM/YYYY HH:MM] | PLAN_CREATED | <feature-name> | Created <feature-dir>/plan.md - approach: <short summary>
[DD/MM/YYYY HH:MM] | QUESTION | <feature-name> | Asked user: <question or assumption>
[DD/MM/YYYY HH:MM] | PLAN_APPROVED | <feature-name> | User approved the plan
[DD/MM/YYYY HH:MM] | CODE_START | <feature-name> | Started implementing <class/module>
[DD/MM/YYYY HH:MM] | FILE_CREATED | <feature-name> | src/.../<FileName>.java
[DD/MM/YYYY HH:MM] | FILE_MODIFIED | <feature-name> | src/.../<FileName>.java - <what changed>
[DD/MM/YYYY HH:MM] | BUG_FOUND | <feature-name> | Error: <description or message>
[DD/MM/YYYY HH:MM] | BUG_FIXED | <feature-name> | Fix: <how it was fixed>
[DD/MM/YYYY HH:MM] | NOTE | <feature-name> | Noticed unused method X in <file>; left unchanged (out of scope)
[DD/MM/YYYY HH:MM] | PLAN_UPDATED | <feature-name> | Approach changed because: <reason>. Iteration 2
[DD/MM/YYYY HH:MM] | CODE_DONE | <feature-name> | Implementation finished
[DD/MM/YYYY HH:MM] | VERIFIED | <feature-name> | Checked <criterion> by <method> - result: <pass/fail>
[DD/MM/YYYY HH:MM] | DOC_CREATED | <feature-name> | Created <feature-dir>/<feature-name>.md
[DD/MM/YYYY HH:MM] | COMMIT_REMINDER | <feature-name> | Reminded user: feat(<feature-name>): <message>
[DD/MM/YYYY HH:MM] | SESSION_END | <feature-name> | <summary of session result>
-->

---

## 4. LOG ENTRIES

### [24/10/2026]
```
[24/10/2026 19:24] | SESSION_START | setup | Initialized project, created docs/ai/ structure
[24/10/2026 19:25] | FILE_CREATED | setup | Created work-log.md template
[24/10/2026 19:25] | FILE_CREATED | setup | Created plan.md template
[24/10/2026 19:25] | DECISION | setup | Chose tech stack: JavaFX + Spring Boot + PostgreSQL + Java Socket
[24/10/2026 19:25] | SESSION_END | setup | Finished setting up templates and rules
```

### [08/11/2026]

Minh


**Prompts 01–03.** 

```
[08/11/2026 16:20] | SESSION_END | global | Prompt 01: Reviewed the repository and project brief, confirmed there was no database implementation, and identified V1 deliverables and open questions
[08/11/2026 17:00] | SESSION_END | global | Prompt 02: Published the database requirements specification in chat with traceability, data scenarios, and V1/V2 scope
[08/11/2026 17:20] | DECISION | global | Prompt 03: User approved Clarify after confirming PostgreSQL 17.11, account and chat rules, reporting, and the group E2EE scope
```

**Prompt 04 and refinement**

Minh

```
[08/11/2026 18:19] | SESSION_START | global | Started Prompt 04 database design baseline after user approved Clarify
[08/11/2026 18:21] | DOC_CREATED | global | Created docs/database/design-baseline.md with entity groups, Mermaid ERDs, and dependency order for PostgreSQL 17.11
[08/11/2026 18:22] | DECISION | global | Documented a proposed key-epoch and device-grant model for group encryption pending backend and UI alignment
[08/11/2026 18:22] | SESSION_END | global | Statically checked 16 entities and 25 FK relationships against four dependency stages; baseline awaiting user review
[08/11/2026 18:32] | SESSION_START | global | Reviewed the database design baseline for four requested refinements before Core Database implementation
[08/11/2026 18:32] | DECISION | global | User accepted the baseline in principle and requested limited integrity refinements while preserving E2EE scope and deferring SQL until approval
[08/11/2026 18:32] | BUG_FOUND | global | Baseline did not specify database enforcement for private sender membership, same-group references, duplicate open memberships, or identifier uniqueness after anonymization
[08/11/2026 18:33] | FILE_MODIFIED | global | Updated docs/database/design-baseline.md with sender validation, composite group FKs, conditional uniqueness, soft-delete behavior, and E2EE responsibility boundaries
[08/11/2026 18:33] | SESSION_END | global | Reviewed the four documentation changes and checked whitespace; awaiting user approval to implement Core Database
[08/11/2026 18:39] | SESSION_START | global | Started Prompt 05 Core Database implementation after the user approved the refined baseline
[08/11/2026 18:40] | FILE_CREATED | global | Created script/schema.sql with users, login_events, app_open_events, constraints, indexes, and a user lifecycle guard
[08/11/2026 18:42] | VERIFIED | global | PASS on fresh PostgreSQL 17.11: exact table scope and TIMESTAMPTZ, case-sensitive usernames, case-insensitive email uniqueness, role/status checks, PK/FK checks, soft delete with identifier reuse and preserved history, and Vietnam-time activity counts
[08/11/2026 18:42] | SESSION_END | global | Core schema and database checks complete; backend authentication and event capture were not tested; awaiting user review before expanding the schema
[08/11/2026 18:51] | SESSION_START | global | Started Prompt 05 Core Database refinement and verification after user review
[08/11/2026 18:52] | FILE_MODIFIED | global | Updated script/schema.sql with a global chronological login index, immutable created_at and registration_source, and email trimming before profile and uniqueness checks
[08/11/2026 18:53] | VERIFIED | global | Checked Docker with docker ps, docker ps -a, and docker inspect chat-postgres; direct checks on chat-postgres NOT RUN because it was stopped; used its exact local image in a temporary container instead
[08/11/2026 18:53] | VERIFIED | global | Ran docker run --detach --rm --pull never --network none with POSTGRES_DB=java_chat_core_refine_test and the chat-postgres image; docker exec psql SHOW server_version_num returned 170011; ran schema.sql and transactional SQL assertions via stdin with docker exec -i and psql -X -U postgres -d java_chat_core_refine_test -v ON_ERROR_STOP=1
[08/11/2026 18:53] | VERIFIED | global | Seven groups PASS, zero FAIL: clean schema, normalized uniqueness, status checks, lifecycle trigger, event foreign keys, global login order and index EXPLAIN, and soft delete with retained history and reusable identifiers
[08/11/2026 18:53] | SESSION_END | global | Rolled back test data and removed the temporary container with docker stop; Core Database awaiting user review
[08/11/2026 19:01] | SESSION_START | global | Started Prompt 06 Social and Private Messaging implementation after user approved Core Database
[08/11/2026 19:04] | FILE_MODIFIED | global | Extended script/schema.sql with friend_requests, friendships, user_blocks, private_conversations, private_messages, private_message_hides, and spam_reports; kept Core DDL intact
[08/11/2026 19:04] | DECISION | global | Used ordered pair keys and READ COMMITTED pair locks to coordinate block cleanup and writes; used triggers for participant checks, append-only private messages, and spam eligibility
[08/11/2026 19:04] | FILE_MODIFIED | global | Updated docs/database/design-baseline.md with trigger enforcement, backend authorization, and the pair lock contract for accepting friend requests
[08/11/2026 19:04] | SESSION_END | global | Prompt 06 SQL execution and verification NOT RUN at user request; awaiting review before continuing
[08/11/2026 19:11] | SESSION_START | global | Started Prompt 06 refinement for duplicate pending requests and transactional acceptance
[08/11/2026 19:11] | FILE_MODIFIED | global | Updated script/schema.sql with a partial unique index for unordered pending pairs, reused the pair expression for block cleanup, and made the existing trigger reject non-PENDING inserts
[08/11/2026 19:11] | DECISION | global | Kept friendship creation in the backend; documented locking the pair, updating exactly one pending request, and inserting the friendship in the same READ COMMITTED transaction with rollback on failure
[08/11/2026 19:11] | SESSION_END | global | Refinement NOT TESTED at user request; awaiting review before Prompt 07
[08/11/2026 19:13] | SESSION_START | global | Started Prompt 07 Group Chat and E2EE database implementation after user approved Prompt 06
[08/11/2026 19:14] | FILE_MODIFIED | global | Extended script/schema.sql with chat_groups, group_memberships, group_messages, e2ee_devices, group_key_epochs, and group_key_grants; kept previous modules intact
[08/11/2026 19:14] | DECISION | global | Used group-scoped FKs, conditional uniqueness for open memberships, devices and epochs, and a message trigger that checks and locks current group state; kept key handling in the application
[08/11/2026 19:14] | FILE_MODIFIED | global | Documented backend responsibilities for group creation, admin checks, membership history, and epoch transitions in docs/database/design-baseline.md; recorded pending DL-16 coordination
[08/11/2026 19:15] | SESSION_END | global | Prompt 07 NOT TESTED at user request; awaiting review before Prompt 08
[08/11/2026 19:21] | SESSION_START | global | Started Prompt 08 verification and V1 delivery after user approved the Group Chat and E2EE database design
[08/11/2026 19:23] | BUG_FOUND | global | Reproduced cross-user E2EE key-grant insertion in an isolated database; also found missing epoch-start checks against membership and device authorization
[08/11/2026 19:23] | FILE_MODIFIED | global | Updated script/schema.sql with shared-owner foreign keys and epoch eligibility guards for grants and group messages
[08/11/2026 19:29] | FILE_CREATED | global | Prepared script/seed.sql covering all 16 tables and script/tests/verify.sql with seven SQL assertion groups
[08/11/2026 19:29] | VERIFIED | global | Ran SHOW server_version_num via docker exec on chat-postgres and the isolated copy; both returned 170011; used the same local image with docker run --rm --pull never --network none and a fresh java_chat_prompt08_verify database
[08/11/2026 19:29] | VERIFIED | global | Ran schema.sql, seed.sql, and verify.sql via docker exec -i psql -X -U postgres -d java_chat_prompt08_verify -v ON_ERROR_STOP=1; all passed; catalog showed 16 PK, 25 FK, 21 CHECK, 5 UNIQUE constraints, 44 indexes, and 10 application triggers
[08/11/2026 19:29] | VERIFIED | global | Two psql sessions reproduced a competing send waiting 5.87 seconds for an uncommitted block and then being rejected; stopped and removed the isolated verification container
[08/11/2026 19:29] | FILE_MODIFIED | global | Finalized docs/database/design-baseline.md for V1 with run instructions, verified inventory, and V2 boundaries; compared ERD fields and all 25 FK relationships with the final DDL
[08/11/2026 19:30] | SESSION_END | global | Final database verification complete with seven SQL groups and one concurrency case passing; backend and E2EE protocol NOT RUN; awaiting final review
[08/11/2026 19:33] | SESSION_START | global | Started the requested Prompt 08 delivery re-verification of the current workspace
[08/11/2026 19:34] | VERIFIED | global | SHOW server_version_num returned 170011 on chat-postgres; ran schema.sql, seed.sql, and verify.sql through psql -v ON_ERROR_STOP=1 in a separate java_chat_v1_final_review database using the exact local image without mounting existing volumes
[08/11/2026 19:34] | VERIFIED | global | Seven SQL assertion groups and the two-session block case PASS; concurrent send waited 5.86 seconds and was rejected; three ERDs match all 16 tables and 25 FK relationships; no new defect required a schema or fixture change
[08/11/2026 19:34] | SESSION_END | global | Removed the temporary container; backend and E2EE protocol NOT RUN; awaiting final user review


Trang
```
[08/11/2026 17:23] | SESSION_START | requirements-analysis | Read Final Project.pdf, rule.md, README.md, roadmap, framework notes and existing design-ui/ mockups; goal: list ambiguities, write use-case specification, build clickable prototype before any UI code
[08/11/2026 17:23] | NOTE | global | Figma connector is not authorized in this session; prototype will be built as an HTML artifact instead of a Figma file
[08/11/2026 17:23] | NOTE | global | Conflicting tech stack in repo: README.md says React + MySQL, work-log DECISION says JavaFX + Spring Boot + PostgreSQL; React violates the Java-only frontend requirement. Left unchanged, raised with user
[08/11/2026 17:23] | NOTE | global | rule.md references docs/ai/templates/ but the real folder is docs/ai/_template/; left unchanged (out of scope)
[08/11/2026 17:24] | PLAN_CREATED | requirements-analysis | Created docs/ai/requirements-analysis/plan.md - approach: requirement ambiguity list + use-case specification (docs only) + HTML clickable prototype; no Java code
[08/11/2026 17:46] | FILE_CREATED | requirements-analysis | docs/ai/requirements-analysis/use-case-specification.md - 6 blocking issues (K1-K6), 23 ambiguities with proposed defaults (M1-M23), 45 use cases, traceability matrix, BR-01..BR-15, screen inventory
[08/11/2026 17:46] | DECISION | requirements-analysis | Prototype built as a claude.ai Design canvas (22 linked artboards) instead of Figma; Figma connector not authorized
[08/11/2026 17:46] | BLOCKED | requirements-analysis | Drive C: has 0 GB free; writing to the session scratchpad failed with ENOSPC. Moved prototype source to design-ui/prototype-canvas/ on drive D:
[08/11/2026 17:46] | PLAN_UPDATED | requirements-analysis | Iteration 1: single HTML file replaced by Design canvas with 22 artboards; source path changed to ../design-ui/prototype-canvas/ because drive C: is full
[08/11/2026 17:46] | FILE_CREATED | requirements-analysis | ../design-ui/prototype-canvas/ (project/canvas.json, 22 project/*.dc.html boards, assets/app.css), published to https://claude.ai/artifact/MxZtuhNSYunZ2YF3Z4odwA
[08/11/2026 17:46] | VERIFIED | requirements-analysis | Criteria 1-2 PASS (traceability and UC structure checked against PDF); criterion 3 NOT RUN - click-through must be done by the user in Play mode
[08/11/2026 17:46] | DOC_CREATED | requirements-analysis | Created docs/ai/requirements-analysis/requirements-analysis.md
[08/11/2026 17:46] | QUESTION | requirements-analysis | Asked user to confirm: tech stack (K1), 3-jar architecture (K3), group encryption design (K4), deadlines (K5), and defaults M7, M12, M15, M17, M18
[08/11/2026 17:46] | COMMIT_REMINDER | requirements-analysis | Reminded user: docs(requirements-analysis): add use-case specification and prototype review
[08/11/2026 17:46] | SESSION_END | requirements-analysis | Spec and 22-screen prototype done; waiting for user review before planning the UI coding feature
[08/11/2026 18:25] | SESSION_START | requirements-analysis | Apply user answers to open questions K1, K3, K4, K5
[08/11/2026 18:25] | DECISION | requirements-analysis | User confirmed: DB = PostgreSQL (K1), 3-jar architecture server/user/admin + config.properties (K3), simple group encryption with server-held key (K4), V1 22/11/2026 and V2 12/12/2026 (K5); other [ĐX] defaults accepted except M7, M12, M15, M17, M18 (answer pending)
[08/11/2026 18:25] | PLAN_UPDATED | requirements-analysis | Iteration 2: E2EE design replaced by encryption at rest with per-group AES-256 key wrapped by crypto.masterKey; README.md added to file list
[08/11/2026 18:25] | FILE_MODIFIED | requirements-analysis | README.md - stack table (React->JavaFX, MySQL->PostgreSQL, added plain socket + 3-jar note), member roles, deadlines V1 22/11/2026 and V2 12/12/2026, folder structure (src/admin, src/user, src/server, script, release, git, docs/ai), checklist MySQL->PostgreSQL
[08/11/2026 18:25] | FILE_MODIFIED | requirements-analysis | docs/ai/requirements-analysis/use-case-specification.md - v0.2: K1/K3/K4/K5 marked resolved, UC-28 rewritten for server-held key, E2EE references removed from UC-04/06/20/21/22/24/26/36, section 8 updated
[08/11/2026 18:25] | FILE_MODIFIED | requirements-analysis | ../design-ui/prototype-canvas/project/{U-GroupChat,D-CreateGroup,U-Chat,U-ForgotPassword,U-Profile,A-UserDialogs}.dc.html - removed E2EE wording, fingerprint and key re-share notes; AI button enabled in group chat; republished artifact
[08/11/2026 18:25] | NOTE | global | README folder structure lists src/server/ for server.jar; exact location to be confirmed in the socket-server plan
[08/11/2026 18:25] | QUESTION | requirements-analysis | Still open: M7 (friends-of-friends count), M12 (block also blocks 1-1 chat), M15 (delete history only on own side), M18 (member permissions in group), M17 (LLM provider)
[08/11/2026 18:25] | COMMIT_REMINDER | requirements-analysis | Reminded user: docs(requirements-analysis): add use-case specification, prototype and fix README stack
[08/11/2026 18:25] | SESSION_END | requirements-analysis | Decisions applied to spec, README and prototype; waiting for answers to questions 5-9
[08/11/2026 18:39] | SESSION_START | project-setup | Plan V1 JavaFX screen coding; checked environment: Temurin JDK 25.0.4.1, Maven 3.9.16 bundled with IntelliJ IDEA 2026.2.3 (not on PATH), no Scene Builder, no JavaFX in local Maven repo, drive C: 0.8 GB free
[08/11/2026 18:39] | DECISION | project-setup | Split V1 UI work into 3 features for separate commits: project-setup, ui-user-screens, ui-admin-screens
[08/11/2026 18:39] | PLAN_CREATED | project-setup | Created docs/ai/project-setup/plan.md - approach: Maven multi-module (src/common, src/user, src/admin) + Maven Wrapper, --release 21, JavaFX 21.0.6, shared theme.css
[08/11/2026 18:39] | PLAN_CREATED | ui-user-screens | Created docs/ai/ui-user-screens/plan.md - approach: 13 FXML views + controllers matching prototype boards S01-S09, D01-D03, sample data, FXML load test
[08/11/2026 18:39] | PLAN_CREATED | ui-admin-screens | Created docs/ai/ui-admin-screens/plan.md - approach: 11 FXML views + controllers matching boards S10-S17, BarChart for A6/A9, FXML load test
[08/11/2026 18:39] | NOTE | project-setup | .gitignore is a Node.js template with no Java entries; plan appends a Java section and leaves Node entries unchanged
[08/11/2026 18:39] | QUESTION | project-setup | Asked user: Minh's JDK version; free space on C: or move Maven repository to D:
[08/11/2026 18:39] | QUESTION | ui-user-screens | Asked user: V1 navigation wiring, hardcoded sample data, Ikonli vs SVGPath icons, system vs bundled fonts, ScreenshotTool
[08/11/2026 18:39] | SESSION_END | project-setup | 3 plans AWAITING_APPROVAL; no code written
[08/11/2026 19:30] | SESSION_START | project-setup | Start coding V1 skeleton after plan approval
[08/11/2026 19:30] | PLAN_APPROVED | project-setup | User approved plan; Minh's JDK is above 21; user freed drive C: (1.2 GB free), Maven repository stays on C:
[08/11/2026 19:30] | PLAN_APPROVED | ui-user-screens | User approved plan with all recommendations: navigation wiring, SampleData, Ikonli Feather icons, Segoe UI + Consolas, ScreenshotTool
[08/11/2026 19:30] | PLAN_APPROVED | ui-admin-screens | User approved plan; shared decisions follow ui-user-screens answers
[08/11/2026 19:30] | CODE_START | project-setup | Creating parent POM, Maven Wrapper, common/user/admin modules
[08/11/2026 19:37] | FILE_CREATED | project-setup | pom.xml, src/common/pom.xml, src/user/pom.xml, src/admin/pom.xml
[08/11/2026 19:37] | FILE_CREATED | project-setup | src/common/src/main/resources/com/chatapp/common/theme.css
[08/11/2026 19:37] | FILE_CREATED | project-setup | src/user/src/main/java/com/chatapp/user/UserApp.java, src/admin/src/main/java/com/chatapp/admin/AdminApp.java
[08/11/2026 19:37] | FILE_CREATED | project-setup | mvnw, mvnw.cmd, .mvn/wrapper/maven-wrapper.properties (generated with IntelliJ-bundled Maven 3.9.16: mvn -N wrapper:wrapper -Dmaven=3.9.9)
[08/11/2026 19:37] | FILE_MODIFIED | project-setup | .gitignore - appended Java/Maven/IDE section
[08/11/2026 19:37] | BUG_FOUND | project-setup | Background launch failed: "'mvnw.cmd' is not recognized" because NoDefaultCurrentDirectoryInExePath=1 in this environment
[08/11/2026 19:37] | BUG_FIXED | project-setup | Launch mvnw.cmd by full path with Start-Process -WorkingDirectory; documented ".\mvnw.cmd" usage in feature doc
[08/11/2026 19:37] | CODE_DONE | project-setup | Skeleton implemented as planned
[08/11/2026 19:37] | VERIFIED | project-setup | 1) mvnw package exit 0, 3 jars built, theme.css in common jar - PASS; 2) user javafx:run window opened, clean log - PASS; 3) admin javafx:run process alive, clean log - PASS (window hidden behind VS Code in capture); 4) git status shows no target/ - PASS
[08/11/2026 19:37] | NOTE | project-setup | JDK 25 prints harmless native-access/Unsafe warnings from Maven 3.9.9 and JavaFX NativeLibLoader; left as is
[08/11/2026 19:37] | NOTE | global | .gitignore entry ".agent/" also ignores code/.agent/rules/rule.md; src/user/.gitkeep and src/admin/.gitkeep now redundant; left unchanged
[08/11/2026 19:37] | DOC_CREATED | project-setup | Created docs/ai/project-setup/project-setup.md
[08/11/2026 19:37] | COMMIT_REMINDER | project-setup | Reminded user: feat(project-setup): add Maven multi-module JavaFX skeleton with shared theme
[08/11/2026 19:37] | SESSION_END | project-setup | project-setup DONE; ui-user-screens next after the user commits
[08/11/2026 19:43] | SESSION_START | ui-user-screens | User committed project-setup (d60fe42 on feature/project-setup); start user screens
[08/11/2026 19:43] | CODE_START | ui-user-screens | Navigator, SampleData, 13 FXML views + controllers, user.css, FxmlLoadTest, ScreenshotTool
[08/11/2026 19:45] | PLAN_UPDATED | ui-user-screens | Iteration 1: shared ChatViews helper for conversation cells, avatars and bubbles
[08/11/2026 19:58] | FILE_MODIFIED | ui-user-screens | pom.xml, src/user/pom.xml - Ikonli 12.3.1 (javafx + feather), JUnit 5.11.4
[08/11/2026 19:58] | FILE_CREATED | ui-user-screens | Navigator.java, sample/SampleData.java, controller/ChatViews.java + 13 controllers, 13 FXML views, user.css
[08/11/2026 19:58] | FILE_CREATED | ui-user-screens | test: FxmlLoadTest.java (+FxTestSupport), ScreenshotTool.java
[08/11/2026 19:58] | BUG_FOUND | ui-user-screens | Screenshots: selected conversation row empty, outgoing bubble text black on black, "Gửi" button shrunk to "…", chat header title top-aligned
[08/11/2026 19:58] | BUG_FIXED | ui-user-screens | Probe showed selected cell graphic had no CSS/skin (added during layout) - ScreenshotTool takes a warm-up snapshot; Text nodes get style class "text" via ChatViews.text(); send buttons minWidth=USE_PREF_SIZE; header VBox alignment CENTER_LEFT
[08/11/2026 19:58] | BUG_FOUND | ui-user-screens | A PowerShell bulk edit failed to read files (wrong .NET current dir) but wrote 3 empty FXML files into the repo root
[08/11/2026 19:58] | BUG_FIXED | ui-user-screens | Edits redone with the Edit tool; the 3 empty stray files deleted (checked 0 bytes first)
[08/11/2026 20:00] | PLAN_UPDATED | ui-user-screens | Iteration 2: theme.css fixes (combo-box cell, arrow buttons, checkbox mark), vi-VN locale for DatePicker, NavigationTest for criterion 2
[08/11/2026 20:00] | FILE_MODIFIED | ui-user-screens | src/common/.../theme.css - combo-box list cell, arrow buttons transparent, checkbox -fx-mark-color white
[08/11/2026 20:00] | FILE_CREATED | ui-user-screens | src/user/src/test/java/com/chatapp/user/NavigationTest.java
[08/11/2026 20:01] | BUG_FOUND | ui-user-screens | NavigationTest: showMain only swapped content of a stale MainController because buildMain() also wrote the static Navigator.main field
[08/11/2026 20:01] | BUG_FIXED | ui-user-screens | Navigator keeps the MainController as the root's user data; showMain checks the root actually on screen; static field removed
[08/11/2026 20:02] | CODE_DONE | ui-user-screens | 13 views implemented; interactive states needing logic left for V2 (listed in feature doc)
[08/11/2026 20:02] | VERIFIED | ui-user-screens | mvnw -pl src/user test: 23/23 PASS (FxmlLoadTest 19, NavigationTest 4); ScreenshotTool wrote 13 PNGs, all reviewed against prototype; javafx:run alive 20 s with clean log
[08/11/2026 20:02] | DOC_CREATED | ui-user-screens | Created docs/ai/ui-user-screens/ui-user-screens.md
[08/11/2026 20:02] | COMMIT_REMINDER | ui-user-screens | Reminded user: feat(ui-user-screens): add JavaFX screens for the user subsystem
[08/11/2026 20:02] | SESSION_END | ui-user-screens | ui-user-screens DONE; ui-admin-screens next after the user commits
[08/11/2026 20:51] | SESSION_START | ui-admin-screens | User committed ui-user-screens (4946313 on feature/ui-user-screens); start admin screens
[08/11/2026 20:51] | CODE_START | ui-admin-screens | AdminNavigator, SampleData, 11 FXML views + controllers, admin.css, BarCharts, tests
[08/11/2026 20:52] | PLAN_UPDATED | ui-admin-screens | Iteration 1: Tables + MonthlyChart helpers, FxTestSupport, NavigationTest
[08/11/2026 20:52] | FILE_MODIFIED | ui-admin-screens | src/admin/pom.xml - Ikonli + JUnit 5
[08/11/2026 20:57] | FILE_CREATED | ui-admin-screens | AdminNavigator, sample/SampleData, controller/Tables, controller/MonthlyChart, 11 controllers, 11 FXML views, admin.css
[08/11/2026 20:57] | FILE_CREATED | ui-admin-screens | test: FxTestSupport, FxmlLoadTest, NavigationTest, ScreenshotTool
[08/11/2026 20:58] | BUG_FOUND | ui-admin-screens | FXML "IntegerSpinnerValueFactory is not a valid type" (dotted import and SpinnerValueFactory.IntegerSpinnerValueFactory element both rejected)
[08/11/2026 20:59] | BUG_FIXED | ui-admin-screens | Spinners use Spinner(min, max, initialValue) constructor args
[08/11/2026 20:59] | BUG_FOUND | ui-admin-screens | NavigationTest looked for texts inside table cells / column headers, which do not exist without a skin
[08/11/2026 20:59] | BUG_FIXED | ui-admin-screens | Assertions check page labels instead
[08/11/2026 21:00] | BUG_FOUND | ui-admin-screens | Screenshots: DatePicker "1/11/2026" (admin) and "12/5/2004" (user, already committed - the ui-user-screens doc wrongly said dd/MM/yyyy); vertical borders on selected table row; chart card cut at window bottom
[08/11/2026 21:00] | PLAN_UPDATED | ui-admin-screens | Iteration 2: common DateFields helper (common gets javafx-controls), theme row fixes, chart bottom padding; also touches user Register/Profile controllers
[08/11/2026 21:02] | FILE_CREATED | ui-admin-screens | src/common/src/main/java/com/chatapp/common/DateFields.java
[08/11/2026 21:02] | FILE_MODIFIED | ui-admin-screens | src/common/pom.xml, src/common/.../theme.css, src/user/.../RegisterController.java, ProfileController.java, 5 admin controllers, admin.css, NewUsersView/ActiveUsersView.fxml
[08/11/2026 21:02] | BUG_FIXED | ui-admin-screens | Dates show 01/11/2026 and 12/05/2004; selected rows without cell borders; chart card fully visible; admin login footer shortened (was truncated)
[08/11/2026 21:04] | FILE_MODIFIED | ui-user-screens | docs/ai/ui-user-screens/ui-user-screens.md - corrected the date-format statement; docs/screens/user/S09-ho-so.png regenerated
[08/11/2026 21:04] | CODE_DONE | ui-admin-screens | 11 views implemented; actions/filters left for V2 (listed in feature doc)
[08/11/2026 21:04] | VERIFIED | ui-admin-screens | Full install: user 24/24, admin 24/24 tests PASS; 13 admin screenshots reviewed; admin javafx:run alive 20 s with clean log; requirement checklist A1a-A9 complete
[08/11/2026 21:04] | DOC_CREATED | ui-admin-screens | Created docs/ai/ui-admin-screens/ui-admin-screens.md
[08/11/2026 21:04] | COMMIT_REMINDER | ui-admin-screens | Reminded user: feat(ui-admin-screens): add JavaFX screens for the admin subsystem
[08/11/2026 21:04] | SESSION_END | ui-admin-screens | V1 screens for both subsystems DONE

### [17/11/2026]
[17/11/2026 18:05] | SESSION_START | ui-align-decisions | Review V1 screens against business decisions D1-D43 (analysis doc section 3, column "De xuat mac dinh")
[17/11/2026 18:05] | PLAN_CREATED | ui-align-decisions | Created docs/ai/ui-align-decisions/plan.md - 14 decisions need screen changes (D8, D9, D10, D18, D20, D24, D26, D29, D31, D33, D35, D37, D38, D39), the rest already match
[17/11/2026 18:05] | QUESTION | ui-align-decisions | Asked user: meaning of D22 "chi tinh ban cap 2" (up to 2 hops vs only level-2); confirm assumptions 2-6 in plan section 4
[17/11/2026 18:05] | NOTE | ui-align-decisions | schema.sql differs from decisions D31 (min members), D37/D38 (spam reason/status), D39 (app_open_events), D9 (no must-change-password flag); not changed, reported to user
[17/11/2026 18:10] | PLAN_APPROVED | ui-align-decisions | User approved: keep D10 as is; D22 = option (b) level-2 friends only (S16 added to scope); assumptions 2-6 confirmed
[17/11/2026 18:10] | PLAN_UPDATED | ui-align-decisions | Before coding: removed D10 rows, added D22/S16 rows, Status IN_PROGRESS
[17/11/2026 18:10] | CODE_START | ui-align-decisions | Start Step 1 (auth screens)
[17/11/2026 18:17] | FILE_MODIFIED | ui-align-decisions | User: RegisterView/ForgotPasswordView/MainView/ChatView/SearchMessagesView/GroupChatView/CreateGroupDialog/ReportSpamDialog.fxml; ForgotPassword/ChatViews/SearchMessages/GroupChat/MemberPicker/CreateGroup/AddMember/ReportSpam/Friends controllers; SampleData
[17/11/2026 18:17] | FILE_CREATED | ui-align-decisions | src/user/.../view/TransferAdminDialog.fxml, src/user/.../controller/TransferAdminController.java (D33)
[17/11/2026 18:17] | FILE_MODIFIED | ui-align-decisions | Admin: SpamView/FriendStatsView/ActiveUsersView.fxml; SpamController, FriendStatsController, SampleData (SpamStatus, reasons, level-2 friend counts)
[17/11/2026 18:17] | BUG_FOUND | ui-align-decisions | admin NavigationTest.navigationReachesEveryScreen failed: asserted the old SpamView subtitle
[17/11/2026 18:17] | BUG_FIXED | ui-align-decisions | Test now asserts the new subtitle text
[17/11/2026 18:17] | PLAN_UPDATED | ui-align-decisions | Iteration 1: MainController unchanged (banner reuses onProfile); admin NavigationTest added to the file list
[17/11/2026 18:17] | CODE_DONE | ui-align-decisions | All planned screen changes implemented
[17/11/2026 18:17] | VERIFIED | ui-align-decisions | ./mvnw -B test: user 29/29, admin 23/23 PASS (3 new user tests for D31/D33/D37); screenshots regenerated and reviewed (S03, S05, S08, S09, D01, D02, D06, S14, S16): criteria 1-9 PASS
[17/11/2026 18:17] | DOC_CREATED | ui-align-decisions | Created docs/ai/ui-align-decisions/ui-align-decisions.md
[17/11/2026 18:17] | COMMIT_REMINDER | ui-align-decisions | Reminded user: feat(ui-align-decisions): align V1 screens with business decisions D1-D43
[17/11/2026 18:17] | SESSION_END | ui-align-decisions | Screens aligned with D1-D43 (D10 kept, D22 = level-2 only); DB conflicts reported

```



### [19/11/2026]

[19/11/2026 09:56] | SESSION_START | database-schema | Owner Minh; inspect existing schema and confirmed requirements, then prepare an approval-only plan; preserve the pre-existing untracked Word source and change no SQL.

[19/11/2026 10:02] | PLAN_CREATED | database-schema | Created docs/ai/database-schema/plan.md using the actual _template structure; owner Minh; AWAITING_APPROVAL; Plan approved by user NO; SQL and implementation feature document deferred.
[19/11/2026 10:02] | DECISION | database-schema | Recorded Minh-confirmed O1-O4, Q8=A and S1 as requirements; proposed declarative schema and separated DB guarantees, application transactions and server/client duties; recommendations remain unapproved.
[19/11/2026 10:02] | NOTE | database-schema | Read the pre-existing Word body and tables successfully (152 paragraphs); no AGENTS.md found; stale templates path and absent append marker handled without changing old rules or historical entries; old 16-table and trigger-based verification does not validate new requirements.
[19/11/2026 10:02] | QUESTION | database-schema | Presented Q1 last-admin removal without an eligible successor (A block until transfer, B explicit closure exception), Q2 control delivery (A audit/manual retry, B outbox), Q3 membership history (A intervals, B separate periods), Q4 clear boundary (A timestamp plus ID watermark, B timestamp only); recommend A for each, all OPEN.
[19/11/2026 10:02] | FILE_MODIFIED | database-schema | docs/ai/work-log.md: appended planning actions and added the database-schema tracker row (Plan complete, Code/Verified/Doc/Committed not started); restored an append marker after new entries only.

[19/11/2026 10:03] | FILE_MODIFIED | database-schema | docs/ai/database-schema/plan.md: recorded documentation verification results only; approach unchanged, implementation checks remain NOT RUN.
[19/11/2026 10:03] | VERIFIED | database-schema | PASS: requested sources and Word content reviewed, 11 plan sections and no template residue, AWAITING_APPROVAL/NO preserved, all original work-log content and progress rows unchanged, and git diff --check clean; only plan/work-log modified.
[19/11/2026 10:03] | VERIFIED | database-schema | SQL execution, PostgreSQL runtime/version, schema/seed/verify.sql, concurrency, Java/JDBC/TCP and cryptographic integration tests NOT RUN: planning-only session; no implementation feature document created.
[19/11/2026 10:03] | COMMIT_REMINDER | database-schema | Reminder for the eventual completed feature only: feat(database-schema): align PostgreSQL schema with confirmed chat requirements; no commit performed in this session.
[19/11/2026 10:03] | SESSION_END | database-schema | Initial plan prepared for Minh review; Q1-Q4 OPEN, Status AWAITING_APPROVAL and approval NO; tracker Plan complete only; existing SQL, Word source and historical logs preserved; no commit/push/merge/reset.

[19/11/2026 10:28] | SESSION_START | database-schema | Apply Minh answers Q1=B, Q2=A, Q3=B with membership_periods, Q4=A to the existing plan; preserve existing working-tree changes and historical records; no SQL changes in this decision-recording session.

[19/11/2026 10:31] | DECISION | database-schema | Minh confirmed Q1=B: exceptional group closure stops new messages, retains data and history within existing access rights, then permits leave or account soft deletion; closure is not message deletion.
[19/11/2026 10:31] | DECISION | database-schema | Minh confirmed Q2=A audit/control outcome with idempotent manual retry; Q3=B one stable conversation_members row per conversation/user plus membership_periods; Q4=A cleared_at plus cleared_through_message_id.
[19/11/2026 10:31] | PLAN_UPDATED | database-schema | Iteration 1: revised docs/ai/database-schema/plan.md to confirmed B/A/B/A decisions; updated membership-period FKs, closure transaction, risks and V6/V7; preserved original options/recommendations and recorded all four questions RESOLVED.
[19/11/2026 10:31] | FILE_MODIFIED | database-schema | docs/ai/work-log.md: append-only session/decision/verification entries; reviewed tracker, retaining Plan complete and Code/Verified/Doc/Committed not started because implementation has not begun.
[19/11/2026 10:31] | VERIFIED | database-schema | PASS: pre-session work-log content preserved byte-for-byte after removing only this session append; four RESOLVED decisions match Minh, iteration 1 recorded, candidate inventory uses membership_periods and no outbox, SQL/Word hashes unchanged, git diff --check clean.
[19/11/2026 10:31] | VERIFIED | database-schema | All eleven implementation acceptance checks remain NOT RUN; no SQL, database runtime, concurrency, Java/JDBC/TCP or E2EE execution performed in this decision-recording session.
[19/11/2026 10:31] | SESSION_END | database-schema | Recorded Minh decisions Q1=B/Q2=A/Q3=B/Q4=A and revised plan only; overall implementation approval not explicitly given, so AWAITING_APPROVAL/NO retained; no SQL or feature document changes and no commit/push/merge/reset.

[19/11/2026 10:44] | SESSION_START | database-schema | Resume after an interrupted commentary-only turn; inspect existing changes and prepare detailed review design in baseline/plan/work-log only; preserve SQL, tests, application files and pre-existing Word source.
[19/11/2026 10:44] | PLAN_APPROVED | database-schema | Minh explicitly approved the agreed plan in the preceding user message; recorded on the actual current date, limited by the request to detailed design review before SQL. Q1-Q4 remain resolved only by their prior explicit answers.

[19/11/2026 11:02] | PLAN_UPDATED | database-schema | Iteration 2: record actual plan approval YES (19/11/2026), IN_PROGRESS detailed-design phase and three-document session boundary; preserve iteration 1; new R1/R2 remain OPEN and Q1-Q4 retain prior answers.
[19/11/2026 11:02] | FILE_MODIFIED | database-schema | docs/database/design-baseline.md: replaced obsolete baseline with IN_REVIEW 15-table proposal, Mermaid ERDs, 109-column dictionary, 33 FK actions, 6 composite UNIQUE targets, CHECK/index rationale, cyclic-FK order and DB/application matrix.
[19/11/2026 11:02] | QUESTION | database-schema | Detailed design R1: pre-prepare keys before atomic cutover (A) or PENDING epoch then activation (B, recommended); R2: versioned opaque envelopes (A, recommended) or structured crypto fields (B). Neither choice is approved; await Minh before SQL.
[19/11/2026 11:02] | BUG_FOUND | database-schema | Tooling only: baseline patch with delete/add of one path was rejected before mutation; initial static validator excluded numeric characters in e2ee_devices and incorrectly counted 14 dictionaries.
[19/11/2026 11:02] | BUG_FIXED | database-schema | Wrote only the authorized baseline using native UTF-8 file APIs and corrected validator identifier matching; static check now finds all 15 tables and passes FK/column/key correspondence.
[19/11/2026 11:02] | FILE_MODIFIED | database-schema | docs/ai/work-log.md: appended approval/design actions and a current-phase note for the existing tracker; Plan complete only, Code/Verified/Doc/Committed not started; no historical log entry changed.

[19/11/2026 11:04] | BUG_FOUND | database-schema | A document-scope validator used an incorrectly parenthesized PowerShell join comparison and falsely rejected the three expected paths; no additional file changed.
[19/11/2026 11:04] | BUG_FIXED | database-schema | Corrected comparison grouping; git status/diff confirms exactly plan, work-log and baseline changes with only the pre-existing untracked Word file.
[19/11/2026 11:04] | VERIFIED | database-schema | D1-D4 PASS by static review: actual approval/date, Q1-Q4 preserved and R1/R2 OPEN; 15 tables/109 typed nullable/default columns, 15 PKs, 6 UNIQUE targets, 33 FKs matching ERD labels/types/targets, 36 index definitions, FK action/creation/nullability review and original iteration 1 preservation.
[19/11/2026 11:04] | VERIFIED | database-schema | All SQL/seed/test and Word SHA256 values match session-start snapshots; pre-existing work-log preserved except allowed append and current-phase note; only three authorized docs changed; git diff --check clean. V1-V11, DB runtime/concurrency, Mermaid visual rendering, JDBC/TCP and E2EE integration NOT RUN.
[19/11/2026 11:04] | COMMIT_REMINDER | database-schema | For the eventual completed feature use a separate commit: feat(database-schema): align PostgreSQL schema with confirmed chat requirements; no commit/push performed.
[19/11/2026 11:04] | SESSION_END | database-schema | Approved plan IN_PROGRESS with baseline IN_REVIEW, concrete design ready for Minh review; R1=B/R2=A are recommendations only and remain OPEN. SQL/tests/application unchanged; tracker Plan complete only and current-phase note updated.

[19/11/2026 11:17] | SESSION_START | database-schema | Record Minh explicit R1=B and R2=A decisions in baseline/plan/work-log only; repository tracked files initially clean, existing untracked Word preserved; SQL/tests/application remain unchanged.

[19/11/2026 11:20] | DECISION | database-schema | Minh explicitly selected R1=B and R2=A: commit cutover with PENDING epoch and block sends until activation; use versioned opaque bytea public-key/ciphertext/wrapped-key envelopes. Both decisions are RESOLVED.
[19/11/2026 11:20] | PLAN_UPDATED | database-schema | Iteration 3 records actual R1=B/R2=A answers while preserving iterations 1-2 and prior plan approval IN_PROGRESS/YES (19/11/2026); no new unanswered design choice or approval question introduced.
[19/11/2026 11:20] | FILE_MODIFIED | database-schema | docs/database/design-baseline.md: recorded confirmed selections and retained original alternatives; removed current provisional/OPEN claims; all 15 table dictionaries and relational model unchanged.
[19/11/2026 11:20] | FILE_MODIFIED | database-schema | docs/ai/work-log.md: append-only action/session records and updated current-phase tracker note; completion columns remain Plan complete only because SQL is not started.
[19/11/2026 11:20] | VERIFIED | database-schema | PASS: exact selected resolutions, original iterations 1-2 and full dictionary preserved; historical log unchanged except current-session append/permitted tracker note; SQL/test/Word SHA256 unchanged; exactly three docs modified; git diff --check clean. All V1-V11 and runtime/integration tests NOT RUN.
[19/11/2026 11:20] | SESSION_END | database-schema | R1=B/R2=A recorded with no unanswered named design questions; documentation-only update, SQL/tests/application unchanged, no implementation feature document and no commit/push/merge/reset.

[19/11/2026 11:24] | SESSION_START | database-schema | Implement approved fresh-database schema in script/schema.sql and sync baseline/plan/feature/work-log; tracked files initially clean on fix/db; preserve untracked Word; no SQL execution, application changes, commit/push/merge/reset.
[19/11/2026 11:24] | PLAN_APPROVED | database-schema | Minh explicitly approved the detailed design and answered choices; this turn authorizes schema-file implementation and factual in-progress feature documentation only, not database execution.
[19/11/2026 11:24] | DECISION | database-schema | OPEN-question audit against actual chat: Q1=B exceptional closure, Q2=A audit/manual retry, Q3=B stable members plus membership_periods, Q4=A clear watermark, R1=B PENDING epochs, R2=A versioned envelopes; all explicitly answered. Historical OPEN mentions are retained history, not unresolved DDL choices.

[19/11/2026 11:25] | PLAN_UPDATED | database-schema | Iteration 4 activates schema.sql plus baseline/plan/work-log/in-progress feature doc within existing file list; seed/tests/application and DB execution excluded; historical plan iterations preserved.
[19/11/2026 11:25] | NOTE | database-schema | README section 4 requests pull/merge main, but Minh explicitly prohibits auto-merge; continue existing fix/db without Git mutations. Read-only local comparison main...HEAD returned 0 3; remote freshness not verified.
[19/11/2026 11:25] | CODE_START | database-schema | Begin approved fresh-database declarative schema source implementation only; runtime verification NOT RUN by user instruction.

[19/11/2026 11:37] | FILE_MODIFIED | database-schema | script/schema.sql: approved 15-table declarative source with 109 columns, 15 PK, 6 UNIQUE, 33 scoped FKs, 46 local CHECKs and 36 explicit indexes; old custom guards/split objects absent; no SQL executed.
[19/11/2026 11:37] | FILE_MODIFIED | database-schema | docs/database/design-baseline.md: approved-source status, exact object/index mapping, static inventory and application-only limits; explicitly marks unchanged seed.sql/verify.sql incompatible and all database/runtime work NOT RUN.
[19/11/2026 11:37] | DOC_CREATED | database-schema | Created docs/ai/database-schema/database-schema.md with feature-template structure and actual source facts; IN_PROGRESS, source review separated from NOT RUN runtime acceptance and deferred fixtures/integration.
[19/11/2026 11:37] | BUG_FOUND | database-schema | Tooling-only: first inline source checker had an invalid optional word-boundary regex and did not review SQL; a baseline patch used a mismatched context line and was rejected atomically without file changes.
[19/11/2026 11:37] | BUG_FIXED | database-schema | Corrected the inline checker regex and baseline context; source checks pass including exact dictionary/FK/UNIQUE/index correspondence. These checks are not PostgreSQL syntax/catalog/execution tests.
[19/11/2026 11:37] | FILE_MODIFIED | database-schema | docs/ai/work-log.md: append-only implementation records and permitted tracker changes; Plan complete, Code in progress, Verified incomplete, Doc present, Committed unconfirmed.

[19/11/2026 11:40] | VERIFIED | database-schema | S1-S2 PASS static source only: actual six-answer audit; 15 tables, 109 dictionary-matched column types/null/defaults, 15 PK, 6 UNIQUE, 33 typed scoped FKs with restrictive immediate actions and valid parent/key order, 46 local CHECKs, 36 exact catalog-matched indexes (8 unique), 10 identity columns, 54 allowed statements; no duplicate plain index or prohibited object/command.
[19/11/2026 11:40] | VERIFIED | database-schema | S3-S4 PASS: five authorized files, seed/test/Word hashes and Git branch/HEAD unchanged, prior iterations/log entries preserved except permitted tracker updates, feature template sections complete and IN_PROGRESS. All V1-V11, PostgreSQL syntax/catalog/execution, fixtures/concurrency, JDBC/TCP and E2EE NOT RUN.
[19/11/2026 11:40] | FILE_MODIFIED | database-schema | docs/ai/database-schema/plan.md and baseline now reflect written source/static results and unfinished runtime work; feature doc present, Code ongoing and Verified incomplete; no feature-completion claim.
[19/11/2026 11:40] | COMMIT_REMINDER | database-schema | When the complete feature is ready, use a separate commit: feat(database-schema): align PostgreSQL schema with confirmed chat requirements; this session performs no commit/push/merge/reset.
[19/11/2026 11:40] | SESSION_END | database-schema | Approved schema source implemented and documented as IN_PROGRESS; all named DDL choices explicitly answered. Database execution NOT RUN, old seed/verify incompatible and untouched, applications/Word/Git state preserved. No conclusion that the database has run successfully.

[19/11/2026 11:46] | SESSION_START | database-schema | Read actual approved schema/plan and stale seed/tests; implement seed.sql, parameterized queries.sql, verify.sql and negative-cases.md; check PostgreSQL tools and isolate a new test database before any SQL; preserve existing Word and Git state.
[19/11/2026 11:46] | DECISION | database-schema | User authorizes fixture/query/verification work and execution only on a clearly identified fresh test DB; no functions/triggers as test helpers, no application changes or database/schema deletion; A constraints/B queries/C app transactions/D integration remain distinct.

[19/11/2026 12:04] | PLAN_UPDATED | database-schema | Iteration 5 adds requested queries.sql/negative-cases.md before editing and activates fixture/verification work; A/B/C/D separated; no functions/triggers, no important redesign, no application/Git mutations.
[19/11/2026 12:04] | VERIFIED | database-schema | Environment: sandbox Docker access denied; approved outside-sandbox read succeeds. Existing chat-postgres publishes 127.0.0.1:5432; psql/server 17.11 (170011), role chat_user has create-DB/superuser flags. Metadata read on maintenance postgres only; business chat_system not queried.
[19/11/2026 12:04] | CODE_START | database-schema | Begin deterministic approved-model fixtures, canonical parameterized visibility queries and isolated A/B/C tests; fake cryptographic bytes are DB fixtures only.

[19/11/2026 12:25] | VERIFIED | database-schema | Created fresh test DB jcs_schema_test_20261119_120407_2ed14e owned by chat_user on chat-postgres a0786fdd6fe1, published 127.0.0.1:5432, PostgreSQL/psql 17.11. Empty public inventory verified before schema; execution uses container Unix socket /var/run/postgresql:5432. Business chat_system not queried; no database/schema deleted.
[19/11/2026 12:25] | FILE_MODIFIED | database-schema | Replaced seed.sql/verify.sql for approved model and created queries.sql: deterministic fake-password/crypto fixtures, Vietnam month boundaries, stable rejoin/epoch/device history, social/spam cases and nine parameterized queries with shared message visibility. No real authentication or E2EE claim.
[19/11/2026 12:25] | VERIFIED | database-schema | schema then seed then nine query PREPAREs succeeded on the named test DB. verify.sql PASS A=48 catalog/constraint checks, B=40 actual query assertions, C=11 rollback-only SQL contract simulations; D=1 NOT RUN real integration. Full 15-table plus identity-sequence fingerprint unchanged after outer rollback. Application implementation and concurrent committed races are not established by these results.

[19/11/2026 12:33] | FILE_CREATED | database-schema | script/tests/negative-cases.md: exact target/run instructions, A00-A47 SQLSTATE/constraint catalogue, B01-B40 ordered query expectations, C01-C11 rollback-only contracts and D NOT RUN handoff; committed two-session races explicitly NOT RUN.
[19/11/2026 12:33] | FILE_MODIFIED | database-schema | Synchronized plan.md, database-schema.md and design-baseline.md with actual isolated execution/catalog/fixture/query results and partial V1-V11 criteria; preserved approved model/answers and iterations 1-4. schema.sql changed factual header comments only; no DDL design change.
[19/11/2026 12:33] | VERIFIED | database-schema | EXPLAIN (ANALYZE, BUFFERS) executed successfully for group-history q_chat_messages, q_friend_counts and q_activity_monthly on tiny test fixtures; observed index paths for history/monthly and reasonable sequential scans for eight friendship edges; no production performance claim.
[19/11/2026 12:33] | BUG_FOUND | database-schema | Final source/doc review found a trailing blank line at verify.sql EOF and two negative-case unread cells incorrectly labelled null when unread was not asserted; query ACL header also grouped UserApp Q08 with admin queries.
[19/11/2026 12:33] | BUG_FIXED | database-schema | Removed trailing blank, labelled unread cells not asserted, and clarified Q02-Q07 admin, Q08 UserApp and Q09 appropriate admin/group authority; no SQL query semantics changed.

[19/11/2026 12:36] | FILE_CREATED | database-schema | script/queries.sql created earlier in this session: nine typed session PREPARE statements with exact fixture examples; this entry explicitly records creation separately from seed/verify modifications.
[19/11/2026 12:36] | BUG_FOUND | database-schema | Final inline source checker initially rejected pre-existing work-log trailing whitespace because it checked the entire append-only historical file; no new SQL failure or history mutation occurred.
[19/11/2026 12:36] | BUG_FIXED | database-schema | Scoped whitespace checks to changed sources and used exact historical-prefix/tracker comparisons for work-log; preserved old whitespace/history. Final source/preservation checker PASS.
[19/11/2026 12:36] | VERIFIED | database-schema | Final verify.sql rerun on exact isolated target again PASS A48/B40/C11 SQL demonstrations, D1 NOT RUN, complete row/sequence fingerprint unchanged. No schema/seed rerun or business DB execution. Remaining V boundary cases, committed concurrency and real application/crypto integration explicitly NOT RUN.
[19/11/2026 12:36] | VERIFIED | database-schema | Final source review PASS: nine authorized changed paths only, DDL identical after stripping comments, approved dictionary/ERD/FK/index/transaction matrix and iterations 1-4 preserved, Word SHA256/branch fix/db/HEAD unchanged, nine queries/seven feature sections/relative links valid; historical log prefix preserved with only matching tracker/phase changes. git diff --check clean.
[19/11/2026 12:36] | CODE_DONE | database-schema | Requested seed/queries/verify/negative-case sources and documentation delivered; Plan/Code/Doc complete, Verified in progress because broader criteria/concurrency/integration remain incomplete; no full feature completion claim.
[19/11/2026 12:36] | COMMIT_REMINDER | database-schema | After complete feature verification, make a separate commit: feat(database-schema): align PostgreSQL schema with confirmed chat requirements; include plan/feature/log. No commit/push/merge/reset performed.
[19/11/2026 12:36] | SESSION_END | database-schema | SQL fixture/query/test phase delivered and executed only in fresh jcs_schema_test_20261119_120407_2ed14e, PostgreSQL17.11; IN_PROGRESS acceptance, A/B/C SQL results PASS and D/concurrency NOT RUN. Applications, business data, Word and Git state preserved; test database retained, no database/schema deleted.

[19/11/2026 13:52] | SESSION_START | database-schema | Final review against actual approved plan/decisions, Word source, committed SQL/tests and recorded new-schema execution evidence. Current fix/db HEAD2971bb46f93ba7fbc51b9cedd8cf56f0ab2b7254 has clean tracked files; pre-existing untracked Word retained. Review/update only plan, feature doc, baseline and work-log; no unnecessary SQL rerun or commit/push/merge.

[19/11/2026 13:56] | PLAN_UPDATED | database-schema | Iteration 6 restricts final review edits to four requested docs, preserves decisions/iterations 1-5 and unchanged SQL evidence, separates required pending DB acceptance from downstream D integration, and records Minh exact requested commit message without committing.
[19/11/2026 13:56] | VERIFIED | database-schema | Reviewed actual Word OOXML content and explicit overrides, implementation diff aaaffba..2971bb4 (nine approved paths), schema/seed/queries/verify/negative-case sources and recorded 12:25/12:36 new-model evidence. No new DDL-affecting choice found; no old-schema/UI PASS reused or runtime rerun performed.
[19/11/2026 13:56] | BUG_FOUND | database-schema | Review tooling: a read-only PowerShell command rejected Bash-style brace path syntax; a plan patch used mismatched context and was rejected atomically. Neither operation changed SQL or other work.
[19/11/2026 13:56] | BUG_FIXED | database-schema | Repeated source reads with explicit PowerShell-compatible paths and inserted iteration 6 using the actual FINAL RESULT heading; preserved existing plan history. Clarified implemented must_change_password storage instead of stale proposed wording.

[19/11/2026 14:01] | FILE_MODIFIED | database-schema | plan.md: iteration 6 final review/four-doc boundary, preserved approved answers/history, explicit required DB acceptance gate versus downstream D handoff and exact requested future commit message. IN_PROGRESS retained; no criterion downgraded to force DONE.
[19/11/2026 14:01] | FILE_MODIFIED | database-schema | database-schema.md: actual delivered files/tables/constraints/psql execution/evidence/limits, bounded C04/C10/C11 claims, consumer duties and exact read-only README/use-case/UI synchronization list; no placeholder/template directions retained.
[19/11/2026 14:01] | FILE_MODIFIED | database-schema | design-baseline.md: preserved all approved dictionaries/ERDs/FKs/indexes and added final source/evidence provenance plus C1-C14/Q/O/R/S1 decision-to-storage/consumer traceability; opaque metadata not represented as functioning cryptography.
[19/11/2026 14:01] | NOTE | database-schema | External handoff only: README architecture/create_db/AI-log guidance and use-case K3/K4/M2/M7/M8/BR13/BR14/UC28/41 conflict with later decisions; CreateGroupController MemberPicker(3) still requires three others instead of approved two. FriendStatsView already labels only-level-two correctly. External docs/UI left unchanged; consumer integration remains unimplemented.
[19/11/2026 14:01] | DECISION | database-schema | No new DDL-affecting selection needed. Retain actual Q1=B/Q2=A/Q3=B/Q4=A/R1=B/R2=A, O1-O4/Q8-A/S1; required V2/V4-V9 boundary/concurrency/activation/ignore contracts remain PARTIAL/NOT RUN. Existing A48/B40/C11 are prior new-model outcomes; SQL unchanged, so no runtime rerun.

[19/11/2026 14:03] | BUG_FOUND | database-schema | Inline review validator first failed before checking files because PowerShell native argument handling stripped quotes from embedded JSON passed to node -e; this was tooling-only, not SQL/test failure.
[19/11/2026 14:03] | BUG_FIXED | database-schema | Sent the same validator through UTF-8 standard input to Node; all assertions PASS without changing protected sources or creating a helper file.
[19/11/2026 14:03] | VERIFIED | database-schema | Final review static PASS: exactly four authorized docs changed; SQL/seed/queries/verify/negative-cases/Word/README/use-case SHA256 unchanged; fix/db/HEAD2971bb4 unchanged; implementation diff has nine approved paths; iterations1-5, actual answer audit and baseline ERD/dictionary/FK/index/transaction/decision definitions preserved; historical log append-only with matching phase note only.
[19/11/2026 14:03] | VERIFIED | database-schema | Source counts match docs: 15 tables/109 columns/15 PK/6 table UNIQUE/33 RESTRICT immediate FKs/46 local CHECK/36 explicit indexes (8 unique); no prohibited business helpers/extension/DB-schema deletion or SELECT in DDL. Source has nine PREPAREs and exact 48/40/11/1 A/B/C/D IDs; seven feature sections/no unfilled template text/relative links valid; git diff --check clean. Static review only, no database command or test rerun.
[19/11/2026 14:03] | FILE_MODIFIED | database-schema | work-log.md appended review actions/outcomes and updated database-schema current-phase note only; Plan/Code/Doc stay complete, Verified in progress and Committed unconfirmed. Required in-scope acceptance NOT RUN prevents DONE independently of downstream integration.
[19/11/2026 14:03] | COMMIT_REMINDER | database-schema | Minh requested separate commit message: feat(database-schema): redesign PostgreSQL schema for approved decisions; include plan/feature/work-log. No commit/push/merge/reset performed.
[19/11/2026 14:03] | SESSION_END | database-schema | Final review and four-document handoff complete; feature remains IN_PROGRESS with required V2/V4-V9 acceptance incomplete. Prior new-model A48/B40/C11 PASS retained with bounded claims, D NOT RUN; no new DDL decision required. SQL/application/external sources/Word/previous logs/approval history/Git state preserved; no runtime rerun.

### [20/11/2026]
[20/11/2026 19:03] | SESSION_START | ui-username-group-size | Align screens with DB username rule ^[A-Za-z0-9_]{3,30}$ (case-insensitive) and group minimum of 3 people including creator
[20/11/2026 19:03] | PLAN_CREATED | ui-username-group-size | Created docs/ai/ui-username-group-size/plan.md - rename dotted sample usernames to _, fix S02/S11a hints, D01 minPicked 3->2
[20/11/2026 19:03] | QUESTION | ui-username-group-size | Asked user: "tối đa 3 người tính cả admin" vs DB "at least 3 including creator"; plan assumes minimum
[20/11/2026 19:08] | PLAN_APPROVED | ui-username-group-size | User approved the plan; answered Q1: minimum 3 people including creator (creator + 2), no maximum, D04 stays >= 1
[20/11/2026 19:08] | CODE_START | ui-username-group-size | Started renaming sample usernames and fixing hints/D01 minimum
[20/11/2026 19:08] | FILE_MODIFIED | ui-username-group-size | src/user/.../sample/SampleData.java, src/admin/.../sample/SampleData.java - usernames '.' -> '_' (emails unchanged); user GROUP_PICKED reduced to 2 people
[20/11/2026 19:08] | FILE_MODIFIED | ui-username-group-size | LoginView.fxml, RegisterView.fxml, ProfileView.fxml, ChatView.fxml, ResetPasswordDialog.fxml - username texts '.' -> '_'
[20/11/2026 19:08] | BUG_FOUND | ui-username-group-size | Dotted-username sed also changed an.nguyen@gmail.com in ProfileView.fxml and RegisterView.fxml
[20/11/2026 19:08] | BUG_FIXED | ui-username-group-size | Restored both emails to an.nguyen@gmail.com
[20/11/2026 19:09] | PLAN_UPDATED | ui-username-group-size | Iteration 1: verification grep found kevin.tran in ReportSpamDialog.fxml and dotted names in two admin SampleData comments; S11a hint needs wrapText in UserFormDialog.fxml
[20/11/2026 19:09] | FILE_MODIFIED | ui-username-group-size | RegisterView.fxml - hint: letters, digits and _ only, case-insensitive; ReportSpamDialog.fxml - kevin_tran
[20/11/2026 19:09] | FILE_MODIFIED | ui-username-group-size | UserFormController.java - usernameHint shows the rule in add mode and "Không đổi được." in edit mode; UserFormDialog.fxml - wrapText on usernameHint
[20/11/2026 19:09] | FILE_MODIFIED | ui-username-group-size | CreateGroupController.java - MemberPicker minimum 3 -> 2; CreateGroupDialog.fxml - subtitle "ít nhất 3 người, tính cả bạn"; NavigationTest.java - D31 comment
[20/11/2026 19:09] | DECISION | ui-username-group-size | Hint says usernames are not case-sensitive because uniqueness/login use lower(username) (users_username_ci_uidx); supersedes old F-01 wording
[20/11/2026 19:10] | CODE_DONE | ui-username-group-size | Implementation finished
[20/11/2026 19:10] | VERIFIED | ui-username-group-size | ./mvnw -B -q test: user 29/29, admin 23/23 PASS (criteria 3, 4)
[20/11/2026 19:10] | VERIFIED | ui-username-group-size | Grep of sample record usernames and FXML: none outside ^[A-Za-z0-9_]{3,30}$ (criterion 1 PASS); 20 screenshots regenerated, S02/S11a/S11b/D01/D02 reviewed (criterion 2 PASS)
[20/11/2026 19:10] | NOTE | ui-username-group-size | docs/ai/ui-align-decisions plan/feature docs still say D31 creator + 3; historical docs left unchanged
[20/11/2026 19:11] | DOC_CREATED | ui-username-group-size | Created docs/ai/ui-username-group-size/ui-username-group-size.md
[20/11/2026 19:11] | COMMIT_REMINDER | ui-username-group-size | Reminded user: feat(ui-username-group-size): align usernames and group minimum with DB rules
[20/11/2026 19:11] | SESSION_END | ui-username-group-size | Done: usernames follow DB regex on all screens, hints state the rule, D01 needs creator + 2; tests and screenshots updated; no commit made

[20/11/2026 19:18] | SESSION_START | docs-db-rule-sync | Sync docs with DB username/group-size rules and restructure docs/ into frontend/backend/database
[20/11/2026 19:18] | PLAN_CREATED | docs-db-rule-sync | Created docs/ai/docs-db-rule-sync/plan.md - update use-case BR-01/BR-09/M19/UC-22 and add superseded notes to historical feature docs
[20/11/2026 19:18] | PLAN_CREATED | docs-restructure | Created docs/ai/docs-restructure/plan.md - git mv screens->frontend, reports/research_notes->database, brief->general, add backend; update links and ScreenshotTool path
[20/11/2026 19:18] | QUESTION | docs-restructure | Asked user: rule.md Rule 6 requires docs/ai; keep docs/ai or split feature folders by layer (rule change)? Where do general docs go?
[20/11/2026 19:18] | QUESTION | docs-db-rule-sync | Asked user: "các điểm khác liên quan" = only username/group-size rules, or full use-case sync with all DB decisions?
[20/11/2026 19:24] | PLAN_APPROVED | docs-db-rule-sync | User approved; Q1 answered: only username + group-size rules; AI to commit each feature (no push)
[20/11/2026 19:24] | PLAN_APPROVED | docs-restructure | User approved; Q1: split feature folders into docs/<area>/ai and update rule.md; Q2: course brief stays at docs root
[20/11/2026 19:24] | COMMIT_REMINDER | ui-username-group-size | At user's request AI committed 3039631 feat(ui-username-group-size): align usernames and group minimum with DB rules (branch fix_FE_v2, not pushed; target/ files left unstaged)
[20/11/2026 19:24] | CODE_START | docs-db-rule-sync | Started documentation sync
[20/11/2026 19:24] | FILE_MODIFIED | docs-db-rule-sync | docs/ai/requirements-analysis/use-case-specification.md - BR-01 3-30 [A-Za-z0-9_] case-insensitive; BR-09/M19 >=3 incl. creator; UC-22 step 4 >=2 others
[20/11/2026 19:24] | FILE_MODIFIED | docs-db-rule-sync | ui-align-decisions plan.md/ui-align-decisions.md - superseded notes on D8/D31; database-schema.md - resolved note on CreateGroupController handoff; ui-username-group-size.md - removed stale known issue
[20/11/2026 19:24] | VERIFIED | docs-db-rule-sync | grep: no old username/group rule in use-case spec; every remaining old-rule mention outside work-log/reports/research_notes is annotated - criteria 1-2 PASS
[20/11/2026 19:24] | NOTE | docs-db-rule-sync | Use-case spec still differs from DB on E2EE option, admin-only rename, closure, D38, activity; left unchanged per user's scope choice
[20/11/2026 19:24] | CODE_DONE | docs-db-rule-sync | Implementation finished
[20/11/2026 19:24] | DOC_CREATED | docs-db-rule-sync | Created docs/ai/docs-db-rule-sync/docs-db-rule-sync.md
[20/11/2026 19:24] | COMMIT_REMINDER | docs-db-rule-sync | AI commits at user's request: feat(docs-db-rule-sync): sync username and group-size rules in docs
[20/11/2026 19:28] | COMMIT_REMINDER | docs-db-rule-sync | At user's request AI committed 2c6d73b feat(docs-db-rule-sync): sync username and group-size rules in docs (not pushed)
[20/11/2026 19:28] | CODE_START | docs-restructure | Started moving docs folders
[20/11/2026 19:28] | FILE_MODIFIED | docs-restructure | git mv docs/screens -> docs/frontend/screens; docs/ai/ui-user-screens, ui-admin-screens, ui-align-decisions, ui-username-group-size -> docs/frontend/ai/; docs/ai/database-schema -> docs/database/ai/; docs/reports, docs/research_notes -> docs/database/
[20/11/2026 19:28] | FILE_CREATED | docs-restructure | docs/backend/.gitkeep
[20/11/2026 19:28] | BUG_FOUND | docs-restructure | First link rewrite dropped the './' prefix of unchanged links (e.g. ./plan.md -> plan.md) and the path-rename pass also rewrote the 'Current' column of docs-restructure/plan.md
[20/11/2026 19:28] | BUG_FIXED | docs-restructure | Restored moved md contents from the index, kept links whose target is unchanged, re-ran; restored plan old-path column by hand and removed a duplicated '| MOVE |' cell
[20/11/2026 19:28] | FILE_MODIFIED | docs-restructure | 20 markdown files - relative links recomputed and docs/... mentions renamed; research_notes user_tai_khoan.md 3 workspace-style links renamed by hand
[20/11/2026 19:28] | FILE_MODIFIED | docs-restructure | .agent/rules/rule.md - <feature-dir> rule (docs/<area>/ai/<feature> or docs/ai/<feature>), Rule 6 tree, templates/ -> _template/; _template/*.md copy-to paths; work-log header rule 3 and template entries
[20/11/2026 19:28] | DECISION | docs-restructure | Fixed rule.md 'docs/ai/templates/' -> 'docs/ai/_template/' (NOTE 08/11/2026) since those lines were rewritten for the new layout
[20/11/2026 19:28] | FILE_MODIFIED | docs-restructure | README.md docs/ tree; user/admin ScreenshotTool.java default output ../../docs/frontend/screens/<app>
[20/11/2026 19:28] | VERIFIED | docs-restructure | Link check: no new broken links (459 pre-existing workspace-style links in 2 research notes unchanged); stale-path grep clean outside old log entries and the plan; mvnw test user 29/29 admin 23/23; ScreenshotTool writes byte-identical PNGs to docs/frontend/screens - criteria 1-4 PASS
[20/11/2026 19:28] | NOTE | docs-restructure | README/rule.md still list script/create_db.sql (real: schema.sql, seed.sql, queries.sql); left unchanged, already in database-schema handoff
[20/11/2026 19:28] | CODE_DONE | docs-restructure | Implementation finished
[20/11/2026 19:28] | DOC_CREATED | docs-restructure | Created docs/ai/docs-restructure/docs-restructure.md
[20/11/2026 19:28] | COMMIT_REMINDER | docs-restructure | AI commits at user's request: feat(docs-restructure): split docs into frontend, backend and database
[20/11/2026 19:28] | SESSION_END | docs-restructure | Three features committed (ui-username-group-size, docs-db-rule-sync, docs-restructure); nothing pushed; target/ build outputs left unstaged

[20/11/2026 20:19] | SESSION_START | db-fe-conflict-fix | Final DB <-> FE <-> Part 3 (D1-D43) conflict check on main 4e17308, then fix approved items
[20/11/2026 20:19] | FILE_CREATED | db-fe-conflict-fix | docs/ai/db-fe-conflict-fix/diff.md - approved conflict list A1-A5, B1-B3, C1-C5, E1-E6 (Vietnamese)
[20/11/2026 20:19] | PLAN_CREATED | db-fe-conflict-fix | Created docs/ai/db-fe-conflict-fix/plan.md - repo cleanup E1-E5, FE fixes A3/A4/B1-B3/C4, doc fixes A2/C3/C5, Part 3 Claude Doc fixes A1/A2/A4/A5/C1/C2
[20/11/2026 20:19] | PLAN_APPROVED | db-fe-conflict-fix | User approved diff.md: delete section E files, fix conflicts, add FE gaps; user makes the commit
[20/11/2026 20:19] | DECISION | db-fe-conflict-fix | No schema change: A5 reason stays optional text with labels joined by "; ", C3 fixed in design-baseline; E6 branch deletion left to the user (outward-facing git)
[20/11/2026 20:19] | QUESTION | db-fe-conflict-fix | Assumptions recorded in plan section 4 (diff.md placement, editing the shared Part 3 doc, A5 format, A4 display-only, .gitkeep for Rule 6 folders, A3 must_change_password deferred)
[20/11/2026 20:19] | CODE_START | db-fe-conflict-fix | Started repository cleanup and FE fixes
[20/11/2026 20:23] | FILE_MODIFIED | db-fe-conflict-fix | E1: git rm -r --cached src/admin/target src/common/target src/user/target (52 files untracked, kept on disk); E5: .gitignore trimmed to logs/.env/Java block
[20/11/2026 20:23] | FILE_MODIFIED | db-fe-conflict-fix | E2/E3: deleted 3 docs/database/reports/*.md and 4 research_notes/Xung đột màn hình và CSDL/*.md (old schema); E4: deleted src/admin, src/user, script, docs/ai/_template .gitkeep
[20/11/2026 20:23] | FILE_CREATED | db-fe-conflict-fix | docs/database/reports/.gitkeep, docs/database/research_notes/.gitkeep - keep Rule 6 folders
[20/11/2026 20:23] | FILE_MODIFIED | db-fe-conflict-fix | A3: ResetPasswordDialog.fxml email CheckBox removed, ResetPasswordController javadoc; A4: GroupChatView.fxml hidden closedNote, GroupsView.fxml + GroupsController 'Trạng thái' column and closed date, admin SampleData GroupRow.closed (Nhóm học CTDL closed 06/11, 0 admins)
[20/11/2026 20:23] | FILE_MODIFIED | db-fe-conflict-fix | B1: UsersView.fxml and SpamView.fxml hidden kickFailedNote with 'Thử lại'; B2: LoginView/AdminLoginView credentials -> promptText; B3: AdminLoginView footer 'CSDL localhost:5432'; C4: GroupRow and SEARCH_USERS javadocs
[20/11/2026 20:23] | VERIFIED | db-fe-conflict-fix | ./mvnw -B -q test: user 29/29, admin 23/23 PASS; git status shows only the 52 staged target untracking entries after the run (criterion 1 PASS)
[20/11/2026 20:23] | VERIFIED | db-fe-conflict-fix | ScreenshotTool: S01, S10, S11c, S13 regenerated and reviewed (prompts, DB footer, no email checkbox, one 'Đã đóng' row); S05/S11/S14 unchanged because the new notes are hidden (criterion 4 PASS)
[20/11/2026 20:25] | FILE_MODIFIED | db-fe-conflict-fix | A2/C3: docs/database/design-baseline.md - two 'no D40' sentences now say D40 matches section 9.6; remote_ip purpose 'no screen shows it'
[20/11/2026 20:25] | FILE_MODIFIED | db-fe-conflict-fix | C5: use-case-specification.md - K4 note, M8/M14/M16/M18, BR-05/BR-14, UC-06 HĐK, report reasons, UC-20/21/22/23/24/27, UC-28 rewritten for mandatory E2EE, UC-36/37/39/40/41/45, section 8 item 3
[20/11/2026 20:25] | FILE_MODIFIED | db-fe-conflict-fix | C5: ui-align-decisions.md section 4 resolved notes (spam reason/status, app_open_events gone, must_change_password); README.md backend row (server.jar, ServerSocket, JSON lines)
[20/11/2026 20:25] | VERIFIED | db-fe-conflict-fix | grep: no 'Do not invent a D40', no IP in BR-05/UC-37/UC-39, every 'server giữ khóa' carries a 20/11 update note, no 'chưa thống nhất' in README tech table (criterion 5 PASS)
[20/11/2026 20:27] | FILE_MODIFIED | db-fe-conflict-fix | Claude Doc 'Đồ án Java – Hệ thống Chat' section 3 (rev 155->156): D3, D4, D7, D14, D15, D18, D26, D31, D33, D34, D35, D36, D37, D40 (2 bullets), D42 cells aligned with schema
[20/11/2026 20:27] | VERIFIED | db-fe-conflict-fix | Update ack shows all 16 cells rewritten with code marks kept (criterion 6 PASS); criterion 2 PASS by listing deleted paths and .gitignore
[20/11/2026 20:27] | NOTE | db-fe-conflict-fix | Claude Doc outside section 3 still stale (SD7/SD9 group search and member rename, RSA model note, open question 9 on E2EE); left unchanged, request covered Part 3
[20/11/2026 20:27] | CODE_DONE | db-fe-conflict-fix | Implementation finished
[20/11/2026 20:27] | DOC_CREATED | db-fe-conflict-fix | Created docs/ai/db-fe-conflict-fix/db-fe-conflict-fix.md; plan.md status DONE
[20/11/2026 20:27] | COMMIT_REMINDER | db-fe-conflict-fix | Reminded user: feat(db-fe-conflict-fix): resolve DB, FE and Part 3 conflicts and remove stale files (deletions/untracking already staged; user commits)
[20/11/2026 20:27] | SESSION_END | db-fe-conflict-fix | All approved items fixed, tests 29/29 + 23/23 PASS, 4 screenshots regenerated, no commit made, E6 branches left to the user
[20/11/2026 20:34] | SESSION_START | report-v1-sync | Final check of the V1 report (Google Doc BaoCao_V1_Mau) and the analysis doc outside Part 3 against main 8a5016d
[20/11/2026 20:34] | PLAN_CREATED | report-v1-sync | Created docs/ai/report-v1-sync/plan.md - replaceAllText for wrong phrases, guarded batches for fact cells and new rows, targeted Claude Doc updates
[20/11/2026 20:34] | PLAN_APPROVED | report-v1-sync | User asked to check and fix the report and allowed edits outside Part 3; assumptions in plan section 4 (facts only, Minh's chapter 4 authoring left to Minh)
[20/11/2026 20:34] | CODE_START | report-v1-sync | Started report edits
[20/11/2026 20:37] | NOTE | db-fe-conflict-fix | User committed the feature as 8a5016d on main; tracker Committed set to done
[20/11/2026 20:37] | FILE_MODIFIED | report-v1-sync | Google Doc BaoCao_V1_Mau batch 1 (23 replaceAllText, all matched): 1.4 server/admin bullets (AdminApp over JDBC), create_db.sql -> schema.sql (4x), seed/tests files, 4.1 facts, 4.5 data rows (no IP, no last_seen, no delivered/seen, E2EE keys), 4.6 note, 4.7 content, S11-D2 no email, S13 status column, appendix B script files, C.1 row 6 path
[20/11/2026 20:37] | FILE_MODIFIED | report-v1-sync | Google Doc batch 2 (42 guarded requests): PostgreSQL 17 in 1.3, Minh rows 4-5 product and date 19/11, 4.1 15 tables, 4.5 'Bảng đáp ứng' 14 cells, seed.sql psql line, 2 rows in table 2.2 and 3 rows in table C.1; batch 3 (22 guarded inserts) filled the new rows
[20/11/2026 20:37] | BUG_FOUND | report-v1-sync | Generated batch 2 sorted insertText before deleteContentRange at the same index, which would delete the inserted text
[20/11/2026 20:37] | BUG_FIXED | report-v1-sync | Sort key changed so the delete runs before the insert; checked the order before sending; nothing wrong was sent
[20/11/2026 20:37] | VERIFIED | report-v1-sync | Fresh read + docs_index outline: 0 matches for create_db, 'địa chỉ IP', last_seen, 'Cờ nhóm mã hóa', 'qua email người dùng', 'duy nhất truy cập', sample_data, 'mã hóa khi lưu'; filled cells correct and not bold (criteria 1-2 PASS)
[20/11/2026 20:37] | NOTE | report-v1-sync | 4 embedded screenshots are outdated (S01 Hình 5.1, S10 Hình 5.16, S11-D2 Hình 5.19, S13 Hình 5.21); Docs API cannot upload local images, user replaces them by hand
[20/11/2026 20:43] | FILE_MODIFIED | report-v1-sync | Claude Doc rev 156->177 (43 ops): section 4 group commands; UC29 JavaFX chart; SD1/SD2/SD4/SD5/SD6/SD7/SD8/SD12 schema names, both-way block, no logout_time/IP, admin audit/ACK; SD9/SD10/SD11 diagrams and lists rewritten for creator+2, admin-only rename, epochs/grants; table 7.1 = 15 schema tables; 7.2/7.3/8/9 items
[20/11/2026 20:43] | VERIFIED | report-v1-sync | Claude Doc search: is_encrypted 0, 'không mã hóa' 0, '_keys' only GET_MEMBER_KEYS; table 7.1 view shows 15 rows matching schema.sql (criterion 3 PASS)
[20/11/2026 20:43] | NOTE | report-v1-sync | Section 1 prompt (Swing/MySQL) and Part 3 option columns kept as historical record; report chapter 4 sections 4.2-4.4, 4.6 left to Minh
[20/11/2026 20:43] | CODE_DONE | report-v1-sync | Implementation finished
[20/11/2026 20:43] | DOC_CREATED | report-v1-sync | Created docs/ai/report-v1-sync/report-v1-sync.md; plan.md status DONE
[20/11/2026 20:43] | COMMIT_REMINDER | report-v1-sync | Reminded user: feat(report-v1-sync): align V1 report and analysis doc with the current project
[20/11/2026 20:43] | SESSION_END | report-v1-sync | Report and analysis doc aligned with main 8a5016d; 4 outdated screenshots to replace by hand; no commit made

### [29/11/2026]
[29/11/2026 19:37] | SESSION_START | socket-client | Start V2 frontend work for Trang: overview of all V2 tasks agreed with user; group 1 (overdue, mock-able) first, starting with socket-client on branch feature/socket-client
[29/11/2026 19:37] | VERIFIED | global | Baseline on main 3e2258b: ./mvnw -q -o verify exit 0 (common, user, admin incl. FxmlLoadTest and NavigationTest)
[29/11/2026 19:37] | QUESTION | socket-client | Asked user how to handle protocol envelope owned by Minh (common/protocol); user chose to wait for Minh, so TcpServerConnection is deferred and only wire-format-independent parts are planned
[29/11/2026 19:37] | PLAN_CREATED | socket-client | Created docs/frontend/ai/socket-client/plan.md - AppConfig, javafx optional in common, ServerConnection interface, MockServerConnection, AppSession; TCP class deferred
[29/11/2026 19:37] | QUESTION | socket-client | Plan assumptions 2-5 sent for review: String command type until MessageType exists, defaults when config.properties missing, chat.mock=false fails fast until TCP exists, ServerException keeps String code

[29/11/2026 19:45] | QUESTION | socket-client | User asked who owns config.example.properties and the .gitignore entry; answered Minh per roadmap (26/11 [M]), AppConfig reader stays with Trang
[29/11/2026 19:45] | PLAN_APPROVED | socket-client | User approved the plan incl. assumptions 2-5; commit under user's name, push branch without opening a PR
[29/11/2026 19:45] | CODE_START | socket-client | Started src/common/pom.xml, AppConfig, ServerConnection, ServerException, MockServerConnection, AppSession

[29/11/2026 19:48] | FILE_MODIFIED | socket-client | src/common/pom.xml - javafx-controls optional, junit-jupiter test dependency
[29/11/2026 19:48] | FILE_CREATED | socket-client | src/common/src/main/java/com/chatapp/common/config/AppConfig.java
[29/11/2026 19:48] | FILE_CREATED | socket-client | src/common/src/test/java/com/chatapp/common/config/AppConfigTest.java
[29/11/2026 19:48] | FILE_CREATED | socket-client | src/user/src/main/java/com/chatapp/user/net/ServerConnection.java, ServerException.java, MockServerConnection.java
[29/11/2026 19:48] | FILE_CREATED | socket-client | src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java
[29/11/2026 19:48] | FILE_CREATED | socket-client | src/user/src/main/java/com/chatapp/user/AppSession.java
[29/11/2026 19:48] | FILE_MODIFIED | socket-client | src/user/src/main/java/com/chatapp/user/UserApp.java - open AppSession on start, close on stop
[29/11/2026 19:48] | DECISION | socket-client | AppConfig fails fast when -Dchat.config points to a missing file instead of silently using defaults
[29/11/2026 19:48] | CODE_DONE | socket-client | Implementation finished (TCP connection deferred until Minh's protocol envelope)
[29/11/2026 19:48] | VERIFIED | socket-client | ./mvnw -q -o verify exit 0: AppConfigTest 6/6, MockServerConnectionTest 5/5, user FxmlLoadTest 21, NavigationTest 8, admin tests pass (criteria 1-3 PASS)
[29/11/2026 19:48] | VERIFIED | socket-client | dependency:tree -pl src/common shows javafx-controls (optional) (criterion 4 PASS)
[29/11/2026 19:48] | BUG_FOUND | socket-client | Manual launch from classpath failed: 'JavaFX runtime components are missing', then NoClassDefFoundError AppConfig from stale common jar in ~/.m2
[29/11/2026 19:48] | BUG_FIXED | socket-client | Not a code bug: relaunched with JavaFX on --module-path and src/common/target/classes first on the classpath
[29/11/2026 19:48] | VERIFIED | socket-client | UserApp with chat.mock=true ran 12 s without exception; without config start failed with IllegalStateException asking for chat.mock=true (criterion 5 PASS)
[29/11/2026 19:48] | DOC_CREATED | socket-client | Created docs/frontend/ai/socket-client/socket-client.md; plan.md status DONE
[29/11/2026 19:48] | COMMIT_REMINDER | socket-client | Commit made for user: feat(socket-client): add AppConfig, ServerConnection and mock server for UserApp
[29/11/2026 19:48] | SESSION_END | socket-client | socket-client round 1 done on feature/socket-client and pushed without PR per user; next: auth-ui on top of this branch

[29/11/2026 19:53] | SESSION_START | auth-ui | Start auth-ui round 1 (S01, S02, logout, FORCE_LOGOUT) on branch feature/auth-ui created from feature/socket-client
[29/11/2026 19:53] | PLAN_CREATED | auth-ui | Created docs/frontend/ai/auth-ui/plan.md - AuthApi + AuthRules + ErrorText + MockAuth, AppSession current user and session watching, S01/S02/logout wiring
[29/11/2026 19:53] | QUESTION | auth-ui | Plan assumptions sent for review: own records in AuthApi until AuthDto exists, roadmap error codes, CONFLICT message names the field, mock accounts an_nguyen (active) and cuong_le (locked)

[29/11/2026 19:58] | PLAN_APPROVED | auth-ui | User approved the plan; asked to keep the flagged points in mind (payload names isolated in AuthApi/MockAuth, CONFLICT field detection in one place, NavigationTest change limited to entering the main window)
[29/11/2026 19:58] | CODE_START | auth-ui | Started AuthRules, ErrorText, AuthApi, MockAuth, AppSession user/session watching, S01/S02/logout wiring

[29/11/2026 20:01] | BUG_FOUND | auth-ui | ./mvnw verify: FxmlLoadTest and NavigationTest failed 'IllegalState Toolkit already initialized' because AuthApiTest started JavaFX first
[29/11/2026 20:01] | PLAN_UPDATED | auth-ui | Iteration 1: AuthApiTest moved to package com.chatapp.user to reuse FxTestSupport start-up
[29/11/2026 20:01] | BUG_FIXED | auth-ui | AuthApiTest now calls FxTestSupport.startToolkit()/onFx; FxTestSupport unchanged

[29/11/2026 20:03] | FILE_CREATED | auth-ui | src/user/src/main/java/com/chatapp/user/api/AuthApi.java, AuthRules.java
[29/11/2026 20:03] | FILE_CREATED | auth-ui | src/user/src/main/java/com/chatapp/user/net/ErrorText.java, MockAuth.java
[29/11/2026 20:03] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/AppSession.java - MockAuth, current user, FORCE_LOGOUT/close handling
[29/11/2026 20:03] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/Navigator.java - showLogin(username, notice)
[29/11/2026 20:03] | FILE_MODIFIED | auth-ui | LoginController.java, RegisterController.java, MainController.java - real login, register validation and logout
[29/11/2026 20:03] | FILE_MODIFIED | auth-ui | LoginView.fxml (notice box, loginButton id), RegisterView.fxml (sample values to prompts, new error labels, registerButton id)
[29/11/2026 20:03] | FILE_CREATED | auth-ui | src/user/src/test/java/com/chatapp/user/api/AuthRulesTest.java, src/user/src/test/java/com/chatapp/user/AuthApiTest.java
[29/11/2026 20:03] | FILE_MODIFIED | auth-ui | src/user/src/test/java/com/chatapp/user/NavigationTest.java - mock session, enterMain() instead of clicking login, auth test checks empty-field message
[29/11/2026 20:03] | CODE_DONE | auth-ui | Round 1 implementation finished on the mock
[29/11/2026 20:03] | VERIFIED | auth-ui | ./mvnw -q -o verify exit 0: AuthRulesTest 5/5, AuthApiTest 10/10, FxmlLoadTest 21, NavigationTest 8, admin tests pass (criteria 1-3 PASS)
[29/11/2026 20:03] | VERIFIED | auth-ui | Temporary probe drove S01/S02/logout on the mock: steps a-f and S02 validation all PASS; probe file deleted, not committed (criterion 4 PASS)
[29/11/2026 20:03] | DOC_CREATED | auth-ui | Created docs/frontend/ai/auth-ui/auth-ui.md; plan.md status DONE
[29/11/2026 20:03] | COMMIT_REMINDER | auth-ui | Commit made for user: feat(auth-ui): wire login, register and logout screens to AuthApi on the mock server
[29/11/2026 20:03] | SESSION_END | auth-ui | auth-ui round 1 done on feature/auth-ui (stacked on feature/socket-client), pushed without PR; next: friend-ui

[29/11/2026 20:21] | SESSION_START | friend-ui | Start friend-ui (S06 4 tabs, S07, D05) on branch feature/friend-ui created from feature/auth-ui; protocol round 1 from Minh still pending, work on MockServerConnection
[29/11/2026 20:21] | PLAN_CREATED | friend-ui | Created docs/frontend/ai/friend-ui/plan.md - FriendApi + FriendRules + MockFriends from SampleData, offPush on ServerConnection, ConfirmController runs an action, S06/S07 wired, reload lists after each action
[29/11/2026 20:21] | QUESTION | friend-ui | Asked user: no cancel-request command in protocol round 1; plan uses temporary FRIEND_REQUEST_CANCEL {userId} to raise with Minh; plus assumptions 1-8 in plan.md section 4

### [30/11/2026]

[30/11/2026 14:40] | PLAN_APPROVED | friend-ui | User approved the plan, including temporary FRIEND_REQUEST_CANCEL {userId} (to raise with Minh); assumptions 1-8 confirmed
[30/11/2026 14:40] | CODE_START | friend-ui | Start Step 1: FriendRules, FriendApi, MockFriends, offPush

[30/11/2026 14:52] | FILE_CREATED | friend-ui | src/user/src/main/java/com/chatapp/user/api/FriendApi.java, api/FriendRules.java, net/MockFriends.java
[30/11/2026 14:52] | FILE_MODIFIED | friend-ui | net/ServerConnection.java + net/MockServerConnection.java - offPush; AppSession.java - install MockFriends
[30/11/2026 14:52] | VERIFIED | friend-ui | Step 1: FriendRulesTest 4/4, FriendApiTest 8/8, MockServerConnectionTest 6/6 pass
[30/11/2026 14:52] | FILE_MODIFIED | friend-ui | ConfirmController.java (setOnConfirm/onConfirm), ConfirmDialog.fxml (#onConfirm), Navigator.java (buildConfirm/openConfirm with Runnable), ChatViews.java (confirm overloads, initials)
[30/11/2026 14:52] | FILE_MODIFIED | friend-ui | FriendsController.java, FriendsView.fxml - real S06; SearchUsersController.java, SearchUsersView.fxml - real S07
[30/11/2026 14:52] | DECISION | friend-ui | Relation.BLOCKED added so S07 shows people I blocked with a badge and no buttons (D18 one-way search, UC-09); S07 searches on Enter only because focus-lost search redrew rows under the click
[30/11/2026 14:52] | BUG_FOUND | friend-ui | FxmlLoadTest/ScreenshotTool load S06 without a session -> AppSession is not open; S06/S07 checks in NavigationTest would depend on test order because the class shares one mock session
[30/11/2026 14:52] | BUG_FIXED | friend-ui | FxTestSupport.openMockSession() used by FxmlLoadTest and ScreenshotTool; screen checks moved to new FriendScreensTest with a fresh session per test
[30/11/2026 14:52] | PLAN_UPDATED | friend-ui | ITERATION 1 - Relation.BLOCKED, Enter-only search, FriendScreensTest, FxmlLoadTest/ScreenshotTool session, ChatViews.initials; SampleData unchanged
[30/11/2026 14:52] | FILE_CREATED | friend-ui | src/user/src/test/java/com/chatapp/user/FriendScreensTest.java; FILE_MODIFIED FxmlLoadTest.java (openMockSession, waitFor), NavigationTest.java (spam test waits for S06 rows), ScreenshotTool.java (mock session)
[30/11/2026 14:52] | BUG_FOUND | friend-ui | FriendScreensTest compiled with results().size() on a Node (IDE reported it; Maven run showed 'Unresolved compilation problem')
[30/11/2026 14:52] | BUG_FIXED | friend-ui | Use names(results()).size()
[30/11/2026 14:52] | CODE_DONE | friend-ui | friend-ui finished on the mock
[30/11/2026 14:52] | VERIFIED | friend-ui | ./mvnw -q -o verify exit 0: FriendScreensTest 8/8, FriendApiTest 8/8, FriendRulesTest 4/4, MockServerConnectionTest 6/6, AuthApiTest 10, FxmlLoadTest 21, NavigationTest 8, common and admin tests pass (criteria 1-5 PASS)
[30/11/2026 14:52] | VERIFIED | friend-ui | Mutation check: with the 3 offPush calls commented out the leak test fails (expected 1 but was 4); code restored
[30/11/2026 14:52] | VERIFIED | friend-ui | Temporary probe screenshots of S06 (all, requests, no match), S07 'nguyễn', D05 look right; probe deleted, not committed (criterion 6 PASS)
[30/11/2026 14:52] | NOTE | friend-ui | MainView.fxml rail badge on Bạn bè is still the V1 sample '3'; ChatController online strip still uses SampleData.ONLINE_FRIENDS - not changed, belongs to chat-1-1-ui / later
[30/11/2026 14:52] | DOC_CREATED | friend-ui | Created docs/frontend/ai/friend-ui/friend-ui.md; plan.md status DONE
[30/11/2026 14:52] | COMMIT_REMINDER | friend-ui | Commit made for user: feat(friend-ui): wire friends, user search and block confirmation to FriendApi on the mock server
[30/11/2026 14:52] | SESSION_END | friend-ui | friend-ui done on feature/friend-ui (stacked on feature/auth-ui), pushed without PR; raise FRIEND_REQUEST_CANCEL with Minh; next: chat-1-1-ui

[30/11/2026 15:35] | SESSION_START | chat-1-1-ui | Start chat-1-1-ui round 1 (roadmap 29/11): S04 list, open, history, send, mark read, MESSAGE_NEW; branch feature/chat-1-1-ui from feature/friend-ui
[30/11/2026 15:35] | DECISION | chat-1-1-ui | Found Minh's draft docs/backend/protocol.md on origin/feature/create-protocol (27/11, unmerged); plan proposes naming ChatApi records after it; draft covers cancel as FRIEND_REQUEST_RESPOND action CANCEL
[30/11/2026 15:35] | PLAN_CREATED | chat-1-1-ui | Created docs/frontend/ai/chat-1-1-ui/plan.md - ChatApi + ChatRules + MockChat (shares MockFriends state), real ChatController, Navigator.showChat for S06/S07 Nhắn tin, block/unfriend inside chat
[30/11/2026 15:35] | QUESTION | chat-1-1-ui | Asked user: (1) follow protocol draft names; (2) groups in S04 list with 'N thành viên' preview; (3) rail badge '3' NOTE only; plus assumptions 4-8 in plan.md section 4; mock vs Minh split reported before coding

[30/11/2026 15:44] | QUESTION | chat-1-1-ui | User asked to review Minh's draft protocol.md (origin/feature/create-protocol c281108) against roadmap, use cases, schema and current screens before coding; reported OK points, 6 must-fix items (admin socket vs JDBC/DAO conflict, no error field, null/unknown-field rules, LOAD_HISTORY has no afterMessageId, Đã gửi/Đã nhận unsupported, retry duplicates), 8 should-fix items and FE changes needed in auth-ui/friend-ui; protocol.md not edited (shared [C] file, Minh's)

[30/11/2026 15:53] | DECISION | global | Opened PR #10 (feature/create-protocol -> main) under the user's account and posted the 14 review points as a PR comment for Minh; protocol.md itself not edited
[30/11/2026 15:53] | PLAN_APPROVED | chat-1-1-ui | User approved building chat-1-1-ui fully on the mock until the official protocol lands; Q1 keep draft names on the mock, Q2 groups shown with 'N thành viên' and opening sample S05, Q3 rail badge stays a NOTE (recommended options, no objection); assumptions 4-8 confirmed
[30/11/2026 15:53] | CODE_START | chat-1-1-ui | Start Step 1: ChatRules, ChatApi, MockChat, MockFriends state for MockChat

[30/11/2026 15:58] | FILE_CREATED | chat-1-1-ui | src/user/src/main/java/com/chatapp/user/api/ChatApi.java, api/ChatRules.java, net/MockChat.java
[30/11/2026 15:58] | FILE_MODIFIED | chat-1-1-ui | net/MockFriends.java - state moved to fields, install returns the instance, read access (user, idOf, findable, blockedByMe, blockedMe) for MockChat; AppSession.java - installs MockChat with the MockFriends state
[30/11/2026 15:58] | FILE_CREATED | chat-1-1-ui | src/user/src/test/java/com/chatapp/user/api/ChatRulesTest.java, src/user/src/test/java/com/chatapp/user/ChatApiTest.java
[30/11/2026 15:58] | VERIFIED | chat-1-1-ui | Step 1: ChatRulesTest 4/4, ChatApiTest 8/8; FriendApiTest 8/8 and FriendScreensTest 8/8 still pass after the MockFriends change
[30/11/2026 15:58] | CODE_START | chat-1-1-ui | Steps 2-4: ChatView.fxml ids, ChatController, Navigator/MainController.showChat, Nhắn tin in S06/S07

[30/11/2026 16:05] | FILE_MODIFIED | chat-1-1-ui | ChatView.fxml (fx:ids, error line, blocked bar, no defaultButton), ChatController.java (real S04), MainController.java + Navigator.java (showChat), FriendsController.java + SearchUsersController.java (Nhắn tin opens that person)
[30/11/2026 16:05] | FILE_CREATED | chat-1-1-ui | src/user/src/test/java/com/chatapp/user/ChatScreenTest.java (16 tests); FILE_MODIFIED NavigationTest.java (enterMain waits for the newest chat)
[30/11/2026 16:05] | VERIFIED | chat-1-1-ui | ChatScreenTest 16/16; mutation check: with the 2 offPush calls commented out the leak test fails (expected 1 but was 4); code restored
[30/11/2026 16:05] | BUG_FOUND | chat-1-1-ui | ./mvnw -q -o verify: AuthApiTest.startToolkit fails 'Cannot load view ChatView.fxml' caused by 'AppSession is not open' - it loads ChatView as a placeholder before any session
[30/11/2026 16:05] | PLAN_UPDATED | chat-1-1-ui | ITERATION 1 - AuthApiTest placeholder becomes ProfileView (file added to section 6); scroll position after loading older messages checked on probe screenshots because unshown windows have no ScrollPane size
[30/11/2026 16:05] | BUG_FIXED | chat-1-1-ui | AuthApiTest.java uses ProfileView (no server call) as the placeholder screen

[30/11/2026 16:07] | VERIFIED | chat-1-1-ui | ./mvnw -q -o verify exit 0: ChatScreenTest 16/16, ChatApiTest 8/8, ChatRulesTest 4/4, AuthApiTest 10, FriendApiTest 8, FriendScreensTest 8, FxmlLoadTest 21, NavigationTest 8, MockServerConnectionTest 6, common and admin tests pass (criteria 1-5 PASS)
[30/11/2026 16:07] | VERIFIED | chat-1-1-ui | Temporary probe screenshots of S04 (Bích, after scroll-up with position kept, Kevin locked, Hùng refused, Dũng failed send + 2001 chars) look right; probe deleted, not committed (criterion 6 PASS); criterion 7 (two real apps, K1-K3) NOT RUN - needs Minh's server and TcpServerConnection
[30/11/2026 16:07] | NOTE | chat-1-1-ui | MainView.fxml rail badge '3' still the V1 sample (user chose NOTE); GroupChatView still shows its sample conversation list; ScreenshotTool shoots S04 before the chat loads - left unchanged, out of scope
[30/11/2026 16:07] | CODE_DONE | chat-1-1-ui | chat-1-1-ui round 1 finished on the mock
[30/11/2026 16:07] | DOC_CREATED | chat-1-1-ui | Created docs/frontend/ai/chat-1-1-ui/chat-1-1-ui.md; plan.md status DONE
[30/11/2026 16:07] | COMMIT_REMINDER | chat-1-1-ui | Commit made for user: feat(chat-1-1-ui): wire 1-1 chat screen to ChatApi on the mock server
[30/11/2026 16:07] | SESSION_END | chat-1-1-ui | PR #10 opened on feature/create-protocol with 14 review points; chat-1-1-ui done on feature/chat-1-1-ui (stacked on feature/friend-ui), pushed without PR; align api/ with the official protocol when it lands

[30/11/2026 16:12] | SESSION_START | global | Re-check the PR #10 protocol review against the agreed analysis & sequence-diagram doc (D1-D43, command list, SD1-SD12) given by the user
[30/11/2026 16:12] | DECISION | global | Agreed doc resolves 'Đã gửi / Đã nhận' (SD6, D24: unread counts only) and contradicts the earlier S03 note (D9, SD3: reset by email only); it confirms admin JDBC + ADMIN_KICK {userId, adminToken} (D1, D12, SD12) and error per field (SD1); new mismatches found: response shape RESPONSE + data vs same type + payload, RESET_PASSWORD {email} vs {username, email}, FRIEND_LIST_CHANGED also to the blocked user (SD5), LOGIN payload (SD2), LLM_SUGGEST inputs (SD8)
[30/11/2026 16:12] | DECISION | global | Edited the PR #10 review comment in place: 8 must-fix (3 new), 10 should-fix, 'Đã gửi / Đã nhận' moved to resolved, S03 note replaced by point 7; protocol.md itself not edited
[30/11/2026 16:12] | FILE_MODIFIED | chat-1-1-ui | docs/frontend/ai/chat-1-1-ui/chat-1-1-ui.md - known issues renumbered to the updated PR #10 review; 'Đã gửi / Đã nhận' explained by the agreed doc (SD6, D24); no code change needed (chat screen already follows SD6)
[30/11/2026 16:12] | SESSION_END | global | PR #10 review aligned with the agreed doc; points 1, 6 and 7 (admin path, response shape, RESET_PASSWORD) need a team decision with Minh

[30/11/2026 17:19] | SESSION_START | auth-ui | Start auth-ui round 2 (roadmap 30/11): S09 Hồ sơ first, then banner D9, on new branch feature/auth-ui-2 created from feature/chat-1-1-ui
[30/11/2026 17:19] | DECISION | auth-ui | Round 2 stays in docs/frontend/ai/auth-ui (roadmap lists auth-ui for 27/11, 30/11, 02/12); branch feature/auth-ui-2 stacked on chat-1-1-ui because friend-ui and chat-1-1-ui already changed AppSession, MainController and AuthApiTest
[30/11/2026 17:19] | PLAN_UPDATED | auth-ui | ITERATION 2 - round 2 plan (S09 + D9): profile records after the draft protocol (LOGIN/UPDATE_PROFILE return {profile}), MockAuth UPDATE_PROFILE/CHANGE_PASSWORD and reset_demo, ProfileController, banner; status AWAITING_APPROVAL
[30/11/2026 17:19] | QUESTION | auth-ui | Asked user: build the whole S09 (show, edit, change password) as in the roadmap, or only show the profile this round; assumptions 7-12 (profile wrapper, send all fields, CHANGE_PASSWORD error messages, local flag reset, banner text after Q7, mock data) to confirm

[30/11/2026 17:39] | QUESTION | auth-ui | User answers: assumption 7 confirmed (follow the current draft protocol); question 13 resolved (build the whole S09); user asked for explanations of assumption 9 (CHANGE_PASSWORD errors) and 11 (banner text) before coding; coding still on hold

[30/11/2026 17:42] | DECISION | auth-ui | User confirmed assumption 9 (CHANGE_PASSWORD errors: VALIDATION + error.field currentPassword / newPassword, mock keeps the field in the message like register) and assumption 11 (shared banner text 'Mật khẩu của bạn vừa được đặt lại. Hãy đổi mật khẩu mới.')
[30/11/2026 17:42] | DECISION | global | Posted a new PR #10 comment for Minh (issuecomment-7275964550): CHANGE_PASSWORD errors use error.field (point 3), not UNAUTHENTICATED; protocol.md itself not edited

[30/11/2026 20:09] | PLAN_APPROVED | auth-ui | User approved round 2 (ITERATION 2): whole S09 first, then banner D9; assumptions 8, 10, 12 confirmed with the approval
[30/11/2026 20:09] | CODE_START | auth-ui | Step R2-1: AuthApi profile records, MockAuth UPDATE_PROFILE / CHANGE_PASSWORD / reset_demo, AuthRules.samePasswordError

[30/11/2026 20:10] | FILE_MODIFIED | auth-ui | api/AuthApi.java (Profile, ProfileResult replaces LoginResult, UpdateProfileRequest, ChangePasswordRequest, updateProfile, changePassword), api/AuthRules.java (samePasswordError), net/MockAuth.java (profile fields, logged-in account, UPDATE_PROFILE, CHANGE_PASSWORD, reset_demo), AppSession.java (current user is a Profile), controller/LoginController.java (stores result.profile())
[30/11/2026 20:10] | FILE_MODIFIED | auth-ui | src/user/src/test/java/com/chatapp/user/AuthApiTest.java (ProfileResult, 5 new cases), api/AuthRulesTest.java (samePasswordError)
[30/11/2026 20:10] | VERIFIED | auth-ui | Step R2-1: AuthApiTest 15/15, AuthRulesTest 6/6
[30/11/2026 20:10] | CODE_START | auth-ui | Step R2-2: S09 ProfileView.fxml + ProfileController

[30/11/2026 20:18] | FILE_MODIFIED | auth-ui | controller/ProfileController.java (real S09: fill from session, save, undo, change password), view/ProfileView.fxml (ids, error labels, notes, sample values removed)
[30/11/2026 20:18] | FILE_CREATED | auth-ui | src/user/src/test/java/com/chatapp/user/ProfileScreenTest.java (9 tests on the real S09)
[30/11/2026 20:18] | BUG_FOUND | auth-ui | ProfileScreenTest expected avatar 'AN' but got 'NA': ChatViews.initials uses the first and last word (friend-ui rule); the test expectation was wrong, fixed to 'NA'
[30/11/2026 20:18] | BUG_FOUND | auth-ui | Probe screenshot: after 'Đã lưu thay đổi.' appeared the S09 fields were squeezed; TabPane prefHeight stayed 431 while the tab content needed 441
[30/11/2026 20:18] | BUG_FIXED | auth-ui | ProfileController calls tabs.requestLayout() when it shows or hides a message; TabPane grows to 483 and the fields keep their height
[30/11/2026 20:18] | VERIFIED | auth-ui | Step R2-2: ./mvnw -q -o clean verify exit 0 (ProfileScreenTest 9/9, AuthApiTest 15/15, AuthRulesTest 6/6, all other user/common/admin tests pass); probe screenshots of S09 (filled, errors, email taken, saved, password errors, wrong current, changed) look right; probe deleted, not committed
[30/11/2026 20:18] | FILE_MODIFIED | auth-ui | docs/frontend/ai/auth-ui/auth-ui.md (round 2 S09 sections), plan.md (criteria R2-1, R2-2 PASS)
[30/11/2026 20:18] | COMMIT_REMINDER | auth-ui | Asked user to commit S09 before the banner: feat(auth-ui): wire profile screen S09 to UPDATE_PROFILE and CHANGE_PASSWORD on the mock server

[30/11/2026 20:20] | CODE_START | auth-ui | Step R2-3: banner D9 (MainView.fxml, MainController, Navigator.refreshPasswordReminder, ProfileController.selectPasswordTab); S09 committed by user as 3905288 and pushed to origin/feature/auth-ui-2

[30/11/2026 20:23] | FILE_MODIFIED | auth-ui | view/MainView.fxml (banner text for email and admin reset, link #onChangePassword), controller/MainController.java (initialize/refreshPasswordReminder, onChangePassword opens S09 on the password tab), Navigator.java (refreshPasswordReminder), controller/ProfileController.java (selectPasswordTab, refresh banner after a change)
[30/11/2026 20:23] | FILE_MODIFIED | auth-ui | src/user/src/test/java/com/chatapp/user/ProfileScreenTest.java - 3 banner tests (12 total)
[30/11/2026 20:23] | PLAN_UPDATED | auth-ui | ITERATION 3 - banner link handled by MainController.onChangePassword() instead of Navigator.showPasswordChange(), because the link is in MainView.fxml; behaviour unchanged
[30/11/2026 20:23] | VERIFIED | auth-ui | Step R2-3: ./mvnw -q -o clean verify exit 0 (ProfileScreenTest 12/12, all other user/common/admin tests pass); mutation check: without Navigator.refreshPasswordReminder() the banner test fails, code restored (criteria R2-3, R2-4 PASS)
[30/11/2026 20:23] | VERIFIED | auth-ui | Probe screenshots of the banner (S04 as reset_demo, password tab after the link, bar gone after the change) look right; probe deleted, not committed (criterion R2-5 PASS)
[30/11/2026 20:23] | CODE_DONE | auth-ui | Round 2 finished on the mock: S09 and banner D9
[30/11/2026 20:23] | DOC_CREATED | auth-ui | Updated docs/frontend/ai/auth-ui/auth-ui.md for the banner; plan.md status DONE for round 2
[30/11/2026 20:23] | COMMIT_REMINDER | auth-ui | Asked user to commit the banner separately: feat(auth-ui): show the D9 password reminder banner and open S09 on the password tab
[30/11/2026 20:23] | SESSION_END | auth-ui | auth-ui round 2 done on feature/auth-ui-2 (stacked on chat-1-1-ui): S09 committed as 3905288, banner waiting for the user's commit; Minh to answer the CHANGE_PASSWORD error fields on PR #10; next round: S03 (02/12)

[30/11/2026 20:35] | SESSION_START | e2ee-client | Start e2ee-client round 1 (CryptoUtil, roadmap 02/12, done early) on branch feature/e2ee-client created from main
[30/11/2026 20:35] | PLAN_CREATED | e2ee-client | Created docs/frontend/ai/e2ee-client/plan.md - CryptoUtil in common: RSA-OAEP 2048 device keys, AES-256-GCM group messages, IV inside ciphertext, AAD conversationId:epochId, unit tests only
[30/11/2026 20:35] | QUESTION | e2ee-client | Asked user to approve the plan; byte formats (payloadVersion/keyFormatVersion/envelopeVersion 1, AAD) to tell Minh on PR #10

[30/11/2026 20:45] | QUESTION | e2ee-client | Question 8 resolved: user tells Minh about the byte formats directly, no more edits on PR #10; user asked for a simpler explanation of CryptoUtil before approving

[30/11/2026 20:52] | PLAN_APPROVED | e2ee-client | User approved the plan (assumptions 1-7 confirmed); asked for the list of byte formats to send Minh after the code is done
[30/11/2026 20:52] | CODE_START | e2ee-client | Steps 1-3: junit in common, CryptoUtil, CryptoUtilTest

[30/11/2026 20:54] | FILE_MODIFIED | e2ee-client | src/common/pom.xml - junit-jupiter test dependency; deleted src/common/src/main/java/com/chatapp/common/crypto/.gitkeep
[30/11/2026 20:54] | FILE_CREATED | e2ee-client | src/common/src/main/java/com/chatapp/common/crypto/CryptoUtil.java, src/common/src/test/java/com/chatapp/common/crypto/CryptoUtilTest.java
[30/11/2026 20:54] | PLAN_UPDATED | e2ee-client | ITERATION 1 - decodePublicKey also throws GeneralSecurityException (reads server data); 12 tests instead of 11
[30/11/2026 20:54] | VERIFIED | e2ee-client | ./mvnw -q -o clean verify exit 0: CryptoUtilTest 12/12, user and admin tests pass; mutation check: without updateAAD the group/epoch test fails, code restored (criteria 1-3 PASS)
[30/11/2026 20:54] | CODE_DONE | e2ee-client | Round 1 (CryptoUtil) finished
[30/11/2026 20:54] | DOC_CREATED | e2ee-client | Created docs/frontend/ai/e2ee-client/e2ee-client.md; plan.md status DONE
[30/11/2026 20:54] | COMMIT_REMINDER | e2ee-client | Asked user to commit: feat(e2ee-client): add CryptoUtil for group key wrapping and AES-GCM message encryption
[30/11/2026 20:54] | SESSION_END | e2ee-client | CryptoUtil done on feature/e2ee-client (from main); user to send Minh the byte formats directly; next rounds 05/12-06/12

### [30/11/2026]
[30/11/2026 16:21] | SESSION_START | use-case-sync | Align docs/ai/requirements-analysis/use-case-specification.md with the agreed analysis doc (D1-D43, SD1-SD12) on branch docs/use-case-sync from main 04d7655
[30/11/2026 16:24] | DECISION | use-case-sync | Given by user: AdminApp uses JDBC (D1); lock/delete user = AdminApp writes DB then sends ADMIN_KICK {userId, adminToken} to ChatServer and waits for ACK (D12, SD12); only ADMIN_KICK goes over the socket
[30/11/2026 16:24] | DECISION | use-case-sync | Given by user: reply shape follows protocol.md (reply reuses the request type, {type, reqId, ok, payload | error}), not {type:"RESPONSE", data} from section 4 of the agreed doc
[30/11/2026 16:24] | DECISION | use-case-sync | Given by user: forgot password per D9 + SD3 - email only; no account or locked -> "Email không hợp lệ"; DB written only after the mail is sent; must_change_password set and reminder after login
[30/11/2026 16:24] | DECISION | use-case-sync | Given by user: 1-1 chat has no "Đã gửi / Đã nhận" label, only the unread count (SD6, D24)
[30/11/2026 16:24] | PLAN_CREATED | use-case-sync | Created docs/ai/use-case-sync/plan.md - table A (25 mismatches fixed per the agreed doc), table B (6 points where use case/roadmap is newer or the doc is silent, user chooses), table C (rows checked and matching)
[30/11/2026 16:24] | QUESTION | use-case-sync | Asked user to approve the plan and choose options for B1 unblock, B2 leave group, B3 admin Online column, B4 admin reset must_change_password, B5 clear flag after password change, B6 pending questions M7/M12/M15/M18
[30/11/2026 16:24] | NOTE | use-case-sync | Outside scope, not changed: roadmap 02/12 says forgot password checks username + email (contradicts D9); protocol.md draft puts AdminApp on socket, RESET_PASSWORD on username + email, BLOCK_USER push only to blocker (SD5 also pushes to blocked user); agreed doc section 4 lacks UNBLOCK_USER, GET_BLOCKED, GET_GROUP_MEMBERS
[30/11/2026 16:28] | PLAN_APPROVED | use-case-sync | User approved ("ok sửa file đi"); table B uses the recommended options B1 a, B2 b, B3 a, B4 b, B5 a, B6 a; user also asked to update the PR #10 review comment afterwards
[30/11/2026 16:28] | CODE_START | use-case-sync | Started editing docs/ai/requirements-analysis/use-case-specification.md
[30/11/2026 16:31] | FILE_MODIFIED | use-case-sync | docs/ai/requirements-analysis/use-case-specification.md - v0.3: K3/6.5/UC-30 AdminApp on JDBC; M22/UC-34/UC-35 ADMIN_KICK + ACK/retry; M1/UC-31 no Online column; M2/UC-34 last-admin per D33; M3/M4/SMTP actor no email from AdminApp; M6 D38 states; M21/UC-04 email only per SD3, UC-02 reminder, UC-06 clears flag; BR-06 both-way requests; BR-10/UC-23 admin-only rename; UC-12 blocked side per SD5; UC-15 SEND_MESSAGE, unread count; UC-22 name required; UC-23/24/26 no system line; UC-24 block check; UC-27 SEND_MESSAGE/MESSAGE_NEW; M20 + new UC-29 Rời nhóm (list, diagram, trace note, S05, D06); section 8 M7/M12/M15/M18 decided
[30/11/2026 16:31] | VERIFIED | use-case-sync | Word diff read hunk by hunk against plan tables A/B (criterion 1 PASS); grep: 0 PRIVATE_MSG, GROUP_MSG, tên ghép, lâu năm nhất, dòng hệ thống, username+email; ADMIN_KICK on K3, M22, 6.5, UC-34, UC-35 (criterion 2 PASS); git diff --stat shows only the 4 planned files (criterion 3 PASS)
[30/11/2026 16:31] | CODE_DONE | use-case-sync | Implementation finished
[30/11/2026 16:31] | DOC_CREATED | use-case-sync | Created docs/ai/use-case-sync/use-case-sync.md; plan.md status DONE
[30/11/2026 16:31] | COMMIT_REMINDER | use-case-sync | Commit made on the user's request as feat(use-case-sync): align use-case spec with the agreed analysis doc, authored by JuliaTrang, no co-author line; branch pushed, no PR
[30/11/2026 16:33] | VERIFIED | use-case-sync | Commit 32876ef author JuliaTrang <hoangtrang555htm@gmail.com>, no co-author line; git ls-remote shows origin/docs/use-case-sync at 32876ef; gh pr list --head docs/use-case-sync empty (criterion 4 PASS)
[30/11/2026 16:33] | NOTE | use-case-sync | On user request, rewrote review comment 7273477971 on PR #10 (GitHub only, no repo file): shorter, no greeting; AdminApp JDBC + ADMIN_KICK and RESET_PASSWORD {email} marked decided, reply shape marked kept, use-case notes replaced by a pointer to docs/use-case-sync
[30/11/2026 16:33] | SESSION_END | use-case-sync | use-case-specification.md v0.3 aligned with the agreed doc (25 fixes + 6 user choices, new UC-29); branch docs/use-case-sync pushed without PR; PR #10 comment updated; roadmap 02/12 username+email line still open
[30/11/2026 16:38] | SESSION_START | use-case-sync | Final cross-document check requested by user; user answered: forgot password = email only, keep S11 Online/Offline filter, Q7 decided (admin reset forces password change)
[30/11/2026 16:38] | PLAN_UPDATED | use-case-sync | Iteration 1: B3 reverted (Online kept, removal was an inference from D21 + only ADMIN_KICK over socket, not a documented rule), B4 applied (Q7 decided), docs/project_roadmap.md added to the file list
[30/11/2026 16:39] | FILE_MODIFIED | use-case-sync | use-case-specification.md - M1 and UC-31 back to v0.2 text (Online kept); UC-36 sets must_change_password (Q7); UC-02 reminder after UC-04 or UC-36
[30/11/2026 16:39] | FILE_MODIFIED | use-case-sync | docs/project_roadmap.md - 02/12 forgot password by email only (D9); Q7 row and 02/12 'chốt Q7' line marked decided 30/11
[30/11/2026 16:39] | VERIFIED | use-case-sync | Sweep of all docs/*.md and README on the branch: 0 PRIVATE_MSG/GROUP_MSG/tên ghép/lâu năm nhất/dòng hệ thống/'tên đăng nhập + email' in spec and roadmap; D9 email-only already in FE ui-align-decisions; git diff --stat main = 5 planned files
[30/11/2026 16:39] | NOTE | use-case-sync | Open, not changed: S11 Online column has no data source (online is server memory only, AdminApp on JDBC, only ADMIN_KICK over socket); feature branches carry older roadmap 3e2258b with username + email on 02/12; requirements-analysis.md line 49 names PRIVATE_MSG/GROUP_MSG (history); agreed Claude Doc section 4 reply shape and missing commands, section 8 extras list; protocol draft items are in the PR #10 comment
[30/11/2026 16:39] | NOTE | use-case-sync | PR #10 comment 7273477971: removed the closing line about the roadmap 02/12 username + email, now fixed on this branch
[30/11/2026 16:39] | SESSION_END | use-case-sync | Spec and roadmap consistent with the user's decisions; one open question (where AdminApp gets online status); commit pushed to docs/use-case-sync, no PR
[30/11/2026 16:45] | SESSION_START | use-case-sync | Compare the two baseline files chosen by the user and report conflicts between them
[30/11/2026 16:45] | DECISION | global | User set the baseline: docs/project_roadmap.md (main) + agreed analysis Claude Doc (D1-D43, SD1-SD12); all other docs are checked and fixed against these two; conflicts between the two go to the user
[30/11/2026 16:45] | QUESTION | use-case-sync | Reported roadmap vs Claude Doc conflicts for the user to decide: reply shape, admin Online source, config key names, LOGIN result, unblock/leave group as extras, missing commands in doc section 4, Gson vs Jackson, two UC numberings, admin login audit event; no file changed until answered
[30/11/2026 16:45] | SESSION_END | use-case-sync | Conflict list delivered; waiting for the user's decisions
[30/11/2026 16:47] | SESSION_START | use-case-sync | Apply the 9 approved fixes between roadmap and Claude Doc
[30/11/2026 16:47] | PLAN_APPROVED | use-case-sync | User approved all 9 proposals ("ok chốt hết"); plan.md iteration 2 adds the Claude Doc to the file list
[30/11/2026 16:47] | DECISION | use-case-sync | New AdminApp socket command ADMIN_ONLINE_USERS {adminToken} -> {userIds} feeds the S11 Online column; AdminApp socket traffic = ADMIN_KICK + ADMIN_ONLINE_USERS, everything else JDBC
[30/11/2026 16:50] | FILE_MODIFIED | use-case-sync | docs/project_roadmap.md - integration contract: reply shape and admin socket commands; ADMIN_ONLINE_USERS in architecture (diagram width kept), KickClient, S11 row, 03/12 tasks, batch 2 list; cut-down table names the use case instead of UC-12
[30/11/2026 16:50] | FILE_MODIFIED | use-case-sync | Claude Doc rev 177->187: section 4 reply shape, config table and D6 keys (chat.*, admin.token, llm.api-key...), UNBLOCK_USER/GET_BLOCKED/GET_GROUP_MEMBERS/ADMIN_ONLINE_USERS, D12 sentence, D42; SD2 login result + banner; SD6 unread note; SD8 key; Gson->Jackson (D2, Q9); admin login in 7.1 audit list; unblock and leave group removed from section 8
[30/11/2026 16:50] | FILE_MODIFIED | use-case-sync | use-case-specification.md - K3, M1, 6.5, UC-31 name ADMIN_ONLINE_USERS for the Online column
[30/11/2026 16:50] | VERIFIED | use-case-sync | Doc re-read: SD2 code block and section 8 list correct; repo docs grep: 0 server.host/Gson/llm.apiKey/llm.provider, server.port and RESPONSE only in the roadmap's own rules; schema.sql already allows LOGIN_SUCCESS
[30/11/2026 16:50] | NOTE | use-case-sync | PR #10 comment 7273477971 updated: item 1 lists ADMIN_ONLINE_USERS as a new command for protocol.md batch 2; LOGIN/SD2 bullet; header names the two baseline files
[30/11/2026 16:50] | SESSION_END | use-case-sync | Roadmap and Claude Doc consistent with each other; use case and PR #10 comment follow them; protocol.md (Minh) still has to apply the PR #10 points

[30/11/2026 16:56] | SESSION_START | use-case-sync | Final check of the PR #10 review comment against the roadmap + Claude Doc baseline
[30/11/2026 16:56] | NOTE | use-case-sync | PR #10 comment 7273477971 final: repo UC numbers replaced by use-case names (they clash with Claude Doc UC01-UC31), RESET_PASSWORD error code VALIDATION for missing or locked account, error.field flagged as a change to the baseline error = {code, message} pending Minh, reply-shape bullet points to roadmap + Doc section 4, chat-1-1-ui added to merge note
[30/11/2026 16:56] | SESSION_END | use-case-sync | PR #10 comment final; only open baseline change is error.field if Minh agrees

[30/11/2026 20:34] | SESSION_START | protocol | Read both review comments from PR #10 and compared the requested changes with the merged roadmap and use-case specification.
[30/11/2026 20:34] | DECISION | protocol | Minh approved the optional error.field proposed by Trang for form errors, including CHANGE_PASSWORD.
[30/11/2026 20:38] | FILE_MODIFIED | protocol | Updated docs/backend/protocol.md for the AdminApp JDBC boundary, email reset and field errors, history pagination and send retries, friend and conversation behavior, group names, LLM suggestions, and command tracking.
[30/11/2026 20:38] | FILE_MODIFIED | protocol | Aligned the LLM suggestion flow in use-case-specification.md with the conversationId-only request and server-selected context.
[30/11/2026 20:38] | VERIFIED | protocol | Parsed and checked all 98 JSON examples and matched the 41 command entries and nine push types to the roadmap. Runtime FlowTests are pending server implementation.
[30/11/2026 20:38] | SESSION_END | protocol | Applied the PR #10 protocol review locally and recorded Minh's approval of error.field.

[30/11/2026 20:55] | SESSION_START | error-field-sync | Read Minh's latest PR #10 comment and checked protocol.md (be4d956) against the 15 review points
[30/11/2026 20:55] | VERIFIED | error-field-sync | protocol.md covers all 15 points: AdminApp JDBC + ADMIN_KICK/ADMIN_ONLINE_USERS, RESET_PASSWORD email only, error.field, null/unknown-field rules, afterMessageId, no auto-resend, BLOCK_USER push to both sides, peerIsFriend/peerOnline, deleted user name, group name 1-50, paging, LLM_SUGGEST, tracking column
[30/11/2026 20:55] | FILE_MODIFIED | error-field-sync | docs/project_roadmap.md - error = {code, message, field?} in the conventions table and the reply shape, as Minh asked in PR #10
[30/11/2026 20:55] | FILE_MODIFIED | error-field-sync | Claude Doc rev 187->189: section 4 error = {code, message, field?} with the field meaning (PR #10)
[30/11/2026 20:58] | SESSION_END | error-field-sync | Roadmap and Claude Doc both carry error.field; PR #10 merged as b18fdc7 on the user's go-ahead; this branch rebased on it

### [02/12/2026]
```
[02/12/2026 04:09] | SESSION_START | global | Started reviewing the repository rules, tracking, and Minh's outstanding Final Project work.
[02/12/2026 04:11] | DECISION | global | Created and checked out feature/socket-server at the user's request, then fast-forwarded it to origin/main at 61fd0e2.
[02/12/2026 04:11] | VERIFIED | global | Compared the updated tracker with Git and source files. Protocol PR 10 is merged, the server module has only placeholders, and the UserApp integration branches still use mock transport.
[02/12/2026 04:11] | NOTE | global | Tracking lists eight friend commands, while the merged protocol lists nine including GET_BLOCKED. Used the merged command list for the review.
[02/12/2026 04:11] | SESSION_END | global | Identified the M1 to M4 integration sequence and the remaining backend, validation, and release work from tracking.
```

```
[02/12/2026 04:14] | SESSION_START | global | Started drafting the M1 socket-server and M2 auth-server plans and feature descriptions.
[02/12/2026 04:18] | PLAN_CREATED | socket-server | Created docs/backend/ai/socket-server/plan.md for the TCP server, wire codec, and PostgreSQL startup check.
[02/12/2026 04:18] | PLAN_CREATED | auth-server | Created docs/backend/ai/auth-server/plan.md for registration, login, logout, session replacement, and demo data.
[02/12/2026 04:18] | DOC_CREATED | socket-server | Created docs/backend/ai/socket-server/socket-server.md as an implementation-pending feature description.
[02/12/2026 04:18] | DOC_CREATED | auth-server | Created docs/backend/ai/auth-server/auth-server.md as an implementation-pending feature description.
[02/12/2026 04:18] | QUESTION | auth-server | Recorded the open BCrypt password byte-limit decision and proposed consistent server and client validation.
[02/12/2026 04:18] | VERIFIED | socket-server | Checked the plan and description against the templates and resolved all relative links and heading anchors. Runtime checks are pending.
[02/12/2026 04:18] | VERIFIED | auth-server | Checked the plan and description against the templates and resolved all relative links and heading anchors. Runtime checks are pending.
[02/12/2026 04:18] | FILE_MODIFIED | global | Updated docs/ai/work-log.md progress to show both plans prepared and both feature descriptions in draft.
[02/12/2026 04:18] | SESSION_END | global | Delivered the M1 and M2 planning documents for review.
```

```
[02/12/2026 04:19] | SESSION_START | global | Started implementing both approved backend plans.
[02/12/2026 04:19] | PLAN_APPROVED | socket-server | Minh approved the M1 plan.
[02/12/2026 04:19] | PLAN_APPROVED | auth-server | Minh approved the M2 plan including byte-length validation.
[02/12/2026 04:19] | CODE_START | socket-server | Started the headless Maven module, protocol codec, and TCP transport.
[02/12/2026 04:24] | FILE_CREATED | socket-server | Added src/server/pom.xml, application.properties, ServerApp.java, ChatProperties.java, DatabaseConnectionCheck.java, the four TCP transport classes, the six shared protocol classes, config.example.properties, JsonCodecTest.java, and SocketServerTest.java.
[02/12/2026 04:24] | FILE_MODIFIED | socket-server | Added the reactor module and Spring Boot BOM, made JavaFX optional for common consumers, and ignored local configuration.
[02/12/2026 04:24] | VERIFIED | socket-server | Maven compiled the common and server modules successfully.
[02/12/2026 04:24] | CODE_START | auth-server | Started account persistence, BCrypt validation, and authenticated socket lifecycle.
[02/12/2026 04:33] | FILE_CREATED | auth-server | Added auth DTOs, Passwords, account repositories, AuthService, AuthHandler, SessionRegistry, demo_data.sql, PasswordsTest, TestClient, and AuthFlowTest.
[02/12/2026 04:33] | FILE_MODIFIED | auth-server | Added jBCrypt in the parent and common POM files, integrated session ownership and closure in ClientSession, and updated protocol.md for the approved byte limit and verified auth commands.
[02/12/2026 04:33] | PLAN_UPDATED | auth-server | Iteration 1 narrows transport edits to ClientSession and separates Maven verification from the two-UserApp check.
[02/12/2026 04:33] | NOTE | global | The temporary PostgreSQL binary package lacked createdb and psql. Used JDBC to initialize two disposable PostgreSQL 17.11 databases.
[02/12/2026 04:33] | CODE_DONE | socket-server | Implemented the headless server module, JDBC startup check, and Java TCP transport.
[02/12/2026 04:33] | CODE_DONE | auth-server | Implemented registration, login, logout, session replacement, login history, and four demo accounts.
[02/12/2026 04:33] | VERIFIED | socket-server | Maven and real TCP transport tests passed. The packaged JAR handled correlated frames and refused invalid PostgreSQL startup without taking the port. Git ignore and packaged dependencies passed inspection.
[02/12/2026 04:33] | VERIFIED | auth-server | Full configured Maven verify passed 65 tests with zero skips, including six PostgreSQL AuthFlowTest cases. Verified all four demo hashes and TCP login/logout for all three seeded users.
[02/12/2026 04:33] | NOTE | auth-server | The two-UserApp S01/S02 check awaits Trang's real TCP adapter. Backend commands are verified with TestClient.
[02/12/2026 04:33] | FILE_MODIFIED | global | Updated both plans and feature descriptions with actual implementation and verification results, updated the tracker, and stopped the temporary PostgreSQL cluster.
[02/12/2026 04:33] | COMMIT_REMINDER | socket-server | Reminded to commit feat(socket-server): add TCP server foundation separately.
[02/12/2026 04:33] | COMMIT_REMINDER | auth-server | Reminded to commit feat(auth-server): implement socket authentication and session replacement separately.
[02/12/2026 04:33] | SESSION_END | global | Delivered and verified M1 and M2 backend code. The UserApp integration check and reviewed merge remain pending.
```

```
[02/12/2026 04:34] | SESSION_START | global | Started creating two separate commits for the completed socket and authentication work.
[02/12/2026 04:36] | VERIFIED | socket-server | The isolated staged M1 snapshot passed offline Maven verify with 57 tests and no skips.
[02/12/2026 04:36] | FILE_MODIFIED | socket-server | Recorded the independently verified M1 snapshot for the TCP foundation commit.
[02/12/2026 04:36] | DECISION | auth-server | Created feature/auth-server from the M1 commit so both features can be reviewed separately.
[02/12/2026 04:36] | FILE_MODIFIED | auth-server | Updated the work log and tracker for the M2 authentication commit.
[02/12/2026 04:36] | SESSION_END | global | Prepared separate commits for socket-server and auth-server. The existing Seminar tracking edits remain in the working tree.
```

```
[02/12/2026 04:47] | SESSION_START | global | Started updating Minh's task status and schedule for Final and Seminar.
[02/12/2026 04:50] | VERIFIED | global | Confirmed open Final PRs 14 and 15, open Seminar PRs 5 to 7, and the daily timeline from 02/12 through 12/12.
[02/12/2026 04:50] | FILE_MODIFIED | global | Updated docs/tracking.md with remaining tasks, PR state, dependencies, and proposed Vietnam-time work blocks.
[02/12/2026 04:50] | SESSION_END | global | Completed the tracking and timeline update.
```

```
[02/12/2026 04:58] | SESSION_START | global | Started the M3 friend-server planning and description requested by Minh.
[02/12/2026 05:01] | DECISION | friend-server | Created feature/friend-server from M2 commit c01b728 because M3 consumes the authenticated TCP session registry.
[02/12/2026 05:01] | PLAN_CREATED | friend-server | Created docs/backend/ai/friend-server/plan.md covering nine commands, three pushes, ordered pair locks, and PostgreSQL-backed flow tests.
[02/12/2026 05:01] | DOC_CREATED | friend-server | Created docs/backend/ai/friend-server/friend-server.md as an implementation-pending description.
[02/12/2026 05:01] | QUESTION | friend-server | Recorded the open UI question for retained connections and block-list entries after a peer is locked or soft-deleted.
[02/12/2026 05:01] | VERIFIED | friend-server | Verified template sections, relative links, and the nine-command and three-push table against the existing protocol. No runtime tests were run.
[02/12/2026 05:01] | SESSION_END | friend-server | Delivered the planning documents and updated the global progress tracker. Implementation awaits plan approval.
```

```
[02/12/2026 05:06] | SESSION_START | friend-server | Started recording Minh's approved S06 display rules.
[02/12/2026 05:07] | DECISION | friend-server | Minh approved showing locked friends as offline, omitting soft-deleted friends from live lists, and retaining eligible blocked entries with the D11 display identity.
[02/12/2026 05:07] | FILE_MODIFIED | friend-server | Updated the M3 plan and draft description with the resolved decision and corresponding FriendFlowTest criteria.
[02/12/2026 05:07] | VERIFIED | friend-server | Checked the two documents for consistent S06 behavior and retention of the pending plan and runtime test states.
[02/12/2026 05:07] | SESSION_END | friend-server | Recorded the approved UI behavior in the M3 planning documents.
```

```
[02/12/2026 05:12] | SESSION_START | friend-server | Started M3 implementation from the approved plan.
[02/12/2026 05:12] | PLAN_APPROVED | friend-server | Minh authorized implementation of the existing plan and the resolved S06 rules.
[02/12/2026 05:12] | CODE_START | friend-server | Started socket commands, PostgreSQL relationship logic, and presence delivery.
[02/12/2026 05:22] | FILE_CREATED | friend-server | Added FriendDto, FriendHandler, FriendService, PushService, FriendRepository, BlockRepository, and FriendFlowTest.
[02/12/2026 05:22] | FILE_MODIFIED | friend-server | Extended MessageType, AuthHandler, UserRepository, ClientSession, and SessionRegistry for M3 commands and current-socket presence.
[02/12/2026 05:22] | DECISION | friend-server | Used ordered user-row locks and emitted change pushes after the transaction and outside the initiating socket write monitor.
[02/12/2026 05:22] | CODE_DONE | friend-server | Implemented nine commands and three pushes with the approved S06 visibility rules.
[02/12/2026 05:22] | VERIFIED | friend-server | PostgreSQL 17.11 configured Maven verify passed all 74 tests without skips, including nine FriendFlowTest cases and the 64-bit page boundary.
[02/12/2026 05:22] | VERIFIED | friend-server | Confirmed the packaged server contains FriendHandler and no JavaFX, WebSocket, or web-server runtime libraries; stopped and removed the disposable PostgreSQL cluster.
[02/12/2026 05:22] | FILE_MODIFIED | friend-server | Updated the plan, feature description, protocol verification table, and work-log tracker with actual results.
[02/12/2026 05:22] | NOTE | friend-server | K2 with two UserApps awaits Trang's real TCP adapter and friend UI integration.
[02/12/2026 05:22] | COMMIT_REMINDER | friend-server | Reminded to use separate commit feat(friend-server): implement friends, blocking, and presence.
[02/12/2026 05:22] | SESSION_END | friend-server | Delivered the complete M3 backend and verified real TCP/PostgreSQL flows. K2 GUI verification remains pending.
```

```
[02/12/2026 05:23] | SESSION_START | friend-server | Started preparing the requested M3 commit and pull request.
[02/12/2026 05:24] | VERIFIED | friend-server | Confirmed all 74 tests passed and M3 source files predate the passing FriendFlowTest report.
[02/12/2026 05:24] | FILE_MODIFIED | friend-server | Recorded the separate M3 commit in the tracker for the user-authorized commit.
[02/12/2026 05:24] | SESSION_END | friend-server | Prepared the verified M3 changes for commit, push, and review after M1 and M2.
```

### [03/12/2026]
[03/12/2026 09:05] | SESSION_START | admin-user-mgmt | Start T10 (roadmap 03/12, A1–A3): AdminApp S10–S13 on PostgreSQL through JDBC, from main 61fd0e2
[03/12/2026 09:05] | PLAN_CREATED | admin-user-mgmt | docs/frontend/ai/admin-user-mgmt/plan.md, Status AWAITING_APPROVAL
[03/12/2026 09:05] | QUESTION | admin-user-mgmt | Q1 base branch: AppConfig is only on feature/socket-client, Passwords + BOM only in PR #14–#15; proposed: merge #14/#15, branch from main, merge socket-client in. Q2 test database: no PostgreSQL or Docker on this machine; proposed: embedded PostgreSQL 17 in test scope

[03/12/2026 09:14] | PLAN_APPROVED | admin-user-mgmt | User approved the plan incl. assumptions 3-8; plan.md Status IN_PROGRESS
[03/12/2026 09:14] | DECISION | admin-user-mgmt | Given by user: do not merge PR #14-#15 into main while Minh has review comments; branch feature/admin-user-mgmt from main 61fd0e2, then merge origin/feature/auth-server (86f5832) and origin/feature/socket-client (78abd79); conflicts in src/common/pom.xml (kept the auth-server superset) and work-log.md (kept both sides) resolved by hand
[03/12/2026 09:14] | DECISION | admin-user-mgmt | Given by user: database tests run on Supabase through -Dchat.config, inside a throw-away schema that is dropped afterwards; skipped when -Dchat.config is absent
[03/12/2026 09:14] | CODE_START | admin-user-mgmt | Step 1: admin pom, Db, AdminSession, model/

[03/12/2026 09:26] | FILE_MODIFIED | admin-user-mgmt | src/admin/pom.xml - HikariCP + postgresql (runtime), versions from the Spring Boot BOM
[03/12/2026 09:26] | FILE_CREATED | admin-user-mgmt | src/admin/.../db/Db.java, AdminSession.java, model/AdminUser, UserRow, LoginRow, GroupRow, GroupMember, Page
[03/12/2026 09:26] | FILE_CREATED | admin-user-mgmt | src/admin/.../dao/DaoException, AuditDao, AdminAuthDao, UserDao, LoginHistoryDao, GroupDao; controller/Async.java
[03/12/2026 09:26] | FILE_MODIFIED | admin-user-mgmt | AdminApp (close pool on stop), AdminNavigator (form/reset dialogs take the user and a callback, showUsers), AdminLoginController, AdminMainController, UsersController, UserFormController, ResetPasswordController, LoginLogController, GroupsController; AdminLoginView, UsersView, UserFormDialog, ResetPasswordDialog, LoginLogView, GroupsView .fxml
[03/12/2026 09:26] | FILE_MODIFIED | admin-user-mgmt | sample/SampleData.java - removed the S11–S13 records and lists (now in model/ and the database); removed .gitkeep in dao/, db/, model/
[03/12/2026 09:26] | FILE_CREATED | admin-user-mgmt | src/admin/src/test/.../TestDb.java, AdminDaoTest.java, AdminScreensTest.java; FILE_MODIFIED FxTestSupport (waitUntil, nodes), NavigationTest (opens the main window without login), FxmlLoadTest, ScreenshotTool (model records)
[03/12/2026 09:26] | DECISION | admin-user-mgmt | GroupMember gains 'since' and also serves the S11 friends tab; AdminUser record added for audit snapshots; AdminScreensTest added for UI checks that need the database (plan iteration 1)
[03/12/2026 09:26] | CODE_DONE | admin-user-mgmt | Steps 1-5 coded
[03/12/2026 09:26] | VERIFIED | admin-user-mgmt | ./mvnw -q -o -pl src/admin -am verify exit 0 without a database: FxmlLoadTest 20/20, NavigationTest 4/4; AdminDaoTest and AdminScreensTest skipped (0 run) because -Dchat.config is not set
[03/12/2026 09:26] | BLOCKED | admin-user-mgmt | Criteria 1-8 need the Supabase run: waiting for the user to put db.* in a local config.properties (never committed)

### [06/12/2026]
[06/12/2026 19:05] | SESSION_START | admin-user-mgmt | Finish T10 on the user's request (with T6 push of auth-ui-2 and T1 PRs #17-#22)
[06/12/2026 19:05] | BUG_FOUND | admin-user-mgmt | Database tests could not connect: config.properties still held the Supabase sample host
[06/12/2026 19:10] | DECISION | admin-user-mgmt | Given by user: use the local PostgreSQL 17 instead of Supabase; user created chatdb, loaded schema.sql + demo_data.sql and filled db.* (never committed)
[06/12/2026 19:14] | BUG_FOUND | admin-user-mgmt | TestDb fixture: INSERT ... SELECT ... UNION ALL into conversations failed, created_at resolved to text
[06/12/2026 19:14] | BUG_FIXED | admin-user-mgmt | TestDb.java - timestamptz casts (and NULL::timestamptz) in the conversations and friendships fixture inserts
[06/12/2026 19:16] | BUG_FOUND | admin-user-mgmt | AdminScreensTest 0/4: waitShows only searched Window.getWindows(), which does not list the never-shown main stage
[06/12/2026 19:18] | BUG_FIXED | admin-user-mgmt | AdminScreensTest.java - search the main stage plus open dialogs; timeout message lists the labels on screen
[06/12/2026 19:20] | VERIFIED | admin-user-mgmt | ./mvnw -q -o -pl src/admin -am clean verify -Dchat.config=<repo>/config.properties exit 0 on PostgreSQL 17.12: AdminDaoTest 10/10, AdminScreensTest 4/4, FxmlLoadTest 20/20, NavigationTest 4/4 (criteria 1-8 PASS)
[06/12/2026 19:20] | VERIFIED | admin-user-mgmt | ./mvnw -q -o clean verify exit 0, 71 tests, database tests skipped without -Dchat.config (criterion 9 PASS)
[06/12/2026 19:25] | DOC_CREATED | admin-user-mgmt | Created docs/frontend/ai/admin-user-mgmt/admin-user-mgmt.md; plan.md iteration 2, Status DONE
[06/12/2026 19:25] | COMMIT_REMINDER | admin-user-mgmt | Commit made on the user's request as feat(admin-user-mgmt): manage users, login log and groups in AdminApp over JDBC, authored by JuliaTrang, no co-author line; draft PR because the branch carries PR #14-#15 and #17
[06/12/2026 19:25] | SESSION_END | admin-user-mgmt | T10 done; next per tracking: T5 TcpServerConnection, T2 api/ + mock against protocol.md

### [08/12/2026]

```
[08/12/2026 09:25] | SESSION_START | global | Started the requested planning-only review of stacked backend PRs #14, #15, and #16.
[08/12/2026 09:26] | DECISION | socket-server | Proposed a 1 MiB inbound UTF-8 frame limit excluding LF, throwable logging in Dispatcher, and documented config lookup with an explicit shared config path.
[08/12/2026 09:26] | DECISION | auth-server | Proposed a copyable Maven command and PostgreSQL setup for AuthFlowTest, including how to confirm six cases executed with no skips.
[08/12/2026 09:26] | DECISION | friend-server | Proposed USER-only search and invitation recipients, with regression checks for NOT_FOUND, unchanged invitation state, and normal USER behavior.
[08/12/2026 09:26] | NOTE | global | Two-UserApp K1 and K2 depend on the real TCP adapter tracked in PR #17. Backend checks will run with TCP and PostgreSQL first.
[08/12/2026 09:26] | SESSION_END | global | Recorded the plan on the checked-out auth-server branch. Awaiting user approval before feature edits and branch-by-branch implementation.
```

```
[08/12/2026 10:59] | SESSION_START | auth-server | Started approved review follow-up on feature/auth-server.
[08/12/2026 10:59] | PLAN_APPROVED | auth-server | User explicitly approved the M1 to M3 follow-up on 08/12/2026.
```

```
[08/12/2026 10:59] | PLAN_UPDATED | auth-server | Added review follow-up iteration 2 to docs/backend/ai/auth-server/plan.md.
```

```
[08/12/2026 11:05] | FILE_MODIFIED | auth-server | Documented the disposable PostgreSQL setup, optional demo data, explicit config path, and Surefire report in README.md and the auth-server guide.
[08/12/2026 11:05] | BUG_FOUND | auth-server | The initial test config used chat.port=0, which ChatProperties rejects. Corrected the guide and reran with unused ports in the supported range.
[08/12/2026 11:05] | VERIFIED | auth-server | Maven verify on PostgreSQL 17.11 passed all 65 tests, including all six AuthFlowTest cases with zero skips.
[08/12/2026 11:05] | COMMIT_REMINDER | auth-server | Keep this follow-up separate as feat(auth-server): document PostgreSQL auth flow verification.
[08/12/2026 11:05] | SESSION_END | auth-server | PR #15 test instructions and backend verification are ready. K1 through two UserApps awaits TcpServerConnection.
```

```
[08/12/2026 14:47] | SESSION_START | profile-server | Prepared the approved M5 plan on feature/profile-server from the M2 branch.
[08/12/2026 14:47] | PLAN_CREATED | profile-server | Recorded S09 profile PATCH, password change, field errors and TCP/PostgreSQL verification.
[08/12/2026 14:47] | PLAN_APPROVED | profile-server | Minh approved M5 and confirmed that a successful password change must revoke the session after the response.
[08/12/2026 14:47] | SESSION_END | profile-server | Delivered the approved plan. Implementation and execution of tests are pending.
```

```
[08/12/2026 14:59] | SESSION_START | profile-server | Started approved M5 implementation on feature/profile-server.
[08/12/2026 14:59] | PLAN_UPDATED | profile-server | Documented credential and session publication ordering in AuthService.
[08/12/2026 14:59] | CODE_WRITTEN | profile-server | Implemented profile PATCH and password change with ACK before socket close.
[08/12/2026 14:59] | VERIFIED | profile-server | Maven verify passed all 71 tests on PostgreSQL 17.11, including six ProfileFlowTest and six AuthFlowTest cases.
[08/12/2026 14:59] | DOC_UPDATED | profile-server | Recorded the confirmed password-change protocol and the remaining real TCP S09 check.
```

```
[08/12/2026 15:01] | VERIFIED | profile-server | A separate checkout with M1 transport fixes and M2 through M5 passed all 88 tests against PostgreSQL 17.11 with zero failures, errors or skips.
[08/12/2026 15:01] | COMMIT_REMINDER | profile-server | Keep M5 separate as feat(profile-server): implement profile and password updates.
[08/12/2026 15:01] | SESSION_END | profile-server | Delivered and verified M5 backend. S09 acceptance awaits UserApp TCP transport.
```

```
[08/12/2026 10:59] | SESSION_START | friend-server | Started approved review follow-up on feature/friend-server.
[08/12/2026 10:59] | PLAN_APPROVED | friend-server | User explicitly approved the M1 to M3 follow-up on 08/12/2026.
```

```
[08/12/2026 10:59] | PLAN_UPDATED | friend-server | Added review follow-up iteration 1 to docs/backend/ai/friend-server/plan.md.
```

```
[08/12/2026 11:05] | BUG_FIXED | friend-server | Restricted people search and invitation recipients to USER. An ADMIN target returns NOT_FOUND without a stored invitation.
[08/12/2026 11:05] | VERIFIED | friend-server | Combined Maven verify with the M1 and M3 runtime patches passed 77 tests against PostgreSQL 17.11, including 10 FriendFlowTest and 6 AuthFlowTest cases.
[08/12/2026 11:05] | COMMIT_REMINDER | friend-server | Keep this follow-up separate as feat(friend-server): restrict friend operations to user accounts.
[08/12/2026 11:05] | SESSION_END | friend-server | PR #16 review fix verified with the stacked backend. K2 through two UserApps awaits TcpServerConnection.
```

```
[08/12/2026 13:22] | SESSION_START | chat-1-1-server | Reviewed the M4 roadmap, socket contract, SQL and M3 TCP delivery pattern.
[08/12/2026 13:22] | PLAN_CREATED | chat-1-1-server | Prepared the private chat server plan and two-UserApp K3 acceptance scenario.
[08/12/2026 13:22] | SESSION_END | chat-1-1-server | Submitted the plan for approval. Implementation and K3 verification are pending.
```

```
[08/12/2026 13:28] | SESSION_START | chat-1-1-server | Implementing M4 on feature/chat-1-1-server.
[08/12/2026 13:28] | PLAN_APPROVED | chat-1-1-server | Minh requested implementation of the M4 plan.
[08/12/2026 13:28] | PLAN_UPDATED | chat-1-1-server | Added the existing message enum and push service to the implementation file list.
```

```
[08/12/2026 13:37] | CODE_WRITTEN | chat-1-1-server | Implemented private conversation opening, send and push, sidebar, history, and read state.
[08/12/2026 13:37] | VERIFIED | chat-1-1-server | Maven verify passed 80 tests on PostgreSQL 17.11 with zero skips, including five ChatFlowTest cases. Two TCP test clients passed the online/offline K3 flow.
[08/12/2026 13:37] | DOC_UPDATED | chat-1-1-server | Recorded verified private commands and the two-UserApp K3 steps. Current UserApp branches use mock transport.
[08/12/2026 13:37] | COMMIT_REMINDER | chat-1-1-server | Keep M4 separate as feat(chat-1-1-server): implement private TCP chat.
```

```
[08/12/2026 13:37] | VERIFIED | chat-1-1-server | Separate checkout with the M1 transport review patch and M3 base passed 82 tests, with 0 failures, errors, or skips.
[08/12/2026 13:37] | SESSION_END | chat-1-1-server | M4 backend delivered on feature/chat-1-1-server. GUI K3 awaits UserApp TCP integration.
```

```
[08/12/2026 15:56] | SESSION_START | chat-history-server | Reviewed the M6 protocol and M4 message visibility.
[08/12/2026 15:56] | PLAN_CREATED | chat-history-server | Prepared the private history plan for hide, clear, search and jump with PostgreSQL and TCP verification.
[08/12/2026 15:56] | SESSION_END | chat-history-server | Delivered the M6 plan for approval. Implementation is pending.
```

```
[08/12/2026 16:20] | SESSION_START | chat-history-server | Started M6 implementation from cb129b1.
[08/12/2026 16:20] | PLAN_APPROVED | chat-history-server | Minh approved implementation of the committed M6 plan.
```

```
[08/12/2026 16:26] | PLAN_UPDATED | chat-history-server | Documented Unicode search collation and deterministic send/clear tests.
[08/12/2026 16:26] | CODE_WRITTEN | chat-history-server | Implemented private message hiding, history clearing, visible search and loading around an anchor.
[08/12/2026 16:26] | VERIFIED | chat-history-server | Targeted PostgreSQL verification passed all six ChatHistoryFlowTest cases and five ChatFlowTest cases.
```

```
[08/12/2026 16:28] | VERIFIED | chat-history-server | Maven verify passed all 86 tests on PostgreSQL 17.11 with zero failures, errors or skips. The K4 history and search scenario passed with two TCP clients.
[08/12/2026 16:28] | DOC_UPDATED | chat-history-server | Recorded M6 private command coverage and the remaining UserApp acceptance in the feature documentation.
[08/12/2026 16:28] | COMMIT_REMINDER | chat-history-server | Keep M6 implementation separate as feat(chat-history-server): implement private chat history operations.
[08/12/2026 16:28] | SESSION_END | chat-history-server | Delivered verified M6 backend. UserApp K4 acceptance awaits the TCP transport.
```

### [12/12/2026]

```
[12/12/2026 19:21] | SESSION_START | chat-history-server | Reviewed M6 backend changes and commit readiness.
[12/12/2026 19:24] | NOTE | chat-history-server | The container rejects the JDBC startup timezone Asia/Saigon. Reran Maven with -Duser.timezone=Asia/Ho_Chi_Minh.
[12/12/2026 19:25] | VERIFIED | chat-history-server | Maven verify on a fresh PostgreSQL 17.11 schema passed all 86 tests with zero failures, errors or skips, including six M6 and five M4 flow cases.
[12/12/2026 19:25] | COMMIT_REMINDER | chat-history-server | Keep the M6 code, flow test and feature documentation in the feature commit. The existing tracking.md changes cover a separate progress update.
[12/12/2026 19:25] | SESSION_END | chat-history-server | M6 backend is ready for its feature commit. The real UserApp K4 check remains pending.
```

```
[12/12/2026 19:59] | SESSION_START | auth-server | Started the follow-up for Trang's PR review.
[12/12/2026 19:59] | PLAN_APPROVED | auth-server | Minh approved the review fixes before implementation.
[12/12/2026 19:59] | PLAN_UPDATED | auth-server | Recorded iteration 3 and its verification in the feature plan.
```

```
[12/12/2026 20:03] | CODE_DONE | auth-server | Shortened socket write locking, preserved login reply ordering and session ownership, rejected future birth dates, and made the demo seed repeatable.
[12/12/2026 20:03] | VERIFIED | auth-server | Maven verify passed 67 tests on disposable PostgreSQL 17.11, including 6 auth flow cases and 4 socket cases. Both new socket ordering checks passed. Running demo_data.sql twice preserved all four users and a changed password hash.
[12/12/2026 20:03] | COMMIT_REMINDER | auth-server | Prepare a separate fix(auth-server): address session and validation review commit for PR #15.
```

```
[12/12/2026 20:05] | BUG_FOUND | auth-server | The combined test showed that forcing logout could close a replaced socket before its accepted request received UNAUTHENTICATED.
[12/12/2026 20:05] | BUG_FIXED | auth-server | Defer FORCE_LOGOUT until the in-flight reply. Ordinary pushes still proceed while the handler is running.
```

```
[12/12/2026 20:07] | VERIFIED | auth-server | Final Maven verify passed 67 tests on PostgreSQL 17.11. The combined M1-M3 run passed 80 tests including the in-flight replacement regression and M1 frame-limit tests, with zero failures, errors or skips.
[12/12/2026 20:07] | SESSION_END | auth-server | PR #15 review fixes are verified in the local auth-server checkout.
```

```
[12/12/2026 19:59] | SESSION_START | friend-server | Started the follow-up for Trang's PR review.
[12/12/2026 19:59] | PLAN_APPROVED | friend-server | Minh approved the review fixes before implementation.
[12/12/2026 19:59] | PLAN_UPDATED | friend-server | Recorded iteration 2 and its verification in the feature plan.
```

```
[12/12/2026 20:03] | CODE_DONE | friend-server | Moved push database checks outside socket locking and filtered pending invitations with locked or deleted peers before paging.
```

```
[12/12/2026 20:05] | BUG_FIXED | friend-server | Shortened invitation test usernames to fit the database constraint. The combined run also exposed the in-flight replacement reply ordering fixed on M2.
```

```
[12/12/2026 20:07] | VERIFIED | friend-server | Maven verify passed 76 tests on the M3 checkout and 80 on the combined M1-M3 snapshot, with zero failures, errors or skips. All 11 FriendFlowTest cases passed, including invitation visibility and session replacement.
[12/12/2026 20:07] | COMMIT_REMINDER | friend-server | Prepare a separate fix(friend-server): address push and invitation review commit for PR #16.
[12/12/2026 20:07] | SESSION_END | friend-server | PR #16 review fixes are verified in the local friend-server checkout.
```

### [08/12/2026]

```
[08/12/2026 10:59] | SESSION_START | socket-server | Started approved review follow-up on feature/socket-server.
[08/12/2026 10:59] | PLAN_APPROVED | socket-server | User explicitly approved the M1 to M3 follow-up on 08/12/2026.
```

```
[08/12/2026 10:59] | PLAN_UPDATED | socket-server | Added review follow-up iteration 1 to docs/backend/ai/socket-server/plan.md.
```

```
[08/12/2026 11:05] | FILE_MODIFIED | socket-server | Capped inbound frames in ClientSession, logged the Dispatcher throwable, and updated README.md and protocol.md.
[08/12/2026 11:05] | VERIFIED | socket-server | Offline Maven verify passed 59 tests with zero failures, errors, or skips. Both packaged JAR config modes passed with PostgreSQL 17.11. Checked the handler stack trace and generic client error.
[08/12/2026 11:05] | COMMIT_REMINDER | socket-server | Keep this follow-up separate as feat(socket-server): address TCP transport review.
[08/12/2026 11:05] | SESSION_END | socket-server | PR #14 review updates are ready for a separate commit on feature/socket-server.
```

### [12/12/2026]

```
[12/12/2026 08:57] | SESSION_START | socket-client | Started iteration 1 of socket-client on feature/socket-client: merge main (PR #14) and add TcpServerConnection (task T5).
[12/12/2026 08:57] | FILE_MODIFIED | socket-client | Merged origin/main into feature/socket-client; resolved src/common/pom.xml by taking main (adds Jackson, keeps optional JavaFX and junit) and the work-log tracker rows by keeping socket-server and auth-server from main and socket-client from this branch. Offline Maven verify passed 70 tests.
[12/12/2026 08:57] | PLAN_APPROVED | socket-client | User approved on 12/12/2026 ("ok luÃ´n") the proposed step: merge main into PR #17 and build TcpServerConnection with reconnect, {} payload and error.field.
[12/12/2026 08:57] | PLAN_UPDATED | socket-client | Added [ITERATION 1 - 12/12] to docs/frontend/ai/socket-client/plan.md: lazy TCP connect, reqId matching, typed pushes, ServerException.field, AppSession reopens after server close. Iteration 1.
[12/12/2026 08:57] | CODE_START | socket-client | Started TcpServerConnection, ServerException.field and AppSession reconnect.
```

```
[12/12/2026 09:04] | FILE_CREATED | socket-client | src/user/src/main/java/com/chatapp/user/net/TcpServerConnection.java - java.net.Socket client: lazy connect on the writer thread, rising reqId, {} for null payload, reader thread matches answers by reqId, typed pushes from a constructor map, onClosed before pending futures fail.
[12/12/2026 09:04] | FILE_MODIFIED | socket-client | src/user/src/main/java/com/chatapp/user/net/ServerException.java - added field() for error.field and a 3-argument constructor; the 2-argument constructor stays for the mock.
[12/12/2026 09:04] | FILE_MODIFIED | socket-client | src/user/src/main/java/com/chatapp/user/AppSession.java - chat.mock=false now creates a TcpServerConnection on demand from chat.host/chat.port and forgets it when it closes, so the next call reopens; empty PUSH_TYPES map for UI features to fill.
[12/12/2026 09:04] | FILE_CREATED | socket-client | src/user/src/test/java/com/chatapp/user/net/TcpServerConnectionTest.java and src/user/src/test/java/com/chatapp/user/AppSessionTest.java - 8 and 3 tests against a local ServerSocket.
[12/12/2026 09:04] | BUG_FOUND | socket-client | Compile error: TcpServerConnection implemented offPush, which this branch's ServerConnection does not declare (added later by friend-ui).
[12/12/2026 09:04] | BUG_FIXED | socket-client | Removed offPush from TcpServerConnection on this branch; recorded in plan.md and socket-client.md that it must be added when merging into friend-ui.
[12/12/2026 09:04] | DECISION | socket-client | onClosed listeners run before pending futures fail, so a caller reacting to a failed request (for example after LOGOUT) already gets a new connection from AppSession; found while writing AppSessionTest.
[12/12/2026 09:04] | CODE_DONE | socket-client | Iteration 1 implementation finished.
[12/12/2026 09:04] | VERIFIED | socket-client | Criteria 1, 6-10: offline Maven verify passed 81 tests with zero failures, errors or skips (TcpServerConnectionTest 8/8, AppSessionTest 3/3). Manual run against Minh's server.jar from feature/profile-server on disposable database chatdb_tcpcheck (schema.sql + demo_data.sql, dropped afterwards): 7/7 checks pass (typed LOGIN profile, VALIDATION field=email, LOGOUT with null payload, reconnect after server close, FORBIDDEN for demo_admin, second LOGIN, server error while logged in). Raw socket check confirmed UTF-8 error messages; garbled text in the Windows console was display only.
[12/12/2026 09:04] | NOTE | socket-client | UI branches (auth-ui to auth-ui-2) still read the error field from ServerException.getMessage() and use draft records that differ from AuthDto/FriendDto/ChatDto; left unchanged here (task T2, out of scope).
[12/12/2026 09:04] | DOC_CREATED | socket-client | Updated docs/frontend/ai/socket-client/socket-client.md for iteration 1 (files, socket messages, tests 6-8, technical notes, known issues) and closed plan.md iteration 1 with all criteria PASS.
[12/12/2026 09:04] | COMMIT_REMINDER | socket-client | Separate commit: feat(socket-client): add TcpServerConnection and reconnect after server close.
[12/12/2026 09:04] | SESSION_END | socket-client | PR #17 now has main merged and a working TcpServerConnection; next: merge socket-client down the UI stack and do T2.
[12/12/2026 09:59] | SESSION_START | auth-ui | Started step 1 of the 12/12 session: merging feature/socket-client (PR #17, d33b113) down the UI stack with merge commits, beginning with feature/auth-ui.
[12/12/2026 09:59] | FILE_MODIFIED | auth-ui | Merged feature/socket-client into feature/auth-ui; docs/ai/work-log.md kept the entries of both sides and the newest tracker rows (socket-server, auth-server, socket-client from PR #17; auth-ui from this branch).
[12/12/2026 09:59] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/AppSession.java - merge conflict: kept currentUser/endSession and MockAuth.install from auth-ui and the TCP connection with forget() from socket-client; FORCE_LOGOUT and onClosed->endSession now attach to every new connection through watch(), called for the mock in open() and for each TcpServerConnection in connection().
[12/12/2026 09:59] | VERIFIED | auth-ui | Offline Maven verify after the merge passed: 96 tests, 0 failures, 0 errors.
[12/12/2026 10:01] | FILE_MODIFIED | friend-ui | Merged feature/auth-ui (now containing feature/socket-client) into feature/friend-ui; docs/ai/work-log.md merged without conflict, tracker rows checked.
[12/12/2026 10:01] | FILE_MODIFIED | friend-ui | src/user/src/main/java/com/chatapp/user/AppSession.java - merge conflict: MockFriends.install added next to MockAuth.install in the mock branch of open(); PUSH_TYPES now maps FRIEND_STATUS to FriendApi.FriendStatus for TcpServerConnection.
[12/12/2026 10:01] | FILE_MODIFIED | friend-ui | src/user/src/main/java/com/chatapp/user/net/TcpServerConnection.java - implements offPush, which ServerConnection declares on this branch (planned in socket-client iteration 1).
[12/12/2026 10:01] | FILE_MODIFIED | friend-ui | src/user/src/test/java/com/chatapp/user/net/TcpServerConnectionTest.java - added offPushStopsOnlyThatListener.
[12/12/2026 10:01] | VERIFIED | friend-ui | Offline Maven verify after the merge passed: 118 tests, 0 failures, 0 errors.
[12/12/2026 10:01] | FILE_MODIFIED | chat-1-1-ui | Merged feature/friend-ui (now containing feature/auth-ui and feature/socket-client) into feature/chat-1-1-ui; docs/ai/work-log.md merged without conflict, tracker rows checked.
[12/12/2026 10:01] | FILE_MODIFIED | chat-1-1-ui | src/user/src/main/java/com/chatapp/user/AppSession.java - merge conflict: the mock branch of open() installs MockChat.install(mock, MockFriends.install(mock)); PUSH_TYPES adds MESSAGE_NEW -> ChatApi.MessageNew.
[12/12/2026 10:01] | VERIFIED | chat-1-1-ui | Offline Maven verify after the merge passed: 146 tests, 0 failures, 0 errors.
[12/12/2026 10:02] | FILE_MODIFIED | auth-ui | Merged feature/chat-1-1-ui (now containing friend-ui, auth-ui and socket-client) into feature/auth-ui-2; docs/ai/work-log.md merged without conflict, tracker rows checked.
[12/12/2026 10:02] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/AppSession.java - import conflict only: kept AuthApi.Profile (currentUser type on this branch) and added the ChatApi/FriendApi imports used by PUSH_TYPES.
[12/12/2026 10:02] | VERIFIED | auth-ui | Offline Maven verify on feature/auth-ui-2 after the merge passed: 164 tests, 0 failures, 0 errors.
[12/12/2026 10:09] | PLAN_APPROVED | auth-ui | User's 12/12 session instructions (step 2) spell out the iteration-4 changes: error.field in RegisterController, MockAuth errors with field, FORBIDDEN text, logout without the lost-connection notice, keep client records while PRs #15/#25 are open.
[12/12/2026 10:09] | PLAN_UPDATED | auth-ui | Added [ITERATION 4 - 12/12] to docs/frontend/ai/auth-ui/plan.md (numbered after iterations 2-3 on feature/auth-ui-2): real-server LOGIN shape, error.field, FORBIDDEN; criteria 5-6.
[12/12/2026 10:09] | BUG_FOUND | auth-ui | protocol.md on feature/profile-server: LOGIN answers {profile:{...}}, but AuthApi.login on this branch read a flat LoginResult, so every field would be empty with the real server.
[12/12/2026 10:09] | DECISION | auth-ui | PRs #15/#25 are still open, so AuthDto is not on main: kept the client records and added ProfileResult(LoginResult profile), the name feature/auth-ui-2 already uses, instead of copying Minh's file.
[12/12/2026 10:09] | CODE_START | auth-ui | Iteration 4 on feature/auth-ui.
[12/12/2026 10:09] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/api/AuthApi.java - ProfileResult record; login returns it.
[12/12/2026 10:09] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/controller/LoginController.java - stores result.profile().
[12/12/2026 10:09] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/controller/RegisterController.java - CONFLICT field read from ServerException.field() instead of getMessage().
[12/12/2026 10:09] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/net/ErrorText.java - FORBIDDEN -> 'Tài khoản quản trị chỉ dùng AdminApp.'
[12/12/2026 10:09] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/net/MockAuth.java - LOGIN answers ProfileResult; errors carry a Vietnamese message and field (username/email) like the server.
[12/12/2026 10:09] | FILE_MODIFIED | auth-ui | src/user/src/test/java/com/chatapp/user/AuthApiTest.java - reads .profile(), asserts field() and the FORBIDDEN text.
[12/12/2026 10:09] | BUG_FIXED | auth-ui | LOGIN result now read through ProfileResult, matching the server's {profile} answer.
[12/12/2026 10:09] | CODE_DONE | auth-ui | Iteration 4 implementation finished.
[12/12/2026 10:09] | VERIFIED | auth-ui | Criterion 5: offline Maven verify passed, 96 tests, 0 failures, 0 errors.
[12/12/2026 10:09] | VERIFIED | auth-ui | Criterion 6 (K1) PASS 12/12: server from feature/profile-server (ff8a19c) on DB chatdb_k1, port 19999; a temporary driver outside the repo drove the real S01/S02/main FXML (register, duplicate username/email under their fields, login, FORCE_LOGOUT from a second TcpServerConnection with the 'đăng nhập ở máy khác' notice and no lost-connection notice, login again, logout with no notice, login again, wrong password, demo_admin FORBIDDEN text). No error in the server log. First run flagged the logout check, caused by the driver reading noticeLabel without its hidden noticeBox parent; fixed in the driver, not the app.
[12/12/2026 10:09] | DOC_CREATED | auth-ui | Updated docs/frontend/ai/auth-ui/auth-ui.md for iteration 4 (files, protocol table, K1 test rows, known issues).
[12/12/2026 10:09] | COMMIT_REMINDER | auth-ui | Separate commit: feat(auth-ui): read LOGIN profile and error.field from the real server.
[12/12/2026 10:10] | FILE_MODIFIED | friend-ui | Merged feature/auth-ui iteration 4 (050c086) into feature/friend-ui; work-log conflict resolved by keeping the entries of both sides in time order; offline Maven verify passed, 118 tests, 0 failures.
[12/12/2026 10:11] | FILE_MODIFIED | chat-1-1-ui | Merged feature/friend-ui (with feature/auth-ui iteration 4) into feature/chat-1-1-ui; work-log conflict resolved by keeping both sides in time order; offline Maven verify passed, 146 tests, 0 failures.
[12/12/2026 10:13] | FILE_MODIFIED | auth-ui | Merged feature/chat-1-1-ui (carrying feature/auth-ui iteration 4) into feature/auth-ui-2. Conflicts: MockAuth.java and AuthApiTest.java kept this branch's round-2 code with the iteration-4 Vietnamese messages and error.field for LOGIN/REGISTER plus the FORBIDDEN text test; AuthApi.java dropped the duplicate ProfileResult(LoginResult) because this branch's ProfileResult(Profile) replaces it; plan.md kept iterations 1-3 and added iteration 4; auth-ui.md merged both rounds; work-log kept both sides in time order. Offline Maven verify passed, 164 tests, 0 failures.
[12/12/2026 10:14] | PLAN_APPROVED | auth-ui | User's 12/12 session instructions (step 2, S09 part on #21) set the iteration-5 behaviour: field() for UPDATE_PROFILE and CHANGE_PASSWORD errors, return to S01 with 'Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới.' and no lost-connection notice, mock keeps its connection.
[12/12/2026 10:14] | PLAN_UPDATED | auth-ui | Added [ITERATION 5 - 12/12] to docs/frontend/ai/auth-ui/plan.md: S09 on the real server (error.field, birthDate/gender error labels, password change ends the session); criteria 7-8; assumption 10 retired.
[12/12/2026 10:14] | CODE_START | auth-ui | Iteration 5 on feature/auth-ui-2.
[12/12/2026 10:18] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/controller/ProfileController.java - save errors by error.field (CONFLICT email; VALIDATION fullName/email/birthDate/gender with the server message), password errors by field(); a successful CHANGE_PASSWORD clears the user in the completion callback and opens S01 with 'Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới.'; passwordNotice and the local flag update removed.
[12/12/2026 10:18] | FILE_MODIFIED | auth-ui | src/user/src/main/resources/com/chatapp/user/view/ProfileView.fxml - birthDateError and genderError labels; passwordNotice removed.
[12/12/2026 10:18] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/Navigator.java - removed refreshPasswordReminder(), orphaned by the ProfileController change (Rule 11); MainController.refreshPasswordReminder() kept, used by initialize().
[12/12/2026 10:18] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/net/MockAuth.java - UPDATE_PROFILE and CHANGE_PASSWORD errors carry a Vietnamese message and field like the server; the mock keeps its connection after a password change.
[12/12/2026 10:18] | FILE_MODIFIED | auth-ui | src/user/src/test/java/com/chatapp/user/AuthApiTest.java and ProfileScreenTest.java - assert field(); return to S01 after a change; VALIDATION birthDate from a stubbed handler shown under its field; banner gone after logging in with the new password (2 old tests about the S09 note and the local flag replaced).
[12/12/2026 10:18] | CODE_DONE | auth-ui | Iteration 5 implementation finished.
[12/12/2026 10:18] | VERIFIED | auth-ui | Criterion 7: offline Maven verify on feature/auth-ui-2 passed, 164 tests, 0 failures, 0 errors.
[12/12/2026 10:18] | VERIFIED | auth-ui | Criterion 8 (K1 S09) PASS 10/10 against feature/profile-server on chatdb_k1: profile shown, save, taken email and a server-rejected email (no-break space, VALIDATION email) under the email field, wrong current password under its field, password change back to S01 with the notice and no lost-connection notice, old password rejected, new one accepted. K1 S01/S02 driver rerun on this branch: 12/12. No error in the server log.
[12/12/2026 10:18] | NOTE | auth-ui | Client AuthRules email pattern uses ASCII \s while the server uses UNICODE_CHARACTER_CLASS; harmless (the server re-checks) and not changed.
[12/12/2026 10:18] | DOC_CREATED | auth-ui | Updated docs/frontend/ai/auth-ui/auth-ui.md for iteration 5 (S09 files, protocol rows, notes, test rows 13-14, known issues).
[12/12/2026 10:18] | COMMIT_REMINDER | auth-ui | Separate commit: feat(auth-ui): run S09 on the real server and return to S01 after a password change.
[12/12/2026 10:20] | SESSION_START | friend-ui | Started step 3 of the 12/12 session: FriendApi against the real server (K2) on feature/friend-ui (PR #19).
[12/12/2026 10:20] | PLAN_APPROVED | friend-ui | User's 12/12 session instructions (step 3) list every client/server difference to fix (pages, q, direction, recipientUserId, requestId/action, CANCEL via RESPOND, blockedByMe, friendsSince/blockedAt).
[12/12/2026 10:20] | PLAN_UPDATED | friend-ui | Added [ITERATION 2 - 12/12] to docs/frontend/ai/friend-ui/plan.md: FriendApi follows FriendDto and protocol.md on feature/chat-1-1-server; criteria 6-7.
[12/12/2026 10:20] | DECISION | friend-ui | PR #16 (FriendDto) is not merged into main, so FriendApi keeps client records shaped like FriendDto instead of copying Minh's file.
[12/12/2026 10:20] | CODE_START | friend-ui | Iteration 2 on feature/friend-ui.
[12/12/2026 10:27] | FILE_MODIFIED | friend-ui | src/user/src/main/java/com/chatapp/user/api/FriendApi.java - records shaped like FriendDto (PublicUser, Friend+friendsSince, FriendRequest with requestId/sender/recipient/status, BlockedUser+blockedAt, SearchResult+pendingRequestId/blockedByMe/canStartPrivateChat, Relation without BLOCKED); page records with Paged<T>; every page loaded (pageSize 50); sendRequest returns the saved request; cancel/respond by requestId through FRIEND_REQUEST_RESPOND.
[12/12/2026 10:27] | FILE_MODIFIED | friend-ui | src/user/src/main/java/com/chatapp/user/net/MockFriends.java - answers in pages with request ids and blockedByMe; FRIEND_REQUEST_CANCEL removed (CANCEL through RESPOND); SEND accepts at once when the other side had invited; Vietnamese error messages.
[12/12/2026 10:27] | FILE_MODIFIED | friend-ui | src/user/src/main/java/com/chatapp/user/controller/FriendsController.java - request rows use sender/requestedAt and requestId; FRIEND_STATUS keeps friendsSince.
[12/12/2026 10:27] | FILE_MODIFIED | friend-ui | src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java - blockedByMe replaces Relation.BLOCKED; rows redraw from the action's answer (new requestId, FRIEND when accepted at once); cancel/accept/reject use pendingRequestId.
[12/12/2026 10:27] | FILE_MODIFIED | friend-ui | src/user/src/test/java/com/chatapp/user/FriendApiTest.java and FriendScreensTest.java - new shapes; new cases every page loaded, accept at once, blockedByMe.
[12/12/2026 10:27] | BUG_FOUND | friend-ui | First build: MockFriends answered FRIEND_REQUEST_RESPOND with RequestResult while FriendApi reads Void (ClassCastException in the mock); FriendScreensTest stub still returned Friend[0].
[12/12/2026 10:27] | BUG_FIXED | friend-ui | Mock RESPOND returns null (FriendApi does not read the answer); the test stub returns an empty FriendPage.
[12/12/2026 10:27] | CODE_DONE | friend-ui | Iteration 2 implementation finished.
[12/12/2026 10:27] | VERIFIED | friend-ui | Criterion 6: offline Maven verify passed, 121 tests, 0 failures, 0 errors.
[12/12/2026 10:27] | VERIFIED | friend-ui | Criterion 7 (K2) PASS 16/16 against feature/chat-1-1-server (f81e443) on chatdb_k1: demo_an on the real S06/S07/D05, demo_binh as a second TcpServerConnection; search, send, cancel, invite shown live, accept, offline/online live, block through D05 (BLOCKED for the other side, Đã chặn row), unblock without friendship, friends again, remove through D05. One driver check first failed because the driver nested an FX call; fixed in the driver. No error in the server log.
[12/12/2026 10:27] | DOC_CREATED | friend-ui | Updated docs/frontend/ai/friend-ui/friend-ui.md for iteration 2 (files, protocol table, K2 rows, known issues).
[12/12/2026 10:27] | COMMIT_REMINDER | friend-ui | Separate commit: feat(friend-ui): follow the real friend protocol (pages, request ids, blockedByMe).
[12/12/2026 10:29] | FILE_MODIFIED | chat-1-1-ui | Merged feature/friend-ui iteration 2 (be60ec0) into feature/chat-1-1-ui. MockFriends.java conflict: kept this branch's instance state shared with MockChat (user, idOf, findable, blockedByMe, blockedMe) with friend-ui's protocol handlers (pages, request ids, blockedByMe, CANCEL through RESPOND); blocked is now a map with blockedAt. ChatController.java: the FRIEND_STATUS update keeps friendsSince (new Friend field). Offline Maven verify passed, 149 tests, 0 failures.
[12/12/2026 10:30] | FILE_MODIFIED | auth-ui | Merged feature/chat-1-1-ui (with friend-ui iteration 2) into feature/auth-ui-2; only the work-log conflicted (both sides kept in time order). Offline Maven verify passed, 167 tests, 0 failures.
[12/12/2026 10:31] | SESSION_START | chat-1-1-ui | Started step 4 of the 12/12 session: ChatApi against the real server (K3) on feature/chat-1-1-ui (PR #20).
[12/12/2026 10:31] | PLAN_APPROVED | chat-1-1-ui | User's 12/12 session instructions (step 4) list the changes: Conversation with peerIsFriend/peerOnline and without canSend/groupName/memberCount, nextAfterMessageId and afterMessageId, catch-up after reconnect, no automatic re-send after a time-out, more than 50 conversations.
[12/12/2026 10:31] | PLAN_UPDATED | chat-1-1-ui | Added [ITERATION 2 - 12/12] to docs/frontend/ai/chat-1-1-ui/plan.md: ChatApi follows ChatDto and protocol.md on feature/chat-1-1-server; criteria 8-9.
[12/12/2026 10:31] | DECISION | chat-1-1-ui | GROUP rows are dropped from the 1-1 list and the mock's sample groups removed: the server returns none before M8 and the new Conversation has no groupName/memberCount to draw them.
[12/12/2026 10:31] | QUESTION | chat-1-1-ui | Assumption to confirm with the user: a dropped connection already ends the session (S01) and the chat screen after the next login reads the newest page, so the afterMessageId catch-up runs after a send without answer while the screen stays open.
[12/12/2026 10:31] | CODE_START | chat-1-1-ui | Iteration 2 on feature/chat-1-1-ui.
[12/12/2026 14:37] | NOTE | chat-1-1-ui | The 10:31 session stopped (usage limit) after K3 and the docs, before these entries and the commit; the entries below record that work now, with the run times from that session's transcript.
[12/12/2026 14:37] | FILE_MODIFIED | chat-1-1-ui | src/user/src/main/java/com/chatapp/user/api/ChatApi.java - records shaped like ChatDto: Conversation with peerIsFriend/peerOnline, no canSend/groupName/memberCount; HistoryRequest with afterMessageId; History with nextAfterMessageId; conversations() loads every page; historyAfter(); send() times out after SEND_TIMEOUT_SECONDS (10 s).
[12/12/2026 14:37] | FILE_MODIFIED | chat-1-1-ui | src/user/src/main/java/com/chatapp/user/controller/ChatController.java - PRIVATE rows only (group branches removed); a send without answer is kept as unconfirmed with no Thử lại and starts the afterMessageId catch-up (page after page, then MARK_READ); a send refused by the server keeps Gửi lỗi — Thử lại.
[12/12/2026 14:37] | FILE_MODIFIED | chat-1-1-ui | src/user/src/main/java/com/chatapp/user/net/MockChat.java - sample groups removed; answers in the protocol shapes (paged list, peerIsFriend/peerOnline, afterMessageId oldest first with nextAfterMessageId, both marks -> VALIDATION); Vietnamese error messages.
[12/12/2026 14:37] | FILE_MODIFIED | chat-1-1-ui | src/user/src/main/java/com/chatapp/user/net/MockFriends.java - friend(id) for MockChat (peerIsFriend).
[12/12/2026 14:37] | FILE_MODIFIED | chat-1-1-ui | src/user/src/test/java/com/chatapp/user/ChatApiTest.java and ChatScreenTest.java - new shapes; new cases every conversation page loaded, afterMessageId ascending, both marks refused, unconfirmed send with catch-up.
[12/12/2026 14:37] | CODE_DONE | chat-1-1-ui | Iteration 2 implementation finished.
[12/12/2026 14:37] | VERIFIED | chat-1-1-ui | Criterion 9 (K3) PASS 10/10, twice at 10:40: server feature/chat-1-1-server (f81e443) on chatdb_k1, port 19999; a temporary driver outside the repo logged demo_an in through S01 and drove the real S04, demo_binh and demo_chi as extra TcpServerConnections: chat opens, messages both ways in real time, demo_an offline while Bình writes twice and Chi once, after login Bình's row shows 2 unread, opening shows both, MARK_READ brings it to 0, after Bình blocks An the send shows the BLOCKED text and the text stays. The first run printed 10/10 PASS but the driver did not exit (cause unknown, not in the app); the second run passed 10/10 in 4 s. No error in the server log. Test server stopped (port 19999 free).
[12/12/2026 14:37] | VERIFIED | chat-1-1-ui | Criterion 8: offline Maven verify rerun at 14:37 passed, 152 tests, 0 failures, 0 errors (ChatApiTest 10, ChatScreenTest 17).
[12/12/2026 14:37] | DOC_CREATED | chat-1-1-ui | Updated docs/frontend/ai/chat-1-1-ui/chat-1-1-ui.md for iteration 2 (files, protocol table, real-server prerequisites, K3 test rows 8-9, known issues).
[12/12/2026 14:37] | COMMIT_REMINDER | chat-1-1-ui | Separate commit: feat(chat-1-1-ui): follow the real chat protocol and never re-send an unconfirmed message.
[12/12/2026 14:39] | FILE_MODIFIED | auth-ui | Merged feature/chat-1-1-ui iteration 2 (8b449ab) into feature/auth-ui-2; only the work-log conflicted (both sides kept in time order). Offline Maven verify passed, 170 tests, 0 failures, 0 errors.
[12/12/2026 14:39] | SESSION_END | chat-1-1-ui | Steps 1-4 of the 12/12 session done: #17 merged down the stack, K1 (auth + S09) 12/12 and 10/10, K2 (friends) 16/16, K3 (1-1 chat) 10/10 against Minh's server branches; all five UserApp branches pushed. Test server stopped; DB chatdb_k1 kept until the user decides.
```

```
[12/12/2026 21:18] | SESSION_START | socket-client | Started iteration 2 of socket-client on feature/socket-client: Minh's PR #17 review (failing onClosed listener leaves requests waiting).
[12/12/2026 21:18] | PLAN_APPROVED | socket-client | User asked on 12/12/2026 to fix PR #17 as Minh's review suggests, then hand it back to Minh.
[12/12/2026 21:18] | PLAN_UPDATED | socket-client | Added [ITERATION 2 - 12/12] and criterion 11 to docs/frontend/ai/socket-client/plan.md. Iteration 2.
[12/12/2026 21:18] | FILE_MODIFIED | socket-client | src/user/src/main/java/com/chatapp/user/net/TcpServerConnection.java - shutdown runs each onClosed listener in its own try, logs a RuntimeException with System.Logger, and fails and clears pending futures in finally; listeners still run first.
[12/12/2026 21:18] | FILE_MODIFIED | socket-client | src/user/src/test/java/com/chatapp/user/net/TcpServerConnectionTest.java - added failingClosedListenerDoesNotLeavePendingRequests (first listener throws; second runs once; pending future fails with IOException; second close() adds nothing).
[12/12/2026 21:18] | VERIFIED | socket-client | Criterion 11: the new test fails on the old shutdown (IllegalStateException escapes close) and passes on the fix. Offline Maven verify passed 86 tests with zero failures, errors or skips (TcpServerConnectionTest 9/9); AuthFlowTest and FriendFlowTest ran 0 cases without a database.
[12/12/2026 21:18] | NOTE | socket-client | A throwing push listener still ends the connection through read(); not part of the review, left unchanged (Rule 11).
[12/12/2026 21:18] | FILE_MODIFIED | socket-client | Updated docs/frontend/ai/socket-client/socket-client.md (test 6, technical notes, known issues) and closed plan.md iteration 2.
[12/12/2026 21:18] | COMMIT_REMINDER | socket-client | Separate commit: fix(socket-client): keep closing when an onClosed listener fails.
[12/12/2026 21:18] | SESSION_END | socket-client | PR #17 review fix verified; next: request Minh's re-review and merge socket-client down the UI stack.
```

### [14/12/2026]

```
[14/12/2026 09:13] | SESSION_START | auth-ui | Iteration 6 of auth-ui on feature/auth-ui: Minh's PR #18 review (a LOGIN answer can restore a session FORCE_LOGOUT just ended; quick login after logout may use the closing socket).
[14/12/2026 09:13] | PLAN_APPROVED | auth-ui | User asked on 14/12/2026 to fix PR #18 as the review says, within the tracking.md scope (Excel user 1 and 5); iteration 6 of plan.md was approved on 12/12.
[14/12/2026 09:13] | FILE_MODIFIED | auth-ui | Merged origin/feature/socket-client (e8893e8, PR #17 review fix) into feature/auth-ui; no conflict.
[14/12/2026 09:13] | BUG_FOUND | auth-ui | The 12/12 draft of iteration 6 showed S01 with "Mất kết nối" whenever the session's connection closed, even with no user set: with the server down the failed connect replaced S01, its "Không kết nối được máy chủ" error and the typed username.
[14/12/2026 09:13] | BUG_FIXED | auth-ui | LoginController sets the user on the answer thread (completeLogin) and opens ChatView on FX only if AppSession.isCurrent(ticket); endSession invalidates the ticket but navigates only when a user was set.
[14/12/2026 09:13] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/AppSession.java - sessionConnection + loginId ticket (beginLogin, completeLogin, isCurrent), logout() drops a TCP connection at once, endSession ignores other connections; setCurrentUser/clearUser removed.
[14/12/2026 09:13] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/api/AuthApi.java, controller/LoginController.java, controller/MainController.java - logout through AppSession.logout(); login ticket.
[14/12/2026 09:13] | FILE_CREATED | auth-ui | src/user/src/test/java/com/chatapp/user/SessionRaceTest.java - 4 tests against a local ServerSocket with the FX thread held; AuthApiTest logs in through the ticket.
[14/12/2026 09:13] | VERIFIED | auth-ui | Criteria 7, 8: SessionRaceTest race and slow-LOGOUT cases fail on the old main code (3 of 4) and pass on the fix. Criterion 10: server-down case passes. Criterion 9: offline Maven verify passed 105 tests, 0 failures, 0 errors.
[14/12/2026 09:13] | NOTE | auth-ui | feature/auth-ui-2 ProfileController still calls setCurrentUser/clearUser; it must switch to the new AppSession methods when this branch is merged into it (PR #21 review), left unchanged here (Rule 11).
[14/12/2026 09:13] | FILE_MODIFIED | auth-ui | Updated docs/frontend/ai/auth-ui/auth-ui.md (files, tests 7-10, technical notes, known issues) and closed plan.md iteration 6.
[14/12/2026 09:13] | COMMIT_REMINDER | auth-ui | Separate commit: fix(auth-ui): keep a late LOGIN answer from restoring an ended session.
[14/12/2026 09:13] | SESSION_END | auth-ui | PR #18 review fixed and verified; next: push, ask Minh to re-review, then merge feature/auth-ui into feature/friend-ui.
[14/12/2026 10:20] | SESSION_START | friend-ui | Iteration 3 of friend-ui on feature/friend-ui: Minh's PR #19 review (two searches in a row mix their results in S07).
[14/12/2026 10:20] | PLAN_APPROVED | friend-ui | User asked on 14/12/2026 to keep fixing PR #19 as the review says.
[14/12/2026 10:20] | FILE_MODIFIED | friend-ui | Merged origin/feature/auth-ui (0659f40, PR #18 review fix, with PRs #15/#16 from main) into feature/friend-ui; one conflict, the imports of TcpServerConnectionTest (kept both).
[14/12/2026 10:20] | BUG_FIXED | friend-ui | SearchUsersController.search() cleared the list at the start and each answer added rows, so nguyễn then kevin in one FX turn showed 5 rows; a late answer could also overwrite "Nhập ít nhất 2 ký tự.". Now searchId drops stale answers before the error branch and the latest answer uses setAll.
[14/12/2026 10:20] | FILE_MODIFIED | friend-ui | src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java - searchId, stale answers dropped, setAll.
[14/12/2026 10:20] | FILE_MODIFIED | friend-ui | src/user/src/test/java/com/chatapp/user/FriendScreensTest.java - twoSearchesInARowShowOnlyTheLatestResults, lateAnswerDoesNotHideTheMinimumLengthMessage; enterQuery and settleSearches helpers.
[14/12/2026 10:20] | VERIFIED | friend-ui | Criteria 8, 9: both new tests fail on the old controller (5 rows; message overwritten) and pass on the fix. Criterion 10: offline Maven verify passed 132 tests, 0 failures, 0 errors.
[14/12/2026 10:20] | FILE_MODIFIED | friend-ui | Updated docs/frontend/ai/friend-ui/friend-ui.md (files, tests 10-11, technical notes) and added plan.md iteration 3.
[14/12/2026 10:20] | COMMIT_REMINDER | friend-ui | Separate commit: fix(friend-ui): show only the latest user search.
[14/12/2026 10:20] | SESSION_END | friend-ui | PR #19 review fixed and verified; next: push, ask Minh to re-review, then merge feature/friend-ui into feature/chat-1-1-ui.
[14/12/2026 15:55] | SESSION_START | chat-1-1-ui | Iteration 3 of chat-1-1-ui on feature/chat-1-1-ui: Minh's PR #20 review (an answer clears the next draft; a push before the newest page is dropped).
[14/12/2026 15:55] | PLAN_APPROVED | chat-1-1-ui | User asked on 14/12/2026 to fix PR #20 as the review says.
[14/12/2026 15:55] | FILE_MODIFIED | chat-1-1-ui | Merged origin/feature/friend-ui (d987758, PR #19 review fix, with the PR #18 fix and PRs #15/#16) into feature/chat-1-1-ui; no conflict.
[14/12/2026 15:55] | BUG_FOUND | chat-1-1-ui | After the merge SessionRaceTest.quickLoginAfterLogoutUsesANewSocket failed: it reads LOGOUT as the next request after login, but here the main window is S04, which sends GET_FRIENDS and GET_CONVERSATIONS first.
[14/12/2026 15:55] | BUG_FIXED | chat-1-1-ui | src/user/src/test/java/com/chatapp/user/SessionRaceTest.java - Peer.readSkipping skips the requests before LOGOUT.
[14/12/2026 15:55] | BUG_FIXED | chat-1-1-ui | ChatController.send() cleared the composer on every answer to a composer message, so text typed while it was on its way was lost. Now draftVersion goes up on every change and the answer clears only the draft it was sent from; BLOCKED unchanged.
[14/12/2026 15:55] | BUG_FIXED | chat-1-1-ui | ChatController.loadLatest() emptied messages before adding the newest page, so a MESSAGE_NEW (or my own sent message) that arrived before the page and is not in it disappeared. Now the page is merged with those messages by messageId (addMissing, shared with catchUp).
[14/12/2026 15:55] | FILE_MODIFIED | chat-1-1-ui | src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java - a push made inside a handler is delivered before that handler's answer (socket order); other pushes are queued as before.
[14/12/2026 15:55] | FILE_MODIFIED | chat-1-1-ui | src/user/src/test/java/com/chatapp/user/ChatScreenTest.java - anAnswerKeepsWhatWasTypedWhileTheMessageWasOnItsWay, aMessagePushedBeforeTheLatestPageStaysWhenThePageMissesIt, aMessagePushedBeforeTheLatestPageShowsOnceWhenThePageHasIt; MockServerConnectionTest - aPushFromAHandlerArrivesBeforeItsAnswer.
[14/12/2026 15:55] | VERIFIED | chat-1-1-ui | Criteria 10, 11: the draft test and the "page without M" test fail on the old controller (composer empty; M gone) and pass on the fix. Criterion 12: offline Maven verify passed 167 tests, 0 failures, 0 errors.
[14/12/2026 15:55] | FILE_MODIFIED | chat-1-1-ui | Updated docs/frontend/ai/chat-1-1-ui/chat-1-1-ui.md (files, tests 10-12, technical notes) and added plan.md iteration 3.
[14/12/2026 15:55] | COMMIT_REMINDER | chat-1-1-ui | Separate commit: fix(chat-1-1-ui): keep the next draft and messages pushed while the newest page loads.
[14/12/2026 15:55] | SESSION_END | chat-1-1-ui | PR #20 review fixed and verified; next: push, ask Minh to re-review, then merge feature/chat-1-1-ui into feature/auth-ui-2.
```

```
[14/12/2026 13:08] | SESSION_START | chat-1-1-server | Checked out PR #24 to integrate main and verify delivery during an in-flight request.
[14/12/2026 13:09] | FILE_MODIFIED | chat-1-1-server | Merged main at 87e2f07 and kept the work-log entries from both parents.
[14/12/2026 13:09] | PLAN_UPDATED | chat-1-1-server | Added a TCP and PostgreSQL regression check for MESSAGE_NEW during LOAD_HISTORY.
[14/12/2026 13:12] | FILE_MODIFIED | chat-1-1-server | Split sending from reading in TestClient and added a blocked-history delivery case to ChatFlowTest. Updated the plan and feature verification results.
[14/12/2026 13:12] | VERIFIED | chat-1-1-server | Maven verify on PostgreSQL 17.11 passed 86 tests with zero skips. All six ChatFlowTest cases passed, including MESSAGE_NEW arriving before the recipient's LOAD_HISTORY lock was released.
[14/12/2026 13:12] | SESSION_END | chat-1-1-server | PR #24 backend checks passed after integrating main. Two-UserApp K3 remains a separate integration check.
```

```
[14/12/2026 13:16] | SESSION_START | profile-server | Checked out PR #25 for the approved validation fix and integration with main at 831217b.
[14/12/2026 13:16] | PLAN_UPDATED | profile-server | Added iteration 2 for the shared date rule, atomic profile rejection and PostgreSQL regression checks.
[14/12/2026 13:18] | FILE_MODIFIED | profile-server | Integrated main in f66ca2a. Preserved both work logs, protocol coverage, M3 and M4 message types and both M5 command handlers.
[14/12/2026 13:18] | BUG_FIXED | profile-server | UPDATE_PROFILE uses the REGISTER birthDate check in Asia/Ho_Chi_Minh. Added the boundary case in ProfileFlowTest and updated protocol.md and the M5 documentation.
[14/12/2026 13:18] | VERIFIED | profile-server | Maven clean verify passed 93 tests with zero skips on PostgreSQL 17.11. Profile 7, auth 6, friend 11 and private chat 6 all passed. Rejected edits left both stored fields unchanged.
[14/12/2026 13:18] | SESSION_END | profile-server | PR #25 backend checks passed on top of M4. S09 verification in UserApp remains separate.
```

```
[14/12/2026 13:23] | SESSION_START | chat-history-server | Preparing the M6 branch for handoff to Trang for integration with T8.
[14/12/2026 13:24] | FILE_MODIFIED | chat-history-server | Integrated main at 7cffe39 after PRs #24 and #25 and retained the work logs of both branches.
[14/12/2026 13:26] | VERIFIED | chat-history-server | Maven clean verify passed 99 tests on PostgreSQL 17.11 with no skips, including six ChatHistoryFlowTest and six ChatFlowTest cases.
[14/12/2026 13:26] | FILE_MODIFIED | chat-history-server | Updated the feature verification and recorded the M6 and T8 handoff under PR #26.
[14/12/2026 13:26] | SESSION_END | chat-history-server | Server ready for Trang to integrate with T8. The two-UserApp acceptance check remains pending.
```

```
[14/12/2026 16:04] | SESSION_START | auth-ui | Iteration 7 of auth-ui on feature/auth-ui-2: Minh's PR #21 review (a save answered after logout brings the user back; birth date after today accepted).
[14/12/2026 16:04] | PLAN_APPROVED | auth-ui | User asked on 14/12/2026 to fix PR #21, keeping to the tracking.md scope (Excel user 2 and 4); S02 left as it is.
[14/12/2026 16:04] | FILE_MODIFIED | auth-ui | Merged origin/feature/chat-1-1-ui (46ebdea, PR #20 review fix, with the PR #18 and #19 fixes) into feature/auth-ui-2; conflicts in AppSession.java and AuthApiTest.java (took the iteration 6 ticket code with Profile as the user) and in auth-ui.md / plan.md (kept iterations 5 and 6, iteration 6 criteria renumbered 9-12).
[14/12/2026 16:04] | BUG_FOUND | auth-ui | After the merge MainController lost its AppSession import (removed on feature/auth-ui, still needed by the D9 bar); added back.
[14/12/2026 16:04] | BUG_FIXED | auth-ui | ProfileController.onSave() set the user from every UPDATE_PROFILE answer, so an answer handled after logout put the user back. Now it takes AppSession.ticket() before sending and calls AppSession.updateUser(ticket, profile), which drops stale answers; the form is then not filled.
[14/12/2026 16:04] | BUG_FIXED | auth-ui | A birth date after today was sent and saved by the mock. AuthRules.birthDateError (today in Asia/Ho_Chi_Minh) shows under the S09 field; MockAuth answers VALIDATION with field birthDate on UPDATE_PROFILE and REGISTER before saving.
[14/12/2026 16:04] | FILE_MODIFIED | auth-ui | src/user/src/main/java/com/chatapp/user/AppSession.java (ticket, updateUser, Profile user), controller/ProfileController.java (ticket, birth date check, AppSession.logout after a password change), api/AuthRules.java, net/MockAuth.java, controller/MainController.java.
[14/12/2026 16:04] | FILE_MODIFIED | auth-ui | src/user/src/test/java/com/chatapp/user/ProfileScreenTest.java - aSaveAnsweredAfterLogoutDoesNotBringTheUserBack, aSaveAnsweredAfterAnotherLoginKeepsTheNewUser, aBirthDateAfterTodayIsRefusedAndNothingIsSent, ticket login helper; AuthApiTest - updateProfileRefusesABirthDateAfterTodayAndKeepsTheProfile.
[14/12/2026 16:04] | VERIFIED | auth-ui | Criterion 13: with the save answer set unconditionally (old behaviour) both race tests fail (an_nguyen back; reset_demo overwritten) and pass on the fix. Criterion 14 passes. Criterion 15: offline Maven verify passed 189 tests, 0 failures, 0 errors.
[14/12/2026 16:04] | FILE_MODIFIED | auth-ui | Updated docs/frontend/ai/auth-ui/auth-ui.md (tests 19-22, technical notes, changes) and added plan.md iteration 7.
[14/12/2026 16:04] | COMMIT_REMINDER | auth-ui | Separate commit: fix(auth-ui): drop a profile save answered after the session ended and refuse future birth dates.
[14/12/2026 16:04] | SESSION_END | auth-ui | PR #21 review fixed and verified; next: push, ask Minh to re-review.
```

```
[14/12/2026 17:10] | SESSION_START | auth-ui | Iteration 8 of auth-ui on feature/auth-ui: PR #18 second review (two LOGIN on one socket, flaky SessionRaceTest check) and the conflict with main after PR #18 moved its base to main.
[14/12/2026 17:10] | FILE_MODIFIED | auth-ui | Merged origin/main (after #17, #23 base and #24-#27) in 85d01a8; only docs/ai/work-log.md conflicted, kept the entries and tracker rows of both sides.
[14/12/2026 17:10] | BUG_FIXED | auth-ui | LoginController.setBusy disables the login button and the "Quên mật khẩu?" and "Tạo tài khoản" links (new fx:ids in LoginView.fxml) while LOGIN waits, so S01 cannot be left and a second LOGIN cannot go out on the same socket.
[14/12/2026 17:10] | BUG_FIXED | auth-ui | SessionRaceTest checks currentUser inside try (Peer fresh = logIn()), before the socket closes.
[14/12/2026 17:10] | VERIFIED | auth-ui | Criterion 11: s01CannotBeLeftWhileLoginWaits fails on the old LoginController ([true, false, false]) and passes on the fix. Criterion 12: SessionRaceTest 5/5 in five runs; Maven verify on a disposable PostgreSQL 17.12 database passed 142 tests with zero failures or skips.
[14/12/2026 17:10] | NOTE | auth-ui | friend-ui, chat-1-1-ui and auth-ui-2 still have the old LoginController; they get the fix when feature/auth-ui is merged down the stack.
[14/12/2026 17:10] | SESSION_END | auth-ui | PR #18 second review fixed; next: Minh re-reviews.

[14/12/2026 16:40] | PLAN_UPDATED | e2ee-client | ITERATION 2 for PR #22 (Q8 from PR #26, Minh's review): AAD removed, wrapGroupKey refuses a key that is not 32-byte AES, main merged; CryptoUtilTest 12/12, mutation check on the wrap guard, ./mvnw -o clean verify passed (no PostgreSQL: server FlowTests ran 0 cases)

[14/12/2026 16:30] | FILE_MODIFIED | admin-user-mgmt | PR #23 review: UserDao.softDelete ignores soft-deleted admins and locks the user's open groups (FOR NO KEY UPDATE, by id) before the last-admin check; validateProfile refuses a birth date after today in Vietnam time (field birthDate, same rule as REGISTER); UserFormController highlights the date picker
[14/12/2026 16:30] | VERIFIED | admin-user-mgmt | Admin module verify on a disposable PostgreSQL 17.12 database: AdminDaoTest 13/13 (three new), AdminScreensTest 4/4, FxmlLoadTest 20/20, NavigationTest 4/4, three runs in a row. With the old UserDao the three new tests fail; without the group lock only the concurrent delete test fails
```

### [15/12/2026]

```
[15/12/2026 15:03] | SESSION_START | admin-stats | Plan T12 for S15-S17 on feature/admin-stats from origin/main after PR #23.
[15/12/2026 15:04] | PLAN_CREATED | admin-stats | Created docs/frontend/ai/admin-stats/plan.md for five JDBC queries, three JavaFX screens and nine acceptance checks covering ADM-05 through ADM-09.
[15/12/2026 15:05] | DECISION | admin-stats | Follow Q02 and the recorded D22 answer for distinct second-degree friends only. Use Q04/Q05 and successful UserApp logins for S17.
[15/12/2026 15:05] | QUESTION | admin-stats | Proposed local list filtering with all counts visible initially and a year spinner for both charts. Awaiting plan review.
[15/12/2026 15:05] | FILE_MODIFIED | admin-stats | Updated the plan owner to Minh and marked only the plan column complete in the progress tracker.
[15/12/2026 15:05] | VERIFIED | admin-stats | Checked 11 template sections, eight local links, 18 file entries, nine pending criteria, prior log entries and Git whitespace. Implementation checks remain NOT RUN.
[15/12/2026 15:05] | SESSION_END | admin-stats | T12 plan awaits approval. No source code, SQL or tests changed.
[15/12/2026 15:09] | SESSION_START | admin-stats | Check the prototype controls against ADM-05 through ADM-09 at Minh's request.
[15/12/2026 15:09] | PLAN_UPDATED | admin-stats | Iteration 1 preserves the default > 5 filters on S16/S17 and 2025/2026 buttons on S15/S17. Revised criteria 6 and 7 to test those controls.
[15/12/2026 15:10] | VERIFIED | admin-stats | Matched planned defaults to the three FXML views and checked the numeric comparisons and year selection in the brief. Only planning documents changed.
[15/12/2026 15:10] | SESSION_END | admin-stats | Awaiting approval of the revised plan before implementation.
[15/12/2026 15:26] | SESSION_START | admin-stats | Prepare the approved T12 plan for a separate documentation commit on feature/admin-stats.
[15/12/2026 15:26] | PLAN_APPROVED | admin-stats | Minh approved iteration 1 with the prototype controls. Recorded approval in docs/frontend/ai/admin-stats/plan.md.
[15/12/2026 15:26] | SESSION_END | admin-stats | Plan and work log ready for commit. Implementation and testing remain pending.
[15/12/2026 15:30] | SESSION_START | admin-stats | Implement approved T12 on feature/admin-stats with isolated PostgreSQL checks.
[15/12/2026 15:30] | CODE_START | admin-stats | Establish the admin test baseline, then implement the five reads and connect S15–S17.
[15/12/2026 15:31] | PLAN_UPDATED | admin-stats | Iteration 2 adds StatsTable.java to keep filtering, request handling and validation consistent across the three reports.
[15/12/2026 15:34] | VERIFIED | admin-stats | Baseline on PostgreSQL 17.12 passed 23 common and 41 admin tests. StatsDaoTest then passed all five report cases including the grant-backed group sends.
[15/12/2026 15:34] | FILE_CREATED | admin-stats | Added StatsDao, NewUserRow, FriendStatRow, ActiveRow, StatsTable and StatsDaoTest for T12.
[15/12/2026 15:34] | FILE_MODIFIED | admin-stats | Connected NewUsers, FriendStats and ActiveUsers controllers and FXML. Updated MonthlyChart, removed S15–S17 samples from SampleData and changed NavigationTest to exercise the fixed year buttons.
[15/12/2026 15:34] | VERIFIED | admin-stats | Admin reactor passed 69 tests before adding the database-backed screen checks.
[15/12/2026 15:36] | FILE_CREATED | admin-stats | Added StatsScreensTest with numeric thresholds 4/5/6, search, sorting, two chart years, date validation and an unavailable database.
[15/12/2026 15:36] | BUG_FOUND | admin-stats | Initial StatsScreensTest reported two chart timeouts from the bound JavaFX bar accessibleText property and one setup error from JDBC port zero.
[15/12/2026 15:36] | BUG_FIXED | admin-stats | Leave the chart binding intact, assert the installed tooltip directly and use a released local port for the connection failure check.
[15/12/2026 15:40] | VERIFIED | admin-stats | Admin reactor passed 74/74. The first clean verify passed 266/266 with no skips on PostgreSQL 17.12. Inspected all three JavaFX tables and both charts at 1280x800 and 1100x700.
[15/12/2026 15:40] | BUG_FOUND | admin-stats | At 1100x700 the last S16 and S17 column headers ended in ellipses.
[15/12/2026 15:40] | BUG_FIXED | admin-stats | Set minimum widths on those two columns and verified the full headings in fresh snapshots at 1100x700. Extended StatsScreensTest to check repeated operator selection and both spinner arrows.
[15/12/2026 15:41] | CODE_DONE | admin-stats | S15–S17 read PostgreSQL through StatsDao. S14 retains its sample data. No schema, seed or protocol changes.
[15/12/2026 15:41] | VERIFIED | admin-stats | Final clean verify passed all 266 tests (23 common, 150 user, 51 admin and 42 server), including 5 StatsDaoTest and 5 StatsScreensTest. Zero failures, errors or skipped tests. Confirmed zero admin_test schemas and removed the disposable PostgreSQL instance.
[15/12/2026 15:41] | DOC_CREATED | admin-stats | Added docs/frontend/ai/admin-stats/admin-stats.md with usage, metric definitions, verification and limitations.
[15/12/2026 15:41] | FILE_MODIFIED | admin-stats | Recorded all nine PASS results in plan.md and updated the work log tracker.
[15/12/2026 15:41] | COMMIT_REMINDER | admin-stats | feat(admin-stats): connect S15–S17 reports and monthly charts to PostgreSQL
[15/12/2026 15:41] | SESSION_END | admin-stats | Implementation verified locally on feature/admin-stats. Implementation commit pending.
[15/12/2026 15:43] | SESSION_START | admin-stats | Split the reviewed T12 changes into local commits on feature/admin-stats as requested by Minh.
[15/12/2026 15:43] | DECISION | admin-stats | Group S15 and S17 with MonthlyChart because the old sample series contain null values and both views need to migrate together.
[15/12/2026 15:44] | VERIFIED | admin-stats | All 16 source, FXML and test files in the five implementation commits match their pre-split Git blob hashes. No code changes since the 266-test build.
[15/12/2026 15:44] | FILE_MODIFIED | admin-stats | Replaced the single suggested message in the plan with the actual commit breakdown and updated the progress tracker.
[15/12/2026 15:44] | SESSION_END | admin-stats | Five implementation and test commits plus a separate documentation commit on feature/admin-stats. Kept the original plan commit. No push.
[15/12/2026 23:36] | SESSION_START | m12-database-design | Checked out docs/m12-database-design from origin/main at 1c15b03 before planning.
[15/12/2026 23:36] | PLAN_CREATED | m12-database-design | Created docs/ai/m12-database-design/plan.md for the V2 database design section, overview ERD and table summary.
[15/12/2026 23:36] | VERIFIED | m12-database-design | Compared the 15 planned table names with script/schema.sql and checked M12 against the course brief and design baseline.
[15/12/2026 23:36] | SESSION_END | m12-database-design | Awaiting approval. Only the plan and tracker changed.
[15/12/2026 23:40] | SESSION_START | m12-database-design | Continue on docs/m12-database-design with the approved M12 scope.
[15/12/2026 23:40] | PLAN_APPROVED | m12-database-design | Minh approved the report section, editable ERD and PNG.
[15/12/2026 23:40] | CODE_START | m12-database-design | Compare SQL definitions and the baseline before drafting the Vietnamese report.
[15/12/2026 23:40] | FILE_CREATED | m12-database-design | docs/database/reports/m12-erd.mmd includes 15 primary keys and 33 labelled relationships with column mappings.
[15/12/2026 23:42] | FILE_CREATED | m12-database-design | docs/database/reports/m12-database-design.md describes all 15 tables and separates data integrity from authorization with private and group examples.
[15/12/2026 23:42] | FILE_CREATED | m12-database-design | docs/database/reports/m12-erd.png is a print layout of the Mermaid model with role labels, key columns and cardinality legend.
[15/12/2026 23:44] | CODE_DONE | m12-database-design | Completed the Vietnamese section and editable model. Adjusted print routing and condensed the final page.
[15/12/2026 23:44] | VERIFIED | m12-database-design | Mermaid 11.17.2 rendered 15 entities and 33 relationships. Matched the report and model to all primary keys and foreign keys by SQL identifier, column order and nullability. F15 precedes F11 in DDL order.
[15/12/2026 23:44] | VERIFIED | m12-database-design | Inspected the three-page A4 proof and verified the linked 3000 by 4100 PNG. The final V2 PDF remains part of C10.
[15/12/2026 23:44] | DOC_CREATED | m12-database-design | docs/ai/m12-database-design/m12-database-design.md records the scope, results and differences between automatic and print layouts.
[15/12/2026 23:44] | VERIFIED | m12-database-design | All six paths match the approved plan. Local links, whitespace and git diff --check passed. Removed temporary rendering dependencies and previews.
[15/12/2026 23:44] | COMMIT_REMINDER | m12-database-design | Keep M12 documentation separate from M13 and application changes.
[15/12/2026 23:44] | SESSION_END | m12-database-design | M12 passed six checks on docs/m12-database-design. Changes remain local for review.
```

### [16/12/2026]

```
[16/12/2026 00:06] | SESSION_START | m12-database-design | Minh requested separate commits, a push and a pull request for M12.
[16/12/2026 00:06] | VERIFIED | m12-database-design | Checked the six approved paths, SQL table coverage, relationship count and PNG integrity against the current main branch.
[16/12/2026 00:06] | SESSION_END | m12-database-design | Split M12 into six documentation commits for review against main. No SQL or application files changed.
```

### [16/12/2026]

[16/12/2026 22:40] | SESSION_START | reset-ai-spam-server | Trang took over M7 (reset, LLM, spam) on 12/12; Gmail App Password and LLM key are in the local config.properties.
[16/12/2026 22:45] | PLAN_CREATED | reset-ai-spam-server | Created docs/backend/ai/reset-ai-spam-server/plan.md from the M7 Làm/Không làm row in docs/tracking.md.
[16/12/2026 22:45] | PLAN_APPROVED | reset-ai-spam-server | Trang asked to complete M7 within the tracking.md scope (no RATE_LIMITED, no mail retry, one LLM provider).
[16/12/2026 22:50] | CODE_START | reset-ai-spam-server | Branch feature/reset-ai-spam from main 1c15b03.
[16/12/2026 23:05] | CODE_DONE | reset-ai-spam-server | Added RESET_PASSWORD (mail first, then hash + must_change_password), LLM_REWRITE/LLM_SUGGEST via one OpenAI-compatible client, REPORT_SPAM with optional block in one transaction, and ResetAiSpamFlowTest with fake SMTP and LLM.
[16/12/2026 23:11] | VERIFIED | reset-ai-spam-server | ResetAiSpamFlowTest 6/6 on PostgreSQL 17 database chat_m7_test.
[16/12/2026 23:13] | VERIFIED | reset-ai-spam-server | mvnw clean verify with -Dchat.config: common 23, user 150, admin 51, server 48 tests, no failures, errors or skips.
[16/12/2026 23:14] | VERIFIED | reset-ai-spam-server | Packaged server sent a real RESET_PASSWORD mail through Gmail SMTP to a +alias of the SMTP account; the row got must_change_password = true.
[16/12/2026 23:14] | BLOCKED | reset-ai-spam-server | Real LLM_REWRITE/LLM_SUGGEST returned UNAVAILABLE: Google answers HTTP 403 'The Gemini API free tier is not available for this project' for every model on the configured key. Needs a new key; no code change.
[16/12/2026 23:16] | DOC_CREATED | reset-ai-spam-server | docs/backend/ai/reset-ai-spam-server/reset-ai-spam-server.md; protocol.md coverage marks the four M7 commands done.

### [17/12/2026]

[17/12/2026 19:35] | SESSION_START | reset-ai-spam-ui | Trang moved the LLM key to Groq (llama-3.3-70b-versatile) and asked to start T9; copied the llm.* lines into this worktree's config.properties.
[17/12/2026 19:40] | PLAN_CREATED | reset-ai-spam-ui | Created docs/frontend/ai/reset-ai-spam-ui/plan.md from the T9 Làm/Không làm row in docs/tracking.md.
[17/12/2026 19:40] | PLAN_APPROVED | reset-ai-spam-ui | Trang asked to start T9 within the tracking.md scope (no RATE_LIMITED handling, no suggestion history, D02 only from the 1-1 chat).
[17/12/2026 19:40] | QUESTION | reset-ai-spam-ui | Assumed (plan #2, #3): D02 "Chặn luôn" starts unticked; suggestions are asked only on click. Reported to Trang.
[17/12/2026 19:41] | CODE_START | reset-ai-spam-ui | Same branch feature/reset-ai-spam, on top of M7.

[17/12/2026 19:42] | FILE_MODIFIED | reset-ai-spam-ui | AuthApi.resetPassword, AuthRules.maskEmail, ChatApi.suggest/rewrite/reportSpam; MockAuth RESET_PASSWORD, MockChat LLM_SUGGEST/LLM_REWRITE/REPORT_SPAM, MockFriends.block; Navigator.openDialog(Parent, String).
[17/12/2026 19:43] | FILE_MODIFIED | reset-ai-spam-ui | S03 ForgotPasswordController + FXML (send, errors by field/code, back to S01 with a note); S04 ChatController + ChatView.fxml AI panel (show/hide, suggest, rewrite with 3 styles, lock while waiting, stale answers dropped, report menu by canReportSpam); D02 ReportSpamController + FXML (reasons from SpamDto.Reason, success/error states).
[17/12/2026 19:44] | FILE_CREATED | reset-ai-spam-ui | src/user/src/test/java/com/chatapp/user/ResetAiSpamScreenTest.java (10 mock screen tests).
[17/12/2026 19:45] | VERIFIED | reset-ai-spam-ui | ResetAiSpamScreenTest 10/10; mutation check (report menu never disabled, suggestion card no-op) makes 2 tests fail.
[17/12/2026 19:46] | BUG_FOUND | reset-ai-spam-ui | NavigationTest.spamReportNeedsReason failed: it expected the V1 pre-ticked sample reason.
[17/12/2026 19:46] | BUG_FIXED | reset-ai-spam-ui | Test now expects "Gửi báo cáo" off with no reason and on after ticking one (plan iteration 1).
[17/12/2026 19:47] | VERIFIED | reset-ai-spam-ui | mvnw clean verify with -Dchat.config on new database chat_t9_test: common 23, user 160, admin 51, server 48 tests, no failures, errors or skips.
[17/12/2026 19:49] | BUG_FOUND | reset-ai-spam-server | Real LLM_SUGGEST with the Groq key returned UNAVAILABLE; server log "LLM returned HTTP 404". Groq /models (HTTP 200) no longer lists llama-3.3-70b-versatile for this key.
[17/12/2026 19:50] | DECISION | reset-ai-spam-server | llm.model=openai/gpt-oss-120b in the local config.properties (git-ignored); no code change, the request sends no max_tokens.
[17/12/2026 19:50] | VERIFIED | reset-ai-spam-server | Row 9 PASS: packaged server answered LLM_SUGGEST (3 suggestions, 3.8 s) and LLM_REWRITE SPELLING/POLITE/SHORTER (≈1 s each) from Groq.
[17/12/2026 19:50] | VERIFIED | reset-ai-spam-ui | Packaged server + AuthApi/ChatApi over TcpServerConnection: suggest, 3 rewrites, REPORT_SPAM + block ok, second report CONFLICT, unknown email VALIDATION email, real reset mail to a +alias; DB: must_change_password = t, spam_reports PENDING "Gửi tin nhắn hàng loạt; Khác", 1 user_blocks row.
[17/12/2026 19:51] | VERIFIED | reset-ai-spam-ui | Mock screenshots of S03, S04, D02 (scratch folder, docs images unchanged): layout fits, no reason pre-ticked.
[17/12/2026 19:53] | PLAN_UPDATED | reset-ai-spam-ui | Iteration 1: NavigationTest change, Groq model change, live check through the client API instead of clicking the window.
[17/12/2026 19:53] | DOC_CREATED | reset-ai-spam-ui | docs/frontend/ai/reset-ai-spam-ui/reset-ai-spam-ui.md; reset-ai-spam-server.md row 9 and known issues updated.
[17/12/2026 19:53] | CODE_DONE | reset-ai-spam-ui | T9 done on feature/reset-ai-spam (not committed).
[17/12/2026 19:53] | COMMIT_REMINDER | reset-ai-spam-ui | Reminded Trang: separate commit feat(reset-ai-spam-ui): connect S03, the S04 AI panel and D02 to M7.
[17/12/2026 19:53] | SESSION_END | reset-ai-spam-ui | T9 code, tests, real-server check and docs done; nothing committed or pushed; code/config.properties still names the retired Groq model.

[17/12/2026 20:11] | DECISION | reset-ai-spam-ui | Trang asked PR #33 to merge after #32 (T8): merged origin/feature/chat-advanced-ui (1aef4c3) into feature/reset-ai-spam with a merge commit, no rebase.
[17/12/2026 20:11] | FILE_MODIFIED | reset-ai-spam-ui | Resolved add/add conflicts: ChatApi (T8 records and methods first, then T9), MockChat imports, ChatController imports, class Javadoc and fields (T8 selection/find fields plus aiRequest/asking); ChatApi Javadoc now names S04, S08, D02.
[17/12/2026 20:11] | VERIFIED | reset-ai-spam-ui | mvnw clean verify on chat_t9_test after the merge: common 23, user 168, admin 51, server 48 tests, no failures, errors or skips.

### [12/12/2026]

```
[12/12/2026 15:27] | SESSION_START | admin-spam | Started T11 (A4, S14 + KickClient) on a new branch feature/admin-spam from feature/admin-user-mgmt (6b35862), worktree outside the main folder.
[12/12/2026 15:27] | PLAN_CREATED | admin-spam | Created docs/frontend/ai/admin-spam/plan.md (SpamDao, KickClient over java.net.Socket, CONTROL_* audit with manual retry, S14 on the DB, S11 kick note + Online badge/filter); status AWAITING_APPROVAL.
[12/12/2026 15:27] | QUESTION | admin-spam | Assumptions 1-6 of plan.md raised with the user: stacked on PR #23; KickClient checked against a fake ServerSocket until Minh's M8; kick note read from admin_audit_log; outcome mapping; S11 Online badge/filter in scope; reason shown as stored.

```

### [17/12/2026]

```
[17/12/2026 20:14] | NOTE | admin-spam | The three 12/12 entries above were written on 12/12 but never committed; re-added here after fast-forwarding feature/admin-spam from 6b35862 to main 1c15b03 (#23 and #28 merged), since main had moved docs/ai/work-log.md.
[17/12/2026 20:14] | SESSION_START | admin-spam | Resume T11 on feature/admin-spam (now at main 1c15b03) with the scope cut on 12/12 in tracking.md §1.2.
[17/12/2026 20:14] | PLAN_UPDATED | admin-spam | Rewrote plan.md before approval: dropped CONTROL_* audit chain, retry, kick note read-back, kick on soft delete and ADMIN_ONLINE_USERS; kept SpamDao (Q07 filters, two sorts, paging), dismiss, lock via UserDao.setLocked + SPAM_RESOLVED rows, one ADMIN_KICK after commit with a one-line warning, KickClient shared with T19. Status AWAITING_APPROVAL.
[17/12/2026 20:14] | QUESTION | admin-spam | Raised with the user: branch now based on main; KickClient tested on a fake ServerSocket because ADMIN_KICK is only in #29; kick after lock on S11 too (proposed yes); username search on the reported username only; kick failures shown on screen, not audited.
[17/12/2026 20:15] | PLAN_APPROVED | admin-spam | User approved the rewritten plan; question 3 answered yes (ADMIN_KICK after lock on S11 too). Status IN_PROGRESS.
[17/12/2026 20:15] | CODE_START | admin-spam | Step 1: SpamRow, SpamDao, AuditDao overload, SPAM_RESOLVED rows in UserDao.setLocked.
[17/12/2026 20:29] | FILE_CREATED | admin-spam | src/admin/.../model/SpamRow.java, dao/SpamDao.java (Q07 page with reported-username filter and four DB sorts, dismiss), net/KickClient.java (ADMIN_KICK over java.net.Socket, 3 s connect / 5 s read), test SpamDaoTest.java, KickClientTest.java.
[17/12/2026 20:29] | FILE_MODIFIED | admin-spam | AuditDao.append overload with targetReportId; UserDao.setLocked writes one SPAM_RESOLVED per resolved report; AdminSession.kickClient()/useKickClient; SpamController + SpamView.fxml on the DB with the kick warning line (Thử lại removed); UsersController kicks after Khóa and keeps the warning across reload; AdminScreensTest S14 + S11 cases.
[17/12/2026 20:29] | FILE_MODIFIED | admin-spam | Deleted src/admin/.../sample/SampleData.java (S14 was its last user) and net/.gitkeep.
[17/12/2026 20:29] | BUG_FOUND | admin-spam | SpamDaoTest fixture failed: duplicate key spam_reports_pending_pair_uidx (one PENDING report per reporter/reported pair). AdminScreensTest S14 case: buttons inside table cells not found (main test stage never shown), then a timeout from onFx nested inside waitUntil.
[17/12/2026 20:29] | BUG_FIXED | admin-spam | Fixture gives each report its own reporter sp_r<n>; screen tests run applyCss/layout before looking in cells and call the condition directly inside waitUntil.
[17/12/2026 20:29] | VERIFIED | admin-spam | ./mvnw -q -o -B clean verify -Dchat.config=<repo>/config.properties exit 0 on local PostgreSQL: common 23, server 42, user 150, admin 61 (SpamDaoTest 5/5, KickClientTest 3/3, AdminScreensTest 6/6, AdminDaoTest 13/13), 0 skipped. Criteria 1-6 PASS; 7 (real kick) NOT RUN because ADMIN_KICK is only on #29.
[17/12/2026 20:29] | CODE_DONE | admin-spam | T11 code done within the cut scope; plan.md Status DONE.
[17/12/2026 20:29] | DOC_CREATED | admin-spam | Created docs/frontend/ai/admin-spam/admin-spam.md (files, audit rows, ADMIN_KICK, 8 test rows, limits).
[17/12/2026 20:29] | COMMIT_REMINDER | admin-spam | Reminded the user to commit separately as feat(admin-spam): handle spam reports on S14 and kick locked users, author JuliaTrang only, no co-author line.
[17/12/2026 20:29] | SESSION_END | admin-spam | T11 ready for commit/PR; next per tracking: T19 (RESET_PASSWORD through KickClient) after #33.
```

### [18/12/2026]

```
[18/12/2026 18:04] | SESSION_START | admin-spam | Minh authorized the full integration sequence. Pushed d746c01 to #29, updated the PR and replied to Trang. Reviewed #32 through #36 on GitHub.
[18/12/2026 18:04] | VERIFIED | admin-spam | Tested #32–#35 together against PostgreSQL 17.12. Common 23, UserApp 168, AdminApp 67 and server 48 passed. Offline Maven initially lacked Angus Mail 2.0.3. Retried server and common with Maven Central. Loaded #36 on a separate empty database and checked row counts.
[18/12/2026 18:04] | FILE_MODIFIED | admin-spam | Merged #32 and #33 in order. Resolved the #34 work-log conflict without changing application code. Preserved the T8, T9 and T11 entries.
[18/12/2026 18:04] | SESSION_END | admin-spam | Prepared #34 for integration into main. Admin kick against a real server follows #29.
```

### [17/12/2026]

```
[17/12/2026 20:38] | SESSION_START | admin-reset-email | Started T19 (Excel admin 1.5: random password by email from S11c) on a new branch feature/admin-reset-email from feature/admin-spam (f1ae5c5, PR #34), worktree wt/admin-reset-email.
[17/12/2026 20:38] | PLAN_CREATED | admin-reset-email | Created docs/frontend/ai/admin-reset-email/plan.md (KickClient.resetPassword, UserDao.logEmailReset, S11c email section); status AWAITING_APPROVAL.
[17/12/2026 20:38] | QUESTION | admin-reset-email | Raised with the user: stacked on PR #34; RESET_PASSWORD sent without adminToken because M7's AuthHandler.checkFields rejects unknown fields; audit row written by AdminApp after ACK; which test account receives the real mail.
[17/12/2026 20:50] | PLAN_APPROVED | admin-reset-email | User approved the plan: stacked on PR #34, RESET_PASSWORD without adminToken, audit after ACK; question 4: the real run uses the account with Trang's own email, Trang reads the mailed password from Gmail. Status IN_PROGRESS.
[17/12/2026 20:50] | CODE_START | admin-reset-email | Step 1: KickClient.resetPassword, adminToken only on ADMIN_KICK, UserDao.logEmailReset.
[17/12/2026 21:46] | FILE_MODIFIED | admin-reset-email | KickClient.resetPassword (RESET_PASSWORD with only email; adminToken now added by kick only); UserDao.logEmailReset (PASSWORD_RESET, detail 'Gửi qua email'); ResetPasswordController.onSendEmail + error mapping + disabled for locked users; ResetPasswordDialog.fxml email block; tests in KickClientTest, AdminDaoTest, AdminScreensTest.
[17/12/2026 21:46] | VERIFIED | admin-reset-email | Criteria 1-5: KickClientTest 5/5, AdminDaoTest 14/14, AdminScreensTest 9/9 (3 new S11c cases), FxmlLoadTest 20/20, NavigationTest 4/4; ./mvnw -q -o -B clean verify exit 0, 282 tests (common 23, server 42, user 150, admin 67), 0 skipped.
[17/12/2026 21:46] | BUG_FOUND | admin-reset-email | Real run against ChatServer from PR #33 (disposable DB chat_t19_test, port 9419, Gmail SMTP): SocketTimeoutException after the 5 s read limit; the server had already mailed the password and stored it, so no audit row was written.
[17/12/2026 21:46] | PLAN_UPDATED | admin-reset-email | Iteration 1: read limit per command in KickClient (ADMIN_KICK 5 s, RESET_PASSWORD 30 s, server SMTP limit 10 s per step); email button shows 'Đang gửi email…' while waiting.
[17/12/2026 21:46] | BUG_FIXED | admin-reset-email | Second real run: ACK in 4650 ms, password hash changed, must_change_password true, audit row PASSWORD_RESET 'Gửi qua email' SUCCESS; old password refused with UNAUTHENTICATED. Admin tests pass again.
[17/12/2026 21:46] | DOC_CREATED | admin-reset-email | Created docs/frontend/ai/admin-reset-email/admin-reset-email.md (files, RESET_PASSWORD line, error lines, 6 test rows; row 6 waits for the mailed password).
[17/12/2026 21:47] | VERIFIED | admin-reset-email | After iteration 1: ./mvnw -q -o -B clean verify exit 0, 282 tests (common 23, server 42, user 150, admin 67), 0 skipped. Criterion 6 waits only for the sign-in with the mailed password.
[17/12/2026 21:48] | VERIFIED | admin-reset-email | Criterion 6 PASS: Trang read the second mail; LOGIN t19_mail_db25c8 with the mailed password returned ok with mustChangePassword true. All criteria 1-6 PASS.
[17/12/2026 21:48] | CODE_DONE | admin-reset-email | T19 done; plan.md Status DONE, feature doc row 6 updated.
[17/12/2026 21:48] | COMMIT_REMINDER | admin-reset-email | Reminded the user to commit separately as feat(admin-reset-email): send a random password by email from S11, author JuliaTrang only, no co-author line; PR base feature/admin-spam (#34), retarget to main after #34 merges.
[17/12/2026 21:48] | SESSION_END | admin-reset-email | T19 ready for commit/PR. Test server stopped; disposable DB chat_t19_test kept.
```

### [18/12/2026]

```
[18/12/2026 18:05] | SESSION_START | admin-reset-email | Integrated #34 as f3694f0, then brought main into #35.
[18/12/2026 18:05] | FILE_MODIFIED | admin-reset-email | Kept the T19 work log and tracker alongside the existing history. No code changes to the verified four-PR build.
[18/12/2026 18:05] | SESSION_END | admin-reset-email | Prepared #35 for main. Mail tests used a test double. No external messages were sent by the application.
```

### [15/12/2026]

```
[15/12/2026 15:51] | SESSION_START | group-management | Checked out feature/group-management from origin/main at c45a48d to plan M8 and T13 only.
[15/12/2026 15:54] | PLAN_CREATED | group-management | Drafted docs/ai/group-management/plan.md for M8 and T13, including the server side of ADMIN_KICK, M14 tests and the M9/T14 boundary.
[15/12/2026 15:54] | QUESTION | group-management | Confirm creator plus one invitee versus the earlier two-invitee minimum. Confirm whether the proposed server-issued Q8 model and its device and rotation prerequisites may precede M9.
[15/12/2026 15:54] | VERIFIED | group-management | Checked the 11 plan sections, 41 unique planned paths, document links and 12 pending acceptance checks. Only planning documents changed.
[15/12/2026 15:54] | SESSION_END | group-management | Awaiting approval. No implementation, build, commit or push.
[15/12/2026 15:59] | SESSION_START | group-management | Review the M8 and T13 minimum creation size and Q8 grading scope.
[15/12/2026 15:59] | DECISION | group-management | Minh retained the creator plus at least two distinct invitees at creation.
[15/12/2026 15:59] | PLAN_UPDATED | group-management | Iteration 1 updates the D01 and server checks in docs/ai/group-management/plan.md and keeps D04 single additions.
[15/12/2026 15:59] | VERIFIED | group-management | Compared USR-12 with the tracking summary for User 12.6 and 12.7. The brief does not prescribe key issuance. Checked 12 pending tests and one outstanding decision.
[15/12/2026 15:59] | SESSION_END | group-management | Q8 recommendation presented for review. No implementation or approval recorded for Q8.
[15/12/2026 16:03] | SESSION_START | group-management | Revise the M8/T13 plan after Minh relayed the instructor requirement for group E2EE.
[15/12/2026 16:03] | DECISION | group-management | Q8 requires end-to-end encryption. Only member devices may generate and wrap group keys. The server-issued proposal is superseded.
[15/12/2026 16:03] | PLAN_UPDATED | group-management | Iteration 2 restores client-issued group keys, the PENDING boundary for M8/T13 and the grant and activation workflow for M9/T14.
[15/12/2026 16:03] | VERIFIED | group-management | Checked protocol commands, baseline section 9.5, schema states, 41 planned paths, links, two resolved decisions and 12 pending implementation checks.
[15/12/2026 16:03] | SESSION_END | group-management | Planning only. The revised plan awaits approval. No code, tests, commits or pushes.
[15/12/2026 16:05] | SESSION_START | group-management | Implement M8 and T13 on feature/group-management.
[15/12/2026 16:05] | PLAN_APPROVED | group-management | Minh approved iteration 2 on 15/12/2026 with at least two invitees and mandatory client-issued E2EE.
[15/12/2026 16:05] | CODE_START | group-management | Baseline on disposable PostgreSQL, then group management, device registration and pending epochs.
[15/12/2026 16:09] | VERIFIED | group-management | The initial build overlapped handler edits. Ran an isolated archive of c45a48d against PostgreSQL 17 and passed all 215 common, user and server tests with zero skips.
[15/12/2026 16:09] | FILE_CREATED | group-management | Added GroupDto, GroupHandler, AdminKickHandler, GroupService, GroupKeyService and the two group repositories.
[15/12/2026 16:09] | FILE_MODIFIED | group-management | Wired command types, ChatDto, ChatHandler, ChatService, ChatRepository, ClientSession and SessionRegistry for group reads, device binding and revocation.
[15/12/2026 16:12] | VERIFIED | group-management | All 65 existing common and server tests passed. GroupFlowTest passed four TCP/PostgreSQL cases including rollback, concurrent adds, history grants, session revocation and replacement.
[15/12/2026 16:12] | FILE_CREATED | group-management | Added GroupFlowTest, GroupApi and the local DeviceKeyStore.
[15/12/2026 16:12] | FILE_MODIFIED | group-management | Extended ChatApi, AppSession, LoginController and SessionRaceTest for device registration and force-logout reasons.
[15/12/2026 16:14] | FILE_CREATED | group-management | Added DeviceKeyStoreTest for Windows local key reuse, isolation and corrupt file handling.
[15/12/2026 16:14] | VERIFIED | group-management | Two DeviceKeyStoreTest and six SessionRaceTest cases passed, including revocation during device registration.
[15/12/2026 16:14] | FILE_MODIFIED | group-management | Connected the group entry points, mixed sidebar, S05, D01, D04, MemberPicker, navigation and JavaFX controls. Updated NavigationTest to exercise real selections.
[15/12/2026 16:17] | FILE_CREATED | group-management | GroupScreensTest.java covers selection, failed submission, group switching, roles and encrypted placeholders.
[15/12/2026 16:17] | VERIFIED | group-management | Common and UserApp passed 174 tests before new group screen cases.
[15/12/2026 16:20] | VERIFIED | group-management | GroupScreensTest and GroupFlowTest passed all eight tests. The first external S13 check had no admin session. Retried with a disposable admin signed in via AdminAuthDao. Three real UserApps passed creation, search, add, rename, promotion, removal, relogin, S13 counts and private send.
[15/12/2026 16:20] | PLAN_UPDATED | group-management | Iteration 3 records SampleData.java in section 6 before removing only the fixtures and factory orphaned by the connected group screens.
[15/12/2026 16:20] | FILE_MODIFIED | group-management | Removed orphaned S05/D01/D04 samples. Close owned dialogs on logout, guard the queued transition by session ticket and verify registration failure. Use a test-only repository to force membership and device rollback without DDL.
[15/12/2026 16:21] | FILE_MODIFIED | group-management | Updated protocol.md for verified M8 commands, current Q8 behavior, future M9/T14 commands and the T11 handoff. Parsed all JSON examples.
[15/12/2026 16:22] | VERIFIED | group-management | 17 focused tests passed. Covered all D01 entry points, the rejected upload path, tied summary order, read state after rejoin and rollback of both device and membership changes.
[15/12/2026 16:22] | FILE_MODIFIED | group-management | Guard invalid device-directory configuration, support supplementary characters in group initials and add simultaneous admin demotions and loss-of-access UI tests.
[15/12/2026 16:24] | BUG_FOUND | group-management | During the module suite SessionRaceTest timed out waiting for UPLOAD_PUBLIC_KEY on a first login with a 5 s socket deadline.
[15/12/2026 16:24] | BUG_FIXED | group-management | Prepare a temporary device identity before timing session protocol tests. DeviceKeyStoreTest and real-client runs still cover first key generation.
[15/12/2026 16:26] | CODE_DONE | group-management | Implemented the approved M8 server commands, T13 screens, local device identity and pending group epochs. No group key issuance or plaintext sending.
[15/12/2026 16:26] | VERIFIED | group-management | The module rerun passed 228 tests with no skips (common 23, UserApp 157, server 48). Both admin demotions competed without leaving the group ownerless. Parsed 91 protocol examples and inspected the temporary key ACL.
[15/12/2026 16:27] | VERIFIED | group-management | Reran final classes in three separate JavaFX processes. Verified the S05 rename dialog, D01 search and create, D04 add, promotion, confirmed removal, login recovery, S13 after JDBC admin sign-in and private delivery.
[15/12/2026 16:27] | BUG_FOUND | group-management | The first clean verify overlapped the external smoke check on Windows. Its classpath held the common JAR open and Maven clean could not delete that file.
[15/12/2026 16:27] | BUG_FIXED | group-management | Confirmed all three test clients exited, verified exclusive access to the JAR and reran clean verify.
[15/12/2026 16:27] | DOC_CREATED | group-management | Created docs/ai/group-management/group-management.md from the feature template with the file inventory, run steps, management evidence and Q8 follow-up.
[15/12/2026 16:28] | VERIFIED | group-management | All 12 M8/T13 criteria passed. Clean verify ran 269 tests (23 common, 157 UserApp, 41 AdminApp, 48 server) with no failures, errors or skips. M9/T14 E2EE delivery remains open.
[15/12/2026 16:28] | FILE_MODIFIED | group-management | Completed docs/ai/group-management/plan.md and group-management.md with verified outcomes. Updated the tracker without marking commits.
[15/12/2026 16:29] | VERIFIED | group-management | Both feature documents list exactly the 42 changed paths. Relative links, JSON examples and git diff --check passed. Stopped disposable PostgreSQL and removed its data, temporary device keys and smoke clients.
[15/12/2026 16:29] | COMMIT_REMINDER | group-management | Keep commits separate for the group server, UI, devices, admin revocation, tests and documentation.
[15/12/2026 16:29] | SESSION_END | group-management | M8/T13 ready on feature/group-management. No commit, push or PR in this implementation session.
[15/12/2026 16:31] | SESSION_START | group-management | Minh requested separate commits, a push and a described pull request into main. Confirmed all 42 planned paths and the c45a48d base.
[15/12/2026 16:31] | VERIFIED | group-management | Committed the protocol, administration, device registration, history, group commands, UserApp and tests as nine focused commits. Each staged diff passed whitespace checks.
[15/12/2026 16:31] | SESSION_END | group-management | Recorded plan, protocol, feature notes and tracker in the documentation commit for the M8/T13 pull request.

```

### [18/12/2026]

```
[18/12/2026 17:44] | SESSION_START | group-management | Reopened PR #29 at 8ebbe33 on feature/group-management with a clean working tree. Checked Java 21, project rules and the existing plan.
[18/12/2026 17:44] | PLAN_APPROVED | group-management | Minh approved phases 1 and 2 on 18/12. Allow one eligible invitee, update tests and documents, and record each step. Integration with other PRs is deferred.
[18/12/2026 17:44] | DECISION | group-management | Follow the course brief for User 12.1 and keep GROUP distinct from PRIVATE. Preserve client-issued keys in #30 and the PENDING handoff in #29.
[18/12/2026 17:44] | NOTE | group-management | Docker Desktop is stopped. Locate an isolated PostgreSQL 17 runtime for the regression suite.
[18/12/2026 17:45] | PLAN_UPDATED | group-management | Added iteration 4 to docs/ai/group-management/plan.md before coding. Reopened criteria 1 and 2 and listed the extra files and checks for User 12.1.
[18/12/2026 17:46] | PLAN_UPDATED | group-management | Included the existing NavigationTest sidebar check in iteration 4. It explicitly required three members.
[18/12/2026 17:46] | DECISION | group-management | Run a fresh PostgreSQL 17.12 cluster on loopback using installed binaries and a temporary config outside the checkout.
[18/12/2026 17:46] | CODE_START | group-management | Write failing tests for the one-invitee boundary before changing the service or dialog.
[18/12/2026 17:46] | VERIFIED | group-management | PostgreSQL 17.12 accepted script/schema.sql over JDBC on a fresh database.
[18/12/2026 17:46] | FILE_MODIFIED | group-management | GroupFlowTest.java now rejects self as the sole ID and checks a two-person GROUP alongside PRIVATE, both roles, PENDING, subsequent addition and epoch change.
[18/12/2026 17:46] | FILE_MODIFIED | group-management | NavigationTest.java checks zero, one and removal of the last selection. GroupScreensTest.java checks D01 preselection and both count labels.
[18/12/2026 17:48] | PLAN_UPDATED | group-management | Refined iteration 4 after tracing the request. GroupHandler.invited handles empty input first. GroupService.checkInvites already rejects empty and self selections for creation and addition.
[18/12/2026 17:48] | DECISION | group-management | Remove the redundant creation-only threshold, retain shared validation, and use explicit labels with the same nonempty selection rule in both dialogs.
[18/12/2026 17:48] | FILE_MODIFIED | group-management | Updated docs/backend/protocol.md and docs/database/design-baseline.md for User 12.1, separate GROUP identity and unchanged PRIVATE semantics.
[18/12/2026 17:48] | FILE_MODIFIED | group-management | Aligned M19, BR-09 and UC-22 in docs/ai/requirements-analysis/use-case-specification.md. Updated the group minimum and superseded Q8 fallback in docs/project_roadmap.md.
[18/12/2026 17:48] | BUG_FOUND | group-management | GroupScreensTest.verifyChip reproduced the old disabled Create button at line 149 with a valid name and one preselected person.
[18/12/2026 17:48] | FILE_MODIFIED | group-management | MemberPicker.java now checks picked.isEmpty() and accepts a count label. CreateGroupController.java and AddMemberController.java supply distinct D01 and D04 labels.
[18/12/2026 17:48] | FILE_MODIFIED | group-management | CreateGroupDialog.fxml now tells the creator to choose at least one other person. Layout and styling are unchanged.
[18/12/2026 17:49] | BUG_FOUND | group-management | The new NavigationTest assertion called dialogButton inside onFx. The nested wait timed out after 30 seconds.
[18/12/2026 17:49] | BUG_FIXED | group-management | Read #createButton directly on the JavaFX thread in NavigationTest.java to avoid a nested onFx call.
[18/12/2026 17:49] | FILE_MODIFIED | group-management | Updated docs/tracking.md T3, M8, M9, T13, T14, C6 and User 12.1–12.7. Distinguished pending registration in #29 from device-issued keys and group v2 AAD in #30. Included S05 demo and C10 limitations.
[18/12/2026 17:49] | BUG_FOUND | group-management | The original GroupService rejected GROUP_CREATE for B alone with VALIDATION on memberUserIds in singleInviteeGroupCoexistsWithPrivateChatAndCanGrow.
[18/12/2026 17:49] | FILE_MODIFIED | group-management | Removed the two-invitee gate from GroupService.create. GroupHandler.invited now explains the one-person minimum. Shared eligibility, lock order, roles and pending epoch creation are unchanged.
[18/12/2026 17:49] | CODE_DONE | group-management | Implemented the one-invitee rule and regression tests. Starting the full Maven build with the temporary database.
[18/12/2026 17:50] | VERIFIED | group-management | Full build passed all 157 UserApp tests, including 5 GroupScreensTest and 6 NavigationTest cases. The last-chip and preselection checks now pass.
[18/12/2026 17:50] | FILE_MODIFIED | group-management | Updated docs/ai/group-management/group-management.md with the single-invitee contract, separate conversation IDs and revised acceptance checks.
[18/12/2026 17:50] | FILE_CREATED | group-management | Prepared a temporary JavaFX smoke driver outside the repository to run UserApp with chat.mock=false and exercise D01, S05 and D04 over TCP.
[18/12/2026 17:52] | VERIFIED | group-management | Maven 3.9.9 offline clean verify with Java 21 and PostgreSQL 17.12 passed 270/270 with zero skips, failures or errors. Common 23, UserApp 157, AdminApp 41, ChatServer 49 including GroupFlowTest 7/7.
[18/12/2026 17:52] | VERIFIED | group-management | Loaded script/demo_data.sql on the isolated cluster. The temporary driver ran UserApp and ChatServer over TCP. Logged in as demo_an, searched demo_binh, created a two-member group in D01 and saw PENDING in S05. D04 added demo_chi and S05 showed three members. Both count labels passed.
[18/12/2026 17:52] | FILE_MODIFIED | group-management | Recorded 18/12 evidence for criteria 1 and 2 in plan.md and the reproducible UserApp flow in group-management.md. Retained the 15/12 results for the original three-client and S13 checks.
[18/12/2026 17:52] | VERIFIED | group-management | Validated local links in the plan and feature notes, parsed 91 protocol JSON examples and checked the active group-size rules and tracking entries. git diff --check passed.
[18/12/2026 17:52] | VERIFIED | group-management | Stopped the isolated PostgreSQL server and removed the verified temporary directory with its test credentials, keys, smoke driver and database.
[18/12/2026 17:52] | COMMIT_REMINDER | group-management | Suggested a separate group-management fix commit for the reviewed change. Keep its regression tests and documentation with this feature.
[18/12/2026 17:52] | SESSION_END | group-management | Phases 1 and 2 complete on feature/group-management. All 270 tests and the real TCP UserApp check passed. Changes are local. No commit, push, merge or GitHub comment. Integration and #30 remain separate.
[18/12/2026 17:57] | SESSION_START | group-management | Minh requested the local commit for the reviewed PR #29 fix on feature/group-management.
[18/12/2026 17:57] | VERIFIED | group-management | Checked the 17 changed paths, clean index and git diff --check against 8ebbe33. The prior clean verify passed 270 tests and the TCP UserApp check passed.
[18/12/2026 17:57] | SESSION_END | group-management | Included the one-invitee fix, regression tests, documentation and this tracker update in the local group-management commit. No push or merge.
[18/12/2026 18:06] | SESSION_START | group-management | Integrated #35 as 0e59ad8. Started phase 3 of #29 with main containing #32–#35.
[18/12/2026 18:06] | DECISION | group-management | Preserve private chat search, AI and reporting alongside group navigation. Use the private history device argument in ChatService.recent. Resolve seven overlapping files and retest on PostgreSQL.
[18/12/2026 18:06] | PLAN_UPDATED | group-management | Added iteration 5 to docs/ai/group-management/plan.md before resolving the #29 source conflicts.
[18/12/2026 18:06] | FILE_MODIFIED | group-management | Combined protocol.md and MessageType.java commands, kept showChatAt plus group actions in Navigator.java and MainController.java, combined ChatController.java state and clarified ChatApi.java scope.
[18/12/2026 18:06] | BUG_FIXED | group-management | ChatService.recent now supplies a null device for PRIVATE history, matching the six-argument repository method and LOAD_AROUND.
[18/12/2026 18:08] | VERIFIED | group-management | PostgreSQL 17.12 clean verify passed 320/320 after merging #32–#35. Checked Surefire XML for zero skipped cases, failures and errors. Recorded this run in group-management.md.
[18/12/2026 18:08] | SESSION_END | group-management | All seven #29 conflicts resolved. Ready to merge the tested revision before retargeting #30.
```

### [15/12/2026]

```
[15/12/2026 16:35] | SESSION_START | group-e2ee | Checked the open PR #29 head against the clean checkout and created feature/group-e2ee from 8ebbe33 for planning only.
[15/12/2026 16:35] | PLAN_CREATED | group-e2ee | Started docs/ai/group-e2ee/plan.md for group messaging, client-issued keys and the related M14 verification.
[15/12/2026 16:35] | DECISION | group-e2ee | Use the instructor-confirmed Q8 and the approved M8 handoff. The server-generated key proposal in tracking and CryptoUtil is obsolete.
[15/12/2026 16:37] | QUESTION | group-e2ee | Request review of independent fingerprint confirmation on the issuing device for new or changed keys, GROUP context fields, the existing push for both epoch states and the input limit.
[15/12/2026 16:37] | VERIFIED | group-e2ee | Compared UC-27/28, baseline section 9.5, protocol v1, PR #29 and CryptoUtil. Verified all 11 plan sections, 31 unique planned paths, relative links and 12 not-run criteria. Only the plan and work log changed.
[15/12/2026 16:37] | SESSION_END | group-e2ee | Branch feature/group-e2ee is ready for plan review. No implementation, test execution, commit or push in this planning session.
[15/12/2026 16:48] | SESSION_START | group-e2ee | Revise the M9/T14 plan before final review on feature/group-e2ee.
[15/12/2026 16:48] | DECISION | group-e2ee | Minh chose automatic device key handling with no fingerprint prompts and the existing private-chat limit of 2,000 characters per message.
[15/12/2026 16:48] | PLAN_UPDATED | group-e2ee | Iteration 1 removes manual verification and fingerprint storage. Reuse ChatRules.textError for S05 and align payload bounds and criteria 2 and 3 with the private composer.
[15/12/2026 16:49] | VERIFIED | group-e2ee | Checked ChatRules.textError and the private composer, 2,000-character byte bounds, 11 plan sections, 29 distinct planned paths, links and 12 pending test criteria.
[15/12/2026 16:49] | SESSION_END | group-e2ee | Both decisions recorded for final plan review. No application code, tests or commits changed.
[15/12/2026 16:50] | SESSION_START | group-e2ee | Implement M9 and T14 on feature/group-e2ee with the approved M14 checks.
[15/12/2026 16:50] | PLAN_APPROVED | group-e2ee | Minh approved iteration 1 with automatic distribution and private composer validation.
[15/12/2026 16:50] | CODE_START | group-e2ee | Establish the baseline on a disposable PostgreSQL database and implement the cryptographic contract.
[15/12/2026 16:50] | FILE_MODIFIED | group-e2ee | Added context-bound grant and message codecs to CryptoUtil and tests. Extended MessageType, GroupDto and ChatDto and adapted the S05 fixture.
[15/12/2026 16:53] | VERIFIED | group-e2ee | The isolated PR #29 baseline passed 228 tests with zero skips.
[15/12/2026 16:53] | FILE_MODIFIED | group-e2ee | Added device grant lifecycle, GROUP send and read authorization, registration and roster notifications and device-filtered delivery in the planned server files.
[15/12/2026 16:54] | VERIFIED | group-e2ee | 13 CryptoUtil scenarios passed including v1 downgrade, nonce, tag and context rejection.
[15/12/2026 16:54] | FILE_CREATED | group-e2ee | GroupKeyCache.java and GroupEncryption.java implement per-login grant access, local issuance and authenticated message handling.
[15/12/2026 16:54] | FILE_MODIFIED | group-e2ee | Connected AppSession, ChatApi and GroupApi to the bound device socket and protocol v2 payloads.
[15/12/2026 16:56] | VERIFIED | group-e2ee | All seven GroupFlowTest cases passed on PostgreSQL with real RSA and AES, competing upload, failure rollback, 51-message pagination and offline history.
[15/12/2026 16:56] | FILE_MODIFIED | group-e2ee | Extended GroupFlowTest and connected GroupChatView.fxml, GroupChatController and ChatViews to automatic key setup, messaging and cursor paging.
[15/12/2026 17:00] | VERIFIED | group-e2ee | 39 S05, FXML, navigation and session tests passed. Four JavaFX processes on loopback sent five encrypted messages across four epochs. Same-device history, private chat and membership gaps passed. Checked frames, logs and stored payloads for the test marker and key material.
[15/12/2026 17:00] | FILE_MODIFIED | group-e2ee | Refresh the group if initial roster lookup overlaps registration. Check private participants on MARK_READ, current period on send and stale registration in SessionRaceTest.
[15/12/2026 17:01] | FILE_CREATED | group-e2ee | GroupEncryptionTest covers recipient validation, grant races, cache lifetime, oversized frames and composer boundaries.
[15/12/2026 17:01] | FILE_MODIFIED | group-e2ee | Added S05 tests for encrypted echo, composer boundaries, duplicate delivery, failed draft retention and read markers across damaged messages.
[15/12/2026 17:03] | VERIFIED | group-e2ee | Five GroupEncryptionTest, seven SessionRaceTest and seven GroupScreensTest cases passed in focused runs. Added server recovery and device replacement tests and cross-epoch paging checks.
[15/12/2026 17:04] | BUG_FOUND | group-e2ee | The added current-period check used a PRIVATE-only repository method. GroupFlowTest caught a NOT_FOUND response on a valid GROUP send.
[15/12/2026 17:04] | BUG_FIXED | group-e2ee | Pass the conversation type explicitly to openPeriod. Retain both the original private rule and the active group period check.
[15/12/2026 17:04] | FILE_MODIFIED | group-e2ee | Updated docs/backend/protocol.md for the v2 grant and message formats, group summary, command coverage, rotation notifications and recovery.
[15/12/2026 17:05] | FILE_MODIFIED | group-e2ee | GroupKeyCache retains the authenticated period for the live composer. Bound grant timeouts allow a fresh lookup. S05 counts paged incoming messages separately from new pushes and tests recovery after a missing notification and a group switch.
[15/12/2026 17:07] | VERIFIED | group-e2ee | 238 module tests passed with zero skips. The next focused run passed all 14 client tests including late grant after navigation and manual refresh. Repeated the four-process smoke check, decoding the UTF-16LE server log and comparing all four private keys and all four epoch secrets.
[15/12/2026 17:07] | CODE_DONE | group-e2ee | Completed M9, T14 and related M14 coverage. Added explicit lost send ACK reconciliation coverage before clean verification.
[15/12/2026 17:09] | VERIFIED | group-e2ee | Maven clean verify passed all 282 tests with zero errors, failures or skips. Parsed 91 JSON examples. A final four-client run covered six messages across five epochs, automatic replacement, no history backfill and five private key checks.
[15/12/2026 17:09] | DOC_CREATED | group-e2ee | docs/ai/group-e2ee/group-e2ee.md records the actual files, command sequence, protocol, 12 results and trust limitations.
[15/12/2026 17:09] | FILE_MODIFIED | group-e2ee | Recorded the 12 passing criteria in docs/ai/group-e2ee/plan.md and updated the feature tracker. No repository commit was requested.
[15/12/2026 17:09] | VERIFIED | group-e2ee | All 29 local paths match the plan and feature document. Local links, JSON examples and git diff --check passed. Stopped the temporary PostgreSQL server and removed its data, test logs, driver and disposable device keys.
[15/12/2026 17:09] | COMMIT_REMINDER | group-e2ee | Keep grant handling, encrypted messaging, UI, tests and documentation in separate focused commits. Suggested message feat(group-e2ee): send and read encrypted group messages.
[15/12/2026 17:09] | SESSION_END | group-e2ee | M9 and T14 with the associated M14 tests passed all 12 checks on feature/group-e2ee. Changes remain local and uncommitted.
[15/12/2026 17:19] | SESSION_START | group-e2ee | Minh approved separate commits, push and a pull request for the tested M9 and T14 changes.
[15/12/2026 17:19] | VERIFIED | group-e2ee | Confirmed all 29 paths against the plan and the open PR #29 head at 8ebbe33.
[15/12/2026 17:19] | SESSION_END | group-e2ee | Split the approved changes by responsibility on feature/group-e2ee. Target feature/group-management to keep the review limited to M9 and T14.
```

### [18/12/2026]

```
[18/12/2026 18:09] | SESSION_START | group-e2ee | After #29 merged as 617d423, began updating #30 from main. Retain the one-invitee contract and the full private chat API.
[18/12/2026 18:09] | PLAN_UPDATED | group-e2ee | Recorded iteration 2 in docs/ai/group-e2ee/plan.md before resolving the #30 integration.
[18/12/2026 18:09] | FILE_MODIFIED | group-e2ee | Preserved one-invitee creation and GROUP_KEY_ROTATED in protocol.md. Kept private chat actions, EncryptedSend and sendGroup in ChatApi.java. Combined both work logs and progress rows.
[18/12/2026 18:12] | VERIFIED | group-e2ee | clean verify and Surefire XML confirmed 333/333 tests. A separate disposable DB used create_db.sql from #36. Ran two real JavaFX clients, the TCP server and AdminApp using a temporary driver outside the repository.
[18/12/2026 18:12] | VERIFIED | group-e2ee | D01 accepted Bình as the only invitee. Both clients displayed both messages. DB group 13 had two senders, two ciphertexts at version 2 and no clear text. Adding Chi closed the previous epoch and activated another.
[18/12/2026 18:12] | VERIFIED | group-e2ee | The AdminApp DAO locked Bình, ADMIN_KICK returned the live session to login, and the test unlocked the account. Captured the 17 main screens for the local report.
[18/12/2026 18:12] | FILE_MODIFIED | group-e2ee | Recorded integration results in docs/ai/group-e2ee/group-e2ee.md.
[18/12/2026 18:12] | SESSION_END | group-e2ee | Verified #30 on top of #29. No external SMTP or LLM service used.
```

### [17/12/2026]

```
[17/12/2026 21:58] | SESSION_START | demo-data | Started M11 (moved from Minh 12/12) on a new branch feature/demo-data from main 1c15b03, worktree wt/demo-data.
[17/12/2026 22:00] | PLAN_CREATED | demo-data | Created docs/database/ai/demo-data/plan.md (full demo_data.sql with explicit IDs, empty-DB guard, fixture checks; create_db.sql = schema.sql + demo_data.sql); status AWAITING_APPROVAL.
[17/12/2026 22:00] | QUESTION | demo-data | Raised with the user: demo_data.sql refuses a non-empty users table instead of ON CONFLICT DO NOTHING; fixed dates instead of now()-relative ones.
[17/12/2026 22:02] | PLAN_APPROVED | demo-data | User approved the plan: empty database only, fixed dates. Status IN_PROGRESS.
[17/12/2026 22:02] | CODE_START | demo-data | Step 1: BCrypt hashes for 10 new accounts with jBCrypt 0.4 (cost 10, same as Passwords.hash).
[17/12/2026 22:04] | FILE_MODIFIED | demo-data | script/demo_data.sql: 14 users (1 LOCKED, 1 soft-deleted, 1 INTERNAL) over 2025-2026, generated monthly logins, 15 friendships, 3 PENDING invitations, 10 PRIVATE + 2 GROUP conversations, 36 messages, read pointers, 6 spam reports, 10 audit rows, setval, DO check block.
[17/12/2026 22:05] | VERIFIED | demo-data | Fresh chat_m11_test: schema.sql + demo_data.sql exit 0; second run refused by the guard. Registrations 6 in 2025 and 6 in 2026; distinct active users every month from 03/2025.
[17/12/2026 22:05] | BUG_FOUND | demo-data | demo_hai, demo_tam and demo_an (25/03/2025) had messages on days without any login, which S17 would show as activity without a login.
[17/12/2026 22:06] | BUG_FIXED | demo-data | Added one login 5 minutes before each sender's first message of a day and a check that no message precedes its sender's first login; setval moved into a DO block so psql prints nothing.
[17/12/2026 22:06] | FILE_CREATED | demo-data | script/create_db.sql = header + schema.sql + demo_data.sql (919 lines).
[17/12/2026 22:06] | VERIFIED | demo-data | create_db.sql alone on chat_m11_full gives the same counts as the split load in all 11 tables checked (users 14, login_history 235, messages 36, epochs 0); 14/14 documented passwords pass BCrypt.checkpw.
[17/12/2026 22:08] | VERIFIED | demo-data | ChatServer built from main on chat_m11_full, port 9411, raw socket client: demo_an LOGIN ok, 4 chats (unread 3 from demo_dung, 2 from demo_tam, canReportSpam true), 4 friends, 2 incoming + 1 outgoing invitations, SEARCH_MESSAGES 'báo cáo' 4 hits; demo_hai LOCKED, demo_quan UNAUTHENTICATED. SQL spot-check: 2 groups with admins, friends of friends for all but demo_tam, reports 3/2/1.
[17/12/2026 22:09] | DOC_CREATED | demo-data | Created docs/database/ai/demo-data/demo-data.md (load steps, accounts, Excel row to data map, limits, 6 checks).
[17/12/2026 22:09] | FILE_MODIFIED | demo-data | docs/project_roadmap.md section 7 step 2: demo_data.sql runs only on an empty DB, how to reload. plan.md Status DONE, criteria 1-6 PASS.
[17/12/2026 22:09] | CODE_DONE | demo-data | M11 done within the tracking scope; group messages, keys, blocks and hidden messages are left to the app.
[17/12/2026 22:09] | COMMIT_REMINDER | demo-data | feat(demo-data): seed full demo data and add create_db.sql, author JuliaTrang only, no co-author line.
[17/12/2026 22:09] | SESSION_END | demo-data | M11 ready for commit/PR on feature/demo-data. Dev chatdb must be dropped and recreated to load it.
[17/12/2026 22:25] | VERIFIED | demo-data | T15 found admin clean verify red on this branch: AdminDaoTest (audit count 6 vs 2), StatsDaoTest (duplicate conversation_members), StatsScreensTest (2026 activity chart) because TestDb loaded script/demo_data.sql, which M11 rewrote
[17/12/2026 22:25] | DECISION | demo-data | TestDb loads its own copy of the four pre-M11 demo accounts (ACCOUNTS) instead of script/demo_data.sql, so video data changes no longer move test counts
[17/12/2026 22:25] | VERIFIED | demo-data | ./mvnw -o -pl src/admin -am verify -Dchat.config=<PostgreSQL 17 local> exit 0: admin 51 tests, 0 failures/errors/skipped
```

### [18/12/2026]

```
[18/12/2026 18:13] | SESSION_START | demo-data | Merged #30 as a08a540 and integrated main into #36 after testing its create_db.sql with the live JavaFX clients.
[18/12/2026 18:13] | FILE_MODIFIED | demo-data | Combined the M11 entries and integration log in docs/ai/work-log.md. Keep the independent AdminApp TestDb fixture and the approved demo seed.
[18/12/2026 18:16] | VERIFIED | demo-data | Verified create_db.sql includes schema.sql and demo_data.sql in full. Loaded the combined file in another empty PostgreSQL 17.12 database for local demo capture. All 333 tests passed again, including 67 AdminApp tests with isolated fixtures.
[18/12/2026 18:16] | SESSION_END | demo-data | Integration with #30 is ready. No change to application code or seed data.
[18/12/2026 18:17] | SESSION_START | m12-database-design | Brought main at 97b334d into #31 after #36. Rechecked the two final review notes and the M12 tracker status.
[18/12/2026 18:17] | PLAN_UPDATED | m12-database-design | Documented iteration 1 for the reviewed ERD labels, membership example and tracker before editing.
[18/12/2026 18:17] | FILE_MODIFIED | m12-database-design | Updated docs/database/reports/m12-database-design.md, docs/ai/m12-database-design/m12-database-design.md and docs/tracking.md with the printed cursor names, admin removal and M12 completion.
[18/12/2026 18:17] | VERIFIED | m12-database-design | Confirmed all 15 report rows against CREATE TABLE, counted 33 FK references, checked the image path and compared src, script and pom.xml with the tested #36 tree.
[18/12/2026 18:17] | SESSION_END | m12-database-design | M12 ready for the final merge. Only report and tracking content changed relative to main.
[18/12/2026 19:40] | SESSION_START | admin-spam | Excel admin 4.2 asks to filter spam reports by time/username/email; S14 matched only the username (found while writing the T17 video script). New branch feature/admin-spam-email from main b6ba664, worktree wt/admin-spam-email.
[18/12/2026 19:42] | PLAN_UPDATED | admin-spam | Iteration 1 in docs/frontend/ai/admin-spam/plan.md: the S14 search box matches the reported username or email, email shown after the full name.
[18/12/2026 19:55] | FILE_MODIFIED | admin-spam | SpamDao.page (username OR email, selects t.email), SpamRow.reportedEmail, SpamController reported cell, SpamView prompt text; SpamDaoTest + AdminScreensTest search by an email that does not contain the username.
[18/12/2026 20:05] | VERIFIED | admin-spam | ./mvnw -o clean verify -Dchat.config=<local PostgreSQL> exit 0: 333 tests (common 24, user 185, admin 67, server 57), 0 failures/errors/skipped.
[18/12/2026 20:05] | SESSION_END | admin-spam | Ready for PR: fix(admin-spam): filter S14 spam reports by reported email, author JuliaTrang only.
```

### [17/12/2026]

```
[17/12/2026 22:12] | SESSION_START | release-build | Start T17: user.jar/admin.jar packaging, user guide and video script by Excel row. Worktree wt/release-build, branch feature/release-build from main 1c15b03.
[17/12/2026 22:20] | PLAN_CREATED | release-build | Created docs/ai/release-build/plan.md (launchers + maven-shade-plugin, build_release.bat, HDSD, video script). Status AWAITING_APPROVAL.
[17/12/2026 22:20] | QUESTION | release-build | Asked where HDSD and video script live (Markdown in repo vs Claude Doc) and whether HDSD links the existing screen PNG names for T16 to overwrite.
```

### [18/12/2026]

```
[18/12/2026 18:40] | SESSION_START | release-build | Resume T17 after #29-#36 merged. Moved feature/release-build onto origin/main b6ba664; kept both tracker rows (m12-database-design, release-build) in work-log.md.
[18/12/2026 18:41] | PLAN_APPROVED | release-build | Trang approved the plan: HDSD and video script as Markdown in docs/ai/release-build/, HDSD links the existing PNG names in docs/frontend/screens/ for T16 to overwrite; assumption 3 confirmed (#29-#36 merged). Status IN_PROGRESS.
[18/12/2026 18:41] | CODE_START | release-build | Step 1: UserLauncher/AdminLauncher and maven-shade-plugin 3.6.2 for user/admin.
[18/12/2026 18:42] | FILE_CREATED | release-build | src/user/.../UserLauncher.java, src/admin/.../AdminLauncher.java: plain main classes for the shaded jars.
[18/12/2026 18:42] | FILE_MODIFIED | release-build | pom.xml (shade 3.6.2 in pluginManagement), src/user/pom.xml and src/admin/pom.xml (finalName user/admin, shade at package with ServicesResourceTransformer, launcher manifest, no module-info/signatures).
[18/12/2026 18:43] | VERIFIED | release-build | Criterion 1 PASS: package builds user.jar/admin.jar; manifests name the launchers; glass.dll, prism_d3d.dll and the Ikonli Feather service in both; java.sql.Driver service in admin.jar.
[18/12/2026 18:44] | FILE_CREATED | release-build | script/build_release.bat (build, copy 3 jars + config.example.properties into release/); .gitignore ignores release/ content except .gitkeep.
[18/12/2026 18:44] | BUG_FOUND | release-build | First .bat run: "'mvnw.cmd' is not recognized" because cmd does not search the current folder (NoDefaultCurrentDirectoryInExePath); release/config.example.properties showed as untracked.
[18/12/2026 18:45] | BUG_FIXED | release-build | .bat calls .\mvnw.cmd; .gitignore uses /release/* + !/release/.gitkeep. Criterion 4 PASS on clean targets, run from outside the repo.
[18/12/2026 18:50] | VERIFIED | release-build | Criteria 2-3 PASS: release copied to a scratch folder with config.properties (DB chat_t17 from create_db.sql, port 9417); server.jar listened on 9417; java -jar user.jar/admin.jar opened S01/S10 without --module-path; demo_an <-> demo_binh message pushed both ways and demo_admin login + S11 page (12 users) ran through the jar classes with scratchpad clients. Windows were not clicked through.
[18/12/2026 18:55] | NOTE | release-build | Excel admin 4.2 asks to filter spam reports by email; SpamDao.page filters only by reported username. Not changed (T11 scope); flagged in kich-ban-video.md.
[18/12/2026 18:55] | DOC_CREATED | release-build | docs/ai/release-build/huong-dan-su-dung.md (HDSD) and kich-ban-video.md (55 graded rows in Excel order); README.md section "Chạy bản release".
[18/12/2026 18:56] | VERIFIED | release-build | Criteria 6-7 PASS: script headings = the 55 graded rows of "Tu danh gia" in order; HDSD names all 29 PNGs in docs/frontend/screens (28 links resolve, D06 out of scope), start order PostgreSQL -> server -> AdminApp -> UserApp.
[18/12/2026 19:00] | VERIFIED | release-build | Criterion 5 PASS: clean verify on empty chat_t17_test + schema.sql, port 9418: 333 tests (common 24, user 185, admin 67, server 57), 0 failures/errors/skips. A first run without schema.sql failed with relation "users" does not exist (test setup, not code).
[18/12/2026 19:02] | PLAN_UPDATED | release-build | Iteration 1: explicit .\mvnw.cmd, release/ ignore pattern, 55 graded rows instead of 57, S14 email gap recorded. Status DONE, all 7 criteria PASS.
[18/12/2026 19:02] | DOC_CREATED | release-build | docs/ai/release-build/release-build.md.
[18/12/2026 19:02] | CODE_DONE | release-build | T17 packaging, HDSD and video script done; T16 screenshots and M13 server.jar on another machine remain outside this feature.
[18/12/2026 19:02] | COMMIT_REMINDER | release-build | Focused commits on feature/release-build (launchers + shade, release script, HDSD + video script, docs), author JuliaTrang only, no co-author line.
[18/12/2026 19:02] | SESSION_END | release-build | Ready for push and PR to main.
[18/12/2026 20:15] | FILE_MODIFIED | release-build | kich-ban-video.md: demo Gmail filled in (hoangtrang555htm@gmail.com, +khanh for Admin 1.5, +user for User 1/3); Admin 4.2 now films the email search (nam@example) that PR #38 adds. release-build.md known limitation points to #38.
```

<!-- APPEND NEW ENTRIES -->

---

## 5. PROGRESS TRACKER

**Legend:** ⬜ not started | 🔄 in progress | ✅ done

**Update rule:** Update the matching row whenever a feature's status changes. Mark a column ✅ only when it is really complete:
- **Plan** = `plan.md` exists and is fully filled in (Rule 1).
- **Code** = implementation is finished.
- **Verified** = every success criterion in `plan.md` was checked and passed (Rule 12).
- **Doc** = `docs/ai/<feature-name>/<feature-name>.md` exists (Rule 2).
- **Committed** = the user confirmed the separate commit `feat(<feature-name>): ...` (Rule 4).

| Feature | Plan | Code | Verified | Doc | Committed |
|---|---|---|---|---|---|
| requirements-analysis | ✅ | ✅ | 🔄 | ✅ | ⬜ |
| project-setup | ✅ | ✅ | ✅ | ✅ | ✅ |
| ui-user-screens | ✅ | ✅ | ✅ | ✅ | ✅ |
| ui-admin-screens | ✅ | ✅ | ✅ | ✅ | ⬜ |
| socket-server | ✅ | ✅ | ✅ | ✅ | ✅ |
| auth-server | ✅ | ✅ | 🔄 | ✅ | ✅ |
| profile-server | ✅ | ✅ | 🔄 | ✅ | ⬜ |
| socket-client | ✅ | ✅ | ✅ | ✅ | ✅ |
| auth (→ tách thành auth-server / auth-ui) | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| auth-ui | ✅ | 🔄 | ✅ | ✅ | ✅ |
| friend-ui | ✅ | 🔄 | ✅ | ✅ | ✅ |
| chat-1-1-ui | ✅ | 🔄 | ✅ | ✅ | ✅ |
| chat-1-1 (→ tách thành chat-1-1-server / chat-1-1-ui) | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| chat-1-1-server | ✅ | ✅ | 🔄 | ✅ | ⬜ |
| chat-history-server | ✅ | ✅ | 🔄 | ✅ | ⬜ |
| reset-ai-spam-server | ✅ | ✅ | ✅ | ✅ | ⬜ |
| reset-ai-spam-ui | ✅ | ✅ | ✅ | ✅ | ⬜ |
| group-chat | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| friend-server | ✅ | ✅ | 🔄 | ✅ | ✅ |
| friend-system | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| spam-report | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| admin-user-mgmt | ✅ | ✅ | ✅ | ✅ | ✅ |
| admin-stats | ✅ | ✅ | ✅ | ✅ | ✅ |
| m12-database-design | ✅ | ✅ | ✅ | ✅ | ✅ |
| release-build | ✅ | ✅ | ✅ | ✅ | ✅ |
| email-reset-pw | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| llm-integration | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| group-encryption | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| database-design-baseline | ⬜ | ⬜ | ⬜ | 🔄 | ⬜ |
| core-database | ⬜ | ✅ | 🔄 | ⬜ | ⬜ |
| social-private-database | ⬜ | ✅ | ⬜ | ⬜ | ⬜ |
| group-e2ee-database | ⬜ | ✅ | ⬜ | ⬜ | ⬜ |
| e2ee-client | ✅ | 🔄 | ✅ | ✅ | ⬜ |
| ui-align-decisions | ✅ | ✅ | ✅ | ✅ | ⬜ |
| database-schema | ✅ | ✅ | 🔄 | ✅ | ⬜ |
| ui-username-group-size | ✅ | ✅ | ✅ | ✅ | ✅ |
| docs-db-rule-sync | ✅ | ✅ | ✅ | ✅ | ✅ |
| docs-restructure | ✅ | ✅ | ✅ | ✅ | ✅ |
| db-fe-conflict-fix | ✅ | ✅ | ✅ | ✅ | ✅ |
| report-v1-sync | ✅ | ✅ | ✅ | ✅ | ⬜ |
| use-case-sync | ✅ | ✅ | ✅ | ✅ | ✅ |
| admin-spam | ✅ | ✅ | 🔄 | ✅ | ⬜ |
| admin-reset-email | ✅ | ✅ | ✅ | ✅ | ⬜ |
| group-management | ✅ | ✅ | ✅ | ✅ | ✅ |
| group-e2ee | ✅ | ✅ | ✅ | ✅ | ✅ |
| demo-data | ✅ | ✅ | ✅ | ✅ | ⬜ |

**database-schema current phase:** IN_PROGRESS after final documentation review; approved SQL/test sources unchanged. Recorded new-model execution on jcs_schema_test_20261119_120407_2ed14e (PostgreSQL17.11) has A48/B40/C11 SQL simulations PASS and unchanged rollback fingerprint; not rerun in review. Required V2/V4-V9 boundary/writer/committed-race acceptance remains incomplete; downstream D application/E2EE NOT RUN. Decision coverage and README/use-case/UI handoff documented. Plan/Code/Doc complete; Verified in progress; Committed unconfirmed by user despite visible Git history.
