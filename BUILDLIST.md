# OnlineBookstore — Rebuild & TDD Buildlist

A phase-wise, **Test-Driven Development (TDD)** rebuild plan to turn the current `OnlineBookstore` prototype into a clean, polished, **beginner-to-intermediate** Advanced Java project that is genuinely resume- and interview-ready.

> **Scope Rule:** We are **not** building an enterprise platform or migrating to microservices. We are rebuilding the existing Servlet + JSP + JDBC app with solid fundamentals, a few complete core features, clean architecture, a lightweight REST API, and automated tests.

> **Status update (2026-12-24):** All phases implemented, including the DB phase. `UserDAO`, transactional `OrderDAO` (atomic stock/order/cart writes with rollback), and `BookDAO.findAllCategories` are real JDBC implementations with H2 integration tests (65 tests green), smoke-verified against a live MySQL 8 Docker container (`onlinebookstore-mysql`, schema+seed loaded, app `db.properties` wired — see README "Database via Docker"), and verified end-to-end on Tomcat 9 (Docker): browse/search → cart → register/login → checkout → orders + REST API, with screenshots in `docs/screenshots/`. Remaining manual item: interview practice (prep notes ready in INTERVIEW_PREP.md; screenshots complete — light/dark, cart, orders, login). Treat this note as the current source of truth; per-phase checkboxes below may lag.

---

## 1. Current State vs. Target State

| Area | Current (Broken / Minimal) | Target (Rebuilt & Polished) |
|---|---|---|
| Architecture | SQL scriptlets directly inside `index.jsp` & `Cart.jsp` | Layered MVC: `model` → `dao` → `service` → `controller` / `api` → `WEB-INF/views` |
| Database Access | `DriverManager` on every request, hardcoded `root`/`root`, no `try-with-resources` | `HikariCP` connection pool, externalized config, `try-with-resources`, `PreparedStatement` |
| Money Handling | `double` (floating-point precision bugs) | `BigDecimal` everywhere |
| HTTP Semantics | `CartServlet.doGet()` inserts into DB | `POST` + Post-Redirect-Get (PRG) for state changes |
| Security | Unescaped `<%= %>` (XSS), no validation, no auth | JSTL `<c:out>` escaping, input validation, BCrypt auth, Servlet `Filter` |
| Transactions | None (no checkout flow) | Atomic JDBC transaction (`setAutoCommit(false)` / `commit()` / `rollback()`) |
| REST API | None | Lightweight JSON endpoints (`/api/books`, `/api/cart`, `/api/orders`) via Servlets + Jackson |
| Testing | None | JUnit 5 + Mockito + H2 (MySQL mode) with TDD Red-Green-Refactor |
| Docs & Setup | No `schema.sql`, no `README.md` | `sql/schema.sql`, `sql/seed.sql`, Postman collection, clean `README.md` |

---

## 2. Target Project Structure

```text
OnlineBookstore/
├── pom.xml
├── README.md
├── BUILDLIST.md
├── sql/
│   ├── schema.sql
│   └── seed.sql
├── postman/
│   └── OnlineBookstore.postman_collection.json
└── src/
    ├── main/
    │   ├── java/com/bookstore/
    │   │   ├── config/
    │   │   │   └── DataSourceConfig.java       # HikariCP + env/properties config
    │   │   ├── model/
    │   │   │   ├── Book.java
    │   │   │   ├── CartItem.java
    │   │   │   ├── User.java
    │   │   │   ├── Order.java
    │   │   │   └── OrderItem.java
    │   │   ├── dto/
    │   │   │   ├── BookRequest.java
    │   │   │   ├── BookResponse.java
    │   │   │   ├── CartResponse.java
    │   │   │   └── ApiError.java
    │   │   ├── exception/
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   ├── ValidationException.java
    │   │   │   └── InsufficientStockException.java
    │   │   ├── dao/
    │   │   │   ├── BookDAO.java
    │   │   │   ├── CartDAO.java
    │   │   │   ├── UserDAO.java
    │   │   │   └── OrderDAO.java
    │   │   ├── service/
    │   │   │   ├── BookService.java
    │   │   │   ├── CartService.java
    │   │   │   ├── AuthService.java
    │   │   │   └── OrderService.java
    │   │   ├── filter/
    │   │   │   ├── CharacterEncodingFilter.java
    │   │   │   └── AuthFilter.java
    │   │   ├── controller/                     # MVC Servlets (forward to JSPs)
    │   │   │   ├── BookListServlet.java
    │   │   │   ├── CartServlet.java
    │   │   │   ├── AuthServlet.java
    │   │   │   └── CheckoutServlet.java
    │   │   └── api/                            # REST API Servlets (return JSON)
    │   │       ├── JsonUtil.java
    │   │       ├── BookApiServlet.java
    │   │       ├── CartApiServlet.java
    │   │       └── OrderApiServlet.java
    │   ├── resources/
    │   │   ├── db.properties.example
    │   │   └── logback.xml
    │   └── webapp/
    │       ├── assets/
    │       │   ├── css/style.css               # Shared light/dark theme styles
    │       │   └── js/theme.js                 # Shared theme toggle logic
    │       ├── META-INF/context.xml
    │       └── WEB-INF/
    │           ├── web.xml                     # Error pages, session config
    │           └── views/
    │               ├── fragments/
    │               │   ├── header.jsp
    │               │   └── footer.jsp
    │               ├── books.jsp
    │               ├── cart.jsp
    │               ├── login.jsp
    │               ├── register.jsp
    │               ├── checkout.jsp
    │               ├── orders.jsp
    │               └── error/
    │                   ├── 404.jsp
    │                   └── 500.jsp
    └── test/
        ├── java/com/bookstore/
        │   ├── dao/                            # Integration tests (H2 in MySQL mode)
        │   ├── service/                        # Unit tests (Mockito)
        │   ├── controller/                     # Servlet unit tests (Mockito)
        │   └── api/                            # REST JSON serialization & status tests
        └── resources/
            └── test-schema.sql
```

