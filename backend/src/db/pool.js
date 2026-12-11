import { createMysqlAdapter } from "./mysqlAdapter.js";
import { createPgAdapter } from "./pgAdapter.js";

/**
 * One code base, two databases:
 * - MySQL on Hostinger (`DB_HOST` / `DB_NAME` / `DB_USER` / `DB_PASSWORD`)
 * - PostgreSQL for local tests (`DATABASE_URL` starts with `postgres://`)
 */
export function resolveDialect(config = {}) {
  const url = String(config.databaseUrl ?? "").trim().toLowerCase();
  if (url.startsWith("postgres://") || url.startsWith("postgresql://")) return "postgres";
  if (url.startsWith("mysql://")) return "mysql";
  if (config.databaseHost && config.databaseUser && config.databaseName) return "mysql";
  if (url) return "postgres";
  throw new Error(
    "No database settings. Set DB_HOST, DB_NAME, DB_USER, DB_PASSWORD (MySQL) or DATABASE_URL."
  );
}

export function createPool(config) {
  return resolveDialect(config) === "mysql"
    ? createMysqlAdapter(config)
    : createPgAdapter(config);
}
