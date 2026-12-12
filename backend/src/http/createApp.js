import crypto from "node:crypto";
import path from "node:path";
import zlib from "node:zlib";
import { fileURLToPath } from "node:url";
import express from "express";
import {
  LOGIN_LOCK_MINUTES,
  MAX_LOGIN_ATTEMPTS,
  MAX_MPIN_ATTEMPTS,
  MAX_OTP_ATTEMPTS,
  extractDigits,
  generateId,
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
import {
  PAYMENT_PROVIDERS,
  createProviderOrder,
  decryptSecret,
  fetchProviderOrderStatus,
  verifyPay0WebhookHash,
  verifyPaytmChecksum
} from "../services/upiGateway.js";
import { createFcmService } from "../services/fcmService.js";
import { createNotificationService } from "../services/notificationService.js";
import { registerNotificationAdminRoutes } from "./notificationAdminRoutes.js";
import { createAgentMailService } from "../services/agentMailService.js";
import { WEBSITE_CONFIG_DEFAULTS, registerAdminPanelRoutes } from "./adminPanelApi.js";
import { memberDepositGuard, memberWithdrawGuard } from "../store/adminFinanceStore.js";

const VALID_NOTIFICATION_CATEGORIES = new Set(["ANNOUNCEMENT", "SECURITY", "ACCOUNT"]);
const VALID_SUPPORT_CATEGORIES = new Set([
  "ACCOUNT_ACCESS",
  "SECURITY_MPIN",
  "NOTIFICATIONS",
  "MEMBERSHIP",
  "TECHNICAL"
]);
const VALID_TICKET_PRIORITIES = new Set(["NORMAL", "HIGH", "URGENT"]);
const VALID_TICKET_STATUSES = new Set(["OPEN", "IN_PROGRESS", "RESOLVED"]);
const SUPPORT_CHAT_KINDS = new Set(["IMAGE", "VIDEO", "AUDIO"]);
const MAX_SUPPORT_ATTACHMENT_BYTES = 6 * 1024 * 1024;

/**
 * App spec section 15: a money call (deposit, withdrawal, bet) may carry an
 * Idempotency-Key header, one key per tap. A repeated key returns the first
 * stored answer, so a double tap cannot move money twice.
 */
function idempotentRoute(store, route, handler) {
  return async (req, res, next) => {
    const rawKey = String(req.get("Idempotency-Key") ?? "").trim();
    const userId = String(req.memberSession?.user_id ?? "");
    if (!rawKey || rawKey.length > 120 || !userId || !store.pool) {
      return handler(req, res, next);
    }
    const key = `${userId}:${route}:${rawKey}`;
    try {
      const { rows } = await store.pool.query(
        `SELECT status_code, body FROM idempotency_keys WHERE key = $1 LIMIT 1`,
        [key]
      );
      if (rows[0]) {
        return res.status(Number(rows[0].status_code) || 200).json(rows[0].body);
      }
    } catch {
      // The table may not exist on an old database. Run the call normally.
    }
    const sendJson = res.json.bind(res);
    let saved = null;
    res.json = (body) => {
      if (res.statusCode >= 200 && res.statusCode < 300) saved = { status: res.statusCode, body };
      return sendJson(body);
    };
    await handler(req, res, next);
    if (saved) {
      try {
        await store.pool.query(
          `INSERT INTO idempotency_keys (key, user_id, route, status_code, body)
           VALUES ($1, $2, $3, $4, $5)
           ON CONFLICT (key) DO NOTHING`,
          [key, userId, route, saved.status, JSON.stringify(saved.body)]
        );
      } catch {
        // Losing the saved key is not a money error. The row is already written.
      }
    }
  };
}

/**
 * Reads one chat attachment. The app sends the file as base64, because the
 * phones and the admin console both use plain JSON.
 */
function parseSupportChatAttachment(raw) {
  if (!raw || typeof raw !== "object") return { attachment: null, error: null };
  const kind = String(raw.kind ?? "").trim().toUpperCase();
  const mime = String(raw.mime ?? "").trim().toLowerCase();
  const fileName = String(raw.fileName ?? "").trim().slice(0, 180);
  const rawData = String(raw.dataBase64 ?? "").trim();
  if (!rawData) return { attachment: null, error: null };
  if (!SUPPORT_CHAT_KINDS.has(kind)) {
    return { attachment: null, error: "Attach an image, a video or an audio file." };
  }
  if (!/^(image|video|audio)\//.test(mime)) {
    return { attachment: null, error: "This file type is not supported." };
  }
  const data = rawData.replace(/^data:[^;]+;base64,/, "").replace(/\s+/g, "");
  if (!/^[A-Za-z0-9+/]+={0,2}$/.test(data)) {
    return { attachment: null, error: "The attached file is damaged. Choose it again." };
  }
  const size = Math.floor((data.length * 3) / 4);
  if (size > MAX_SUPPORT_ATTACHMENT_BYTES) {
    return { attachment: null, error: "The file is larger than 6 MB. Choose a smaller one." };
  }
  return { attachment: { kind, mime, fileName, size, data }, error: null };
}
const VALID_MARKET_STATUS_MODES = new Set([
  "RUNNING_NOW",
  "RUNNING_FOR_CLOSE",
  "CLOSED_FOR_TODAY",
  "PAUSED"
]);
const VALID_USER_STATUSES = new Set(["Active", "Suspended", "Blocked"]);
const SENSITIVE_PII_BROADCAST_REGEX =
  /(\b\d{12}\b|\b[A-Z]{5}\d{4}[A-Z]\b|password\s*:|otp\s*code|a\/c\s*\d{9,}|\bpin\s*:\s*\d{4})/i;

function isRestrictedMemberStatus(status) {
  return status === "Suspended" || status === "Blocked";
}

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
    wallet_balance: Number(user.wallet_balance ?? 0),
    payout_details: {
      upi_id_or_phone: user.upi_id_or_phone ?? "",
      account_holder_name: user.account_holder_name ?? "",
      bank_account_number: user.bank_account_number ?? "",
      ifsc_code: user.ifsc_code ?? "",
      bank_name: user.bank_name ?? ""
    }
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

export function createApp({ store, config, otpDispatcher, fcmService }) {
  const resolvedFcmService = fcmService || createFcmService({ pool: store?.pool, config: config || {} });
  // Notification Spec v1.0: one service sends every event. Business code must
  // never call FCM directly.
  const notificationService = createNotificationService({
    pool: store?.pool,
    fcmService: resolvedFcmService
  });
  // AgentMail gives support its own inbox. It creates the inbox on the first send.
  const agentMailService = createAgentMailService({ pool: store?.pool, config: config || {} });
  const app = express();
  app.disable("x-powered-by");

  // Basic security headers on every response.
  app.use((_req, res, next) => {
    res.setHeader("X-Content-Type-Options", "nosniff");
    res.setHeader("X-Frame-Options", "DENY");
    res.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
    next();
  });

  // Simple in-memory rate limit for login endpoints.
  const loginRateBuckets = new Map();
  const LOGIN_RATE_WINDOW_MS = 15 * 60 * 1000;
  const LOGIN_RATE_MAX = 30;
  app.use((req, res, next) => {
    if (req.path !== "/login.php" && req.path !== "/admin/auth/login") return next();
    const ip = req.ip || req.socket?.remoteAddress || "unknown";
    const now = Date.now();
    let bucket = loginRateBuckets.get(ip);
    if (!bucket || now > bucket.resetAt) {
      bucket = { count: 0, resetAt: now + LOGIN_RATE_WINDOW_MS };
      loginRateBuckets.set(ip, bucket);
    }
    bucket.count += 1;
    if (bucket.count > LOGIN_RATE_MAX) {
      return res.status(429).json({ message: "Too many login attempts. Try again later." });
    }
    next();
  });

  // CORS for the Admin Console when it runs on its own domain. The admin API
  // still needs a Bearer token, so this only lets the browser read the reply.
  const adminWebOrigins = String(process.env.ADMIN_WEB_ORIGINS ?? "")
    .split(",")
    .map((value) => value.trim())
    .filter(Boolean);
  const isAllowedWebOrigin = (origin) =>
    adminWebOrigins.includes("*") ||
    adminWebOrigins.includes(origin) ||
    /^https:\/\/([a-z0-9-]+\.)*royalclubpro\.(store|com)$/.test(origin) ||
    /^https:\/\/([a-z0-9-]+\.)*royalclub\.cloud$/.test(origin);
  // Public read endpoints used by the marketing website. The site runs on
  // royalclubpro.store while this API runs on api.royalclubpro.store.
  const PUBLIC_SITE_PATHS = new Set(["/markets", "/site-config"]);
  app.use((req, res, next) => {
    const origin = req.get("origin") ?? "";
    const isAdminPath = req.path.startsWith("/admin");
    const isPublicSitePath = PUBLIC_SITE_PATHS.has(req.path) && req.method === "GET";
    if (!origin || (!isAdminPath && !isPublicSitePath) || !isAllowedWebOrigin(origin)) {
      return next();
    }
    res.setHeader("Access-Control-Allow-Origin", origin);
    res.setHeader("Vary", "Origin");
    res.setHeader(
      "Access-Control-Allow-Methods",
      isPublicSitePath ? "GET, OPTIONS" : "GET, POST, PUT, PATCH, DELETE, OPTIONS"
    );
    res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
    res.setHeader("Access-Control-Max-Age", "600");
    if (req.method === "OPTIONS") return res.status(204).end();
    return next();
  });

  // AgentMail posts new mail here. The signature check needs the raw body, so
  // this route is registered before the JSON parser.
  app.post(
    "/webhooks/agentmail",
    express.raw({ type: "application/json", limit: "3mb" }),
    (req, res) => {
      try {
        const result = agentMailService.handleWebhookEvent(req.body, req.headers);
        return res.status(202).json({ received: true, ...result });
      } catch (err) {
        return res.status(err?.statusCode === 503 ? 503 : 400).json({
          received: false,
          message: err?.message ?? "Webhook rejected."
        });
      }
    }
  );

  // Support chat attachments are sent as base64, so the JSON body can be large.
  app.use(express.json({ limit: "12mb" }));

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

  async function notifyAfterCommit(type, args) {
    // Spec 6.2: send after the commit. A failed push must never break the money flow.
    try {
      return await notificationService.send({ type, ...args });
    } catch (err) {
      console.error(`[notifications] ${type} failed:`, err?.message ?? err);
      return null;
    }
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
    if (isRestrictedMemberStatus(session.status)) {
      return res.status(403).json({
        success: false,
        authenticated: false,
        message:
          session.status === "Blocked"
            ? "Account is blocked. Contact support."
            : "Account is suspended. Contact support."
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

  function requireAdminRole(req, res, next) {
    const role = String(req.admin?.role_label ?? "").trim();
    if (!req.admin?.is_active || !role || /^(viewer|readonly)$/i.test(role)) {
      return res.status(403).json({ message: "Insufficient admin role permissions for this action." });
    }
    return next();
  }

  app.get("/health", (_req, res) => {
    // `rules` marks the settlement logic build, so a deploy can be checked.
    res.status(200).json({ ok: true, service: "royal-club-pro-backend", rules: "settle-2" });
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

      if (isRestrictedMemberStatus(user.status)) {
        return res.status(403).json({
          success: false,
          message:
            user.status === "Blocked"
              ? "Your account is currently blocked. Contact concierge support."
              : "Your account is currently suspended. Contact concierge support."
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
        if (isRestrictedMemberStatus(user.status)) {
          return res.status(403).json({
            success: false,
            message:
              user.status === "Blocked"
                ? "Account is blocked. Contact concierge support."
                : "Account is suspended. Contact concierge support."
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
        if (isRestrictedMemberStatus(user.status)) {
          return res.status(403).json({
            success: false,
            message: user.status === "Blocked" ? "Account is blocked." : "Account is suspended."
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
        if (!existing || isRestrictedMemberStatus(existing.status)) {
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
      if (isRestrictedMemberStatus(session.status)) {
        return res.status(403).json({
          success: false,
          message: session.status === "Blocked" ? "Account is blocked." : "Account is suspended."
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
  // 5. MEMBER CONTENT, CONFIG, WALLET & SUPPORT ENDPOINTS (Moshi camelCase DTOs)
  // =========================================================================
  app.get(
    "/app-config",
    asyncHandler(async (req, res) => {
      const appConfig = await store.getAppConfig();
      return sendWithEtag(req, res, appConfig, "public, no-cache");
    })
  );

  app.put(
    "/session/payout-details",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const updated = await store.updateUserPayoutDetails(req.memberSession.user_id, {
        upiIdOrPhone: req.body?.upiIdOrPhone ?? "",
        accountHolderName: req.body?.accountHolderName ?? "",
        bankAccountNumber: req.body?.bankAccountNumber ?? "",
        ifscCode: req.body?.ifscCode ?? "",
        bankName: req.body?.bankName ?? ""
      });
      return res.status(200).json(updated);
    })
  );

  app.get(
    "/bids",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const bids = await store.listUserBids(req.memberSession.user_id);
      return res.status(200).json(bids);
    })
  );

  app.post(
    "/bids",
    asyncHandler(requireMemberAuth),
    idempotentRoute(store, "bids", asyncHandler(async (req, res) => {
      const marketId = String(req.body?.marketId ?? "").trim();
      const marketName = String(req.body?.marketName ?? "").trim();
      const sessionLabel = String(req.body?.sessionLabel ?? "OPEN").trim().toUpperCase();
      const bids = Array.isArray(req.body?.bids) ? req.body.bids : [];

      if ((!marketId && !marketName) || bids.length === 0 || bids.length > 100) {
        return res.status(400).json({
          message: "Provide a market and 1 to 100 valid bid selections."
        });
      }
      for (const b of bids) {
        const num = String(b?.number ?? "").trim();
        const amt = Number(b?.amount);
        if (!num || !Number.isFinite(amt) || amt <= 0) {
          return res.status(400).json({ message: "Each bid must include a valid number and positive amount." });
        }
      }

      try {
        const result = await store.placeMemberBids(req.memberSession.user_id, {
          marketId,
          marketName,
          sessionLabel,
          bids
        });
        return res.status(201).json(result);
      } catch (err) {
        if (err?.statusCode) {
          return res.status(err.statusCode).json({ message: err.message });
        }
        throw err;
      }
    }))
  );

  app.get(
    "/deposits",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const deposits = await store.listUserDeposits(req.memberSession.user_id);
      return res.status(200).json(deposits);
    })
  );

  app.post(
    "/deposits",
    asyncHandler(requireMemberAuth),
    idempotentRoute(store, "deposits", asyncHandler(async (req, res) => {
      const amount = Number(req.body?.amount);
      const method = String(req.body?.method ?? "").trim();
      const referenceCode = String(req.body?.referenceCode ?? "").trim();
      const proofNote = String(req.body?.proofNote ?? "").trim();

      // App spec 7.2: the same UTR must not open a second deposit.
      const duplicateReference =
        referenceCode && typeof store.findDepositByReference === "function"
          ? await store.findDepositByReference(req.memberSession.user_id, referenceCode)
          : null;
      const guard = memberDepositGuard({ amount, referenceCode, duplicateReference });
      if (guard) return res.status(guard.status).json({ message: guard.message });
      if (!method || method.length > 48) {
        return res.status(400).json({ message: "Select a valid payment method." });
      }

      const created = await store.createMemberDeposit(req.memberSession.user_id, {
        amount,
        method,
        referenceCode,
        proofNote
      });
      return res.status(201).json(created);
    }))
  );

  // ---------------------------------------------------------------------
  // UPI Payment Gateway (member side)
  // ---------------------------------------------------------------------

  app.get(
    "/payments/gateways",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (_req, res) => {
      const gateways = await store.listActivePaymentGateways();
      return res.status(200).json(gateways);
    })
  );

  app.post(
    "/payments/orders",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const amount = Number(req.body?.amount);
      const gatewayId = String(req.body?.gatewayId ?? "").trim();
      const note = String(req.body?.note ?? "Wallet Top-Up").trim();

      if (!Number.isFinite(amount) || amount < 50 || amount > 500000) {
        return res.status(400).json({ message: "Payment amount must be between ₹50 and ₹5,00,000." });
      }

      const gateways = await store.listActivePaymentGateways();
      if (gateways.length === 0) {
        return res
          .status(409)
          .json({ message: "No UPI merchant account is connected yet. Please contact support." });
      }
      const selected = gatewayId
        ? gateways.find((g) => g.id === gatewayId) ?? null
        : gateways[0];
      if (!selected) {
        return res.status(404).json({ message: "Selected payment gateway is not available." });
      }
      // Pay0 sends the member to its own payment page, so it needs no UPI ID.
      if (!selected.upiId && selected.provider !== "PAY0") {
        return res
          .status(409)
          .json({ message: `${selected.label} has no merchant UPI ID saved. Contact support.` });
      }

      const gatewayRow = await store.getPaymentGatewayConfig(selected.id);
      if (!gatewayRow) {
        return res.status(404).json({ message: "Payment gateway configuration is missing." });
      }
      const member = await store.findUserById(req.memberSession.user_id);
      const orderRef = generateId("UPO");

      const callbackBase = String(config.publicBaseUrl ?? "").replace(/\/+$/, "");
      const providerName = String(gatewayRow.provider ?? "UPI_STATIC").toUpperCase();
      const callbackUrl = callbackBase
        ? `${callbackBase}/payments/webhook/${providerName === "PAY0" ? "pay0" : "paytm"}`
        : "";

      let providerOrder;
      try {
        providerOrder = await createProviderOrder(gatewayRow, {
          amount,
          orderRef,
          note,
          user: member,
          callbackUrl
        });
      } catch (err) {
        if (err?.statusCode) {
          return res.status(err.statusCode).json({ message: err.message });
        }
        throw err;
      }

      const order = await store.createPaymentOrder({
        id: orderRef,
        userId: req.memberSession.user_id,
        gateway: gatewayRow,
        amount,
        note,
        providerOrderId: providerOrder.providerOrderId,
        checkoutUrl: providerOrder.checkoutUrl
      });

      return res.status(201).json({
        order: { ...order, upiIntent: providerOrder.upiIntent || order.upiIntent },
        gateway: {
          id: selected.id,
          label: selected.label,
          provider: selected.provider,
          merchantName: selected.merchantName,
          upiId: selected.upiId
        }
      });
    })
  );

  /**
   * Paytm server-to-server callback. Paytm posts the result here after the
   * member pays, even when the app is closed.
   */
  app.post(
    "/payments/webhook/paytm",
    asyncHandler(async (req, res) => {
      const callbackBody = req.body?.body ?? {};
      const signature = String(req.body?.head?.signature ?? "");
      const mid = String(callbackBody.mid ?? "");
      const orderId = String(callbackBody.orderId ?? "");
      const resultStatus = String(callbackBody.resultInfo?.resultStatus ?? "");

      if (!mid || !orderId) {
        return res.status(200).json({ success: false, message: "Missing Paytm order fields." });
      }
      const gateway = await store.findPaymentGatewayByKeyId(mid);
      if (!gateway) {
        return res.status(200).json({ success: false, message: "Unknown merchant." });
      }
      const merchantKey = decryptSecret(gateway.key_secret);
      if (!verifyPaytmChecksum(JSON.stringify(callbackBody), merchantKey, signature)) {
        return res.status(400).json({ success: false, message: "Invalid Paytm checksum." });
      }

      const found = await store.getPaymentOrderForWebhook(orderId);
      if (!found) {
        return res.status(200).json({ success: true, message: "Order not tracked." });
      }

      if (resultStatus === "TXN_SUCCESS") {
        const paidAmount = Number(
          callbackBody.txnAmount ?? callbackBody.transactionAmount ?? 0
        );
        if (paidAmount > 0 && Math.abs(paidAmount - Number(found.order.amount)) > 0.01) {
          return res.status(200).json({ success: true, mismatch: true });
        }
        const credited = await store.markPaymentOrderPaid(orderId, {
          providerPaymentId: String(callbackBody.txnId ?? ""),
          adminNote: "Paytm webhook confirmed"
        });
        return res.status(200).json({
          success: true,
          credited: !credited.notFound && !credited.conflict
        });
      }

      if (resultStatus === "TXN_FAILURE") {
        await store.markPaymentOrderFailed(orderId, "Paytm reported a failed payment.");
      }
      return res.status(200).json({ success: true });
    })
  );

  /**
   * Pay0 (pay0.shop) webhook. Pay0 posts form fields and an
   * HMAC-SHA256(order_id, secret) hash. The wallet is credited only when the
   * hash and the amount match (their docs, "Webhook Hash Verification").
   */
  app.post(
    "/payments/webhook/pay0",
    asyncHandler(async (req, res) => {
      const body = req.body ?? {};
      const orderId = String(body.order_id ?? body.orderId ?? body["order-id"] ?? "").trim();
      const status = String(body.status ?? "").trim().toUpperCase();
      const hash = String(body.hash ?? "").trim();
      const utr = String(body.utr ?? "").trim();

      if (!orderId || !hash) {
        return res.status(200).type("text/plain").send("OK");
      }
      const found = await store.getPaymentOrderForWebhook(orderId);
      if (!found || !found.gateway) {
        return res.status(200).type("text/plain").send("OK");
      }
      const secret =
        decryptSecret(found.gateway.webhook_secret) || decryptSecret(found.gateway.key_secret);
      if (!verifyPay0WebhookHash({ orderId, secret, hash })) {
        return res.status(403).type("text/plain").send("Invalid signature.");
      }

      if (status === "SUCCESS") {
        const paidAmount = Number(body.amount ?? 0);
        if (paidAmount > 0 && Math.abs(paidAmount - Number(found.order.amount)) > 0.01) {
          return res.status(200).type("text/plain").send("Amount mismatch.");
        }
        const credited = await store.markPaymentOrderPaid(orderId, {
          providerPaymentId: utr,
          adminNote: "Pay0 webhook confirmed"
        });
        return res.status(200).type("text/plain").send("OK");
      }

      if (status === "FAILED" || status === "FAILURE") {
        await store.markPaymentOrderFailed(orderId, "Pay0 reported a failed payment.");
      }
      return res.status(200).type("text/plain").send("OK");
    })
  );

  app.get(
    "/payments/orders/:id",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const order = await store.getPaymentOrder(req.params.id, req.memberSession.user_id);
      if (!order) return res.status(404).json({ message: "Payment order not found." });
      const member = await store.findUserById(req.memberSession.user_id);
      return res.status(200).json({
        order,
        walletBalance: Number(member?.wallet_balance ?? 0)
      });
    })
  );

  app.post(
    "/payments/orders/:id/sync",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const bundle = await store.getPaymentOrderWithGateway(req.params.id, req.memberSession.user_id);
      if (!bundle) return res.status(404).json({ message: "Payment order not found." });

      if (bundle.order.status === "PAID") {
        const member = await store.findUserById(req.memberSession.user_id);
        return res.status(200).json({
          order: bundle.order,
          walletBalance: Number(member?.wallet_balance ?? 0),
          credited: true
        });
      }

      const providerStatus = await fetchProviderOrderStatus(
        bundle.gateway ?? { provider: bundle.order.provider },
        bundle.order.providerOrderId
      );

      if (providerStatus === "PAID") {
        const result = await store.markPaymentOrderPaid(bundle.order.id, {});
        if (result.notFound) return res.status(404).json({ message: "Payment order not found." });
        if (result.conflict) return res.status(409).json({ message: result.conflict });
        return res.status(200).json({
          order: result.order,
          walletBalance: result.walletBalance,
          credited: true
        });
      }

      if (providerStatus === "FAILED") {
        const failed = await store.markPaymentOrderFailed(bundle.order.id, "Provider reported a failed payment.");
        return res.status(200).json({
          order: failed ?? bundle.order,
          walletBalance: null,
          credited: false
        });
      }

      const member = await store.findUserById(req.memberSession.user_id);
      return res.status(200).json({
        order: bundle.order,
        walletBalance: Number(member?.wallet_balance ?? 0),
        credited: false,
        message:
          bundle.order.provider === "UPI_STATIC"
            ? "Payment is waiting for admin confirmation."
            : "Payment is not confirmed by the merchant account yet."
      });
    })
  );

  app.get(
    "/withdrawals",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const withdrawals = await store.listUserWithdrawals(req.memberSession.user_id);
      return res.status(200).json(withdrawals);
    })
  );

  app.post(
    "/withdrawals",
    asyncHandler(requireMemberAuth),
    idempotentRoute(store, "withdrawals", asyncHandler(async (req, res) => {
      const amount = Number(req.body?.amount);
      const method = String(req.body?.method ?? "UPI").trim().toUpperCase();
      const destination = String(req.body?.destination ?? "").trim();

      // App spec 8.2: one withdrawal in review at a time.
      const hasPendingWithdrawal =
        typeof store.hasPendingWithdrawal === "function"
          ? await store.hasPendingWithdrawal(req.memberSession.user_id)
          : false;
      const guard = memberWithdrawGuard({ amount, hasPendingWithdrawal });
      if (guard) return res.status(guard.status).json({ message: guard.message });
      if (!destination || destination.length < 3) {
        return res.status(400).json({ message: "Valid UPI or Bank payout destination is required." });
      }

      try {
        const result = await store.createMemberWithdrawal(req.memberSession.user_id, {
          amount,
          method,
          destination
        });
        await notifyAfterCommit("withdraw_processing", {
          userId: req.memberSession.user_id,
          payload: {
            amount,
            hours: 24,
            ref_id: result?.withdrawal?.id ?? ""
          }
        });
        return res.status(201).json(result);
      } catch (err) {
        if (err?.statusCode) {
          return res.status(err.statusCode).json({ message: err.message });
        }
        throw err;
      }
    }))
  );

  app.get(
    "/passbook",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const entries = await store.listUserPassbook(req.memberSession.user_id);
      return res.status(200).json(entries);
    })
  );

  app.get(
    "/referrals/stats",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const stats = await store.getUserReferralStats(req.memberSession.user_id);
      return res.status(200).json(stats);
    })
  );

  app.get(
    "/markets",
    asyncHandler(async (req, res) => {
      const markets = await store.getMarkets();
      return sendWithEtag(req, res, markets, "public, no-cache");
    })
  );

  // Website content saved from the admin console. The public site reads this
  // so every heading, rate, winner and legal text is admin controlled.
  app.get(
    "/site-config",
    asyncHandler(async (req, res) => {
      let saved = {};
      try {
        if (store.pool) {
          const { rows } = await store.pool.query(
            `SELECT data FROM app_settings WHERE section = 'website' LIMIT 1`
          );
          const raw = rows[0]?.data;
          if (raw && typeof raw === "object") saved = raw;
          else if (typeof raw === "string") saved = JSON.parse(raw);
        }
      } catch (err) {
        console.error("[site-config] read failed:", err?.message ?? err);
      }
      return sendWithEtag(
        req,
        res,
        { ...WEBSITE_CONFIG_DEFAULTS, ...saved },
        "public, no-cache"
      );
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

  /* --------------------------------------------------------------- inbox */

  // Spec 7.1: GET /notifications?page=1&limit=20. A call without `page` still
  // returns the plain list, so an old app build keeps working.
  app.get(
    "/notifications",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const userId = req.memberSession.user_id;
      if (req.query.page === undefined && req.query.limit === undefined) {
        const items = await store.getNotificationsForUser(userId, { page: 1, limit: 100 });
        return res.status(200).json(items);
      }
      const page = Math.max(Number(req.query.page) || 1, 1);
      const limit = Math.min(Math.max(Number(req.query.limit) || 20, 1), 100);
      const [items, unread] = await Promise.all([
        store.getNotificationsForUser(userId, { page, limit }),
        store.getUnreadNotificationCount(userId)
      ]);
      return res.status(200).json({
        items,
        page,
        limit,
        unread_count: unread,
        has_more: items.length === limit
      });
    })
  );

  app.get(
    "/notifications/unread-count",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const count = await store.getUnreadNotificationCount(req.memberSession.user_id);
      return res.status(200).json({ unread_count: count });
    })
  );

  app.post(
    "/notifications/read",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const userId = req.memberSession.user_id;
      const ids = Array.isArray(req.body?.ids) ? req.body.ids : [];
      if (req.body?.all === true) {
        const count = await store.markAllNotificationsRead(userId);
        return res.status(200).json({ message: "All notifications marked as read.", updated: count });
      }
      if (ids.length === 0) {
        return res.status(400).json({ message: "Send notification ids or all: true." });
      }
      const updated = await store.markNotificationsRead(userId, ids);
      return res.status(200).json({ message: "Notifications marked as read.", updated });
    })
  );

  app.delete(
    "/notifications/:id",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const ok = await store.deleteNotificationForUser(req.memberSession.user_id, req.params.id);
      if (!ok) return res.status(404).json({ message: "Notification not found." });
      return res.status(200).json({ message: "Notification deleted." });
    })
  );

  app.delete(
    "/notifications",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const count = await store.deleteAllNotificationsForUser(req.memberSession.user_id);
      return res.status(200).json({ message: "All notifications deleted.", deleted: count });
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

  /* ------------------------------------------------------- device tokens */

  const savePushToken = asyncHandler(async (req, res) => {
    const token = String(req.body?.token ?? "").trim();
    const platform = String(req.body?.platform ?? "android").trim().toLowerCase();
    const appVersion = String(req.body?.app_version ?? req.body?.appVersion ?? "").trim();
    const topics = Array.isArray(req.body?.topics) ? req.body.topics.map((t) => String(t)) : [];
    if (!token) {
      return res.status(400).json({ message: "FCM registration token is required." });
    }
    if (!["android", "ios", "web"].includes(platform)) {
      return res.status(400).json({ message: "Platform must be android, ios or web." });
    }
    await store.upsertFcmToken({
      userId: req.memberSession.user_id,
      token,
      platform,
      topics,
      appVersion
    });
    return res.status(200).json({ message: "FCM device token synced." });
  });

  // Spec 7.1 path. The old path stays as an alias for the released app.
  app.post("/user/push-token", asyncHandler(requireMemberAuth), savePushToken);
  app.post("/notifications/fcm-token", asyncHandler(requireMemberAuth), savePushToken);

  /* ------------------------------------------------------------- settings */

  app.get(
    "/user/notification-prefs",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const prefs = await store.getNotificationPrefs(req.memberSession.user_id);
      return res.status(200).json(prefs);
    })
  );

  app.put(
    "/user/notification-prefs",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      // Money and security notifications cannot be switched off (spec 4.5).
      if (req.body?.money_updates === false) {
        return res.status(400).json({ message: "Payment updates are always on. You cannot switch them off." });
      }
      const prefs = await store.saveNotificationPrefs(req.memberSession.user_id, {
        game_results: req.body?.game_results,
        offers: req.body?.offers,
        sound: req.body?.sound,
        quiet_hours: req.body?.quiet_hours
      });
      return res.status(200).json(prefs);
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
  // 5b. SUPPORT CHAT (member side): one thread per problem, admin replies live
  // =========================================================================
  app.get(
    "/support/chat/threads",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const threads = await store.getUserSupportChatThreads(req.memberSession.user_id);
      return res.status(200).json(threads);
    })
  );

  app.post(
    "/support/chat/threads",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const category = String(req.body?.category ?? "").trim().toUpperCase();
      const reason = String(req.body?.reason ?? "").trim().slice(0, 120);
      const message = String(req.body?.message ?? "").trim();
      if (!VALID_SUPPORT_CATEGORIES.has(category)) {
        return res.status(400).json({ message: "Choose the problem type first." });
      }
      if (!reason) {
        return res.status(400).json({ message: "Choose the reason for your problem." });
      }
      if (message.length < 5) {
        return res.status(400).json({ message: "Write at least 5 characters about the problem." });
      }
      const thread = await store.createSupportChatThread({
        userId: req.memberSession.user_id,
        category,
        reason,
        message
      });
      return res.status(201).json(thread);
    })
  );

  app.get(
    "/support/chat/threads/:id",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const thread = await store.getSupportChatThreadForUser(req.params.id, req.memberSession.user_id);
      if (!thread) {
        return res.status(404).json({ message: "Chat not found." });
      }
      return res.status(200).json(thread);
    })
  );

  app.post(
    "/support/chat/threads/:id/messages",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const body = String(req.body?.body ?? "").trim().slice(0, 4000);
      const parsed = parseSupportChatAttachment(req.body?.attachment);
      if (parsed.error) {
        return res.status(400).json({ message: parsed.error });
      }
      if (!body && !parsed.attachment) {
        return res.status(400).json({ message: "Write a message or attach a file." });
      }
      const thread = await store.getSupportChatThreadForUser(req.params.id, req.memberSession.user_id);
      if (!thread) {
        return res.status(404).json({ message: "Chat not found." });
      }
      if (thread.status === "RESOLVED") {
        return res.status(400).json({ message: "This chat is closed. Start a new chat." });
      }
      const updated = await store.addSupportChatMessage({
        threadId: req.params.id,
        sender: "USER",
        senderName: "",
        body,
        attachment: parsed.attachment
      });
      return res.status(201).json(updated);
    })
  );

  app.post(
    "/support/chat/threads/:id/close",
    asyncHandler(requireMemberAuth),
    asyncHandler(async (req, res) => {
      const thread = await store.getSupportChatThreadForUser(req.params.id, req.memberSession.user_id);
      if (!thread) {
        return res.status(404).json({ message: "Chat not found." });
      }
      const updated = await store.closeSupportChatThread(req.params.id);
      return res.status(200).json(updated);
    })
  );

  // Attachment ids are random, so a plain link (the app image loader) can read it.
  app.get(
    "/support/attachments/:id",
    asyncHandler(async (req, res) => {
      const file = await store.getSupportChatAttachment(req.params.id);
      if (!file) {
        return res.status(404).json({ message: "Attachment not found." });
      }
      res.setHeader("Content-Type", file.mime || "application/octet-stream");
      res.setHeader("Cache-Control", "private, max-age=86400");
      return res.status(200).send(Buffer.from(file.data, "base64"));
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
    "/admin/summary",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const summary = await store.adminGetSummary();
      return res.status(200).json(summary);
    })
  );

  app.get(
    "/admin/config",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const appConfig = await store.getAppConfig();
      return res.status(200).json(appConfig);
    })
  );

  app.put(
    "/admin/config",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const body = req.body ?? {};
      if (body.minBid !== undefined && (!Number.isFinite(Number(body.minBid)) || Number(body.minBid) < 1)) {
        return res.status(400).json({ message: "Minimum bid must be at least ₹1." });
      }
      const nextMin = body.minBid !== undefined ? Number(body.minBid) : undefined;
      const nextMax = body.maxBid !== undefined ? Number(body.maxBid) : undefined;
      if (nextMax !== undefined && (!Number.isFinite(nextMax) || nextMax < (nextMin ?? 1))) {
        return res.status(400).json({ message: "Maximum bid must be greater than or equal to minimum bid." });
      }
      if (
        body.referralBonusAmount !== undefined &&
        (!Number.isFinite(Number(body.referralBonusAmount)) || Number(body.referralBonusAmount) < 0)
      ) {
        return res.status(400).json({ message: "Referral bonus cannot be negative." });
      }
      const updated = await store.adminUpdateAppConfig(body, req.admin.full_name);
      return res.status(200).json(updated);
    })
  );

  app.get(
    "/admin/users",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const search = String(req.query?.search ?? "").trim();
      const status = String(req.query?.status ?? "").trim();
      const users =
        typeof store.adminListUsersDetailed === "function"
          ? await store.adminListUsersDetailed(search, status)
          : await store.adminListUsers();
      return res.status(200).json(users);
    })
  );

  app.patch(
    "/admin/users/:id/status",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const nextStatus = String(req.body?.status ?? "").trim();
      const reason = String(req.body?.reason ?? "").trim();
      if (!VALID_USER_STATUSES.has(nextStatus)) {
        return res.status(400).json({ message: "Status must be 'Active', 'Suspended', or 'Blocked'." });
      }
      const updated = await store.adminUpdateUserStatus(
        req.params.id,
        nextStatus,
        req.admin.full_name,
        reason
      );
      if (!updated) {
        return res.status(404).json({ message: "Member not found." });
      }
      return res.status(200).json(updated);
    })
  );

  app.post(
    "/admin/users/:id/wallet-adjust",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const direction = String(req.body?.direction ?? "").trim().toUpperCase();
      const amount = Number(req.body?.amount);
      const reason = String(req.body?.reason ?? "").trim();

      if (direction !== "CREDIT" && direction !== "DEBIT") {
        return res.status(400).json({ message: "Direction must be 'CREDIT' or 'DEBIT'." });
      }
      if (!Number.isFinite(amount) || amount <= 0 || amount > 1_000_000) {
        return res.status(400).json({ message: "Adjustment amount must be between ₹1 and ₹10,00,000." });
      }
      if (reason.length < 3) {
        return res.status(400).json({ message: "Provide a clear reason/note for manual wallet adjustment." });
      }

      const result = await store.adminAdjustUserWallet(
        req.params.id,
        { direction, amount, reason },
        req.admin.full_name
      );
      if (result.notFound) {
        return res.status(404).json({ message: "Member not found." });
      }
      if (result.invalid) {
        return res.status(400).json({ message: result.invalid });
      }
      return res.status(200).json(result);
    })
  );

  app.get(
    "/admin/markets",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const markets = await store.getMarkets();
      return res.status(200).json(markets);
    })
  );

  app.post(
    "/admin/markets",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const marketName = String(req.body?.marketName ?? "").trim();
      const openTime = String(req.body?.openTime ?? "").trim();
      const closeTime = String(req.body?.closeTime ?? "").trim();
      const statusMode = String(req.body?.statusMode ?? "RUNNING_NOW").trim().toUpperCase();
      const playEnabled = req.body?.playEnabled !== undefined ? Boolean(req.body.playEnabled) : true;
      const isOpen = req.body?.isOpen !== undefined ? Boolean(req.body.isOpen) : true;
      const sortOrder = req.body?.sortOrder !== undefined ? Number(req.body.sortOrder) : 99;
      const marketType = String(req.body?.marketType ?? "regular").trim().toLowerCase();
      const gameStatus = String(req.body?.gameStatus ?? (isOpen ? "OPEN" : "CLOSE")).trim().toUpperCase();
      const saturdayOpen = req.body?.saturdayOpen !== undefined ? Boolean(req.body.saturdayOpen) : true;
      const sundayOpen = req.body?.sundayOpen !== undefined ? Boolean(req.body.sundayOpen) : true;
      const openResult = String(req.body?.openResult ?? "---").trim();
      const closeResult = String(req.body?.closeResult ?? "---").trim();

      if (marketName.length < 2 || !openTime || !closeTime) {
        return res.status(400).json({ message: "Enter market name, open time, and close time." });
      }
      if (!VALID_MARKET_STATUS_MODES.has(statusMode)) {
        return res.status(400).json({ message: "Invalid market statusMode." });
      }

      try {
        const created = await store.adminCreateMarket(
          {
            marketName,
            openTime,
            closeTime,
            statusMode,
            playEnabled,
            isOpen,
            sortOrder,
            marketType,
            gameStatus,
            saturdayOpen,
            sundayOpen,
            openResult,
            closeResult
          },
          req.admin.full_name
        );
        return res.status(201).json(created);
      } catch (err) {
        if (err?.code === "23505" || err?.statusCode === 409) {
          return res.status(409).json({ message: "A market with that name already exists." });
        }
        throw err;
      }
    })
  );

  app.patch(
    "/admin/markets/reorder",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const orderedIds = Array.isArray(req.body?.orderedIds)
        ? req.body.orderedIds.map((id) => String(id).trim()).filter(Boolean)
        : [];
      if (orderedIds.length === 0) {
        return res.status(400).json({ message: "Provide orderedIds array." });
      }
      const markets = await store.adminReorderMarkets(orderedIds, req.admin.full_name);
      return res.status(200).json(markets);
    })
  );

  app.patch(
    "/admin/markets/:id",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const body = req.body ?? {};
      const patch = {};
      if (body.marketName !== undefined) patch.marketName = String(body.marketName).trim();
      if (body.openTime !== undefined) patch.openTime = String(body.openTime).trim();
      if (body.closeTime !== undefined) patch.closeTime = String(body.closeTime).trim();
      if (body.resultDisplay !== undefined) patch.resultDisplay = String(body.resultDisplay).trim();
      if (typeof body.isOpen === "boolean") patch.isOpen = body.isOpen;
      if (body.statusMode !== undefined) {
        const mode = String(body.statusMode).trim().toUpperCase();
        if (!VALID_MARKET_STATUS_MODES.has(mode)) {
          return res.status(400).json({ message: "Invalid market statusMode." });
        }
        patch.statusMode = mode;
      }
      if (typeof body.playEnabled === "boolean") patch.playEnabled = body.playEnabled;
      if (body.sortOrder !== undefined && Number.isFinite(Number(body.sortOrder))) {
        patch.sortOrder = Number(body.sortOrder);
      }
      if (typeof body.syncToChart === "boolean") patch.syncToChart = body.syncToChart;
      if (body.marketType !== undefined) patch.marketType = String(body.marketType).trim().toLowerCase();
      if (body.gameStatus !== undefined) patch.gameStatus = String(body.gameStatus).trim().toUpperCase();
      if (typeof body.saturdayOpen === "boolean") patch.saturdayOpen = body.saturdayOpen;
      if (typeof body.sundayOpen === "boolean") patch.sundayOpen = body.sundayOpen;
      if (body.openResult !== undefined) patch.openResult = String(body.openResult).trim();
      if (body.closeResult !== undefined) patch.closeResult = String(body.closeResult).trim();

      if (Object.keys(patch).length === 0) {
        return res.status(400).json({
          message: "Provide at least one market field to update."
        });
      }
      const updated = await store.adminUpdateMarket(req.params.id, patch, req.admin.full_name);
      if (!updated) {
        return res.status(404).json({ message: "Market not found." });
      }
      let pushResult = null;
      if (updated.resultChanged) {
        try {
          pushResult = await resolvedFcmService.sendToAllUsers({
            title: `ROYAL CLUB PRO • ${updated.marketName} RESULT`,
            body: `${updated.declaredAt ? `Declared ${updated.declaredAt} • ` : ""}${updated.resultDisplay}`.trim(),
            data: {
              type: "result",
              market: updated.marketName,
              result: updated.resultDisplay,
              navigate_to: "dashboard",
              // Deterministic: the same market result is sent only once.
              event_id: `result_${updated.id}_AUTO_${new Date().toISOString().slice(0, 10)}`
            },
            // Data-only so the app draws its own styled result card.
            dataOnly: true
          });
        } catch (err) {
          pushResult = { ok: false, sent: 0, failed: 0, error: err?.message || String(err) };
        }
      }
      const { resultChanged, ...marketPayload } = updated;
      return res.status(200).json({ ...marketPayload, push: pushResult });
    })
  );

  app.put(
    "/admin/markets/:id/charts",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const rows = Array.isArray(req.body?.rows) ? req.body.rows : null;
      if (!rows || rows.length === 0) {
        return res.status(400).json({ message: "Provide one or more chart rows." });
      }
      const updated = await store.adminUpdateMarketCharts(req.params.id, rows, req.admin.full_name);
      if (!updated) {
        return res.status(404).json({ message: "Market not found." });
      }
      return res.status(200).json(updated);
    })
  );

  app.get(
    "/admin/bids",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const bids = await store.adminListBids({
        market: String(req.query?.market ?? "").trim(),
        date: String(req.query?.date ?? "").trim(),
        user: String(req.query?.user ?? "").trim(),
        status: String(req.query?.status ?? "").trim()
      });
      return res.status(200).json(bids);
    })
  );

  app.patch(
    "/admin/bids/:id/settle",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const outcome = String(req.body?.outcome ?? "").trim().toUpperCase();
      const payoutAmount = req.body?.payoutAmount;
      if (outcome !== "WON" && outcome !== "LOST" && outcome !== "REFUNDED") {
        return res.status(400).json({ message: "Outcome must be WON, LOST, or REFUNDED." });
      }
      if (payoutAmount !== undefined && payoutAmount !== null && (!Number.isFinite(Number(payoutAmount)) || Number(payoutAmount) < 0)) {
        return res.status(400).json({ message: "Invalid payoutAmount." });
      }
      const result = await store.adminSettleBid(
        req.params.id,
        { outcome, payoutAmount },
        req.admin.full_name
      );
      if (result.notFound) return res.status(404).json({ message: "Bid not found." });
      if (result.conflict) return res.status(409).json({ message: result.conflict });
      return res.status(200).json(result.bid);
    })
  );

  app.post(
    "/admin/markets/:id/settle-bids",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const openPanna = String(req.body?.openPanna ?? "").trim();
      const jodi = String(req.body?.jodi ?? "").trim();
      const closePanna = String(req.body?.closePanna ?? "").trim();
      const session = String(req.body?.session ?? "ALL").trim().toUpperCase();
      if (!jodi && !openPanna && !closePanna) {
        return res.status(400).json({ message: "Provide Open Panna, Jodi, or Close Panna for settlement." });
      }
      const summary = await store.adminBulkSettleMarketBids(
        req.params.id,
        { openPanna, jodi, closePanna, session },
        req.admin.full_name
      );
      if (!summary) {
        return res.status(404).json({ message: "Market not found." });
      }
      return res.status(200).json(summary);
    })
  );

  // ---------------------------------------------------------------------
  // UPI Payment Gateway (admin side: connect any merchant account)
  // ---------------------------------------------------------------------

  function isValidUpiId(value) {
    return /^[A-Za-z0-9._-]{2,256}@[A-Za-z]{2,64}$/.test(String(value ?? "").trim());
  }

  app.get(
    "/admin/payment-gateways",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const gateways = await store.listPaymentGateways();
      return res.status(200).json(gateways);
    })
  );

  app.post(
    "/admin/payment-gateways",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const label = String(req.body?.label ?? "").trim();
      const provider = String(req.body?.provider ?? "UPI_STATIC").trim().toUpperCase();
      const merchantName = String(req.body?.merchantName ?? "").trim();
      const upiId = String(req.body?.upiId ?? "").trim();
      const keyId = String(req.body?.keyId ?? "").trim();
      const keySecret = String(req.body?.keySecret ?? "").trim();

      if (label.length < 2 || label.length > 80) {
        return res.status(400).json({ message: "Gateway name must be 2 to 80 characters." });
      }
      if (!PAYMENT_PROVIDERS.has(provider)) {
        return res.status(400).json({ message: "Choose a supported payment provider." });
      }
      // Pay0 uses its own payment page, so a merchant UPI ID is optional there.
      if (provider !== "PAY0" && !isValidUpiId(upiId)) {
        return res.status(400).json({ message: "Enter a valid merchant UPI ID, for example name@bank." });
      }
      if (provider !== "UPI_STATIC" && provider !== "PAY0" && (!keyId || !keySecret)) {
        return res
          .status(400)
          .json({ message: "Key ID and key secret are required for this provider." });
      }
      if (provider === "PAY0" && !keyId) {
        return res.status(400).json({ message: "Pay0 API key (Key ID) is required." });
      }

      // Prevent duplicate gateway names.
      const existingGateways = await store.listPaymentGateways();
      if (existingGateways.some((g) => String(g.label ?? "").trim().toLowerCase() === label.toLowerCase())) {
        return res.status(409).json({ message: "A payment gateway with this name already exists." });
      }

      const created = await store.createPaymentGateway(
        {
          label,
          provider,
          merchantName,
          upiId,
          keyId,
          keySecret,
          webhookSecret: String(req.body?.webhookSecret ?? "").trim(),
          isActive: req.body?.isActive === undefined ? true : Boolean(req.body.isActive),
          sortOrder: Number(req.body?.sortOrder ?? 0)
        },
        req.admin.full_name
      );
      return res.status(201).json(created);
    })
  );

  app.patch(
    "/admin/payment-gateways/:id",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const provider = req.body?.provider;
      if (provider !== undefined && !PAYMENT_PROVIDERS.has(String(provider).trim().toUpperCase())) {
        return res.status(400).json({ message: "Choose a supported payment provider." });
      }
      const upiId = req.body?.upiId;
      if (upiId !== undefined && upiId !== "" && !isValidUpiId(upiId)) {
        return res.status(400).json({ message: "Enter a valid merchant UPI ID, for example name@bank." });
      }
      const result = await store.updatePaymentGateway(req.params.id, req.body ?? {}, req.admin.full_name);
      if (result.notFound) return res.status(404).json({ message: "Payment gateway not found." });
      return res.status(200).json(result.gateway);
    })
  );

  app.delete(
    "/admin/payment-gateways/:id",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const result = await store.deletePaymentGateway(req.params.id, req.admin.full_name);
      if (result.notFound) return res.status(404).json({ message: "Payment gateway not found." });
      return res.status(200).json({ success: true });
    })
  );

  app.get(
    "/admin/payment-orders",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const items = await store.listPaymentOrders({
        status: String(req.query?.status ?? "").trim()
      });
      return res.status(200).json(items);
    })
  );

  app.get(
    "/admin/deposits",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const items = await store.adminListDeposits({
        status: String(req.query?.status ?? "").trim(),
        search: String(req.query?.search ?? "").trim()
      });
      return res.status(200).json(items);
    })
  );

  app.patch(
    "/admin/deposits/:id/review",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const action = String(req.body?.action ?? "").trim().toUpperCase();
      const adminNote = String(req.body?.adminNote ?? "").trim();
      const utr = String(req.body?.utr ?? "").trim();
      if (action !== "APPROVE" && action !== "REJECT") {
        return res.status(400).json({ message: "Action must be APPROVE or REJECT." });
      }
      const result = await store.adminReviewDeposit(
        req.params.id,
        { action, adminNote, utr },
        req.admin.full_name
      );
      if (result.notFound) return res.status(404).json({ message: "Deposit request not found." });
      if (result.invalid) return res.status(400).json({ message: result.invalid });
      if (result.conflict) return res.status(409).json({ message: result.conflict });
      const deposit = result.deposit;
      await notifyAfterCommit(
        action === "APPROVE" ? "deposit_approved" : "deposit_rejected",
        {
          userId: deposit.userId,
          payload: {
            amount: deposit.amount,
            utr_last4: utr || deposit.utr || deposit.referenceCode || "",
            balance: deposit.walletBalance ?? deposit.balanceAfter ?? 0,
            reason: adminNote,
            ref_id: deposit.id
          }
        }
      );
      return res.status(200).json(deposit);
    })
  );

  app.get(
    "/admin/withdrawals",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const items = await store.adminListWithdrawals({
        status: String(req.query?.status ?? "").trim(),
        search: String(req.query?.search ?? "").trim()
      });
      return res.status(200).json(items);
    })
  );

  app.patch(
    "/admin/withdrawals/:id/review",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const action = String(req.body?.action ?? "").trim().toUpperCase();
      const adminNote = String(req.body?.adminNote ?? "").trim();
      const txnRef = String(req.body?.txnRef ?? "").trim();
      if (action !== "APPROVE" && action !== "REJECT") {
        return res.status(400).json({ message: "Action must be APPROVE or REJECT." });
      }
      const result = await store.adminReviewWithdrawal(
        req.params.id,
        { action, adminNote, txnRef },
        req.admin.full_name
      );
      if (result.notFound) return res.status(404).json({ message: "Withdrawal request not found." });
      if (result.invalid) return res.status(400).json({ message: result.invalid });
      if (result.conflict) return res.status(409).json({ message: result.conflict });
      const withdrawal = result.withdrawal;
      await notifyAfterCommit(
        action === "APPROVE" ? "withdraw_approved" : "withdraw_rejected",
        {
          userId: withdrawal.userId,
          payload: {
            amount: withdrawal.amount,
            txn_ref: txnRef || withdrawal.txnRef || withdrawal.txn_ref || withdrawal.id,
            reason: adminNote,
            ref_id: withdrawal.id
          }
        }
      );
      return res.status(200).json(withdrawal);
    })
  );

  app.get(
    "/admin/passbook",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const items = await store.adminListPassbook({
        type: String(req.query?.type ?? "").trim(),
        search: String(req.query?.search ?? "").trim()
      });
      return res.status(200).json(items);
    })
  );

  app.get(
    "/admin/referrals",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const overview = await store.adminGetReferralsOverview();
      return res.status(200).json(overview);
    })
  );

  app.get(
    "/admin/support/tickets",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const tickets = await store.adminListSupportTickets();
      return res.status(200).json(tickets);
    })
  );

  app.patch(
    "/admin/support/tickets/:id",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const rawStatus = req.body?.status !== undefined ? String(req.body.status).trim().toUpperCase() : undefined;
      const adminReply = req.body?.adminReply !== undefined ? String(req.body.adminReply).trim() : undefined;
      if (rawStatus !== undefined && !VALID_TICKET_STATUSES.has(rawStatus)) {
        return res.status(400).json({ message: "Ticket status must be OPEN, IN_PROGRESS, or RESOLVED." });
      }
      if (rawStatus === undefined && adminReply === undefined) {
        return res.status(400).json({ message: "Provide status or adminReply to update." });
      }
      const updated = await store.adminUpdateSupportTicket(
        req.params.id,
        { status: rawStatus, adminReply },
        req.admin.full_name
      );
      if (!updated) {
        return res.status(404).json({ message: "Support ticket not found." });
      }
      return res.status(200).json(updated);
    })
  );

  app.get(
    "/admin/support/chats",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const threads = await store.adminListSupportChatThreads();
      return res.status(200).json(threads);
    })
  );

  app.get(
    "/admin/support/chats/:id",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (req, res) => {
      const thread = await store.adminGetSupportChatThread(req.params.id);
      if (!thread) {
        return res.status(404).json({ message: "Chat not found." });
      }
      return res.status(200).json(thread);
    })
  );

  app.post(
    "/admin/support/chats/:id/messages",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const thread = await store.adminGetSupportChatThread(req.params.id);
      if (!thread) {
        return res.status(404).json({ message: "Chat not found." });
      }
      const body = String(req.body?.body ?? "").trim().slice(0, 4000);
      const parsed = parseSupportChatAttachment(req.body?.attachment);
      if (parsed.error) {
        return res.status(400).json({ message: parsed.error });
      }
      if (!body && !parsed.attachment) {
        return res.status(400).json({ message: "Write a message or attach a file." });
      }
      const updated = await store.addSupportChatMessage({
        threadId: req.params.id,
        sender: "ADMIN",
        senderName: req.admin.full_name ?? "Support Team",
        body,
        attachment: parsed.attachment
      });
      return res.status(201).json(updated);
    })
  );

  app.post(
    "/admin/support/chats/:id/close",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const updated = await store.closeSupportChatThread(req.params.id);
      if (!updated) {
        return res.status(404).json({ message: "Chat not found." });
      }
      return res.status(200).json(updated);
    })
  );

  app.get(
    "/admin/announcements",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      const items = await store.getAnnouncements();
      return res.status(200).json(items);
    })
  );

  app.post(
    "/admin/announcements",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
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
      let pushResult = null;
      try {
        pushResult = await resolvedFcmService.sendToAllUsers({
          title,
          body: summary,
          data: {
            type: "announcement",
            announcementId: created.id,
            event_id: `announcement_${created.id}`
          }
        });
      } catch (err) {
        pushResult = { ok: false, sent: 0, failed: 0, error: err?.message || String(err) };
      }
      return res.status(201).json({ ...created, push: pushResult });
    })
  );

  app.patch(
    "/admin/announcements/:id",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const patch = {};
      if (typeof req.body?.isPinned === "boolean") patch.isPinned = req.body.isPinned;
      if (req.body?.title !== undefined) patch.title = String(req.body.title).trim();
      if (req.body?.summary !== undefined) patch.summary = String(req.body.summary).trim();
      if (req.body?.badge !== undefined) patch.badge = String(req.body.badge).trim();
      if (Object.keys(patch).length === 0) {
        return res.status(400).json({ message: "Provide announcement fields to update." });
      }
      const updated = await store.adminUpdateAnnouncement(
        req.params.id,
        patch,
        req.admin.full_name
      );
      if (!updated) {
        return res.status(404).json({ message: "Announcement not found." });
      }
      return res.status(200).json(updated);
    })
  );

  app.delete(
    "/admin/announcements/:id",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      const deleted = await store.adminDeleteAnnouncement(req.params.id, req.admin.full_name);
      if (!deleted) {
        return res.status(404).json({ message: "Announcement not found." });
      }
      return res.status(200).json({ message: "Announcement removed." });
    })
  );

  app.post(
    "/admin/notifications/broadcast",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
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
      if (SENSITIVE_PII_BROADCAST_REGEX.test(`${title} ${body}`)) {
        return res.status(400).json({
          message: "Broadcast cannot contain sensitive personal or credential data (OTP, PIN, password, A/C, ID numbers)."
        });
      }
      await store.adminBroadcastNotification(
        { title, body, category },
        req.admin.full_name
      );
      let pushResult = null;
      try {
        pushResult = await resolvedFcmService.sendToAllUsers({
          title,
          body,
          data: {
            type: "notification",
            category,
            event_id: `broadcast_${category}_${`${title} ${body}`
              .toLowerCase()
              .replace(/[^a-z0-9]+/g, "_")
              .slice(0, 80)}`
          }
        });
      } catch (err) {
        pushResult = { ok: false, sent: 0, failed: 0, error: err?.message || String(err) };
      }
      return res.status(201).json({
        message: "Notification broadcast published to all members.",
        push: pushResult
      });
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

  // =========================================================================
  // 7. ADMIN CONSOLE v2 MODULES (dashboard, sliders, gifts, app data, game
  //    types, transactions, notifications, sub admins, result engine)
  // =========================================================================
  registerAdminPanelRoutes(app, {
    store,
    requireAdminAuth,
    requireAdminRole,
    asyncHandler,
    fcmService: resolvedFcmService
  });

  // Notification Spec v1.0: campaigns, per-user messages, failed push retry
  // and the template editor.
  registerNotificationAdminRoutes(app, {
    store,
    requireAdminAuth,
    requireAdminRole,
    asyncHandler,
    notificationService
  });

  // AgentMail console: the support inbox, its sent mail and the replies that
  // arrived through the signed webhook.
  app.get(
    "/admin/agent-mail",
    asyncHandler(requireAdminAuth),
    asyncHandler(async (_req, res) => {
      return res.status(200).json({
        ...(await agentMailService.status()),
        messages: agentMailService.recentMessages()
      });
    })
  );

  app.post(
    "/admin/agent-mail/send",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      try {
        const result = await agentMailService.sendMessage({
          to: req.body?.to,
          subject: req.body?.subject,
          text: req.body?.text,
          html: req.body?.html
        });
        return res.status(200).json(result);
      } catch (err) {
        return res.status(err?.statusCode ?? 502).json({ message: err?.message ?? "Email could not be sent." });
      }
    })
  );

  app.post(
    "/admin/agent-mail/reply",
    asyncHandler(requireAdminAuth),
    requireAdminRole,
    asyncHandler(async (req, res) => {
      try {
        const result = await agentMailService.replyToMessage({
          inboxId: req.body?.inboxId,
          messageId: req.body?.messageId,
          text: req.body?.text,
          html: req.body?.html
        });
        return res.status(200).json(result);
      } catch (err) {
        return res.status(err?.statusCode ?? 502).json({ message: err?.message ?? "Reply could not be sent." });
      }
    })
  );

  // ---------------------------------------------------------------------
  // 8. WEB ADMIN CONSOLE (static page served by this same server)
  // Friendly URLs from the module list (/login, /markets/results, ...) redirect
  // to the matching hash route of the console.
  const CONSOLE_ROUTE_ALIASES = {
    login: "dashboard",
    dashboard: "dashboard",
    "change-password": "change-password",
    "slider-images": "slider-images",
    gifts: "gifts",
    profits: "profits",
    users: "users",
    "withdraw-details": "withdraw-details",
    "app-data/gateway": "app-data/gateway",
    "app-data/static-data": "app-data/static",
    "app-data/support": "app-data/support",
    "app-data/common": "app-data/common",
    "app-data/bonus": "app-data/bonus",
    website: "website",
    "markets/markets": "markets/markets",
    "markets/charts": "markets/charts",
    "markets/records": "markets/records",
    "markets/results": "markets/results",
    "markets/predictor": "markets/predictor",
    "markets/win-history": "markets/win-history",
    "markets/digit-bid-load": "markets/digit-bid-load",
    "starline/markets": "starline/markets",
    "starline/records": "starline/records",
    "starline/results": "starline/results",
    "starline/predictor": "starline/predictor",
    "starline/win-history": "starline/win-history",
    "game-types": "game-types",
    transactions: "transactions",
    "sub-admins": "sub-admins",
    "deposit-history": "deposit-history",
    "withdraw-history": "withdraw-history",
    passbook: "passbook",
    referrals: "referrals",
    "payment-orders": "payment-orders",
    "payment-gateways": "payment-gateways",
    announcements: "announcements",
    "support-tickets": "support-tickets",
    "audit-logs": "audit-logs",
    "markets/settle-bids": "markets/settle-bids"
  };
  Object.entries(CONSOLE_ROUTE_ALIASES).forEach(([publicPath, hashRoute]) => {
    app.get("/" + publicPath, (_req, res) => {
      res.redirect(302, "/admin-web/#/" + hashRoute);
    });
  });
  // ---------------------------------------------------------------------
  const adminWebDir = path.join(
    path.dirname(fileURLToPath(import.meta.url)),
    "..",
    "..",
    "public",
    "admin"
  );
  const CONSOLE_VERSION = "2.7.2";
  app.use(
    "/admin-web",
    express.static(adminWebDir, {
      index: "index.html",
      maxAge: 0,
      setHeaders: (res) => {
        // Always revalidate the console files so a new deploy is visible at once.
        res.setHeader("Cache-Control", "no-cache, must-revalidate");
      }
    })
  );
  app.get("/admin-web", (_req, res) => res.redirect(301, "/admin-web/"));
  app.get("/admin-web/version", (_req, res) =>
    res.status(200).json({ consoleVersion: CONSOLE_VERSION })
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
