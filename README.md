# Product Management Web API & Frontend

A full-stack **Product Management** application built with **Spring Boot 3 (Java 17)**, **PostgreSQL**, and **React (Vite + Bootstrap 5)**.

## Key Features & Architecture

- **Authentication & Authorization:** Stateless JWT Bearer authentication with `/api/auth/register` and `/api/auth/login`, BCrypt password hashing, and Spring Security 6 filter chain.
- **Product Management (CRUD) & Search:** Full Create, Read, Update, Delete, and dynamic Search/Filter by product `name` (case-insensitive substring) and price range (`minPrice`, `maxPrice`).
- **CQRS & Repository Pattern:**
  - Write operations go through `ProductCommandHandler` (`CreateProductCommand`, `UpdateProductCommand`, `DeleteProductCommand`).
  - Read operations go through `ProductQueryHandler` (`GetAllProductsQuery`, `GetProductByIdQuery`, `SearchProductsQuery`).
  - Data access is encapsulated behind `ProductRepository` (Spring Data JPA + `JpaSpecificationExecutor`) and `UserRepository`.
- **Asynchronous Processing:** All Auth and Product CQRS handlers run asynchronously via `@Async("productAsyncExecutor")` returning `CompletableFuture`, backed by a dedicated thread pool wrapped in `DelegatingSecurityContextAsyncTaskExecutor`.
- **Caching:** Frequently accessed read queries (`products_all`, `product_by_id`, `product_search`) are cached via **Caffeine** in-memory cache by default (with automatic cache eviction on every create/update/delete). An optional **Redis** profile (`--spring.profiles.active=redis`) is also included.
- **Validation, Logging & Exception Handling:**
  - Jakarta Bean Validation annotations on entities and request DTOs.
  - **Log4j2** (`log4j2-spring.xml`) with Console and RollingFile appenders (default Logback excluded).
  - Centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) returning consistent JSON errors with proper HTTP status codes (`400`, `401`, `403`, `404`, `409`, `500`).
- **Unit & Integration Tests:** JUnit 5 + Mockito + MockMvc + H2 integration tests verified by **JaCoCo** (`84.97%` instruction coverage, `82.96%` line coverage across 37 tests; build enforces `>= 60%`).
- **React Frontend:** Responsive Bootstrap 5 UI with Sign In / Register, product table, search & price range filters, and Add / Edit / Delete modals integrated with the backend API.

---

## Project Structure

```text
.
├── backend/                     # Spring Boot 3 (Java 17, Maven Wrapper)
│   ├── src/main/java/com/catalog/productapi/
│   │   ├── config/              # Async, Cache, CORS, OpenAPI, Security
│   │   ├── controller/          # AuthController, ProductController
│   │   ├── cqrs/                # Command handlers, Query handlers, Cache store
│   │   ├── dto/                 # ApiResponse, ErrorResponse, Auth & Product DTOs
│   │   ├── entity/              # Product, User
│   │   ├── exception/           # Custom exceptions & GlobalExceptionHandler
│   │   ├── repository/          # ProductRepository (JPA + Specifications), UserRepository
│   │   ├── security/            # JwtService, JwtAuthenticationFilter, CustomUserDetailsService
│   │   └── service/             # AuthService
│   └── src/test/                # Unit, Controller, and Integration tests
├── frontend/                    # React 18 + Vite + Bootstrap 5
└── docker-compose.yml           # Optional PostgreSQL 16 & Redis 7 helper
```

---

## Prerequisites

- **Java 17+** (Maven Wrapper `./mvnw` / `.\mvnw.cmd` is included—no global Maven installation required)
- **Node.js 18+** & **npm**
- **PostgreSQL 14+** running locally (or Docker via `docker-compose.yml`; an optional in-memory `h2` profile is also available)

---

## Local Setup (4 Steps)

