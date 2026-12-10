import { generateId } from "../crypto/security.js";
import { buildUpiIntent, decryptSecret, encryptSecret } from "../services/upiGateway.js";

function formatStamp(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date);
  const day = String(d.getDate()).padStart(2, "0");
  const month = String(d.getMonth() + 1).padStart(2, "0");
  const year = d.getFullYear();
  const time = d.toLocaleTimeString("en-US", { hour: "2-digit", minute: "2-digit", hour12: true });
  return `${day}/${month}/${year} • ${time}`;
}

function mapGatewayRow(r, { includeSecret = false } = {}) {
  const base = {
    id: r.id,
    label: r.label,
    provider: r.provider,
    merchantName: r.merchant_name ?? "",
    upiId: r.upi_id ?? "",
    keyId: r.key_id ?? "",
    hasKeySecret: Boolean(r.key_secret),
    hasWebhookSecret: Boolean(r.webhook_secret),
    isActive: Boolean(r.is_active),
    sortOrder: Number(r.sort_order ?? 0),
    createdAt: r.created_at ? formatStamp(r.created_at) : "",
    updatedAt: r.updated_at ? formatStamp(r.updated_at) : ""
  };
  if (includeSecret) {
    base.keySecret = decryptSecret(r.key_secret);
    base.webhookSecret = decryptSecret(r.webhook_secret);
  }
  return base;
}

function mapOrderRow(r, gateway) {
  return {
    id: r.id,
    amount: Number(r.amount),
    status: r.status,
    provider: r.provider,
    providerOrderId: r.provider_order_id ?? "",
    upiIntent: r.upi_intent ?? "",
    checkoutUrl: r.checkout_url ?? "",
    depositId: r.deposit_id ?? "",
    note: r.note ?? "",
    gatewayLabel: gateway?.label ?? r.gateway_label ?? "",
    merchantName: gateway?.merchant_name ?? "",
    upiId: gateway?.upi_id ?? "",
    createdAt: r.created_at ? formatStamp(r.created_at) : "",
    paidAt: r.paid_at ? formatStamp(r.paid_at) : ""
  };
}