---

## 3. TDE Execution Loop (Follow in Every Phase)

For every task below:
1. **Red** — Write the JUnit 5 test first and run `mvn test`. Confirm it fails for the expected reason.
2. **Green** — Write the *minimum* clean production code needed to make the test pass.
3. **Refactor** — Clean up duplication, naming, resource handling, and edge cases while keeping tests green.

```powershell
# Run all tests
mvn test

# Run a single test class during TDD
mvn test -Dtest=BookServiceTest

# Build final WAR after all tests pass
mvn clean test package
```

---

## 4. Tech Stack & Dependencies to Add in `pom.xml`

- **Java**: `11` or `17` (upgrade from `1.8` if your installed JDK & Tomcat support it)
- **Servlet / JSP / JSTL**: `javax.servlet-api` (4.0.1, `provided`), `javax.servlet.jsp-api` (2.3.3, `provided`), `javax.servlet:jstl` (1.2)
- **Database & Pool**: `mysql-connector-j` (8.x), `com.zaxxer:HikariCP`
- **JSON (REST API)**: `com.fasterxml.jackson.core:jackson-databind` + `jackson-datatype-jsr310`
- **Password Hashing**: `org.mindrot:jbcrypt`
- **Logging**: `org.slf4j:slf4j-api` + `ch.qos.logback:logback-classic`
- **Testing**: `org.junit.jupiter:junit-jupiter` (5.x), `org.mockito:mockito-core`, `org.mockito:mockito-junit-jupiter`, `com.h2database:h2` (`test` scope)

---

## 5. Phase-Wise Buildlist

### Phase 0: Cleanup, Schema & Test Harness
**Goal:** Remove dead files, standardize configuration, define the database schema, and verify Maven runs JUnit 5 tests cleanly.

- [x] Remove unused NetBeans boilerplate: `src/main/resources/META-INF/persistence.xml` and `src/main/webapp/WEB-INF/beans.xml`.
- [x] Standardize context path casing (`OnlineBookstore`) in `pom.xml` and `META-INF/context.xml`.
- [x] Update `pom.xml` with the dependencies listed in Section 4 and configure `maven-surefire-plugin` for JUnit 5.
- [x] Create `sql/schema.sql` with tables:
  - `books` (`id`, `title`, `author`, `category`, `price DECIMAL(10,2)`, `stock INT`, `created_at`)
  - `users` (`id`, `name`, `email UNIQUE`, `password_hash`, `role`, `created_at`)
  - `cart_items` (`id`, `session_id`, `book_id FK`, `quantity INT`, `UNIQUE(session_id, book_id)`)
  - `orders` (`id`, `user_id FK`, `total_amount DECIMAL(10,2)`, `status`, `created_at`)
  - `order_items` (`id`, `order_id FK`, `book_id FK`, `quantity`, `unit_price DECIMAL(10,2)`)
