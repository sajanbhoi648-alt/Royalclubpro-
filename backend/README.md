# ROYAL CLUB PRO — API (Node.js, PostgreSQL + MySQL)

Express REST API for the ROYAL CLUB PRO Android app and the admin console.

The same code runs on two databases:

- **Render** uses PostgreSQL (`DATABASE_URL`, and `schema.postgres.sql`).
- **Hostinger** uses MySQL (`DB_HOST` / `DB_NAME` / `DB_USER` / `DB_PASSWORD`,
  and `schema.sql`).

The stores keep PostgreSQL SQL (`$1` placeholders, `ON CONFLICT`, `RETURNING`).
`src/db/mysqlAdapter.js` translates that SQL for MySQL: placeholders, `ON CONFLICT`
and `RETURNING` are rewritten. `src/db/pool.js` picks the database from the
environment: a `postgres://` URL means PostgreSQL, `DB_HOST` means MySQL.

## 1. Structure

- `schema.postgres.sql` / `schema.sql` — tables for each database.
  `src/db/initDb.js` applies the right file on every start.
- `src/http/createApp.js` — member REST API and `/admin/*` endpoints.
- `src/http/adminPanelApi.js` — admin console v2 endpoints.
- `src/store/*` — SQL for users, markets, bids, wallet, payments.
- `src/crypto/security.js` — scrypt password/MPIN hash, hashed tokens.
- `src/services/otpProvider.js` — SMS OTP (webhook, Twilio, Fast2SMS, Renflair).
- `src/services/agentMailService.js` — AgentMail support inbox (send, reply, signed webhook).

## 2. Deploy on Render (current)

1. Push the repo to GitHub.
2. Render → **New** → **Blueprint** → pick the repo. `render.yaml` creates the
   free Postgres database and the `royal-club-pro-api` web service.
3. In the service → **Environment**, set `BOOTSTRAP_ADMIN_EMAIL` and
   `BOOTSTRAP_ADMIN_PASSWORD`. `DATABASE_URL` comes from the database.
4. Open `https://<service>.onrender.com/health`. It must return `{"ok":true}`.

Render gives no managed MySQL. Keep PostgreSQL on Render; the MySQL path is for
Hostinger. Moving the data later is a separate step.

## 3. Deploy on Hostinger (later)

1. hPanel → **Websites** → `api.royalclubpro.store` → **Databases** → create a MySQL
   database and a user. Note the host (`localhost`), database name, user and
   password.
2. hPanel → the `api` site → **Environment variables**. Hostinger copies the
   keys of `.env.example` and blocks **Deploy** until each key has a value or is
   removed (the `×` button).
   - Remove: `PORT` (Hostinger gives it), `DATABASE_URL`, and every SMS key you
     do not use (`RENFLAIR_*`, `OTP_SMS_WEBHOOK_*`, `TWILIO_*`, `FAST2SMS_API_KEY`).
   - Add with **Add more** (values from the hPanel database details):
     `DB_HOST=127.0.0.1` (not `localhost` on Node.js), `DB_PORT=3306`,
     `DB_NAME=uXXXXXXXX_royalclub`, `DB_USER=uXXXXXXXX_royalclub`,
     `DB_PASSWORD=<database password>`.
   - Set: `NODE_ENV=production`, `DATABASE_SSL=false`,
     `OTP_PROVIDER=none`, `SIGNUP_REQUIRE_OTP=false`,
     `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`,
     `PUBLIC_BASE_URL=https://api.royalclubpro.store`,
     `PAYMENT_ENCRYPTION_KEY=<random 32+ characters>`.
   `npm start` runs the seed first, so the first deploy creates the tables, the
   markets and the admin account.
3. Build settings for the Express app:
   - Application type: `express`
   - Build command: `npm install`
   - Start command: `npm start`
   - Entry file: `src/server.js`
   - Node version: `22`
4. Upload the backend archive (or connect the GitHub repo) and deploy.
5. Open `https://api.royalclubpro.store/health`. It must return `{"ok":true}`.

On the first start the app creates all tables, default markets, and the admin
account from the bootstrap variables.

## 4. Local test

```bash
cd backend
npm install
npm test          # API tests with an in-memory store, no database needed
npm start         # needs DATABASE_URL, or DB_HOST/DB_NAME/DB_USER/DB_PASSWORD
```

## 5. Connect the Android app

Set `ROYAL_CLUB_API_BASE_URL` in the project `.env`/Secrets and rebuild the APK.
The fallback in `app/src/main/java/com/example/data/remote/RoyalClubApiConfig.kt`
points to `https://api.royalclubpro.store/`.

## 6. AgentMail support inbox

`src/services/agentMailService.js` gives the backend its own email inbox.
Set `AGENTMAIL_API_KEY` in the environment. The server creates the inbox on the
first send and saves its id in `app_settings` (section `agentmail`).

Register a webhook in the AgentMail console for
`<PUBLIC_BASE_URL>/webhooks/agentmail` with the event `message.received`, then
put its signing secret in `AGENTMAIL_WEBHOOK_SECRET`. Each delivery is checked
with the Svix signature, and a repeated `event_id` is ignored.

Admin endpoints (Bearer admin token):

- `GET /admin/agent-mail` — status and the recent replies.
- `POST /admin/agent-mail/send` — body `{ to, subject, text }`.
- `POST /admin/agent-mail/reply` — body `{ inboxId, messageId, text }`.
