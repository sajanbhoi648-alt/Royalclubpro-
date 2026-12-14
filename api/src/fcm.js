import crypto from "node:crypto";
import { db, now } from "./db.js";

const TOPIC = String(process.env.FCM_BROADCAST_TOPIC || "royal_club_all").trim() || "royal_club_all";
const CHANNEL = String(process.env.FCM_ANDROID_CHANNEL_ID || "rcp_top_alerts").trim();
const CLICK_ACTION = "OPEN_ROYAL_ALERTS";

function parseAccount(raw) {
  const text = String(raw || "").trim();
  if (!text) return null;
  const candidates = [text];
  try {
    candidates.push(Buffer.from(text, "base64").toString("utf8"));
  } catch {
    /* not base64 */
  }
  for (const candidate of candidates) {
    try {
      const parsed = JSON.parse(candidate);
      if (parsed && parsed.client_email && parsed.private_key) return parsed;
    } catch {
      /* try next */
    }
  }
  return null;
}

let account = parseAccount(process.env.FIREBASE_SERVICE_ACCOUNT_KEY);
let cachedToken = { value: null, expiresAt: 0 };
let lastError = "";

export function isConfigured() {
  return Boolean(account);
}

export function pushStatus() {
  const row = db
    .prepare("SELECT COUNT(DISTINCT token) AS n FROM fcm_tokens WHERE is_active = 1")
    .get();
  return {
    firebaseConfigured: Boolean(account),
    configured: Boolean(account),
    projectId: account?.project_id || "",
    topic: TOPIC,
    channelId: CHANNEL,
    devices: row?.n || 0,
    lastError,
  };
}

const b64url = (value) =>
  Buffer.from(value).toString("base64").replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");

async function accessToken() {
  if (cachedToken.value && Date.now() < cachedToken.expiresAt - 60_000) return cachedToken.value;
  const iat = Math.floor(Date.now() / 1000);
  const claim = {
    iss: account.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat,
    exp: iat + 3600,
  };
  const unsigned = `${b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }))}.${b64url(JSON.stringify(claim))}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(unsigned);
  const signature = signer
    .sign(account.private_key, "base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${unsigned}.${signature}`,
  });
  const json = await res.json().catch(() => ({}));
  if (!res.ok || !json.access_token) {
    throw new Error(json.error_description || json.error || "Google token request failed.");
  }
  cachedToken = { value: json.access_token, expiresAt: Date.now() + Number(json.expires_in || 3600) * 1000 };
  return cachedToken.value;
}

function devicesForUser(userId) {
  if (userId) {
    return db
      .prepare("SELECT DISTINCT token FROM fcm_tokens WHERE is_active = 1 AND user_id = ?")
      .all(userId)
      .map((row) => row.token);
  }
  return db
    .prepare("SELECT DISTINCT token FROM fcm_tokens WHERE is_active = 1")
    .all()
    .map((row) => row.token);
}

function messageFor(target, title, body, data) {
  const payload = {};
  for (const [key, value] of Object.entries({ ...(data || {}), title, body })) {
    if (value !== undefined && value !== null) payload[key] = String(value);
  }
  if (!payload.navigate_to) payload.navigate_to = "notifications";
  const message = {
    data: payload,
    android: {
      priority: "HIGH",
      notification: {
        title,
        body,
        channel_id: CHANNEL,
        sound: "default",
        click_action: CLICK_ACTION,
        icon: "ic_notification_crown",
        color: "#FF3B137A",
      },
    },
  };
  // Top level notification: the phone draws the tray card itself when the app is
  // closed. Without it FCM treats the message as data-only.
  message.notification = { title, body };
  if (target.token) message.token = target.token;
  else message.topic = TOPIC;
  return message;
}

async function sendOne(token, message) {
  const target = message.token ? `token:${String(message.token).slice(0, 12)}...` : `topic:${message.topic}`;
  const res = await fetch(`https://fcm.googleapis.com/v1/projects/${account.project_id}/messages:send`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
    body: JSON.stringify({ message }),
  });
  const json = await res.json().catch(() => ({}));
  if (!res.ok) {
    const detail = json?.error?.details?.map((item) => item.errorCode).filter(Boolean).join(",") || "";
    console.error(
      `FCM send failed target=${target} http=${res.status} status=${json?.error?.status || ""} code=${detail} message=${json?.error?.message || res.statusText}`,
    );
    const error = new Error(json?.error?.message || res.statusText || "FCM send failed.");
    error.code = json?.error?.status || "";
    error.detail = detail;
    throw error;
  }
  console.log(`FCM accepted target=${target} id=${json.name || "unknown"}`);
  return json;
}

/** Sends one push to every saved device, or to the broadcast topic when no device is known. */
export async function sendPush({ title, body, data, userId } = {}) {
  if (!account) return { ok: false, sent: 0, failed: 0, error: "FIREBASE_SERVICE_ACCOUNT_KEY is not set." };
  const tokens = devicesForUser(userId).slice(0, 500);
  const targets = tokens.length > 0 ? tokens.map((token) => ({ token })) : [{ topic: TOPIC }];
  let bearer;
  try {
    bearer = await accessToken();
  } catch (error) {
    lastError = error.message;
    return { ok: false, sent: 0, failed: targets.length, error: error.message };
  }
  let sent = 0;
  let failed = 0;
  const errors = [];
  for (const target of targets) {
    try {
      await sendOne(bearer, messageFor(target, title, body, data));
      sent += 1;
    } catch (error) {
      failed += 1;
      errors.push(error.message);
      if (target.token && ["UNREGISTERED", "NOT_FOUND", "INVALID_ARGUMENT"].includes(error.code)) {
        db.prepare("UPDATE fcm_tokens SET is_active = 0 WHERE token = ?").run(target.token);
      }
    }
  }
  lastError = errors[0] || "";
  console.log(`FCM summary sent=${sent} failed=${failed} error=${lastError || "none"}`);
  return { ok: sent > 0, sent, failed, error: lastError };
}

export function saveDeviceToken({ userId, token, platform, topics, appVersion }) {
  const value = String(token || "").trim();
  if (!value) return false;
  const existing = db.prepare("SELECT id FROM fcm_tokens WHERE token = ?").get(value);
  const topicsJson = JSON.stringify(Array.isArray(topics) ? topics : []);
  if (existing) {
    db.prepare(
      "UPDATE fcm_tokens SET user_id = ?, platform = ?, topics = ?, app_version = ?, is_active = 1, last_seen_at = ? WHERE token = ?",
    ).run(userId || null, String(platform || "android"), topicsJson, appVersion || null, now(), value);
    return true;
  }
  db.prepare(
    `INSERT INTO fcm_tokens (id, user_id, token, platform, topics, app_version, is_active, last_seen_at, created_at)
     VALUES (?, ?, ?, ?, ?, ?, 1, ?, ?)`,
  ).run(
    crypto.randomBytes(12).toString("hex"),
    userId || null,
    value,
    String(platform || "android"),
    topicsJson,
    appVersion || null,
    now(),
    now(),
  );
  return true;
}
