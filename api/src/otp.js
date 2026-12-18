// Phone OTP login for the Android app (old PHP path: otp_auth.php).
// The app sends {action: "request_otp" | "verify_otp" | "forgot_password" | "reset_password"}.
// OTP delivery uses the same Renflair SMS gateway as the old send-otp.php.

import { Router } from "express";
import crypto from "node:crypto";
import bcrypt from "bcryptjs";
import { db, deleteOtpChallenge, getOtpChallenge, newId, now, saveOtpChallenge, setOtpChallengeAttempts } from "./db.js";
import { createUserSession, userPublic } from "./auth.js";
import { HttpError, bad } from "./http.js";
import { clientIp, enforceLimit } from "./rateLimit.js";
import { uniqueReferralCode } from "./referrals.js";

const OTP_TTL_MS = 10 * 60 * 1000;
const RESEND_COOLDOWN_MS = 30 * 1000;
const MAX_ATTEMPTS = 5;
const SMS_ENDPOINT = process.env.RENFLAIR_SMS_URL || "https://sms.renflair.in/V1.php";

/** OTP codes are stored in SQLite so a restart or a second worker keeps them. */
const otpScope = (phone) => `phone:${phone}`;
// A phone with a send still on its way. Stops a double tap from sending two SMS.
const sendInFlight = new Set();

export const toRupees = (paise) => Math.round(Number(paise)) / 100;

export function normalizePhone(raw) {
  const digits = String(raw ?? "").replace(/\D/g, "");
  if (digits.length === 12 && digits.startsWith("91")) return digits.slice(-10);
  if (digits.length === 11 && digits.startsWith("0")) return digits.slice(-10);
  return digits;
}

const otpKey = (otp) => crypto.createHash("sha256").update(String(otp)).digest("hex");

function smsApiKey() {
  return String(process.env.RENFLAIR_API_KEY ?? "")
    .trim()
    .replace(/^"|"$/g, "");
}

async function sendOtpSms(phone, otp) {
  if (process.env.OTP_DEBUG === "1") {
    console.log(`[otp] debug mode: OTP for ${phone} is ${otp}`);
    return;
  }
  const key = smsApiKey();
  if (!key) {
    throw new HttpError(
      503,
      "SMS OTP delivery is not configured on the server. Add RENFLAIR_API_KEY in the API environment variables.",
    );
  }
  const url = new URL(SMS_ENDPOINT);
  url.searchParams.set("API", key);
  url.searchParams.set("PHONE", phone);
  url.searchParams.set("OTP", otp);
  let response;
  try {
    response = await fetch(url, { headers: { Accept: "application/json, text/plain, */*" } });
  } catch {
    throw new HttpError(502, "Unable to reach the SMS gateway. Please try again.");
  }
  const raw = await response.text().catch(() => "");
  if (!response.ok) {
    throw new HttpError(502, `SMS gateway returned HTTP ${response.status}.`);
  }
  const text = raw.trim().toLowerCase();
  const failed =
    text.includes("invalid api") ||
    text.includes("unauthorized") ||
    text.includes("insufficient") ||
    text.includes("failed") ||
    text.startsWith("error");
  if (failed) throw new HttpError(502, raw.trim().slice(0, 180) || "SMS gateway rejected the request.");
}

function newOtp() {
  return String(crypto.randomInt(100000, 1000000));
}

function issueChallenge(phone, flowType) {
  const otp = newOtp();
  saveOtpChallenge({
    scope: otpScope(phone),
    target: phone,
    hash: otpKey(otp),
    expires_at: Date.now() + OTP_TTL_MS,
    attempts: 0,
    sent_at: Date.now(),
    flow_type: flowType,
  });
  return otp;
}

const findByPhone = (phone) => db.prepare("SELECT * FROM users WHERE phone = ?").get(phone);

