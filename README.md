# Reduction Backend

Spring Boot REST API for pantry and recipe management.

## Current stack
- Spring Boot
- Spring Web
- Spring Data JPA
- PostgreSQL
- Docker Compose for a reproducible local PostgreSQL stack

## What works now
- Health endpoint at `GET /api/health`
- Pantry CRUD endpoints
- Recipe CRUD endpoints
- Global error handler for API errors
- Basic request validation in the service layer

## Local run
If your machine has Java installed:

```bash
cd reduction-backend
bash ./mvnw test
bash ./mvnw spring-boot:run
```

## Docker run

```bash
cd reduction-backend
SPOONACULAR_API_KEY=your-key docker compose up --build
```

This starts:
- PostgreSQL on `5432`
- the Spring Boot API on `8080`

Inside Docker, the app connects to Postgres with host `postgres`.

## Config model

The app reads datasource, JPA, Redis, and Spoonacular settings from environment variables with local defaults.

Useful variables:
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SPRING_JPA_HIBERNATE_DDL_AUTO`
- `SPOONACULAR_API_KEY`

The Spoonacular key has no checked-in fallback. The integration endpoint returns an upstream error until
`SPOONACULAR_API_KEY` is configured.
