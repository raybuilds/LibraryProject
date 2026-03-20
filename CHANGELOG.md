# Changelog

## 1.0.0 - 2026-02-20

### Added
- Swing UI with login, role-based actions, table view, search, dashboard, and logout.
- `ADMIN` / `STUDENT` authentication backed by `users.txt`.
- PBKDF2 password verification and password generation tool (`UserPasswordTool`).
- Session-based backend authorization checks.
- Account lockout after repeated failed logins.
- Audit logging for auth and book actions.
- File persistence hardening:
  - UTF-8 read/write
  - atomic save
  - versioned books format (`#LIBRARY_BOOKS_V1`)
  - automatic backup creation and pruning
- Migration tool (`BookMigrationTool`) for file upgrades and format conversions.
- SQLite repository support and migration to/from SQLite.
- Maven Wrapper setup and full automated test suite.
- One-click launch scripts and desktop shortcut workflow.

### Changed
- Project moved to package-based structure under `src/main/java/com/library/...`.
- UI now uses service/repository architecture instead of direct storage coupling.
- Default storage switched to SQLite (`library.db`) with file mode still available.
- Added keyboard shortcuts, confirmation dialogs, and focus improvements in UI.

### Testing
- Unit tests:
  - core service rules
  - auth and lockout
- Integration tests:
  - repository file behavior
  - security/audit end-to-end
  - SQLite repository behavior

