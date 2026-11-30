# Personal Finance Tracker

[![CI](https://github.com/ANKIT-LAHIRI/Personal-Finance-Tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/ANKIT-LAHIRI/Personal-Finance-Tracker/actions/workflows/ci.yml)
![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)
![License: MIT](https://img.shields.io/badge/license-MIT-blue)

A full-stack income and expense tracker. The backend is a **Spring Boot REST API** using **Spring Data JPA (Hibernate)**;
the frontend is a small HTML/CSS/JavaScript page served by the same app.

![Dashboard showing monthly income, expenses, balance, spending by category and the transaction list](docs/screenshot.png)

## Features

- **CRUD REST API** for transactions: `GET`, `POST`, `PUT`, `DELETE`, with proper status codes (201 + `Location`, 204, 400, 404)
- **Monthly view**: filter by month (`?month=2025-11`) using a Spring Data JPA derived query
- **Summary**: total income, expenses, balance and spending per category, built with Java Streams and Collectors
- **Validation**: Bean Validation on request DTOs (`@NotBlank`, `@Positive`, `@Digits`, ...)
- **Exception handling**: one `@RestControllerAdvice` turns validation failures, missing IDs and bad input into RFC 7807 problem-details responses
- **Correct money handling**: `BigDecimal` stored as `numeric(12,2)`, never `double`
- **Two databases**: H2 in memory with demo data by default; PostgreSQL with one profile, or Docker Compose
- **Tested**: 21 JUnit 5 tests (Mockito, MockMvc, `@DataJpaTest`, `@SpringBootTest`), run by GitHub Actions on H2 and PostgreSQL
- **API docs**: Swagger UI, plus a Postman collection in [`postman/`](postman)

## Tech stack

Java 17 · Spring Boot 3.5 (Web, Data JPA, Validation) · Hibernate · H2 · PostgreSQL · Maven ·
JUnit 5 · Mockito · springdoc-openapi · Docker · GitHub Actions · HTML, CSS, JavaScript

## Architecture

```
Browser: static/index.html + js/app.js
        │  JSON over HTTP
        ▼
TransactionController   @RestController: routes, @Valid, status codes
        ▼
TransactionService      @Service, @Transactional: business rules and the summary
        ▼
TransactionRepository   JpaRepository: derived queries + one JPQL query
        ▼
H2 (default) or PostgreSQL (profile "postgres")

GlobalExceptionHandler  @RestControllerAdvice: exceptions → problem-details JSON
```

## API

| Method | Endpoint | Description | Responses |
|---|---|---|---|
| GET | `/api/transactions?month=YYYY-MM` | List transactions, newest first (month is optional) | 200, 400 |
| GET | `/api/transactions/{id}` | Get one transaction | 200, 404 |
| POST | `/api/transactions` | Create a transaction | 201 + `Location`, 400 |
| PUT | `/api/transactions/{id}` | Update a transaction | 200, 400, 404 |
| DELETE | `/api/transactions/{id}` | Delete a transaction | 204, 404 |
| GET | `/api/transactions/summary?month=YYYY-MM` | Income, expenses, balance, spending by category | 200, 400 |
| GET | `/api/transactions/categories` | Categories already used (for autocomplete) | 200 |

Create a transaction:

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{"title": "Groceries", "amount": 450.75, "type": "EXPENSE", "date": "2025-11-04", "category": "Food"}'
```

`date` is optional (defaults to today). If a field is invalid, the API answers `400 Bad Request` with every problem listed:

```json
{
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "errors": {
    "title": "Title is required",
    "amount": "Amount must be greater than 0",
    "type": "Type is required (INCOME or EXPENSE)"
  }
}
```

## Run it

You need Java 17 or newer. Maven is not required: the project includes the Maven Wrapper.

```bash
git clone https://github.com/ANKIT-LAHIRI/Personal-Finance-Tracker.git
cd Personal-Finance-Tracker
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Then open:

- App: http://localhost:8080 (demo data is loaded into H2 automatically)
- Swagger UI: http://localhost:8080/swagger-ui.html
- H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:financedb`, user `sa`, no password)

### With PostgreSQL

Using Docker Compose (starts PostgreSQL 16 and the app):

```bash
docker compose up --build
```

Or against your own PostgreSQL database:

```bash
SPRING_PROFILES_ACTIVE=postgres \
DB_URL=jdbc:postgresql://localhost:5432/financedb DB_USERNAME=finance DB_PASSWORD=finance \
./mvnw spring-boot:run
```

## Tests

```bash
./mvnw test
```

| Test class | Kind | What it checks |
|---|---|---|
| `TransactionServiceTest` | Unit test (Mockito) | Totals, grouping by category, default date, not-found errors |
| `TransactionControllerTest` | Web layer (`@WebMvcTest`) | Status codes, `Location` header, validation messages, problem details |
| `TransactionRepositoryTest` | JPA (`@DataJpaTest`) | Date-range derived query, JPQL categories query, timestamps |
| `TransactionApiIntegrationTest` | Full stack (`@SpringBootTest`) | Create → read → update → delete, month filter, summary, OpenAPI docs |
| `SampleDataTest` | Full stack | Demo data loads with the default settings |

GitHub Actions runs on every push and pull request:

1. All 21 tests on H2, then the packaged jar is started and its UI, Swagger UI and H2 console are checked
2. The API integration tests again against a real PostgreSQL 16 database
3. `docker compose up` with a request through the running containers

## Project structure

```
src/main/java/com/ankit/finance
├── FinanceApplication.java
├── controller/   TransactionController
├── service/      TransactionService
├── repository/   TransactionRepository
├── model/        Transaction (JPA entity), TxnType
├── dto/          TransactionRequest, TransactionResponse, SummaryResponse
└── exception/    GlobalExceptionHandler, TransactionNotFoundException
src/main/resources
├── application.properties            H2 settings (default)
├── application-postgres.properties   PostgreSQL profile
├── data.sql                          demo data, H2 only
└── static/                           index.html, css/, js/
src/test/java/com/ankit/finance       unit, web, JPA and integration tests
postman/                              Postman collection
```

## Design decisions

- **`BigDecimal` for money.** `double` cannot store values like 0.1 exactly, so totals drift. `BigDecimal` with a `numeric(12,2)` column keeps every rupee and paisa exact.
- **DTOs instead of exposing the entity.** Clients cannot set `id` or timestamps, and the validation rules live on the request object.
- **Updates use dirty checking.** The service loads the entity inside a `@Transactional` method and changes its fields; Hibernate writes the `UPDATE` when the transaction commits, so no `save()` call is needed.
- **Read-only transactions by default.** The service is `@Transactional(readOnly = true)`; only the methods that write override it.
- **One error format.** Validation failures, missing IDs and malformed input all come back as problem-details JSON, so the frontend handles them the same way.
- **Safe rendering.** The frontend inserts user text with `textContent`, never `innerHTML`, so a title like `<script>` is shown as text.

## License

[MIT](LICENSE)

Built by **Ankit Lahiri**, B.Tech CSE 2026 · [GitHub](https://github.com/ANKIT-LAHIRI) · [LinkedIn](https://www.linkedin.com/in/ankit-lahiri-9944b8322)
