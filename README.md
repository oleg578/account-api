# account-api

REST API for managing accounts and their login history. Recorded logins are published to Kafka.

**Stack:** Java 25, Spring Boot 4.2 (WebMVC, Data JPA, Kafka, Validation), PostgreSQL, MapStruct, Lombok, springdoc OpenAPI.

## Getting started

### Prerequisites

- JDK 25
- Docker or Podman (for PostgreSQL and Kafka)

### 1. Start the infrastructure

```bash
docker compose -f containers/compose.yaml up -d      # or: podman compose ...
```

| Service    | Address          | Details                              |
|------------|------------------|--------------------------------------|
| PostgreSQL | `localhost:5432` | database `hr`, user/password `postgres` |
| Kafka      | `localhost:9092` | single-node KRaft broker, 1h retention |

### 2. Configure the database connection

```bash
cp src/main/resources/db.properties.example src/main/resources/db.properties
```

`db.properties` is git-ignored. It defines `db.url`, `db.username` and `db.password`.

### 3. Run

```bash
./mvnw spring-boot:run
```

On startup `schema.sql` and `data.sql` are applied, then Hibernate validates the entities against the schema.

- API base URL: `http://localhost:8080/api/v1`
- Swagger UI: `http://localhost:8080/api/v1/swagger-ui.html`
- OpenAPI spec: `http://localhost:8080/api/v1/api-docs`

## API

All paths are relative to `/api/v1`.

| Method   | Path                            | Description                                           |
|----------|---------------------------------|-------------------------------------------------------|
| `GET`    | `/`                             | Service name and version                              |
| `GET`    | `/accounts`                     | Page of accounts without ids (`AccountSummaryDTO`)    |
| `GET`    | `/accounts/detail`              | Page of accounts with ids (`AccountDTO`)              |
| `GET`    | `/accounts/{id}`                | One account                                           |
| `POST`   | `/accounts`                     | Create an account                                     |
| `PUT`    | `/accounts/{id}`                | Replace an account (all fields required)              |
| `PATCH`  | `/accounts/{id}`                | Partial update (`application/json` or `application/merge-patch+json`) |
| `DELETE` | `/accounts/{id}`                | Delete an account and its login history               |
| `GET`    | `/accounts/{accountId}/logins`  | Page of logins, newest first                          |
| `POST`   | `/accounts/{accountId}/logins`  | Record a login; returns `201` with the created entry  |

### Examples

```bash
# Create
curl -X POST localhost:8080/api/v1/accounts \
  -H 'Content-Type: application/json' \
  -d '{"email":"jane@example.com","name":"Jane","role":"ADMIN"}'

# Patch only the role
curl -X PATCH localhost:8080/api/v1/accounts/1 \
  -H 'Content-Type: application/merge-patch+json' \
  -d '{"role":"USER"}'

# Record a login
curl -X POST localhost:8080/api/v1/accounts/1/logins \
  -H 'Content-Type: application/json' \
  -d '{"url":"https://app.example.com/login"}'
```

### Conventions

- **Pagination** is cursor-based. `size` is 1 to 100, default 5. Responses have the shape:
  ```json
  { "items": [ ... ], "nextCursor": "NQ", "hasNext": true }
  ```
  Omit `cursor` for the first page, then pass `nextCursor` as `?cursor=...` until `hasNext` is `false` (`nextCursor` is then `null`).
  The cursor is opaque; a malformed one is rejected with `400`.
  The order is fixed: accounts by `id` ascending, logins by `loggedAt` then `id` descending. There are no totals, page numbers or `sort`.
- **Errors and write acknowledgements** use `{ "statusCode": 404, "message": "Account with ID 7 not found" }`.
- **Validation** failures return `400` with the first invalid field in `message`.
- **PATCH** applies only fields that are present and non-blank; a blank value is rejected with `400`.
- If `role` is omitted on create, it defaults to `GUEST`.

## Kafka

`POST /accounts/{accountId}/logins` publishes an event to the `account-login` topic **after the transaction commits**, so a rolled-back insert never emits an event.

- Key: account id (string)
- Value: plain JSON without type headers:
  ```json
  { "accountId": 1, "url": "https://app.example.com/login" }
  ```

If the broker is unavailable, the send fails after at most 5 s; the error is logged and the HTTP request still succeeds.

Topics `account-login` and `account` are created on startup (1 partition, 1h retention).

The connection uses `SASL_SSL` with `SCRAM-SHA-256` and is configured through environment variables, all of them required:

