import { loadConfig } from "./config.js";
import { ensureSchema } from "./db/initDb.js";
import { createPool } from "./db/pool.js";
import { createApp } from "./http/createApp.js";
import { createOtpDispatcher } from "./services/otpProvider.js";
import { startPaymentWatcher } from "./services/paymentWatcher.js";
import { createPostgresStore } from "./store/postgresStore.js";

async function start() {
  const config = loadConfig();
  const pool = createPool(config);

  await ensureSchema(pool);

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
