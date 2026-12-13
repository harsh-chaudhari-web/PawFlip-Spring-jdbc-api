Here is a highly professional, "markup-coded" `README.md` using proper Markdown features: **badges**, **emojis**, **syntax highlighting**, and **clean tables**. 

This will make your GitHub repository look like a professional, production-ready backend project. 

Copy everything inside the box below and replace the contents of your `README.md` file:

```markdown
# 🐾 PawFlip API

![Java](https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=java)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-brightgreen?style=for-the-badge&logo=spring)
![Spring JDBC](https://img.shields.io/badge/Spring_JDBC-JdbcTemplate-6DB33F?style=for-the-badge&logo=spring)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?style=for-the-badge&logo=mysql)

> REST backend for the **PawFlip** memory-match Android game. Handles player accounts, cloud game history, statistics, and a global leaderboard.

---

## 🚀 Tech Stack

- **Language:** Java 17
- **Framework:** Spring Boot 3.5
- **Database:** MySQL 8 & Spring JDBC (`JdbcTemplate`)
- **Security:** BCrypt, Token-based Auth (Bearer)
- **Validation:** Bean Validation

---

## 📂 Project Structure

```text
src/main/java/com/pawflip/api
├── PawflipApiApplication.java   # Entry point (scheduling enabled)
├── config/        # PasswordConfig (BCrypt), WebConfig (auth interceptor)
├── controller/    # Auth, Player, Game, Leaderboard, Health
├── service/       # Business rules and result validation
├── dao/           # SQL with JdbcTemplate
├── dto/           # Request/Response records + ApiResponse envelope
├── model/         # Player, GameResult, Difficulty
├── security/      # AuthInterceptor (Bearer token), TokenService
├── exception/     # GlobalExceptionHandler (uniform JSON errors)
└── task/          # SessionCleanupTask (deletes expired sessions hourly)

src/main/resources
├── application.properties
└── schema.sql     # Auto-creates tables on startup
```

---

## ⚙️ Local Setup

1. Install **JDK 17+** and **MySQL 8**, and ensure MySQL is running.
2. Update `src/main/resources/application.properties` with your MySQL credentials (defaults to `root` / `admin`), or set the `DB_USERNAME` / `DB_PASSWORD` environment variables.
3. Run `PawflipApiApplication`. The `pawflip` database and its tables are created automatically.
4. Visit `http://localhost:8081/api/health`. You should see `"database":"Connected"`.

### 🦅 Importing into Eclipse
1. **File → Import… → Maven → Existing Maven Projects → Next**.
2. Browse to the `pawflip-api` folder (containing `pom.xml`).
3. Click **Finish** and wait for dependencies to download.
4. *If you see red errors:* Right-click project → **Maven → Update Project… → Force Update of Snapshots/Releases**.
5. Set JDK: **Window → Preferences → Java → Installed JREs** (ensure JDK 17 is selected). 
6. Run: Right-click `PawflipApiApplication.java` → **Run As → Java Application**.

---

## 🔐 Authentication

Send the generated token in the headers for protected endpoints:

```http
Authorization: Bearer <your_token_here>
```

> Tokens last for **7 days**. Only a SHA-256 hash of the token is stored in the database.

### Standard Response Format
```json
// Success
{ "success": true,  "message": "Login successful", "data": { ... } }

// Error
{ "success": false, "message": "Validation failed", "errors": { "email": "Invalid email" } }
```

---

## 🛠️ API Endpoints

| Method | Path | Auth | Description |
| :--- | :--- | :---: | :--- |
| `GET` | `/api/health` | ❌ | Server and database status |
| `POST` | `/api/auth/register` | ❌ | Create a new account |
| `POST` | `/api/auth/login` | ❌ | Authenticate and get token |
| `POST` | `/api/auth/logout` | ✅ | Invalidate current token |
| `GET` | `/api/players/me` | ✅ | Get user profile |
| `PATCH` | `/api/players/me` | ✅ | Change username |
| `GET` | `/api/players/me/stats` | ✅ | Get stats and best games |
| `DELETE` | `/api/players/me/stats` | ✅ | Reset statistics |
| `POST` | `/api/games` | ✅ | Submit a completed game |
| `GET` | `/api/games` | ✅ | Get user game history |
| `GET` | `/api/leaderboard` | ❌ | Global top players |

---

## 📝 Example Requests (cURL)

**1. Register a User**
```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"Harsh\",\"email\":\"harsh@example.com\",\"password\":\"secret123\"}"
```

**2. Submit a Game**
```bash
curl -X POST http://localhost:8081/api/games \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your_token>" \
  -d "{\"difficulty\":\"EASY\",\"score\":580,\"moves\":8,\"matchedPairs\":6,\"elapsedSeconds\":42}"
```

**3. Fetch Global Leaderboard**
```bash
curl "http://localhost:8081/api/leaderboard?difficulty=EASY&limit=10"
```

---

## 🎮 Connecting the Android App

- **Emulator:** Set the base URL to `http://10.0.2.2:8081/api/`
- **Real Device:** Set the base URL to `http://<your-PC-IPv4>:8081/api/` (Ensure port `8081` is allowed through Windows Firewall).
- **Requirements:** Ensure the Android app has `INTERNET` permission and `android:usesCleartextTraffic="true"` (or a network security config) for plain HTTP traffic.

---

## 👨‍💻 Author

**Harsh Chaudhari**  
*MCA Mini Project - Spring JDBC REST API*  
[GitHub Profile](https://github.com/harsh-chaudhari-web)