- [x] Create `sql/seed.sql` with 8–12 sample books across 3–4 categories.
- [x] Create `src/test/resources/test-schema.sql` (H2-compatible version for DAO tests).
- [x] Create `src/main/resources/db.properties.example` (no real passwords in Git; support env vars `DB_URL`, `DB_USER`, `DB_PASSWORD`).
- [x] Create `src/main/resources/logback.xml` for clean console logging (replacing all `e.printStackTrace()`).
- [x] **Verification:** Run a smoke test (`SmokeTest.java`) with `mvn test` and confirm it passes.

---

### Phase 1: Models, Connection Pool & DAO Layer (TDD)
**Goal:** Replace `DBConnection.java` and unused `Book.java` with proper models, HikariCP pooling, and tested DAOs using `try-with-resources`.

- [x] **Models:**
  - [ ] Rebuild `Book` (`id`, `title`, `author`, `category`, `price` as `BigDecimal`, `stock`, getters/setters, `equals`/`hashCode`, `toString`).
  - [ ] Create `CartItem`, `User`, `Order`, `OrderItem`.
- [x] **Config:**
  - [ ] Write `DataSourceConfig.java` backed by `HikariCP` (accepts env vars → `db.properties` fallback; also supports injecting a test `DataSource` for H2).
  - [ ] Delete old `DBConnection.java`.
- [x] **BookDAO (TDD with H2):**
  - [ ] *Red:* Write `BookDAOTest` covering `findAll`, `findById` (found & not found), `searchAndFilter(query, category, limit, offset)`, `count`, `save`, `update`, `delete`.
  - [ ] *Green:* Implement `BookDAO` with `PreparedStatement` + `try-with-resources`.
  - [ ] *Refactor:* Extract `mapRowToBook(ResultSet rs)` helper to remove duplication.
- [x] **CartDAO (TDD with H2):**
  - [ ] *Red:* Write `CartDAOTest` covering `addOrIncrement(sessionId, bookId, qty)`, `findBySessionId(sessionId)`, `updateQuantity`, `removeItem`, `clearCart`, `countItems`.
  - [ ] *Green:* Implement `CartDAO` joining `cart_items` and `books`.
  - [ ] *Refactor:* Ensure quantity `<= 0` is handled cleanly and `Optional` is returned for missing rows.
- [x] **Verification:** `mvn test` passes all DAO integration tests on H2 without needing MySQL running.

---

### Phase 2: Service Layer & Validation (TDD)
**Goal:** Put all business rules, validation, and money calculations into testable services—independent of HTTP and SQL.

- [x] Create custom exceptions: `ResourceNotFoundException`, `ValidationException`, `InsufficientStockException`.
- [x] **BookService (TDD with Mockito):**
  - [ ] *Red:* Write `BookServiceTest` covering valid/invalid pagination, blank search normalization, `getBookById` throwing `ResourceNotFoundException`, `createBook` rejecting blank title or price `<= 0` or negative stock.
  - [ ] *Green:* Implement `BookService`.
- [x] **CartService (TDD with Mockito):**
  - [ ] *Red:* Write `CartServiceTest` covering:
    - Adding a valid book (checks stock availability).
    - Adding a non-existent book → `ResourceNotFoundException`.
    - Adding quantity `<= 0` → `ValidationException`.
    - Requesting more than available stock → `InsufficientStockException`.
    - Calculating total with `BigDecimal` (no floating-point drift, e.g., `19.99 * 3 = 59.97`).
    - Checking `isEmpty()` properly (works even if a book costs `0.00`).
  - [ ] *Green:* Implement `CartService`.
  - [ ] *Refactor:* Introduce clean `CartSummary` / `CartResponse` object holding `items`, `totalQuantity`, and `totalAmount`.
- [x] **Verification:** `mvn test` passes all service unit tests.

---

### Phase 3: Authentication, Password Hashing & Filters (TDD)
**Goal:** Add clean, secure user registration/login and protect private routes with Servlet Filters.

- [x] **UserDAO (TDD with H2):**
  - [ ] *Red:* Write `UserDAOTest` covering `save`, `findByEmail` (found/not found), duplicate email handling.
  - [ ] *Green:* Implement `UserDAO`.
- [x] **AuthService (TDD with Mockito):**
  - [ ] *Red:* Write `AuthServiceTest` covering:
    - Successful registration hashes password with **BCrypt** (never stores plain text).
    - Duplicate email → `ValidationException`.
    - Weak/blank password or invalid email → `ValidationException`.
    - Login succeeds with correct password, fails with wrong password or unknown email.
  - [ ] *Green:* Implement `AuthService`.
