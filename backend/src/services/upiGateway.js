import crypto from "node:crypto";

/**
 * UPI payment gateway adapters.
 *
 * Supported providers:
 *  - UPI_STATIC : any merchant UPI ID (VPA). The app opens a UPI deep link.
 *                 Payment is confirmed by the admin (existing deposit review).
 *  - RAZORPAY   : merchant connects a Razorpay key id + key secret. Orders are
 *                 created on Razorpay and status is read back from their API.
 *  - CASHFREE   : merchant connects a Cashfree app id + secret key.
 *  - PAYTM      : merchant connects a Paytm MID + merchant key (Paytm PG).
 *
 * Every provider still needs the merchant UPI ID, because the app pays with a
 * standard UPI deep link (upi://pay) so no payment SDK is required.
 */

export const PAYMENT_PROVIDERS = new Set(["UPI_STATIC", "RAZORPAY", "CASHFREE", "PAYTM", "PAY0"]);

/**
 * Pay0 (pay0.shop) uses a simple form API.
 *  - key_id      = API key ("user_token" in their docs)
 *  - key_secret  = Secret key (the webhook HMAC key)
 * Docs: create-order, check-order-status, and a POST webhook with an
 * HMAC-SHA256(order_id, secret) hash field.
 */
export function pay0BaseUrl() {
  return String(process.env.PAY0_API_BASE || "https://api.pay0.shop/api/v1").replace(/\/+$/, "");
}

/** The webhook hash from the Pay0 docs: HMAC-SHA256(order_id, secret). */
export function pay0WebhookHash(orderId, secret) {
  return crypto
    .createHmac("sha256", String(secret ?? ""))
    .update(String(orderId ?? ""))
    .digest("hex");
}

/** Constant-time check of the webhook hash. */
export function verifyPay0WebhookHash({ orderId, secret, hash }) {
  if (!orderId || !secret || !hash) return false;
  const expected = Buffer.from(pay0WebhookHash(orderId, secret), "hex");
  let given;
  try {
    given = Buffer.from(String(hash).trim(), "hex");
  } catch {
    return false;
  }
  if (given.length === 0 || given.length !== expected.length) return false;
  return crypto.timingSafeEqual(given, expected);
}

async function pay0Post(path, form) {
  const t = withTimeout();
  try {
    const res = await fetch(`${pay0BaseUrl()}${path}`, {
      method: "POST",
      signal: t.signal,
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams(form).toString()
    });
    const body = await res.json().catch(() => ({}));
    return { res, body };
  } finally {
    t.done();
  }
}

const FALLBACK_KEY_MATERIAL = "royal-club-pro-upi-gateway-v1";
let warnedFallbackKey = false;

function encryptionKey() {
  if (!process.env.PAYMENT_ENCRYPTION_KEY && !warnedFallbackKey) {
    warnedFallbackKey = true;
    console.warn("[security] PAYMENT_ENCRYPTION_KEY is not set. Using a weak fallback key. Set a strong secret in production.");
  }
  const raw = process.env.PAYMENT_ENCRYPTION_KEY || FALLBACK_KEY_MATERIAL;
  return crypto.createHash("sha256").update(String(raw)).digest();
}

export function encryptSecret(plain) {
  const text = String(plain ?? "");
  if (!text) return "";
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv("aes-256-gcm", encryptionKey(), iv);
  const enc = Buffer.concat([cipher.update(text, "utf8"), cipher.final()]);
  const tag = cipher.getAuthTag();
  return `v1.${iv.toString("base64url")}.${tag.toString("base64url")}.${enc.toString("base64url")}`;
}

export function decryptSecret(stored) {
  const value = String(stored ?? "");
  if (!value) return "";
  if (!value.startsWith("v1.")) return value; // legacy plain text
  const parts = value.split(".");
  if (parts.length !== 4) return "";
  try {
    const iv = Buffer.from(parts[1], "base64url");
    const tag = Buffer.from(parts[2], "base64url");
    const data = Buffer.from(parts[3], "base64url");
    const decipher = crypto.createDecipheriv("aes-256-gcm", encryptionKey(), iv);
    decipher.setAuthTag(tag);
    return Buffer.concat([decipher.update(data), decipher.final()]).toString("utf8");
  } catch {
    return "";
  }
}

