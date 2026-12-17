// Referral code helpers. A code is RC plus six letters or digits.
import crypto from "node:crypto";

// One referrer can earn the signup bonus for this many new members in 24 hours.
export const MAX_REFERRAL_BONUS_PER_DAY = 10;

const CODE_RE = /^RC[A-Z0-9]{6}$/;

/** Returns the clean upper-case code, or null when the text is not a valid code. */
export function normalizeReferralCode(value) {
  const code = String(value ?? "").trim().toUpperCase();
  return CODE_RE.test(code) ? code : null;
}

export function newReferralCode() {
  return `RC${crypto.randomInt(100000, 1000000)}`;
}

/** Makes a referral code that no user has yet. */
export function uniqueReferralCode(db) {
  for (let i = 0; i < 50; i++) {
    const code = newReferralCode();
    if (!db.prepare("SELECT 1 FROM users WHERE referral_code = ?").get(code)) return code;
  }
  // Very unlikely fallback with more possible values.
  return `RC${crypto.randomBytes(3).toString("hex").toUpperCase()}`;
}

/** Hides the middle digits of a phone number for the referral list. */
export function maskPhone(phone) {
  const text = String(phone ?? "");
  if (text.length < 4) return "****";
  return `${text.slice(0, 2)}******${text.slice(-2)}`;
}
