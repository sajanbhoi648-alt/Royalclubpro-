# ROYAL CLUB PRO — Real Auth & REST Backend

Production Node.js (Express + PostgreSQL) backend matching every endpoint, header, token, MPIN/OTP rule, and Moshi/JSON payload expected by the **ROYAL CLUB PRO** Android app (`RoyalClubApiService.kt`, `RenflairResponseParser.kt`, `NetworkClientFactory.kt`).

---

## 1. Backend Structure

- `schema.sql` — PostgreSQL schema (`users`, `user_sessions`, `user_settings`, `otp_verifications`, `admins`, `admin_sessions`, `admin_audit_logs`, `markets`, `market_chart_rows`, `announcements`, `notifications`, `notification_reads`, `fcm_tokens`, `support_tickets`, `bids`, `passbook_entries`, `deposits`, `withdrawals`).
- `src/http/createApp.js` — All REST & `.php`-path endpoints:
  - Public auth: `POST /login.php`, `POST /signup.php`, `POST /otp_auth.php`, `POST /admin/auth/login`
  - Member session/auth: `GET /session.php`, `POST /session.php` (`refresh`, `logout`, `set_mpin`, `verify_mpin`, `update_profile`, `update_settings`)
  - Member app APIs: `GET /markets`, `GET /announcements`, `GET /notifications`, `POST /notifications/:id/read`, `POST /notifications/fcm-token`, `GET /support/tickets`, `POST /support/tickets`
  - Admin APIs: `POST /admin/auth/logout`, `GET /admin/users`, `PATCH /admin/users/:id/status`, `PATCH /admin/markets/:id`, `POST /admin/announcements`, `POST /admin/notifications/broadcast`, `GET /admin/audit-logs`
- `src/store/postgresStore.js` — Parameterized PostgreSQL queries + transactions.
- `src/crypto/security.js` — `scrypt` password & MPIN hashing, SHA-256 token hashing, CSPRNG opaque tokens, timing-safe comparison.
- `src/services/otpProvider.js` — Real SMS OTP dispatcher (`webhook`, `twilio`, `fast2sms`); returns HTTP `503` if unconfigured (no fake/demo OTPs).
- `src/scripts/seed.js` — Applies `schema.sql`, seeds initial market schedules, and creates/updates the admin account from `BOOTSTRAP_ADMIN_EMAIL` / `BOOTSTRAP_ADMIN_PASSWORD`.
- `render.yaml` — One-click Render Blueprint (`web` service + Managed PostgreSQL).

---

## 2. Deploy to Render (Step by Step)

### Option A: Render Blueprint (Recommended)
1. Push this repository to GitHub/GitLab.
2. Open the **Render Dashboard** -> **New +** -> **Blueprint** and select your repository.
3. Render reads `backend/render.yaml` and creates:
   - PostgreSQL database: `royal-club-pro-db`
   - Web service: `royal-club-pro-api` (`rootDir: backend`)
4. In the Render environment prompt (or **Environment** tab after creation), set:
   - `BOOTSTRAP_ADMIN_EMAIL`: your real admin login email
   - `BOOTSTRAP_ADMIN_PASSWORD`: strong password (8+ chars)
   - For Phone OTP / Forgot Password SMS delivery, set `OTP_PROVIDER` (`renflair`, `webhook`, `twilio`, or `fast2sms`) and the matching provider credentials (`RENFLAIR_API_KEY` + optional `RENFLAIR_SMS_URL`, `OTP_SMS_WEBHOOK_URL` + `OTP_SMS_WEBHOOK_SECRET`, `TWILIO_*`, or `FAST2SMS_API_KEY`).
5. Wait for the deploy to pass `/health`. On startup, `npm run seed && npm start` creates all tables, initial market schedules, and your admin account automatically.

### Option B: Manual Render Web Service + PostgreSQL
1. **Create PostgreSQL**: Render Dashboard -> **New +** -> **PostgreSQL** (`royal_club_pro`). Copy the **Internal Database URL**.
2. **Create Web Service**: Render Dashboard -> **New +** -> **Web Service** -> connect repo:
   - **Root Directory**: `backend`
   - **Runtime**: `Node`
   - **Build Command**: `npm ci`
   - **Start Command**: `npm run seed && npm start`
   - **Health Check Path**: `/health`
3. **Environment Variables** on the Web Service:
   - `NODE_ENV=production`
   - `DATABASE_SSL=true`
   - `DATABASE_URL=<Internal Database URL from step 1>`
   - `BOOTSTRAP_ADMIN_EMAIL=<your admin email>`
   - `BOOTSTRAP_ADMIN_PASSWORD=<strong password>`
   - `OTP_PROVIDER=none` (or `webhook` / `twilio` / `fast2sms` + credentials)
4. Deploy and copy your live service URL, e.g. `https://royal-club-pro-api.onrender.com/`.

---

## 3. Connect Live Render URL to the Android App

In this Android project, the backend base URL property read by Gradle `Secrets` plugin (`BuildConfig.ROYAL_CLUB_API_BASE_URL`) and `RoyalClubApiConfig.kt` is named **`ROYAL_CLUB_API_BASE_URL`**:

1. Open **Secrets** in AI Studio (or create `.env` in the project root) and set:
   ```properties
   ROYAL_CLUB_API_BASE_URL=https://your-render-service.onrender.com/
   ```
   *(Make sure the URL uses `https://` and ends with `/`.)*
2. Optionally, if you want the fallback constant in `app/src/main/java/com/example/data/remote/RoyalClubApiConfig.kt` (`DEFAULT_BASE_URL`) to default to Render when no secret is present, update `DEFAULT_BASE_URL` or `.env.example` accordingly.
3. Rebuild / run the app: `LoginScreen`, `SignupScreen`, `OtpVerificationScreen`, `ForgotPasswordScreen`, `MpinScreen`, `HomeDashboardScreen`, `NotificationsScreen`, `SupportScreen`, and `AdminDashboardScreen` will authenticate and sync directly against your live Render server.

---

## 4. Local Testing

```bash
cd backend
npm install
npm test
```
