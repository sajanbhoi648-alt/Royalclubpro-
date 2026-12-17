// Small in-memory rate limiter for login and OTP routes.
// Counts live in this process only, so a server restart clears them.
// Each key has a fixed window: the count resets when the window ends.

import { HttpError } from "./http.js";

/** key -> { count, resetAt } */
const buckets = new Map();
const MAX_KEYS = 5000;

function prune(nowMs) {
  if (buckets.size < MAX_KEYS) return;
  for (const [key, entry] of buckets) {
    if (entry.resetAt <= nowMs) buckets.delete(key);
  }
}

/** Counts one hit for key. Returns whether the hit is allowed. */
export function consume(key, max, windowMs) {
  const nowMs = Date.now();
  prune(nowMs);
  const entry = buckets.get(key);
  if (!entry || entry.resetAt <= nowMs) {
    buckets.set(key, { count: 1, resetAt: nowMs + windowMs });
    return { allowed: true, retryAfterSec: 0, remaining: Math.max(max - 1, 0) };
  }
  if (entry.count >= max) {
    return {
      allowed: false,
      retryAfterSec: Math.max(1, Math.ceil((entry.resetAt - nowMs) / 1000)),
      remaining: 0,
    };
  }
  entry.count += 1;
  return { allowed: true, retryAfterSec: 0, remaining: max - entry.count };
}

/** Throws 429 when the key has used up its window. */
export function enforceLimit(key, max, windowMs, message = "Too many attempts.") {
  const result = consume(key, max, windowMs);
  if (!result.allowed) {
    const minutes = Math.max(1, Math.ceil(result.retryAfterSec / 60));
    throw new HttpError(429, `${message} Try again in ${minutes} minute${minutes === 1 ? "" : "s"}.`);
  }
  return result;
}

export function resetLimit(key) {
  buckets.delete(key);
}

export function resetAllLimits() {
  buckets.clear();
}

/**
 * Client IP for rate limiting. The last X-Forwarded-For entry is the one our
 * own proxy added, so a fake value at the front cannot change the bucket.
 */
export function clientIp(req) {
  const forwarded = String(req.headers["x-forwarded-for"] || "");
  const parts = forwarded
    .split(",")
    .map((part) => part.trim())
    .filter(Boolean);
  const ip = parts.length > 0 ? parts[parts.length - 1] : String(req.ip || "");
  return ip.replace(/^::ffff:/, "") || "unknown";
}
