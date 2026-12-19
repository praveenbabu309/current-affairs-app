# Current Affairs App

A Spring Boot application for collecting and serving current-affairs news, with optional Gemini AI and email-digest integrations.

## Requirements

- Java 17 or later
- Docker Compose

## Run locally

1. Start PostgreSQL with `docker compose -f docker/docker-compose.yml up -d`.
2. Set `NEWS_API_KEY` and `GEMINI_API_KEY` in your shell if you want to use those integrations.
3. Run the application with `./mvnw spring-boot:run`.

The local database settings have development-only defaults matching the Compose file. Override them with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` when needed. Email is disabled by default; configure `EMAIL_ENABLED=true`, `DAILY_DIGEST_RECIPIENT`, `MAIL_USERNAME`, and `MAIL_PASSWORD` to enable it. Compose also accepts `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `PGADMIN_DEFAULT_EMAIL`, and `PGADMIN_DEFAULT_PASSWORD`.

Do not use the development defaults in a deployed environment. Keep real credentials in environment variables or an untracked local configuration file, never in source control.

## Bank-exam news API

All routes use the `/api/news` prefix:

| Method | Path | Description |
|---|---|---|
| GET | `/bank-exam/yesterday` | Bank-exam current affairs published yesterday (India time) |
| GET | `/bank-exam/today` | Bank-exam current affairs published today (India time) |
| GET | `/bank-exam/week` | Bank-exam current affairs from the last 7 calendar days, including today |
| GET | `/bank-exam/month` | Bank-exam current affairs from the last 30 calendar days, including today |
| GET | `/bank-exam/category/{category}` | Articles for a category, such as `BANKING_RBI` |
| GET | `/bank-exam/search?keyword=RBI` | Search bank-exam article titles, content, and summaries |

Supported categories are `BANKING_RBI`, `ECONOMY_FINANCE`, `GOVERNMENT_SCHEMES`, `NATIONAL_AFFAIRS`, `INTERNATIONAL_AFFAIRS`, `APPOINTMENTS`, `AWARDS`, `REPORTS_INDEXES`, `SCIENCE_TECHNOLOGY`, `INSURANCE`, and `SPORTS`.

## API documentation

Run the application and open Swagger UI at [http://localhost:8000/swagger-ui.html](http://localhost:8000/swagger-ui.html). The OpenAPI specification is available at [http://localhost:8000/v3/api-docs](http://localhost:8000/v3/api-docs).

## Frontend CORS

The API allows local frontend origins at `http://localhost:3000`, `http://localhost:5173`, and `http://localhost:4200`. To allow a different frontend origin, set `APP_CORS_ALLOWED_ORIGINS` to a comma-separated list of exact origins (scheme, hostname, and port), for example `http://localhost:5174`. Do not use a wildcard origin for a deployed application.
