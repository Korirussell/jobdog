# JobDog local setup

Two env files, both git-ignored. You are given the values privately (never commit them, never paste them in chat or issues).

| File | Used by | Location |
|---|---|---|
| `.env` | docker compose (backend, scraper, Postgres, Redis) | repo root |
| `.env.local` | Next.js frontend | `services/frontend/` |

## 1. Root `.env`

```
# Signs login tokens. Any long random string for local dev.
APP_JWT_SECRET=

# Resume analysis (costs money per call, so use a key with a spend cap).
APP_OPENAI_API_KEY=

# Resume file storage (Cloudflare R2, S3-compatible). Use a DEV bucket, not production.
APP_R2_ENDPOINT=
APP_R2_ACCESS_KEY=
APP_R2_SECRET_KEY=
APP_R2_BUCKET=jobdog-dev

# Social login. Create your own OAuth apps with these callbacks:
#   Google:  http://localhost:8080/api/v1/auth/oauth2/callback/google
#   GitHub:  http://localhost:8080/api/v1/auth/oauth2/callback/github
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
GITHUB_CLIENT_ID=
GITHUB_CLIENT_SECRET=

# Where login redirects go when running locally.
APP_FRONTEND_BASE_URL=http://localhost:3000
APP_OAUTH_REDIRECT_BASE=http://localhost:8080
```

Not needed locally: `KAFKA_BROKERS` and `S3_*` (the optional streaming pipeline, off by default), and anything starting with `EC2_` (deploys only).

## 2. `services/frontend/.env.local`

```
NEXT_PUBLIC_API_URL=http://localhost:8080
NEXT_PUBLIC_SITE_URL=http://localhost:3000
```

To browse real job data without running the backend, point `NEXT_PUBLIC_API_URL` and `BACKEND_URL` at `https://api.jobdog.dev` instead. This is read-only browsing; logins and uploads will not work against it from localhost.

## 3. Run it

```bash
docker compose up -d --build     # postgres, redis, backend (port 8080), scraper
cd services/frontend
npm install
npm run dev                      # http://localhost:3000
```

Database migrations run automatically when the backend starts. Check it with `curl http://localhost:8080/actuator/health`.

## Getting your own keys

- **OpenAI:** platform.openai.com, create a key, set a monthly usage limit.
- **JWT secret:** `openssl rand -base64 48`
- **Google OAuth:** Google Cloud Console, APIs & Services, Credentials, OAuth client ID (web). Add the Google callback above as an authorized redirect URI.
- **GitHub OAuth:** GitHub, Settings, Developer settings, OAuth Apps, new app. Set the callback to the GitHub URL above.
- **R2 bucket:** Cloudflare dashboard, R2, create bucket, then Manage API tokens for the access key and secret. The endpoint looks like `https://<account-id>.r2.cloudflarestorage.com`.

## Rules

- Never commit `.env`, `.env.local`, `.aws/`, or any `.pem` file (they are git-ignored; keep it that way).
- Use dev keys locally. Production keys live only on the server.
- If a secret is ever pasted somewhere public, rotate it that day.
