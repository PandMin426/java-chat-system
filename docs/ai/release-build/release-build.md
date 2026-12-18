# FEATURE — release-build

| Field | Value |
|---|---|
| Feature name | `release-build` |
| Created | 18/12/2026 |
| Last updated | 18/12/2026 |
| Owner(s) | Trang |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Tracking job T17 (absorbs T7). `user.jar` and `admin.jar` are now runnable fat jars that start with `java -jar` on Windows without a JavaFX SDK or `--module-path`. `script/build_release.bat` fills `release/` with the three jars and the example config. The feature folder also holds the Vietnamese user guide (HDSD) and the demo video script ordered by the self-evaluation Excel rows.

---

## 2. PURPOSE / USE CASE

- **Actor:** grader, team members recording the video and packing the submission (C10, C11).
- **Trigger:** run `script\build_release.bat`, then follow `huong-dan-su-dung.md` or `kich-ban-video.md`.
- **Goal:** start DB → `server.jar` → AdminApp/UserApp on another machine by editing only `config.properties`, and show every graded Excel row in order on video.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/user/src/main/java/com/chatapp/user/UserLauncher.java` | Plain `main` that calls `UserApp.main`; manifest main class of `user.jar` (a main class extending `Application` fails with "JavaFX runtime components are missing" on the class path) |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/AdminLauncher.java` | Same for `AdminApp` / `admin.jar` |
| MODIFIED | `pom.xml` | `maven-shade-plugin` 3.6.2 in `pluginManagement` |
| MODIFIED | `src/user/pom.xml` | `finalName` `user`; shade execution at `package` with `ServicesResourceTransformer`, `ManifestResourceTransformer` (main class `UserLauncher`), excludes `module-info.class` and signature files |
| MODIFIED | `src/admin/pom.xml` | Same for `admin` / `AdminLauncher` (also merges `META-INF/services/java.sql.Driver`) |
| CREATED | `script/build_release.bat` | `.\mvnw.cmd -DskipTests package`, stops on error, copies `user.jar`, `admin.jar`, `server-1.0.0-SNAPSHOT.jar` → `server.jar`, `config.example.properties` into `release/` |
| MODIFIED | `.gitignore` | `/release/*` with `!/release/.gitkeep`: built jars and any config in `release/` stay out of Git |
| MODIFIED | `README.md` | Section "Chạy bản release" pointing to the `.bat`, HDSD and video script |
| CREATED | `docs/ai/release-build/huong-dan-su-dung.md` | User guide: requirements, DB, `config.properties` keys, start order, every screen with its image from `docs/frontend/screens/`, troubleshooting |
| CREATED | `docs/ai/release-build/kich-ban-video.md` | Video script: machine/account setup, one block per graded Excel row (admin 1.1 → 9, user 1 → 12.7, 55 rows), S05 re-open after every group change, SQL for 12.7 |
| CREATED | `docs/ai/release-build/release-build.md` | This document |
| MODIFIED | `docs/ai/release-build/plan.md` | Approval, closed questions, iteration 1, results |
| MODIFIED | `docs/ai/work-log.md` | Log entries and tracker row |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - no database changes. The guide and script use `script/create_db.sql` from M11 as is.

### Socket messages
N/A - no network communication added.

---

## 5. HOW TO RUN / TEST

### Prerequisites
- JDK 21+ on `PATH` (verified with Temurin 25.0.4.1), PostgreSQL 17 local.

### How to run
```bat
script\build_release.bat
cd release
copy config.example.properties config.properties   & rem then fill db.*, admin.token, smtp.*, llm.*
java -jar server.jar
java -jar admin.jar
java -jar user.jar
```

### How to test
Run on 18/12/2026 against `origin/main` `b6ba664` + this branch.

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `.\mvnw.cmd -o -DskipTests package`; `unzip -l` / manifest of both jars | Main class = launcher; `glass.dll`, `prism_d3d.dll`, `META-INF/services/org.kordamp.ikonli.IkonHandler` (Feather handler listed) in both; `java.sql.Driver` service in `admin.jar` | PASS |
| 2 | Copy `release/` to a scratch folder outside the repo, `config.properties` there with DB `chat_t17` (loaded from `create_db.sql`) and `chat.port=9417`; start each jar from another working directory | `server.jar` logs "listening on port 9417"; client classes inside `user.jar` report `AppConfig.source()` = the file next to the jar, port 9417 | PASS |
| 3 | Same folder: `java -jar user.jar`, `java -jar admin.jar` (window captured); two clients on the `user.jar` class path (`demo_an` ↔ `demo_binh`) and `AdminAuthDao` + `UserDao.page` on the `admin.jar` class path | S01 and S10 open, no `--module-path`; An's message pushed to Bình and the reply pushed back; `demo_admin` login true, S11 page total 12 | PASS (the windows were not clicked through; message exchange and admin queries ran through the jar classes with throwaway scratchpad clients) |
| 4 | Delete `src/*/target`, run `wt\release-build\script\build_release.bat` from the parent folder; `git status --ignored release` | `release/` has `user.jar`, `admin.jar`, `server.jar`, `config.example.properties`; all ignored, only `.gitkeep` tracked | PASS |
| 5 | `schema.sql` on empty `chat_t17_test`, `.\mvnw.cmd -o -B -Dchat.config=<test config, port 9418> clean verify` | All modules green | PASS: 333 tests (common 24, user 185, admin 67, server 57), 0 failures/errors/skips |
| 6 | Script reads the 55 graded rows from sheet "Tu danh gia" and compares with the `### Admin x` / `### User x` headings | Same 55 rows, same order | PASS |
| 7 | Script lists the 29 PNGs in `docs/frontend/screens/` and checks the guide; checks the start order | Every PNG named in the guide (28 linked, D06 named as out of scope), no broken link, order PostgreSQL → server → AdminApp → UserApp | PASS |

---

## 6. TECHNICAL NOTES

- Shade instead of Spring Boot repackage for the JavaFX apps: nested-jar loading does not suit JavaFX natives. The JavaFX `win` classifier jars come from the existing dependencies, so the jars run on Windows only.
- `AppConfig` already looks for `config.properties` next to the running jar, so no code change was needed for "edit only `config.properties`".
- `build_release.bat` calls `.\mvnw.cmd` explicitly: with `NoDefaultCurrentDirectoryInExePath` set, `cmd` does not search the current folder.
- `javafx-maven-plugin` keeps `UserApp` / `AdminApp` as main class, so `javafx:run` is unchanged.
- Networking: no networking code added; the apps keep plain `java.net.Socket` / `ServerSocket`.

### Changes from the original plan
Iteration 1 (18/12): explicit `.\mvnw.cmd` in the `.bat`; `.gitignore` ignores everything in `release/` except `.gitkeep`; graded Excel rows are 55, not 57; S14 email filter gap recorded in the video script.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `server.jar` on another machine is M13 (Minh); here it was only started from the scratch release folder on the same machine.
- Screens in the guide still show the V1 images until T16 overwrites the PNGs with demo-data screenshots.
- Excel admin 4.2 asks for filtering spam reports by email; S14 (`SpamDao.page`) filtered only by reported username. Fixed outside this feature in PR #38 (T11, `feature/admin-spam-email`); the video script now films the email search and needs #38 merged.
- Jars contain Windows JavaFX natives only (no macOS/Linux).
- `D06-chuyen-quyen-admin.png` is mentioned but not linked: transferring group admin is out of scope.
