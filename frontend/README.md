# Finance Advisor Frontend

Quick start:

1. Install dependencies

```bash
cd frontend
npm install
```

2. Run development server (Angular CLI required)

```bash
npx ng serve --open
```

Notes:
- Backend expected at `http://localhost:8080`.
- Tailwind is referenced in `src/styles.css`; run the standard Tailwind setup if you want full utility processing.

Docker (optional): build and run both services with Docker Compose

```bash
# from project root
docker-compose up --build
```

Frontend will be available at `http://localhost:4200` and backend at `http://localhost:8080`.