/** 1234, 1111 and other easy 4-digit PINs are not allowed. */
function isEasyMpin(mpin) {
  if (!/^\d{4}$/.test(mpin)) return false;
  if (new Set(mpin).size === 1) return true;
  const digits = [...mpin].map(Number);
  const ascending = digits.every((d, i) => i === 0 || d === digits[i - 1] + 1);
  const descending = digits.every((d, i) => i === 0 || d === digits[i - 1] - 1);
  return ascending || descending;
}

function createUserForPhone(phone, signupComplete = 1) {
  const id = newId();
  const referralCode = uniqueReferralCode(db);
  db.prepare(
    `INSERT INTO users (id, phone, email, name, password_hash, referral_code, balance_paise, created_at, signup_complete)
     VALUES (?, ?, NULL, ?, ?, ?, 0, ?, ?)`,
  ).run(
    id,
    phone,
    "Royal Member",
    // OTP users have no password until they set one.
    bcrypt.hashSync(crypto.randomBytes(24).toString("hex"), 10),
    referralCode,
    now(),
    signupComplete,
  );
  return db.prepare("SELECT * FROM users WHERE id = ?").get(id);
}

function authPayload(user, tokens) {
  const payload = userPublic(user);
  return {
    success: true,
    message: "Account Verified with OTP",
    requiresOtp: false,
    token: tokens.accessToken,
    refresh_token: tokens.refreshToken,
    user: { ...payload, wallet_balance: toRupees(payload.balancePaise), balance: toRupees(payload.balancePaise) },
    ...payload,
    wallet_balance: toRupees(payload.balancePaise),
    balance: toRupees(payload.balancePaise),
  };
}

export const otpRouter = Router();

const PATHS = new Set(["/otp_auth.php", "/send-otp.php", "/otp.php"]);

