# OnlineBookstore

A layered-MVC online bookstore built with Servlets, JSP/JSTL, JDBC and MySQL — featuring a session-backed cart, BCrypt authentication, atomic checkout, and a REST JSON API that shares the same service layer as the web UI.

## Features

- Browse, search, category-filter and paginate the catalog (light/dark theme)
- Session-backed cart: add / update quantity / remove / clear (POST + redirect)
- Register & login with BCrypt-hashed passwords; protected checkout & orders routes
- Checkout with stock validation, order history
- REST API: `/api/books`, `/api/cart`, `/api/orders` (Jackson JSON, structured `ApiError` responses)
- HikariCP connection pooling, `PreparedStatement` everywhere, `BigDecimal` money handling
- JUnit 5 + Mockito unit tests and H2 (MySQL-mode) DAO integration tests — `mvn test` needs no running MySQL

## Tech stack

Java 17 · Servlet 4.0 / JSP / JSTL 1.2 (Tomcat 9) · JDBC · MySQL 8 · HikariCP · Jackson · BCrypt (jBCrypt) · SLF4J/Logback · JUnit 5 · Mockito · H2 (tests) · Maven

## Architecture

```text
Browser ──► controller/* (Servlets) ──┐
                                      ├─► service/* ──► dao/* ──► DataSourceConfig (HikariCP) ──► MySQL
API clients ► api/* (JSON Servlets) ──┘        │
                    views (JSP/JSTL) ◄─────────┘   (web UI only)
Filters: CharacterEncodingFilter (UTF-8) · AuthFilter (protects /checkout, /orders, /api/orders/*)
```

The JSP pages and the REST API call the **same** `BookService` / `CartService` / `OrderService` layer, so business rules (validation, stock checks, `BigDecimal` totals) exist in exactly one place.

## Local setup

Full step-by-step instructions (tool installs, env vars, Tomcat deploy, troubleshooting) are in **[SETUP.md](SETUP.md)**. Summary:

1. JDK 17 + Maven + Tomcat **9** (not 10+ — this app uses `javax.*`) + MySQL 8
2. Create the database/user and load the schema + seed data:

   ```sql
   CREATE DATABASE bookstore CHARACTER SET utf8mb4;
   CREATE USER 'bookstore_user'@'localhost' IDENTIFIED BY 'your_strong_password';
   GRANT ALL PRIVILEGES ON bookstore.* TO 'bookstore_user'@'localhost';
   ```

   ```powershell
   mysql -u bookstore_user -p bookstore < sql/schema.sql
   mysql -u bookstore_user -p bookstore < sql/seed.sql
   ```

3. Configure credentials — environment variables win over `db.properties`:

   ```powershell
   $env:DB_URL="jdbc:mysql://localhost:3306/bookstore?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
   $env:DB_USER="bookstore_user"
   $env:DB_PASSWORD="your_strong_password"
   ```

   (or copy `src/main/resources/db.properties.example` to `db.properties` — never commit it)
4. Build and deploy:

   ```powershell
   mvn clean test package
   # copy target\OnlineBookstore.war to TOMCAT_HOME\webapps\, start Tomcat, open http://localhost:8080/OnlineBookstore/
   ```

## Running the tests

```powershell
mvn test
```

DAO tests run against an in-memory H2 database in MySQL compatibility mode, so no MySQL/Tomcat is needed.

## REST API

| Method | Endpoint | Notes |
|---|---|---|
| GET | `/api/books?q=&category=&page=&size=` | Search/filter/paginate |
| GET | `/api/books/{id}` | `404` if missing, `400` if id is non-numeric |
| POST | `/api/books` | `201` created, `400` invalid payload |
| PUT | `/api/books/{id}` | `200` / `400` / `404` |
| DELETE | `/api/books/{id}` | `204` / `404` |
| GET | `/api/cart` | Current session cart with totals |
| POST | `/api/cart/items` | `201`; `400` invalid, `404` unknown book, `409` out of stock |
| PATCH | `/api/cart/items/{bookId}` | Update quantity (`0` removes) |
| DELETE | `/api/cart/items/{bookId}` | `204` / `404` |
| GET | `/api/orders` | Logged-in user's orders (`401` if anonymous) |
| POST | `/api/orders` | Places order from cart (`201`, `409` out of stock) |

Errors always return `{"status": <code>, "message": "..."}`. A ready-made [Postman collection](postman/OnlineBookstore.postman_collection.json) is included.

## Project status

Development (Phases 0–7 of [BUILDLIST.md](BUILDLIST.md)) is complete except the deferred DB implementations: `UserDAO` and `OrderDAO` JDBC bodies, `BookDAO.findAllCategories`, their H2 integration tests, and live MySQL wiring — these are stubbed with `UnsupportedOperationException` and marked `DEFERRED` in code. Screenshots will be added once the DB phase is wired and the app can run against MySQL.