- [x] **Filters:**
  - [ ] Implement `CharacterEncodingFilter` (UTF-8 on all requests/responses).
  - [ ] Implement `AuthFilter` protecting `/checkout`, `/orders`, and `/api/orders/*` (redirects HTML requests to `/login`, returns `401` JSON for `/api/*` requests).
  - [ ] *Red/Green:* Write `AuthFilterTest` verifying unauthenticated vs. authenticated access for both page and API routes.
- [x] **Verification:** `mvn test` passes.

---

### Phase 4: Transactional Checkout & Orders (TDD)
**Goal:** Build the strongest interview talking point in the project—atomic order placement using JDBC transactions.

- [x] **OrderDAO & OrderService (TDD with H2):**
  - [ ] *Red:* Write `OrderServiceTest` covering:
    - Successful checkout: creates `orders` row, creates `order_items` rows, decrements `books.stock`, clears `cart_items`, returns `Order`.
    - Empty cart → `ValidationException` (no DB rows created).
    - Insufficient stock on the **2nd item** → `InsufficientStockException` AND **entire transaction rolls back** (no order created, 1st item's stock unchanged, cart intact).
    - `getOrdersByUser(userId)` returns user's order history.
  - [ ] *Green:* Implement `OrderDAO` + `OrderService.placeOrder(userId, sessionId)`:
    1. `conn.setAutoCommit(false)`
    2. Re-check and decrement stock atomically (`UPDATE books SET stock = stock - ? WHERE id = ? AND stock >= ?`)
    3. Insert order & order items
    4. Clear cart
    5. `conn.commit()` (or `conn.rollback()` on any exception)
    6. Restore `conn.setAutoCommit(true)` inside `finally` before returning connection to HikariCP pool
  - [ ] *Refactor:* Log transaction commit and rollback events clearly via SLF4J.
- [x] **Verification:** `mvn test` confirms rollback integrity on H2.

---

### Phase 5: MVC Servlets & Clean JSP/JSTL Views
**Goal:** Remove **all** Java scriptlets from JSPs, fix `GET`-based cart writes, extract shared CSS/JS, and wire up the full user flow.

- [x] **Shared Frontend Assets:**
  - [ ] Move repeated CSS from old `index.jsp` and `Cart.jsp` into `webapp/assets/css/style.css` (keep the existing light/dark theme variables).
  - [ ] Move theme toggle script into `webapp/assets/js/theme.js`.
  - [ ] Create `WEB-INF/views/fragments/header.jsp` (nav links, live cart count badge, login/logout) and `footer.jsp`.
- [x] **Controllers (TDD with Mockito-mocked `HttpServletRequest`/`Response`/`Session`):**
  - [ ] `BookListServlet` (`GET /books` and `/`): search, category filter, pagination → forwards to `WEB-INF/views/books.jsp`.
  - [ ] `CartServlet`:
    - `GET /cart` → forwards to `WEB-INF/views/cart.jsp`.
    - `POST /cart` (`action=add|update|remove|clear`) → updates cart via `CartService` → **redirects** to `/cart` (PRG pattern).
  - [ ] `AuthServlet` (`GET/POST /login`, `/register`, `POST /logout`) → regenerates session ID on login (prevents session fixation).
  - [ ] `CheckoutServlet` (`GET /checkout`, `POST /checkout`, `GET /orders`) → calls `OrderService.placeOrder()` and handles `InsufficientStockException` gracefully with a flash message.
- [x] **Views (Zero scriptlets — JSTL + EL only):**
  - [ ] `books.jsp` (search bar, category dropdown, book cards with stock badge, `<form method="post">` Add to Cart button, pagination links).
  - [ ] `cart.jsp` (quantity `+`/`-` or update form, remove button, clear cart, `BigDecimal` formatted total, Checkout button, proper empty-cart check).
  - [ ] `login.jsp`, `register.jsp`, `checkout.jsp`, `orders.jsp`.
  - [ ] `error/404.jsp` and `error/500.jsp`, registered in `WEB-INF/web.xml`.
- [x] Delete old root `index.jsp` and `Cart.jsp`.
- [x] **Verification:** Deploy WAR on Tomcat locally and click through: Browse → Search → Add to Cart → Update Qty → Register/Login → Checkout → Order History → Logout.

---

### Phase 6: Lightweight REST API Layer (Jackson)
**Goal:** Expose clean JSON endpoints reusing the exact same `Service` layer (no duplicated business logic).

- [x] Create `JsonUtil.java` (shared `ObjectMapper` + helper methods for writing JSON responses and `ApiError`).
- [x] Create DTOs: `BookRequest`, `BookResponse`, `CartResponse`, `ApiError`.
- [x] **BookApiServlet (`/api/books` and `/api/books/*`):**
  - [ ] `GET /api/books?q=&category=&page=&size=` → `200 OK`
  - [ ] `GET /api/books/{id}` → `200 OK` | `404 Not Found` | `400 Bad Request` (non-numeric id)
  - [ ] `POST /api/books` → `201 Created` | `400 Bad Request`
  - [ ] `PUT /api/books/{id}` → `200 OK` | `400` | `404`
  - [ ] `DELETE /api/books/{id}` → `204 No Content` | `404`
- [x] **CartApiServlet (`/api/cart` and `/api/cart/items/*`):**
  - [ ] `GET /api/cart` → `200 OK`
  - [ ] `POST /api/cart/items` → `201 Created` | `400` | `404` | `409 Conflict`
  - [ ] `PATCH /api/cart/items/{bookId}` → `200 OK` | `400` | `404` | `409`
  - [ ] `DELETE /api/cart/items/{bookId}` → `204 No Content` | `404`
- [x] **OrderApiServlet (`/api/orders`):**
  - [ ] `GET /api/orders` → `200 OK` | `401 Unauthorized`
  - [ ] `POST /api/orders` → `201 Created` | `401` | `409 Conflict` (out of stock)
- [x] **TDD Tests:** Write servlet unit tests verifying status codes, JSON structure, and structured `ApiError` responses for invalid/missing inputs.
- [x] Export a small Postman collection to `postman/OnlineBookstore.postman_collection.json`.

---

### Phase 7: Final Polish, Documentation & Interview Check
**Goal:** Make the repository look clean, professional, and easy for a recruiter to evaluate in 60 seconds.

- [x] Run `mvn clean test package` — zero failures, clean WAR build.
- [x] Check Git history/status: make sure no `db.properties`, passwords, `target/`, or IDE clutter are committed (add/verify `.gitignore`).
- [x] Write a crisp `README.md` containing:
  - One-line summary & feature list
  - Tech stack
  - Architecture diagram (MVC + shared Service layer for JSP & REST API)
  - Step-by-step local setup (`schema.sql`, `seed.sql`, env vars, Tomcat deploy)
  - REST API endpoint table
  - How to run tests (`mvn test`)
  - 2–3 screenshots (Bookstore light/dark, Cart, Orders)
- [ ] Practice explaining these 6 questions out loud using your own code:
  1. Why did you move SQL out of JSPs into DAO + Service layers?
  2. How does HikariCP improve over `DriverManager.getConnection()`?
  3. How do you ensure checkout never leaves stock and orders out of sync?
  4. Why `POST` + PRG instead of `GET` when adding to cart?
  5. How did you prevent SQL injection, XSS, and weak password storage?
  6. Why do your JSP pages and REST APIs share the same Service layer?

---

## 6. Definition of Done

- [x] Zero SQL statements or Java scriptlets (`<% %>`) in any JSP file.
- [x] Zero hardcoded database passwords in tracked files.
- [x] Zero `e.printStackTrace()` calls; all errors logged via SLF4J.
- [x] Zero `double` fields used for money; `BigDecimal` used end-to-end.
- [x] All state-changing HTTP actions use `POST` / `PUT` / `PATCH` / `DELETE` (never `GET`).
- [x] Full TDD suite (`mvn test`) passes cleanly with no external MySQL dependency.
- [x] `README.md`, `sql/schema.sql`, `sql/seed.sql`, and Postman collection are included.

---

## 7. Resume Bullet Draft (After Completion)

> **Online Bookstore Web Application** | *Java, Servlets, JSP/JSTL, JDBC, MySQL, HikariCP, Jackson, JUnit 5, Mockito*
> - Rebuilt a servlet-based bookstore using layered MVC architecture (DAO, Service, Controller, JSTL/EL views) with `HikariCP` connection pooling, `PreparedStatement` queries, and `BigDecimal` currency handling.
> - Implemented session-backed cart management, search/pagination, BCrypt authentication with Servlet `Filter` protection, and atomic checkout using JDBC transactions (`commit`/`rollback`).
> - Exposed RESTful JSON APIs (`/api/books`, `/api/cart`, `/api/orders`) reusing the core service layer, and developed unit/integration tests with JUnit 5, Mockito, and H2 using TDD.
