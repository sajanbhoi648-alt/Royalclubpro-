import crypto from "node:crypto";
import zlib from "node:zlib";
import express from "express";
import {
  LOGIN_LOCK_MINUTES,
  MAX_LOGIN_ATTEMPTS,
  MAX_MPIN_ATTEMPTS,
  MAX_OTP_ATTEMPTS,
  extractDigits,
  generateMemberId,
  generateOpaqueToken,
  generateOtpCode,
  generateSaltHex,
  hashOtp,
  hashSecretAsync,
  hashToken,
  isValidEmail,
  normalizeContactKey,
  verifyOtpHash,
  verifySecretAsync
} from "../crypto/security.js";

const VALID_NOTIFICATION_CATEGORIES = new Set(["ANNOUNCEMENT", "SECURITY", "ACCOUNT"]);
const VALID_SUPPORT_CATEGORIES = new Set([
  "ACCOUNT_ACCESS",
  "SECURITY_MPIN",
  "NOTIFICATIONS",
  "MEMBERSHIP",
  "TECHNICAL"
]);
const VALID_TICKET_PRIORITIES = new Set(["NORMAL", "HIGH", "URGENT"]);

export function formatMemberJson(user) {
  return {
    member_id: user.member_id,
    full_name: user.full_name,
    username: user.username ?? "",
    email: user.email ?? "",
    phone: user.phone ?? "",
    tier: user.tier,
    member_since: user.member_since,
    status_label: user.status_label,
    security_score: Number(user.security_score ?? 85),
    is_email_verified: Boolean(user.is_email_verified),
    is_phone_verified: Boolean(user.is_phone_verified),
    wallet_balance: Number(user.wallet_balance ?? 0)
  };
}

function formatAdminJson(admin) {
  const lastLogin = admin.last_login_at
    ? new Date(admin.last_login_at).toLocaleString("en-US", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
        hour12: true
      })
    : "Just now";
  return {
    adminId: admin.admin_id,
    fullName: admin.full_name,
    email: admin.email,
    roleLabel: admin.role_label,
    lastLoginAt: lastLogin
  };
}

function extractBearerToken(req) {
  const header = req.get("authorization") ?? "";
  if (!header.toLowerCase().startsWith("bearer ")) return null;
  const token = header.slice(7).trim();
  return token || null;
}

function asyncHandler(fn) {
  return (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);
}

function sendWithEtag(req, res, payload, cacheControl) {
  const json = JSON.stringify(payload);
  const etag = `"${crypto.createHash("sha1").update(json).digest("base64url")}"`;
  res.setHeader("ETag", etag);
  res.setHeader("Cache-Control", cacheControl);
  if (req.get("if-none-match") === etag) {
    return res.status(304).end();
  }
  const acceptEncoding = String(req.get("accept-encoding") ?? "").toLowerCase();
  if (json.length >= 1024 && acceptEncoding.includes("gzip")) {
    zlib.gzip(Buffer.from(json, "utf8"), (err, gz) => {
      if (err) {
        return res.status(200).type("application/json").send(json);
      }
      res.removeHeader("Content-Length");
      res.setHeader("Content-Encoding", "gzip");
      res.setHeader("Vary", "Accept-Encoding");
      res.status(200).type("application/json").send(gz);
    });
    return;
  }
  return res.status(200).type("application/json").send(json);
}

