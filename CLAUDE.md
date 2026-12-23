# JobDog

Live job board and AI resume reviewer for software interns and new graduates.

## Where things live

| Folder | What it holds |
|---|---|
| `services/frontend` | Next.js site, deployed by Vercel |
| `services/backend-api` | Spring Boot API, one package per feature |
| `services/scraper-worker` | Go scraper that writes directly to PostgreSQL |
| `services/backend-api/src/main/resources/db/migration` | Database schema for every service |
| `docs` | Design history. The code is the authority when they disagree |

## Commands

| Service | Test | Other checks |
|---|---|---|
| Frontend | `npx vitest run` | `npx tsc --noEmit`, `npx eslint .`, `npm run build` |
| Backend | `mvn -B test` | Integration tests run when `TEST_DATABASE_URL` is set and Redis is on port 6379 |
| Scraper | `go test ./...` | `go vet ./...` |

## Rules

- `master` is production. Pushing to it deploys the backend and the frontend, minutes apart. Work on a branch and open a pull request.
- Every API change must work with both the old and new frontend. Add first, switch, then remove later.
- Never edit an existing migration. The scraper can start before the backend has migrated.
- The server has 2 GB of memory. Add no always-on service.
- The repository is public. Keep unreleased security details, secrets and user data out of code, commits and pull requests.
- Write no comments in new code, except a short one where something is truly tricky. Names and folders explain the system.
- One feature per folder, small files, existing patterns.
- Never invent a metric or test result, and never weaken a test to make it pass.
