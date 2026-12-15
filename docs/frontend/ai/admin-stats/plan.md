# PLAN — admin-stats

| Field | Value |
|---|---|
| Feature name | `admin-stats` (T12) |
| Created | 15/12/2026 |
| Owner(s) | Minh |
| Status | `DONE` |
| Plan approved by user | YES (15/12/2026) |

---

## 1. SUMMARY

Connect the existing AdminApp reports S15–S17 to PostgreSQL through a read-only `StatsDao`. A signed-in administrator can inspect registrations, friendship counts and activity, and compare monthly totals for a selected year. T12 covers [Admin 5–9](../../../tracking.md) with a combined weight of 3.0 under the allocation in [PR #26](https://github.com/PandMin426/java-chat-system/pull/26).

| Screen | Course criteria | Use cases | Weight |
|---|---|---|---:|
| S15 — Đăng ký mới | ADM-05, ADM-06 | UC-42, UC-43 | 1.00 |
| S16 — Số lượng bạn bè | ADM-07 | UC-44 | 0.75 |
| S17 — Người dùng hoạt động | ADM-08, ADM-09 | UC-45, UC-46 | 1.25 |

## 2. INPUT / OUTPUT

### Input

- S15 and S17 take an inclusive date range via **Từ**, **Đến**, **Xem**. Default to the first day of the current month through today in `Db.ZONE` (`Asia/Ho_Chi_Minh`). Keep the two existing year buttons **2025** and **2026**, with **2026** initially selected on each chart.
- All lists support name search and ascending/descending sorting by full name or account creation time. S15 also supports email search and sorting per T12.
- S16 and S17 open with `> 5` selected. Keep **Tất cả**, `=`, `<`, `>` and the editable numeric spinner. The comparison applies to direct friends on S16 and app opens on S17. **Tất cả** removes only the numeric restriction.

### Output / Expected result

| Screen | Table | Chart |
|---|---|---|
| S15 | Username, full name, email and creation time for `SELF_REGISTERED` accounts in the selected period. Exclude internal accounts. | Twelve monthly registration counts and their annual sum. |
| S16 | Username, full name, creation date, direct friends and distinct friends at exactly two hops. Include zero counts. | None. |
| S17 | Username, full name, creation date, successful UserApp logins, distinct private recipients and distinct groups sent to. Require at least one login in the period. | Twelve monthly counts of distinct users with a successful UserApp login. One person may count in several months. |

Each table reports the matching row count. Empty results show zero and an empty table. Each chart shows January through December, with zero for months without events. Changing the list filters leaves the chart for the selected year intact.

## 3. SCOPE

### In scope

- Adapt Q02, Q04, Q05 and Q06 from [queries.sql](../../../../script/queries.sql) for JDBC. Add the monthly registration aggregation using Q06 eligibility and Q04 month boundaries.
- Connect existing controls, replace sample values and fixed dates, handle validation, empty results and database errors in Vietnamese. Keep the existing layouts, tabs and JavaFX bar charts.
- Verify each query on disposable PostgreSQL data and exercise the three views with real controls. Update the tests that currently depend on sample values.

### Out of scope

- Changes to S10–S14, UserApp, ChatServer, socket commands, schema, seed files or M11 demo data. Leave S14's sample data available.
- Additional charts, chart type selection, combined charts, exports, pagination controls, group messaging implementation or a new reporting framework.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | Decision | S16 follows Q02, [database baseline §9.6](../../../database/design-baseline.md) and the [recorded D22 answer](../ui-align-decisions/plan.md). The older BR-13/UC-44 wording adds direct friends. Use only distinct second-degree friends, excluding self and direct friends. Preserve the stored graph, including retained identities. | CONFIRMED |
| 2 | Decision | S17 follows Q04/Q05 and T12. An app open is a successful UserApp login. Count targets of messages sent in the period. Receiving a message, joining a group or signing in to AdminApp contributes no activity. Hiding messages or clearing history leaves source events intact. | CONFIRMED |
| 3 | Decision | S15 includes email in search and sorting as specified in [T12](../../../tracking.md). Retain historical self-registrations after soft deletion, consistent with Q06. | CONFIRMED |
| 4 | Decision | Preserve the prototype's numeric controls and default `> 5` on S16 and S17. A small database can legitimately produce zero matches. Keep the selected filter visible. | CONFIRMED |
| 5 | Decision | Preserve the S15 and S17 year buttons and their layout. Load actual monthly counts from PostgreSQL for the selected year. The prototype offers 2025 and 2026 only. | CONFIRMED |
| 6 | Decision | Use the existing search field for case-insensitive substring matches on username and full name, plus email on S15. Keep accents as entered. Apply filters and sorting locally to the complete query result. | CONFIRMED |

Minh approved the revised plan on 15/12/2026. No planning questions remain open.

## 5. APPROACH

### Step 1 — Establish the database test cases

- **Action:** Run the current admin tests as a baseline. In `StatsDaoTest`, use `TestDb.create()` and add fixtures only in that test schema. Include boundary timestamps, a small friendship graph, repeated logins, an incoming-only message, repeated private sends and valid group sends with the required membership, device, epoch and grant rows.
- **Verify:** Check the expected fixture rows independently with `TestDb.count`. Confirm the test schema is removed on close. Use fixed dates for assertions so the result does not depend on the day of the run.

### Step 2 — Implement the five read operations

- **Action:** Implement `StatsDao.newUsers(from, to)`, `newUsersMonthly(year)`, `friendCounts()`, `activity(from, to)` and `activityMonthly(year)` through `Db.read` and `Db.query`. Bind parameters with JDBC. Convert the inclusive date range into a half-open interval from local midnight through the start of the day after the end date. Keep full creation timestamps for sorting even where the table displays dates only.
- **Action:** Aggregate logins and sent messages separately before joining by user. Count distinct recipients and group IDs using metadata only. Return twelve ordered monthly counts for each chart. Use the three report row records under `model/`.
- **Verify:** Run one or two DAO tests per operation against the expected values in criteria 1–5. Compare a full year's registration count with the sum of its monthly values.

### Step 3 — Connect S15–S17

- **Action:** Guard database work with `AdminSession.signedIn()`. Use `Async.run` for JDBC and update controls on the FX thread. Track the latest request separately for each list and chart. Discard superseded responses and errors. Keep signed-out FXML loading independent of a database.
- **Action:** Wire **Xem**, text filters, operators, numeric inputs, selected year, results and error labels. Validate dates and edited numbers before applying them. Use JavaFX `FilteredList` and `SortedList` with the table comparator, existing Vietnamese name collation and typed creation times. Enable S15 email sorting.
- **Action:** Reuse `MonthlyChart.fill`. Derive the current month and tooltip date from `Db.ZONE`, keep the vertical axis positive for an all-zero year and remove T12 sample constants once unused.
- **Verify:** Check the filters, sort order, counts, error messages and year switching against the DAO results. Change the year twice quickly and confirm that only the latest selection is displayed.

### Step 4 — Verify integration and document the observed behavior

- **Action:** Replace the fixed S16 count and sample chart expectations in `NavigationTest` with stable navigation checks. Test actual chart values and filter results in `StatsScreensTest` using the same session and JavaFX setup as `AdminScreensTest`. Run the full Maven build with a disposable PostgreSQL database.
- **Verify:** Require passing DAO, screen, FXML, navigation and regression tests, with no skipped database tests. Record the results below and in the work log. Write `admin-stats.md` from the feature template after implementation, including the S16 and S17 counting rules.

### Alternatives considered

- Database-side paging and dynamic sorting would require additional controls and queries. T12 has no paging requirement. The proposed approach loads the full report for the selected range and applies interactive filters locally. Revisit only if the target data volume makes this unsuitable.
- A single joined login/message query can multiply counts. Q05 already separates the two aggregates and preserves users with zero sends.

## 6. FILES TO CREATE / MODIFY

Paths below are relative to the repository root. Update this boundary and log an iteration before adding another file.

| Action | File path | Description |
|---|---|---|
| CREATE | `docs/frontend/ai/admin-stats/plan.md` | This plan and subsequent verification results. |
| MODIFY | `docs/ai/work-log.md` | Session entries and progress tracker. |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/dao/StatsDao.java` | Five read-only report queries. |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/model/NewUserRow.java` | Registration row. |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/model/FriendStatRow.java` | Direct and second-degree counts. |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/model/ActiveRow.java` | Login and sent-target counts. |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/NewUsersController.java` | Registration list and monthly chart. |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/FriendStatsController.java` | Friendship list and filters. |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/ActiveUsersController.java` | Activity list and monthly chart. |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/MonthlyChart.java` | Live dates and zero-value years. |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/controller/StatsTable.java` | Shared list loading, local filters, sorting and feedback for S15–S17. |
| MODIFY | `src/admin/src/main/resources/com/chatapp/admin/view/NewUsersView.fxml` | S15 inputs, email sort, year, counts and validation. |
| MODIFY | `src/admin/src/main/resources/com/chatapp/admin/view/FriendStatsView.fxml` | S16 filter bindings, counts and validation. |
| MODIFY | `src/admin/src/main/resources/com/chatapp/admin/view/ActiveUsersView.fxml` | S17 inputs, year, date range, counts and validation. |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/sample/SampleData.java` | Remove only obsolete S15–S17 data, types and helpers. |
| CREATE | `src/admin/src/test/java/com/chatapp/admin/StatsDaoTest.java` | Isolated PostgreSQL fixtures and query assertions. |
| CREATE | `src/admin/src/test/java/com/chatapp/admin/StatsScreensTest.java` | JavaFX checks backed by `TestDb`. |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/NavigationTest.java` | Keep navigation coverage independent of sample rows and dates. |
| CREATE | `docs/frontend/ai/admin-stats/admin-stats.md` | Feature description after implementation. |

## 7. DEPENDENCIES

### Libraries / frameworks

- Existing Java 21, JavaFX 21.0.6, JUnit Jupiter 5.11.4, HikariCP and PostgreSQL JDBC dependencies. PostgreSQL 17 for verification. No new Maven dependency.

### Depends on other features

- `admin-user-mgmt` (#23) supplies `AdminSession`, `Db`, `Async`, `TestDb`, `FxTestSupport` and the AdminApp DAO conventions. Reuse `Tables`, `DateFields` and `MonthlyChart`.
- [Admin criteria](../../../Final_Project_He_Thong_Chat_Chi_Tiet.md), [UC-42–46](../../../ai/requirements-analysis/use-case-specification.md) and [roadmap](../../../project_roadmap.md) define the reporting scope. The schema and test fixtures allow verification before M8/M9 and M11.

### Technical constraint check (Rule 8)

- [x] AdminApp reads PostgreSQL directly through the existing JDBC pool. No application socket change is required.
- [x] No WebSocket API or library is planned.

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Midnight or year boundaries shift with the machine timezone | HIGH | Use Vietnam-local bounds and test the last microsecond of one period and the first instant of the next. |
| Duplicate paths or joins inflate metrics | HIGH | Exercise triangles, multiple paths, repeated sends and multiple logins for the same user. |
| Old asynchronous results overwrite current filters | MEDIUM | Separate request counters for lists and charts, and apply the current filters when new rows arrive. |
| The current navigation test relies on sample values | MEDIUM | Retain screen navigation checks and move data assertions to a signed-in database-backed test. |
| An empty report resembles a failed query | MEDIUM | Show distinct empty and database error states. Keep a valid chart axis for twelve zeros. |

## 9. SUCCESS CRITERIA AND VERIFICATION

Verified on 15/12/2026 with JDK 21.0.11, Maven 3.9.9 and a disposable PostgreSQL 17.12 database initialized with `script/schema.sql` and `script/demo_data.sql`. Set the PowerShell variable `$config` to the absolute path of its temporary properties file. The equivalent wrapper commands below run from the repository root. See [the feature notes](./admin-stats.md) for the offline commands used.

```powershell
.\mvnw.cmd -B -pl src/admin -am "-Dchat.config=$config" test
.\mvnw.cmd -B "-Dchat.config=$config" clean verify
```

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | S15 lists only self-registrations inside both selected dates. | Insert self and internal accounts at the boundaries. Include the last microsecond of the end date and exclude the next midnight. | PASS |
| 2 | S15 shows twelve registration counts and a correct annual sum. | Compare two years with different data and a year with no registrations against the list query. | PASS |
| 3 | S16 counts unique second-degree friends. | For A–B, A–C, B–C, B–D and C–D expect A to have 2 direct and 1 second-degree friend. Expect 0 and 0 for an isolated account. | PASS |
| 4 | S17 includes only users with a login and counts distinct sent targets. | Three logins, repeated sends to one peer and one group yield 3, 1, 1. A signed-in recipient with no sends has zero targets. A sender without a login in range is absent. | PASS |
| 5 | S17 counts active people once per month. | Three logins by A in November and one in December contribute 1 to each month. AdminApp audit rows add zero. | PASS |
| 6 | Each list filters and sorts the full result. | In JavaFX, search by name, sort both ways by name and creation time, then search and sort by email on S15. For S16 and S17 use eligible rows with counts 4, 5 and 6. Initially only 6 appears. Verify equality returns 5, less than returns 4 and **Tất cả** restores all three within the current text and date filters. | PASS |
| 7 | Both charts respond to the prototype year buttons. | Verify the initial 2026 selection, click 2025 then 2026 and check all twelve values, title and S15 total against the database. Check hover text and rapid year changes. Use a separate fixture with no events in 2025 for the empty chart. | PASS |
| 8 | Invalid input, empty results and database errors are distinguishable. | Try missing/reversed dates, an invalid number, a search with zero matches and an unavailable test connection. Confirm no stale success label appears. | PASS |
| 9 | Existing admin navigation and the full build pass. | Run both commands above. Inspect Surefire counts for `StatsDaoTest`, `StatsScreensTest`, `FxmlLoadTest`, `NavigationTest` and the full reactor. Require zero failures, errors and skipped DB checks. | PASS |

The final build passed 266 tests (23 common, 150 user, 51 admin and 42 server) with zero failures, errors or skips. Admin coverage includes 5 StatsDaoTest, 5 StatsScreensTest, 20 FxmlLoadTest and 4 NavigationTest cases. The admin-only build with dependencies passed 74 tests. JavaFX snapshots at 1280×800 and 1100×700 confirmed the layout after adjusting the final column widths on S16 and S17. No admin test schema remained.

## 10. ITERATION LOG

## [ITERATION 1 - 15/12]

**Reason for change:** Minh requested that T12 follow the prototype during plan review.

**Old approach:** Start with all rows and use a spinner for the chart year.

**New approach:** Keep the existing `> 5` defaults, numeric inputs and year buttons. Replace sample data with live results.

**Impact:** Updated sections 2 and 4 and criteria 6–7. The planned files and query definitions stay the same.

## [ITERATION 2 - 15/12]

**Reason for change:** All three tables need the same asynchronous result handling, live filtering and row counts. Two of the screens also share editable count controls.

**Old approach:** Repeat the JavaFX table logic in each controller.

**New approach:** Keep the shared behavior in a package-private `StatsTable` and the report-specific columns and queries in their controllers.

**Impact:** Added one controller helper to section 6. The approved design and the nine acceptance checks stay the same.

## 11. FINAL RESULT

| Field | Value |
|---|---|
| Completion date | 15/12/2026 |
| Implementation commits | `fcdf345` queries and DAO tests, `a027e14` S16, `83e7beb` S15 and S17, `d61e94e` sample cleanup, `5906292` JavaFX tests. |
| Notes | All nine criteria passed. The implementation is on `feature/admin-stats`. |

[Feature description and verification details](./admin-stats.md)
