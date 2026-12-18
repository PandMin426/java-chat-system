# PLAN — m12-database-design

| Field | Value |
|---|---|
| Feature name | `m12-database-design` |
| Created | 15/12/2026 |
| Owner(s) | Minh |
| Branch | `docs/m12-database-design` from `origin/main` at `1c15b03` |
| Target date | 17/12/2026 |
| Status | `DONE` |
| Plan approved by user | YES (15/12/2026) |

## 1. SUMMARY

Prepare the Vietnamese database design section of the V2 report required by the [course brief](../../Final_Project_He_Thong_Chat_Chi_Tiet.md#L462). Follow [M12](../../tracking.md#L233) so a reader can identify the 15 tables, trace their relationships and understand the constraints that protect the data.

## 2. INPUT / OUTPUT

### Input

- [PostgreSQL schema](../../../script/schema.sql) for actual tables, column names, keys, checks and indexes, including constraints added after table creation.
- [Database design baseline](../../database/design-baseline.md) sections 2–3, 5–7 and 10 for table purposes, the three existing diagrams and the division of responsibility between database and application.
- [V2 handoff](../../tracking.md#L254) for the shared report assembled in C10.

### Output / Expected result

- A self-contained Vietnamese section titled **Thiết kế cơ sở dữ liệu**, with a short introduction, one captioned overview ERD, a 15-row table of purposes and keys, and a concise explanation of key constraints.
- An editable diagram source and a high-resolution PNG ready to insert into the shared report. Keep the image and caption readable when placed on an A4 page.

## 3. SCOPE

### In scope

Cover each physical table once in the inventory and group related tables in the diagram.

| Area | Tables | Count |
|---|---|---|
| Accounts and access | `users`, `login_history` | 2 |
| Social relationships | `friend_requests`, `friendships`, `user_blocks` | 3 |
| Conversations and history | `conversations`, `conversation_members`, `membership_periods`, `messages`, `message_hidden` | 5 |
| Group encryption | `e2ee_devices`, `group_key_epochs`, `group_key_grants` | 3 |
| Moderation and audit | `spam_reports`, `admin_audit_log` | 2 |

### Out of scope

No schema, seed, query, application, dependency, protocol or tracking changes. Exclude the full column dictionary, exhaustive index catalog, system architecture and JAR delivery (M13), report assembly and final PDF (C10). Do not copy the entire baseline.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | M12 covers the 15 tables in the current SQL schema. The schema determines physical constraints if the baseline differs. | CONFIRMED |
| 2 | ASSUMPTION | Deliver Vietnamese Markdown and a separate PNG for insertion into the team's report. C10 owns final pagination and figure numbering. | CONFIRMED |

No blocking question. The proposed handoff format is part of this plan for review.

## 5. APPROACH

### Step 1 — Establish the inventory

- **Action** — Compare the SQL definitions with the baseline. Record each primary key, the target and role of each foreign key, nullable references and conditional uniqueness. Include both message cursor constraints added by `ALTER TABLE conversation_members`.
- **Verify** — Compare the exact set of names against section 3. Resolve any differences against the SQL before drawing the diagram.

### Step 2 — Draw the overview ERD

- **Action** — Use the three baseline diagrams as references for one compact overview. Show physical names, key columns, cardinalities and a legend. Distinguish repeated references to `users` by role. Show composite keys as one relationship per constraint. Use concise labels for read and clear cursors to keep the diagram legible.
- **Verify** — Trace each edge to the DDL, including the sender grant and the link from membership periods to conversation members. Render locally and inspect the PNG at A4 size for clipping, overlaps and ambiguous endpoints.

### Step 3 — Write the Vietnamese report section

- **Action** — Give each table a short purpose and its primary key, with important foreign keys or relationships. Explain case-insensitive account uniqueness, ordered friendship and private conversation pairs, pending requests, per-user message visibility, membership periods, device generations, epochs and sender grants. Explain how PRIVATE text and GROUP ciphertext differ in storage.
- **Verify** — Check each claim against a named constraint, index or documented application responsibility. Walk through a private conversation and a group member leaving and rejoining. Distinguish database integrity from client-side encryption and server-side authorization. Do not describe the server as generating the group secret.

### Step 4 — Prepare the handoff

- **Action** — Embed the PNG by relative path, add a Vietnamese caption and organize the section for reuse in C10. Record verification evidence in the feature description and work log.
- **Verify** — Preview the section, check all local references and compare changed paths with section 6. Confirm the content can be placed in the report without requiring a Mermaid renderer.

### Alternatives considered

The three existing diagrams contain useful detail but repeat several entities. One overview with a separate key summary reduces repetition. If the overview cannot be read on A4, document the layout change in section 10 before splitting the output.

## 6. FILES TO CREATE / MODIFY

Only the plan and work log change during planning. Record an iteration before expanding this list.

| Action | File path | Description |
|---|---|---|
| CREATE | `docs/ai/m12-database-design/plan.md` | Scope, review status and verification criteria |
| MODIFY | `docs/ai/work-log.md` | Session entries and tracker |
| CREATE | `docs/database/reports/m12-database-design.md` | Vietnamese V2 report section after approval |
| CREATE | `docs/database/reports/m12-erd.mmd` | Editable Mermaid source after approval |
| CREATE | `docs/database/reports/m12-erd.png` | Rendered overview for the report after approval |
| CREATE | `docs/ai/m12-database-design/m12-database-design.md` | Completion record and actual verification results |

## 7. DEPENDENCIES

### Libraries / frameworks

Markdown, a local Mermaid renderer and Git. Use temporary rendering tools if necessary and keep application dependencies unchanged.

### Depends on other features

The existing schema and baseline supply the model. No running database, sample records or merge of the group application branches is required. Recheck the schema revision before handoff.

### Technical constraint check (Rule 8)

- [x] Documentation only. Application networking remains on `java.net.Socket` and `java.net.ServerSocket`.
- [x] No WebSocket library or API is introduced.

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| A diagram omits composite or late-added references | HIGH | Reconcile the diagram with both CREATE and ALTER statements. |
| A reader confuses one membership record with multiple periods | HIGH | Explain a rejoin using a new period and the original grant boundaries. |
| The report attributes application checks to SQL | HIGH | Identify the enforcing layer and verify the relevant constraint or baseline section. |
| A dense figure is hard to read in print | MEDIUM | Keep key fields in the diagram, explain details in text and inspect an A4 preview. |

## 9. SUCCESS CRITERIA AND VERIFICATION

Mark M12 complete only after the report artifacts pass all checks.

| # | Criterion | How to verify | Result |
|---|---|---|---|
| 1 | Complete inventory | Compare `rg -n '^CREATE TABLE' script/schema.sql` with the report and ERD. Require 15 distinct matching names and 15 description rows. | PASS |
| 2 | Correct keys and relationships | Compare keys, optionality and role labels with `rg -n 'PRIMARY KEY|FOREIGN KEY|REFERENCES|ALTER TABLE' script/schema.sql`. Check both cursor references and the composite sender grant. | PASS |
| 3 | Accurate constraints | Compare each rule with CHECK, UNIQUE or partial index predicates and baseline section 10. Verify private and group examples without attributing client or server logic to SQL. | PASS |
| 4 | Legible diagram | Render the Mermaid file locally, open the resulting PNG in an A4 preview and check all names, labels, lines and the caption. | PASS |
| 5 | Report handoff | Read the Vietnamese section independently, resolve its image link and confirm the PNG can be inserted without rendering Markdown. | PASS |
| 6 | Scope | Run `git diff --check`, inspect `git status --short -uall` and compare all changed paths to section 6. | PASS |

## 10. ITERATION LOG

## [ITERATION 1 - 18/12]

**Reason for change** — Match the printed ERD labels and the membership actions available in the integrated application.

**Old approach** — Refer to the two message cursors by FK number and describe voluntary departure.

**New approach** — Name the two cursors as printed, describe removal by a group admin followed by re-addition, and mark M12 in docs/tracking.md.

**Impact** — Check docs/database/reports/m12-database-design.md against the SQL schema and unchanged ERD. Record verification in the feature notes and docs/ai/work-log.md. Application sources, dependencies and scripts must match the tested #36 merge.

## 11. FINAL RESULT

| Field | Value |
|---|---|
| Completion date | 15/12/2026 |
| Commit message to use | `docs(m12-database-design): prepare the database design section for report V2` |
| Notes | All six checks passed. See the [handoff record](./m12-database-design.md) for print layout notes and the [Vietnamese report](../../database/reports/m12-database-design.md) for the content. |
