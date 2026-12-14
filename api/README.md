# ROYAL CLUB API

Node + Express API for the Royal Club Pro admin panel and the Android app.
Data is stored in a single SQLite file on the server. No outside service is needed.

## What it covers

- Admin: login, password, session, dashboard, markets, results (declare / reverse / cancel), users, wallet, withdrawals, deposits, transactions, reports, banners, FAQ, settings, staff, APK releases, notifications.
- App: login, refresh, me, markets, bids, passbook, deposits, withdrawals, notifications, referrals, payout details.
- Public website: settings, markets, banners, FAQ, app config, APK download.

## Run on your computer

```bash
cd api
npm install
ADMIN_EMAIL="you@example.com" ADMIN_PASSWORD="StrongPass123" npm start
```

The API starts on `http://localhost:4000/api`. Health check: `/api/health`.

The first start creates the database and one admin account:

- email: `ADMIN_EMAIL` (default `admin@royalclubpro.com`)
- password: `ADMIN_PASSWORD` (default `Royal@12345`)

Change the password after the first login (Settings > Password in the panel).

## Deploy on Hostinger (api.royalclubpro.com)

1. hPanel > Websites > `api.royalclubpro.com` > Advanced > Node.js.
2. Set the application root to the folder with `package.json` (for example `/home/uXXXX/domains/api.royalclubpro.com/api`).
3. Startup file: `src/server.js`. Node version: 20 or 22. If the host requires another name, `app.cjs` and `app.js` in the root start the same server.
4. Upload this folder (or unzip `api.zip` there).
5. Add environment variables:

   | Name | Value |
   | --- | --- |
   | `ADMIN_EMAIL` | your admin email |
   | `ADMIN_PASSWORD` | a strong password (first start only) |
   | `DATA_DIR` | absolute path for the database, for example `/home/uXXXX/domains/api.royalclubpro.com/data` |
   | `COOKIE_DOMAIN` | `.royalclubpro.com` |
   | `ALLOWED_ORIGINS` | `https://admin.royalclubpro.com,https://royalclubpro.com,https://www.royalclubpro.com` |

6. Run `npm install`, then restart the app.
7. Open `https://api.royalclubpro.com/api/health`. It must return `{"ok":true,...}`.
8. Open `https://admin.royalclubpro.com` and sign in with the admin email and password.

Keep `DATA_DIR` outside the build output so a redeploy does not delete the database. Back up the `.db` file in that folder.

## Notes

- Money is stored in paise (₹1 = 100).
- Sessions use an HTTP-only cookie (`rc_admin` for the panel, `rc_user` for the app) and Bearer tokens for the app.
- `POST /api/admin/app-releases/upload` saves the APK in `DATA_DIR/apk`.
- Push notifications are stored in the database. There is no Firebase sender in this version.
