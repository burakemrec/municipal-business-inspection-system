# Municipal Business Inspection System

A full-stack inspection portal with three experiences: a public business directory, an officer inspection workflow, and an administrator dashboard. The interface is in Turkish and is responsive across desktop and mobile screens.

> **Educational demo, not an official municipal service.** All included business names, addresses, phone numbers, accounts and inspection results are fictional sample data. Do not use this repository as a production deployment without a separate security, privacy and operations review.

## What it does

- Citizens can browse active businesses without signing in and see the latest completed inspection, its 0–10 score and the criterion results marked public.
- Officers can create a draft inspection, evaluate applicable criteria as **Uygun** or **Uygun değil**, add private or public notes, and submit it.
- Administrators can manage users, categories, criteria and businesses, and view live dashboard totals.
- The score is calculated deterministically from criterion results and weights. An AI provider can generate a short explanatory summary, but cannot change the official score. If the provider fails, a local deterministic summary is used.

## Architecture

| Layer | Technology | Responsibility |
| --- | --- | --- |
| Web UI | React, TypeScript, Vite | Public portal and role-based staff screens |
| API | Java 21, Spring Boot, Spring Security | Validation, business rules, JWT authorization |
| Persistence | PostgreSQL, Spring Data JPA, Flyway | Records and versioned schema migrations |
| Runtime | Docker Compose, Nginx | Local three-service development setup |

The backend uses feature packages and a controller → service → repository flow. API responses use DTOs rather than exposing JPA entities. Flyway migrations are in [`backend/src/main/resources/db/migration`](backend/src/main/resources/db/migration). The optional AI integrations sit behind `InspectionAnalysisProvider` in [`backend/src/main/java/com/municipality/inspection/scoring`](backend/src/main/java/com/municipality/inspection/scoring).

## Run locally with Docker

1. Install Docker with Compose.
2. Copy `.env.example` to `.env`.
3. In `.env`, set a unique `POSTGRES_PASSWORD` and a random `JWT_SECRET` of at least 32 characters. Do not commit `.env`.
4. Run:

```bash
docker compose up -d --build
docker compose ps
```

Open the public portal at <http://localhost:5173>, the API health check at <http://localhost:8080/actuator/health>, and local API documentation at <http://localhost:8080/swagger-ui.html>.

The default configuration does **not** create staff accounts or demo inspections. For a local walkthrough, set `DEV_BOOTSTRAP_ENABLED=true`, choose your own `DEV_ADMIN_EMAIL`, `DEV_ADMIN_PASSWORD`, `DEV_OFFICER_EMAIL`, and `DEV_OFFICER_PASSWORD`, then set `DEV_DEMO_DATA_ENABLED=true` if you want fictional sample records. Restart the services with `docker compose up -d --build`. These options are for the `dev` profile only; never enable them on a public deployment.

Stop without deleting the database volume:

```bash
docker compose down
```

## Development and tests

The Docker setup does not require a host Maven installation. For local backend development, install Java 21 and run the bundled Maven Wrapper:

```bash
./backend/mvnw -f backend/pom.xml verify
```

For local frontend development, use pnpm:

```bash
cd frontend
pnpm install
pnpm lint
pnpm build
pnpm dev
```

Backend tests cover domain logic, authorization, scoring and API behavior. PostgreSQL/Testcontainers integration tests run when Docker is available.

## Optional AI summaries

`AI_PROVIDER=DETERMINISTIC` is the default and needs no API key or network access. To try OpenRouter locally, place a personal key in the ignored `.env` file, set `AI_PROVIDER=OPENROUTER`, and keep `AI_MODEL=openrouter/free` or select another supported model. The application sends only shareable inspection details to the provider; private officer notes and credentials are excluded. External AI availability and pricing can change independently of this project.

## Security notes

Passwords are stored as BCrypt hashes. Staff APIs require role-based JWT authorization; the public API returns only approved fields. Access tokens are short-lived and refresh tokens are rotated. The default Compose configuration is for **local development**, not an internet-facing production installation. See [SECURITY.md](SECURITY.md) for deployment boundaries and responsible disclosure guidance.
