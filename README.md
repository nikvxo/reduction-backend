# Reduction Backend

A Spring Boot REST API for managing pantry items and recipes, with optional recipe search through Spoonacular.

## Stack

- Java 21 and Spring Boot
- Spring Web and Spring Data JPA
- H2 for local development and tests; PostgreSQL in Docker Compose
- Maven Wrapper and Docker

## Requirements

- Java 21 for local development
- Docker and Docker Compose to run with PostgreSQL
- A Spoonacular API key only for recipe search

## Run locally

From this directory:

```bash
./mvnw test
./mvnw spring-boot:run
```

By default, the local app uses an in-memory H2 database. The test suite also uses H2 and does not require external services.

## Run with Docker Compose

```bash
SPOONACULAR_API_KEY=your-key docker compose up --build
```

The API listens on port `8080`; PostgreSQL listens on port `5432`. The Compose app connects to PostgreSQL using the `postgres` service name. Set `SPOONACULAR_API_KEY` if you want to use recipe search.

## API

Interactive API documentation is available at `http://localhost:8080/swagger-ui/index.html`; the OpenAPI JSON is at `http://localhost:8080/v3/api-docs`.

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/health` | Basic health check |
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
| `GET` | `/api/recipes/page?page=0&size=20&sort=name&direction=asc` | List a bounded recipe page |
| `GET` | `/api/recipes/{id}` | Get a recipe |
| `POST` | `/api/recipes` | Create a recipe |
| `DELETE` | `/api/recipes/{id}` | Delete a recipe |
| `GET` | `/api/spoonacular/search?ingredients=tomato,cheese&number=5` | Search Spoonacular by ingredients |

Pantry creation and updates require `name`, `quantity`, `unit`, and a non-expired `expirationDate` in `YYYY-MM-DD` format. Recipe creation requires `name`, `instructions`, `servings`, and at least one ingredient with a name and quantity.

Invalid pantry or recipe request bodies return HTTP `400` with a `fieldErrors` object keyed by request field (including nested ingredient fields).

Paginated routes use zero-based page numbers, default to 20 results, and cap page size at 100. Sort fields are allow-listed per resource; supported values are `name`, `expirationDate`, and `createdAt` for pantry items, and `name` and `createdAt` for recipes. Existing unpaginated list routes remain available for compatibility.

## Configuration

The application supports environment-based configuration:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SPRING_DATASOURCE_DRIVER_CLASS_NAME`
- `SPRING_JPA_HIBERNATE_DDL_AUTO`
- `SPOONACULAR_API_KEY`

The Spoonacular key is optional for other API functionality and is not committed to the repository.