# Entreprise Chat

Entreprise Chat is a hands-on practice project for learning and applying backend engineering concepts with Spring Boot.

The project is intended to practice:

- Testing Spring services and their behavior.
- Building a continuous integration workflow with GitHub Actions.
- Dockerizing services and running a multi-service application with Docker Compose.
- Designing consistent exception handling and API error responses.
- Practicing and building mastery of core Spring and Spring Boot concepts.

## Project overview

The backend is organized as independent services:

| Service | Responsibility | Service port |
| --- | --- | --- |
| Gateway | Routes API and WebSocket traffic to backend services | `8080` |
| Auth | Signup, login, token refresh, and token validation | `8081` |
| User | User profiles and user search | `8082` |
| Chat | Conversations, membership, and messages | `8083` |
| Notification | Notifications and user-related events | `8084` |

PostgreSQL stores service data in separate databases, and RabbitMQ supports messaging between services. Docker Compose builds and runs the backend services and their dependencies.

The React/Vite frontend is run locally and proxies API and WebSocket requests through the gateway. It is not a Docker Compose service.

Only the gateway is published to the host; the other backend service ports are available within the Compose network.

## Requirements

- Docker Desktop with Docker Compose.
- JDK 21 (for running or testing services outside Docker).
- Node.js and npm (for the frontend).

## Run the backend

From the repository root, create a local environment file from the example:

```powershell
Copy-Item .env.example .env
```

Replace the placeholder values in `.env` with local development values, especially the JWT secret, internal shared secret, database credentials, and RabbitMQ credentials. Keep `.env` local; do not commit secrets.

Build and start the backend:

```powershell
docker compose up --build
```

The API gateway is available at `http://localhost:8080`. Stop the services with `Ctrl+C`, or run `docker compose down` from another terminal.

## Run the frontend

The frontend lives in `frontend/` and runs outside Docker Compose:

```powershell
Set-Location frontend
npm.cmd install
npm.cmd run dev
```

Open the URL printed by Vite. Its development server proxies `/api` and `/ws` to the gateway. See [frontend/README.md](frontend/README.md) for local frontend details.

## Run tests

Each backend service has its own Maven wrapper. Run a service's tests from its directory, for example:

```powershell
Set-Location services\chat_service
.\mvnw.cmd clean test
```

Use the corresponding service directory for `auth_service`, `user_service`, `gateway_service`, or `notification_service`.

The GitHub Actions workflow runs `clean test` for all five backend services on pushes and pull requests targeting `main`.

## Project structure

```text
services/
  auth_service/
  chat_service/
  gateway_service/
  notification_service/
  user_service/
frontend/
docker/
docker-compose.yml
```
