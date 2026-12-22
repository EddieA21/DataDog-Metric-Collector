# Metricscollector

A small Spring Boot REST API that stores metric-log records in MySQL and can optionally forward each saved batch to Datadog Logs.

Datadog forwarding uses the Logs intake API; it sends these records as logs, not as Datadog Metrics API time series.

## Requirements

- JDK 17 or newer
- MySQL 8 or MariaDB (local or hosted)
- Network access on the first run so the Maven wrapper can download its configured Maven version
- A Datadog API key only if you want log forwarding; the API works without one

## Create the database

The application creates/updates the `metrics_logs` table at startup, but the MySQL database must exist first. Connect to MySQL with an administrator and run:

```sql
CREATE DATABASE metricsdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'metrics_app'@'localhost' IDENTIFIED BY 'replace-with-a-strong-password';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON metricsdb.* TO 'metrics_app'@'localhost';
```

For a hosted database, create the database and application user in that provider's console and allow connections from your machine. Use the provider's host, port, username, and password in `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.

## Configure and run

Copy `.env.example` values into your shell, IDE run configuration, or secret manager. Spring Boot does **not** load a `.env` file automatically; `.env` is ignored by Git and should contain only your local secrets.

The default Hibernate dialect is MariaDB, matching the local MariaDB-compatible database. If you connect to MySQL 8 instead, set `SPRING_JPA_DATABASE_PLATFORM` to `org.hibernate.dialect.MySQLDialect`. Metadata auto-detection is disabled to avoid a MySQL Connector/J metadata query that is incompatible with MariaDB.

For example, after replacing the password and optionally adding a Datadog API key:

```bash
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/metricsdb'
export SPRING_DATASOURCE_USERNAME='metrics_app'
export SPRING_DATASOURCE_PASSWORD='replace-with-your-password'
export DATADOG_API_KEY=''
export DATADOG_SITE='datadoghq.com'
./mvnw spring-boot:run
```

If `DATADOG_API_KEY` is blank, records are stored only in MySQL. If it is set, saved records are also sent to the Datadog Logs API; a Datadog delivery failure is logged but does not undo a successful database write. `DATADOG_SITE` defaults to `datadoghq.com`; use your Datadog site suffix for another region. Never commit a real key or password.

## Test with Postman

The server listens on `http://localhost:8080`. Create a Postman request with:

- Method: `POST`
- URL: `http://localhost:8080/api/metrics`
- Header: `Content-Type: application/json`
- Body: `raw` → `JSON`

```json
[
  {
    "source": "checkout-service",
    "type": "counter",
    "level": "info",
    "message": "order created"
  },
  {
    "source": "checkout-service",
    "type": "event",
    "level": "warn",
    "message": "payment retry requested"
  }
]
```

The API assigns the timestamp and database ID; a successful POST returns `201 Created` with the saved records. Required fields are `source`, `type`, `level`, and `message`.

Available requests:

| Method | URL | Purpose |
| --- | --- | --- |
| `POST` | `/api/metrics` | Save a JSON array of records |
| `GET` | `/api/metrics` | List all records |
| `GET` | `/api/metrics/source/{source}` | Filter by source |
| `GET` | `/api/metrics/type/{type}` | Filter by type |
| `GET` | `/api/metrics/level/{level}` | Filter by level |
| `GET` | `/api/metrics/by-timestamp?start={epoch-ms}&end={epoch-ms}` | Filter by inclusive timestamp bounds; either bound is optional |

Invalid records and reversed timestamp ranges return `400 Bad Request`. This starter API has no authentication or pagination; keep it on a trusted local network until those controls are added.

## Verify the project

```bash
./mvnw test
```

Tests use an in-memory H2 database and do not require a running MySQL server or Datadog credentials.