| Variable              | Description                                      |
|-----------------------|--------------------------------------------------|
| `KAFKA_HOST`          | Broker host                                      |
| `KAFKA_PORT`          | Broker port (SASL listener)                      |
| `KAFKA_USER`          | SASL user                                        |
| `KAFKA_PASSWORD`      | SASL password                                    |
| `KAFKA_SSL_ROOT_CERT` | Absolute path to the CA certificate (PEM)        |

The local broker in `containers/compose.yaml` is plaintext without authentication, so the application cannot connect to it with this configuration.

## Database

The schema is owned by `src/main/resources/schema.sql`, not by Hibernate (`ddl-auto=validate`). Both `schema.sql` and `data.sql` run on **every** startup, so every statement must be idempotent.

| Table           | Purpose                                                              |
|-----------------|----------------------------------------------------------------------|
| `accounts`      | Accounts; `(name, email)` is unique                                  |
| `login_history` | Logins per account; cascades on account delete                       |
| `tables_count`  | Row counts maintained by the `update_tables_count()` trigger; not used by cursor pagination |

To change the schema, edit `schema.sql` first and keep the entity mappings in sync, otherwise startup fails.
`SchemaSqlTest` asserts the exact number of statements in `schema.sql`; update it when adding or removing statements.

## Testing

```bash
./mvnw test                                   # all tests
./mvnw test -Dtest=SchemaSqlTest              # one class
./mvnw test -Dtest=SchemaSqlTest#springExecutesFunctionAsOneStatement   # one method
```

`AccountApiApplicationTests` and `CursorPaginationTest` start the full application context and need the PostgreSQL container running.

## Security scan

```bash
./mvnw dependency-check:check
```

The plugin references `dependency-check-suppressions.xml`, which is not in the repository yet.

## Presentations

The `presentation/` folder contains one 14-slide deck in two formats:

**Cursor Pagination Over LIMIT & OFFSET**: scaling deep queries with Java and PostgreSQL.

- [PowerPoint (`.pptx`)](<presentation/Cursor_Pagination_in_Java _&_PostgreSQL.pptx>)
- [LibreOffice Impress (`.odp`)](<presentation/Cursor_Pagination_in_Java _&_PostgreSQL.odp>)

Topics covered:

- Keyset (cursor) pagination with JDBC `PreparedStatement`, fetching `limit + 1` rows instead of running `COUNT(*)`
- `EXPLAIN (ANALYZE, BUFFERS)` comparison on 1M rows: `OFFSET 900000` (32.587 ms, 5,968 buffer hits) vs `WHERE id > 900000` (0.264 ms, 4 buffer hits)
- Duplicate and skipped rows with `OFFSET` under concurrent inserts and deletes
- Cursor key choice: `BIGINT` identity vs UUID v7
- Opaque Base64 cursor tokens and their validation in a REST API
- When to use cursor pagination and when `LIMIT`/`OFFSET` is enough

The deck uses a sample `orders` table. This branch applies the same technique to the API; `main` uses `LIMIT`/`OFFSET`.

## Branches

Besides `main`, these branches keep alternative implementations for comparison. They are not kept up to date with `main`.

### `feat/cursor-navigation`

This branch: cursor (keyset) pagination instead of `LIMIT`/`OFFSET` for all list endpoints, see [Conventions](#conventions).

### `feat/naive-pagination`

Uses the standard Spring Data approach for `GET /accounts`: `findAll(pageable).map(accountMapper::toSummaryDto)`.

|              | `feat/naive-pagination`                          | `main`                                              |
|--------------|--------------------------------------------------|-----------------------------------------------------|
| Page content | Loads `Account` entities, then maps them to DTOs | Selects only the DTO columns (projection)           |
| Total        | `count(*)` on `accounts`                         | Row count from `tables_count`, `count(*)` as fallback |

It needs less code, but `count(*)` gets slower as the table grows. Both versions skip the total query when it can be derived from the page itself, and both use `LIMIT`/`OFFSET`.

### `feat/simple-producer`

Sends the Kafka message directly from `LoginHistoryService.recordLogin()` through `AccountLoginKafkaProducer`, without a Spring application event.

|                    | `feat/simple-producer`                                   | `main`                                          |
|--------------------|----------------------------------------------------------|-------------------------------------------------|
| When it sends      | Inside the transaction, before the commit                | After the commit (`@TransactionalEventListener`) |
| Message value      | Only the login URL, as a JSON string                     | JSON object with `accountId` and `url`          |
| Rollback           | The message may already be sent for a login that was not saved | No message is sent                         |
| Broker unavailable | The send can fail the request and roll back the login    | The error is logged and the login is saved      |
| Kafka connection   | Plaintext `localhost:9092`, works with `containers/compose.yaml` | `SASL_SSL`, configured through environment variables |

It is easier to follow, but the database and Kafka can become inconsistent.
