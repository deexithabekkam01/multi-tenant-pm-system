# Multi-Tenant SaaS Project Management System

A full-stack project management platform supporting multiple organizations with isolated organizational data.
Backend: Java 21, Spring Boot 4, Spring Data JPA, Spring Security, JWT, H2 (dev) / PostgreSQL.
Frontend: React 18, Vite, React Router.

## Project structure

```
pm-system/
├── backend/                      # Spring Boot application
│   ├── pom.xml
│   ├── src/main/java/com/saas/pm/backend/
│   │   ├── PmBackendApplication.java
│   │   ├── common/               # CurrentTenant, TenantContext, TenantFilter
│   │   ├── config/               # Security, JWT, CORS, exception handling, auditing
│   │   ├── controller/           # REST controllers (auth, organizations, projects, tasks)
│   │   ├── dto/                  # Request/response records
│   │   ├── model/                # JPA entities (Organization, User, Project, Task, ...)
│   │   ├── repository/           # Spring Data JPA repositories
│   │   └── service/              # Business services with tenant isolation
│   └── src/main/resources/
│       ├── application.properties            # dev (embedded H2)
│       └── application-postgresql.properties # PostgreSQL profile
├── frontend/                     # Vite + React dashboard
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   └── src/
│       ├── main.jsx
│       ├── index.css
│       ├── api.js
│       ├── context/AuthContext.jsx
│       └── App.jsx
└── README.md
```

## Backend

### Requirements
- Java 21+
- Maven (the project uses the standard Maven wrapper; `mvn` on PATH also works)

### Run (dev, embedded H2 — no database setup required)
```bash
cd backend
./mvnw spring-boot:run
# or: mvn spring-boot:run
```
The app starts on `http://localhost:8080`. The H2 console is at `/h2-console`.

### Run against PostgreSQL
```bash
cd backend
./mvnw spring-boot:run --spring.profiles.active=postgresql
```
Create the database and user first (see `application-postgresql.properties`):
```
CREATE DATABASE pm_db;
CREATE USER pm_user WITH PASSWORD '<your-password>';
GRANT ALL PRIVILEGES ON DATABASE pm_db TO pm_user;
```

### Build
```bash
./mvnw clean package
```

### Multi-tenancy
Every organization-scoped request must include the header `X-Organization-Id: <org-uuid>`.
Access is validated against the caller's membership, so tenant data never leaks across orgs.

## Frontend

### Requirements
- Node.js 18+

### Run
```bash
cd frontend
npm install
npm run dev        # http://localhost:5173 (proxies /api to localhost:8080)
npm run build      # production build
```

## Authentication
- `POST /auth/register` — register a user and create their first organization (returns JWT)
- `POST /auth/login` — login (returns JWT)
- `GET /auth/me` — current user (requires Bearer token)

Include the JWT as `Authorization: Bearer <token>` on authenticated requests.

## Organizations (tenant)
- `GET/POST /organizations` — list/create (create requires Bearer token)
- `GET/PUT/DELETE /organizations/{id}` — get/update/delete (owner only for delete)
- `GET/POST /organizations/{id}/members` — list/add members (admin/owner)
- `DELETE /organizations/{id}/members/{userId}` — remove member (admin/owner)

## Projects (scoped to organization via X-Organization-Id)
- `GET/POST /projects`
- `GET/PUT/DELETE /projects/{id}`

## Tasks (scoped to project's organization)
- `GET/POST /tasks?projectId=...`
- `GET/PUT/DELETE /tasks/{id}`

## Notes
- The backend and frontend are in separate folders under `pm-system/` so either can be
  moved or deployed independently.
- This is an MVP: passwords are hashed with BCrypt, JWTs are stateless HS256, and CORS
  is configured for `http://localhost:*`.
