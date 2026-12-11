import crypto from "node:crypto";

function base64UrlEncode(value) {
  return Buffer.from(value).toString("base64").replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

function signJwt(serviceAccount) {
  const now = Math.floor(Date.now() / 1000);
  const header = { alg: "RS256", typ: "JWT" };
  const claim = {
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600
  };
  const unsigned = base64UrlEncode(JSON.stringify(header)) + "." + base64UrlEncode(JSON.stringify(claim));
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(unsigned);
  const signature = signer.sign(serviceAccount.private_key, "base64").replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
  return unsigned + "." + signature;
}

async function fetchAccessToken(serviceAccount) {
  const jwt = signJwt(serviceAccount);
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${jwt}`
  });
  const json = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(json.error_description || json.error || "Failed to fetch FCM access token.");
  }
  return json.access_token;
}

/** Parses the saved service account JSON. Returns null when it is not valid. */
function parseAccount(raw) {
  if (!raw) return null;
  try {
    const parsed = typeof raw === "string" ? JSON.parse(raw) : raw;
    if (!parsed || !parsed.client_email || !parsed.private_key) return null;
    return parsed;
  } catch (_err) {
    return null;
  }
}

export function createFcmService({ pool, config = {} }) {
  const serverKey = String(process.env.FCM_SERVER_KEY || config.fcmServerKey || "").trim();
  const envAccount = parseAccount(process.env.FCM_SERVICE_ACCOUNT_JSON || config.fcmServiceAccountJson || "");
  const envProjectId = String(
    process.env.FCM_PROJECT_ID ||
      config.fcmProjectId ||
      (envAccount ? envAccount.project_id : "") ||
      ""
  ).trim();

  // Saved from the admin panel. Kept in the database so the app owner never has
  // to open the server dashboard.
  let dbAccount = null;
  let dbProjectId = "";
  let dbLoadedAt = 0;
  let dbLoading = null;
  let lastError = "";

  const broadcastTopic = String(process.env.FCM_BROADCAST_TOPIC || config.fcmBroadcastTopic || "royal_club_all").trim() ||
    "royal_club_all";
  // Android channel created by the app. High importance, so the phone shows a
  // banner at the top of the screen even when the app is closed.
  const androidChannelId = String(process.env.FCM_ANDROID_CHANNEL_ID || "rcp_top_alerts").trim();
  const clickAction = "OPEN_ROYAL_ALERTS";

  // One event is delivered once. A double click in the admin panel, or a retry,
  // must never send the same result again to the same event id.
  const deliveredEvents = new Map();
  const EVENT_TTL_MS = 12 * 60 * 60 * 1000;

  function pruneEvents() {
    const now = Date.now();
    for (const [key, at] of deliveredEvents) {
      if (now - at > EVENT_TTL_MS) deliveredEvents.delete(key);
    }
  }

  function claimEvent(eventId) {
    if (!eventId) return true;
    pruneEvents();
    if (deliveredEvents.has(eventId)) return false;
    deliveredEvents.set(eventId, Date.now());
    return true;
  }

  function releaseEvent(eventId) {
    if (eventId) deliveredEvents.delete(eventId);
  }

  function invalidateDb() {
    dbLoadedAt = 0;
    dbLoading = null;
  }

  async function loadDbAccount({ force = false } = {}) {
    if (!pool) return;
    if (!force && Date.now() - dbLoadedAt < 60_000) return;
    if (dbLoading) return dbLoading;
    dbLoading = (async () => {
      try {
        const { rows } = await pool.query(`SELECT data FROM app_settings WHERE section = 'push' LIMIT 1`);
        const data = rows?.[0]?.data || {};
        dbAccount = parseAccount(data.serviceAccountJson);
        dbProjectId = String(data.projectId || (dbAccount ? dbAccount.project_id : "") || "").trim();
      } catch (_err) {
        dbAccount = null;
        dbProjectId = "";
      } finally {
        dbLoadedAt = Date.now();
        dbLoading = null;
      }
    })();
    return dbLoading;
  }

  async function resolveCredentials() {
    if (envAccount) {
      return { account: envAccount, projectId: envProjectId || envAccount.project_id, source: "server" };
    }
    await loadDbAccount();
    if (dbAccount) {
      return { account: dbAccount, projectId: dbProjectId || dbAccount.project_id, source: "panel" };
    }
    return { account: null, projectId: "", source: "none" };
  }

  async function getAllTokens() {
    if (!pool) return [];
    const { rows } = await pool.query(
      `SELECT DISTINCT token FROM fcm_tokens WHERE token IS NOT NULL AND token <> ''`
    );
    return rows.map((r) => r.token).filter(Boolean);
  }

  /** FCM data values must be plain strings. */
  function stringData(data, extra = {}) {
    const out = {};
    for (const [key, value] of Object.entries({ ...(data || {}), ...extra })) {
      if (value === undefined || value === null) continue;
      out[key] = String(value);
    }
    return out;
  }

  async function sendLegacy({ tokens, title, body, data, dataOnly = false }) {
    if (!serverKey) return { ok: false, sent: 0, failed: 0, error: "FCM_SERVER_KEY is not configured." };
    const legacyData = (() => {
      const payload = stringData(data, { click_action: clickAction, title, body });
      if (!payload.navigate_to) payload.navigate_to = "notifications";
      return payload;
    })();
    const legacyNotification = {
      title,
      body,
      sound: "default",
      channel_id: androidChannelId,
      click_action: clickAction,
      icon: "ic_notification_crown",
      color: "#FF3B137A",
      tag: String((data || {}).event_id || "royal_club_top_alert")
    };
    // Data-only pushes are handled by the app itself, so the app can draw its
    // own styled notification card.
    const base = { data: legacyData, priority: "high" };
    if (!dataOnly) base.notification = legacyNotification;
    const payload = tokens && tokens.length > 0
      ? { registration_ids: tokens.slice(0, 1000), ...base }
      : { to: `/topics/${broadcastTopic}`, ...base };
    const res = await fetch("https://fcm.googleapis.com/fcm/send", {
      method: "POST",
      headers: { Authorization: `key=${serverKey}`, "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });
    const json = await res.json().catch(() => ({}));
    if (!res.ok) {
      return { ok: false, sent: 0, failed: tokens ? tokens.length : 0, error: json?.error || res.statusText, raw: json };
    }
    const success = Number(json.success ?? (json.message_id ? 1 : 0));
    const failure = Number(json.failure ?? 0);
    return { ok: true, sent: success, failed: failure, raw: json };
  }

  async function sendOne(creds, target, title, body, data, dataOnly = false) {
    // Data-only pushes wake the app service, so the app can show its own styled
    // notification card instead of the plain system layout.
    const androidNotification = {
      title,
      body,
      channel_id: androidChannelId,
      sound: "default",
      click_action: clickAction,
      icon: "ic_notification_crown",
      color: "#FF3B137A",
      tag: "royal_club_top_alert",
      default_sound: true,
      default_vibrate_timings: true,
      notification_priority: "PRIORITY_MAX",
      visibility: "PUBLIC"
    };
    const message = {
      data: (() => {
        const payload = stringData(data, { click_action: clickAction, title, body });
        if (!payload.navigate_to) payload.navigate_to = "notifications";
        return payload;
      })(),
      android: {
        priority: "HIGH",
        collapse_key: String((data || {}).event_id || "royal_club_top_alert"),
        ttl: "86400s",
        ...(dataOnly ? {} : { notification: androidNotification })
      }
    };
    if (!dataOnly) message.notification = { title, body };
    if (target.token) message.token = target.token;
    if (target.topic) message.topic = target.topic;

    const accessToken = await fetchAccessToken(creds.account);
    const res = await fetch(`https://fcm.googleapis.com/v1/projects/${creds.projectId}/messages:send`, {
      method: "POST",
      headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ message })
    });
    const json = await res.json().catch(() => ({}));
    if (!res.ok) {
      const err = new Error(json?.error?.message || res.statusText || "FCM send failed.");
      err.code = json?.error?.status || "";
      throw err;
    }
    return json;
  }

  async function sendV1(creds, { tokens, title, body, data, dataOnly = false }) {
    const targets = tokens.length > 0
      ? tokens.map((token) => ({ token }))
      : [{ topic: broadcastTopic }];

    let sent = 0;
    let failed = 0;
    const errors = [];

    for (const target of targets) {
      try {
        await sendOne(creds, target, title, body, data, dataOnly);
        sent += 1;
      } catch (err) {
        failed += 1;
        errors.push(err?.message || String(err));
      }
    }

    // Never send the same event to both the topic and the device tokens.
    // Tokens win; the topic is used only when no token is saved.

    const result = { ok: sent > 0, sent, failed, errors, via: tokens.length > 0 ? "tokens" : "topic" };
    lastError = result.ok ? "" : errors.join(" | ").slice(0, 400);
    return result;
  }

  /** Tokens saved for one member. A win push must never reach the topic. */
  async function getUserTokens(userId) {
    if (!pool || !userId) return [];
    const { rows } = await pool.query(
      `SELECT DISTINCT token FROM fcm_tokens WHERE user_id = $1 AND token IS NOT NULL AND token <> ''`,
      [String(userId)]
    );
    return rows.map((r) => r.token).filter(Boolean);
  }

  /** Sends one member their own push (for example a win payout). */
  async function sendToUser({ userId, title, body, data = {}, dataOnly = false }) {
    const eventId = String(data?.event_id || "").trim();
    if (eventId && !claimEvent(eventId)) {
      return { ok: true, skipped: true, duplicate: true, sent: 0, failed: 0, eventId };
    }
    try {
      const tokens = await getUserTokens(userId);
      if (tokens.length === 0) {
        return { ok: false, sent: 0, failed: 0, reason: "no-device-token", eventId };
      }
      const creds = await resolveCredentials();
      if (creds.account && creds.projectId && creds.account.private_key) {
        const result = await sendV1(creds, { tokens, title, body, data, dataOnly });
        if (!result.ok) releaseEvent(eventId);
        return { ...result, eventId, configured: true, source: creds.source, devices: tokens.length };
      }
      if (serverKey) {
        const result = await sendLegacy({ tokens, title, body, data, dataOnly });
        if (!result.ok) releaseEvent(eventId);
        return { ...result, eventId, configured: true, source: "legacy", devices: tokens.length };
      }
      releaseEvent(eventId);
      return { ok: false, sent: 0, failed: 0, configured: false, error: "Push is not set up yet.", eventId };
    } catch (err) {
      releaseEvent(eventId);
      return { ok: false, sent: 0, failed: 0, error: err?.message || String(err), eventId };
    }
  }

  async function sendToAllUsers({ title, body, data = {}, dataOnly = false }) {
    const eventId = String(data?.event_id || "").trim();
    if (eventId && !claimEvent(eventId)) {
      return {
        ok: true,
        skipped: true,
        duplicate: true,
        sent: 0,
        failed: 0,
        eventId,
        error: "This event was already sent."
      };
    }
    try {
      const creds = await resolveCredentials();
      if (!creds.account) {
        // Fall back to the legacy FCM HTTP API when only a server key exists.
        if (serverKey) {
          const tokens = await getAllTokens();
          const result = await sendLegacy({ tokens, title, body, data, dataOnly });
          lastError = result.ok ? "" : (result.error || "");
          return { ...result, configured: true, source: "legacy", devices: tokens.length };
        }
        lastError = "Push is not set up yet. Add the Firebase service account in the panel.";
        return { ok: false, sent: 0, failed: 0, configured: false, error: lastError };
      }
      if (!creds.projectId) {
        lastError = "The service account has no project id.";
        return { ok: false, sent: 0, failed: 0, configured: false, error: lastError };
      }
      if (!creds.account.private_key) {
        lastError = "The service account has no private key.";
        return { ok: false, sent: 0, failed: 0, configured: false, error: lastError };
      }
      const tokens = await getAllTokens();
      const result = await sendV1(creds, { tokens, title, body, data, dataOnly });
      if (!result.ok) releaseEvent(eventId);
      return { ...result, eventId, configured: true, source: creds.source, devices: tokens.length };
    } catch (err) {
      releaseEvent(eventId);
      lastError = err?.message || String(err);
      return { ok: false, sent: 0, failed: 0, configured: true, error: lastError, eventId };
    }
  }

  async function status() {
    const creds = await resolveCredentials();
    let devices = 0;
    if (pool) {
      try {
        const { rows } = await pool.query(`SELECT COUNT(DISTINCT token) AS count FROM fcm_tokens WHERE token IS NOT NULL AND token <> ''`);
        devices = Number(rows?.[0]?.count || 0);
      } catch (_err) {
        devices = 0;
      }
    }
    return {
      configured: Boolean((creds.account && creds.projectId) || serverKey),
      source: serverKey && !creds.account ? "legacy" : creds.source,
      projectId: creds.projectId || "",
      topic: broadcastTopic,
      channelId: androidChannelId,
      devices,
      lastError
    };
  }

  return {
    sendToAllUsers,
    sendToUser,
    getUserTokens,
    getAllTokens,
    status,
    refresh: () => loadDbAccount({ force: true }),
    isConfigured: () => Boolean(serverKey || envAccount || dbAccount)
  };
}
