# PawFlip API

REST backend for the PawFlip memory-match Android game: player accounts, cloud game history, statistics and a global leaderboard.

**Stack:** Java 17 · Spring Boot 3.5 · Spring JDBC (`JdbcTemplate`) · MySQL 8 · Bean Validation · BCrypt

## Project structure

```
src/main/java/com/pawflip/api
├── PawflipApiApplication.java   entry point (scheduling enabled)
├── config/        PasswordConfig (BCrypt), WebConfig (auth interceptor, enum converter)
├── controller/    Auth, Player, Game, Leaderboard, Health
├── service/       business rules and result validation
├── dao/           SQL with JdbcTemplate
├── dto/           request/response records + ApiResponse envelope
├── model/         Player, GameResult, Difficulty
├── security/      AuthInterceptor (Bearer token), TokenService
├── exception/     GlobalExceptionHandler (uniform JSON errors)
└── task/          SessionCleanupTask (deletes expired sessions hourly)
src/main/resources
├── application.properties
└── schema.sql     creates the tables automatically on start-up
```

## Setup

1. Install **JDK 17+** and **MySQL 8** and make sure MySQL is running.
2. Edit `src/main/resources/application.properties` if your MySQL user/password is not `root` / `admin`
   (or set the `DB_USERNAME` / `DB_PASSWORD` environment variables).
3. Run `PawflipApiApplication`. The `pawflip` database and its tables are created automatically.
4. Open <http://localhost:8081/api/health>. You should see `"database":"Connected"`.

## Open in Eclipse

1. **File → Import… → Maven → Existing Maven Projects → Next**.
2. **Root Directory → Browse…** and select the extracted `pawflip-api` folder (the one that contains `pom.xml`).
3. Make sure `/pom.xml` is ticked, then click **Finish**. Wait for "Building workspace" / dependency download to finish (bottom-right progress bar; needs internet the first time).
4. If you see a red error mark: right-click the project → **Maven → Update Project… → Force Update of Snapshots/Releases → OK**.
5. Check the JDK: **Window → Preferences → Java → Installed JREs** must list a JDK 17 or newer. If not, **Add… → Standard VM** and point to the JDK folder.
   Then right-click the project → **Properties → Java Build Path → Libraries**, select the JRE System Library → **Edit** → choose **JavaSE-17**.
6. Run: open `src/main/java/com/pawflip/api/PawflipApiApplication.java` → right-click → **Run As → Java Application**.
   Console should end with `Started PawflipApiApplication … Tomcat started on port 8081`.
7. Tests: right-click the project → **Run As → JUnit Test** (uses an in-memory H2 database; MySQL not needed).

## Authentication

`POST /api/auth/login` returns a token. Send it on protected endpoints:

```
Authorization: Bearer <token>
```

Tokens last 7 days (`pawflip.auth.token-validity-days`). Only a SHA-256 hash of the token is stored.

## Response format

```json
{ "success": true,  "message": "Login successful", "data": { ... } }
{ "success": false, "message": "Validation failed", "errors": { "email": "Email must be a valid email address" } }
```

## Endpoints

| Method | Path | Auth | Description |
|---|---|:-:|---|
| GET | `/api/health` | – | Server and database status (503 if DB down) |
| POST | `/api/auth/register` | – | Create account → 201 |
| POST | `/api/auth/login` | – | Get token |
| POST | `/api/auth/logout` | ✔ | Invalidate current token |
| GET | `/api/players/me` | ✔ | Profile |
| PATCH | `/api/players/me` | ✔ | Change username |
| GET | `/api/players/me/stats` | ✔ | Totals, high scores and best game per difficulty |
| DELETE | `/api/players/me/stats` | ✔ | Reset statistics (delete own games) |
| POST | `/api/games` | ✔ | Submit a completed game → 201 (200 if already submitted) |
| GET | `/api/games?difficulty=&limit=` | ✔ | Own game history, newest first (default 20, max 100) |
| GET | `/api/leaderboard?difficulty=EASY&limit=10` | – | Global top players, best game each (default 10, max 50) |

`difficulty` is `EASY`, `MEDIUM` or `HARD` (case-insensitive).

### Request bodies

Register
```json
{ "username": "Janhvi", "email": "janhvi@example.com", "password": "secret123" }
```
Username: 3–50 characters (letters, digits, `.`, `_`, `-`). Password: 8–72 characters.

Login
```json
{ "email": "janhvi@example.com", "password": "secret123" }
```

Update profile
```json
{ "username": "PawMaster" }
```

Submit game (fields match the app's `GameResult`)
```json
{
  "clientResultId": "6f1c2a4e-9b1d-4c1a-8e2f-3b5d7a9c0e11",
  "difficulty": "MEDIUM",
  "score": 770,
  "moves": 11,
  "matchedPairs": 8,
  "elapsedSeconds": 64,
  "playedAt": 1765400000000
}
```
- `clientResultId` (optional): the app's UUID; resubmitting the same id does not create a duplicate.
- `playedAt` (optional): epoch milliseconds; defaults to server time.

### Result validation

The server rejects results the game cannot produce (same rules as the app):

- `matchedPairs` must equal the difficulty's pairs (EASY 6, MEDIUM 8, HARD 10). Only completed games are stored.
- `moves ≥ matchedPairs`.
- `score` is a multiple of 10 between `max(0, pairs×100 − 10×(moves − pairs))` and `pairs×100`.

Accuracy = matchedPairs / moves × 100. Stars: 3 at ≥ 60 %, 2 at ≥ 40 %, otherwise 1.
Leaderboard order: score ↓, moves ↑, time ↑, most recent first.

## Quick test with curl

```bash
curl -X POST http://localhost:8081/api/auth/register -H "Content-Type: application/json" \
     -d "{\"username\":\"janhvi\",\"email\":\"janhvi@example.com\",\"password\":\"secret123\"}"

curl -X POST http://localhost:8081/api/auth/login -H "Content-Type: application/json" \
     -d "{\"email\":\"janhvi@example.com\",\"password\":\"secret123\"}"

curl -X POST http://localhost:8081/api/games -H "Content-Type: application/json" \
     -H "Authorization: Bearer <token>" \
     -d "{\"difficulty\":\"EASY\",\"score\":580,\"moves\":8,\"matchedPairs\":6,\"elapsedSeconds\":42}"

curl "http://localhost:8081/api/leaderboard?difficulty=EASY"
```

## Calling from the Android app

- Emulator → `http://10.0.2.2:8081/api/`
- Real phone on the same Wi-Fi → `http://<your PC's IPv4>:8081/api/` (allow port 8081 in Windows Firewall)
- The app needs `<uses-permission android:name="android.permission.INTERNET"/>` and, for plain HTTP, `android:usesCleartextTraffic="true"` (or a network security config).
