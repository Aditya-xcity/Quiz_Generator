# TopicWise — Quiz Generator

TopicWise ("Intelligent Question Generation and Evaluation System") is a web app that generates multiple-choice quizzes for a topic you type in. Questions come from Google Gemini when an API key is configured, and from a built-in offline question bank otherwise. The UI always tells you which source was used.

## Features (as implemented)

- Topic-based quiz generation with difficulty-sorted questions and a post-answer explanation.
- Gemini AI generation (optional) with automatic fallback to an offline question bank (Java, algorithms, databases, cloud/web, general engineering).
- Login / register (in-memory users; roles `ADMIN` and `STUDENT`).
- Admin page: generate shareable quiz links for a topic, list links, view a leaderboard.
- Score submission and leaderboard (in memory).

## Technology stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.2.3 (Web, Actuator), Maven, Lombok |
| Frontend | Plain HTML, CSS, JavaScript (no framework) |
| AI | Google Gemini API (`gemini-2.5-flash`), optional |
| Data | In-memory only (see [Database](#database)) |

## Architecture

```
Browser (frontend/, :5500) --HTTP/JSON--> Spring Boot (backend/, :8080)
                                            ├─ AuthController / AuthService      (in-memory users)
                                            ├─ AdminController / AdminService    (links, scores, leaderboard; in memory)
                                            └─ QuizController
                                                 └─ QuestionBankService
                                                      ├─ ExternalQuizFetcherService ──> Gemini API (if key set)
                                                      └─ offline question bank (fallback)
```

Quiz responses include `source` (`gemini` or `offline`) and, for offline results, a `notice` explaining why. The frontend shows that notice above the quiz.

## Repository structure

```
Quiz_Generator/
├── README.md
├── .gitignore
├── start-backend.bat / start-frontend.bat   (optional Windows helpers)
├── backend/
│   ├── pom.xml
│   ├── config/
│   │   ├── secrets.example.properties       (committed template)
│   │   └── secrets.properties               (private, git-ignored, you create it)
│   └── src/{main,test}/
├── frontend/   index, login, dashboard, quiz, admin .html + css/ + js/
└── database/schema.sql
```

Java package names (`com.byteforce.topicwise`) are unchanged from the original project.

## Prerequisites

- **Java 17 (JDK)** — e.g. [Eclipse Temurin 17](https://adoptium.net/). Verify: `java -version`. Set `JAVA_HOME` to the JDK folder if Maven picks another version.
- **Maven 3.9+** — download from [maven.apache.org](https://maven.apache.org/download.cgi), unzip, add its `bin` folder to `PATH`. Verify: `mvn -v`.
- **Python 3** (only to serve the frontend; any static file server works).
- A **Gemini API key** (optional) from [Google AI Studio](https://aistudio.google.com/app/apikey).

## Configure your Gemini API key

The key is never stored in source control. The backend reads `gemini.api.key` with this precedence (highest first):

1. `GEMINI_API_KEY` environment variable
2. `backend/config/secrets.properties` (loaded only when the backend is started **from the `backend/` directory**)
3. Not set → offline questions only (the app still works)

Option A — local file (Windows CMD):

```cmd
copy backend\config\secrets.example.properties backend\config\secrets.properties
notepad backend\config\secrets.properties
```

Replace `YOUR_GEMINI_API_KEY` with your key. This file is git-ignored.

Option B — environment variable (current CMD window only):

```cmd
set GEMINI_API_KEY=your-key-here
```

Restart the backend after changing the key.

## Run

Backend:

```cmd
cd backend
mvn clean package
mvn spring-boot:run
```

Frontend (second CMD window):

```cmd
cd frontend
python -m http.server 5500
```

Or use `start-backend.bat` and `start-frontend.bat` from the repo root.

| What | URL |
|---|---|
| Frontend | http://localhost:5500 |
| Backend API | http://localhost:8080/api |
| Health check | http://localhost:8080/actuator/health (expect `{"status":"UP"}`) |

The frontend JavaScript calls the backend at `http://localhost:8080/api`, so keep the backend on port 8080.

Demo accounts built into `AuthService`: `admin` / `admin123` (admin) and `student` / `pass`.

Run tests: `cd backend && mvn clean test`.

## Database

**MySQL is not required.** The backend has no JDBC/JPA dependency; users, quiz links and scores live in memory and are lost on restart. `database/schema.sql` is a MySQL schema kept from the original project but is not used by the current code.

## Troubleshooting

- **"Showing offline questions" notice** — no key configured, or the key was rejected. The notice states which (invalid/revoked key = HTTP 401/403, rate limit = 429, service error = 5xx, network failure).
- **Key not picked up** — start the backend from the `backend/` directory, or use `GEMINI_API_KEY`; restart after changes.
- **Port 8080 or 5500 in use** — `netstat -ano | findstr :8080`, then identify the process before stopping it.
- **`mvn` uses the wrong Java** — check `mvn -v`; set `JAVA_HOME` to your JDK 17 folder.
- **Frontend cannot reach backend** — confirm the health URL above responds.

## Security considerations

- The original repository committed a Gemini API key (later reported as leaked and revoked). It was removed from the current files but **still exists in the git history**. History was not rewritten; the original owner must make sure that key is revoked and never reuse it.
- Never commit `backend/config/secrets.properties` or `.env` files. The config directory is outside `src/`, so it is not packaged into the JAR.
- The key is sent to Google in a request header, not in the URL, and is never logged or shown in error messages.
- Known limitations of the original design, not changed here: passwords are stored and compared in plain text and the login response echoes the user object including the password; admin endpoints have no authentication; registration accepts the `ADMIN` role; CORS allows any origin. Do not deploy this publicly as is.

## Contributing

1. Branch from `main` (`git checkout -b feature/your-change`).
2. Keep changes small; run `cd backend && mvn clean test` before opening a pull request.
3. Never commit secrets or build output (`target/`).

## Attribution

Original project code was committed to the repository by GitHub user `kharolapiyush` (package namespace `com.byteforce`, app name TopicWise). This fork contains repair and cleanup changes only. The repository contains no license file, so no license is granted here; ask the original author before reuse.
