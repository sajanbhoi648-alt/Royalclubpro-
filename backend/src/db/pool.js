import pg from "pg";

const { Pool } = pg;

export function createPool(config) {
  if (!config.databaseUrl) {
    throw new Error("DATABASE_URL environment variable is required to connect to PostgreSQL.");
  }

  return new Pool({
    connectionString: config.databaseUrl,
    ssl: config.databaseSsl ? { rejectUnauthorized: false } : false,
    max: 15,
    idleTimeoutMillis: 30_000,
    connectionTimeoutMillis: 10_000,
    keepAlive: true,
    keepAliveInitialDelayMillis: 10_000,
    statement_timeout: 15_000
  });
}
