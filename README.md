# Grant Deadline Tracker

A REST API for tracking funding programmes (grant calls) and an organisation's applications to them. It stores programmes with their donor deadlines, moves each application through a strict review workflow (illegal moves and late submissions are rejected with HTTP 409), lists the deadlines coming up in the next N days, and summarises requested versus approved money per currency. Errors are returned as RFC 7807 problem-detail JSON.

## Tech stack

- Java 21, Spring Boot 4.2.0 (Spring Web MVC, Spring Data JPA / Hibernate, Bean Validation, Actuator)
- Flyway for SQL schema migrations
- H2 in PostgreSQL compatibility mode by default, PostgreSQL via the `postgres` profile
- JUnit 5, Mockito, AssertJ, Spring `MockMvc`, `@DataJpaTest`
- Maven (wrapper included, no Maven installation needed), GitHub Actions for CI

## How to run

Requirements: JDK 21. Nothing else; the default profile uses an in-memory database.

```bash
./mvnw spring-boot:run                                   # empty database
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo   # with fictional demo data
```

The API listens on `http://localhost:8080`. The `demo` profile adds a second Flyway location that loads `V2__seed_demo_data.sql` (4 programmes, 8 applications, dates relative to the start day, all fictional).

To run against PostgreSQL, provide the connection through environment variables (nothing is stored in the repository):

```bash
export DB_URL=jdbc:postgresql://localhost:5432/granttracker
export DB_USER=...
export DB_PASSWORD=...
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

Note: so far the migrations have only been run on H2 in PostgreSQL compatibility mode; the `postgres` profile has not yet been tested against a real PostgreSQL server.

## API overview

| Method | Path | Purpose |
|--------|------|---------|
| GET, POST | `/api/programmes` | List (optional `?status=OPEN`) or create a programme |
| GET, PUT, DELETE | `/api/programmes/{id}` | Read, update or delete a programme (delete is refused with 409 while it has applications) |
| POST | `/api/applications` | Create an application (always starts as `DRAFT`) |
| GET, PUT | `/api/applications/{id}` | Read or edit an application (not possible once it is in a final status) |
| GET | `/api/applications` | Search: `status`, `programmeId`, `owner` (case-insensitive), `page`, `size` |
| POST | `/api/applications/{id}/transitions` | Change the status, body `{"targetStatus": "..."}` |
| GET | `/api/deadlines/upcoming?days=N` | Programme and internal deadlines in the next N days (1-365, default 30) |
| GET | `/api/stats/summary` | Applications per status, requested vs approved amount per currency |
| GET | `/actuator/health` | Health check |

## Example requests

The responses below were captured from the running app with the `demo` profile. The demo data is relative to the start date, which was 2026-12-01 when these were captured, so your dates will differ. `curl -s -i` was used; the `Date`, `Content-Length` and similar headers are left out.

**List open programmes**

```bash
curl -s "localhost:8080/api/programmes?status=OPEN"
```

```json
[{"id":3,"name":"Youth Culture Micro-Grants","donor":"Example Arts Council","url":"https://example.org/youth-culture","maxAmount":15000.00,"currency":"USD","applicationDeadline":"2026-12-06","status":"OPEN"},{"id":1,"name":"Community Digital Skills Fund","donor":"Example Foundation","url":"https://example.org/digital-skills","maxAmount":80000.00,"currency":"EUR","applicationDeadline":"2026-12-13","status":"OPEN"},{"id":2,"name":"Green Neighbourhoods Call","donor":"Example Climate Trust","url":"https://example.org/green","maxAmount":250000.00,"currency":"EUR","applicationDeadline":"2027-01-15","status":"OPEN"}]
```

**Create a programme**

```bash
curl -s -i -X POST localhost:8080/api/programmes -H 'Content-Type: application/json' \
  -d '{"name":"Rural Broadband Pilot","donor":"Example Infrastructure Fund","url":"https://example.org/broadband","maxAmount":120000.00,"currency":"EUR","applicationDeadline":"2027-02-15"}'
