# Issue Tracker

A small bug/issue tracker: report an issue, assign it, move it through a simple status
lifecycle, and leave comments on it — the day-to-day workflow behind "Issue Resolution" and
"Application Maintenance" on a real engineering team, built as a real system instead of a
CRUD exercise with the labels swapped.

## The one business rule

An issue can't move to `IN_PROGRESS` until someone is assigned to it — nobody's "working on"
an unassigned ticket. That's enforced in `IssueService.startProgress()`, which throws
`IllegalStateException` if you try to skip it. Everything else in the lifecycle
(`OPEN → IN_PROGRESS → RESOLVED → CLOSED`, with `RESOLVED`/`CLOSED` both able to reopen back to
`OPEN`) is a plain status change.

## Architecture

- `model/` — `Issue`, `Comment`, plus `Identifiable` + `AbstractEntity` for shared
  id/equals/hashCode.
- `dao/` + `dao/impl/` — a generic `Dao<T, ID>` interface extended per entity, backed by SQLite
  via plain JDBC.
- `service/` — `IssueService` holds the one business rule above and the create/assign/comment
  workflow; depends only on the DAO interfaces so it's testable against in-memory fakes.
- `exception/` — `DataAccessException` (unchecked, wraps `SQLException`) vs.
  `EntityNotFoundException` (checked — commenting on or assigning a ticket that doesn't exist
  is something the caller is expected to handle).
- `web/WebApp.java` — a small browser UI on the JDK's built-in `HttpServer` (no framework
  dependency). Issue cards show contextual actions based on current status (an unassigned open
  ticket shows an "Assign" form; an assigned one shows "Start progress"; and so on). The one
  place this app uses client-side JavaScript: a plain `input` listener that filters the issue
  list by title as you type, with no page reload and no framework — see `SEARCH_SCRIPT` in
  `WebApp.java`.
- Tests: DAO tests run against real SQLite via JUnit 5's `@TempDir`; service tests run against
  hand-written in-memory fakes (`testutil/`), no mocking framework. 16 tests total.

## Running it

```
mvn test                                                                        # 16 tests
mvn compile exec:java -Dexec.mainClass=com.example.issuetracker.App                   # CLI demo
mvn compile exec:java -Dexec.mainClass=com.example.issuetracker.web.WebApp            # web UI at localhost:8080
```
