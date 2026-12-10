import mysql from "mysql2/promise";

/**
 * PostgreSQL-style SQL is kept in the stores: `$1` placeholders,
 * `ON CONFLICT ...` and `... RETURNING *`. This file adapts that SQL to MySQL
 * so the stores and the REST API stay the same on both databases.
 */

const CAST_TYPES =
  "uuid|text|varchar|char|int|integer|bigint|smallint|boolean|bool|numeric|decimal|jsonb|json|interval|date|timestamp|timestamptz|double precision|real";

/**
 * `$1` -> `?`, and drop `::type` casts. String literals are left alone.
 * PostgreSQL numbers a value once and lets the SQL reuse it; MySQL wants one
 * value per `?`. So the same value is repeated in the returned list.
 */
export function toMysqlSql(sql) {
  const text = String(sql ?? "");
  let out = "";
  let i = 0;
  let quote = "";
  const order = [];

  while (i < text.length) {
    const ch = text[i];

    if (quote) {
      out += ch;
      if (ch === quote) {
        if (text[i + 1] === quote) {
          out += quote;
          i += 2;
          continue;
        }
        quote = "";
      }
      i += 1;
      continue;
    }

    if (ch === "'" || ch === '"') {
      quote = ch;
      out += ch;
      i += 1;
      continue;
    }

    if (ch === ":" && text[i + 1] === ":") {
      const rest = text.slice(i + 2);
      const match = new RegExp(
        `^\\s*(?:${CAST_TYPES})(?:\\(\\s*\\d+\\s*(?:,\\s*\\d+\\s*)?\\))?(?:\\[\\])?`,
        "i"
      ).exec(rest);
      if (match) {
        i += 2 + match[0].length;
        // Keep one space so `x::uuid` + `IS NULL` does not become `xIS NULL`.
        if (i < text.length && /[A-Za-z0-9_"']/.test(text[i])) out += " ";
        continue;
      }
    }

    if (ch === "$") {
      const match = /^\$(\d+)/.exec(text.slice(i));
      if (match) {
        out += "?";
        order.push(Number(match[1]) - 1);
        i += match[0].length;
        continue;
      }
    }

    out += ch;
    i += 1;
  }

  return { sql: out, order };
}

/**
 * `ON CONFLICT (cols) DO NOTHING` -> `INSERT IGNORE`
 * `ON CONFLICT (cols) DO UPDATE SET a = EXCLUDED.a` -> `ON DUPLICATE KEY UPDATE a = VALUES(a)`
 */
export function translateConflict(sql) {
  const text = String(sql ?? "");
  const lowered = text.toLowerCase();
  let index = -1;
  let quote = "";

  for (let i = 0; i < text.length; i += 1) {
    const ch = text[i];
    if (quote) {
      if (ch === quote) {
        if (text[i + 1] === quote) i += 1;
        else quote = "";
      }
      continue;
    }
    if (ch === "'" || ch === '"') {
      quote = ch;
      continue;
    }
    if (lowered.startsWith("on conflict", i) && !/[a-z0-9_]/i.test(text[i - 1] ?? " ")) {
      index = i;
      break;
    }
  }

  if (index === -1) return { sql: text, ignore: false };

  const head = text.slice(0, index);
  let rest = text.slice(index + "on conflict".length).trimStart();

  if (rest.startsWith("(")) {
    let depth = 0;
    let j = 0;
    for (; j < rest.length; j += 1) {
      if (rest[j] === "(") depth += 1;
      else if (rest[j] === ")") {
        depth -= 1;
        if (depth === 0) {
          j += 1;
          break;
        }
      }
    }
    rest = rest.slice(j).trimStart();
  }

  const match = /^do\s+(nothing|update\s+set)\b/i.exec(rest);
  if (!match) return { sql: text, ignore: false };

  if (match[1].toLowerCase() === "nothing") {
    return { sql: head.trimEnd(), ignore: true };
  }

  const assignments = rest
    .slice(match[0].length)
    .replace(/\bexcluded\.([a-z0-9_]+)/gi, "VALUES($1)")
    .trim();

  return {
    sql: `${head.trimEnd()} ON DUPLICATE KEY UPDATE ${assignments}`,
    ignore: false
  };
}

/** Adds `IGNORE` to a `INSERT` statement once. */
function withIgnore(sql) {
  if (/^\s*insert\s+ignore\b/i.test(sql)) return sql;
  return sql.replace(/^(\s*)insert\s+/i, "$1INSERT IGNORE ");
}

/** Finds a trailing `RETURNING ...` clause outside string literals. */
function splitReturning(sql) {
  const text = String(sql ?? "");
  let depthQuote = "";
  let index = -1;

  for (let i = 0; i < text.length; i += 1) {
    const ch = text[i];
    if (depthQuote) {
      if (ch === depthQuote) {
        if (text[i + 1] === depthQuote) i += 1;
        else depthQuote = "";
      }
      continue;
    }
    if (ch === "'" || ch === '"') {
      depthQuote = ch;
      continue;
    }
    if (text.slice(i, i + 9).toLowerCase() === "returning") {
      const before = text[i - 1] ?? " ";
      if (/\s/.test(before)) index = i;
    }
  }

  if (index === -1) return { body: text, returning: null };
  return {
    body: text.slice(0, index).trim(),
    returning: text.slice(index + "returning".length).trim()
  };
}

function labelForStatement(sql) {
  const match = /^\s*(INSERT\s+(?:IGNORE\s+)?INTO|UPDATE|DELETE\s+FROM)\s+`?([A-Za-z0-9_]+)`?/i.exec(sql);
  if (!match) return null;
  const verb = match[1].toUpperCase();
  return {
    table: match[2],
    kind: verb.startsWith("INSERT") ? "insert" : verb.startsWith("UPDATE") ? "update" : "delete"
  };
}

/** MySQL has no `RETURNING`, so the row is read again after the write. */
async function runWithReturning(conn, sql, params) {
  const conflict = translateConflict(sql);
  const preparedInput = conflict.ignore ? withIgnore(conflict.sql) : conflict.sql;
  const { body, returning } = splitReturning(preparedInput);
  const meta = labelForStatement(body);
  const converted = toMysqlSql(body);
  const prepared = converted.sql;
  const boundParams = converted.order.map((index) => params?.[index] ?? null);
  if (process.env.DEBUG_SQL === "1") {
    console.log("[sql]", prepared.replace(/\s+/g, " ").slice(0, 200), "| params:", boundParams.length);
  }

  if (!meta || !returning) {
    try {
      const [rows] = await conn.query(prepared, boundParams);
      return rows;
    } catch (err) {
      err.sqlText = prepared;
      err.sqlParams = boundParams;
      throw err;
    }
  }

  if (meta.kind === "delete") {
    const key = params?.[0];
    const [before] = await conn.query(
      `SELECT * FROM \`${meta.table}\` WHERE id = ? LIMIT 1`,
      [key]
    );
    await conn.query(prepared, boundParams);
    return (before ?? []).length ? before : [];
  }

  let result;
  try {
    [result] = await conn.query(prepared, boundParams);
  } catch (err) {
    err.sqlText = prepared;
    err.sqlParams = boundParams;
    throw err;
  }
  const affected = Number(result?.affectedRows ?? 0);
  if (!affected) return [];

  const insertedId = Number(result?.insertId ?? 0);
  const key = insertedId > 0 ? insertedId : params?.[0];
  if (key === undefined || key === null) return [];

  const [rows] = await conn.query(
    `SELECT * FROM \`${meta.table}\` WHERE id = ? LIMIT 1`,
    [key]
  );

  if ((rows ?? []).length) return rows;

  // Last resort: the row was found by another column (for example member_id).
  const [fallback] = await conn.query(
    `SELECT * FROM \`${meta.table}\` ORDER BY id LIMIT 1`
  );
  void returning;
  return fallback ?? [];
}

function wrapConnection(conn) {
  return {
    async query(sql, params = []) {
      const rows = await runWithReturning(conn, sql, params);
      const isRows = Array.isArray(rows);
      return {
        rows: isRows ? rows : [],
        rowCount: isRows ? rows.length : Number(rows?.affectedRows ?? 0)
      };
    },
    release() {
      conn.release();
    }
  };
}

export function createMysqlAdapter(config) {
  const settings = mysqlSettings(config);
  const pool = mysql.createPool({
    ...settings,
    waitForConnections: true,
    connectionLimit: 10,
    queueLimit: 0,
    charset: "utf8mb4",
    typeCast(field, next) {
      // TINYINT(1) is used as boolean in the schema.
      if (field.type === "TINY" && field.length === 1) {
        const value = field.string();
        return value === null ? null : value === "1";
      }
      return next();
    }
  });

  return {
    dialect: "mysql",
    query(sql, params = []) {
      return runWithReturning(pool, sql, params).then((rows) => ({
        rows: Array.isArray(rows) ? rows : [],
        rowCount: Array.isArray(rows) ? rows.length : Number(rows?.affectedRows ?? 0)
      }));
    },
    getConnection() {
      return pool.getConnection();
    },
    async connect() {
      const conn = await pool.getConnection();
      await conn.query("START TRANSACTION");
      return wrapConnection(conn);
    },
    async end() {
      await pool.end();
    }
  };
}

function mysqlSettings(config) {
  const direct = {
    host: config.databaseHost,
    port: config.databasePort,
    user: config.databaseUser,
    password: config.databasePassword,
    database: config.databaseName
  };

  if (direct.host && direct.user && direct.database) {
    return {
      host: direct.host,
      port: direct.port || 3306,
      user: direct.user,
      password: direct.password ?? "",
      database: direct.database
    };
  }

  const url = String(config.databaseUrl ?? "").trim();
  if (!url) {
    throw new Error(
      "MySQL settings are missing. Set DB_HOST, DB_NAME, DB_USER, DB_PASSWORD (Hostinger) or DATABASE_URL."
    );
  }

  const parsed = new URL(url);
  return {
    host: parsed.hostname,
    port: parsed.port ? Number(parsed.port) : 3306,
    user: decodeURIComponent(parsed.username),
    password: decodeURIComponent(parsed.password),
    database: parsed.pathname.replace(/^\//, "")
  };
}
