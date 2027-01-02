# Setup guide

How to configure and run Loomy on your machine. For the shortest route, use the [quick start](../README.md#quick-start).

## Prerequisites

| Tool | Version | Notes |
| --- | --- | --- |
| JDK | 21 or later | The build targets Java 21 |
| Node.js | 22.13 or later | Includes npm |
| PostgreSQL | Any supported version | Neon, Supabase or a local server |
| Firebase project | – | Only needed for real sign-in |

Maven is not required: the repository includes the Maven wrapper. Commands below are for PowerShell. On macOS or Linux, replace `.\mvnw.cmd` with `sh ./mvnw`, `Copy-Item` with `cp`, and `$env:NAME = "value"` with `export NAME="value"`.

## 1. Choose how to run the backend

| Mode | Authentication | Use it for |
| --- | --- | --- |
| [Local profile](#option-a-local-profile-without-firebase) | Off: every endpoint is open | Quick local development |
| [Firebase](#option-b-firebase-authentication) | On: requests need a valid Firebase ID token | Testing real sign-in, and any shared environment |

### Option A: local profile, without Firebase

1. Copy the template:

   ```powershell
   Copy-Item config/application-local.properties.example config/application-local.properties
   ```

2. Fill in your database details. The template is laid out for Supabase: take the **Session pooler** values from your Supabase project's database connection settings. Any PostgreSQL database works if you change the URL.
3. Start the API from the repository root:

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
   ```

Git ignores `config/application-local.properties`. It contains your database password, so never commit it.

### Option B: Firebase authentication

1. Create a Firebase project and register a **Web app** in it.
2. In **Authentication**, enable the **Email/Password** provider. The storefront does not support Google sign-in yet.
3. Create a service-account key in the project settings and save the JSON file **outside the repository**. On Google Cloud hosting, use Application Default Credentials instead of a downloaded key.
4. Set the variables and start the API in the same terminal:

   ```powershell
   $env:DATABASE_URL = "jdbc:postgresql://<host>/<database>?sslmode=require"
   $env:DATABASE_USERNAME = "<username>"
   $env:DATABASE_PASSWORD = "<password>"
   $env:FIREBASE_PROJECT_ID = "<firebase-project-id>"
   $env:GOOGLE_APPLICATION_CREDENTIALS = "C:\secure\firebase-service-account.json"
   .\mvnw.cmd spring-boot:run
   ```

The root `.env.example` lists these variables for reference. Spring Boot **does not load `.env` files**, so set the values in your terminal, IDE or hosting provider.

### Check that it started

```powershell
curl.exe http://localhost:8080/actuator/health
```

The response should contain `"status":"UP"`. Tables are created or updated automatically on startup.

## 2. Run the frontend

```powershell
Set-Location frontend
Copy-Item .env.example .env.local
npm install
```

Edit `frontend/.env.local` to match the backend mode:

- **Local profile:** set `VITE_LOCAL_AUTH_ENABLED=true`. The demo login is `maker@loomy.local` / `loomy-local-2027`.
- **Firebase:** keep `VITE_LOCAL_AUTH_ENABLED=false` and fill in the four `VITE_FIREBASE_*` values from your Firebase Web app.

Then run `npm run dev` and open <http://localhost:5173>. Restart Vite after changing `.env.local`.

The demo login exists only in the browser. It sends no token, so it works only when the backend's authentication is off. Production builds ignore it.

## Configuration reference

### Backend

| Variable | Default | Purpose |
| --- | --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/independent_makers_marketplace` | Database address; must start with `jdbc:` |
| `DATABASE_USERNAME` | `postgres` | Database user |
| `DATABASE_PASSWORD` | `postgres` | Database password |
| `FIREBASE_PROJECT_ID` | None | Required when authentication is on |
| `GOOGLE_APPLICATION_CREDENTIALS` | None | Path to the service-account JSON file |
| `MARKETPLACE_AUTH_ENABLED` | `true` | Set to `false` only for local development |
| `MARKETPLACE_WEB_ORIGIN` | `http://localhost:5173` | The single browser origin allowed to call the API (CORS) |
| `SERVER_PORT` | `8080` | API port (standard Spring Boot setting) |

`DB_URL`, `DB_USERNAME` and `DB_PASSWORD` also work when the `DATABASE_*` versions are not set.

### Frontend

| Variable | Purpose |
| --- | --- |
| `VITE_FIREBASE_API_KEY` | Firebase Web app API key |
| `VITE_FIREBASE_AUTH_DOMAIN` | Firebase auth domain |
| `VITE_FIREBASE_PROJECT_ID` | Firebase project ID; use the same project as the backend |
| `VITE_FIREBASE_APP_ID` | Firebase Web app ID |
| `VITE_API_BASE_URL` | API address, such as `http://localhost:8080`; if empty, the site's own address is used |
| `VITE_LOCAL_AUTH_ENABLED` | `true` turns on the demo login in development |

Everything that starts with `VITE_` is visible to anyone using the site. Never put a password or service-account key in these variables.

## Build for production

```powershell
# Backend: creates a runnable JAR in target/
.\mvnw.cmd package

# Frontend: creates static files in frontend/dist/
Set-Location frontend
npm run build
```

The repository has no deployment configuration yet. Wherever you host it:

- Keep `MARKETPLACE_AUTH_ENABLED=true`.
- Set `MARKETPLACE_WEB_ORIGIN` to the storefront's exact address, without a trailing slash.
- Set the `VITE_*` values **before** building the frontend, because they are fixed at build time.
- Read the [known limitations](ARCHITECTURE.md#known-limitations), and [assign owners](#assign-an-owner-to-an-existing-profile) to profiles created without authentication.

## Assign an owner to an existing profile

Profiles created before ownership was added, or while authentication was off, have no owner. With authentication on, nobody can change them or their listings. To assign an owner, copy the user's UID from the Firebase console and run this on your database:

```sql
UPDATE seller_profiles
SET owner_uid = '<firebase-uid>'
WHERE id = <profile-id> AND owner_uid IS NULL;
```

## Troubleshooting

| Problem | Likely cause and fix |
| --- | --- |
| Startup fails: a `FirebaseAuth` bean "could not be found" | Authentication is on but `FIREBASE_PROJECT_ID` is not set. Set it, or use the local profile. |
| Startup fails with a credentials error | `GOOGLE_APPLICATION_CREDENTIALS` is missing or points to the wrong file. |
| Startup fails to connect to the database | Check the host, username and password, and that the URL starts with `jdbc:postgresql://`. |
| Values in `.env` have no effect | Spring Boot does not read `.env`. Set real environment variables. |
| API returns `401` with an empty body | The token is missing, invalid or expired. With the demo login, run the backend with the local profile. |
| API returns `403` | The signed-in user does not own the seller profile. If it has no owner, [assign one](#assign-an-owner-to-an-existing-profile). |
| Browser reports a CORS error | `MARKETPLACE_WEB_ORIGIN` must match the storefront's address exactly, including the port. |
| Sign-in asks for Firebase settings | One or more `VITE_FIREBASE_*` values are missing. Fill them in and restart Vite. |
| Only sample products appear | You are signed out, or the database has no listings yet. |