```

```http
HTTP/1.1 201
Location: /api/programmes/5
Content-Type: application/json

{"id":5,"name":"Rural Broadband Pilot","donor":"Example Infrastructure Fund","url":"https://example.org/broadband","maxAmount":120000.00,"currency":"EUR","applicationDeadline":"2027-02-15","status":"OPEN"}
```

**Validation error (400, problem detail with the offending fields)**

```bash
curl -s -i -X POST localhost:8080/api/programmes -H 'Content-Type: application/json' \
  -d '{"name":"","donor":"X","maxAmount":-1,"currency":"euro","applicationDeadline":"2027-02-15"}'
```

```http
HTTP/1.1 400
Content-Type: application/problem+json

{"detail":"One or more fields are invalid","status":400,"title":"Validation failed","type":"urn:problem-type:validation-failed","errors":[{"field":"maxAmount","message":"must be greater than 0"},{"field":"currency","message":"must be a 3-letter upper-case ISO currency code"},{"field":"name","message":"must not be blank"}]}
```

**Not found (404)**

```bash
curl -s -i localhost:8080/api/programmes/999
```

```http
HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"Funding programme 999 not found","status":404,"title":"Resource not found","type":"urn:problem-type:not-found"}
```

**Delete a programme that still has applications (409)**

```bash
curl -s -i -X DELETE localhost:8080/api/programmes/1
```

```http
HTTP/1.1 409
Content-Type: application/problem+json

{"detail":"Programme 1 still has applications and cannot be deleted. Close it instead by setting its status to CLOSED.","status":409,"title":"Conflict","type":"urn:problem-type:conflict"}
```

**Create an application**

```bash
curl -s -i -X POST localhost:8080/api/applications -H 'Content-Type: application/json' \
  -d '{"programmeId":2,"title":"Riverside community garden","requestedAmount":35000.00,"ownerName":"Alex Morgan","internalDeadline":"2026-12-20","notes":"Draft budget pending"}'
```

```http
HTTP/1.1 201
Location: /api/applications/9
Content-Type: application/json

{"id":9,"programmeId":2,"programmeName":"Green Neighbourhoods Call","currency":"EUR","title":"Riverside community garden","requestedAmount":35000.00,"ownerName":"Alex Morgan","status":"DRAFT","internalDeadline":"2026-12-20","submittedAt":null,"notes":"Draft budget pending"}
```

**Move it through the workflow**

```bash
curl -s -X POST localhost:8080/api/applications/9/transitions -H 'Content-Type: application/json' -d '{"targetStatus":"IN_REVIEW"}'
```

```json
{"id":9,"programmeId":2,"programmeName":"Green Neighbourhoods Call","currency":"EUR","title":"Riverside community garden","requestedAmount":38000.00,"ownerName":"Alex Morgan","status":"IN_REVIEW","internalDeadline":"2026-12-18","submittedAt":null,"notes":"Budget attached"}
```

(The amount and deadline differ from the create call because the application was edited with `PUT /api/applications/9` in between.)

**Illegal transition (409)**: an application in review cannot be approved without being submitted first.

```bash
curl -s -i -X POST localhost:8080/api/applications/9/transitions -H 'Content-Type: application/json' -d '{"targetStatus":"APPROVED"}'
```

```http
HTTP/1.1 409
Content-Type: application/problem+json

{"detail":"Illegal status transition IN_REVIEW -> APPROVED. Allowed from IN_REVIEW: [SUBMITTED, WITHDRAWN]","status":409,"title":"Conflict","type":"urn:problem-type:conflict"}
```

**Submit (200)**: `submittedAt` is taken from the injected clock.

```bash
curl -s -X POST localhost:8080/api/applications/9/transitions -H 'Content-Type: application/json' -d '{"targetStatus":"SUBMITTED"}'
```

```json
{"id":9,"programmeId":2,"programmeName":"Green Neighbourhoods Call","currency":"EUR","title":"Riverside community garden","requestedAmount":38000.00,"ownerName":"Alex Morgan","status":"SUBMITTED","internalDeadline":"2026-12-18","submittedAt":"2026-12-01T08:58:50.936327Z","notes":"Budget attached"}
```

**Submit to a closed programme (409)**

```bash
curl -s -i -X POST localhost:8080/api/applications/10/transitions -H 'Content-Type: application/json' -d '{"targetStatus":"SUBMITTED"}'
```

```http
HTTP/1.1 409
Content-Type: application/problem+json

