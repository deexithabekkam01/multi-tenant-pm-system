# Multi-Tenant SaaS Project Management System

A full-stack project management platform supporting multiple organizations with isolated organizational data. Built as a portfolio project demonstrating Spring Boot, React, JWT authentication, role-based access control, and database-driven multi-tenancy.

**Status:** MVP — core features implemented and tested (31 backend tests passing).

---

## 📸 Screenshots

> Add screenshots here to make your project stand out:
> * Login / Register page
> * Organization dashboard
> * Project list view
> * Task board view
> * Organization members management

Example layout (replace with your own images):

```markdown
| Login | Dashboard |
|-------|-----------|
| ![Login](./screenshots/login.png) | ![Dashboard](./screenshots/dashboard.png) |
```

---

## 🚀 Features

**Authentication & Authorization**
* User registration with automatic organization creation
* JWT-based stateless authentication (HS256)
* BCrypt password hashing
* Role-based access control: OWNER, ADMIN, MEMBER

**Multi-Tenancy (Organization Isolation)**
* Every request to organization-scoped endpoints requires an `X-Organization-Id` header
* Tenant membership is validated on every request — data never leaks across organizations
* Users can belong to multiple organizations with different roles per organization

**Organizations**
* Create, view, update, and delete organizations (OWNER/ADMIN for update; OWNER only for delete)
* Invite members with role assignment (OWNER can add ADMIN/MEMBER; ADMIN can add MEMBER only)
* Remove members with role-based restrictions

**Projects**
* Create, view, update, and delete projects scoped to an organization
* Project fields: name, code (e.g. "WEB"), description, status (ACTIVE/ON_HOLD/ARCHIVED)

**Tasks**
* Create, view, update, and delete tasks scoped to a project's organization
* Task fields: title, description, status (TODO/IN_PROGRESS/DONE/CLOSED), priority (LOW/MEDIUM/HIGH/URGENT), assignee, due date
* Assignees must belong to the same organization as the project

**Security**
* Invalid or expired JWTs are rejected (401)
* Unauthorized organization access returns 403
* Missing resources return 404
* Unexpected errors return 500 without exposing stack traces
* Spring Boot in-memory credentials are disabled — JWT is the only authentication path

---

## 🛠️ Tech Stack

**Backend**
* Java 21
* Spring Boot 4
* Spring Data JPA (Hibernate)
* Spring Security
* JWT (custom HS256 implementation, no external JWT library)
* H2 database (embedded, for development)
* PostgreSQL (profile available, not yet tested against a live instance)
* Maven

**Frontend**
* React 18
* Vite
* React Router DOM

**Testing**
* JUnit 5 + Spring Boot Test
* 31 backend tests passing (registration, login, password hashing, role permissions, cross-organization isolation, tenant context cleanup)

---

## 📁 Project Structure

```
pm-system/
├── backend/                         # Spring Boot application
│   ├── pom.xml
│   ├── mvnw                         # Maven wrapper
│   ├── src/main/java/com/saas/pm/backend/
│   │   ├── PmBackendApplication.java
│   │   ├── common/                  # CurrentTenant, TenantContext, TenantFilter
│   │   ├── config/                  # Security, JWT, CORS, exception handling, auditing
│   │   ├── controller/              # REST controllers (auth, organizations, projects, tasks)
│   │   ├── dto/                     # Request/response records
│   │   ├── model/                   # JPA entities (Organization, User, Project, Task, ...)
│   │   ├── repository/              # Spring Data JPA repositories
│   │   ├── service/                 # Business services with tenant isolation
│   │   └── test/                    # SecurityAuditTests.java (31 tests)
│   └── src/main/resources/
│       ├── application.properties   # Dev config (embedded H2)
│       └── application-postgresql.properties  # PostgreSQL profile (env vars)
├── frontend/                        # Vite + React dashboard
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

---

## 🖥️ Getting Started

### Prerequisites
* Java 21+
* Maven (the Maven wrapper `./mvnw` is included)
* Node.js 18+

### Backend (Port 8080)

**Development (embedded H2 — no database setup required):**
```bash
cd backend
./mvnw spring-boot:run
```

The app starts on `http://localhost:8080`.  
The H2 console is available at `/h2-console`.

**PostgreSQL:**
```bash
cd backend
./mvnw spring-boot:run --spring.profiles.active=postgresql
```

Create the database and user first:
```sql
CREATE DATABASE pm_db;
CREATE USER pm_user WITH PASSWORD '<your-password>';
GRANT ALL PRIVILEGES ON DATABASE pm_db TO pm_user;
```

Set environment variables (or edit `application-postgresql.properties`):
```bash
export DB_URL=jdbc:postgresql://localhost:5432/pm_db
export DB_USERNAME=pm_user
export DB_PASSWORD=<your-password>
export JWT_SECRET=<your-secret-change-in-production>
```

**Build:**
```bash
./mvnw clean package
```

