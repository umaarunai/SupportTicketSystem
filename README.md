# Customer Support Ticket System

A small Spring Boot application for creating, searching, updating, and
closing customer support tickets, backed by a PostgreSQL database.
Tickets can be managed either through a REST API or an interactive
command-line menu — both share the same service layer.

## Tech stack

- Java 21, Spring Boot 4
- Spring Data JPA (Hibernate) + PostgreSQL
- Flyway for schema migrations
- Bean Validation (Jakarta Validation)
- Maven

## Prerequisites

- Java 21 (`brew install openjdk@21`)
- Maven (`brew install maven`)
- PostgreSQL 16 (`brew install postgresql@16`)

Add Java and Postgres to your `PATH` if not already there:

```bash
export PATH="/opt/homebrew/opt/openjdk@21/bin:/opt/homebrew/opt/postgresql@16/bin:$PATH"
```

## Database setup (one-time)

```bash
brew services start postgresql@16
createdb ticketdb
psql -d ticketdb -c "CREATE ROLE ticketapp LOGIN PASSWORD 'ticketapp_pw';"
psql -d ticketdb -c "GRANT ALL PRIVILEGES ON DATABASE ticketdb TO ticketapp;"
psql -d ticketdb -c "GRANT ALL ON SCHEMA public TO ticketapp;"
```

Connection settings live in
[`src/main/resources/application.properties`](src/main/resources/application.properties).
The schema itself is created automatically by Flyway on startup from
[`src/main/resources/db/migration/V1__create_tickets_table.sql`](src/main/resources/db/migration/V1__create_tickets_table.sql) —
no manual `CREATE TABLE` needed.

## Running

**REST API only** (default):

```bash
mvn spring-boot:run
```

The API listens on `http://localhost:8080`.

**REST API + interactive CLI**, in the same process:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=cli
```

The CLI menu appears in the terminal (create / search / update / close /
list / exit) while the REST API keeps running in the background.

## REST API

| Method | Path                     | Description                          |
|--------|--------------------------|---------------------------------------|
| POST   | `/api/tickets`           | Create a ticket                       |
| GET    | `/api/tickets/{id}`      | Get a ticket by id                    |
| GET    | `/api/tickets?status=&keyword=` | Search tickets (both filters optional) |
| PUT    | `/api/tickets/{id}`      | Update a ticket's fields/status       |
| POST   | `/api/tickets/{id}/close`| Close a ticket                        |

Example:

```bash
curl -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"title":"Printer not working","description":"Jams on every print","priority":"HIGH","customerName":"Jane Doe","customerEmail":"jane@example.com"}'
```

### Error responses

All errors return a consistent JSON body:

```json
{
  "timestamp": "2026-08-19T18:20:39.35",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "details": ["title: title must not be blank"]
}
```

| Status | When |
|--------|------|
| 400 | Request fails validation (blank title, invalid email, etc.) |
| 404 | Ticket id does not exist |
| 409 | Invalid state transition (e.g. closing an already-closed ticket) |
| 503 | Database is unreachable |
| 500 | Unexpected server error |

## Tests

```bash
mvn test
```

Runs the Spring context load test and `TicketService` unit tests
(ticket creation, not-found, and invalid state-transition behavior).

## Logs

Logs go to console and to `logs/support-ticket-system.log` (created on
first run). See [TROUBLESHOOTING.md](TROUBLESHOOTING.md) if something
isn't working.
