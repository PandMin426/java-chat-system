# PLAN — release-build

| Field | Value |
|---|---|
| Feature name | `release-build` |
| Created | 17/12/2026 |
| Owner(s) | Trang |
| Status | `DONE` |
| Plan approved by user | YES (18/12/2026) |

---

## 1. SUMMARY

Tracking job **T17** (absorbs T7): package `user.jar` and `admin.jar` as runnable fat jars that start on another Windows machine after editing only `config.properties`, write the user guide (Hướng dẫn sử dụng, HDSD) with the start order DB → `server.jar` → AdminApp/UserApp, and write the demo video script that walks the self-evaluation Excel rows in order (admin 1 → 9, user 1 → 12) so the grader can tick each row. The video itself (C10) and `server.jar` + system design report (M13, Minh) are not part of this feature.

---

## 2. INPUT / OUTPUT

### Input
- Modules `src/user` and `src/admin` on `main` (`b6ba664`, after #29–#36); `AppConfig` already reads `config.properties` from `-Dchat.config`, then the jar's folder, then the working directory.
- Sheet "Tu danh gia" of `docs/Bao cao tu danh gia 2025.xlsx` (57 graded rows) and the row → job map in `docs/tracking.md` §1.5.
- Demo accounts from M11 (PR #36, `script/demo_data.sql`: `demo_admin`, `demo_an`, `demo_binh`, `demo_chi`, …).

### Output / Expected result
- `mvnw.cmd -DskipTests package` produces `src/user/target/user.jar` and `src/admin/target/admin.jar`; `java -jar user.jar` / `java -jar admin.jar` opens S01 / S10 with no `--module-path` flags.
- `script/build_release.bat` builds all modules and copies `user.jar`, `admin.jar`, `server.jar` and `config.example.properties` into `release/`.
- `docs/ai/release-build/huong-dan-su-dung.md`: requirements, setup, start order, per-screen usage with image slots.
- `docs/ai/release-build/kich-ban-video.md`: numbered shots, one block per Excel row, with which account/machine does what and what the viewer must see.

---

## 3. SCOPE

### In scope
- `UserLauncher` / `AdminLauncher`: plain `main` classes that call `UserApp.main` / `AdminApp.main` (a shaded jar whose main class extends `Application` fails with "JavaFX runtime components are missing").
- `maven-shade-plugin` in `src/user/pom.xml` and `src/admin/pom.xml` (`finalName` `user` / `admin`, manifest main class = launcher, `ServicesResourceTransformer` for Ikonli and the JDBC driver, drop signature files).
- One `.bat` (`script/build_release.bat`) for building + copying into `release/`; `.gitignore` keeps built jars and the real `config.properties` out of Git.
- HDSD and video script in Vietnamese (report language), Markdown in the feature folder.

### Out of scope
- Installer, `jpackage`, bundled JRE, any script other than the one `.bat` (tracking T17 "Không làm").
- Changing `src/server/pom.xml` or verifying `server.jar` on another machine (M13, Minh). The `.bat` only copies the jar Spring Boot already builds.
- Taking the final screenshots on demo data (T16) and recording/uploading the video (C10).
- Cross-platform jars (macOS/Linux JavaFX natives): the class machine is Windows.

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | QUESTION | Where should HDSD + video script live? Proposed: Markdown in `docs/ai/release-build/` so Minh can review it in the PR; copied into `BaoCao_V2` during C10. Alternative: a Claude Doc (like the Seminar chapters) with a `.txt` link in the repo. | CLOSED 18/12: Markdown in `docs/ai/release-build/` |
| 2 | QUESTION | HDSD images: T16 has not retaken screenshots on demo data; `docs/frontend/screens/` still holds V1 mock-data images. Proposed: HDSD links the existing file names (`S01-dang-nhap.png`, …) so T16 only overwrites the PNGs and the guide updates itself. | CLOSED 18/12: link the existing PNG names |
| 3 | ASSUMPTION | The video is recorded after PRs #29–#36 are merged, so the script describes the full feature set (groups, T8, M7/T9, T11, T19). Rows whose PR is still open on recording day are marked in the script so they can be shot last or skipped. | CONFIRMED 18/12: #29–#36 all merged into `main` |
| 4 | ASSUMPTION | Group chat follows Minh's #29/#30 (client-generated group key, group stays PENDING until a member opens S05): the script opens S05 on one machine after every group create / add / remove member (tracking §3 note 3). | UNCONFIRMED |
| 5 | ASSUMPTION | Target machines have JDK/JRE 21+ on `PATH` (pom compiles with `release 21`). HDSD states this as a requirement. | UNCONFIRMED |

---

## 5. APPROACH

### Step 1: Launchers + shade config
- **Action:** add `UserLauncher`, `AdminLauncher`; add shade plugin version to root `pluginManagement`, configure it in the user/admin poms; keep the `javafx-maven-plugin` `mainClass` as is (still used for `javafx:run`).
- **Verify:** `mvnw.cmd -DskipTests package` succeeds; `jar tf` shows the launcher class, `javafx/` classes, `com/sun/glass/` Windows natives and `META-INF/services/org.kordamp.ikonli.IkonHandler` in each jar.

### Step 2: `build_release.bat` + `.gitignore`
- **Action:** the `.bat` runs `mvnw.cmd -DskipTests package` from the repo root, stops on error, copies the 3 jars (server jar renamed to `server.jar`) and `config.example.properties` into `release/`; `.gitignore` gets `/release/*.jar` and `/release/config.properties`.
- **Verify:** run the `.bat` on a clean `target/`; `release/` holds exactly the 4 files; `git status` shows no jar.

### Step 3: Run from a foreign folder (simulated "other machine")
- **Action:** copy `release/` to a folder outside the repo, write a `config.properties` there pointing at the local DB/server, start `server.jar`, `admin.jar`, two `user.jar` from that folder (double-click equivalent: `java -jar`, working dir elsewhere).
- **Verify:** each app reads the config next to the jar (changing `chat.port` there changes the target); UserApp logs in as two demo users and exchanges a 1-1 message; AdminApp logs in and S11 lists users.

### Step 4: HDSD
- **Action:** write `huong-dan-su-dung.md`: requirements, create DB from `create_db.sql`, fill `config.properties` (each key explained, secrets blank), start order, then one section per screen (S01–S09, S10–S17, dialogs) with image slot + steps.
- **Verify:** every screen in `docs/frontend/screens/` appears once; every command in the guide was actually run in Step 3.

### Step 5: Video script
- **Action:** write `kich-ban-video.md`: setup shot, then blocks in Excel order (admin 1.1 → 9, user 1 → 12.7), each with row number, account, machine (A/B/C), action, what must be visible; includes the S05 open step after group changes and data prerequisites from M11.
- **Verify:** a check script lists the 57 graded Excel rows and confirms each row number appears as a block heading in the script.

### Alternatives considered
- `jpackage` / installer with bundled runtime: heavier, out of scope per tracking.
- Thin jar + `--module-path` to a JavaFX SDK: needs extra setup on the grader's machine; rejected.
- Spring Boot repackage for user/admin (like the server): nested-jar class loading does not play well with JavaFX native loading; shade is the usual choice.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| CREATE | `src/user/src/main/java/com/chatapp/user/UserLauncher.java` | `main` → `UserApp.main(args)` |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/AdminLauncher.java` | `main` → `AdminApp.main(args)` |
| MODIFY | `pom.xml` | `maven-shade-plugin` version in `pluginManagement` |
| MODIFY | `src/user/pom.xml` | shade execution, `finalName` `user` |
| MODIFY | `src/admin/pom.xml` | shade execution, `finalName` `admin` |
| CREATE | `script/build_release.bat` | build + copy 3 jars and example config into `release/` |
| MODIFY | `.gitignore` | ignore `release/*.jar`, `release/config.properties` |
| CREATE | `docs/ai/release-build/huong-dan-su-dung.md` | user guide (Vietnamese) |
| CREATE | `docs/ai/release-build/kich-ban-video.md` | video script by Excel row (Vietnamese) |
| CREATE | `docs/ai/release-build/release-build.md` | Feature description document (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |
| MODIFY | `README.md` | short "Chạy bản release" pointer to the `.bat` and the HDSD |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- `org.apache.maven.plugins:maven-shade-plugin 3.6.2` (already in the local Maven cache) — builds the fat jars.

### Depends on other features
- M11 `demo-data` (PR #36) — accounts and data the HDSD/video use. The jars themselves do not depend on it.
- PRs #29–#35 — screens the guide/script describe; the build works on `main` without them, and they only add classes to the same modules.
- M13 (Minh) — owns `server.jar`; this feature only copies it.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (no networking code is added).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Shaded jar misses Ikonli/JDBC service files → icons or DB driver missing at runtime | MEDIUM | `ServicesResourceTransformer`; Step 3 opens screens with icons and AdminApp hits the DB |
| Open PRs merge after the release build → jars outdated | MEDIUM | `.bat` is rerun in C11 right before zipping; HDSD says so |
| Pom edits conflict with open PRs | LOW | Only user/admin `<build>` blocks and root `pluginManagement` change; no open PR touches them (checked in Step 1 with `git diff main...origin/<branch> -- '*pom.xml'`) |
| Screenshots not ready (T16) | LOW | Image slots by file name; text is complete without them |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | `user.jar` and `admin.jar` build and contain launcher, JavaFX Windows natives, Ikonli service file | `mvnw.cmd -DskipTests package`, `jar tf` + grep | PASS 18/12 |
| 2 | Jars start from a folder outside the repo using the `config.properties` next to them | Step 3; change `chat.port` beside the jar and see the connection target change | PASS 18/12 (port 9417 beside the jar: server listens on it, clients report that file and port) |
| 3 | Two UserApps exchange a 1-1 message and AdminApp lists users, all started from the release folder | Step 3 manual run against local PostgreSQL + `server.jar` | PASS 18/12 (S01/S10 windows opened from the jars; message exchange and S11 query ran through the jar classes with scratchpad clients, windows not clicked through) |
| 4 | `build_release.bat` fills `release/` with exactly 3 jars + example config; no jar is tracked by Git | run `.bat`, `ls release`, `git status` | PASS 18/12 |
| 5 | Existing tests still pass | `mvnw.cmd clean verify` | PASS 18/12: 333 tests, 0 failures/errors/skips |
| 6 | Video script covers all 57 graded Excel rows in order | check script against the Excel sheet | PASS 18/12: 55 graded rows (see iteration 1), same order |
| 7 | HDSD covers every screen image in `docs/frontend/screens/` and the DB → server → admin/user order | grep image names; read-through | PASS 18/12: 29/29 PNG named, 28 links resolve |

---

## 10. ITERATION LOG

## [ITERATION 1 - 18/12]
**Reason for change:** findings while running Steps 2 and 5. The first `.bat` run failed because `cmd` (with `NoDefaultCurrentDirectoryInExePath` set) does not look in the current folder; the copied `config.example.properties` showed up as untracked in `release/`; the sheet has 55 graded rows (admin 25, user 30), not 57; `SpamDao.page` filters spam reports only by reported username while Excel admin 4.2 also asks for email.
**Old approach:** `.bat` calls `mvnw.cmd`; `.gitignore` adds `/release/*.jar` and `/release/config.properties`; criterion 6 checks 57 rows.
**New approach:** `.bat` calls `.\mvnw.cmd`; `.gitignore` adds `/release/*` + `!/release/.gitkeep`; criterion 6 checks the 55 rows read from the sheet; the S14 email gap is flagged in `kich-ban-video.md` and `release-build.md`, not fixed here (T11 scope).
**Impact:** no file added or removed; criterion 6 count changed from 57 to 55.

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 18/12/2026 |
| Commit message to use | `feat(release-build): package user/admin jars, user guide and video script` |
| Notes | Split into focused commits on `feature/release-build`; PR to `main` |

---
*Feature description: [release-build.md](./release-build.md)*