export function createApp({ store, config, otpDispatcher }) {
  const app = express();
  app.disable("x-powered-by");
  app.use(express.json({ limit: "256kb" }));

  // Automatically gzip JSON responses >= 1KB when the client accepts gzip (e.g. OkHttp)
  app.use((req, res, next) => {
    const origJson = res.json.bind(res);
    res.json = (body) => {
      if (res.headersSent) return origJson(body);
      const acceptEncoding = String(req.get("accept-encoding") ?? "").toLowerCase();
      if (!acceptEncoding.includes("gzip")) {
        return origJson(body);
      }
      const raw = JSON.stringify(body);
      if (!raw || raw.length < 1024) {
        return origJson(body);
      }
      zlib.gzip(Buffer.from(raw, "utf8"), (err, gz) => {
        if (err) return origJson(body);
        res.removeHeader("Content-Length");
        res.setHeader("Content-Encoding", "gzip");
        res.setHeader("Vary", "Accept-Encoding");
        res.type("application/json").send(gz);
      });
      return res;
    };
    next();
  });

  async function issueMemberSession(userId) {
    const accessToken = generateOpaqueToken("rcp_acc_");
    const refreshToken = generateOpaqueToken("rcp_ref_");
    const accessExpiresAt = new Date(Date.now() + config.accessTokenTtlSeconds * 1000);
    const refreshExpiresAt = new Date(
      Date.now() + config.refreshTokenTtlDays * 86_400 * 1000
    );

    await store.createUserSession({
      userId,
      accessTokenHash: hashToken(accessToken),
      refreshTokenHash: hashToken(refreshToken),
      accessExpiresAt,
      refreshExpiresAt
    });
    return { accessToken, refreshToken };
  }

  async function requireMemberAuth(req, res, next) {
    const token = extractBearerToken(req);
    if (!token) {
      return res.status(401).json({
        success: false,
        authenticated: false,
        message: "Authorization Bearer token is required."
      });
    }
    const session = await store.findActiveSessionByAccessTokenHash(hashToken(token));
    if (!session) {
      return res.status(401).json({
        success: false,
        authenticated: false,
        message: "Session expired or invalid token."
      });
    }
    if (session.status === "Suspended") {
      return res.status(403).json({
        success: false,
        authenticated: false,
        message: "Account is suspended. Contact support."
      });
    }
    req.memberSession = session;
    req.rawBearerToken = token;
    return next();
  }

  async function requireAdminAuth(req, res, next) {
    const token = extractBearerToken(req);
    if (!token) {
      return res.status(401).json({ message: "Admin authorization token is required." });
    }
    const admin = await store.findActiveAdminSession(hashToken(token));
    if (!admin) {
      return res.status(401).json({ message: "Admin session expired or invalid." });
    }
    req.admin = admin;
    req.rawAdminToken = token;
    return next();
  }

  app.get("/health", (_req, res) => {
    res.status(200).json({ ok: true, service: "royal-club-pro-backend" });
  });

  // =========================================================================
  // 1. DIRECT REAL LOGIN WITHOUT OTP: POST /login.php
  // =========================================================================
  app.post(
    "/login.php",
    asyncHandler(async (req, res) => {
      const loginId = String(
        req.body?.login_id ?? req.body?.email ?? req.body?.phone ?? req.body?.username ?? ""
      ).trim();
      const password = String(req.body?.password ?? "");

      if (loginId.length < 3 || password.length < 6) {
        return res.status(400).json({
          success: false,
          message: "Enter a valid phone number, email address, or username and password."
        });
      }

      const user = await store.findUserByIdentifier(loginId);
      if (!user) {
        return res.status(401).json({
          success: false,
          message: "Invalid login ID or password."
        });
      }

      if (user.status === "Suspended") {
        return res.status(403).json({
          success: false,
          message: "Your account is currently suspended. Contact concierge support."
        });
      }

      if (
        user.login_locked_until &&
        new Date(user.login_locked_until).getTime() > Date.now()
      ) {
        return res.status(423).json({
          success: false,
          message: "Account temporarily locked due to repeated failed login attempts."
        });
      }

      if (!(await verifySecretAsync(password, user.password_hash))) {
        const failureState = await store.recordLoginFailure(
          user.id,
          MAX_LOGIN_ATTEMPTS,
          LOGIN_LOCK_MINUTES
        );
        if ((failureState?.failed_login_attempts ?? 0) >= MAX_LOGIN_ATTEMPTS) {
          return res.status(423).json({
            success: false,
            message: "Account temporarily locked for 15 minutes after repeated failed attempts."
          });
        }
        return res.status(401).json({
          success: false,
          message: "Invalid login ID or password."
        });
      }

      const [cleanUser, { accessToken, refreshToken }] = await Promise.all([
        store.clearLoginFailuresOnSuccess(user.id),
        issueMemberSession(user.id)
      ]);
      const resolvedUser = cleanUser ?? user;

      return res.status(200).json({
        success: true,
        token: accessToken,
        refresh_token: refreshToken,
        user: formatMemberJson(resolvedUser)
      });
    })
  );

  // =========================================================================
  // 2. MEMBER SIGN UP: POST /signup.php
  // =========================================================================
  app.post(
    "/signup.php",
    asyncHandler(async (req, res) => {
      const fullName = String(req.body?.full_name ?? "").trim();
      const phone = String(req.body?.phone ?? "").trim();
      const username = String(req.body?.username ?? "").trim();
      const email = String(req.body?.email ?? "").trim();
      const password = String(req.body?.password ?? "");
      const referralCode = req.body?.referral_code
        ? String(req.body.referral_code).trim()
        : null;

      const digits = extractDigits(phone);
      if (fullName.length < 2) {
        return res.status(400).json({ success: false, message: "Please enter your full name." });
      }
      if (digits.length < 8 || digits.length > 15) {
        return res.status(400).json({
          success: false,
          message: "Please enter a valid mobile number (8 to 15 digits)."
        });
      }
      if (username && (username.length < 3 || /\s/.test(username))) {
        return res.status(400).json({
          success: false,
          message: "Username must be at least 3 characters with no spaces."
        });
      }
      if (email && !isValidEmail(email)) {
        return res.status(400).json({
          success: false,
          message: "Please enter a valid email address or leave email blank."
        });
      }
      if (password.length < 6) {
        return res.status(400).json({
          success: false,
          message: "Password must be at least 6 characters."
        });
      }

      const duplicate = await store.checkUserDuplicates({
        phoneDigits: digits,
        username,
        email
      });
      if (duplicate) {
        return res.status(409).json({
          success: false,
          message: "An account with this phone number, username, or email already exists. Please login instead."
        });
      }

      const passwordHash = await hashSecretAsync(password);
      let user;
      try {
        user = await store.createUser({
          memberId: generateMemberId(),
          fullName,
          username,
          email,
          phone,
          phoneDigits: digits,
          referralCode,
          passwordHash,
          isPhoneVerified: false
        });
      } catch (err) {
        if (err?.code === "23505") {
          return res.status(409).json({
            success: false,
            message: "An account with this phone number, username, or email already exists. Please login instead."
          });
        }
        throw err;
      }

      try {
        if (config.signupRequireOtp) {
          if (!otpDispatcher.isConfigured()) {
            const err = new Error("Signup OTP is enabled, but SMS OTP provider is not configured on the server.");
            err.statusCode = 503;
            throw err;
          }
          const otp = generateOtpCode();
          const salt = generateSaltHex();
          const expiresAt = new Date(Date.now() + config.otpTtlMinutes * 60_000);
          const challenge = await store.createOtpChallenge({
            contactKey: normalizeContactKey(phone),
            flowType: "SIGNUP",
            otpHash: hashOtp(otp, salt),
            otpSalt: salt,
            expiresAt,
            maxAttempts: MAX_OTP_ATTEMPTS
          });
          try {
            await otpDispatcher.sendOtp({ recipient: phone, otp, flowType: "SIGNUP" });
          } catch (err) {
            await store.deleteOtpChallenge(challenge.id);
            const dispatchErr = new Error(err.message);
            dispatchErr.statusCode = err.statusCode ?? 502;
            throw dispatchErr;
          }
          return res.status(201).json({
            success: true,
            requires_otp: true,
            token: "",
            refresh_token: "",
            user: formatMemberJson(user),
            message: `Account registered. Verify the OTP sent to ${phone}.`
          });
        }

        const { accessToken, refreshToken } = await issueMemberSession(user.id);
        return res.status(201).json({
          success: true,
          requires_otp: false,
          token: accessToken,
          refresh_token: refreshToken,
          user: formatMemberJson(user)
        });
      } catch (postCreateErr) {
        if (typeof store.deleteUserById === "function") {
          await store.deleteUserById(user.id).catch(() => {});
        }
        if (postCreateErr.statusCode) {
          return res.status(postCreateErr.statusCode).json({
            success: false,
            message: postCreateErr.message
          });
        }
        throw postCreateErr;
      }
    })
  );

  // =========================================================================
  // 3. OTP AUTH & PASSWORD RESET: POST /otp_auth.php
  // =========================================================================
  app.post(
    "/otp_auth.php",
    asyncHandler(async (req, res) => {
      const action = String(req.body?.action ?? "").trim().toLowerCase();
      const countryCode = String(req.body?.country_code ?? "").trim();
      const rawPhone = String(req.body?.phone ?? "").trim();
      const rawContact = String(req.body?.contact ?? rawPhone).trim();
      const otpCode = String(req.body?.otp ?? "").trim();
      const flowType = String(req.body?.flow_type ?? "PHONE_LOGIN").trim().toUpperCase();
      const newPassword = String(req.body?.new_password ?? "");

      const targetRecipient =
        rawContact || (countryCode ? `${countryCode}${rawPhone}` : rawPhone);

      if (action === "request_otp" || action === "forgot_password") {
        const effectiveFlow = action === "forgot_password" ? "RESET_PASSWORD" : flowType;
        const digits = extractDigits(targetRecipient);
        const looksLikeEmail = isValidEmail(targetRecipient);
        if (!looksLikeEmail && (digits.length < 7 || digits.length > 15)) {
          return res.status(400).json({
            success: false,
            message: "Enter a valid mobile number or registered email address."
          });
        }

        const user = await store.findUserByIdentifier(targetRecipient);
        if (!user) {
          return res.status(404).json({
            success: false,
            message: "No registered account found for that phone number or email."
          });
        }
        if (user.status === "Suspended") {
          return res.status(403).json({
            success: false,
            message: "Account is suspended. Contact concierge support."
          });
        }

        if (!otpDispatcher.isConfigured()) {
          return res.status(503).json({
            success: false,
            message:
              "OTP delivery provider is not configured on the server. Configure OTP_PROVIDER credentials to use OTP login or password reset."
          });
        }

        const contactKey = normalizeContactKey(targetRecipient);
        const latest = await store.getLatestOtpForContact(contactKey, effectiveFlow);
        if (latest) {
          const elapsedSec = Math.floor(
            (Date.now() - new Date(latest.last_sent_at).getTime()) / 1000
          );
          if (elapsedSec < config.otpResendCooldownSeconds) {
            const waitSec = config.otpResendCooldownSeconds - elapsedSec;
            return res.status(429).json({
              success: false,
              message: `Please wait ${waitSec}s before requesting another OTP.`
            });
          }
        }

        const otp = generateOtpCode();
        const salt = generateSaltHex();
        const expiresAt = new Date(Date.now() + config.otpTtlMinutes * 60_000);
        const challenge = await store.createOtpChallenge({
          contactKey,
          flowType: effectiveFlow,
          otpHash: hashOtp(otp, salt),
          otpSalt: salt,
          expiresAt,
          maxAttempts: MAX_OTP_ATTEMPTS
        });

        try {
          await otpDispatcher.sendOtp({
            recipient: targetRecipient,
            otp,
            flowType: effectiveFlow
          });
        } catch (err) {
          await store.deleteOtpChallenge(challenge.id);
          return res.status(err.statusCode ?? 502).json({
            success: false,
            message: err.message
          });
        }

        return res.status(200).json({
          success: true,
          message:
            action === "forgot_password"
              ? `Reset verification code sent to ${targetRecipient}.`
              : `Verification OTP sent to ${targetRecipient}.`
        });
      }

      if (action === "verify_otp") {
        if (!/^\d{6}$/.test(otpCode)) {
          return res.status(400).json({
            success: false,
            message: "Enter the 6-digit verification code."
          });
        }
        const contactKey = normalizeContactKey(targetRecipient);
        const challenge = await store.getLatestOtpForContact(contactKey, flowType);
        if (
          !challenge ||
          challenge.used_at ||
          new Date(challenge.expires_at).getTime() <= Date.now()
        ) {
          return res.status(401).json({
            success: false,
            message: "Invalid or expired OTP code."
          });
        }
        if (challenge.attempts >= challenge.max_attempts) {
          return res.status(429).json({
            success: false,
            message: "Too many failed OTP attempts. Request a new OTP."
          });
        }
        if (!verifyOtpHash(otpCode, challenge.otp_salt, challenge.otp_hash)) {
          await store.incrementOtpAttempts(challenge.id);
          return res.status(401).json({
            success: false,
            message: "Incorrect OTP Entered"
          });
        }

        const user = await store.findUserByIdentifier(targetRecipient);
        if (!user) {
          return res.status(404).json({
            success: false,
            message: "No account found for this contact."
          });
        }
        if (user.status === "Suspended") {
          return res.status(403).json({
            success: false,
            message: "Account is suspended."
          });
        }

        await store.markOtpUsed(challenge.id);
        const updatedUser = await store.markUserPhoneOrEmailVerified(
          user.id,
          targetRecipient
        );
        const { accessToken, refreshToken } = await issueMemberSession(updatedUser.id);
        return res.status(200).json({
          success: true,
          token: accessToken,
          refresh_token: refreshToken,
          user: formatMemberJson(updatedUser)
        });
      }

      if (action === "reset_password") {
        if (!/^\d{6}$/.test(otpCode)) {
          return res.status(400).json({
            success: false,
            message: "Enter the 6-digit reset verification code."
          });
        }
        if (newPassword.length < 6) {
          return res.status(400).json({
            success: false,
            message: "New password must be at least 6 characters."
          });
        }

        const contactKey = normalizeContactKey(targetRecipient);
        const challenge = await store.getLatestOtpForContact(contactKey, "RESET_PASSWORD");
        if (
          !challenge ||
          challenge.used_at ||
          new Date(challenge.expires_at).getTime() <= Date.now()
        ) {
          return res.status(401).json({
            success: false,
            message: "Invalid or expired reset verification code."
          });
        }
        if (challenge.attempts >= challenge.max_attempts) {
          return res.status(429).json({
            success: false,
            message: "Too many failed reset attempts. Request a new code."
          });
        }
        if (!verifyOtpHash(otpCode, challenge.otp_salt, challenge.otp_hash)) {
          await store.incrementOtpAttempts(challenge.id);
          return res.status(401).json({
            success: false,
            message: "Invalid or expired reset verification code."
          });
        }

        const user = await store.findUserByIdentifier(targetRecipient);
        if (!user) {
          return res.status(404).json({
            success: false,
            message: "Account not found."
          });
        }

        await store.markOtpUsed(challenge.id);
        await store.resetUserPassword(user.id, await hashSecretAsync(newPassword));
        return res.status(200).json({
          success: true,
          message: "Password reset complete. Sign in with your new password."
        });
      }

      return res.status(400).json({
        success: false,
        message: "Unsupported OTP auth action."
      });
    })
  );

  // =========================================================================
  // 4. SESSION FETCH & ACTIONS: GET /session.php, POST /session.php
  // =========================================================================
  app.get(
    "/session.php",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      return res.status(200).json({
        success: true,
        authenticated: true,
        user: formatMemberJson(req.memberSession)
      });
    })
  );

  app.post(
    "/session.php",
    asyncHandler(async (req, res) => {
      const action = String(req.body?.action ?? "").trim().toLowerCase();

      if (action === "refresh") {
        const rawRefresh = String(req.body?.refresh_token ?? "").trim();
        if (!rawRefresh) {
          return res.status(401).json({
            success: false,
            message: "Refresh token is required."
          });
        }
        const existing = await store.findActiveSessionByRefreshTokenHash(hashToken(rawRefresh));
        if (!existing || existing.status === "Suspended") {
          return res.status(401).json({
            success: false,
            message: "Session refresh rejected or expired."
          });
        }
        const nextAccess = generateOpaqueToken("rcp_acc_");
        const nextRefresh = generateOpaqueToken("rcp_ref_");
        const rotated = await store.rotateUserSessionTokens({
          sessionId: existing.id,
          accessTokenHash: hashToken(nextAccess),
          refreshTokenHash: hashToken(nextRefresh),
          accessExpiresAt: new Date(Date.now() + config.accessTokenTtlSeconds * 1000),
          refreshExpiresAt: new Date(Date.now() + config.refreshTokenTtlDays * 86_400 * 1000)
        });
        if (!rotated) {
          return res.status(401).json({
            success: false,
            message: "Session was revoked."
          });
        }
        return res.status(200).json({
          success: true,
          token: nextAccess,
          refresh_token: nextRefresh,
          user: formatMemberJson(existing)
        });
      }

      if (action === "logout") {
        const bearer = extractBearerToken(req);
        const rawRefresh = String(req.body?.refresh_token ?? "").trim();
        await store.revokeSessionByTokens({
          accessTokenHash: bearer ? hashToken(bearer) : null,
          refreshTokenHash: rawRefresh ? hashToken(rawRefresh) : null
        });
        return res.status(200).json({
          success: true,
          message: "Signed out."
        });
      }

      // All remaining session actions require an authenticated member Bearer token
      const bearer = extractBearerToken(req);
      if (!bearer) {
        return res.status(401).json({
          success: false,
          message: "Authorization Bearer token is required."
        });
      }
      const session = await store.findActiveSessionByAccessTokenHash(hashToken(bearer));
      if (!session) {
        return res.status(401).json({
          success: false,
          message: "Session expired or invalid token."
        });
      }
      if (session.status === "Suspended") {
        return res.status(403).json({
          success: false,
          message: "Account is suspended."
        });
      }

      if (action === "set_mpin") {
        const mpin = String(req.body?.mpin ?? "").trim();
        if (!/^\d{4}$/.test(mpin)) {
          return res.status(400).json({
            success: false,
            message: "Enter a 4-digit numeric MPIN."
          });
        }
        await store.setUserMpin(session.user_id, await hashSecretAsync(mpin));
        return res.status(200).json({
          success: true,
          message: "4-digit MPIN saved."
        });
      }

      if (action === "verify_mpin") {
        const mpin = String(req.body?.mpin ?? "").trim();
        if (!/^\d{4}$/.test(mpin)) {
          return res.status(400).json({
            success: false,
            message: "Enter a 4-digit numeric MPIN."
          });
        }
        if (session.mpin_locked_out || session.mpin_failed_attempts >= MAX_MPIN_ATTEMPTS) {
          return res.status(423).json({
            success: false,
            message: `MPIN is locked after ${MAX_MPIN_ATTEMPTS} failed attempts. Sign in with your password.`
          });
        }
        if (!session.mpin_hash) {
          return res.status(400).json({
            success: false,
            message: "MPIN is not configured for this account yet."
          });
        }
        if (!(await verifySecretAsync(mpin, session.mpin_hash))) {
          const failureState = await store.recordMpinFailure(session.user_id, MAX_MPIN_ATTEMPTS);
          if (failureState.mpin_locked_out) {
            return res.status(423).json({
              success: false,
              message: `MPIN locked after ${MAX_MPIN_ATTEMPTS} failed attempts. Sign in again.`
            });
          }
          const remaining = MAX_MPIN_ATTEMPTS - failureState.mpin_failed_attempts;
          return res.status(401).json({
            success: false,
            message: `Invalid MPIN. ${remaining} attempt(s) remaining.`
          });
        }

        const nextAccess = generateOpaqueToken("rcp_acc_");
        const nextRefresh = generateOpaqueToken("rcp_ref_");
        await Promise.all([
          store.resetMpinFailures(session.user_id),
          store.rotateUserSessionTokens({
            sessionId: session.id,
            accessTokenHash: hashToken(nextAccess),
            refreshTokenHash: hashToken(nextRefresh),
            accessExpiresAt: new Date(Date.now() + config.accessTokenTtlSeconds * 1000),
            refreshExpiresAt: new Date(Date.now() + config.refreshTokenTtlDays * 86_400 * 1000)
          })
        ]);
        return res.status(200).json({
          success: true,
          token: nextAccess,
          refresh_token: nextRefresh,
          user: formatMemberJson(session)
        });
      }

      if (action === "update_profile") {
        const fullName = String(req.body?.full_name ?? "").trim();
        const email = String(req.body?.email ?? "").trim();
        const phone = String(req.body?.phone ?? "").trim();
        const phoneDigits = phone ? extractDigits(phone) : "";

        if (fullName.length < 2) {
          return res.status(400).json({
            success: false,
            message: "Please enter a valid full name."
          });
        }
        if (email && !isValidEmail(email)) {
          return res.status(400).json({
            success: false,
            message: "Enter a valid email address."
          });
        }
        if (phone && (phoneDigits.length < 8 || phoneDigits.length > 15)) {
          return res.status(400).json({
            success: false,
            message: "Enter a valid phone number."
          });
        }

        if (email || phoneDigits) {
          const conflict = await store.checkUserDuplicates({
            phoneDigits: phoneDigits || "",
            username: "",
            email: email || "",
            excludeUserId: session.user_id
          });
          if (conflict) {
            return res.status(409).json({
              success: false,
              message: "Phone number or email is already linked to another member."
            });
          }
        }

        const updatedUser = await store.updateUserProfile(session.user_id, {
          fullName,
          email,
          phone,
          phoneDigits
        });
        return res.status(200).json({
          success: true,
          user: formatMemberJson(updatedUser)
        });
      }

      if (action === "update_settings") {
        await store.upsertUserSettings(session.user_id, {
          biometricEnabled: req.body?.biometric_enabled,
          announcementsPushEnabled: req.body?.announcements_push_enabled,
          securityAlertsPushEnabled: req.body?.security_alerts_push_enabled,
          compactDashboardMode: req.body?.compact_dashboard_mode
        });
        return res.status(200).json({
          success: true,
          message: "Settings saved."
        });
      }

      return res.status(400).json({
        success: false,
        message: "Unsupported session action."
      });
    })
  );

  // =========================================================================
  // 5. MEMBER CONTENT & SUPPORT REST ENDPOINTS (Strict Moshi camelCase DTOs)
  // =========================================================================
  app.get(
    "/markets",
    asyncHandler(async (req, res) => {
      const markets = await store.getMarkets();
      return sendWithEtag(req, res, markets, "public, no-cache");
    })
  );

  app.get(
    "/announcements",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const items = await store.getAnnouncements();
      return sendWithEtag(req, res, items, "private, no-cache");
    })
  );

  app.get(
    "/notifications",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const items = await store.getNotificationsForUser(req.memberSession.user_id);
      return res.status(200).json(items);
    })
  );

  app.post(
    "/notifications/:id/read",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const ok = await store.markNotificationRead(req.memberSession.user_id, req.params.id);
      if (!ok) {
        return res.status(404).json({ message: "Notification not found." });
      }
      return res.status(200).json({ message: "Notification marked as read." });
    })
  );

  app.post(
    "/notifications/fcm-token",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const token = String(req.body?.token ?? "").trim();
      const platform = String(req.body?.platform ?? "android").trim();
      const topics = Array.isArray(req.body?.topics)
        ? req.body.topics.map((t) => String(t))
        : [];
      if (!token) {
        return res.status(400).json({ message: "FCM registration token is required." });
      }
      await store.upsertFcmToken({
        userId: req.memberSession.user_id,
        token,
        platform,
        topics
      });
      return res.status(200).json({ message: "FCM device token synced." });
    })
  );

  app.get(
    "/support/tickets",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const tickets = await store.getSupportTicketsForUser(req.memberSession.user_id);
      return res.status(200).json(tickets);
    })
  );

  app.post(
    "/support/tickets",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const subject = String(req.body?.subject ?? "").trim();
      const category = String(req.body?.category ?? "ACCOUNT_ACCESS").trim().toUpperCase();
      const priority = String(req.body?.priority ?? "NORMAL").trim().toUpperCase();
      const message = String(req.body?.message ?? "").trim();

      if (!subject || message.length < 10) {
        return res.status(400).json({
          message: "Please enter a subject and at least 10 characters describing your request."
        });
      }
      if (!VALID_SUPPORT_CATEGORIES.has(category)) {
        return res.status(400).json({ message: "Invalid support ticket category." });
      }
      if (!VALID_TICKET_PRIORITIES.has(priority)) {
        return res.status(400).json({ message: "Invalid ticket priority." });
      }

      const ticket = await store.createSupportTicket({
        userId: req.memberSession.user_id,
        subject,
        category,
        priority,
        message
      });
      return res.status(201).json(ticket);
    })
  );

  // =========================================================================
  // 6. SERVER-AUTHORIZED ADMIN ENDPOINTS (Strict Moshi camelCase DTOs)
  // =========================================================================
  app.post(
    "/admin/auth/login",
    asyncHandler(async (req, res) => {
      const adminEmail = String(req.body?.adminEmail ?? "").trim();
      const password = String(req.body?.password ?? "");

      if (!adminEmail || password.length < 6) {
        return res.status(400).json({ message: "Enter a valid admin email and password." });
      }

      const admin = await store.findAdminByEmail(adminEmail);
      if (!admin || !admin.is_active || !(await verifySecretAsync(password, admin.password_hash))) {
        return res.status(401).json({ message: "Invalid administrator email or password." });
      }

      const accessToken = generateOpaqueToken("rcp_adm_");
      const expiresAt = new Date(Date.now() + config.adminTokenTtlHours * 3_600 * 1000);
      const [updatedAdmin] = await Promise.all([
        store.createAdminSession({
          adminPk: admin.id,
          accessTokenHash: hashToken(accessToken),
          expiresAt
        }),
        store.recordAdminAudit({
          actor: admin.full_name,
          action: "Admin Sign In",
          target: admin.email
        })
      ]);

      return res.status(200).json({
        accessToken,
        admin: formatAdminJson(updatedAdmin)
      });
    })
  );

  app.post(
    "/admin/auth/logout",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      await Promise.all([
        store.revokeAdminSession(hashToken(req.rawAdminToken)),
        store.recordAdminAudit({
          actor: req.admin.full_name,
          action: "Admin Sign Out",
          target: req.admin.email
        })
      ]);
      return res.status(200).json({ message: "Signed out of Admin Console." });
    })
  );

  app.get(
    "/admin/users",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const users = await store.adminListUsers();
      return res.status(200).json(users);
    })
  );

  app.patch(
    "/admin/users/:id/status",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const nextStatus = String(req.body?.status ?? "").trim();
      if (nextStatus !== "Active" && nextStatus !== "Suspended") {
        return res.status(400).json({ message: "Status must be 'Active' or 'Suspended'." });
      }
      const updated = await store.adminUpdateUserStatus(
        req.params.id,
        nextStatus,
        req.admin.full_name
      );
      if (!updated) {
        return res.status(404).json({ message: "Member not found." });
      }
      return res.status(200).json(updated);
    })
  );

  app.patch(
    "/admin/markets/:id",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const resultDisplay = String(req.body?.resultDisplay ?? "").trim();
      const isOpen = req.body?.isOpen;
      if (!resultDisplay || typeof isOpen !== "boolean") {
        return res.status(400).json({
          message: "Provide resultDisplay (string) and isOpen (boolean)."
        });
      }
      const updated = await store.adminUpdateMarket(
        req.params.id,
        { resultDisplay, isOpen },
        req.admin.full_name
      );
      if (!updated) {
        return res.status(404).json({ message: "Market not found." });
      }
      return res.status(200).json(updated);
    })
  );

  app.post(
    "/admin/announcements",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const title = String(req.body?.title ?? "").trim();
      const summary = String(req.body?.summary ?? "").trim();
      const badge = String(req.body?.badge ?? "ADMIN").trim();
      if (!title || !summary) {
        return res.status(400).json({
          message: "Enter both an announcement title and summary."
        });
      }
      const created = await store.adminCreateAnnouncement(
        { title, summary, badge },
        req.admin.full_name
      );
      return res.status(201).json(created);
    })
  );

  app.post(
    "/admin/notifications/broadcast",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const title = String(req.body?.title ?? "").trim();
      const body = String(req.body?.body ?? "").trim();
      const category = String(req.body?.category ?? "ANNOUNCEMENT").trim().toUpperCase();
      if (!title || !body) {
        return res.status(400).json({
          message: "Enter both a notification title and message body."
        });
      }
      if (!VALID_NOTIFICATION_CATEGORIES.has(category)) {
        return res.status(400).json({ message: "Invalid notification category." });
      }
      await store.adminBroadcastNotification(
        { title, body, category },
        req.admin.full_name
      );
      return res.status(201).json({ message: "Notification broadcast published to all members." });
    })
  );

  app.get(
    "/admin/audit-logs",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const logs = await store.adminListAuditLogs();
      return res.status(200).json(logs);
    })
  );

  app.use((err, req, res, _next) => {
    const errorCode = err?.code
      ? String(err.code)
      : err?.name
        ? String(err.name)
        : "INTERNAL_ERROR";
    console.error("[backend-error]", {
      method: req.method,
      path: req.path,
      code: errorCode,
      detail: err?.detail ?? null,
      message: err?.message ?? String(err)
    });
    res.status(500).json({
      success: false,
      message: "Internal server error.",
      error_code: errorCode
    });
  });

  return app;
}
