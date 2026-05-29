# Finance Advisor Backend

A simplified Spring Boot backend for personal finance management. This project includes user authentication, categories, income, expense, budget, and savings goal management.

## What’s Included

- Spring Boot 3.2.3 REST API
- Spring Data JPA for persistence
- Spring Security with JWT authentication
- Validation on request DTOs
- MySQL support
- Clean entity and controller structure
- Simple static frontend scaffold in `frontend/`

## Removed AI Features

This version is intentionally simple: there is no AI advice feature or external AI API integration.

## Running the Backend

1. Create and configure your MySQL database, or use Docker Compose to start MySQL automatically.
2. Update `src/main/resources/application.properties` with your DB connection details if not using Docker.
3. Run the backend with:

```bash
./mvnw spring-boot:run
```

To run MySQL with Docker Compose:

```bash
docker-compose up --build
```

If you use Docker Compose, the service will start MySQL at `mysql:3306` and the backend at `localhost:8080`.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

4. The API will be available at `http://localhost:8080`.

## Frontend Scaffold

A simple static frontend is available in `frontend/`.

- Open `frontend/index.html` in a browser, or serve it with a simple static server.
- The frontend uses JWT auth and reads/writes categories, incomes, and expenses.

Docker & Running Both Services

- A `docker-compose.yml` is included to build and run both services together.

```bash
# from repo root
docker-compose up --build
```

- Frontend served at `http://localhost:4200` (nginx), backend at `http://localhost:8080`.

Environment / JWT Secret

- The backend uses JWT. Ensure `app.jwt.secret` and `app.jwt.expiration` are set in `src/main/resources/application.properties` or provided as environment variables in production. Example `application.properties` entries:

```
app.jwt.secret=your-very-secret-key
app.jwt.expiration=86400000
```

## Notes

- CORS is enabled in the backend so the static frontend can call the API.
- The backend build is verified with `./mvnw -DskipTests package`.
