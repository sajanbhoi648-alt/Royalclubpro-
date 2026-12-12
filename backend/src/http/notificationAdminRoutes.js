import { generateId } from "../crypto/security.js";
import {
  NOTIFICATION_TYPES,
  validateNotificationText
} from "../services/notificationService.js";

/**
 * Admin side of the notification system (spec sections 7.2 and 8).
 * Campaign rows are saved first, then sent in batches of 500 in the background.
 * A retry can never send the same member the same campaign twice.
 */
export function registerNotificationAdminRoutes(app, deps) {
  const {
    store,
    requireAdminAuth,
    requireAdminRole,
    asyncHandler,
    notificationService
  } = deps;
  const pool = store?.pool;
  const guarded = [asyncHandler(requireAdminAuth), requireAdminRole];

  const db = (sql, params = []) => pool.query(sql, params);

  function mapCampaign(row) {
    return {
      id: row.id,
      title: row.title,
      body: row.body,
      type: row.type,
      imageUrl: row.image_url ?? "",
      deepLink: row.deep_link ?? "",
      audience: row.audience_json ?? {},
      status: row.status,
      sentCount: Number(row.sent_count ?? 0),
      failCount: Number(row.fail_count ?? 0),
      createdBy: row.created_by ?? "",
      scheduledAt: row.scheduled_at ?? null,
      createdAt: row.created_at
    };
  }

  function audienceWhere(audience = {}, params) {
    const clauses = ["COALESCE(u.status, 'Active') = 'Active'"];
    const minBalance = Number(audience.min_balance ?? 0);
    if (Number.isFinite(minBalance) && minBalance > 0) {
      params.push(minBalance);
      clauses.push(`COALESCE(u.wallet_balance, 0) >= $${params.length}`);
    }
    const days = Number(audience.last_active_days ?? 0);
    if (Number.isFinite(days) && days > 0) {
      const cutoff = new Date(Date.now() - Math.min(days, 3650) * 86400000);
      params.push(cutoff);
      clauses.push(`COALESCE(u.updated_at, u.created_at) >= $${params.length}`);
    }
    return clauses.join(" AND ");
  }

  async function countAudience(audience = {}) {
    const params = [];
    const where = audienceWhere(audience, params);
    const { rows } = await db(`SELECT COUNT(*)::int AS count FROM users u WHERE ${where}`, params);
    return Number(rows?.[0]?.count ?? 0);
  }

  async function audienceBatch(audience, afterId, size = 500) {
    const params = [afterId, size];
    const where = audienceWhere(audience, params);
    params.push(afterId);
    const { rows } = await db(
      `SELECT u.id FROM users u WHERE ${where} AND u.id::text > $${params.length}::text
       ORDER BY u.id::text ASC LIMIT $2`,
      params
    );
    return rows.map((r) => r.id);
  }

  async function sendCampaign(campaignId) {
    const { rows } = await db(`SELECT * FROM campaigns WHERE id = $1 LIMIT 1`, [campaignId]);
    const campaign = rows[0];
    if (!campaign) return { notFound: true };
    if (campaign.status === "sending" || campaign.status === "sent") {
      return { conflict: `This campaign is already ${campaign.status}.` };
    }
    await db(`UPDATE campaigns SET status = 'sending' WHERE id = $1`, [campaignId]);

    (async () => {
      let afterId = "";
      let sent = 0;
      let failed = 0;
      const audience = campaign.audience_json ?? {};
      try {
        for (;;) {
          const ids = await audienceBatch(audience, afterId, 500);
          if (ids.length === 0) break;
          afterId = ids[ids.length - 1];
          for (const userId of ids) {
            let claimed = false;
            try {
              const claim = await db(
                `INSERT INTO campaign_deliveries (campaign_id, user_id, notification_id)
                 VALUES ($1, $2, '')
                 ON CONFLICT (campaign_id, user_id) DO NOTHING`,
                [campaignId, userId]
              );
              claimed = (claim.rowCount ?? 0) > 0;
            } catch {
              claimed = true;
            }
            if (!claimed) continue;
            try {
              const payload =
                campaign.type === "offer"
                  ? {
                      offer_title: campaign.title,
                      offer_body: campaign.body,
                      date: new Date(Date.now() + 7 * 86_400_000).toLocaleDateString("en-GB"),
                      deep_link: campaign.deep_link ?? ""
                    }
                  : { title: campaign.title, body: campaign.body, deep_link: campaign.deep_link ?? "" };
              const result = await notificationService.send({
                userId,
                type: campaign.type === "offer" ? "offer" : "notice",
                payload: { ...payload, ref_id: campaign.id },
                imageUrl: campaign.image_url,
                campaignId
              });
              if (result?.id) {
                await db(
                  `UPDATE campaign_deliveries SET notification_id = $3
                   WHERE campaign_id = $1 AND user_id = $2`,
                  [campaignId, userId, result.id]
                ).catch(() => {});
              }
              sent += 1;
            } catch {
              failed += 1;
            }
          }
          await db(
            `UPDATE campaigns SET sent_count = $2, fail_count = $3 WHERE id = $1`,
            [campaignId, sent, failed]
          );
          // 500 per second keeps FCM from throttling the whole send.
          await new Promise((resolve) => setTimeout(resolve, 1000));
        }
        await db(
          `UPDATE campaigns SET status = 'sent', sent_count = $2, fail_count = $3 WHERE id = $1`,
          [campaignId, sent, failed]
        );
      } catch (err) {
        await db(
          `UPDATE campaigns SET status = 'failed', sent_count = $2, fail_count = $3 WHERE id = $1`,
          [campaignId, sent, failed]
        ).catch(() => {});
        console.error("[campaign] send failed:", err?.message ?? err);
      }
    })();

    return { started: true };
  }

  /* --------------------------------------------------------- campaigns */

  app.get(
    "/admin/campaigns",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(
        `SELECT * FROM campaigns ORDER BY created_at DESC LIMIT 200`
      );
      return res.status(200).json(rows.map(mapCampaign));
    })
  );

  app.post(
    "/admin/campaigns",
    ...guarded,
    asyncHandler(async (req, res) => {
      const title = String(req.body?.title ?? "").trim();
      const body = String(req.body?.body ?? "").trim();
      const type = String(req.body?.type ?? "offer").trim().toLowerCase();
      const deepLink = String(req.body?.deepLink ?? req.body?.deep_link ?? "").trim();
      const imageUrl = String(req.body?.imageUrl ?? req.body?.image_url ?? "").trim();
      const audience = req.body?.audience && typeof req.body.audience === "object" ? req.body.audience : {};
      const scheduledAt = req.body?.scheduledAt ? new Date(req.body.scheduledAt) : null;

      if (!["offer", "notice"].includes(type)) {
        return res.status(400).json({ message: "Type must be offer or notice." });
      }
      const problem = validateNotificationText(title, body);
      if (problem) return res.status(400).json({ message: problem });

      const id = generateId("CMP");
      const { rows } = await db(
        `INSERT INTO campaigns
           (id, title, body, type, image_url, deep_link, audience_json, scheduled_at, status, created_by)
         VALUES ($1, $2, $3, $4, $5, $6, $7::jsonb, $8, 'draft', $9)
         RETURNING *`,
        [id, title, body, type, imageUrl || null, deepLink || null, JSON.stringify(audience), scheduledAt, req.admin.full_name]
      );
      const reach = await countAudience(audience).catch(() => 0);
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Created Campaign",
        target: `${id} (${title})`
      });
      return res.status(201).json({ ...mapCampaign(rows[0]), audienceCount: reach });
    })
  );

  app.get(
    "/admin/campaigns/:id/stats",
    ...guarded,
    asyncHandler(async (req, res) => {
      const { rows } = await db(`SELECT * FROM campaigns WHERE id = $1 LIMIT 1`, [req.params.id]);
      if (!rows[0]) return res.status(404).json({ message: "Campaign not found." });
      const audience = rows[0].audience_json ?? {};
      const reach = await countAudience(audience).catch(() => 0);
      return res.status(200).json({
        ...mapCampaign(rows[0]),
        audienceCount: reach,
        delivered: Number(rows[0].sent_count ?? 0),
        opened: 0
      });
    })
  );

  app.post(
    "/admin/campaigns/:id/test",
    ...guarded,
    asyncHandler(async (req, res) => {
      const { rows } = await db(`SELECT * FROM campaigns WHERE id = $1 LIMIT 1`, [req.params.id]);
      const campaign = rows[0];
      if (!campaign) return res.status(404).json({ message: "Campaign not found." });
      const userId = String(req.body?.userId ?? req.body?.user_id ?? "").trim();
      if (!userId) {
        return res.status(400).json({
          message: "Enter the user id of the test phone. The test goes to that member's device."
        });
      }
      try {
        const result = await notificationService.send({
          userId,
          type: campaign.type === "offer" ? "offer" : "notice",
          payload: {
            offer_title: campaign.title,
            offer_body: campaign.body,
            title: campaign.title,
            body: campaign.body,
            deep_link: campaign.deep_link ?? "",
            ref_id: `test_${campaign.id}_${Date.now()}`
          },
          imageUrl: campaign.image_url,
          deliver: "await"
        });
        return res.status(200).json({
          message: result?.push?.ok ? "Test sent to the device." : "Test saved in the inbox. Push did not go out.",
          result
        });
      } catch (err) {
        return res.status(400).json({ message: err?.message ?? String(err) });
      }
    })
  );

  app.post(
    "/admin/campaigns/:id/send",
    ...guarded,
    asyncHandler(async (req, res) => {
      const confirm = req.body?.confirm === true || String(req.body?.confirm ?? "") === "yes";
      if (!confirm) {
        const { rows } = await db(`SELECT audience_json FROM campaigns WHERE id = $1 LIMIT 1`, [req.params.id]);
        if (!rows[0]) return res.status(404).json({ message: "Campaign not found." });
        const reach = await countAudience(rows[0].audience_json ?? {}).catch(() => 0);
        return res.status(400).json({ message: `This will reach ${reach} members. Send confirm: true to continue.`, audienceCount: reach });
      }
      const result = await sendCampaign(req.params.id);
      if (result.notFound) return res.status(404).json({ message: "Campaign not found." });
      if (result.conflict) return res.status(409).json({ message: result.conflict });
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Sent Campaign",
        target: req.params.id
      });
      return res.status(202).json({ message: "Campaign sending started. Check the list for progress." });
    })
  );

  /* ------------------------------------------- one message, one member */

  app.post(
    "/admin/notifications/user/:id",
    ...guarded,
    asyncHandler(async (req, res) => {
      const userId = String(req.params.id ?? "").trim();
      const type = String(req.body?.type ?? "notice").trim();
      if (!NOTIFICATION_TYPES[type]) {
        return res.status(400).json({ message: "Unknown notification type." });
      }
      const title = String(req.body?.title ?? "").trim();
      const body = String(req.body?.body ?? "").trim();
      let payload = req.body?.payload && typeof req.body.payload === "object" ? { ...req.body.payload } : {};
      if (title || body) {
        const problem = validateNotificationText(title || body, body || title);
        if (problem) return res.status(400).json({ message: problem });
        payload = { ...payload, title: title || body, body: body || title, offer_title: title || body, offer_body: body || title };
      }
      try {
        const result = await notificationService.send({
          userId,
          type,
          payload,
          deliver: "await"
        });
        await store.recordAdminAudit({
          actor: req.admin.full_name,
          action: "Sent User Notification",
          target: `${userId} (${type})`
        });
        return res.status(201).json({ message: "Notification saved and pushed.", result });
      } catch (err) {
        return res.status(400).json({ message: err?.message ?? String(err) });
      }
    })
  );

  /* ------------------------------------------------------ failed pushes */

  app.get(
    "/admin/notification-log",
    ...guarded,
    asyncHandler(async (req, res) => {
      const status = String(req.query?.status ?? "").trim().toLowerCase();
      const { rows } = await db(
        `SELECT l.id, l.notification_id, l.user_id, l.channel, l.status, l.error_text, l.created_at,
                n.title, n.type, u.member_id, u.full_name
         FROM notification_log l
         LEFT JOIN notifications n ON n.id = l.notification_id
         LEFT JOIN users u ON u.id = l.user_id
         WHERE ($1 = '' OR LOWER(l.status) = $1)
         ORDER BY l.created_at DESC LIMIT 200`,
        [status]
      );
      return res.status(200).json(
        rows.map((r) => ({
          id: r.id,
          notificationId: r.notification_id,
          userId: r.user_id,
          memberId: r.member_id ?? "",
          userName: r.full_name ?? "",
          channel: r.channel,
          status: r.status,
          error: r.error_text ?? "",
          title: r.title ?? "",
          type: r.type ?? "",
          createdAt: r.created_at
        }))
      );
    })
  );

  app.post(
    "/admin/notification-log/:id/retry",
    ...guarded,
    asyncHandler(async (req, res) => {
      const { rows } = await db(
        `SELECT * FROM notification_log WHERE id = $1 LIMIT 1`,
        [req.params.id]
      );
      const log = rows[0];
      if (!log) return res.status(404).json({ message: "Log entry not found." });
      if (log.channel !== "push") {
        return res.status(400).json({ message: "Only a push entry can be retried." });
      }
      const { rows: nRows } = await db(`SELECT * FROM notifications WHERE id = $1 LIMIT 1`, [log.notification_id]);
      const note = nRows[0];
      if (!note || !log.user_id) {
        return res.status(400).json({ message: "The original message or member is missing." });
      }
      try {
        const result = await notificationService.send({
          userId: log.user_id,
          type: note.type,
          payload: { ...(note.data_json ?? {}), ref_id: `retry_${log.id}` },
          deliver: "await"
        });
        return res.status(200).json({ message: "Push retry sent.", result });
      } catch (err) {
        return res.status(400).json({ message: err?.message ?? String(err) });
      }
    })
  );

  /* --------------------------------------------------------- templates */

  app.get(
    "/admin/notification-templates",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const templates = await notificationService.listTemplates();
      return res.status(200).json(templates);
    })
  );

  app.put(
    "/admin/notification-templates/:type",
    ...guarded,
    asyncHandler(async (req, res) => {
      try {
        const saved = await notificationService.saveTemplate({
          type: req.params.type,
          title: req.body?.title,
          body: req.body?.body,
          isActive: req.body?.isActive !== false
        });
        await store.recordAdminAudit({
          actor: req.admin.full_name,
          action: "Updated Notification Template",
          target: req.params.type
        });
        return res.status(200).json(saved);
      } catch (err) {
        return res.status(400).json({ message: err?.message ?? String(err) });
      }
    })
  );
}
