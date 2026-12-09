import { loadConfig } from "./config.js";
import { hashSecret } from "./crypto/security.js";
import { ensureSchema } from "./db/initDb.js";
import { createPool } from "./db/pool.js";
import { createApp } from "./http/createApp.js";
import { createOtpDispatcher } from "./services/otpProvider.js";
import { startPaymentWatcher } from "./services/paymentWatcher.js";
import { createPostgresStore } from "./store/postgresStore.js";

async function bootstrapAdminAccount(pool, config) {
  let email = String(config.bootstrapAdminEmail ?? "").trim().toLowerCase();
  let password = String(config.bootstrapAdminPassword ?? "");
  if (!email && !password) {
    // Default admin so the web panel is always usable out of the box.
    email = "admin@royalclub.pro";
    password = "admin12345";
  }
  if (!email || !email.includes("@")) {
    console.error("[bootstrap-admin] BOOTSTRAP_ADMIN_EMAIL invalid; using default admin@royalclub.pro.");
    email = "admin@royalclub.pro";
  }
  if (password.length < 8) {
    console.error("[bootstrap-admin] BOOTSTRAP_ADMIN_PASSWORD too short; using default.");
    password = "admin12345";
  }
  const adminName = String(config.bootstrapAdminName ?? "Royal Club Admin").trim() || "Royal Club Admin";
  const adminRole = String(config.bootstrapAdminRole ?? "Super Admin").trim() || "Super Admin";
  try {
    const passwordHash = hashSecret(password);
    await pool.query(
      `INSERT INTO admins (admin_id, full_name, email, password_hash, role_label, is_active)
       VALUES ('ADM-ROOT', $1, $2, $3, $4, TRUE)
       ON CONFLICT (admin_id) DO UPDATE
         SET email = EXCLUDED.email,
             full_name = EXCLUDED.full_name,
             password_hash = EXCLUDED.password_hash,
             role_label = EXCLUDED.role_label,
             is_active = TRUE`,
      [adminName, email, passwordHash, adminRole]
    );
    console.log(`[bootstrap-admin] Admin account ready for ${email}.`);
  } catch (err) {
    console.error("[bootstrap-admin] Failed:", err?.message ?? err);
  }
}

async function start() {
  const config = loadConfig();
  const pool = createPool(config);

  await ensureSchema(pool);

  await bootstrapAdminAccount(pool, config);

  const store = createPostgresStore(pool);
  const otpDispatcher = createOtpDispatcher(config);
  const app = createApp({ store, config, otpDispatcher });
  const paymentWatcher = startPaymentWatcher({
    store,
    intervalSeconds: config.paymentWatcherIntervalSeconds
  });

  const server = app.listen(config.port, "0.0.0.0", () => {
    console.log(`[royal-club-pro-backend] Listening on port ${config.port}`);
  });
  server.keepAliveTimeout = 65_000;
  server.headersTimeout = 66_000;

  const shutdown = async () => {
    paymentWatcher.stop();
    server.close();
    await pool.end();
    process.exit(0);
  };
  process.on("SIGTERM", shutdown);
  process.on("SIGINT", shutdown);
}

start().catch((err) => {
  console.error("[royal-club-pro-backend] Fatal startup error:", err);
  process.exit(1);
});
