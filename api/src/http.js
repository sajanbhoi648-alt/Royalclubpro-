import crypto from "node:crypto";

export const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS ||
  "https://admin.royalclubpro.com,https://royalclubpro.com,https://www.royalclubpro.com")
  .split(",")
  .map((value) => value.trim())
  .filter(Boolean);

export function cors(req, res, next) {
  const origin = req.headers.origin;
  if (origin) {
    const allowed = ALLOWED_ORIGINS.includes(origin) || ALLOWED_ORIGINS.includes("*");
    if (allowed) {
      res.setHeader("Access-Control-Allow-Origin", origin);
      res.setHeader("Access-Control-Allow-Credentials", "true");
      res.setHeader("Vary", "Origin");
      res.setHeader("Access-Control-Allow-Methods", "GET,POST,PUT,PATCH,DELETE,OPTIONS");
      res.setHeader("Access-Control-Allow-Headers", "Content-Type, Accept, Authorization, Idempotency-Key");
    }
  }
  if (req.method === "OPTIONS") {
    res.statusCode = 204;
    return res.end();
  }
  return next();
}

// Every API response gets strict headers. The API only sends JSON, files and
// errors, so it never needs to load scripts or be shown inside a frame.
const API_CSP = "default-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'";

export function securityHeaders(_req, res, next) {
  res.setHeader("Content-Security-Policy", API_CSP);
  res.setHeader("X-Frame-Options", "DENY");
  res.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
  next();
}

export function parseCookies(header) {
  const out = {};
  if (!header) return out;
  for (const part of header.split(";")) {
    const index = part.indexOf("=");
    if (index === -1) continue;
    out[part.slice(0, index).trim()] = decodeURIComponent(part.slice(index + 1).trim());
  }
  return out;
}

export const cookieDomain = process.env.COOKIE_DOMAIN || undefined;

export function setSessionCookie(res, name, value, maxAgeSeconds) {
  const parts = [
    `${name}=${encodeURIComponent(value)}`,
    "Path=/",
    "HttpOnly",
    "SameSite=None",
    "Secure",
    `Max-Age=${maxAgeSeconds}`,
  ];
  if (cookieDomain) parts.push(`Domain=${cookieDomain}`);
  res.appendHeader("Set-Cookie", parts.join("; "));
}

export function clearSessionCookie(res, name) {
  const parts = [`${name}=`, "Path=/", "HttpOnly", "SameSite=None", "Secure", "Max-Age=0"];
  if (cookieDomain) parts.push(`Domain=${cookieDomain}`);
  res.appendHeader("Set-Cookie", parts.join("; "));
}

export class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export const bad = (message) => new HttpError(400, message);
export const unauthorized = (message = "Authentication required.") => new HttpError(401, message);

export function asInt(value, fallback = 0) {
  const parsed = Number(value);
  return Number.isFinite(parsed) ? Math.trunc(parsed) : fallback;
}

export const today = () => new Date().toISOString().slice(0, 10);
export const newToken = () => crypto.randomBytes(32).toString("hex");
