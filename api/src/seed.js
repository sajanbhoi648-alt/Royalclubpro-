// Creates the database file and the first admin account.
// Run: ADMIN_EMAIL=you@example.com ADMIN_PASSWORD="StrongPass123" npm run seed

import { seed, db } from "./db.js";

seed();
const admins = db.prepare("SELECT email, created_at FROM admins").all();
console.log("Admins:", admins);
