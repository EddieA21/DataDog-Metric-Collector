# Metricscollector

A small Spring Boot REST API that stores metric-log records in MySQL and can optionally forward each saved batch to Datadog Logs.

Datadog forwarding uses the Logs intake API; it sends these records as logs, not as Datadog Metrics API time series.

## Requirements

- JDK 17 or newer
- MySQL 8 or MariaDB (local or hosted)
- Network access on the first run so the Maven wrapper can download its configured Maven version
- A shared service token for access to the API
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

Copy `.env.example` values into your shell, IDE run configuration, or secret manager. Generate `METRICS_SERVICE_TOKEN` with `openssl rand -base64 32`; the same value must be configured in the e-commerce service. Spring Boot does **not** load a `.env` file automatically; `.env` is ignored by Git and should contain only your local secrets.

The default Hibernate dialect is MariaDB, matching the local MariaDB-compatible database. If you connect to MySQL 8 instead, set `SPRING_JPA_DATABASE_PLATFORM` to `org.hibernate.dialect.MySQLDialect`. Metadata auto-detection is disabled to avoid a MySQL Connector/J metadata query that is incompatible with MariaDB.

For example, after replacing the password and optionally adding a Datadog API key:

```bash
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/metricsdb'
export SPRING_DATASOURCE_USERNAME='metrics_app'
export SPRING_DATASOURCE_PASSWORD='replace-with-your-password'
export METRICS_SERVICE_TOKEN='replace-with-a-random-shared-token'
export DATADOG_API_KEY=''
export DATADOG_SITE='datadoghq.com'
./mvnw spring-boot:run
```

If `DATADOG_API_KEY` is blank, records are stored only in MySQL. If it is set, saved records are also sent to the Datadog Logs API; a Datadog delivery failure is logged but does not undo a successful database write. `DATADOG_SITE` defaults to `datadoghq.com`; use your Datadog site suffix for another region. Never commit a real key or password.

## Test with Postman

The server listens on `http://localhost:8080`. All `/api/metrics` requests require the `X-Service-Token` header. Create a Postman request with:

- Method: `POST`
- URL: `http://localhost:8080/api/metrics`
- Header: `Content-Type: application/json`
- Header: `X-Service-Token: <the local METRICS_SERVICE_TOKEN value>`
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
| `GET` | `/health` | Public Render health check; does not expose metrics |

Invalid records and reversed timestamp ranges return `400 Bad Request`. Missing or incorrect service tokens return `401 Unauthorized` for every `/api/metrics` endpoint. Keep the token secret and use HTTPS for requests outside your machine.

## Deploy to Render

The `render.yaml` Blueprint builds this service from its Dockerfile using Java 17. It binds to Render's `PORT` environment variable and uses the public `/health` route for health checks. The API can be a public Render web service because every metrics endpoint requires the shared service token; the health route reveals only that the process is running.

1. Push the `Metricscollector` repository to GitHub and create a Render Blueprint from it. Check the service settings and choose a plan after reviewing current pricing.
2. Set `SPRING_DATASOURCE_URL` to the external MySQL JDBC URL, for example `jdbc:mysql://HOST:PORT/metricsdb?sslMode=REQUIRED` when required by your provider. Set the database username and password from that provider. The database must exist; the app creates/updates `metrics_logs` on startup. Use `org.hibernate.dialect.MySQLDialect` for MySQL (already set by the Blueprint); keep DB credentials out of Git.
3. Generate one strong value with `openssl rand -base64 32`. Set that exact value as `METRICS_SERVICE_TOKEN` in both the collector's Render environment and the e-commerce service's Render environment. Configure the e-commerce `METRICS_COLLECTOR_URL` to `https://YOUR-COLLECTOR.onrender.com/api/metrics`. The sender supplies the token in `X-Service-Token`; never put it in browser code or a URL.
4. To forward saved records to Datadog Logs, set `DATADOG_API_KEY` on the collector only and set `DATADOG_SITE` to your account's site. The key is optional; without it, records are stored in MySQL only.
5. Deploy and check Render logs for a successful datasource connection and completed startup. `GET https://YOUR-COLLECTOR.onrender.com/health` should return `200`; requests to `/api/metrics` without the service header should return `401`. Test an authenticated POST and GET with Postman using the `X-Service-Token` header.

Both services should use HTTPS public URLs for internet communication. A token mismatch returns `401`; if the token is unset the collector refuses to start. Since this is a shared-secret scheme, rotate the token in both services together if it is exposed.

## Verify the project

```bash
./mvnw test
```

Tests use an in-memory H2 database and do not require a running MySQL server or Datadog credentials.