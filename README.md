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
