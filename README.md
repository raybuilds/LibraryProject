# Library Project

`Library Project` is a Java Swing desktop application for managing a small library system. It includes authentication, role-based access control, book management, file and SQLite persistence, audit logging, migration helpers, and automated tests.

This repository is designed to be easy to run locally on Windows with the included Maven Wrapper and command scripts.

## Highlights

- Java Swing desktop UI
- Role-based authentication with `ADMIN` and `STUDENT` users
- SQLite-backed storage by default
- Optional plain-text file storage mode
- Backup-aware file repository
- Audit logging for security-sensitive actions
- Password hash generation helper
- Migration tool for moving book data into SQLite
- JUnit 5 test coverage for core rules, security, and repositories

## Tech Stack

- Java 17
- Maven Wrapper
- Swing
- SQLite via `sqlite-jdbc`
- JUnit 5

## Project Layout

```text
src/main/java/com/library/model        Domain model
src/main/java/com/library/repository   Storage implementations
src/main/java/com/library/security     Authentication and session handling
src/main/java/com/library/service      Core business rules
src/main/java/com/library/tools        Utility command-line tools
src/main/java/com/library/ui           Swing user interface
src/main/java/com/library/util         Shared utilities such as audit logging
src/test/java                          Automated tests
scripts/                               Windows helper scripts
dist/                                  Packaged application output
```

## Features

### Authentication and Roles

- Users authenticate from `users.txt`
- Passwords are stored as `salt + hash`, not plaintext
- Roles control access to protected actions
- Session handling is separated from UI code

### Book Management

- Add and manage book records through the desktop interface
- Business rules live in the service layer instead of the UI
- Repository implementations handle persistence concerns

### Persistence Options

- Default mode uses SQLite in `library.db`
- Alternate mode uses `books.txt`
- File mode creates backups before writes
- Migration tooling helps move book data into SQLite

### Security and Auditing

- Authentication flow is covered by tests
- Audit logging records important security events
- Password generation tooling helps create properly formatted user entries

## Requirements

- Java 17 or newer
- Windows PowerShell or Command Prompt

## Quick Start

### Option 1: Double-click the app

Launch the default SQLite-backed app with:

```powershell
Run Library App.cmd
```

Launch the file-based version with:

```powershell
Run Library App (File Mode).cmd
```

### Option 2: Open the project from terminal

```powershell
open-project.cmd
open-project.cmd run
```

### Option 3: Build and run manually

Run tests:

```powershell
.\mvnw.cmd test
```

Build the project:

```powershell
.\mvnw.cmd clean package
```

Run the Swing application:

```powershell
scripts\run-app.cmd
scripts\run-app-file-mode.cmd
```

## Default Behavior

When you launch the project with the default scripts:

- the application starts with SQLite storage
- the database file is `library.db` in the project root
- the Swing entry point is `com.library.ui.LibraryUI`

The packaged executable inside `dist\LibraryApp\LibraryApp.exe` keeps its own local data inside the packaged app folder, so its books may differ from the project-root data files.

## Windows Helper Scripts

### Main launchers

```powershell
Run Library App.cmd
Run Library App (File Mode).cmd
scripts\run-app.cmd
scripts\run-app-file-mode.cmd
```

### Testing and packaging

```powershell
scripts\run-tests.cmd
scripts\package-app.cmd
```

### Utilities

```powershell
scripts\tool-password.cmd <password>
scripts\migrate-to-sqlite.cmd [dbFile]
```

## Storage Modes

### SQLite mode

SQLite mode is the default.

- database file: `library.db`
- enabled by the standard launch scripts
- good default choice for normal use

The launcher script effectively passes a JVM property similar to:

```powershell
-Dlibrary.sqlite.file=<project-root>\library.db
```

### File mode

File mode stores books in `books.txt`.

- useful for simple inspection and text-based backup workflows
- creates backup files before writes
- supports a versioned file format

To force file mode manually:

```powershell
java -Dlibrary.repo.type=file -cp target\classes com.library.ui.LibraryUI
```

The file mode script also points the app at the root-level `books.txt` file.

## Authentication Setup

Users are loaded from `users.txt`.

This repository includes `users.sample.txt` as a safe template. To create your local authentication file:

1. Copy `users.sample.txt` to `users.txt`.
2. Generate salts and password hashes using the helper tool.
3. Replace the placeholder values in `users.txt`.

Expected format:

```text
username<TAB>role<TAB>salt_base64<TAB>password_hash_base64
```

Example shape:

```text
admin    ADMIN    <base64 salt>    <base64 hash>
student1 STUDENT  <base64 salt>    <base64 hash>
```

`users.txt` is intentionally ignored by Git so local credentials do not get published again.

## Books Data Format

In file mode, books are stored in `books.txt`.

Current file format includes this header:

```text
#LIBRARY_BOOKS_V1
```

Backup files use this naming pattern:

```text
books.txt.bak-YYYYMMDD-HHMMSS
```

## Tools

### Generate password data for `users.txt`

Compile classes and generate a password record:

```powershell
.\mvnw.cmd -DskipTests compile
java -cp target\classes com.library.tools.UserPasswordTool <password>
```

Or use the convenience script:

```powershell
scripts\tool-password.cmd <password>
```

### Migrate books into SQLite

Run the migration helper:

```powershell
scripts\migrate-to-sqlite.cmd
scripts\migrate-to-sqlite.cmd my-library.db
```

Equivalent manual form:

```powershell
.\mvnw.cmd -DskipTests org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.library.tools.BookMigrationTool -Dexec.args="books.txt sqlite:library.db"
```

### Migrate from one file to another

```powershell
java -cp target\classes com.library.tools.BookMigrationTool legacy-books.txt books.txt
```

## Running Tests

Run the full test suite with:

```powershell
.\mvnw.cmd test
```

Current test coverage includes:

- `LibraryCoreRulesTest` for service-layer rules and authorization behavior
- `AuthServiceTest` for authentication and lockout behavior
- `RepositoryIntegrationTest` for file repository behavior and backup handling
- `SecurityAuditIntegrationTest` for auth, session, and audit scenarios
- `SqliteRepositoryIntegrationTest` for SQLite repository configuration and persistence behavior

## Packaging

To build the native Windows app image:

```powershell
scripts\package-app.cmd
```

Generated executable:

```text
dist\LibraryApp\LibraryApp.exe
```

## Maven Coordinates

- Group ID: `com.library`
- Artifact ID: `library-project`
- Version: `1.0.0`

## Notes for Contributors

- `users.txt`, `library.db`, `audit.log`, and backup/runtime files are intentionally ignored
- use `users.sample.txt` as the starting point for local auth setup
- prefer running tests before pushing changes
- the repository currently targets a Windows-first workflow because of the included `.cmd` launchers
