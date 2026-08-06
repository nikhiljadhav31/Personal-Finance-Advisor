# Finance Advisor

A Spring Boot backend and Angular frontend for personal finance management: user authentication, categories, income, expenses, budgets, and savings goals.

## What's Included

- Spring Boot 3.2.3 REST API
- Spring Data JPA for persistence (H2 for local dev, MySQL for Docker)
- Spring Security with JWT authentication delivered in an httpOnly cookie (CSRF-protected)
- Validation on request DTOs
- Angular 16 standalone-component frontend in `frontend/`

## Configuration

All secrets and environment-specific values come from environment variables — nothing sensitive is committed.

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `JWT_SECRET` | yes (except `dev` profile) | — | HMAC signing key, **at least 32 characters**. The app refuses to start without it. |
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` / `SPRING_DATASOURCE_DRIVER` | no | in-memory H2 | Database connection |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:4200` | Comma-separated allowlist |
| `JWT_EXPIRATION_MS` | no | `86400000` | Token lifetime |
| `JWT_COOKIE_SECURE` | no | `false` | Set to `true` when serving over HTTPS |
| `JWT_COOKIE_SAME_SITE` | no | `Lax` | SameSite attribute of the session cookie |

Generate a secret with `openssl rand -base64 48`.

## Running the Backend

Local development with H2 (the `dev` profile supplies an insecure throwaway JWT secret):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Any other environment must supply a real secret:

```bash
JWT_SECRET="$(openssl rand -base64 48)" ./mvnw spring-boot:run
```

The API is available at `http://localhost:8080`. Run the tests with `./mvnw test`.

## Running the Frontend

```bash
cd frontend
npm install
npm start
```

The dev server proxies `/api` to `http://localhost:8080` (see `proxy.conf.json`), so the frontend never hardcodes a backend host.

## Docker Compose

```bash
cp .env.example .env   # then fill in the values
docker compose up --build
```

Frontend at `http://localhost:4200` (nginx, which proxies `/api` to the backend), backend at `http://localhost:8080`, MySQL at `mysql:3306`.

## Authentication

The access token is issued as an `httpOnly`, `SameSite` session cookie, so JavaScript can never read it:

- `POST /api/auth/login` / `POST /api/auth/register` — set the cookie; the body returns only the user.
- `GET /api/auth/me` — the caller's user, or 401 when the cookie is missing/expired. The frontend uses this to restore a session.
- `POST /api/auth/refresh` — mints a new cookie for an active session.
- `POST /api/auth/logout` — expires the cookie.

Because the credential is a cookie, the API enables CSRF protection: Spring sets a readable `XSRF-TOKEN` cookie and Angular's `HttpClient` echoes it back as `X-XSRF-TOKEN`. Non-browser clients may still send `Authorization: Bearer <token>` instead.

Compose defaults to `JWT_COOKIE_SECURE=false` for plain HTTP; set it to `true` behind TLS.
