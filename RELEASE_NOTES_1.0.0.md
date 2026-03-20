# Library Project - Release Notes 1.0.0

## Overview
This release finalizes the project into a structured, test-backed Java desktop system with authentication, role-based control, hardened persistence, and SQLite support.

## Highlights
- Role-based authentication (`ADMIN` / `STUDENT`) with hashed passwords.
- Session-aware backend authorization (not UI-only checks).
- Login lockout protection and audit logging.
- Clean architecture: UI -> Service -> Repository.
- Versioned file persistence with backups and migration tooling.
- SQLite repository support with migration from/to file storage.
- Maven Wrapper + automated tests for core and integration flows.
- One-click project/app launch scripts.

## Launch
- Open project: `open-project.cmd`
- Open + run app: `open-project.cmd run`
- Run app directly: `scripts\\run-app.cmd`

## Data/Storage
- Default repository: SQLite (`library.db`)
- File mode available:
  - `java -Dlibrary.repo.type=file -cp target\\classes com.library.ui.LibraryUI`
- Users file: `users.txt`
- Legacy/new file migration:
  - `java -cp target\\classes com.library.tools.BookMigrationTool books.txt`
  - `java -cp target\\classes com.library.tools.BookMigrationTool books.txt sqlite:library.db`

## Testing
- Run all tests:
  - `scripts\\run-tests.cmd`
  - or `mvnw.cmd test`

## Notes
- You may see runtime warnings from Java/SQLite (`Unsafe` / SLF4J binder); they do not block app behavior.

