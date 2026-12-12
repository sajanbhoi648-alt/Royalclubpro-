import { generateId } from "../crypto/security.js";

/**
 * Notification Spec v1.0 (section 2). Every event has one fixed key.
 * The server sends the key plus the values. The app never builds the text.
 */
export const NOTIFICATION_TYPES = {
  deposit_approved: { group: "money", priority: "high", deepLink: "wallet/ledger", locked: true },
  deposit_rejected: { group: "money", priority: "high", deepLink: "deposit", locked: true },
  withdraw_approved: { group: "money", priority: "high", deepLink: "wallet/ledger", locked: true },
  withdraw_rejected: { group: "money", priority: "high", deepLink: "withdraw", locked: true },
  withdraw_processing: { group: "money", priority: "normal", deepLink: "withdraw/my", locked: true },
  bet_won: { group: "game", priority: "high", deepLink: "bet/91" },
  bet_lost: { group: "game", priority: "low", deepLink: "bet/91" },
  round_result: { group: "game", priority: "normal", deepLink: "game/12" },
  round_started: { group: "game", priority: "low", deepLink: "game/12" },
  kyc_approved: { group: "money", priority: "high", deepLink: "kyc", locked: true },
  kyc_rejected: { group: "money", priority: "high", deepLink: "kyc", locked: true },
  referral_joined: { group: "offer", priority: "normal", deepLink: "referral" },
  commission_credited: { group: "money", priority: "normal", deepLink: "wallet/ledger", locked: true },
  offer: { group: "offer", priority: "low", deepLink: "" },
  notice: { group: "offer", priority: "normal", deepLink: "" },
  maintenance: { group: "system", priority: "high", deepLink: "" },
  force_update: { group: "system", priority: "high", deepLink: "" },
  low_balance: { group: "money", priority: "low", deepLink: "deposit", locked: true },
  security_alert: { group: "security", priority: "high", deepLink: "security", locked: true }
};

const MONEY_TYPES = Object.keys(NOTIFICATION_TYPES).filter(
  (key) => NOTIFICATION_TYPES[key].group === "money"
);

export const TEMPLATE_KEYS = Object.keys(NOTIFICATION_TYPES);

/** ₹1,500 in the same number format as the app. */
export function formatMoney(value) {
  const num = Number(value ?? 0);
  const safe = Number.isFinite(num) ? num : 0;
  return `₹${safe.toLocaleString("en-IN", { maximumFractionDigits: 2 })}`;
}

function text(value, fallback = "") {
  const out = String(value ?? "").trim();
  return out || fallback;
}

function last4(value) {
  const clean = String(value ?? "").replace(/\D/g, "");
  return clean.slice(-4);
}

