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

- **Pagination:** `page` is 1-indexed, default `size` is 4, sorting via `sort=field,asc|desc`.
  Responses have the shape:
  ```json
  { "content": [ ... ], "page": { "size": 4, "number": 1, "totalElements": 10, "totalPages": 3 } }
  ```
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
| `tables_count`  | Row counts maintained by the `update_tables_count()` trigger, used for fast pagination totals |

To change the schema, edit `schema.sql` first and keep the entity mappings in sync, otherwise startup fails.
`SchemaSqlTest` asserts the exact number of statements in `schema.sql`; update it when adding or removing statements.

## Testing

```bash
./mvnw test                                   # all tests
./mvnw test -Dtest=SchemaSqlTest              # one class
./mvnw test -Dtest=SchemaSqlTest#springExecutesFunctionAsOneStatement   # one method
```

`AccountApiApplicationTests` starts the full application context and needs the PostgreSQL container running.

## Security scan

```bash
./mvnw dependency-check:check
```

The plugin references `dependency-check-suppressions.xml`, which is not in the repository yet.
