# FEATURE — admin-stats

| Field | Value |
|---|---|
| Feature name | `admin-stats` (T12, Admin 5–9) |
| Created | 15/12/2026 |
| Last updated | 15/12/2026 |
| Owner(s) | Minh |
| Related plan | [plan.md](./plan.md) |

## 1. DESCRIPTION

AdminApp now reads registration, friendship and activity statistics from PostgreSQL. The registration and activity screens have separate list and chart queries, so changing a list filter leaves the annual chart intact.

## 2. PURPOSE / USE CASE

Sign in as an administrator and select a report under **Thống kê**.

- **S15 — Đăng ký mới.** Select a year to see monthly registrations and the annual total. On the list tab, select both dates, click **Xem** and search by username, name or email. Click the name, email or creation header to sort.
- **S16 — Số lượng bạn bè.** Search by username or name and compare the number of direct friends with the entered threshold. A person reached through several mutual friends counts once in the second column of counts. The account itself and its direct friends are excluded from that column.
- **S17 — Người dùng hoạt động.** Choose the period and click **Xem**. **Lượt mở ứng dụng** counts successful UserApp logins. The two message columns count distinct people and groups the user sent messages to during that period. The annual chart counts each user once per month in which they logged in.

S16 and S17 sort by name or creation time. Both start at `> 5`. Choose **Tất cả** to remove the numeric condition while keeping the search and date settings.

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `docs/frontend/ai/admin-stats/plan.md` | Records the decisions, test criteria and final results. |
| MODIFIED | `docs/ai/work-log.md` | Tracks implementation, layout fixes and build results. |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/dao/StatsDao.java` | Queries two monthly series and three table results with JDBC parameters. |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/model/NewUserRow.java` | Stores registration identity, email and creation time. |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/model/FriendStatRow.java` | Carries a creation timestamp and two friendship counts. |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/model/ActiveRow.java` | Carries opens, private recipients and group targets. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/NewUsersController.java` | Wires date and email filtering, column sorting and the annual registration sum. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/FriendStatsController.java` | Uses the direct count for comparisons and displays both friendship metrics. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/ActiveUsersController.java` | Filters by login count and reads monthly active user totals. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/MonthlyChart.java` | Handles asynchronous year changes, tooltips and empty series. |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/controller/StatsTable.java` | Keeps row counts, filter predicates, sorted rows and query feedback in sync. |
| MODIFIED | `src/admin/src/main/resources/com/chatapp/admin/view/NewUsersView.fxml` | Connects list and chart controls to S15. |
| MODIFIED | `src/admin/src/main/resources/com/chatapp/admin/view/FriendStatsView.fxml` | Binds numeric controls and reserves space for the second-degree heading. |
| MODIFIED | `src/admin/src/main/resources/com/chatapp/admin/view/ActiveUsersView.fxml` | Binds range, operator and year controls and sizes the group column. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/sample/SampleData.java` | Keeps the S14 fixtures and removes obsolete statistics. |
| CREATED | `src/admin/src/test/java/com/chatapp/admin/StatsDaoTest.java` | Exercises all five reads on a temporary schema. |
| CREATED | `src/admin/src/test/java/com/chatapp/admin/StatsScreensTest.java` | Drives JavaFX controls using a signed-in admin and checks chart data and error handling. |
| MODIFIED | `src/admin/src/test/java/com/chatapp/admin/NavigationTest.java` | Checks screen transitions and year selection without a database. |
| CREATED | `docs/frontend/ai/admin-stats/admin-stats.md` | Documents usage, counting rules, limitations and test results. |

## 4. DATA AND PROTOCOL

### Database changes

No schema or seed changes. `StatsDao` reads `users`, `friendships`, `login_history`, `messages` and `conversations` through the existing JDBC pool.

- S15 selects historical `SELF_REGISTERED` rows, including retained accounts. Internal registrations do not contribute.
- S16 treats each stored friendship as bidirectional. Its left joins keep accounts with no edges, including retained identities.
- S17 aggregates logins and message targets separately. Only users with a login appear. Incoming messages, group membership alone and admin audit events do not increase the counts. The queries use message metadata only.

### Socket messages

