// Checks that the admin APK upload accepts only safe .apk files with real APK
// bytes, caps the size, and that downloads stay inside the apk folder.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import http from "node:http";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-upload-hardening-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");
process.env.DATA_DIR = path.join(tempDir, "data");

const { db, newId, now } = await import("../src/db.js");
const { adminRouter } = await import("../src/routes/admin.js");
const { publicRouter } = await import("../src/routes/public.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", adminRouter);
app.use("/api", publicRouter);
app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  res.status(status).json({ error: error.message });
});
const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}/api`;

test.after(() => {
  server.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});

const adminId = newId();
const adminToken = "test-admin-session";
db.prepare(
  "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, NULL, 0, ?)",
).run(adminId, "admin@test.local", "Test Admin", "x", now());
db.prepare(
  "INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)",
).run(adminToken, adminId, now(), new Date(Date.now() + 86400000).toISOString());

const apkDir = path.join(process.env.DATA_DIR, "apk");
const ZIP = Buffer.from([0x50, 0x4b, 0x03, 0x04]);

function uploadUrl(query) {
  const params = new URLSearchParams({ versionCode: "10", versionName: "1.0.0", ...query });
  return `${base}/admin/app-releases/upload?${params.toString()}`;
}

function upload(query, body, extraHeaders = {}) {
  return fetch(uploadUrl(query), {
    method: "POST",
    headers: { "content-type": "application/octet-stream", cookie: `rc_admin=${adminToken}`, ...extraHeaders },
    body,
  });
}

function releaseCount() {
  return db.prepare("SELECT COUNT(*) AS n FROM app_releases").get().n;
}

test("an upload without admin login is refused", async () => {
  const response = await fetch(uploadUrl({ fileName: "app.apk" }), {
    method: "POST",
    body: Buffer.concat([ZIP, Buffer.from("data")]),
  });
  assert.equal(response.status, 401);
});

test("file names with folders or other extensions are refused", async () => {
  for (const name of ["../evil.apk", "..\\evil.apk", "evil.txt", "a..apk", "sub/app.apk", ".apk"]) {
    const response = await upload({ fileName: name }, Buffer.concat([ZIP, Buffer.from("data")]));
    assert.equal(response.status, 400, `${name} must be refused`);
  }
  assert.equal(fs.existsSync(path.join(process.env.DATA_DIR, "evil.apk")), false);
  assert.equal(releaseCount(), 0);
});

test("content that is not an APK is refused", async () => {
  const response = await upload({ fileName: "fake.apk" }, Buffer.from("this is not an apk"));
  assert.equal(response.status, 400);
  assert.equal(fs.existsSync(path.join(apkDir, "fake.apk")), false);
  assert.equal(fs.existsSync(path.join(apkDir, "fake.apk")), false);
  const parts = fs.existsSync(apkDir) ? fs.readdirSync(apkDir).filter((f) => f.endsWith(".part")) : [];
  assert.equal(parts.length, 0, "no temp file is left behind");
  assert.equal(releaseCount(), 0);
});

test("a too large upload is refused by the content-length header", async () => {
  const previous = process.env.MAX_APK_BYTES;
  process.env.MAX_APK_BYTES = "64";
  try {
    const response = await upload({ fileName: "big.apk" }, Buffer.concat([ZIP, Buffer.alloc(500)]));
    assert.equal(response.status, 413);
  } finally {
    if (previous === undefined) delete process.env.MAX_APK_BYTES;
    else process.env.MAX_APK_BYTES = previous;
  }
  assert.equal(fs.existsSync(path.join(apkDir, "big.apk")), false);
  assert.equal(releaseCount(), 0);
});

test("a too large chunked upload is stopped while it streams", async () => {
  const previous = process.env.MAX_APK_BYTES;
  process.env.MAX_APK_BYTES = "64";
  try {
    const url = new URL(uploadUrl({ fileName: "big-chunked.apk" }));
    const result = await new Promise((resolve, reject) => {
      const request = http.request(
        {
          hostname: url.hostname,
          port: url.port,
          path: url.pathname + url.search,
          method: "POST",
          headers: {
            cookie: `rc_admin=${adminToken}`,
            "content-type": "application/octet-stream",
            "transfer-encoding": "chunked",
          },
        },
        (res) => {
          let text = "";
          res.on("data", (part) => (text += part));
          res.on("end", () => resolve({ status: res.statusCode, text }));
        },
      );
      request.on("error", (error) => {
        // The server can close the socket after it sends the 413.
        if (error.code !== "EPIPE" && error.code !== "ECONNRESET") reject(error);
      });
      request.write(Buffer.concat([ZIP, Buffer.alloc(40)]));
      request.write(Buffer.alloc(100));
      request.write(Buffer.alloc(100));
      request.end();
    });
    assert.equal(result.status, 413);
  } finally {
    if (previous === undefined) delete process.env.MAX_APK_BYTES;
    else process.env.MAX_APK_BYTES = previous;
  }
  const name = "big-chunked.apk";
  assert.equal(fs.existsSync(path.join(apkDir, name)), false);
  const parts = fs.existsSync(apkDir) ? fs.readdirSync(apkDir).filter((f) => f.endsWith(".part")) : [];
  assert.equal(parts.length, 0, "no temp file is left behind");
  assert.equal(releaseCount(), 0);
});

test("a valid APK is saved with its hash and release row", async () => {
  const body = Buffer.concat([ZIP, Buffer.from("release-10-payload")]);
  const response = await upload({ fileName: "royal-club-10.apk" }, body);
  assert.equal(response.status, 201);
  const json = await response.json();
  assert.equal(json.fileName, "royal-club-10.apk");
  assert.equal(json.fileSizeBytes, body.length);
  assert.equal(json.sha256, crypto.createHash("sha256").update(body).digest("hex"));
  const saved = fs.readFileSync(path.join(apkDir, "royal-club-10.apk"));
  assert.deepEqual(saved, body);
  assert.equal(releaseCount(), 1);
});

test("the download route does not serve files outside the apk folder", async () => {
  fs.mkdirSync(path.join(process.env.DATA_DIR, "apk"), { recursive: true });
  fs.writeFileSync(path.join(process.env.DATA_DIR, "secret.txt"), "top secret");
  const id = newId();
  db.prepare(
    `INSERT INTO app_releases (id, version_code, version_name, release_notes, file_name,
      file_size_bytes, sha256, force_update, active, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, 0, 0, ?)`,
  ).run(id, 99, "9.9.9", "", "../secret.txt", 10, "x", now());
  const response = await fetch(`${base}/app-releases/${id}/download`);
  const text = await response.text();
  assert.equal(response.status, 404);
  assert.equal(text.includes("top secret"), false);
});
