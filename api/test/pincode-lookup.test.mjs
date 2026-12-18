// Checks the public PIN code -> city/state lookup used by the signup form.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-pincode-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { publicRouter } = await import("../src/routes/public.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", publicRouter);
app.use((_req, res) => res.status(404).json({ error: "Route not found." }));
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

test("returns city and state for a known PIN code", async () => {
  const res = await fetch(`${base}/pincode/411001`);
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), {
    pincode: "411001",
    city: "Pune",
    state: "Maharashtra",
  });
});

test("returns the correct state for a Telangana PIN code", async () => {
  const res = await fetch(`${base}/pincode/500001`);
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), {
    pincode: "500001",
    city: "Hyderabad",
    state: "Telangana",
  });
});

test("returns 404 for an unknown or malformed PIN code", async () => {
  for (const pin of ["000000", "999999", "abc123", "41100"]) {
    const res = await fetch(`${base}/pincode/${pin}`);
    assert.equal(res.status, 404, `PIN ${pin} should not be found`);
  }
});