otpRouter.post([...PATHS], async (req, res, next) => {
  try {
    const body = req.body && typeof req.body === "object" ? req.body : {};
    const action = String(body.action ?? "verify_otp").toLowerCase();
    const phone = normalizePhone(body.phone || body.contact);
    const flowType = String(body.flow_type ?? "PHONE_LOGIN").trim().toUpperCase();

    if (!phone || phone.length < 10) throw bad("Enter a valid mobile number.");
    const ip = clientIp(req);

    if (
      action === "request_otp" ||
      action === "send_otp" ||
      action === "forgot_password" ||
      action === "forgot_mpin"
    ) {
      // Signup OTP is only for new numbers. An unfinished signup (no password yet)
      // can ask again so the member is not locked out of their own number.
      const signupExisting = findByPhone(phone);
      if (flowType === "SIGNUP" && signupExisting && Number(signupExisting.signup_complete ?? 1) === 1) {
        throw new HttpError(409, "This mobile number is already registered. Please login.");
      }
      // Password and MPIN reset are only for existing members.
      if ((action === "forgot_password" || action === "forgot_mpin") && !signupExisting) {
        throw new HttpError(404, "No account found with this mobile number. Please sign up.");
      }
      enforceLimit(`otp-request-ip:${ip}`, 10, 15 * 60 * 1000, "Too many OTP requests.");
      const existing = getOtpChallenge(otpScope(phone));
      if (existing && Date.now() - Number(existing.sent_at) < RESEND_COOLDOWN_MS) {
        throw new HttpError(429, "Please wait a few seconds before asking for another OTP.");
      }
      enforceLimit(`otp-request-phone:${phone}`, 5, 60 * 60 * 1000, "Too many OTP requests for this number.");
      if (sendInFlight.has(phone)) {
        throw new HttpError(429, "An OTP request is already in progress. Please wait.");
      }
      sendInFlight.add(phone);
      let otp;
      try {
        const previous = getOtpChallenge(otpScope(phone));
        otp = issueChallenge(
          phone,
          action === "forgot_password"
            ? "RESET_PASSWORD"
            : action === "forgot_mpin"
              ? "RESET_MPIN"
              : flowType,
        );
        try {
          await sendOtpSms(phone, otp);
        } catch (error) {
          // The SMS did not go out: keep the old code (if any) and let the member retry.
          if (previous) saveOtpChallenge(previous);
          else deleteOtpChallenge(otpScope(phone));
          throw error;
        }
      } finally {
        sendInFlight.delete(phone);
      }
      res.json({
        success: true,
        requires_otp: true,
        message: `OTP Sent to : ${phone}`,
      });
      return;
    }

    if (action === "verify_otp" || action === "reset_password" || action === "reset_mpin") {
      enforceLimit(`otp-verify-ip:${ip}`, 30, 15 * 60 * 1000, "Too many OTP attempts.");
      const scope = otpScope(phone);
      const entry = getOtpChallenge(scope);
      if (!entry) throw new HttpError(401, "OTP session expired. Please request a new OTP.");
      if (Date.now() > Number(entry.expires_at)) {
        deleteOtpChallenge(scope);
        throw new HttpError(401, "OTP session expired. Please request a new OTP.");
      }
      if (Number(entry.attempts) >= MAX_ATTEMPTS) {
        deleteOtpChallenge(scope);
        throw new HttpError(429, "Too many incorrect OTP attempts. Please request a new OTP.");
      }
      if (otpKey(body.otp) !== entry.hash) {
        setOtpChallengeAttempts(scope, Number(entry.attempts) + 1);
        throw new HttpError(401, "Incorrect OTP Entered");
      }
      // The code stays valid until the whole step succeeds, so a rejected
      // password or easy MPIN can be corrected without asking for a new OTP.

      const existingUser = findByPhone(phone);
      if (action === "reset_mpin" && !existingUser) {
        throw new HttpError(404, "No account found with this mobile number. Please sign up.");
      }
      if (existingUser?.disabled) {
        throw new HttpError(403, existingUser.block_reason || "Your account is blocked.");
      }

      if (action === "reset_mpin") {
        const newMpin = String(body.new_mpin ?? body.newMpin ?? body.mpin ?? "").trim();
        if (!/^\d{4}$/.test(newMpin)) throw bad("Enter a 4-digit numeric MPIN.");
        if (isEasyMpin(newMpin)) {
          throw bad("This MPIN is too easy to guess. Avoid 1234, 1111 and similar.");
        }
        // OTP proves phone ownership, so the new MPIN also clears the MPIN lock.
        db.prepare(
          "UPDATE users SET mpin_hash = ?, mpin_failed_attempts = 0, mpin_locked_until = NULL WHERE id = ?",
        ).run(bcrypt.hashSync(newMpin, 10), existingUser.id);
        deleteOtpChallenge(scope);
        res.json({ success: true, message: "MPIN changed. Login with your new MPIN." });
        return;
      }

      if (action === "reset_password") {
        const newPassword = String(body.new_password ?? body.newPassword ?? "");
        if (newPassword.length < 6) throw bad("Password must be at least 6 characters.");
        db.prepare("UPDATE users SET password_hash = ?, signup_complete = 1 WHERE id = ?").run(
          bcrypt.hashSync(newPassword, 10),
          existingUser.id,
        );
        deleteOtpChallenge(scope);
        res.json({ success: true, message: "Password reset complete. Sign in with your new password." });
        return;
      }

      const isSignupFlow = String(entry.flow_type || "").toUpperCase() === "SIGNUP";
      if (isSignupFlow && existingUser && Number(existingUser.signup_complete ?? 1) === 1) {
        deleteOtpChallenge(scope);
        throw new HttpError(409, "This mobile number is already registered. Please login.");
      }
      const user = existingUser || createUserForPhone(phone, isSignupFlow ? 0 : 1);
      deleteOtpChallenge(scope);

      // One-device login: keep the device details the app sent.
      const tokens = createUserSession(res, user.id, {
        deviceId: String(body.deviceId ?? body.device_id ?? "").trim(),
        deviceName: String(body.deviceName ?? body.device_name ?? "").trim(),
        ip: String(req.headers["x-forwarded-for"] || req.ip || "")
          .split(",")[0]
          .trim()
          .replace(/^::ffff:/, ""),
      });
      res.json(authPayload(user, tokens));
      return;
    }

    throw bad(`Unknown OTP action: ${action}`);
  } catch (error) {
    next(error);
  }
});