/* Section 3.2: exact text templates. */
const TEMPLATES = {
  deposit_approved: ({ amount, utr_last4, utr, balance }) => ({
    title: "Deposit approved",
    body: `${formatMoney(amount)} added to your balance.`,
    inbox: `Your deposit of ${formatMoney(amount)} (UTR ${last4(utr_last4 ?? utr) || "----"}) is approved. New balance: ${formatMoney(balance)}.`
  }),
  deposit_rejected: ({ amount, reason }) => ({
    title: "Deposit not approved",
    body: `${formatMoney(amount)} request was rejected. Reason: ${text(reason, "not given")}`,
    inbox: `Your deposit of ${formatMoney(amount)} was rejected. Reason: ${text(reason, "not given")}. Contact support if this is a mistake.`
  }),
  withdraw_approved: ({ amount, txn_ref }) => ({
    title: "Money sent",
    body: `${formatMoney(amount)} sent to your bank. Ref: ${text(txn_ref, "-")}`,
    inbox: `Withdrawal of ${formatMoney(amount)} is complete. Reference ${text(txn_ref, "-")}.`
  }),
  withdraw_rejected: ({ amount, reason }) => ({
    title: "Withdrawal rejected",
    body: `${formatMoney(amount)} is back in your balance. Reason: ${text(reason, "not given")}`,
    inbox: `Your withdrawal of ${formatMoney(amount)} was rejected. The amount is released to your balance. Reason: ${text(reason, "not given")}.`
  }),
  withdraw_processing: ({ amount, hours }) => ({
    title: "Withdrawal in process",
    body: `${formatMoney(amount)} is on hold. It is usually paid within ${Number(hours ?? 24)} hours.`,
    inbox: `We received your withdrawal request of ${formatMoney(amount)}. The amount is on hold until approval.`
  }),
  bet_won: ({ win, round_no, result, balance, amount, choice }) => ({
    title: `You won ${formatMoney(win)}`,
    body: `Round #${text(round_no, "-")} result: ${text(result, "-")}. Balance: ${formatMoney(balance)}`,
    inbox: `Round #${text(round_no, "-")} result was ${text(result, "-")}. Your bet ${formatMoney(amount)} on ${text(choice, "-")} won ${formatMoney(win)}.`
  }),
  bet_lost: ({ round_no, result, amount, choice }) => ({
    title: `Round #${text(round_no, "-")} result: ${text(result, "-")}`,
    body: `Your bet ${formatMoney(amount)} on ${text(choice, "-")} did not win.`,
    inbox: `Your bet ${formatMoney(amount)} on ${text(choice, "-")} did not win.`
  }),
  round_result: ({ round_no, result }) => ({
    title: `Result for round #${text(round_no, "-")}`,
    body: `Result is ${text(result, "-")}. Tap to see your bets.`,
    inbox: `Round #${text(round_no, "-")} result: ${text(result, "-")}.`
  }),
  round_started: ({ round_no, seconds }) => ({
    title: "New round opened",
    body: `Round #${text(round_no, "-")} is open for ${Number(seconds ?? 60)} seconds.`,
    inbox: `Round #${text(round_no, "-")} is open for ${Number(seconds ?? 60)} seconds.`
  }),
  kyc_approved: () => ({
    title: "KYC verified",
    body: "You can now withdraw money.",
    inbox: "Your documents are verified. Withdrawals are now enabled."
  }),
  kyc_rejected: ({ reason }) => ({
    title: "KYC not approved",
    body: `Reason: ${text(reason, "not given")}. Upload new documents.`,
    inbox: `Your KYC was rejected. Reason: ${text(reason, "not given")}. Please upload a clear photo and try again.`
  }),
  referral_joined: ({ masked_phone, percent }) => ({
    title: "New referral",
    body: `${text(masked_phone, "A new user")} joined using your code.`,
    inbox: `A new user joined with your referral code. You will earn ${Number(percent ?? 0)}% when they deposit.`
  }),
  commission_credited: ({ amount, bonus }) => ({
    title: "Commission added",
    body: `${formatMoney(amount)} added to your bonus balance.`,
    inbox: `You earned ${formatMoney(amount)} referral commission. Bonus balance: ${formatMoney(bonus)}.`
  }),
  offer: ({ offer_title, offer_body, date }) => ({
    title: text(offer_title, "Offer for you"),
    body: `${text(offer_body, "Open the app to see this offer")}. Valid till ${text(date, "soon")}.`,
    inbox: `${text(offer_body, "Open the app to see this offer")}. Valid till ${text(date, "soon")}.`
  }),
  notice: ({ title, body }) => ({
    title: text(title, "Notice"),
    body: text(body, "Open the app for details."),
    inbox: text(body, "Open the app for details.")
  }),
  maintenance: ({ start_time, minutes }) => ({
    title: `Maintenance at ${text(start_time, "-")}`,
    body: `The app will be down for about ${Number(minutes ?? 15)} minutes. Please finish your bets before ${text(start_time, "-")}.`,
    inbox: `The app will be down for about ${Number(minutes ?? 15)} minutes from ${text(start_time, "-")}.`
  }),
  force_update: () => ({
    title: "Update required",
    body: "Update the app to continue. It takes one minute.",
    inbox: "A new version is available. Update the app to continue."
  }),
  low_balance: ({ balance }) => ({
    title: "Low balance",
    body: `Your balance is ${formatMoney(balance)}. Add money to keep playing.`,
    inbox: `Your balance is ${formatMoney(balance)}. Add money to keep playing.`
  }),
  security_alert: ({ device }) => ({
    title: "New login on your account",
    body: `Device: ${text(device, "unknown")}. If this was not you, contact support.`,
    inbox: `New login on your account. Device: ${text(device, "unknown")}. If this was not you, contact support.`
  })
};

export function typeInfo(type) {
  return NOTIFICATION_TYPES[String(type ?? "").trim()] ?? null;
}

export function groupFor(type) {
  return typeInfo(type)?.group ?? "system";
}

export function priorityFor(type) {
  return typeInfo(type)?.priority ?? "normal";
}

export function deepLinkFor(type, payload = {}) {
  return text(payload.deep_link ?? payload.deepLink, typeInfo(type)?.deepLink ?? "");
}

