# Loomy — Independent Makers Marketplace

Loomy pairs independent makers with people looking for thoughtful, handmade finds. The backend is Spring Boot with
JPA/PostgreSQL (Neon works as the hosted PostgreSQL provider); Firebase Authentication issues the user ID tokens
that the API verifies. The React + Vite storefront is in `frontend/`.

## Configure Neon and Firebase

1. Create a Neon database and copy its endpoint, database, role, and password. Set `DATABASE_URL` in JDBC form,
   for example `jdbc:postgresql://<neon-host>/<database>?sslmode=require`. Keep the role and password in
   `DATABASE_USERNAME` and `DATABASE_PASSWORD`.
2. Create a Firebase project and register a Web app. Enable **Email/Password** in Authentication providers.
   Google sign-in is not enabled yet.
3. For local backend token verification, create a Firebase service-account JSON file outside the repository and
   set `GOOGLE_APPLICATION_CREDENTIALS` to its path. Set `FIREBASE_PROJECT_ID` to the Firebase project ID. On
   supported Google Cloud hosting, use Application Default Credentials instead of a downloaded key.
4. Copy `frontend/.env.example` to `frontend/.env.local`, then fill in the Firebase Web app values from the
   Firebase console. These client settings are public app configuration; never put service-account credentials
   in the frontend.

Do not commit Neon passwords, Firebase service-account JSON, or local environment files. Root `.env.example` lists
backend variables; `frontend/.env.example` lists only frontend variables.

## Run locally

In PowerShell, set the backend values in the same terminal that runs Spring Boot:

```powershell
$env:DATABASE_URL = "jdbc:postgresql://<neon-host>/<database>?sslmode=require"
$env:DATABASE_USERNAME = "<neon-role>"
$env:DATABASE_PASSWORD = "<neon-password>"
$env:FIREBASE_PROJECT_ID = "<firebase-project-id>"
$env:GOOGLE_APPLICATION_CREDENTIALS = "C:\secure\firebase-service-account.json"
$env:MARKETPLACE_WEB_ORIGIN = "http://localhost:5173"
.\mvnw.cmd spring-boot:run
```

For local Supabase development, copy `config/application-local.properties.example` to
`config/application-local.properties`, then replace the host, project reference, and password with the
**Session pooler** values from Supabase Project Settings → Database → Connection string. The local file is
git-ignored. Start the backend from the repository root with the `local` profile:

```powershell
Copy-Item config/application-local.properties.example config/application-local.properties
# Edit config/application-local.properties with your Supabase values
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

This local profile disables Firebase authentication. To use the frontend without configuring Firebase, set
`VITE_LOCAL_AUTH_ENABLED=true` in `frontend/.env.local` and restart Vite. In development only, the temporary
login is `maker@loomy.local` / `loomy-local-2027`. This is a local demo account, not real authentication; use
Firebase for authenticated development and never enable this option in production. Never commit
`config/application-local.properties`.

In a second terminal:

```powershell
Set-Location frontend
Copy-Item .env.example .env.local
npm install
npm run dev
```

Open the Vite URL (normally `http://localhost:5173`). Use a Firebase email/password account to sign in; the
storefront then requests listings from the authenticated API. The landing page includes sample inspiration cards
until the catalog has live listings.

Build and test:

```powershell
# From the repository root
.\mvnw.cmd test

# From frontend/
npm run build
```

The backend uses `spring.jpa.hibernate.ddl-auto=update`; Neon retains the database records across application
restarts. Set `MARKETPLACE_AUTH_ENABLED=false` only for local API development without Firebase credentials.

## API

- `POST`, `GET`, `PUT`, `PATCH` `/api/profiles`
- `GET /api/profiles/{id}` and `GET /api/profiles/search?tag=ceramics`
- `POST`, `GET`, `PUT`, `PATCH` `/api/listings`
- `GET /api/listings/{id}`, `/api/listings/search?tag=drinkware`, and `/api/listings/by-owner/{ownerId}`

Requests to marketplace APIs require `Authorization: Bearer <Firebase ID token>` by default. Firebase Admin
verifies each token before the request reaches the controller. Health and OpenAPI endpoints remain public.

Collection routes accept `page` (default `0`, minimum `0`) and `size` (default `10`, range `1`–`100`) and return
`content`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`. Search and owner-filtered results
use the same page response.

Profile shop names and listing names are 2–100 characters after trimming; descriptions are 5–1000 characters;
contact emails are valid and at most 254 characters; tag arrays may be empty or contain up to 10 nonblank tags
of at most 40 characters each. Listing creation and replacement require a positive seller profile ID.

`PUT` supplies the full editable state. `PATCH` changes only supplied fields, rejects explicit JSON `null`, and
allows an empty object as a no-op. An empty tag array clears that collection. Creates return `201`, reads and
updates return `200`; invalid input returns `400`, missing records or owners return `404`, and duplicate contact
email returns `409`. Errors return JSON with `status`, `message`, `path`, and `errors` properties.