export function buildUpiIntent({ upiId, merchantName, amount, orderRef, note = "" }) {
  const pa = String(upiId ?? "").trim();
  if (!pa) return "";
  const params = new URLSearchParams();
  params.set("pa", pa);
  params.set("pn", String(merchantName ?? "Royal Club Pro").trim() || "Royal Club Pro");
  params.set("am", Number(amount ?? 0).toFixed(2));
  params.set("cu", "INR");
  params.set("tn", String(note || orderRef || "Wallet Top-Up").slice(0, 48));
  params.set("tr", String(orderRef ?? ""));
  return `upi://pay?${params.toString()}`;
}


// ---------------------------------------------------------------------------
// Paytm PG helpers (checksum = SHA256 hash + salt, AES-128-CBC with merchant key)
// ---------------------------------------------------------------------------

const PAYTM_IV = "@@@@&&&&####$$$$";

function paytmBaseUrl() {
  return process.env.PAYTM_ENV === "stage"
    ? "https://securegw-stage.paytm.in"
    : "https://securegw.paytm.in";
}

function paytmChecksum(bodyString, merchantKey) {
  const key = String(merchantKey ?? "");
  if (Buffer.byteLength(key, "utf8") !== 16) {
    const err = new Error("Paytm merchant key must be exactly 16 characters.");
    err.statusCode = 400;
    throw err;
  }
  const salt = crypto.randomBytes(8).toString("base64url").replace(/[^A-Za-z0-9]/g, "").slice(0, 4) || "ab12";
  const hashString =
    crypto.createHash("sha256").update(`${bodyString}|${salt}`).digest("hex") + salt;
  const cipher = crypto.createCipheriv(
    "AES-128-CBC",
    Buffer.from(key, "utf8"),
    Buffer.from(PAYTM_IV, "utf8")
  );
  return Buffer.concat([cipher.update(hashString, "utf8"), cipher.final()]).toString("base64");
}

export function verifyPaytmChecksum(bodyString, merchantKey, checksum) {
  try {
    const key = String(merchantKey ?? "");
    if (Buffer.byteLength(key, "utf8") !== 16) return false;
    let raw = String(checksum ?? "").replace(/\\+$/g, "");
    if (raw.includes("%")) raw = decodeURIComponent(raw);
    const decipher = crypto.createDecipheriv(
      "AES-128-CBC",
      Buffer.from(key, "utf8"),
      Buffer.from(PAYTM_IV, "utf8")
    );
    const decrypted = Buffer.concat([
      decipher.update(Buffer.from(raw, "base64")),
      decipher.final()
    ]).toString("utf8");
    const salt = decrypted.slice(-4);
    const expected =
      crypto.createHash("sha256").update(`${bodyString}|${salt}`).digest("hex") + salt;
    return decrypted === expected;
  } catch {
    return false;
  }
}

function paytmSignedRequest(endpoint, bodyObject, merchantKey, extraHeaders = {}) {
  const bodyString = JSON.stringify(bodyObject);
  const signature = paytmChecksum(bodyString, merchantKey);
  return fetch(`${paytmBaseUrl()}${endpoint}`, {
    method: "POST",
    headers: { "Content-Type": "application/json", ...extraHeaders },
    body: `{"body":${bodyString},"head":{"signature":"${signature}"}}`
  });
}

function withTimeout(ms = 12_000) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), ms);
  return { signal: controller.signal, done: () => clearTimeout(timer) };
}

/**
 * Creates a provider side order. Returns { providerOrderId, upiIntent, checkoutUrl }.
 * Throws an Error with statusCode 502 when the provider call fails.
 */
