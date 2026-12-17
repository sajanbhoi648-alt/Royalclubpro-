// Email verification OTP: confirms the member's email is active before it is locked
// for withdrawals. Codes are kept in memory only.

import crypto from "node:crypto";
import { HttpError } from "./http.js";
import { enforceLimit } from "./rateLimit.js";
import { emailEnabled, sendEmailVerifyOtpEmail } from "./email.js";
import { maskEmail } from "./withdrawOtp.js";

const TTL_MS = 10 * 60 * 1000;
const RESEND_MS = 30 * 1000;
const MAX_ATTEMPTS = 5;

/** userId -> { email, hash, expiresAt, sentAt, attempts } */
const challenges = new Map();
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
    if (process.env.OTP_DEBUG === "1") console.log(`[email-otp] code for ${email} is ${code}`);
    await sendEmailVerifyOtpEmail({ to: email, otp: code, name });
    challenges.set(userId, {
      email: key,
      hash: hashCode(code),
      expiresAt: nowMs + TTL_MS,
      sentAt: nowMs,
      attempts: 0,
    });
    return { email: maskEmail(email) };
  } finally {
    sendInFlight.delete(userId);
  }
}

export function verifyEmailOtp(userId, email, code) {
  const entry = challenges.get(userId);
  if (!entry) throw new HttpError(401, "OTP session expired. Please request a new OTP.");
  if (normalizeEmail(email) !== entry.email) {
    throw bad("The email changed. Please request a new OTP.");
  }
  if (Date.now() > entry.expiresAt) {
    challenges.delete(userId);
    throw new HttpError(401, "OTP expired. Please request a new OTP.");
  }
  if (entry.attempts >= MAX_ATTEMPTS) {
    challenges.delete(userId);
    throw new HttpError(429, "Too many wrong OTP attempts. Please request a new OTP.");
  }
  const clean = String(code ?? "").trim();
  if (!clean || hashCode(clean) !== entry.hash) {
    entry.attempts += 1;
    throw new HttpError(401, "Incorrect OTP.");
  }
  challenges.delete(userId);
}

export function clearEmailOtp(userId) {
  challenges.delete(userId);
}