/** Builds the title, the short push body and the longer inbox body. */
export function renderNotification(type, payload = {}) {
  const build = TEMPLATES[String(type ?? "").trim()];
  if (!build) throw new Error(`Unknown notification type: ${type}`);
  const { title, body, inbox } = build(payload ?? {});
  return {
    title: String(title).slice(0, 40),
    body: String(body).slice(0, 120),
    inbox: String(inbox).slice(0, 160)
  };
}

/**
 * Section 3.1 and 9: length limits, one exclamation mark, no long digit runs
 * (a full account number or an OTP must never reach a notification).
 */
export function validateNotificationText(title, body) {
  const t = String(title ?? "").trim();
  const b = String(body ?? "").trim();
  if (!t) return "Enter a title.";
  if (!b) return "Enter a message.";
  if (t.length > 40) return "The title must be 40 characters or less.";
  if (b.length > 120) return "The message must be 120 characters or less.";
  const all = `${t} ${b}`;
  if (/\d{12,}/.test(all.replace(/[^0-9]/g, " ")) || /\d[\d\s-]{12,}\d/.test(all)) {
    return "A long number was found. Do not send account numbers or OTP codes.";
  }
  if ((all.match(/!/g) || []).length > 1) return "Use only one exclamation mark.";
  return null;
}

/** 22:00 to 08:00 by default. */
export function isQuietHours(date = new Date(), start = 22, end = 8) {
  const hour = new Date(date).getHours();
  if (start === end) return false;
  return start > end ? hour >= start || hour < end : hour >= start && hour < end;
}

/**
 * Section 4.5 and 6.1: decides the inbox row and the push for one event.
 * Money and security notifications can never be switched off.
 */
export function planDelivery({ type, priority, prefs = {}, pushesLastHour = 0, now = new Date() }) {
  const group = groupFor(type);
  const locked = Boolean(typeInfo(type)?.locked);
  const prefsOn = {
    money: true,
    game: prefs.game_results !== false,
    offer: prefs.offers !== false,
    security: true,
    system: true
  };
  const allowed = locked || prefsOn[group] !== false;
  const quiet = Boolean(prefs.quiet_hours) && isQuietHours(now) && priority !== "high";
  const tooMany = group !== "money" && Number(pushesLastHour) >= 5;
  return {
    saveInbox: true,
    push: allowed && !tooMany,
    silent: allowed && quiet,
    reason: !allowed ? "prefs-off" : tooMany ? "rate-limit" : quiet ? "quiet-hours" : ""
  };
}

function pad(n) {
  return String(n).padStart(2, "0");
}

