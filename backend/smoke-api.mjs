import pkg from "mysql-memory-server";
import { spawn } from "node:child_process";

const { createDB } = pkg;
const db = await createDB({ version: "8.0.40" });
const port = 4177;
const base = `http://127.0.0.1:${port}`;

const child = spawn(process.execPath, ["src/server.js"], {
  env: {
    ...process.env,
    PORT: String(port),
    DEBUG_SQL: "1",
    NODE_ENV: "production",
    DB_HOST: "127.0.0.1",
    DB_PORT: String(db.port),
    DB_NAME: db.dbName,
    DB_USER: db.username,
    DB_PASSWORD: "",
    BOOTSTRAP_ADMIN_EMAIL: "admin@royalclubpro.store",
    BOOTSTRAP_ADMIN_PASSWORD: "AdminPass123!",
    OTP_PROVIDER: "none",
    PAYMENT_WATCHER_INTERVAL_SECONDS: "3600"
  },
  stdio: ["ignore", "pipe", "pipe"]
});

child.stdout.on("data", (d) => process.stdout.write(`[srv] ${d}`));
child.stderr.on("data", (d) => process.stdout.write(`[err] ${d}`));

async function waitForHealth(timeoutMs = 60000) {
  const start = Date.now();
  while (Date.now() - start < timeoutMs) {
    try {
      const res = await fetch(`${base}/health`);
      if (res.ok) return true;
    } catch {}
    await new Promise((r) => setTimeout(r, 500));
  }
  return false;
}

async function call(method, path, body, headers = {}) {
  const res = await fetch(`${base}${path}`, {
    method,
    headers: { "content-type": "application/json", ...headers },
    body: body ? JSON.stringify(body) : undefined
  });
  const text = await res.text();
  let json;
  try {
    json = JSON.parse(text);
  } catch {
    json = text.slice(0, 300);
  }
  return { status: res.status, json };
}

const results = [];
function check(name, ok, extra = "") {
  results.push({ name, ok });
  console.log(`${ok ? "PASS" : "FAIL"} ${name}${extra ? ` :: ${extra}` : ""}`);
}

try {
  const healthy = await waitForHealth();
  check("health", healthy);
  if (!healthy) throw new Error("server did not start");

  const phone = "9172264511";
  const signup = await call("POST", "/signup.php", {
    full_name: "Test Member",
    username: "testmember",
    email: "member@royalclubpro.store",
    phone,
    password: "MemberPass123!"
  });
  check("signup", signup.status === 200 || signup.status === 201, JSON.stringify(signup.json).slice(0, 200));

  const login = await call("POST", "/login.php", { login_id: phone, password: "MemberPass123!" });
  check("login", login.status === 200 && Boolean(login.json?.token), JSON.stringify(login.json).slice(0, 200));

  const token = login.json?.token;
  const auth = token ? { authorization: `Bearer ${token}` } : {};

  const markets = await call("GET", "/markets", null, auth);
  check("markets", markets.status === 200, JSON.stringify(markets.json).slice(0, 200));

  const session = await call("GET", "/session.php", null, auth);
  check("session", session.status === 200, JSON.stringify(session.json).slice(0, 200));

  const adminLogin = await call("POST", "/admin/auth/login", {
    adminEmail: "admin@royalclubpro.store",
    password: "AdminPass123!"
  });
  check("admin login", adminLogin.status === 200, JSON.stringify(adminLogin.json).slice(0, 200));

  const adminToken = adminLogin.json?.accessToken;
  const adminAuth = adminToken ? { authorization: `Bearer ${adminToken}` } : {};

  const adminUsers = await call("GET", "/admin/users", null, adminAuth);
  check("admin users", adminUsers.status === 200, JSON.stringify(adminUsers.json).slice(0, 200));

  const adminDash = await call("GET", "/admin/summary", null, adminAuth);
  check("admin summary", adminDash.status === 200, JSON.stringify(adminDash.json).slice(0, 200));

  const adminOverview = await call("GET", "/admin/dashboard/overview", null, adminAuth);
  check("admin overview", adminOverview.status === 200, JSON.stringify(adminOverview.json).slice(0, 200));

  const adminConfig = await call("GET", "/admin/config", null, adminAuth);
  check("admin config", adminConfig.status === 200, JSON.stringify(adminConfig.json).slice(0, 200));

  const adminAppData = await call("GET", "/admin/app-data", null, adminAuth);
  check("admin app-data", adminAppData.status === 200, JSON.stringify(adminAppData.json).slice(0, 200));

  const createdMarket = await call(
    "POST",
    "/admin/markets",
    { marketName: "ANMOL MORNING", openTime: "10:20 AM", closeTime: "12:00 PM", sortOrder: 1 },
    adminAuth
  );
  check("create market", createdMarket.status === 201 || createdMarket.status === 200, JSON.stringify(createdMarket.json).slice(0, 200));
  const marketId = createdMarket.json?.id ?? createdMarket.json?.marketId;

  const declare = await call(
    "POST",
    "/admin/markets/declare-result",
    { marketId, session: "OPEN", pana: "369", digit: "8" },
    adminAuth
  );
  check("declare result", declare.status === 200 || declare.status === 201, JSON.stringify(declare.json).slice(0, 300));

  const notifications = await call("GET", "/notifications", null, auth);
  check("notifications", notifications.status === 200, JSON.stringify(notifications.json).slice(0, 200));
} catch (err) {
  console.error("SMOKE ERROR", err.message);
} finally {
  child.kill("SIGKILL");
  await db.stop();
  const failed = results.filter((r) => !r.ok);
  console.log(`SUMMARY ${results.length - failed.length}/${results.length} passed`);
  process.exit(failed.length ? 1 : 0);
}
