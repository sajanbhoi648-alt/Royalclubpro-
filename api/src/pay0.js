// Pay0 (pay0.shop) payment gateway client for wallet top-ups.
// Keys come from the hosting environment, never from the app.

// The Pro panel (pro.pay0.shop) answers on api.pay0.shop/apiv1.
// The Basic panel answers on pay0.shop/api. Pro keys only work on the first one.
const PRO_BASE = "https://api.pay0.shop/apiv1";
const BASIC_BASE = "https://pay0.shop/api";
const BASE = (process.env.PAY0_BASE_URL || PRO_BASE).replace(/\/+$/, "");
const bases = () => (BASE === PRO_BASE ? [PRO_BASE, BASIC_BASE] : [BASE, PRO_BASE, BASIC_BASE]);

// Keys pasted from a phone often carry spaces, line breaks, quotes or hidden characters.
const clean = (value) => String(value || "").replace(/[\s"']/g, "");
const apiKey = () => String(process.env.PAY0_API_KEY || "").replace(/[^A-Za-z0-9]/g, "");
export const pay0KeyLength = () => apiKey().length;
export const pay0Enabled = () => apiKey().length > 0;
export const pay0Secret = () => clean(process.env.PAY0_SECRET_KEY);

async function postForm(path, fields) {
  const body = new URLSearchParams();
  for (const [key, value] of Object.entries(fields)) {
    if (value !== undefined && value !== null && value !== "") body.set(key, String(value));
  }
  let res = null;
  let text = "";
  for (const base of bases()) {
    res = await fetch(`${base}${path}`, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: body.toString(),
      signal: AbortSignal.timeout(8000),
    });
    text = await res.text();
    // A 404 means this base URL is wrong. Try the next one.
    if (res.status !== 404) break;
  }
  let data;
  try {
    data = JSON.parse(text);
  } catch {
    throw new Error(
      `The payment gateway answered with an error (HTTP ${res.status}). Check the gateway API address and keys.`,
    );
  }
  return data ?? {};
}

/** Creates a PayIN order. Returns the hosted payment page URL. */
export async function createPay0Order({ orderId, amountRupees, mobile, name }) {
  const data = await postForm("/create-order", {
    customer_mobile: mobile,
    customer_name: name,
    user_token: apiKey(),
    amount: amountRupees,
    order_id: orderId,
    redirect_url: `${String(process.env.PUBLIC_API_URL || "https://api.royalclubpro.com/api").replace(/\/+$/, "")}/payments/return`,
    remark1: "Royal Club Pro wallet top-up",
  });
  const result = data?.result ?? {};
  const paymentUrl = String(result.payment_url ?? data?.payment_url ?? "").trim();
  if (data?.status !== true || !paymentUrl) {
    throw new Error(String(data?.message || "The payment gateway refused to create the order."));
  }
  return { paymentUrl, providerOrderId: String(result.orderid ?? orderId) };
}

/**
 * Sends a real 1 rupee order to see if the saved key works.
 * Returns the gateway answer so the admin can see the true reason.
 */
export async function probePay0Key(token = apiKey()) {
  const data = await postForm("/create-order", {
    customer_mobile: "9999999999",
    customer_name: "Key Test",
    user_token: token,
    amount: 1,
    order_id: `keytest${Date.now()}`,
    redirect_url: "https://api.royalclubpro.com/api/payments/return",
    remark1: "key test",
  });
  const result = data?.result ?? {};
  return {
    status: data?.status === true,
    message: String(data?.message || ""),
    keyLength: token.length,
    paymentHost: (() => {
      try {
        return new URL(String(result.payment_url ?? "")).host;
      } catch {
        return "";
      }
    })(),
  };
}

/** Reads the live state of a PayIN order: SUCCESS or PENDING. */
export async function checkPay0Order(orderId) {
  const data = await postForm("/check-order-status", {
    user_token: apiKey(),
    order_id: orderId,
  });
  if (data?.status !== true) {
    throw new Error(String(data?.message || "The payment gateway could not read this order."));
  }
  const result = data?.result ?? {};
  return {
    state: String(result.txnStatus ?? "").toUpperCase(),
    utr: String(result.utr ?? ""),
    amount: String(result.amount ?? ""),
  };
}
