// Checks that the API sends a strict CSP and frame header on normal and error
// responses. This starts the real server on a free port.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const apiDir = fileURLToPath(new URL("..", import.meta.url));
const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-security-headers-"));
const port = 42000 + Math.floor(Math.random() * 5000);

function startServer() {
  const child = spawn(process.execPath, ["src/server.js"], {
    cwd: apiDir,
    env: {
      ...process.env,
      PORT: String(port),
      DATABASE_FILE: path.join(tempDir, "test.db"),
      DATA_DIR: tempDir,
      ADMIN_EMAIL: "admin@test.local",
      ADMIN_PASSWORD: "TestPass123",
    },
    stdio: ["ignore", "pipe", "pipe"],
  });
  return new Promise((resolve, reject) => {
    let output = "";
    const timer = setTimeout(() => reject(new Error(`server did not start: ${output}`)), 10000);
    const onData = (chunk) => {
      output += chunk.toString();
      if (output.includes("listening")) {
        clearTimeout(timer);
        resolve(child);
      }
    };
    child.stdout.on("data", onData);
    child.stderr.on("data", onData);
    child.on("exit", (code) => {
      clearTimeout(timer);
      reject(new Error(`server exited with ${code}: ${output}`));
    });
  });
}

const child = await startServer();
const base = `http://127.0.0.1:${port}`;

test.after(() => {
  child.kill();
  fs.rmSync(tempDir, { recursive: true, force: true });
});

function assertHeaders(response) {
  assert.equal(response.headers.get("x-frame-options"), "DENY");
  assert.equal(
    response.headers.get("strict-transport-security"),
    "max-age=31536000; includeSubDomains",
  );
  const csp = response.headers.get("content-security-policy") || "";
  assert.match(csp, /default-src 'none'/);
  assert.match(csp, /frame-ancestors 'none'/);
  assert.match(csp, /base-uri 'none'/);
  assert.match(csp, /form-action 'none'/);
  assert.equal(response.headers.get("x-powered-by"), null);
}

test("health response has CSP and frame headers", async () => {
  const response = await fetch(`${base}/api/health`);
  assert.equal(response.status, 200);
  assertHeaders(response);
});

test("not found response has CSP and frame headers", async () => {
  const response = await fetch(`${base}/api/not-a-real-route`);
  assert.equal(response.status, 404);
  assertHeaders(response);
});

test("error response has CSP and frame headers", async () => {
  const response = await fetch(`${base}/api/admin/app-releases/upload`, { method: "POST" });
  assert.equal(response.status, 401);
  assertHeaders(response);
});

test("APK download response has CSP and frame headers", async () => {
  const releaseId = "missing-release-id";
  const response = await fetch(`${base}/api/app-releases/${releaseId}/download`);
  assert.equal(response.status, 404);
  assertHeaders(response);
});
