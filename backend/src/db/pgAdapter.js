import pg from "pg";

const { Pool } = pg;

/** PostgreSQL adapter for local tests. The stores use native PostgreSQL SQL here. */
export function createPgAdapter(config) {
  if (!config.databaseUrl) {
    throw new Error("DATABASE_URL environment variable is required to connect to PostgreSQL.");
  }

  const pool = new Pool({
    connectionString: config.databaseUrl,
    ssl: config.databaseSsl ? { rejectUnauthorized: false } : false,
    max: 15,
    idleTimeoutMillis: 30_000,
    connectionTimeoutMillis: 10_000,
    keepAlive: true,
    keepAliveInitialDelayMillis: 10_000,
    statement_timeout: 15_000
  });

  return {
    dialect: "postgres",
    query: (sql, params) => pool.query(sql, params),
    connect: () => pool.connect(),
    getConnection: () => pool.connect(),
    end: () => pool.end()
  };
}