None. The reports use JDBC directly. They add no ChatServer command or WebSocket dependency.

## 5. HOW TO RUN / TEST

### Prerequisites

Java 21, a JavaFX-capable desktop, Maven 3.9.9 and a disposable PostgreSQL database with permission to create schemas. Verification used PostgreSQL 17.12 initialized with `script/schema.sql` and `script/demo_data.sql`. The test configuration must include the database connection and an available server port.

### How to run

Launch `com.chatapp.admin.AdminApp` with the test configuration in `-Dchat.config` to inspect the reports interactively. Automated verification loaded the FXML in the JavaFX toolkit with a signed-in test session. From the repository root, the following commands used the cached Maven executable in `$mvn` and the temporary directory containing `chat.properties` in `$tmp`. Offline mode requires the Maven artifacts to be cached.

```powershell
$env:MAVEN_OPTS = '-XX:TieredStopAtLevel=1'
& $mvn -B -o '-DargLine=-XX:TieredStopAtLevel=1' "-Dchat.config=$tmp/chat.properties" "-Dmaven.repo.local=$HOME/.m2/repository" -pl src/admin -am test
& $mvn -B -o '-DargLine=-XX:TieredStopAtLevel=1' "-Dchat.config=$tmp/chat.properties" "-Dmaven.repo.local=$HOME/.m2/repository" clean verify
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | Query 31 December 2025 and 1 January 2026 separately. | Two eligible demo registrations on the first day and one on the next. | PASS |
| 2 | Compare the yearly list and the monthly query. | Five registrations in 2026, two in December 2025 and none in 2024. | PASS |
| 3 | Query a triangle with two paths to the same fourth person and an isolated user. | Direct and second-degree counts are 2 and 1 for the first user, 0 and 0 for the isolated user. | PASS |
| 4 | Send twice to one peer and one group, then query November. | An has 3 opens, 1 peer and 1 group. Bình has 1 open and zero sent targets. Chi has no login and is absent. | PASS |
| 5 | Group November and December logins by month. | Two distinct users in November and one in December. | PASS |
| 6 | Search, sort both ways, switch comparisons and adjust the spinner on rows with counts 4, 5 and 6. | Each comparison at 5 returns one corresponding row. **Tất cả** restores all three. Sorting uses the time within the day. | PASS |
| 7 | Inspect 12 chart values and tooltips, switch rapidly between years and load an empty year. | The latest year wins. S15 totals 7 in 2026 and 0 in 2025 in the screen fixture. Both empty charts retain a positive axis. | PASS |
| 8 | Submit missing and reversed dates, type an invalid threshold, search for no matches and connect to a closed port. | Invalid input and connection errors clear stale counts. A valid empty result shows zero. | PASS |
| 9 | Run the admin tests and the full reactor. | 74 tests in common plus admin and 266 across the full build, no failures, errors or skips. | PASS |

The admin suite included 5 DAO tests and 5 screen tests specific to T12, 20 FXML load checks and 4 navigation tests. Offscreen JavaFX snapshots covered all three tables and both charts at 1280×800 and 1100×700.

## 6. TECHNICAL NOTES

- The initial list period runs from the first of the current month through today in Vietnam. Queries use local midnight at the start and an exclusive upper bound at midnight after the last selected day.
- `Async.run` executes JDBC calls off the JavaFX thread. The table and chart each track their latest request and ignore outdated callbacks. Signed-out views perform no report queries.
- Search ignores case and preserves accents. JavaFX applies the table comparator to the filtered rows. Full timestamps determine creation order even where only dates are displayed.

### Changes from the original plan

The approved revision retained the prototype thresholds and year buttons. The implementation shares a package-private `StatsTable` across the three controllers. Minimum widths keep the last two report headings readable in a narrow window.

## 7. KNOWN ISSUES / LIMITATIONS

- The chart controls offer 2025 and 2026, with 2026 selected initially. Date ranges on the lists are independent of these buttons.
- A small database can return no matches at the default threshold. Set **Tất cả** to see users with five or fewer friends or logins.
- Reports load all matching rows before interactive filtering. The build checked functional behavior on small fixtures. Large-volume performance was outside T12.
