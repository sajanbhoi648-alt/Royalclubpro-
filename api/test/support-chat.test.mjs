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
const { adminRouter } = await import("../src/routes/admin.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json({ limit: "12mb" }));
app.use("/api", appRouter);
app.use("/api", adminRouter);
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
  const phone = `90000002${String(seq).padStart(2, "0")}`;
  db.prepare(
    "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(id, phone, name, "x", 0, now());
  db.prepare(
    "INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(newId(), id, token, `refresh-${seq}`, now(), new Date(Date.now() + 86400000).toISOString());
  return { id, phone, token };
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

function makeAdmin(name = "Rohit", permissions = null) {
  seq += 1;
  const id = newId();
  const token = `support-admin-token-${seq}`;
  db.prepare(
    "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, ?, 0, ?)",
  ).run(id, `admin${seq}@test.local`, name, "x", permissions === null ? null : JSON.stringify(permissions), now());
  db.prepare("INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)").run(
    token,
    id,
    now(),
    new Date(Date.now() + 86400000).toISOString(),
  );
  return { id, token };
}

async function adminCall(method, url, body, token) {
  const res = await fetch(`${base}${url}`, {
    method,
    headers: { "content-type": "application/json", cookie: `rc_admin=${token}` },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  return { status: res.status, body: await res.json() };
}

test("admin console lists chats, sends replies and closes the chat", async () => {
  const user = makeUser("Sitaram Bhagava");
  const started = await call(
    "POST",
    "/support/chat/threads",
    { category: "TECHNICAL", reason: "Deposit", message: "Deposit not added" },
    user.token,
  );
  const id = started.body.id;

  const noAccess = makeAdmin("No Access", []);
  assert.equal((await adminCall("GET", "/admin/support/chats", undefined, noAccess.token)).status, 403);

  const admin = makeAdmin("Rohit");
  const list = await adminCall("GET", "/admin/support/chats", undefined, admin.token);
  assert.equal(list.status, 200);
  const row = list.body.find((item) => item.id === id);
  assert.equal(row.userName, "Sitaram Bhagava");
  assert.equal(row.reason, "Deposit");
  assert.equal(row.unread, 1);
  assert.equal(row.lastMessage, "Deposit not added");

  const badges = await adminCall("GET", "/admin/sidebar-badges", undefined, admin.token);
  assert.ok(badges.body.support >= 1);

  const opened = await adminCall("GET", `/admin/support/chats/${id}`, undefined, admin.token);
  assert.equal(opened.status, 200);
  assert.equal(opened.body.user.phone, user.phone);
  assert.equal(opened.body.thread.messages.length, 2);
  assert.equal(db.prepare("SELECT admin_unread FROM support_chat_threads WHERE id = ?").get(id).admin_unread, 0);

  const replied = await adminCall(
    "POST",
    `/admin/support/chats/${id}/messages`,
    { body: "We are checking your deposit." },
    admin.token,
  );
  assert.equal(replied.status, 201);
  const reply = replied.body.thread.messages.at(-1);
  assert.equal(reply.sender, "ADMIN");
  assert.equal(reply.senderName, "Rohit");
  assert.equal(reply.body, "We are checking your deposit.");
  assert.equal(replied.body.thread.status, "OPEN");

  // The member app reads the reply through its normal thread poll.
  const memberView = await call("GET", `/support/chat/threads/${id}`, undefined, user.token);
  assert.equal(memberView.status, 200);
  assert.equal(memberView.body.messages.at(-1).senderName, "Rohit");
  assert.equal(memberView.body.unread, 0);

  // The reply is also saved in the member's in-app notification list with the thread id.
  const notifications = await call("GET", "/notifications", undefined, user.token);
  assert.equal(notifications.status, 200);
  const note = notifications.body.find((item) => item.threadId === id);
  assert.ok(note);
  assert.equal(note.title, "Rohit replied to your chat");
  assert.equal(note.description, "We are checking your deposit.");
  assert.equal(note.isRead, false);
  assert.equal(note.category, "ACCOUNT");

  const empty = await adminCall("POST", `/admin/support/chats/${id}/messages`, { body: "  " }, admin.token);
  assert.equal(empty.status, 400);

  const closed = await adminCall("POST", `/admin/support/chats/${id}/close`, {}, admin.token);
  assert.equal(closed.status, 200);
  assert.equal(closed.body.thread.status, "RESOLVED");

  const blocked = await adminCall("POST", `/admin/support/chats/${id}/messages`, { body: "Late reply" }, admin.token);
  assert.equal(blocked.status, 400);
  const closedList = await adminCall("GET", "/admin/support/chats?status=RESOLVED", undefined, admin.token);
  assert.equal(closedList.body.some((item) => item.id === id), true);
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
  assert.equal(file.headers.get("accept-ranges"), "bytes");
  assert.deepEqual(file.buffer, bytes);

  // Phone players stream audio with a Range request and expect a partial reply.
  const part = await fetch(`${base}${attachment.url}`, { headers: { Range: "bytes=0-3" } });
  assert.equal(part.status, 206);
  assert.equal(part.headers.get("content-range"), `bytes 0-3/${bytes.length}`);
  assert.equal(part.headers.get("content-length"), "4");
  assert.deepEqual(Buffer.from(await part.arrayBuffer()), bytes.subarray(0, 4));

  const openEnded = await fetch(`${base}${attachment.url}`, { headers: { Range: "bytes=4-" } });
  assert.equal(openEnded.status, 206);
  assert.equal(openEnded.headers.get("content-range"), `bytes 4-${bytes.length - 1}/${bytes.length}`);
  assert.deepEqual(Buffer.from(await openEnded.arrayBuffer()), bytes.subarray(4));
});
