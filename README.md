# JobDog

[jobdog.dev](https://jobdog.dev) is a job board for software internships and new grad roles. It collects openings from company job boards and
community lists every two hours, says who can apply, tracks your applications, and reviews your resume for the kind of job you want.

## What it does

- **Jobs.** Filter by role, company, place, pay and graduation year. Hide jobs whose posting says it needs citizenship, a clearance or an
  advanced degree, or offers no sponsorship. Each of these facts shows the sentence it came from.
- **Tracking.** Save jobs, record applications made here or elsewhere, keep notes and dates, and download everything as CSV.
- **Resume review.** Upload a PDF, pick a target, and get the most useful edits first. The score is a range with its parts shown. It is an
  AI opinion, not a prediction of interviews.
- **Email alerts.** At most one email a day with new jobs that match a filter. Off until an email provider is configured.
- **Accounts.** Email, Google or GitHub sign-in, and account deletion that also removes stored resumes.

## How it fits together

```mermaid
flowchart LR
  Boards[Greenhouse, Lever, Ashby, Workday, GitHub lists] --> Scraper[Go scraper]
  Scraper --> DB[(PostgreSQL)]
  DB <--> API[Spring Boot API]
  API <--> Web[Next.js site]
  API --> R2[Cloudflare R2: resume files]
  API --> OpenAI[OpenAI: resume review]
```

| Part | Built with | Runs on |
|---|---|---|
| `services/frontend` | Next.js 16, React 19, Tailwind 4 | Vercel |
| `services/backend-api` | Java 21, Spring Boot 3.3 | Docker on one EC2 server |
| `services/scraper-worker` | Go | Same server |
| Database | PostgreSQL 15, migrated by Flyway | Same server |

The scraper writes straight to the database. The backend owns the schema and serves everything the site reads. There is no cache server or
message queue in production.

`services/analytics` and the `streaming` compose profile are an optional experiment with Redpanda and Spark. The site does not use them, and
they never start unless asked for. See [docs/kafka.md](docs/kafka.md).

## Run it

Follow [docs/dev-setup.md](docs/dev-setup.md). In short, fill in `.env` and `services/frontend/.env.local`, then:

```bash
docker compose up -d --build
cd services/frontend && npm install && npm run dev
```

## Test it

| Part | Command |
|---|---|
| Frontend | `npx tsc --noEmit`, `npx eslint .`, `npx vitest run`, `npx playwright test` |
| Backend | `mvn -B test`. Integration tests also run when `TEST_DATABASE_URL` is set |
| Scraper | `go vet ./...`, `go test ./...` |

Pull requests run these for the parts they change. A pull request that touches the backend or scraper also runs the scraper's rules on live
listings without saving anything.

- Job data accuracy: [scripts/job-accuracy](scripts/job-accuracy)
- Resume review quality: [docs/resume-evaluation.md](docs/resume-evaluation.md)

## Ship it

Pushing to `master` deploys the backend and scraper through GitHub Actions and the site through Vercel. They finish minutes apart, so every
API change has to work with both the old and the new site.

Database backups and the restore steps are in [scripts/backup](scripts/backup). A check every 30 minutes watches the site, the API, the
certificate and the scraper.
