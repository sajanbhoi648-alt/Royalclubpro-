import crypto from "node:crypto";
import { db, now } from "./db.js";
import { HttpError } from "./http.js";

/**
 * One reply per Idempotency-Key. The app sends one key per tap, so a double
 * tap or a retry returns the first answer and never books a bid, a withdrawal,
 * a deposit request, a payment order or an admin review twice. Only a
 * successful reply is saved, so a failed tap can be tried again with a new key.
 */
export function idempotent(route, handler) {
  return (req, res, next) => {
    const rawKey = String(req.headers["idempotency-key"] ?? "").trim();
    // Member routes carry req.user, admin routes carry req.admin.
    const ownerId = String(req.user?._id ?? req.admin?._id ?? "");
    if (!rawKey || rawKey.length > 120 || !ownerId) return handler(req, res, next);
    const key = `${ownerId}:${route}:${rawKey}`;
    const bodyHash = crypto
      .createHash("sha256")
      .update(JSON.stringify(req.body ?? {}))
      .digest("hex");
    const saved = db
      .prepare("SELECT status_code, body, body_hash FROM idempotency_keys WHERE key = ?")
      .get(key);
    if (saved) {
      if (saved.body_hash && saved.body_hash !== bodyHash) {
        return next(new HttpError(409, "This request key was already used for a different request."));
      }
      return res.status(Number(saved.status_code) || 200).json(JSON.parse(saved.body));
    }
    const sendJson = res.json.bind(res);
    res.json = (body) => {
      if (res.statusCode >= 200 && res.statusCode < 300) {
        try {
          db.prepare(
            `INSERT INTO idempotency_keys (key, user_id, route, status_code, body, body_hash, created_at)
             VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(key) DO NOTHING`,
          ).run(key, ownerId, route, res.statusCode, JSON.stringify(body), bodyHash, now());
        } catch (error) {
          console.error("[idempotency] save failed:", error?.message ?? error);
        }
      }
      return sendJson(body);
    };
    return handler(req, res, next);
  };
}
