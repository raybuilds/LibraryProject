# Library Project

Java Swing library management system with:
- role-based authentication (`ADMIN` / `STUDENT`)
- file persistence with versioned book format
- SQLite persistence (default storage)
- backup creation before writes
- audit logging
- Maven Wrapper + JUnit tests

## Requirements

- Java 17+
- Windows PowerShell (commands below are Windows-style)

## Quick Start

0. Launch the app by double-clicking:
```powershell
Run Library App.cmd
```

This uses the SQLite database at `library.db` in the project root.

If you want to open the plain text store in `books.txt` instead, use:
```powershell
Run Library App (File Mode).cmd
```

The packaged executable in `dist\LibraryApp\LibraryApp.exe` keeps its own data files inside `dist\LibraryApp`, so it can show different books from the project-root launchers.

1. Open project in one step (and optionally run app):
```powershell
open-project.cmd
open-project.cmd run
```

2. Run tests:
```powershell
.\mvnw.cmd test
```

3. Build:
```powershell
.\mvnw.cmd clean package
```

4. Run the Swing app:
```powershell
Run Library App.cmd
Run Library App (File Mode).cmd
scripts\run-app.cmd
```

### Script Shortcuts (Windows)

```powershell
scripts\run-tests.cmd
scripts\run-app.cmd
scripts\run-app-file-mode.cmd
scripts\package-app.cmd
scripts\tool-password.cmd <password>
scripts\migrate-to-sqlite.cmd [dbFile]
```

## Storage Mode

- Default storage is SQLite (`library.db`).
- To force file mode (`books.txt` + backups), run with:
```powershell
java -Dlibrary.repo.type=file -cp target\classes com.library.ui.LibraryUI
```

## Authentication Data

- Users are loaded from `users.txt`.
- A safe template is included as `users.sample.txt`.
- For local setup, copy `users.sample.txt` to `users.txt` and replace the placeholder values.
- Format:
```text
username<TAB>role<TAB>salt_base64<TAB>password_hash_base64
```

## Books Data

- Books are stored in `books.txt`.
- Current format includes header:
```text
#LIBRARY_BOOKS_V1
```
- Backups are created as:
```text
books.txt.bak-YYYYMMDD-HHMMSS
```

## Tools

1. Generate password hash/salt for `users.txt`:
```powershell
.\mvnw.cmd -DskipTests compile
java -cp target\classes com.library.tools.UserPasswordTool <password>
scripts\tool-password.cmd <password>
```

2. Migrate books file to V1 format:
```powershell
.\mvnw.cmd -DskipTests compile
java -cp target\classes com.library.tools.BookMigrationTool books.txt
scripts\migrate-to-sqlite.cmd
```

3. Migrate from one file to another:
```powershell
java -cp target\classes com.library.tools.BookMigrationTool legacy-books.txt books.txt
```

## Test Suites

- `LibraryCoreRulesTest` (core service/authorization rules)
- `AuthServiceTest` (auth + lockout basics)
- `RepositoryIntegrationTest` (file format/backups/malformed handling)
- `SecurityAuditIntegrationTest` (auth/session/audit end-to-end)
- `SqliteRepositoryIntegrationTest` (sqlite repository + config behavior)

## Native App (Optional)

- Build native Windows app image:
```powershell
scripts\package-app.cmd
```
- Generated executable:
```text
dist\LibraryApp\LibraryApp.exe
```
