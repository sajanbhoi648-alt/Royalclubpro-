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

export function createFcmService({ pool, config = {} }) {
  const serverKey = String(process.env.FCM_SERVER_KEY || config.fcmServerKey || "").trim();
  let serviceAccount = null;
  const rawServiceAccount = process.env.FCM_SERVICE_ACCOUNT_JSON || config.fcmServiceAccountJson;
  if (rawServiceAccount) {
    try {
      serviceAccount = typeof rawServiceAccount === "string" ? JSON.parse(rawServiceAccount) : rawServiceAccount;
    } catch (err) {
      serviceAccount = null;
    }
  }
  const projectId = String(
    process.env.FCM_PROJECT_ID ||
      config.fcmProjectId ||
      (serviceAccount ? serviceAccount.project_id : "") ||
      ""
  ).trim();
  const broadcastTopic = String(process.env.FCM_BROADCAST_TOPIC || config.fcmBroadcastTopic || "").trim();
  // Android channel created by the app. High importance, so the phone shows a
  // banner at the top of the screen even when the app is closed.
  const androidChannelId = String(process.env.FCM_ANDROID_CHANNEL_ID || "rcp_live_alerts").trim();
  const clickAction = "OPEN_ROYAL_ALERTS";

  /** FCM data values must be plain strings. */
  function stringData(data, extra = {}) {
    const out = {};
    for (const [key, value] of Object.entries({ ...(data || {}), ...extra })) {
      if (value === undefined || value === null) continue;
      out[key] = String(value);
    }
    return out;
  }

  async function getAllTokens() {
    if (!pool) return [];
    const { rows } = await pool.query(
      `SELECT DISTINCT token FROM fcm_tokens WHERE token IS NOT NULL AND token <> ''`
    );
    return rows.map((r) => r.token).filter(Boolean);
  }

  async function sendLegacy({ tokens, title, body, data }) {
    if (!serverKey) return { ok: false, sent: 0, failed: 0, error: "FCM_SERVER_KEY is not configured." };
    const legacyNotification = {
      title,
      body,
      sound: "default",
      channel_id: androidChannelId,
      click_action: clickAction
    };
    const legacyData = stringData(data, { click_action: clickAction, navigate_to: "notifications" });
    const payload = tokens && tokens.length > 0
      ? { registration_ids: tokens.slice(0, 1000), notification: legacyNotification, data: legacyData, priority: "high" }
      : { to: `/topics/${broadcastTopic || "all_users"}`, notification: legacyNotification, data: legacyData, priority: "high" };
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

  async function sendV1({ tokens, title, body, data }) {
    if (!serviceAccount) return { ok: false, sent: 0, failed: 0, error: "FCM service account is not configured." };
    if (!projectId) return { ok: false, sent: 0, failed: 0, error: "FCM_PROJECT_ID is not configured." };
    let accessToken;
    try {
      accessToken = await fetchAccessToken(serviceAccount);
    } catch (err) {
      return { ok: false, sent: 0, failed: 0, error: err?.message || String(err) };
    }
    const targets = tokens && tokens.length > 0 ? tokens.map((t) => ({ token: t })) : [{ topic: broadcastTopic || "all_users" }];
    let sent = 0;
    let failed = 0;
    const errors = [];
    for (const target of targets) {
      const message = {
        notification: { title, body },
        data: stringData(data, { click_action: clickAction, navigate_to: "notifications" }),
        android: {
          priority: "HIGH",
          notification: {
            channel_id: androidChannelId,
            sound: "default",
            click_action: clickAction,
            icon: "ic_notification_crown",
            color: "#FF3B137A",
            default_sound: true,
            default_vibrate_timings: true,
            notification_priority: "PRIORITY_MAX"
          }
        }
      };
      if (target.token) message.token = target.token;
      if (target.topic) message.topic = target.topic;
      try {
        const res = await fetch(`https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`, {
          method: "POST",
          headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
          body: JSON.stringify({ message })
        });
        const json = await res.json().catch(() => ({}));
        if (res.ok) {
          sent += 1;
        } else {
          failed += 1;
          errors.push(json?.error?.message || res.statusText);
        }
      } catch (err) {
        failed += 1;
        errors.push(err?.message || String(err));
      }
    }
    return { ok: failed === 0, sent, failed, errors };
  }

  async function sendToAllUsers({ title, body, data = {} }) {
    try {
      const tokens = await getAllTokens();
      if (serviceAccount) {
        if (tokens.length > 0 || broadcastTopic) {
          return await sendV1({ tokens, title, body, data });
        }
        return { ok: false, sent: 0, failed: 0, error: "No FCM tokens registered." };
      }
      if (serverKey) {
        if (tokens.length > 0 || broadcastTopic) {
          return await sendLegacy({ tokens, title, body, data });
        }
        return { ok: false, sent: 0, failed: 0, error: "No FCM tokens registered." };
      }
      return { ok: false, sent: 0, failed: 0, error: "FCM is not configured: set FCM_SERVER_KEY or FCM_SERVICE_ACCOUNT_JSON." };
    } catch (err) {
      return { ok: false, sent: 0, failed: 0, error: err?.message || String(err) };
    }
  }

  return {
    sendToAllUsers,
    getAllTokens,
    isConfigured: () => Boolean(serverKey || serviceAccount)
  };
}
