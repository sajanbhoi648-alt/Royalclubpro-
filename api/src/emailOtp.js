// Email verification OTP: confirms the member's email is active before it is locked
// for withdrawals. Codes are kept in memory only.

import crypto from "node:crypto";
import { deleteOtpChallenge, getOtpChallenge, saveOtpChallenge, setOtpChallengeAttempts } from "./db.js";
import { HttpError } from "./http.js";
import { enforceLimit } from "./rateLimit.js";
import { emailEnabled, sendEmailVerifyOtpEmail } from "./email.js";
import { maskEmail } from "./withdrawOtp.js";

const TTL_MS = 10 * 60 * 1000;
const RESEND_MS = 30 * 1000;
const MAX_ATTEMPTS = 5;

const otpScope = (userId) => `email:${userId}`;
const sendInFlight = new Set();

const hashCode = (code) => crypto.createHash("sha256").update(String(code)).digest("hex");
const newCode = () => String(crypto.randomInt(100000, 1000000));
const normalizeEmail = (value) => String(value ?? "").trim().toLowerCase();

export const emailPattern = /^[^\s@]+@[^\s@]+\.[A-Za-z]{2,}$/;

export function decodeEmail(raw) {
  const email = String(raw ?? "").trim();
  if (!email || email.length > 160 || !emailPattern.test(email)) {
    throw bad("Enter a valid email address.");
  }
  return email;
}

export async function issueEmailOtp({ userId, email, name }) {
  if (!emailEnabled()) {
    throw new HttpError(503, "Email delivery is not set up on the server yet. Please contact support.");
  }
  enforceLimit(`email-otp-user:${userId}`, 5, 60 * 60 * 1000, "Too many OTP requests.");
  const key = normalizeEmail(email);
  const nowMs = Date.now();
  const existing = getOtpChallenge(otpScope(userId));
  if (existing && nowMs - Number(existing.sent_at) < RESEND_MS) {
    const wait = Math.ceil((RESEND_MS - (nowMs - Number(existing.sent_at))) / 1000);
    throw new HttpError(429, `Please wait ${wait} seconds before asking for another OTP.`);
  }
  if (sendInFlight.has(userId)) {
    throw new HttpError(429, "An OTP request is already in progress. Please wait.");
  }
  sendInFlight.add(userId);
  try {
    const code = newCode();
    if (process.env.OTP_DEBUG === "1") console.log(`[email-otp] code for ${email} is ${code}`);
    await sendEmailVerifyOtpEmail({ to: email, otp: code, name });
    saveOtpChallenge({
      scope: otpScope(userId),
      target: key,
      hash: hashCode(code),
      expires_at: nowMs + TTL_MS,
      attempts: 0,
      sent_at: nowMs,
      flow_type: "EMAIL_VERIFY",
    });
    return { email: maskEmail(email) };
  } finally {
    sendInFlight.delete(userId);
  }
}

export function verifyEmailOtp(userId, email, code) {
  const scope = otpScope(userId);
  const entry = getOtpChallenge(scope);
  if (!entry) throw new HttpError(401, "OTP session expired. Please request a new OTP.");
  if (normalizeEmail(email) !== entry.target) {
    throw bad("The email changed. Please request a new OTP.");
  }
  if (Date.now() > Number(entry.expires_at)) {
    deleteOtpChallenge(scope);
    throw new HttpError(401, "OTP expired. Please request a new OTP.");
  }
  if (Number(entry.attempts) >= MAX_ATTEMPTS) {
    deleteOtpChallenge(scope);
    throw new HttpError(429, "Too many wrong OTP attempts. Please request a new OTP.");
  }
  const clean = String(code ?? "").trim();
  if (!clean || hashCode(clean) !== entry.hash) {
    setOtpChallengeAttempts(scope, Number(entry.attempts) + 1);
    throw new HttpError(401, "Incorrect OTP.");
  }
  deleteOtpChallenge(scope);
}

export function clearEmailOtp(userId) {
  deleteOtpChallenge(otpScope(userId));
}