export async function createProviderOrder(gateway, { amount, orderRef, note, user, callbackUrl = "" }) {
  const provider = String(gateway.provider ?? "UPI_STATIC").toUpperCase();
  const keyId = String(gateway.key_id ?? "").trim();
  const keySecret = decryptSecret(gateway.key_secret);
  const upiIntent = buildUpiIntent({
    upiId: gateway.upi_id,
    merchantName: gateway.merchant_name,
    amount,
    orderRef,
    note
  });

  if (provider === "UPI_STATIC") {
    return { providerOrderId: "", upiIntent, checkoutUrl: "" };
  }

  if (provider === "PAY0") {
    if (!keyId) {
      const err = new Error("Pay0 API key is not configured for this gateway.");
      err.statusCode = 400;
      throw err;
    }
    const digits = String(user?.phone_digits ?? user?.phone ?? "").replace(/\D/g, "");
    const mobile = digits.length > 10 ? digits.slice(-10) : digits || "9999999999";
    try {
      const { res, body } = await pay0Post("/create-order", {
        customer_mobile: mobile,
        customer_name: String(user?.full_name ?? "Royal Club Member").slice(0, 60),
        user_token: keyId,
        amount: Number(amount).toFixed(2),
        "order-id": String(orderRef),
        redirect_url:
          String(process.env.PAY0_REDIRECT_URL || callbackUrl || "").trim() ||
          `${process.env.PUBLIC_BASE_URL || ""}/payments/return`,
        remark1: String(note || "Wallet Top-Up").slice(0, 60),
        remark2: String(user?.member_id ?? "").slice(0, 60)
      });
      if (!res.ok || !body?.status) {
        const err = new Error(
          body?.message || `Pay0 order failed (HTTP ${res.status}).`
        );
        err.statusCode = 502;
        throw err;
      }
      const providerOrderId = String(
        body?.result?.orderId ?? body?.result?.order_id ?? orderRef
      );
      const paymentUrl = String(
        body?.result?.payment_url ?? body?.result?.paymentUrl ?? ""
      );
      return { providerOrderId, upiIntent, checkoutUrl: paymentUrl };
    } catch (err) {
      if (err?.name === "AbortError") {
        const timeoutErr = new Error("Pay0 did not answer in time. Try again.");
        timeoutErr.statusCode = 504;
        throw timeoutErr;
      }
      throw err;
    }
  }

  if (provider === "RAZORPAY") {
    if (!keyId || !keySecret) {
      const err = new Error("Razorpay merchant keys are not configured for this gateway.");
      err.statusCode = 400;
      throw err;
    }
    const t = withTimeout();
    try {
      const res = await fetch("https://api.razorpay.com/v1/orders", {
        method: "POST",
        signal: t.signal,
        headers: {
          "Content-Type": "application/json",
          Authorization: `Basic ${Buffer.from(`${keyId}:${keySecret}`).toString("base64")}`
        },
        body: JSON.stringify({
          amount: Math.round(Number(amount) * 100),
          currency: "INR",
          receipt: orderRef,
          notes: { orderRef, member: user?.member_id ?? "" }
        })
      });
      const body = await res.json().catch(() => ({}));
      if (!res.ok) {
        const err = new Error(body?.error?.description || `Razorpay order failed (HTTP ${res.status}).`);
        err.statusCode = 502;
        throw err;
      }
      return { providerOrderId: String(body.id ?? ""), upiIntent, checkoutUrl: "" };
    } finally {
      t.done();
    }
  }


  if (provider === "PAYTM") {
    const mid = String(gateway.key_id ?? "");
    if (!mid || !keySecret) {
      const err = new Error("Paytm MID and merchant key are not configured for this gateway.");
      err.statusCode = 400;
      throw err;
    }
    const t = withTimeout();
    try {
      const orderId = String(orderRef);
      const res = await paytmSignedRequest(
        `/theia/api/v1/initiateTransaction?mid=${encodeURIComponent(mid)}&orderId=${encodeURIComponent(orderId)}`,
        {
          requestType: "Payment",
          mid,
          websiteName: process.env.PAYTM_WEBSITE_NAME || "DEFAULT",
          orderId,
          txnAmount: { value: Number(amount).toFixed(2), currency: "INR" },
          userInfo: {
            custId: String(user?.member_id ?? user?.id ?? "member").slice(0, 50)
          },
          ...(callbackUrl ? { callbackUrl } : {})
        },
        keySecret,
        { "x-mid": mid }
      );
      const body = await res.json().catch(() => ({}));
      const status = String(body?.body?.resultInfo?.resultStatus ?? "");
      const txnToken = String(body?.body?.txnToken ?? "");
      if (!res.ok || !txnToken || (status && status !== "S")) {
        const message =
          body?.body?.resultInfo?.resultMsg || `Paytm order failed (HTTP ${res.status}).`;
        const err = new Error(message);
        err.statusCode = 502;
        throw err;
      }
      const deepLink =
        body?.body?.deepLink ||
        body?.body?.upiDeepLink ||
        `paytmmp://pay?mid=${encodeURIComponent(mid)}&orderId=${encodeURIComponent(orderId)}&txnToken=${encodeURIComponent(txnToken)}`;
      return {
        providerOrderId: orderId,
        upiIntent: upiIntent || deepLink,
        checkoutUrl: `${paytmBaseUrl()}/theia/api/v1/showPaymentPage?mid=${encodeURIComponent(
          mid
        )}&orderId=${encodeURIComponent(orderId)}&txnToken=${encodeURIComponent(txnToken)}`
      };
    } finally {
      t.done();
    }
  }

  if (provider === "CASHFREE") {
    if (!keyId || !keySecret) {
      const err = new Error("Cashfree merchant keys are not configured for this gateway.");
      err.statusCode = 400;
      throw err;
    }
    const t = withTimeout();
    try {
      const res = await fetch("https://api.cashfree.com/pg/orders", {
        method: "POST",
        signal: t.signal,
        headers: {
          "Content-Type": "application/json",
          "x-client-id": keyId,
          "x-client-secret": keySecret,
          "x-api-version": "2023-08-01"
        },
        body: JSON.stringify({
          order_id: orderRef,
          order_amount: Number(Number(amount).toFixed(2)),
          order_currency: "INR",
          customer_details: {
            customer_id: String(user?.member_id ?? user?.id ?? "member").slice(0, 40),
            customer_phone: String(user?.phone_digits ?? user?.phone ?? "9999999999").replace(/\D/g, "").slice(-10) || "9999999999",
            customer_name: String(user?.full_name ?? "Royal Club Member").slice(0, 60)
          },
          order_note: String(note || "Wallet Top-Up").slice(0, 100)
        })
      });
      const body = await res.json().catch(() => ({}));
      if (!res.ok) {
        const err = new Error(body?.message || `Cashfree order failed (HTTP ${res.status}).`);
        err.statusCode = 502;
        throw err;
      }
      return {
        providerOrderId: String(body.order_id ?? orderRef),
        upiIntent,
        checkoutUrl: String(body.payments?.url ?? "")
      };
    } finally {
      t.done();
    }
  }

  const err = new Error("Unsupported payment provider.");
  err.statusCode = 400;
  throw err;
}

