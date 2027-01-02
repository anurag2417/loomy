# Loomy

Loomy is a marketplace that connects independent makers with people looking for handmade goods. This repository holds both parts of the project:

- **Backend:** a Spring Boot REST API for seller profiles and product listings, stored in PostgreSQL.
- **Frontend:** a React storefront, in [`frontend/`](frontend), with Firebase email/password sign-in.

## What works today

| Area | Status |
| --- | --- |
| Seller profiles and listings: create, read, replace, partially update | Available through the API |
| Search by tag, listings by seller, pagination | Available through the API |
| Firebase sign-in and token verification | Available |
| Storefront landing page with the live catalog | Available after sign-in |
| Creating a shop or listing from the storefront | Not built yet; use the API |
| Deleting records, product images, prices, orders, payments | Not built yet |

See [known limitations](docs/ARCHITECTURE.md#known-limitations) before putting Loomy in front of real users.

## Tech stack

| Part | Technologies |
| --- | --- |
| Backend | Java 21, Spring Boot 4.2, Spring Data JPA, Spring Security, Firebase Admin SDK, springdoc-openapi |
| Database | PostgreSQL (hosted on Neon or Supabase, or your own server) |
| Frontend | React 19, TypeScript, Vite 8, Astryx components, Framer Motion, Firebase Web SDK |
| Tests | JUnit, MockMvc, H2 in-memory database |

## Quick start

This is the shortest route to a running app. It turns authentication off and uses a demo login, so use it **only on your own machine**.

You need JDK 21 or later, Node.js 22.13 or later, and a PostgreSQL database. Commands are for PowerShell.

1. Create the local backend configuration, then put your database URL, username and password in the new file:

   ```powershell
   Copy-Item config/application-local.properties.example config/application-local.properties
   ```

2. Start the API from the repository root:

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
   ```

3. In a second terminal, prepare the frontend:

   ```powershell
   Set-Location frontend
   Copy-Item .env.example .env.local
   npm install
   ```

4. Set `VITE_LOCAL_AUTH_ENABLED=true` in `frontend/.env.local`, then start it:

   ```powershell
   npm run dev
   ```

5. Open <http://localhost:5173> and sign in with `maker@loomy.local` / `loomy-local-2027`.

The storefront shows sample products until the database has listings. To add some, follow the [API walkthrough](docs/API.md#walkthrough).

For Firebase sign-in, macOS/Linux commands and troubleshooting, see the [setup guide](docs/SETUP.md).

## Documentation

| Guide | What it covers |
| --- | --- |
| [Setup](docs/SETUP.md) | Databases, Firebase, every configuration variable, troubleshooting |
| [API reference](docs/API.md) | Endpoints, fields, validation rules, errors, examples |
| [Architecture](docs/ARCHITECTURE.md) | Code structure, data model, sign-in flow, known limitations |
| [Contributing](CONTRIBUTING.md) | Branches, checks, tests, code conventions |

While the API is running, interactive documentation is at <http://localhost:8080/swagger-ui.html>.

## Project layout

```text
loomy/
├── src/main/java/       Backend source
├── src/main/resources/  Backend configuration
├── src/test/java/       Backend tests
├── config/              Template for local backend settings
├── frontend/            React storefront
├── docs/                Project documentation
└── pom.xml              Backend build and dependencies
```
