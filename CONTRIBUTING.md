# Contributing to Loomy

Set up the project with the [setup guide](docs/SETUP.md) first.

## Workflow

`main` is the only long-lived branch. Make each change on a short-lived branch, then merge it into `main`.

1. Create a branch with a descriptive name, such as `feat/product-images` or `fix/health-endpoint`.
2. Make one focused change and add or update tests.
3. Run the checks below.
4. Open a pull request into `main`. Explain what changed, why, and how you tested it.

Start commit messages with a type: `feat:`, `fix:`, `docs:`, `test:`, `refactor:` or `chore:`. For example: `fix: return 404 for unknown paths`.

## Checks

```powershell
# Backend, from the repository root
.\mvnw.cmd test

# Frontend, from frontend/
npm run lint
npm run build
```

There is no continuous integration yet, so run these yourself before opening a pull request. Lint currently reports one known warning in `LandingPage.tsx`; don't add new ones.

## Tests

Backend tests use an in-memory H2 database and a mocked Firebase, so they need no Docker, credentials or network database.

| Test class | Covers |
| --- | --- |
| `IndependentMakersMarketplaceApplicationTests` | Profile and listing operations, validation, search, pagination |
| `FirebaseAuthenticationTests` | Requests with and without a valid token |
| `OwnershipTests` | Who can change profiles and listings, public health check, unknown paths |
| `HealthControllerTest` | The health controller on its own |

To run one class:

```powershell
.\mvnw.cmd test "-Dtest=FirebaseAuthenticationTests"
```

There are no automated frontend tests. Check interface changes in the browser, both signed in and signed out.

## Code conventions

**Backend**

- Keep controllers thin and put business rules in services.
- Return DTOs from the API, never entities.
- Validate input on the request DTOs.
- Keep code under `edu.sst.independentmakersmarketplace`; Spring does not scan other packages.

**Frontend**

- Use Astryx components and theme values before writing custom markup or CSS.
- Keep API calls in `src/lib/`.
- Do not edit `astryx-themes.ts` by hand.

## Keep the documentation current

| If you change | Update |
| --- | --- |
| An endpoint, field or validation rule | [docs/API.md](docs/API.md) |
| A configuration variable | [docs/SETUP.md](docs/SETUP.md) and the matching example file |
| The code structure, data model or a known limitation | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |

## Never commit secrets

Keep database passwords, Firebase service-account files, `.env`, `frontend/.env.local` and `config/application-local.properties` out of Git. If you commit one by mistake, replace the credential immediately; deleting the file does not remove it from the history.
