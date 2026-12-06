import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const SCHEMA_PATH = path.resolve(__dirname, "../../schema.sql");

export async function ensureSchema(pool) {
  const sql = await fs.readFile(SCHEMA_PATH, "utf8");
  await pool.query(sql);
}
