// Checks that a staff account cannot grant itself or others more permissions
// than it already has.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-staff-perms-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now } = await import("../src/db.js");
const { adminRouter } = await import("../src/routes/admin.js");
const { HttpError } = await import("../src/http.js");
const { adminPermissions } = await import("../src/auth.js");

const app = express();
app.use(express.json());
app.use("/api", adminRouter);
app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  res.status(status).json({ error: error.message });
});
const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}/api`;

function seedAdmin(email, permissions, disabled = 0) {
  const id = newId();
  const token = `token-${id}`;
  db.prepare(
    "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
  ).run(id, email, email, "x", permissions === null ? null : JSON.stringify(permissions), disabled ? 1 : 0, now());
  db.prepare("INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)").run(
    token,
    id,
    now(),
    new Date(Date.now() + 86400000).toISOString(),
  );
  return { id, token };
}

function headers(token, extra = {}) {
  return { "content-type": "application/json", cookie: `rc_admin=${token}`, ...extra };
}

async function call(token, method, url, body) {
  return fetch(`${base}${url}`, {
    method,
    headers: headers(token),
    body: body === undefined ? undefined : JSON.stringify(body),
  });
}

test.after(() => server.close());

const full = seedAdmin("full@test.local", null);
const staffOnly = seedAdmin("staff@test.local", ["staff"]);
const walletStaff = seedAdmin("wallet@test.local", ["wallet"]);
const otherStaff = seedAdmin("other@test.local", ["staff"]);
const withUsersWallet = seedAdmin("uw@test.local", ["staff", "users.wallet"]);

test("staff cannot create an account with a permission they do not have", async () => {
  const res = await call(staffOnly.token, "POST", "/admin/staff", {
    email: "new1@test.local",
    password: "password123",
    permissions: ["users.wallet"],
  });
  assert.equal(res.status, 403);
  assert.equal(db.prepare("SELECT id FROM admins WHERE email = ?").get("new1@test.local"), undefined);
});

test("staff cannot create a full admin (all permissions)", async () => {
  const res = await call(staffOnly.token, "POST", "/admin/staff", {
    email: "new2@test.local",
    password: "password123",
    permissions: adminPermissions,
  });
  assert.equal(res.status, 403);
});

test("staff can create another staff account with only the staff permission", async () => {
  const res = await call(staffOnly.token, "POST", "/admin/staff", {
    email: "new3@test.local",
    password: "password123",
    permissions: ["staff"],
  });
  assert.equal(res.status, 201);
});

test("staff cannot disable or demote a full admin", async () => {
  const disable = await call(staffOnly.token, "PATCH", `/admin/staff/${full.id}`, { disabled: true });
  assert.equal(disable.status, 403);
  const demote = await call(staffOnly.token, "PATCH", `/admin/staff/${full.id}`, { permissions: [] });
  assert.equal(demote.status, 403);
  const row = db.prepare("SELECT disabled, permissions FROM admins WHERE id = ?").get(full.id);
  assert.equal(row.disabled, 0);
  assert.equal(row.permissions, null);
});

test("staff cannot give another staff a permission they do not have", async () => {
  const res = await call(staffOnly.token, "PATCH", `/admin/staff/${otherStaff.id}`, {
    permissions: ["staff", "markets"],
  });
  assert.equal(res.status, 403);
  const row = db.prepare("SELECT permissions FROM admins WHERE id = ?").get(otherStaff.id);
  assert.deepEqual(JSON.parse(row.permissions), ["staff"]);
});

test("staff cannot edit an account that has permissions they do not have", async () => {
  const res = await call(staffOnly.token, "PATCH", `/admin/staff/${withUsersWallet.id}`, { disabled: true });
  assert.equal(res.status, 403);
});

test("staff cannot delete a full admin or a stronger admin", async () => {
  const fullDelete = await call(staffOnly.token, "DELETE", `/admin/staff/${full.id}`);
  assert.equal(fullDelete.status, 403);
  const strongDelete = await call(staffOnly.token, "DELETE", `/admin/staff/${withUsersWallet.id}`);
  assert.equal(strongDelete.status, 403);
  assert.ok(db.prepare("SELECT id FROM admins WHERE id = ?").get(full.id));
  assert.ok(db.prepare("SELECT id FROM admins WHERE id = ?").get(withUsersWallet.id));
});

test("staff can disable another staff account with the same permissions", async () => {
  const res = await call(staffOnly.token, "PATCH", `/admin/staff/${otherStaff.id}`, { disabled: true });
  assert.equal(res.status, 204);
});

test("full admin can grant any permission and disable staff", async () => {
  const create = await call(full.token, "POST", "/admin/staff", {
    email: "new4@test.local",
    password: "password123",
    permissions: ["users.wallet", "withdrawals.approve"],
  });
  assert.equal(create.status, 201);
  const created = db.prepare("SELECT * FROM admins WHERE email = ?").get("new4@test.local");
  const patch = await call(full.token, "PATCH", `/admin/staff/${created.id}`, {
    disabled: true,
    permissions: ["users.wallet"],
  });
  assert.equal(patch.status, 204);
  const row = db.prepare("SELECT disabled, permissions FROM admins WHERE id = ?").get(created.id);
  assert.equal(row.disabled, 1);
  assert.deepEqual(JSON.parse(row.permissions), ["users.wallet"]);
});

test("staff permission checks ignore extra staff without the staff permission", async () => {
  const res = await call(walletStaff.token, "PATCH", `/admin/staff/${otherStaff.id}`, { disabled: false });
  assert.equal(res.status, 403);
});

test("a non-array permissions value does not crash the route", async () => {
  const res = await call(full.token, "PATCH", `/admin/staff/${otherStaff.id}`, { permissions: "staff" });
  assert.equal(res.status, 204);
});

test("deleting a missing staff member returns 404", async () => {
  const res = await call(full.token, "DELETE", `/admin/staff/${newId()}`);
  assert.equal(res.status, 404);
});