function dateLabel(date) {
  const d = new Date(date);
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()}`;
}

function timeLabel(date) {
  const d = new Date(date);
  const hour = d.getHours() % 12 || 12;
  return `${pad(hour)}:${pad(d.getMinutes())} ${d.getHours() < 12 ? "AM" : "PM"}`;
}

export function createNotificationService({ pool, fcmService, now = () => new Date() }) {
  let templateCache = { data: {}, expiresAt: 0 };

  async function loadTemplates({ force = false } = {}) {
    if (!pool) return {};
    if (!force && Date.now() < templateCache.expiresAt) return templateCache.data;
    try {
      const { rows } = await pool.query(
        `SELECT type, title, body FROM notification_templates WHERE is_active = TRUE`
      );
      const data = {};
      for (const row of rows) data[row.type] = { title: row.title, body: row.body };
      templateCache = { data, expiresAt: Date.now() + 60_000 };
      return data;
    } catch {
      templateCache = { data: {}, expiresAt: Date.now() + 60_000 };
      return {};
    }
  }

  async function readPrefs(userId) {
    if (!pool || !userId) return {};
    try {
      const { rows } = await pool.query(`SELECT * FROM notification_prefs WHERE user_id = $1 LIMIT 1`, [userId]);
      return rows[0] ?? { money_updates: true, game_results: true, offers: true, sound: true, quiet_hours: false };
    } catch {
      return {};
    }
  }

  async function countPushesLastHour(userId) {
    if (!pool) return 0;
    try {
      const cutoff = new Date(now().getTime() - 60 * 60 * 1000);
      const moneyPlaceholders = MONEY_TYPES.map((_, i) => `$${i + 3}`).join(",");
      const { rows } = await pool.query(
        `SELECT COUNT(*)::int AS count FROM notifications
         WHERE user_id = $1 AND created_at > $2
           AND COALESCE(type, '') NOT IN (${moneyPlaceholders})`,
        [userId, cutoff, ...MONEY_TYPES]
      );
      return Number(rows?.[0]?.count ?? 0);
    } catch {
      return 0;
    }
  }

  async function findRecentDuplicate({ userId, type, refId }) {
    if (!pool || !refId) return null;
    try {
      const cutoff = new Date(now().getTime() - 60 * 1000);
      const { rows } = await pool.query(
        `SELECT id FROM notifications
         WHERE user_id = $1 AND type = $2 AND created_at > $3
           AND COALESCE(data_json->>'ref_id', '') = $4
         LIMIT 1`,
        [userId, type, cutoff, String(refId)]
      );
      return rows[0] ?? null;
    } catch {
      return null;
    }
  }

  async function insertInboxRow({ userId, type, title, body, inbox, priority, payload, imageUrl, campaignId }) {
    const id = generateId("NTF");
    const stamp = now();
    const data = { ...(payload ?? {}) };
    if (payload?.ref_id) data.ref_id = String(payload.ref_id);
    if (payload?.deep_link || payload?.deepLink) data.deep_link = deepLinkFor(type, payload);
    await pool.query(
      `INSERT INTO notifications
         (id, user_id, type, title, description, body, category, priority, data_json,
          image_url, campaign_id, date_label, time_label, created_at)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9::jsonb, $10, $11, $12, $13, $14)`,
      [
        id,
        userId ?? null,
        type,
        title,
        inbox,
        body,
        typeInfo(type)?.locked ? "ACCOUNT" : "ANNOUNCEMENT",
        priority,
        JSON.stringify(data),
        imageUrl ?? null,
        campaignId ?? null,
        dateLabel(stamp),
        timeLabel(stamp),
        stamp
      ]
    );
    return id;
  }

  async function writeLog({ notificationId, userId, channel, status, errorText = null }) {
    if (!pool) return;
    try {
      await pool.query(
        `INSERT INTO notification_log (id, notification_id, user_id, channel, status, error_text)
         VALUES ($1, $2, $3, $4, $5, $6)`,
        [generateId("NLOG"), notificationId, userId ?? null, channel, status, errorText]
      );
    } catch {
      // Logging must never break a money event.
    }
  }

  async function pushOne({ notificationId, userId, title, body, type, priority, silent, imageUrl }) {
    if (!fcmService || typeof fcmService.sendToUser !== "function") {
      await writeLog({ notificationId, userId, channel: "push", status: "failed", errorText: "Push is not configured." });
      return { ok: false, error: "Push is not configured." };
    }
    try {
      const result = await fcmService.sendToUser({
        userId,
        title,
        body,
        data: {
          type,
          priority,
          silent: silent ? "1" : "0",
          deep_link: deepLinkFor(type, {}),
          event_id: `ntf_${notificationId}`
        },
        imageUrl
      });
      const ok = Boolean(result?.ok);
      await writeLog({
        notificationId,
        userId,
        channel: "push",
        status: ok ? "sent" : "failed",
        errorText: ok ? null : String(result?.error ?? result?.reason ?? "send failed").slice(0, 400)
      });
      return result;
    } catch (err) {
      await writeLog({ notificationId, userId, channel: "push", status: "failed", errorText: String(err?.message ?? err).slice(0, 400) });
      return { ok: false, error: err?.message ?? String(err) };
    }
  }

  /**
   * Section 6.1: the single path for one member. Save the inbox row first, then
   * push in the background so the money API is not blocked by FCM.
   */
  async function send({ userId, type, payload = {}, imageUrl = null, campaignId = null, deliver = "background" }) {
    const info = typeInfo(type);
    if (!info) throw new Error(`Unknown notification type: ${type}`);
    if (!userId) throw new Error("A user id is required.");

    const refId = payload?.ref_id ? String(payload.ref_id) : "";
    const duplicate = await findRecentDuplicate({ userId, type, refId });
    if (duplicate) {
      return { ok: true, skipped: true, reason: "duplicate", id: duplicate.id, sent: 0 };
    }

    const message = applyTemplateOverride(type, await loadTemplates(), payload);
    const prefs = await readPrefs(userId);
    const pushesLastHour = await countPushesLastHour(userId);
    const plan = planDelivery({ type, priority: info.priority, prefs, pushesLastHour, now: now() });

    const data = { ...payload, deep_link: deepLinkFor(type, payload) };
    const notificationId = await insertInboxRow({
      userId,
      type,
      title: message.title,
      body: message.body,
      inbox: message.inbox,
      priority: info.priority,
      payload: data,
      imageUrl,
      campaignId
    });
    await writeLog({ notificationId, userId, channel: "inapp", status: "delivered" });

    if (!plan.push) {
      return { ok: true, id: notificationId, sent: 0, skipped: true, reason: plan.reason, silent: plan.silent };
    }

    const job = () =>
      pushOne({
        notificationId,
        userId,
        title: message.title,
        body: message.body,
        type,
        priority: info.priority,
        silent: plan.silent,
        imageUrl
      });
    if (deliver === "await") {
      const push = await job();
      return { ok: true, id: notificationId, sent: push?.sent ?? 0, push, silent: plan.silent };
    }
    setImmediate(() => {
      Promise.resolve(job()).catch(() => {});
    });
    return { ok: true, id: notificationId, queued: true, silent: plan.silent };
  }

  function applyTemplateOverride(type, overrides, payload) {
    const base = renderNotification(type, payload ?? {});
    const override = overrides?.[type];
    if (!override) return base;
    const fill = (value) =>
      String(value ?? "").replace(/\{(\w+)\}/g, (_m, key) => {
        const raw = payload?.[key];
        if (raw === undefined || raw === null) return "";
        return String(raw);
      });
    return {
      title: fill(override.title || base.title).slice(0, 40),
      body: fill(override.body || base.body).slice(0, 120),
      inbox: fill(override.body || base.inbox).slice(0, 160)
    };
  }

  /** One broadcast inbox row for every member (section 6.4). */
  async function sendBroadcast({ title, body, type = "notice", imageUrl = null, deepLink = "", campaignId = null }) {
    const info = typeInfo(type) ?? typeInfo("notice");
    const notificationId = await insertInboxRow({
      userId: null,
      type,
      title,
      body,
      inbox: body,
      priority: info.priority,
      payload: { deep_link: deepLink },
      imageUrl,
      campaignId
    });
    await writeLog({ notificationId, userId: null, channel: "inapp", status: "delivered" });
    let push = null;
    if (fcmService && typeof fcmService.sendToAllUsers === "function") {
      try {
        push = await fcmService.sendToAllUsers({
          title,
          body,
          data: { type, deep_link: deepLink, event_id: `ntf_${notificationId}` }
        });
        await writeLog({
          notificationId,
          userId: null,
          channel: "push",
          status: push?.ok ? "sent" : "failed",
          errorText: push?.ok ? null : String(push?.error ?? "send failed").slice(0, 400)
        });
      } catch (err) {
        push = { ok: false, error: err?.message ?? String(err) };
        await writeLog({ notificationId, userId: null, channel: "push", status: "failed", errorText: push.error });
      }
    }
    return { id: notificationId, push };
  }

  async function listTemplates() {
    const overrides = await loadTemplates({ force: true });
    return Object.keys(NOTIFICATION_TYPES).map((type) => {
      const base = renderNotification(type, {});
      return {
        type,
        priority: NOTIFICATION_TYPES[type].priority,
        group: NOTIFICATION_TYPES[type].group,
        title: overrides[type]?.title ?? base.title,
        body: overrides[type]?.body ?? base.body,
        isActive: Boolean(overrides[type])
      };
    });
  }

  async function saveTemplate({ type, title, body, isActive = true }) {
    if (!typeInfo(type)) throw new Error("Unknown notification type.");
    const cleanTitle = String(title ?? "").trim();
    const cleanBody = String(body ?? "").trim();
    if (!cleanTitle || !cleanBody) throw new Error("Enter a title and a body.");
    if (!pool) throw new Error("Database is not available.");
    await pool.query(
      `INSERT INTO notification_templates (type, title, body, is_active, updated_at)
       VALUES ($1, $2, $3, $4, NOW())
       ON CONFLICT (type) DO UPDATE
         SET title = EXCLUDED.title, body = EXCLUDED.body,
             is_active = EXCLUDED.is_active, updated_at = NOW()`,
      [type, cleanTitle, cleanBody, Boolean(isActive)]
    );
    templateCache = { data: {}, expiresAt: 0 };
    return { type, title: cleanTitle, body: cleanBody, isActive: Boolean(isActive) };
  }

  return {
    send,
    sendBroadcast,
    listTemplates,
    saveTemplate,
    readPrefs,
    render: renderNotification
  };
}
