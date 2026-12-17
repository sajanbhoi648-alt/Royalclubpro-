// Withdrawal OTP: a 6 digit code goes to the member's email address.
// The code is kept in memory only, so nothing is stored on disk.

import crypto from "node:crypto";
import { HttpError } from "./http.js";
import { enforceLimit } from "./rateLimit.js";
import { emailEnabled, sendWithdrawOtpEmail } from "./email.js";

const TTL_MS = 10 * 60 * 1000;
const RESEND_MS = 30 * 1000;
const MAX_ATTEMPTS = 5;

/** userId -> { hash, expiresAt, sentAt, attempts, amountPaise } */
const challenges = new Map();
// A user with an email send still on its way. Stops a double tap from sending two mails.
const sendInFlight = new Set();

const hashCode = (code) => crypto.createHash("sha256").update(String(code)).digest("hex");
const newCode = () => String(crypto.randomInt(100000, 1000000));

export function maskEmail(email) {
  const text = String(email || "").trim();
  const at = text.indexOf("@");
  if (at < 1) return text;
  const name = text.slice(0, at);
  const domain = text.slice(at + 1);
  const shown = name.length <= 2 ? name.slice(0, 1) : name.slice(0, 2);
  return `${shown}${"*".repeat(Math.max(2, name.length - shown.length))}@${domain}`;
}

export const emailOtpConfigured = () => emailEnabled();

/** Sends a fresh code. Throws a readable error when email is not set up. */
export async function issueWithdrawOtp({ userId, email, name, amountPaise }) {
  enforceLimit(`withdraw-otp-user:${userId}`, 5, 60 * 60 * 1000, "Too many OTP requests.");
  const nowMs = Date.now();
  const existing = challenges.get(userId);
  if (existing && nowMs - existing.sentAt < RESEND_MS) {
    const wait = Math.ceil((RESEND_MS - (nowMs - existing.sentAt)) / 1000);
    throw new HttpError(429, `Please wait ${wait} seconds before asking for another OTP.`);
  }
  if (sendInFlight.has(userId)) {
    throw new HttpError(429, "An OTP request is already in progress. Please wait.");
  }
  sendInFlight.add(userId);
  try {
    const code = newCode();
    if (process.env.OTP_DEBUG === "1") console.log(`[withdraw-otp] code for ${email} is ${code}`);
    await sendWithdrawOtpEmail({ to: email, otp: code, name, amountRupees: (amountPaise / 100).toFixed(2) });
    challenges.set(userId, {
      hash: hashCode(code),
      expiresAt: nowMs + TTL_MS,
      sentAt: nowMs,
      attempts: 0,
      amountPaise,
    });
    return { email: maskEmail(email) };
  } finally {
    sendInFlight.delete(userId);
  }
}

export function hasPendingOtp(userId) {
  const entry = challenges.get(userId);
  return Boolean(entry) && Date.now() <= entry.expiresAt;
}

/** Checks the code and removes it. Throws when the code is wrong or expired. */
export function verifyWithdrawOtp(userId, code) {
  const entry = challenges.get(userId);
  if (!entry) throw new HttpError(401, "OTP session expired. Please request a new OTP.");
  if (Date.now() > entry.expiresAt) {
    challenges.delete(userId);
    throw new HttpError(401, "OTP session expired. Please request a new OTP.");
  }
  if (entry.attempts >= MAX_ATTEMPTS) {
    challenges.delete(userId);
    throw new HttpError(429, "Too many wrong OTP attempts. Please request a new OTP.");
  }
  if (hashCode(String(code || "").trim()) !== entry.hash) {
    entry.attempts += 1;
    throw new HttpError(401, "Incorrect OTP.");
  }
  const amountPaise = entry.amountPaise;
  challenges.delete(userId);
  return { amountPaise };
}