### 1. Prepare PostgreSQL Database
Create a database named `product_management` in your local PostgreSQL instance (default credentials: `postgres` / `postgres`, or override via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`):

```sql
CREATE DATABASE product_management;
```

*(Alternatively, start PostgreSQL with Docker: `docker compose up -d postgres`, or skip PostgreSQL completely by passing `--spring.profiles.active=h2` in Step 2.)*

### 2. Start the Spring Boot Backend
From the `backend` directory:

- **Windows (PowerShell / CMD):**
  ```powershell
  cd backend
  .\mvnw.cmd spring-boot:run
  ```
- **Linux / macOS:**
  ```bash
  cd backend
  ./mvnw spring-boot:run
  ```

The API will run at `http://localhost:8080` and Swagger UI at `http://localhost:8080/swagger-ui.html`.

### 3. Install & Start the React Frontend
In a separate terminal from the `frontend` directory:

```bash
cd frontend
npm install
npm run dev
```

### 4. Open the Application
Visit `http://localhost:5173`, register a new user account, and start creating, searching, editing, and deleting products.

---

## Optional Profiles & Configuration

| Profile / Env Var | Purpose | Example |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Override local PostgreSQL connection | `DB_PASSWORD=mysecret` |
| `--spring.profiles.active=h2` | Run with zero external database (H2 in-memory + `/h2-console`) | `./mvnw spring-boot:run -Dspring-boot.run.profiles=h2` |
| `--spring.profiles.active=redis` | Switch caching backend from Caffeine to Redis (`localhost:6379`) | `docker compose --profile redis up -d` then run with `-Dspring-boot.run.profiles=redis` |
| `JWT_SECRET` | Base64-encoded 256-bit secret for signing JWTs | Override in production environments |

---

## API Endpoints

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a new user and receive a JWT token |
| `POST` | `/api/auth/login` | Public | Authenticate user and receive a JWT token |
| `GET` | `/api/products` | Bearer JWT | Retrieve all products (cached) |
| `GET` | `/api/products/{id}` | Bearer JWT | Retrieve a product by ID (cached) |
| `GET` | `/api/products/search` | Bearer JWT | Filter by optional `name`, `minPrice`, `maxPrice` (cached) |
| `POST` | `/api/products` | Bearer JWT | Create a new product (evicts product caches) |
| `PUT` | `/api/products/{id}` | Bearer JWT | Update an existing product (evicts product caches) |
| `DELETE` | `/api/products/{id}` | Bearer JWT | Delete a product by ID (evicts product caches) |

---

## Running Tests & Checking Code Coverage

Run the full test suite and JaCoCo coverage verification (`>= 60%` minimum enforced):

- **Windows:** `cd backend && .\mvnw.cmd clean verify`
- **Linux / macOS:** `cd backend && ./mvnw clean verify`

View the generated HTML coverage report at:
`backend/target/site/jacoco/index.html`

---

## Assumptions

1. **PostgreSQL as Primary Database:** Local PostgreSQL (`localhost:5432/product_management`) is configured as the default datasource with Hibernate `ddl-auto: update` so tables (`products`, `app_users`) are created automatically on startup without manual SQL migrations.
2. **User Table Naming:** The user entity is mapped to `app_users` instead of `user` because `user` is a reserved keyword in PostgreSQL.
3. **Product Model Compatibility:** `Product` exposes the exact required fields (`int id`, `String name`, `String description`, `BigDecimal price`, `Date createdAt`) with standard getters and setters, while request/response DTOs prevent over-posting and keep API contracts clean.
4. **Authentication Scope:** All authenticated users (`ROLE_USER`) can perform CRUD and search operations on products; registration issues an immediate JWT so users can use the application seamlessly right after signing up.
5. **Caching Strategy:** Caffeine in-memory caching is active by default so the application runs smoothly without requiring a Redis server, while an optional `redis` Spring profile is provided for distributed caching setups. All product caches are evicted on write mutations (`POST`, `PUT`, `DELETE`) to guarantee consistency.
6. **Development Defaults:** Default database credentials and JWT secret in `application.yml` are intended strictly for local development and should be overridden via environment variables in production.
