# Interview Prep — The 6 Questions (with code pointers)

Read each answer out loud once, pointing at the file named. Every claim below is true of this codebase as committed.

> **30-second pitch:** “I rebuilt a servlet/JSP bookstore prototype into a layered MVC app: HikariCP pooling, DAO → Service → Servlet layers, JSTL views with zero scriptlets, BCrypt auth with a servlet filter, atomic JDBC checkout, and a Jackson REST API reusing the same services — 65 JUnit/Mockito/H2 tests, TDD throughout.”

## 1. Why move SQL out of JSPs into DAO + Service layers?

**Before:** `index.jsp` ran `Statement.executeQuery("SELECT * FROM books")` inside a scriptlet, printed rows with unescaped `<%= %>`. Untestable, SQL-injectable, and every page duplicated connection code.

**Now:** `dao/BookDAO` owns all SQL (`PreparedStatement`, try-with-resources, one `mapRow` helper); `service/BookService` owns rules (pagination clamping, blank-filter normalization, validation); controllers only read params and forward. JSPs contain zero scriptlets — JSTL `<c:out>` + EL only (`WEB-INF/views/books.jsp`).
*Proof:* DAO tests run on H2 (`BookDAOTest`), service tests mock the DAO (`BookServiceTest`) — impossible when SQL lived in the page.

## 2. How does HikariCP improve over `DriverManager.getConnection()`?

**Before:** `DBConnection` loaded the driver and opened a brand-new physical connection per request, with hardcoded `root/root` and `e.printStackTrace()`.

**Now:** `config/DataSourceConfig` lazily builds one HikariCP pool (double-checked locking), reads `DB_URL/DB_USER/DB_PASSWORD` env vars first, falls back to gitignored `db.properties`. Pooling reuses validated connections instead of paying TCP + auth + session setup per request, and bounds concurrency via `db.pool.maxSize`.
*War story worth telling:* under Tomcat, Hikari's SPI lookup (`DriverManager.getDriver`) can't see `WEB-INF/lib` jars and threw “No suitable driver” — fixed by setting `driverClassName("com.mysql.cj.jdbc.Driver")` explicitly. We found it via a live 500 in the Tomcat log.

## 3. How do you ensure checkout never leaves stock and orders out of sync?

`dao/OrderDAO.createOrderAtomically` uses **one connection for everything**: `setAutoCommit(false)` → per item, conditional `UPDATE books SET stock = stock - ? WHERE id = ? AND stock >= ?` (0 rows updated ⇒ `InsufficientStockException`) → insert `orders` + `order_items` → clear `cart_items` → `commit()`. Any exception triggers `rollbackQuietly()` and the `finally` block restores `setAutoCommit(true)` before the connection returns to the pool.
`OrderService` also pre-validates (empty cart, quantity vs. stock) so bad requests fail fast — but the DAO re-check inside the transaction is what makes it race-safe.
*Proof:* `OrderDAOTest` — second item out of stock ⇒ exception **and** first item's stock unchanged, no order row, cart intact.

## 4. Why POST + PRG instead of GET when adding to cart?

The old `CartServlet.doGet` inserted into the DB on a plain link (`CartServlet?book_id=1`) — refreshes, browser prefetch, or a crawler re-add items, and GET is supposed to be safe/idempotent. Now `controller/CartServlet`: `GET /cart` only renders; `POST /cart` with `action=add|update|remove|clear` mutates, flashes a message, then **redirects** to `/cart` (Post-Redirect-Get) — refreshing the result page re-sends a harmless GET. The REST API follows the same discipline with REST verbs (`POST/PATCH/DELETE /api/cart/...`) mapped to proper status codes (201/200/204, 409 on out-of-stock).

## 5. How did you prevent SQL injection, XSS, and weak passwords?

- **SQLi:** every query is a `PreparedStatement` with bound parameters (`BookDAO.appendFilterClause` appends `?` placeholders, never user text). SQL keywords in input are data, not syntax.
- **XSS:** all user/DB data reaches JSPs through `<c:out>` (titles, names) and `fn:escapeXml` in form values (search box); money via `<fmt:formatNumber>`. No scriptlets, no `<%= %>`.
- **Passwords:** `AuthService` hashes with BCrypt (`BCrypt.hashpw(pw, BCrypt.gensalt())`); only `password_hash` is stored. Login errors are deliberately generic (“Invalid email or password”). `AuthFilter` guards `/checkout`, `/orders`, `/api/orders/*` (redirect for pages, 401 JSON for API), a `CharacterEncodingFilter` forces UTF-8, and login regenerates the session id (`changeSessionId`, anti-fixation) while `CartService.migrateCart` carries the anonymous cart into the new session.

## 6. Why do JSP pages and REST APIs share the same Service layer?

One business logic, two transports. Web controllers (`controller/*`) call `BookService/CartService/OrderService` and forward to JSPs or flash+redirect; API servlets (`api/*`) call the **same** services and serialize DTOs (`BookResponse.fromBook`, `CartResponse.fromSummary`) via `JsonUtil`. Transport concerns stay at the edges: the API layer maps exceptions to HTTP (`ValidationException→400`, `ResourceNotFoundException→404`, `InsufficientStockException→409`), the web layer maps them to flash messages. Fix a stock rule once and both UIs inherit it — the E2E run proved it by adding via API and seeing the item in the web cart.

## Likely follow-ups

- **Why `BigDecimal` for money?** `double` drifts (`19.99 × 3`); prices are `DECIMAL(10,2)` end-to-end (`CartDAOTest`/service test assert `59.97` exactly).
- **Why H2 tests without MySQL?** H2 in MySQL compatibility mode (`TestDatabaseHelper`) runs the identical DAOs in milliseconds in CI; the same DAOs were then smoke-verified against real MySQL 8 in Docker.
- **Why is the cart in the DB keyed by session?** Survives requests/restarts better than `HttpSession` attributes and is queryable/joinable with `books` for live prices/stock (`CartDAO.findBySessionId`); trade-off: needs migration on session regeneration (done, tested).
- **Why manual PATCH dispatch?** `javax` Servlet 4.0 `HttpServlet` has no `doPatch` (arrived in Servlet 6/`jakarta`), so `CartApiServlet.service()` routes PATCH itself.
