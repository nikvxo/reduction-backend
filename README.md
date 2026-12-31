# Reduction Backend

[![CI](https://github.com/nikvxo/reduction-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/nikvxo/reduction-backend/actions/workflows/ci.yml)

A Spring Boot REST API for managing pantry items and recipes, with optional recipe search through Spoonacular.

## Features

- User registration and login with short-lived JWT bearer tokens
- User-isolated pantry and recipe CRUD, pagination, and validation
- Recipe recommendations ranked by pantry ingredient matches
- Versioned Flyway migrations for H2 and PostgreSQL
- Docker Compose setup and automated build, test, and container smoke checks

## Stack

- Java 21 and Spring Boot
- Spring Web and Spring Data JPA
- H2 for local development and tests; PostgreSQL in Docker Compose
- Flyway-managed database schema migrations
- Maven Wrapper and Docker

## Architecture

The API uses controllers for HTTP handling, services for business logic, and Spring Data repositories for persistence. Spring Security validates JWTs before protected requests reach the controllers. Flyway applies schema changes; Hibernate validates mappings against the migrated schema.

```mermaid
flowchart LR
    Client -->|Bearer JWT / REST| API[Spring Boot API]
    API --> Security[Spring Security]
    API --> Services[Pantry and recipe services]
    Services --> Repositories[Spring Data JPA]
    Repositories --> Database[(H2 or PostgreSQL)]
    Flyway --> Database
    Services -. optional search .-> Spoonacular
```

## Requirements

- Java 21 for local development
- Docker and Docker Compose to run with PostgreSQL
- A Spoonacular API key only for recipe search

## Run locally

From this directory:

```bash
./mvnw test
JWT_SECRET="$(openssl rand -base64 48)" ./mvnw spring-boot:run
```

By default, the local app uses an in-memory H2 database. Set `JWT_SECRET` to a private random value of at least 32 UTF-8 bytes before starting the app. Flyway creates the schema from the versioned SQL migrations in `src/main/resources/db/migration`; Hibernate validates the schema without modifying it. Most tests use H2 and do not require external services. A Testcontainers integration test additionally starts PostgreSQL to verify the migration and JPA persistence; it runs automatically when Docker is available and is skipped when Docker is unavailable.

## Run with Docker Compose

```bash
POSTGRES_PASSWORD=choose-a-local-password JWT_SECRET="$(openssl rand -base64 48)" docker compose up --build
```

The API listens on port `8080`; PostgreSQL listens on port `5432`. The Compose app connects to PostgreSQL using the `postgres` service name. `POSTGRES_PASSWORD` is required and is used by both the database and application. Set `SPOONACULAR_API_KEY` as an environment variable if you want to use recipe search.

On startup, Flyway applies pending migrations and Hibernate checks that the database schema matches the entities. Existing databases created by an earlier version are baselined at version 1 and validated; new databases run all migrations. The first account registered after the ownership migration claims existing unowned pantry items and recipes.

## API

Interactive API documentation is available at `http://localhost:8080/swagger-ui/index.html`; the OpenAPI JSON is at `http://localhost:8080/v3/api-docs`.

Register with `POST /api/auth/register` or log in with `POST /api/auth/login`, sending `{"email":"you@example.com","password":"at-least-8-characters"}`. Both return a short-lived bearer access token; include it as `Authorization: Bearer <accessToken>` on API requests. Email addresses are case-insensitive. Pantry and recipe data is private to its owner; accessing another account's resource returns `404`. Health checks and API documentation remain public.

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/health` | Basic health check |
| `POST` | `/api/auth/register` | Register and receive a bearer token |
| `POST` | `/api/auth/login` | Authenticate and receive a bearer token |
| `GET` | `/actuator/health` | Application health status |
| `GET` | `/actuator/health/readiness` | Readiness probe for deployment platforms |
| `GET` | `/api/pantry` | List pantry items |
| `GET` | `/api/pantry/page?page=0&size=20&sort=expirationDate&direction=asc` | List a bounded pantry page |
| `GET` | `/api/pantry/{id}` | Get a pantry item |
| `POST` | `/api/pantry` | Create a pantry item |
| `PUT` | `/api/pantry/{id}` | Update a pantry item |
| `DELETE` | `/api/pantry/{id}` | Delete a pantry item |
| `GET` | `/api/pantry/expiring?days=7` | Find items expiring soon |
| `GET` | `/api/pantry/expired` | List expired items |
| `GET` | `/api/recipes` | List recipes |
| `GET` | `/api/recipes/recommendations` | Recommend saved recipes based on pantry ingredients |
| `GET` | `/api/recipes/page?page=0&size=20&sort=name&direction=asc` | List a bounded recipe page |
| `GET` | `/api/recipes/{id}` | Get a recipe |
| `POST` | `/api/recipes` | Create a recipe |
| `PUT` | `/api/recipes/{id}` | Update a recipe and replace its ingredients |
| `DELETE` | `/api/recipes/{id}` | Delete a recipe |
| `GET` | `/api/spoonacular/search?ingredients=tomato,cheese&number=5` | Search Spoonacular by ingredients |

Pantry creation and updates require `name`, `quantity`, `unit`, and a non-expired `expirationDate` in `YYYY-MM-DD` format. Recipe creation requires `name`, `instructions`, `servings`, and at least one ingredient with a name and quantity.

Invalid pantry or recipe request bodies return HTTP `400` with a `fieldErrors` object keyed by request field (including nested ingredient fields).

Paginated routes use zero-based page numbers, default to 20 results, and cap page size at 100. Sort fields are allow-listed per resource; supported values are `name`, `expirationDate`, and `createdAt` for pantry items, and `name` and `createdAt` for recipes. Existing unpaginated list routes remain available for compatibility.

Recipe recommendations use case-insensitive, trimmed exact ingredient-name matches against the authenticated user's pantry. Results with at least one matched ingredient are ranked by match percentage and include the matched and missing ingredient names.

## Configuration

The application supports environment-based configuration:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SPRING_DATASOURCE_DRIVER_CLASS_NAME`
- `POSTGRES_PASSWORD` (required by Docker Compose)
- `SPOONACULAR_API_KEY`
- `JWT_SECRET` (required; at least 32 UTF-8 bytes)
- `JWT_ACCESS_TOKEN_TTL_SECONDS` (optional; defaults to 900)

The local H2 database is the default outside Docker Compose. In Docker Compose, use a unique local database password and do not commit it; the Spoonacular key is optional for other API functionality.