export function createPaymentGatewayStore({ pool }) {
  async function findGateway(id) {
    const { rows } = await pool.query(`SELECT * FROM payment_gateways WHERE id = $1`, [id]);
    return rows[0] ?? null;
  }

  return {
    async listActivePaymentGateways() {
      const { rows } = await pool.query(
        `SELECT * FROM payment_gateways
         WHERE is_active = TRUE
         ORDER BY sort_order ASC, created_at ASC`
      );
      return rows.map((r) => mapGatewayRow(r));
    },

    async findPaymentGatewayByKeyId(keyId) {
      const { rows } = await pool.query(
        `SELECT * FROM payment_gateways WHERE key_id = $1 ORDER BY is_active DESC LIMIT 1`,
        [String(keyId ?? "")]
      );
      return rows[0] ?? null;
    },

    /** Raw gateway row, including the encrypted merchant secrets. */
    async getPaymentGatewayConfig(id) {
      const { rows } = await pool.query(`SELECT * FROM payment_gateways WHERE id = $1`, [id]);
      return rows[0] ?? null;
    },

    async listPaymentGateways() {
      const { rows } = await pool.query(
        `SELECT * FROM payment_gateways ORDER BY sort_order ASC, created_at ASC`
      );
      return rows.map((r) => mapGatewayRow(r));
    },

    async createPaymentGateway(
      { label, provider, merchantName = "", upiId = "", keyId = "", keySecret = "", webhookSecret = "", isActive = true, sortOrder = 0 },
      actorName
    ) {
      const { rows } = await pool.query(
        `INSERT INTO payment_gateways
           (id, label, provider, merchant_name, upi_id, key_id, key_secret, webhook_secret, is_active, sort_order)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)
         RETURNING *`,
        [
          generateId("PGW"),
          String(label).trim(),
          String(provider).trim().toUpperCase(),
          String(merchantName).trim(),
          String(upiId).trim(),
          String(keyId).trim(),
          encryptSecret(keySecret),
          encryptSecret(webhookSecret),
          Boolean(isActive),
          Number(sortOrder) || 0
        ]
      );
      await pool.query(
        `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
        [generateId("AUD"), actorName, `Connected Payment Gateway (${rows[0].provider})`, rows[0].label]
      );
      return mapGatewayRow(rows[0]);
    },

    async updatePaymentGateway(id, patch, actorName) {
      const current = await findGateway(id);
      if (!current) return { notFound: true };

      const next = {
        label: patch.label !== undefined ? String(patch.label).trim() : current.label,
        provider:
          patch.provider !== undefined ? String(patch.provider).trim().toUpperCase() : current.provider,
        merchant_name:
          patch.merchantName !== undefined ? String(patch.merchantName).trim() : current.merchant_name,
        upi_id: patch.upiId !== undefined ? String(patch.upiId).trim() : current.upi_id,
        key_id: patch.keyId !== undefined ? String(patch.keyId).trim() : current.key_id,
        key_secret:
          patch.keySecret !== undefined && String(patch.keySecret).length > 0
            ? encryptSecret(patch.keySecret)
            : current.key_secret,
        webhook_secret:
          patch.webhookSecret !== undefined && String(patch.webhookSecret).length > 0
            ? encryptSecret(patch.webhookSecret)
            : current.webhook_secret,
        is_active: patch.isActive !== undefined ? Boolean(patch.isActive) : current.is_active,
        sort_order:
          patch.sortOrder !== undefined ? Number(patch.sortOrder) || 0 : current.sort_order
      };

      const { rows } = await pool.query(
        `UPDATE payment_gateways
         SET label = $2, provider = $3, merchant_name = $4, upi_id = $5, key_id = $6,
             key_secret = $7, webhook_secret = $8, is_active = $9, sort_order = $10, updated_at = NOW()
         WHERE id = $1
         RETURNING *`,
        [
          id,
          next.label,
          next.provider,
          next.merchant_name,
          next.upi_id,
          next.key_id,
          next.key_secret,
          next.webhook_secret,
          next.is_active,
          next.sort_order
        ]
      );
      await pool.query(
        `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
        [generateId("AUD"), actorName, "Updated Payment Gateway", rows[0].label]
      );
      return { gateway: mapGatewayRow(rows[0]) };
    },

    async deletePaymentGateway(id, actorName) {
      const current = await findGateway(id);
      if (!current) return { notFound: true };
      await pool.query(`DELETE FROM payment_gateways WHERE id = $1`, [id]);
      await pool.query(
        `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
        [generateId("AUD"), actorName, "Removed Payment Gateway", current.label]
      );
      return { deleted: true };
    },

    async createPaymentOrder({ id: presetId, userId, gateway, amount, note = "", providerOrderId = "", checkoutUrl = "" }) {
      const id = presetId || generateId("UPO");
      const upiIntent =
        buildUpiIntent({
          upiId: gateway.upi_id,
          merchantName: gateway.merchant_name,
          amount,
          orderRef: id,
          note
        }) || "";
      const { rows } = await pool.query(
        `INSERT INTO payment_orders
           (id, user_id, gateway_id, gateway_label, provider, provider_order_id, amount, status, upi_intent, checkout_url, note)
         VALUES ($1, $2, $3, $4, $5, $6, $7, 'PENDING', $8, $9, $10)
         RETURNING *`,
        [
          id,
          userId,
          gateway.id,
          gateway.label,
          gateway.provider,
          providerOrderId,
          amount,
          upiIntent,
          checkoutUrl,
          String(note ?? "").slice(0, 180)
        ]
      );
      return mapOrderRow(rows[0], gateway);
    },

    async getPaymentOrder(id, userId) {
      const { rows } = await pool.query(
        `SELECT o.*, g.label AS gateway_label, g.merchant_name, g.upi_id, g.provider AS gateway_provider
         FROM payment_orders o
         LEFT JOIN payment_gateways g ON g.id = o.gateway_id
         WHERE o.id = $1 AND o.user_id = $2`,
        [id, userId]
      );
      if (rows.length === 0) return null;
      return mapOrderRow(rows[0], rows[0]);
    },

    /** A copy safe for the provider status check (includes the gateway keys). */
    async getPaymentOrderWithGateway(id, userId) {
      const { rows } = await pool.query(
        `SELECT o.*, g.label AS gateway_label, g.merchant_name, g.upi_id, g.provider AS gateway_provider
         FROM payment_orders o
         LEFT JOIN payment_gateways g ON g.id = o.gateway_id
         WHERE o.id = $1 AND o.user_id = $2`,
        [id, userId]
      );
      if (rows.length === 0) return null;
      const row = rows[0];
      const gateway = row.gateway_id ? await findGateway(row.gateway_id) : null;
      return { order: mapOrderRow(row, row), gateway, raw: row };
    },

    /** Order + gateway for an unauthenticated provider webhook. */
    async getPaymentOrderForWebhook(orderId) {
      const { rows } = await pool.query(`SELECT * FROM payment_orders WHERE id = $1`, [orderId]);
      if (rows.length === 0) return null;
      const gateway = rows[0].gateway_id ? await findGateway(rows[0].gateway_id) : null;
      return { order: mapOrderRow(rows[0], gateway ?? rows[0]), gateway, raw: rows[0] };
    },

    /**
     * Pending orders that a provider can still confirm, newest last.
     * UPI-only gateways are skipped because they have no status API.
     */
    async listPendingPaymentOrdersForSync({ limit = 25, maxAgeMinutes = 1440 } = {}) {
      const { rows } = await pool.query(
        `SELECT * FROM payment_orders
         WHERE status = 'PENDING'
           AND provider <> 'UPI_STATIC'
           AND provider_order_id <> ''
           AND created_at >= ${
             pool.dialect === "mysql"
               ? "DATE_SUB(NOW(), INTERVAL $1 MINUTE)"
               : "NOW() - ($1::int * INTERVAL '1 minute')"
           }
         ORDER BY created_at ASC
         LIMIT $2`,
        [Math.max(1, Number(maxAgeMinutes) || 1440), Math.min(Number(limit) || 25, 100)]
      );
      const out = [];
      for (const row of rows) {
        const gateway = row.gateway_id ? await findGateway(row.gateway_id) : null;
        out.push({ order: mapOrderRow(row, gateway ?? row), gateway });
      }
      return out;
    },

    async listPaymentOrders({ status = "", limit = 250 } = {}) {
      const st = String(status ?? "").trim();
      const { rows } = await pool.query(
        `SELECT o.*, g.label AS gateway_label, g.merchant_name, g.upi_id, u.member_id, u.full_name, u.phone
         FROM payment_orders o
         LEFT JOIN payment_gateways g ON g.id = o.gateway_id
         LEFT JOIN users u ON u.id = o.user_id
         WHERE ($1 = '' OR UPPER(o.status) = UPPER($1))
         ORDER BY o.created_at DESC
         LIMIT $2`,
        [st, Math.min(Number(limit) || 250, 500)]
      );
      return rows.map((r) => ({
        ...mapOrderRow(r, r),
        userId: r.user_id,
        memberId: r.member_id ?? "",
        userName: r.full_name ?? "Member",
        userPhone: r.phone ?? ""
      }));
    },

    /**
     * Credits the member wallet once for a paid gateway order.
     * Returns { walletBalance, order } or { notFound } / { conflict }.
     */
    async markPaymentOrderPaid(orderId, { providerPaymentId = "", adminNote = "" } = {}) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: oRows } = await client.query(
          `SELECT * FROM payment_orders WHERE id = $1 FOR UPDATE`,
          [orderId]
        );
        if (oRows.length === 0) {
          await client.query("ROLLBACK");
          return { notFound: true };
        }
        const order = oRows[0];
        if (order.status === "PAID") {
          const { rows: uRows } = await client.query(`SELECT wallet_balance FROM users WHERE id = $1`, [
            order.user_id
          ]);
          await client.query("ROLLBACK");
          return {
            order: mapOrderRow(order, order),
            walletBalance: Number(uRows[0]?.wallet_balance ?? 0),
            alreadyCredited: true
          };
        }
        if (order.status !== "PENDING") {
          await client.query("ROLLBACK");
          return { conflict: `Payment ${orderId} is already ${order.status}.` };
        }

        const { rows: uRows } = await client.query(`SELECT * FROM users WHERE id = $1 FOR UPDATE`, [
          order.user_id
        ]);
        const user = uRows[0];
        if (!user) {
          await client.query("ROLLBACK");
          return { notFound: true };
        }

        const amount = Number(order.amount);
        const before = Number(user.wallet_balance ?? 0);
        const after = before + amount;
        const stamp = formatStamp(new Date());
        const depositId = generateId("DEP");
        const txnId = generateId("TXN");

        await client.query(
          `UPDATE users SET wallet_balance = $2, updated_at = NOW(), last_active_at = NOW() WHERE id = $1`,
          [user.id, after]
        );
        await client.query(
          `INSERT INTO deposits
             (id, user_id, method, amount, status, reference_code, proof_note, admin_note, reviewed_by, reviewed_at, timestamp_label)
           VALUES ($1, $2, $3, $4, 'APPROVED', $5, $6, $7, 'UPI Gateway', NOW(), $8)`,
          [
            depositId,
            user.id,
            `UPI • ${order.gateway_label || order.provider}`,
            amount,
            order.id,
            `Auto verified by ${order.provider}`,
            adminNote,
            stamp
          ]
        );
        await client.query(
          `INSERT INTO passbook_entries (
             id, user_id, title, reference_code, date_time_label, category_label,
             transaction_type, game_type, session, number_value, is_debit, amount,
             balance_before, balance_after
           ) VALUES ($1, $2, $3, $4, $5, 'CREDIT', 'DEPOSIT', 'UPI', 'WALLET', $6, FALSE, $7, $8, $9)`,
          [
            txnId,
            user.id,
            `Wallet Top-Up (${order.gateway_label || order.provider})`,
            order.id,
            stamp,
            depositId,
            amount,
            before,
            after
          ]
        );
        await client.query(
          `INSERT INTO notifications (id, user_id, title, description, category, date_label, time_label)
           VALUES ($1, $2, $3, $4, 'ACCOUNT', $5, $6)`,
          [
            generateId("NTF"),
            user.id,
            "Wallet Credited",
            `₹${amount} added via ${order.gateway_label || "UPI"} (${order.id}).`,
            stamp.split(" • ")[0],
            new Date().toLocaleTimeString("en-US", { hour: "2-digit", minute: "2-digit", hour12: true })
          ]
        );
        const { rows: updated } = await client.query(
          `UPDATE payment_orders
           SET status = 'PAID', provider_payment_id = $2, deposit_id = $3, paid_at = NOW(), updated_at = NOW()
           WHERE id = $1
           RETURNING *`,
          [orderId, providerPaymentId, depositId]
        );
        await client.query("COMMIT");
        return {
          order: mapOrderRow(updated[0], order),
          walletBalance: after,
          depositId
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async markPaymentOrderFailed(orderId, note = "") {
      const { rows } = await pool.query(
        `UPDATE payment_orders
         SET status = 'FAILED', note = CASE WHEN $2 = '' THEN note ELSE $2 END, updated_at = NOW()
         WHERE id = $1 AND status = 'PENDING'
         RETURNING *`,
        [orderId, String(note ?? "").slice(0, 180)]
      );
      return rows.length > 0 ? mapOrderRow(rows[0], rows[0]) : null;
    }
  };
}
