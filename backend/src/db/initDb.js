import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const MYSQL_SCHEMA_PATH = path.resolve(__dirname, "../../schema.sql");
const POSTGRES_SCHEMA_PATH = path.resolve(__dirname, "../../schema.postgres.sql");

/**
 * Applies the schema of the connected database.
 * PostgreSQL (local tests only) reads `schema.postgres.sql` in one go.
 * MySQL (Hostinger) reads `schema.sql` one statement at a time, because the
 * driver runs one statement per query. Every statement is idempotent, so a
 * restart is safe.
 */
export async function ensureSchema(pool) {
  if (pool?.dialect !== "mysql") {
    const sql = await fs.readFile(POSTGRES_SCHEMA_PATH, "utf8");
    await pool.query(sql);
    return;
  }

  const raw = await fs.readFile(MYSQL_SCHEMA_PATH, "utf8");
  const withoutComments = raw
    .split("\n")
    .filter((line) => !line.trimStart().startsWith("--"))
    .join("\n");

  const statements = withoutComments
    .split(/;\s*(?:\r?\n|$)/)
    .map((s) => s.trim())
    .filter(Boolean);

  const connection = await pool.getConnection();
  try {
    for (const statement of statements) {
      try {
        await connection.query(statement);
      } catch (err) {
        // 1060 = duplicate column, 1061 = duplicate key name: already applied.
        if (err?.errno === 1060 || err?.errno === 1061) continue;
        throw err;
      }
    }
  } finally {
    connection.release();
  }
}
