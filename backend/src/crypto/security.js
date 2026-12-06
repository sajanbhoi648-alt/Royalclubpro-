import crypto from "node:crypto";

export const MAX_MPIN_ATTEMPTS = 5;
export const MAX_LOGIN_ATTEMPTS = 5;
export const LOGIN_LOCK_MINUTES = 15;
export const MAX_OTP_ATTEMPTS = 5;

const EMAIL_REGEX = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

export function hashSecret(plainText) {
  const salt = crypto.randomBytes(16).toString("hex");
  const derived = crypto.scryptSync(plainText, salt, 64).toString("hex");
  return `scrypt$${salt}$${derived}`;
}

export function verifySecret(plainText, storedHash) {
  if (typeof plainText !== "string" || typeof storedHash !== "string") {
    return false;
  }
  if (!storedHash.startsWith("scrypt$")) {
    return false;
  }
  const parts = storedHash.split("$");
  if (parts.length !== 3) return false;
  const [, salt, expectedHex] = parts;
  if (
    !salt ||
    !expectedHex ||
    expectedHex.length % 2 !== 0 ||
    !/^[0-9a-f]+$/i.test(expectedHex)
  ) {
    return false;
  }
  try {
    const expectedBuf = Buffer.from(expectedHex, "hex");
    if (expectedBuf.length === 0) return false;
    const candidateBuf = crypto.scryptSync(plainText, salt, expectedBuf.length);
    if (candidateBuf.length !== expectedBuf.length) return false;
    return crypto.timingSafeEqual(expectedBuf, candidateBuf);
  } catch {
    return false;
  }
}

export function generateOpaqueToken(prefix = "rcp_") {
  return `${prefix}${crypto.randomBytes(32).toString("base64url")}`;
}

export function hashToken(token) {
  return crypto.createHash("sha256").update(String(token)).digest("hex");
}

export function generateOtpCode() {
  return crypto.randomInt(100000, 1000000).toString();
}

export function generateSaltHex(bytes = 16) {
  return crypto.randomBytes(bytes).toString("hex");
}

export function hashOtp(otpCode, salt) {
  return crypto.createHmac("sha256", salt).update(String(otpCode)).digest("hex");
}

export function verifyOtpHash(otpCode, salt, expectedHex) {
  const candidate = Buffer.from(hashOtp(otpCode, salt), "hex");
  const expected = Buffer.from(expectedHex, "hex");
  if (candidate.length !== expected.length) return false;
  return crypto.timingSafeEqual(candidate, expected);
}

export function extractDigits(raw) {
  return String(raw ?? "").replace(/\D/g, "");
}

export function isValidEmail(raw) {
  return EMAIL_REGEX.test(String(raw ?? "").trim());
}

export function normalizeContactKey(raw) {
  const trimmed = String(raw ?? "").trim();
  if (trimmed.includes("@")) {
    return trimmed.toLowerCase();
  }
  const digits = extractDigits(trimmed);
  return digits.length > 10 ? digits.slice(-10) : digits;
}

export function generateMemberId() {
  const code = crypto.randomBytes(3).toString("hex").toUpperCase();
  return `RCP-${code}`;
}

export function generateId(prefix) {
  const rand = crypto.randomBytes(4).toString("hex").toUpperCase();
  return `${prefix}-${rand}`;
}