{"detail":"Programme 'Resilient Cities Pilot' is CLOSED, applications can no longer be submitted","status":409,"title":"Conflict","type":"urn:problem-type:conflict"}
```

**Search applications with filters and paging**

```bash
curl -s "localhost:8080/api/applications?status=DRAFT&owner=alex%20morgan&page=0&size=2"
```

```json
{"content":[{"id":1,"programmeId":1,"programmeName":"Community Digital Skills Fund","currency":"EUR","title":"Digital skills for seniors","requestedAmount":45000.00,"ownerName":"Alex Morgan","status":"DRAFT","internalDeadline":"2026-12-08","submittedAt":null,"notes":"First draft of the budget is still missing."},{"id":3,"programmeId":2,"programmeName":"Green Neighbourhoods Call","currency":"EUR","title":"Pocket parks in three districts","requestedAmount":180000.00,"ownerName":"Alex Morgan","status":"DRAFT","internalDeadline":"2026-12-31","submittedAt":null,"notes":null}],"page":0,"size":2,"totalElements":2,"totalPages":1}
```

**Upcoming deadlines in the next 14 days** (programme deadlines and internal application deadlines, sorted by date)

```bash
curl -s "localhost:8080/api/deadlines/upcoming?days=14"
```

```json
{"today":"2026-12-01","days":14,"until":"2026-12-15","items":[{"type":"APPLICATION","id":4,"title":"Open-air theatre weekend","deadline":"2026-12-03","daysRemaining":2,"programmeId":3},{"type":"APPLICATION","id":2,"title":"Library coding club","deadline":"2026-12-04","daysRemaining":3,"programmeId":1},{"type":"PROGRAMME","id":3,"title":"Youth Culture Micro-Grants","deadline":"2026-12-06","daysRemaining":5,"programmeId":3},{"type":"APPLICATION","id":1,"title":"Digital skills for seniors","deadline":"2026-12-08","daysRemaining":7,"programmeId":1},{"type":"PROGRAMME","id":1,"title":"Community Digital Skills Fund","deadline":"2026-12-13","daysRemaining":12,"programmeId":1}]}
```

**Summary statistics** (taken after the requests above had changed the demo data)

```bash
curl -s localhost:8080/api/stats/summary
```

```json
{"applicationsByStatus":{"DRAFT":2,"IN_REVIEW":2,"SUBMITTED":1,"APPROVED":1,"REJECTED":1,"WITHDRAWN":2},"amountsByCurrency":[{"currency":"EUR","totalRequested":283000.00,"totalApproved":0.00},{"currency":"USD","totalRequested":111000.00,"totalApproved":90000.00}]}
```

`totalRequested` leaves out withdrawn applications; `totalApproved` counts only `APPROVED` ones.

## Status workflow

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> IN_REVIEW
    IN_REVIEW --> SUBMITTED
    SUBMITTED --> APPROVED
    SUBMITTED --> REJECTED
    DRAFT --> WITHDRAWN
    IN_REVIEW --> WITHDRAWN
    SUBMITTED --> WITHDRAWN
    APPROVED --> [*]
    REJECTED --> [*]
    WITHDRAWN --> [*]
```

`APPROVED`, `REJECTED` and `WITHDRAWN` are final. Moving to `SUBMITTED` is additionally refused with 409 when the programme is `CLOSED` or its application deadline has passed (the deadline day itself is still allowed). Withdrawing is always possible from a non-final status.

## Project structure