/**
 * Reads the provider order status. Returns "PAID", "PENDING" or "FAILED".
 */
export async function fetchProviderOrderStatus(gateway, providerOrderId) {
  const provider = String(gateway.provider ?? "UPI_STATIC").toUpperCase();
  if (provider === "UPI_STATIC" || !providerOrderId) return "PENDING";

  const keyId = String(gateway.key_id ?? "");
  const keySecret = decryptSecret(gateway.key_secret);
  if (provider === "PAY0") {
    if (!keyId) return "PENDING";
    try {
      const { res, body } = await pay0Post("/check-order-status", {
        user_token: keyId,
        "order-id": String(providerOrderId)
      });
      if (!res.ok || !body?.status) return "PENDING";
      const status = String(body?.result?.txnStatus ?? "").toUpperCase();
      if (status === "SUCCESS") return "PAID";
      if (status === "FAILED" || status === "FAILURE") return "FAILED";
      return "PENDING";
    } catch {
      return "PENDING";
    }
  }
  if (!keyId || !keySecret) return "PENDING";

  const t = withTimeout();
  try {
    if (provider === "RAZORPAY") {
      const res = await fetch(`https://api.razorpay.com/v1/orders/${encodeURIComponent(providerOrderId)}`, {
        signal: t.signal,
        headers: {
          Authorization: `Basic ${Buffer.from(`${keyId}:${keySecret}`).toString("base64")}`
        }
      });
      if (!res.ok) return "PENDING";
      const body = await res.json().catch(() => ({}));
      const status = String(body.status ?? "").toLowerCase();
      if (status === "paid") return "PAID";
      if (status === "attempted") return "PENDING";
      return "PENDING";
    }


    if (provider === "PAYTM") {
      const mid = String(gateway.key_id ?? "");
      const res = await paytmSignedRequest(
        "/v3/order/status",
        { mid, orderId: providerOrderId },
        keySecret,
        { "x-mid": mid }
      );
      if (!res.ok) return "PENDING";
      const body = await res.json().catch(() => ({}));
      const status = String(body?.body?.resultInfo?.resultStatus ?? "").toUpperCase();
      if (status === "TXN_SUCCESS") return "PAID";
      if (status === "TXN_FAILURE") return "FAILED";
      return "PENDING";
    }

    if (provider === "CASHFREE") {
      const res = await fetch(`https://api.cashfree.com/pg/orders/${encodeURIComponent(providerOrderId)}`, {
        signal: t.signal,
        headers: {
          "x-client-id": keyId,
          "x-client-secret": keySecret,
          "x-api-version": "2023-08-01"
        }
      });
      if (!res.ok) return "PENDING";
      const body = await res.json().catch(() => ({}));
      const status = String(body.order_status ?? "").toUpperCase();
      if (status === "PAID") return "PAID";
      if (status === "EXPIRED" || status === "TERMINATED") return "FAILED";
      return "PENDING";
    }
  } catch {
    return "PENDING";
  } finally {
    t.done();
  }
  return "PENDING";
}
