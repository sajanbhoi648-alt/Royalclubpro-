import { loadConfig } from "../config.js";
import { hashSecret } from "../crypto/security.js";
import { createPool } from "../db/pool.js";
import { ensureSchema } from "../db/initDb.js";

function recentDateLabel(daysAgo) {
  const d = new Date(Date.now() - daysAgo * 86_400_000);
  return d.toLocaleDateString("en-US", { month: "short", day: "2-digit" });
}

const DEFAULT_MARKETS = [
  ["mkt-1", "ANMOL MORNING", "10:20 AM", "12:00 PM", "*** - ** - ***", true],
  ["mkt-2", "MADHUR MORNING", "11:30 AM", "12:30 PM", "*** - ** - ***", true],
  ["mkt-3", "SRIDEVI", "11:35 AM", "12:35 PM", "*** - ** - ***", true],
  ["mkt-4", "TIME BAZAAR", "01:00 PM", "03:00 PM", "*** - ** - ***", true],
  ["mkt-5", "MADHUR DAY", "01:30 PM", "02:30 PM", "*** - ** - ***", true],
  ["mkt-6", "MILAN DAY", "03:00 PM", "05:00 PM", "*** - ** - ***", true],
  ["mkt-7", "RAJDHANI DAY", "03:10 PM", "05:10 PM", "*** - ** - ***", true],
  ["mkt-8", "KALYAN", "04:10 PM", "06:10 PM", "*** - ** - ***", true],
  ["mkt-9", "SRIDEVI NIGHT", "07:00 PM", "08:00 PM", "*** - ** - ***", true],
  ["mkt-10", "MADHUR NIGHT", "08:30 PM", "10:30 PM", "*** - ** - ***", true],
  ["mkt-11", "MILAN NIGHT", "09:00 PM", "11:00 PM", "*** - ** - ***", true],
  ["mkt-12", "KALYAN NIGHT", "09:20 PM", "11:25 PM", "*** - ** - ***", true],
  ["mkt-13", "RAJDHANI NIGHT", "09:30 PM", "11:45 PM", "*** - ** - ***", true],
  ["mkt-14", "MAIN BAZAR", "09:45 PM", "12:05 AM", "*** - ** - ***", true]
];

async function runSeed() {
  const config = loadConfig();
  const pool = createPool(config);

  try {
    await ensureSchema(pool);

    const today = recentDateLabel(0);
    for (let i = 0; i < DEFAULT_MARKETS.length; i++) {
      const [id, marketName, openTime, closeTime, resultDisplay, isOpen] = DEFAULT_MARKETS[i];
      await pool.query(
        `INSERT INTO markets (id, market_name, open_time, close_time, result_display, is_open, sort_order)
         VALUES ($1, $2, $3, $4, $5, $6, $7)
         ON CONFLICT (id) DO NOTHING`,
        [id, marketName, openTime, closeTime, resultDisplay, isOpen, i + 1]
      );
      await pool.query(
        `INSERT INTO market_chart_rows (market_id, date_label, result_display, sort_order)
         VALUES ($1, $2, $3, 1)
         ON CONFLICT (market_id, date_label) DO NOTHING`,
        [id, today, resultDisplay]
      );
    }

    await pool.query(
      `INSERT INTO announcements (id, title, summary, full_content, badge, is_pinned)
       VALUES ($1, $2, $3, $4, $5, TRUE)
       ON CONFLICT (id) DO NOTHING`,
      [
        "ANN-WELCOME",
        "ROYAL CLUB PRO Live Notice Board",
        "Official market schedules, live result updates, and security alerts are synced in real time.",
        "Welcome to ROYAL CLUB PRO. Always keep your 4-digit MPIN confidential and verify official results directly inside Market Results.",
        "OFFICIAL"
      ]
    );

    await pool.query(`INSERT INTO app_config (id) VALUES ('default') ON CONFLICT (id) DO NOTHING`);

    let adminEmail = (process.env.BOOTSTRAP_ADMIN_EMAIL ?? "").trim().toLowerCase();
    let adminPassword = process.env.BOOTSTRAP_ADMIN_PASSWORD ?? "";
    if (!adminEmail && !adminPassword) {
      adminEmail = "admin@royalclub.pro";
      adminPassword = "admin12345";
    }
    const adminName = (process.env.BOOTSTRAP_ADMIN_NAME ?? "Royal Club Admin").trim();
    const adminRole = (process.env.BOOTSTRAP_ADMIN_ROLE ?? "Super Admin").trim();

    if (adminEmail || adminPassword) {
      if (!adminEmail || !adminEmail.includes("@")) {
        console.warn("[seed] BOOTSTRAP_ADMIN_EMAIL invalid; using default admin@royalclub.pro.");
        adminEmail = "admin@royalclub.pro";
      }
      if (adminPassword.length < 8) {
        console.warn("[seed] BOOTSTRAP_ADMIN_PASSWORD too short; using default.");
        adminPassword = "admin12345";
      }
      const passwordHash = hashSecret(adminPassword);
      await pool.query(
        `INSERT INTO admins (admin_id, full_name, email, password_hash, role_label, is_active)
         VALUES ('ADM-ROOT', $1, $2, $3, $4, TRUE)
         ON CONFLICT (admin_id) DO UPDATE
           SET email = EXCLUDED.email,
               full_name = EXCLUDED.full_name,
               password_hash = EXCLUDED.password_hash,
               role_label = EXCLUDED.role_label,
               is_active = TRUE`,
        [adminName, adminEmail, passwordHash, adminRole]
      );
      console.log(`[seed] Bootstrapped real admin account for ${adminEmail}.`);
    } else {
      console.log(
        "[seed] Skipping admin creation (set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD to create an admin account)."
      );
    }

    console.log("[seed] Schema and initial market catalog verified.");
  } finally {
    await pool.end();
  }
}

runSeed().catch((err) => {
  console.error("[seed] Failed:", err);
  process.exit(1);
});