### Frontend (Port 5173)

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173 (proxies /api to localhost:8080)
npm run build      # production build
```

The frontend proxies `/api` requests to the backend, so CORS is handled automatically in development.

---

## 🔐 Authentication

| Endpoint | Method | Description | Auth Required |
|----------|--------|-------------|---------------|
| `/auth/register` | POST | Register user + create first organization (returns JWT) | No |
| `/auth/login` | POST | Authenticate user (returns JWT) | No |
| `/auth/me` | GET | Get current user profile | Yes (Bearer token) |

Include the JWT on authenticated requests:
```
Authorization: Bearer <your-jwt-token>
```

---

## 🏢 Organizations (Multi-Tenant)

All organization-scoped endpoints require the header:
```
X-Organization-Id: <organization-uuid>
```

| Endpoint | Method | Description | Access |
|----------|--------|-------------|--------|
| `/organizations` | GET | List organizations for the current user | Authenticated |
| `/organizations` | POST | Create a new organization (you become OWNER) | Authenticated |
| `/organizations/{id}` | GET | Get organization details | Member of org |
| `/organizations/{id}` | PUT | Update organization name | OWNER or ADMIN |
| `/organizations/{id}` | DELETE | Delete organization and all its data | OWNER only |
| `/organizations/{id}/members` | GET | List members | Member of org |
| `/organizations/{id}/members` | POST | Add a member | OWNER or ADMIN |
| `/organizations/{id}/members/{userId}` | DELETE | Remove a member | OWNER or ADMIN (restricted) |

**Role rules:**
* **OWNER** can add ADMIN or MEMBER; can remove ADMIN or MEMBER (but not themselves)
* **ADMIN** can add MEMBER only; can remove MEMBER only
* **MEMBER** cannot add or remove anyone
* Nobody can assign OWNER through the add-member endpoint

---

## 📋 Projects

| Endpoint | Method | Description | Access |
|----------|--------|-------------|--------|
| `/projects` | GET | List projects in the current organization | Member of org |
| `/projects` | POST | Create a project | Member of org |
| `/projects/{id}` | GET | Get project details | Member of org |
| `/projects/{id}` | PUT | Update project | Member of org |
| `/projects/{id}` | DELETE | Delete project and its tasks | Member of org |

Project fields: `name`, `code` (e.g. "WEB"), `description`, `status` (ACTIVE, ON_HOLD, ARCHIVED).

---

## ✅ Tasks

| Endpoint | Method | Description | Access |
|----------|--------|-------------|--------|
| `/tasks?projectId=...` | GET | List tasks for a project | Member of org |
| `/tasks?projectId=...` | POST | Create a task | Member of org |
| `/tasks/{id}` | GET | Get task details | Member of org |
| `/tasks/{id}` | PUT | Update task | Member of org |
| `/tasks/{id}` | DELETE | Delete task | Member of org |

Task fields: `title`, `description`, `status` (TODO, IN_PROGRESS, DONE, CLOSED), `priority` (LOW, MEDIUM, HIGH, URGENT), `assigneeId`, `dueDate`.

**Assignee rule:** An assignee must be a member of the same organization as the project. Cross-organization assignment is rejected.

---

## 🧪 Testing

Backend tests cover:
* Registration and login
* Password hashing (BCrypt)
* Organization membership checks
* OWNER / ADMIN / MEMBER permissions
* ADMIN attempting to assign OWNER (rejected)
* ADMIN attempting to promote another user to ADMIN (rejected)
* Cross-organization task assignment (rejected)
* Cross-organization project access (rejected)
* Cross-organization task access (rejected)
* Missing organization header (400)
* Invalid JWT (401)
* Tenant context cleanup after each request

Run tests:
```bash
cd backend
./mvnw test
```

**Result:** 31 tests passing.

---

## 🏗️ Architecture

**Multi-tenancy:** Every organization-scoped HTTP request includes an `X-Organization-Id` header. A `TenantFilter` validates the caller's membership in that organization and stores a `CurrentTenant` in a thread-local `TenantContext` for the duration of the request. The context is cleared after every request. All data access (projects, tasks, members) is filtered by organization ID, preventing cross-tenant data leakage.

**Authentication:** Stateless JWT (HS256). The `JwtAuthFilter` validates the Bearer token and populates Spring Security's context. Spring Boot's generated in-memory credentials are disabled.

---

## 🤝 About the Author

> Add a short bio here: your name, studies, interests, and a link to your LinkedIn or portfolio.

Example:
```
Built by [Your Name] — Computer Science student interested in full-stack development and distributed systems.
[LinkedIn](https://linkedin.com/in/yourname) | [Portfolio](https://yourname.dev)
```

---

## 📄 License

MIT License. Feel free to use this as a template or learning resource.

---

## ⚠️ Notes

* This is an MVP for portfolio purposes. PostgreSQL configuration exists but has not been tested against a live PostgreSQL instance.
* Do not commit real secrets. Use environment variables (`JWT_SECRET`, `DB_PASSWORD`, etc.).
* Backend and frontend are separate folders so either can be moved or deployed independently.
