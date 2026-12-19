// Checks the support live chat flow used by the app:
// start chat -> welcome message -> list/open -> send message -> attachment -> close -> rating.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-support-chat-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json({ limit: "12mb" }));
app.use("/api", appRouter);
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

let seq = 0;
function makeUser(name = "Test Member") {
  seq += 1;
  const id = newId();
  const token = `support-chat-token-${seq}`;
  db.prepare(
    "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(id, `90000002${String(seq).padStart(2, "0")}`, name, "x", 0, now());
  db.prepare(
    "INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(newId(), id, token, `refresh-${seq}`, now(), new Date(Date.now() + 86400000).toISOString());
  return { id, token };
}

async function call(method, url, body, token, raw = false) {
  const res = await fetch(`${base}${url}`, {
    method,
    headers: {
      ...(raw ? {} : { "content-type": "application/json" }),
      ...(token ? { authorization: `Bearer ${token}` } : {}),
    },
    body: body === undefined ? undefined : raw ? body : JSON.stringify(body),
  });
  if (raw) return { status: res.status, headers: res.headers, buffer: Buffer.from(await res.arrayBuffer()) };
  return { status: res.status, body: await res.json() };
}

test("starting a chat opens it with a support welcome message", async () => {
  const user = makeUser("Sitaram Bhagava");
  const res = await call(
    "POST",
    "/support/chat/threads",
    { category: "TECHNICAL", reason: "Deposit", message: "" },
    user.token,
  );
  assert.equal(res.status, 201);
  const thread = res.body;
  assert.equal(thread.status, "OPEN");
  assert.equal(thread.unread, 0);
  assert.equal(thread.messages.length, 1);
  assert.equal(thread.messages[0].sender, "ADMIN");
  assert.equal(thread.messages[0].senderName, "Support Team");
  assert.match(thread.messages[0].body, /Welcome to Royal Club Pro/);
  assert.match(thread.messages[0].createdAt, /^\d{2}\/\d{2}\/\d{4} • \d{2}:\d{2} (AM|PM)$/);

  const list = await call("GET", "/support/chat/threads", undefined, user.token);
  assert.equal(list.status, 200);
  assert.equal(list.body.length, 1);
  assert.equal(list.body[0].id, thread.id);

  const other = makeUser("Other Member");
  const hidden = await call("GET", `/support/chat/threads/${thread.id}`, undefined, other.token);
  assert.equal(hidden.status, 404);
});

test("messages, close and rating follow the chat rules", async () => {
  const user = makeUser();
  const started = await call(
    "POST",
    "/support/chat/threads",
    { category: "ACCOUNT_ACCESS", reason: "Others", message: "" },
    user.token,
  );
  const id = started.body.id;

  const sent = await call("POST", `/support/chat/threads/${id}/messages`, { body: "Hello support" }, user.token);
  assert.equal(sent.status, 201);
  assert.equal(sent.body.messages.length, 2);
  assert.equal(sent.body.messages[1].sender, "USER");
  assert.equal(sent.body.messages[1].body, "Hello support");
  assert.equal(sent.body.lastMessage, "Hello support");
  assert.equal(db.prepare("SELECT admin_unread FROM support_chat_threads WHERE id = ?").get(id).admin_unread, 1);

  const empty = await call("POST", `/support/chat/threads/${id}/messages`, { body: " " }, user.token);
  assert.equal(empty.status, 400);

  const closed = await call("POST", `/support/chat/threads/${id}/close`, {}, user.token);
  assert.equal(closed.status, 200);
  assert.equal(closed.body.status, "RESOLVED");

  const blocked = await call("POST", `/support/chat/threads/${id}/messages`, { body: "After close" }, user.token);
  assert.equal(blocked.status, 400);

  const rated = await call("POST", `/support/chat/threads/${id}/rating`, { rating: 5 }, user.token);
  assert.equal(rated.status, 200);
  assert.equal(db.prepare("SELECT rating FROM support_chat_threads WHERE id = ?").get(id).rating, 5);

  const badRating = await call("POST", `/support/chat/threads/${id}/rating`, { rating: 9 }, user.token);
  assert.equal(badRating.status, 400);
});

test("an image attachment is saved and can be opened again", async () => {
  const user = makeUser();
  const started = await call(
    "POST",
    "/support/chat/threads",
    { category: "TECHNICAL", reason: "Withdraw", message: "" },
    user.token,
  );
  const id = started.body.id;
  const bytes = Buffer.from("fake-png-bytes");
  const res = await call(
    "POST",
    `/support/chat/threads/${id}/messages`,
    {
      body: "",
      attachment: {
        kind: "IMAGE",
        mime: "image/png",
        fileName: "proof.png",
        dataBase64: bytes.toString("base64"),
      },
    },
    user.token,
  );
  assert.equal(res.status, 201);
  const attachment = res.body.messages.at(-1).attachment;
  assert.equal(attachment.kind, "IMAGE");
  assert.equal(attachment.fileName, "proof.png");
  assert.equal(attachment.url, `/support/attachments/${attachment.id}`);

  const file = await call("GET", attachment.url, undefined, undefined, true);
  assert.equal(file.status, 200);
  assert.equal(file.headers.get("content-type"), "image/png");
  assert.deepEqual(file.buffer, bytes);
});