```
src/main/java/dev/yefymovych/granttracker/
  GrantDeadlineTrackerApplication.java
  config/       ClockConfig                      the java.time.Clock bean
  domain/       entities and enums               FundingProgramme, GrantApplication, ApplicationStatus (workflow rules)
  repository/   Spring Data repositories         aggregate queries, filter specifications
  service/      business rules, transactions     Programme-, Application-, Deadline-, StatsService
  dto/          request/response records         Java records, validation annotations
  web/          controllers + GlobalExceptionHandler
  exception/    NotFoundException, ConflictException
src/main/resources/
  application.properties                         default profile (H2, Flyway, ddl-auto=validate)
  application-demo.properties                    adds the demo seed migration
  application-postgres.properties                reads DB_URL / DB_USER / DB_PASSWORD
  db/migration/V1__create_schema.sql             schema, constraints, indexes
  db/demo/V2__seed_demo_data.sql                 fictional demo data (demo profile only)
src/test/java/...                                unit, service, repository, web and integration tests
.github/workflows/ci.yml                         ./mvnw -B verify on Java 21
```

Request flow: controller (HTTP and validation) -> service (rules and transactions) -> repository (database).

## Running the tests

```bash
./mvnw -q verify      # quiet; prints only problems
./mvnw verify         # shows the per-class test summary and BUILD SUCCESS
```

The 60 tests cover:

- the status-transition rules (parameterized, no Spring),
- service rules for submission and deadlines with a fixed `Clock`,
- the custom queries (upcoming deadlines, filters and paging, the summary aggregate) with `@DataJpaTest` on the real Flyway schema,
- the endpoints with `@WebMvcTest` (validation errors, 404, 409 problem details),
- two end-to-end flows through the whole application with `MockMvc`.

The test database starts empty because the demo migration is only loaded by the `demo` profile.

## Design decisions

- **Flyway plus `ddl-auto=validate`.** The schema is plain SQL that is reviewed and versioned like code, and the same migration runs on H2 and PostgreSQL. Hibernate does not generate tables; it only checks at start-up that the entities match the schema, so a mismatch fails fast instead of at runtime. Constraints (status checks, positive amounts, foreign key) live in the database as a second line of defence behind validation.
- **Injected `Clock`.** Rules like "cannot submit after the deadline" depend on today's date. Calling `LocalDate.now()` inside the service would make them impossible to test reliably, so the date comes from a `Clock` bean and tests pass a fixed one.
- **Aggregate query for statistics.** Counting and summing is done by the database with `GROUP BY` instead of loading every application and looping in Java. It stays fast as the table grows, and only a handful of rows travel to the application.
- **Problem details (RFC 7807).** Every error has the same JSON shape (`type`, `title`, `status`, `detail`, plus an `errors` list for validation), served as `application/problem+json`. Clients only need one error parser, and the handler extends Spring's `ResponseEntityExceptionHandler`, so framework errors such as 405 or 415 use the same format.
- **Status rules inside the enum.** `ApplicationStatus` knows its own allowed next states, so the workflow can be unit tested without Spring and the service only asks `canTransitionTo`.
- **Status is not editable through `PUT`.** The only way to change a status is the transitions endpoint, so the workflow cannot be bypassed.
- **Optional filters as `Specification`s.** A filter that is not given is simply left out of the query; this avoids `(:x is null or ...)` JPQL, which behaves differently on H2 and PostgreSQL.

## Possible next steps

- Authentication and per-user ownership of applications (Spring Security)
- Run the repository tests against a real PostgreSQL with Testcontainers
- Email or chat reminders for approaching deadlines
- Status history (who changed what and when) in an audit table
- Optimistic locking (`@Version`) so two people editing the same application do not overwrite each other
- Reject an internal deadline that is later than the programme deadline
- OpenAPI documentation (springdoc) and a Dockerfile
- Sorting options and a free-text search on applications

## About

Built by Yaroslav Yefymovych as a learning project. The domain comes from a grant-management assistant I run in production for a municipal agency; this repository contains no client code or data.
