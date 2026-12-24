# Environment, Installation & Setup Guide

This guide covers everything needed to set up your local development environment, install required tools, configure environment variables, and run both **automated tests** and the **web application**.

---

## 1. Prerequisites & Recommended Versions

| Tool | Required Version | Why / Notes |
|---|---|---|
| **Java (JDK)** | JDK 11 or JDK 17 (LTS) | Project compiles with Java 11/17 (upgraded from 1.8). Make sure `JAVA_HOME` points to the JDK, not a JRE. |
| **Apache Maven** | 3.8+ | Builds the `.war` file and runs JUnit 5 tests (`mvn test`). |
| **Apache Tomcat** | **9.0.x** | **Important:** This project uses `javax.servlet-api` (Servlet 4.0). Tomcat 10+ uses `jakarta.servlet` and will fail with `NoClassDefFoundError` unless dependencies are migrated. |
| **MySQL Server** | 8.0.x | Primary relational database for local/production runs (`mysql-connector-java` 8.0.33). |
| **IDE** | IntelliJ IDEA / NetBeans / VS Code | Any Java IDE with Maven support. |
| **API Client** | Postman or `curl` | For testing Phase 6 REST endpoints (`/api/books`, `/api/cart`, `/api/orders`). |

> **Note for TDD (`mvn test`):** DAO tests use an **H2 in-memory database** in MySQL mode, so `mvn test` works **without** starting MySQL or Tomcat.

---

## 2. Installing Tools (Windows)

You can install via official installers or `winget` in PowerShell:

```powershell
# 1. JDK 17 (Eclipse Temurin)
winget install EclipseAdoptium.Temurin.17.JDK

# 2. Apache Maven
winget install Apache.Maven

# 3. MySQL 8
winget install Oracle.MySQL
```

For **Apache Tomcat 9**:
1. Download the **64-bit Windows zip** (Tomcat 9.0.x) from [tomcat.apache.org](https://tomcat.apache.org/download-90.cgi).
2. Extract it to a clean path with no spaces, e.g., `C:\tools\apache-tomcat-9.0.xx`.

### Verify Installations
Open a new PowerShell window and run:

```powershell
java -version
javac -version
mvn -version
mysql --version
```

If `java` or `mvn` is not recognized, set your Windows Environment Variables:
- `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-17...`
- `MAVEN_HOME` = `C:\Program Files\Apache\maven-...`
- Add `%JAVA_HOME%\bin` and `%MAVEN_HOME%\bin` to your user `Path`.

---

## 3. Environment Configuration (`dev` vs `test`)

### Never Hardcode Credentials
Do **not** put real MySQL passwords in Java files or commit `db.properties` to Git.

The application reads database settings in this priority order:
1. **Environment variables** (recommended)
2. **`src/main/resources/db.properties`** (ignored by Git via `.gitignore`)

### Option A: Set Environment Variables (PowerShell - Current Session)
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/bookstore?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USER="bookstore_user"
$env:DB_PASSWORD="your_strong_password"
```

To persist them on Windows across restarts:
```powershell
setx DB_URL "jdbc:mysql://localhost:3306/bookstore?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
setx DB_USER "bookstore_user"
setx DB_PASSWORD "your_strong_password"
```
*(Restart your terminal/IDE after running `setx`.)*

### Option B: Local `db.properties` File
Copy the example file and fill in your local credentials:
```powershell
Copy-Item src\main\resources\db.properties.example src\main\resources\db.properties
```
Example `db.properties`:
```properties
db.url=jdbc:mysql://localhost:3306/bookstore?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=bookstore_user
db.password=your_strong_password
db.pool.maxSize=10
```

---

## 4. Database Setup (MySQL)

1. Start the MySQL service (if not already running):
   ```powershell
   net start MySQL80
   ```
2. Log in to MySQL as `root`:
   ```powershell
   mysql -u root -p
   ```
3. Create the database and dedicated user:
   ```sql
   CREATE DATABASE IF NOT EXISTS bookstore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER IF NOT EXISTS 'bookstore_user'@'localhost' IDENTIFIED BY 'your_strong_password';
   GRANT ALL PRIVILEGES ON bookstore.* TO 'bookstore_user'@'localhost';
   FLUSH PRIVILEGES;
   EXIT;
   ```
4. Run the schema and seed scripts (created in Phase 0):
   ```powershell
   mysql -u bookstore_user -p bookstore < sql/schema.sql
   mysql -u bookstore_user -p bookstore < sql/seed.sql
   ```

---

## 5. Build, Test & Run

### Run TDD Test Suite (No MySQL / Tomcat Needed)
```powershell
mvn test
```

### Build the WAR Package
```powershell
mvn clean test package
```
This outputs `target/OnlineBookstore.war` (or `OnlineBookstore-1.0-SNAPSHOT.war`).

### Deploy to Tomcat 9
1. Copy the built WAR to Tomcat's `webapps` folder as `OnlineBookstore.war`:
   ```powershell
   Copy-Item target\OnlineBookstore-*.war C:\tools\apache-tomcat-9.0.xx\webapps\OnlineBookstore.war
   ```
2. Start Tomcat:
   ```powershell
   C:\tools\apache-tomcat-9.0.xx\bin\startup.bat
   ```
3. Open in your browser:
   - **Web App:** `http://localhost:8080/OnlineBookstore/`
   - **REST API:** `http://localhost:8080/OnlineBookstore/api/books`
4. Stop Tomcat when done:
   ```powershell
   C:\tools\apache-tomcat-9.0.xx\bin\shutdown.bat
   ```

---

## 6. Common Troubleshooting

| Problem | Likely Cause | Fix |
|---|---|---|
| `NoClassDefFoundError: javax/servlet/http/HttpServlet` | Using **Tomcat 10 or 11** | Switch to **Tomcat 9.0.x** (Tomcat 10+ changed `javax.*` to `jakarta.*`). |
| `Public Key Retrieval is not allowed` | MySQL 8 caching_sha2_password | Include `allowPublicKeyRetrieval=true&useSSL=false` in `DB_URL`. |
| `Port 8080 already in use` | Another Tomcat/service is running | Stop the existing process or change `<Connector port="8080" .../>` in Tomcat's `conf/server.xml`. |
| `Access denied for user` | Missing env vars or wrong `db.properties` | Verify `$env:DB_USER` / `$env:DB_PASSWORD` or `db.properties` values match MySQL. |
| `mvn` builds with wrong Java version | `JAVA_HOME` points to old JDK | Point `JAVA_HOME` to JDK 11/17 and restart terminal/IDE. |
