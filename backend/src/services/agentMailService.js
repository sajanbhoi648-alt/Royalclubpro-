/* ROYAL CLUB PRO — AgentMail agent inbox.
 *
 * The backend gets its own email address (an AgentMail inbox). Support can
 * send mail from it, reply in the same thread, and read the replies that
 * AgentMail posts to the signed webhook at /webhooks/agentmail.
 *
 * The API key and the webhook signing secret come from the environment:
 *   AGENTMAIL_API_KEY, AGENTMAIL_WEBHOOK_SECRET
 * The inbox id is saved in app_settings (section "agentmail") after the first
 * call, so a restart reuses the same address.
 */
import { AgentMailClient } from "agentmail";
import { Webhook } from "svix";

const INBOX_SETTINGS_SECTION = "agentmail";
const MAX_RECENT_REPLIES = 50;
const EVENT_TTL_MS = 24 * 60 * 60 * 1000;

function cleanString(value) {
  return String(value ?? "").trim();
}

function toRecipientList(to) {
  const list = Array.isArray(to) ? to : [to];
  return list
    .map((value) => cleanString(value))
    .filter((value) => value.includes("@"))
    .slice(0, 50);
}

export function createAgentMailService({ pool, config = {}, logger = console } = {}) {
  const apiKey = cleanString(process.env.AGENTMAIL_API_KEY ?? config.agentMailApiKey);
  const webhookSecret = cleanString(
    process.env.AGENTMAIL_WEBHOOK_SECRET ?? config.agentMailWebhookSecret
  );
  const inboxUsername =
    cleanString(process.env.AGENTMAIL_INBOX_USERNAME ?? config.agentMailInboxUsername) ||
    "royalclubpro";
  const inboxDisplayName =
    cleanString(process.env.AGENTMAIL_INBOX_DISPLAY_NAME ?? config.agentMailInboxDisplayName) ||
    "Royal Club Pro Support";

  const client = apiKey ? new AgentMailClient({ apiKey }) : null;

  let inboxId = cleanString(process.env.AGENTMAIL_INBOX_ID ?? config.agentMailInboxId);
  let inboxLoadedAt = 0;
  let inboxLoading = null;
  const recentReplies = [];
  const seenEvents = new Map();
  let lastError = "";

  function pruneEvents() {
    const now = Date.now();
    for (const [key, at] of seenEvents) {
      if (now - at > EVENT_TTL_MS) seenEvents.delete(key);
    }
  }

  function requireClient() {
    if (!client) {
      const error = new Error("AgentMail is not configured. Set AGENTMAIL_API_KEY.");
      error.statusCode = 503;
      throw error;
    }
    return client;
  }

  async function readSavedInboxId() {
    if (!pool) return "";
    try {
      const { rows } = await pool.query(
        `SELECT data FROM app_settings WHERE section = $1 LIMIT 1`,
        [INBOX_SETTINGS_SECTION]
      );
      return cleanString(rows?.[0]?.data?.inboxId);
    } catch (_err) {
      return "";
    }
  }

  async function saveInboxId(value) {
    if (!pool || !value) return;
    try {
      await pool.query(
        `INSERT INTO app_settings (section, data, updated_at) VALUES ($1, $2::jsonb, NOW())
         ON CONFLICT (section) DO UPDATE SET data = EXCLUDED.data, updated_at = NOW()`,
        [INBOX_SETTINGS_SECTION, JSON.stringify({ inboxId: value })]
      );
    } catch (err) {
      logger.warn?.(`[agentmail] could not save the inbox id: ${err?.message ?? err}`);
    }
  }

  /** Returns the saved inbox id, creating an inbox the first time. */
  async function ensureInbox() {
    if (inboxId) return inboxId;
    if (!pool || Date.now() - inboxLoadedAt > 60_000) {
      const saved = await readSavedInboxId();
      inboxLoadedAt = Date.now();
      if (saved) {
        inboxId = saved;
        return inboxId;
      }
    }
    if (!inboxLoading) {
      inboxLoading = (async () => {
        const inbox = await requireClient().inboxes.create({
          username: inboxUsername,
          displayName: inboxDisplayName,
          clientId: "royalclubpro-agent-inbox-v1"
        });
        inboxId = cleanString(inbox?.inboxId);
        await saveInboxId(inboxId);
        return inboxId;
      })().finally(() => {
        inboxLoading = null;
      });
    }
    return inboxLoading;
  }

  async function sendMessage({ to, subject, text, html, replyTo } = {}) {
    const recipients = toRecipientList(to);
    if (recipients.length === 0) {
      const error = new Error("A valid recipient email address is required.");
      error.statusCode = 400;
      throw error;
    }
    const inbox = await ensureInbox();
    const response = await requireClient().inboxes.messages.send(inbox, {
      to: recipients,
      subject: cleanString(subject) || "Message from Royal Club Pro",
      text: cleanString(text),
      ...(cleanString(html) ? { html: cleanString(html) } : {}),
      ...(cleanString(replyTo) ? { replyTo: cleanString(replyTo) } : {})
    });
    lastError = "";
    return {
      ok: true,
      inboxId: inbox,
      messageId: cleanString(response?.messageId),
      threadId: cleanString(response?.threadId)
    };
  }

  /** Replies to a received message. The inbox and thread come from the mail. */
  async function replyToMessage({ inboxId: inbox, messageId, text, html } = {}) {
    const targetInbox = cleanString(inbox) || (await ensureInbox());
    const targetMessage = cleanString(messageId);
    if (!targetMessage) {
      const error = new Error("A message id is required to reply.");
      error.statusCode = 400;
      throw error;
    }
    const response = await requireClient().inboxes.messages.reply(targetInbox, targetMessage, {
      text: cleanString(text),
      ...(cleanString(html) ? { html: cleanString(html) } : {})
    });
    lastError = "";
    return {
      ok: true,
      inboxId: targetInbox,
      messageId: cleanString(response?.messageId),
      threadId: cleanString(response?.threadId)
    };
  }

  /**
   * Checks the Svix signature on a webhook delivery and remembers a received
   * message. `rawBody` must be the unparsed request body.
   */
  function handleWebhookEvent(rawBody, headers = {}) {
    if (!webhookSecret) {
      const error = new Error("AgentMail webhooks are not configured. Set AGENTMAIL_WEBHOOK_SECRET.");
      error.statusCode = 503;
      throw error;
    }
    const payload = Buffer.isBuffer(rawBody) ? rawBody.toString("utf8") : String(rawBody ?? "");
    try {
      // svix throws when the signature or the timestamp is wrong.
      new Webhook(webhookSecret).verify(payload, {
        "svix-id": headers["svix-id"] ?? "",
        "svix-timestamp": headers["svix-timestamp"] ?? "",
        "svix-signature": headers["svix-signature"] ?? ""
      });
    } catch (err) {
      const error = new Error("AgentMail webhook signature is not valid.");
      error.statusCode = 400;
      error.cause = err;
      throw error;
    }

    let event;
    try {
      event = JSON.parse(payload);
    } catch (_err) {
      const error = new Error("AgentMail webhook body is not valid JSON.");
      error.statusCode = 400;
      throw error;
    }

    const eventType = cleanString(event?.event_type);
    const eventId = cleanString(event?.event_id);
    if (eventId) {
      pruneEvents();
      if (seenEvents.has(eventId)) {
        return { ok: true, duplicate: true, eventType };
      }
      seenEvents.set(eventId, Date.now());
    }

    if (eventType.startsWith("message.received") && event.message) {
      const message = event.message;
      recentReplies.unshift({
        eventId,
        inboxId: cleanString(message.inbox_id),
        threadId: cleanString(message.thread_id),
        messageId: cleanString(message.message_id),
        from: toRecipientList(message.from_),
        to: toRecipientList(message.to),
        subject: cleanString(message.subject),
        preview: cleanString(message.preview),
        text: cleanString(message.extracted_text ?? message.text).slice(0, 4000),
        receivedAt: cleanString(message.timestamp) || new Date().toISOString()
      });
      if (recentReplies.length > MAX_RECENT_REPLIES) recentReplies.length = MAX_RECENT_REPLIES;
    }

    return { ok: true, duplicate: false, eventType };
  }

  function recentMessages() {
    return recentReplies.slice();
  }

  async function status() {
    let configuredInbox = inboxId;
    if (!configuredInbox) configuredInbox = await readSavedInboxId();
    return {
      configured: Boolean(client),
      webhookConfigured: Boolean(webhookSecret),
      inboxId: configuredInbox || "",
      replies: recentReplies.length,
      lastError
    };
  }

  return {
    isConfigured: () => Boolean(client),
    ensureInbox,
    sendMessage,
    replyToMessage,
    handleWebhookEvent,
    recentMessages,
    status
  };
}
