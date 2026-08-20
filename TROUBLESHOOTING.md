# Troubleshooting

## Application won't start

### `Unable to locate a Java Runtime` / wrong Java version

The project targets Java 21. Confirm it's installed and first on `PATH`:

```bash
java -version
```

If missing or wrong version:

```bash
brew install openjdk@21
export PATH="/opt/homebrew/opt/openjdk@21/bin:$PATH"
```

### `mvn: command not found`

```bash
brew install maven
```

### Port 8080 already in use

Another process is bound to 8080. Either stop it:

```bash
lsof -i :8080
kill <pid>
```

or run on a different port:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

## Database connection errors

### `Connection refused` / `could not connect to server`

PostgreSQL isn't running.

```bash
brew services list          # check status
brew services start postgresql@16
```

### `FATAL: database "ticketdb" does not exist`

```bash
createdb ticketdb
```

### `FATAL: password authentication failed for user "ticketapp"`

The `ticketapp` role either doesn't exist yet or has a different
password than `application.properties` expects.

```bash
psql -d ticketdb -c "CREATE ROLE ticketapp LOGIN PASSWORD 'ticketapp_pw';"
psql -d ticketdb -c "GRANT ALL PRIVILEGES ON DATABASE ticketdb TO ticketapp;"
psql -d ticketdb -c "GRANT ALL ON SCHEMA public TO ticketapp;"
```

If you changed the password, update
`spring.datasource.password` in `application.properties` to match.

### App logs show `503 Service Unavailable` from the API

This means the app started but lost its database connection mid-run
(Postgres crashed, network drop, etc.). Check:

```bash
brew services list
```

and check `logs/support-ticket-system.log` for the underlying
`DataAccessException` stack trace, then restart Postgres.

## Schema / migration errors

### `FlywayException: Validate failed: Migrations have failed validation`

Someone changed an already-applied migration file
(`V1__create_tickets_table.sql`), which Flyway forbids by design
(applied migrations are checksummed).

- If this is a fresh local database with no data to keep: drop and
  recreate it, then let Flyway re-apply cleanly:

  ```bash
  dropdb ticketdb
  createdb ticketdb
  psql -d ticketdb -c "GRANT ALL PRIVILEGES ON DATABASE ticketdb TO ticketapp;"
  psql -d ticketdb -c "GRANT ALL ON SCHEMA public TO ticketapp;"
  ```

- If there's data you need to keep: never edit an applied migration —
  add a new `V2__...sql` file with the change instead.

### Table already exists / schema out of sync

Usually means the table was created manually outside Flyway. Drop the
table (or the whole database, see above) and let Flyway own schema
creation from a clean slate.

## API returns unexpected errors

All API errors share this shape:

```json
{
  "timestamp": "...",
  "status": 404,
  "error": "Not Found",
  "message": "Ticket not found with id: 999",
  "details": []
}
```

| status | error | typical cause | fix |
|---|---|---|---|
| 400 | Bad Request | missing/invalid field (blank title, bad email, unknown enum value) | check `details` array for the specific field |
| 404 | Not Found | ticket id doesn't exist | verify the id via `GET /api/tickets` |
| 409 | Conflict | invalid state transition (e.g. closing an already-closed ticket, reopening via update) | check current ticket status first |
| 503 | Service Unavailable | database unreachable | see "Database connection errors" above |
| 500 | Internal Server Error | unexpected bug | check `logs/support-ticket-system.log` for the stack trace |

`priority` must be one of `LOW`, `MEDIUM`, `HIGH`, `URGENT`.
`status` must be one of `OPEN`, `IN_PROGRESS`, `CLOSED`. Sending any
other value results in a 400.

## CLI issues

### CLI menu doesn't appear

The interactive menu only runs under the `cli` Spring profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=cli
```

Running `mvn spring-boot:run` without the profile starts the REST API
only, by design.

### CLI shows "Error: ... is not a valid priority/status"

Values are case-insensitive but must match one of the defined enum
values exactly (e.g. `HIGH`, not `Urgent!`). Re-enter using one of the
listed options.

### CLI shows "Error: could not reach the database"

Same root cause as the API's 503 — see "Database connection errors."
The CLI itself keeps running; you can retry once Postgres is back.

## Logs

- Console output shows INFO-level logs by default.
- Full logs (including DEBUG for application code) are also written to
  `logs/support-ticket-system.log`, relative to wherever the app was
  started from.
- Every unexpected (500) error and every database error is logged with
  a full stack trace — check there first before reporting a bug.

## Tests fail locally

`mvn test` loads a full Spring context and talks to the real
`ticketdb` database (via Flyway validation), so it requires the same
running PostgreSQL setup as the app itself. If tests fail with
connection errors, work through "Database connection errors" above
first, then re-run.
