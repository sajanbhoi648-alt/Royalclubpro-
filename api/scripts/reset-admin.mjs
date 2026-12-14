// Reset an admin password.
// Run on the server, in the API folder:  node scripts/reset-admin.mjs email newPassword
import bcrypt from "bcryptjs";
import { db } from "../src/db.js";

const email = String(process.argv[2] ?? "").trim().toLowerCase();
const password = String(process.argv[3] ?? "");

if (!email || password.length < 8) {
  console.error("Usage: node scripts/reset-admin.mjs <email> <newPassword>");
  console.error("The password must be at least 8 characters.");
  process.exit(1);
}

const admin = db.prepare("SELECT id, email FROM admins WHERE email = ?").get(email);
if (!admin) {
  const rows = db.prepare("SELECT email FROM admins").all();
  console.error(`No admin with email ${email}.`);
  console.error(`Admins in this database: ${rows.map((row) => row.email).join(", ") || "none"}`);
  process.exit(1);
}

db.prepare("UPDATE admins SET password_hash = ?, disabled = 0 WHERE id = ?").run(
  bcrypt.hashSync(password, 10),
  admin.id,
);
db.prepare("DELETE FROM admin_sessions WHERE admin_id = ?").run(admin.id);
console.log(`Password updated for ${admin.email}. Old sessions are signed out.`);
