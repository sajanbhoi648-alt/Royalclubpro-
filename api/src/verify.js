import { db, newId, now } from "./db.js";
import { HttpError } from "./http.js";

/**
 * Account holder verification for withdrawal payout details.
 * BILAPI is called only from the server; the API key stays in BILAPI_API_KEY.
 * A successful result is stored so the same account or UPI ID is never
 * checked (and paid for) twice.
 *
 * Endpoints and shapes from the official BILAPI service docs (bilapi.com/service):
 * - UPI:  POST /v1/upi-verification-basic
 *         { vpa } -> { status_code, success, message, data: { vpa, payee_name, is_valid } }
 * - Bank: POST /v1/bank-verification-penny-drop
 *         { account_number, ifsc } -> { status_code, success, message,
 *           data: { account_number, ifsc, account_holder_name, name_match, account_status, bank_name } }
 * Both use the X-Bilapi-Api-Key header. Errors look like { error: true, message }.
 */

const BILAPI_BASE = "https://api.bilapi.com";
const bilapiKey = () => String(process.env.BILAPI_API_KEY || "").trim();

export const verificationConfigured = () => Boolean(bilapiKey());

const UPI_HANDLE_BANKS = {
  okhdfcbank: "HDFC Bank",
  hdfcbank: "HDFC Bank",
  hdfcbanklite: "HDFC Bank",
  okicici: "ICICI Bank",
  icici: "ICICI Bank",
  oksbi: "State Bank of India",
  sbi: "State Bank of India",
  sbipay: "State Bank of India",
  okaxis: "Axis Bank",
  axisbank: "Axis Bank",
  ybl: "PhonePe (Yes Bank)",
  ibl: "PhonePe (IDFC First Bank)",
  axl: "PhonePe (Axis Bank)",
  paytm: "Paytm Payments Bank",
  apl: "Amazon Pay (Axis Bank)",
  kmbl: "Kotak Mahindra Bank",
  kotak: "Kotak Mahindra Bank",
  idfcbank: "IDFC First Bank",
  idfcfirstbank: "IDFC First Bank",
  barodampay: "Bank of Baroda",
  pnb: "Punjab National Bank",
  cnrb: "Canara Bank",
  indus: "IndusInd Bank",
  airtel: "Airtel Payments Bank",
  airtelpaymentsbank: "Airtel Payments Bank",
  fbl: "Federal Bank",
  federal: "Federal Bank",
  unionbank: "Union Bank of India",
};

/** Names the bank or UPI app behind the part of a UPI ID after @. */
export function upiBankName(upiId) {
  const text = String(upiId || "").trim();
  const at = text.indexOf("@");
  if (at <= 0 || at >= text.length - 3) return "";
  return UPI_HANDLE_BANKS[text.slice(at + 1).toLowerCase()] || "";
}

/** True only when BILAPI says the call itself worked. */
function envelopeOk(json) {
  if (!json || typeof json !== "object" || json.error === true) return false;
  if (json.success === true) return true;
  return json.success === undefined && Number(json.status_code) === 200;
}

// Messages that mean our side (wallet, key, limits) has a problem, not the member's input.
const SERVICE_PROBLEM = /wallet|balance|credit|insufficient|unauthori[sz]ed|api[\s_-]?key|rate limit|quota|limit exceeded|disabled|blocked/i;

async function bilapiPost(path, body) {
  let res;
  try {
    res = await fetch(`${BILAPI_BASE}${path}`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Bilapi-Api-Key": bilapiKey() },
      body: JSON.stringify(body),
      signal: AbortSignal.timeout(20000),
    });
  } catch {
    throw new HttpError(502, "Verification service is not responding. Try again.");
  }
  let json = {};
  try {
    json = await res.json();
  } catch {
    json = {};
  }
  const message = String(json?.message || "");
  if (res.status === 401 || res.status === 403) {
    throw new HttpError(502, "Verification service did not accept the API key.");
  }
  if (res.status === 402 || res.status === 429 || res.status >= 500) {
    throw new HttpError(502, message || "Verification service is not responding. Try again.");
  }
  if (envelopeOk(json)) return { ok: true, data: json.data || {} };
  // A failed lookup for bad input is a normal "not verified" answer. A wallet,
  // key or limit problem is an outage of our side, so the app stays silent.
  if (res.ok && SERVICE_PROBLEM.test(message)) {
    throw new HttpError(502, message || "Verification service is not available.");
  }
  if (!res.ok && res.status !== 400 && res.status !== 404 && res.status !== 422) {
    throw new HttpError(502, message || "Verification service is not responding. Try again.");
  }
  return { ok: false, data: {} };
}

function saved(userId, kind, value, ifsc) {
  return db
    .prepare(
      "SELECT * FROM account_verifications WHERE user_id = ? AND kind = ? AND value = ? AND ifsc = ? ORDER BY verified_at DESC LIMIT 1",
    )
    .get(userId, kind, value, ifsc);
}

function remember(userId, kind, value, ifsc, holderName, bankName) {
  db.prepare("DELETE FROM account_verifications WHERE user_id = ? AND kind = ? AND value = ? AND ifsc = ?").run(
    userId,
    kind,
    value,
    ifsc,
  );
  db.prepare(
    "INSERT INTO account_verifications (id, user_id, kind, value, ifsc, holder_name, bank_name, verified_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
  ).run(newId(), userId, kind, value, ifsc, holderName, bankName, now());
}

/**
 * Returns the bank registered holder name for a UPI ID.
 * Result: { verified, valid, holderName, bank }.
 */
export async function verifyUpiHolder(userId, upiId) {
  const value = String(upiId || "").trim().toLowerCase();
  const bank = upiBankName(value);
  if (!verificationConfigured()) throw new HttpError(503, "UPI verification is not set up yet.");
  const prior = saved(userId, "upi", value, "");
  if (prior) {
    return { verified: true, valid: true, holderName: prior.holder_name, bank: prior.bank_name || bank };
  }
  const reply = await bilapiPost("/v1/upi-verification-basic", { vpa: value });
  if (!reply.ok) return { verified: false, valid: false, holderName: "", bank };
  const data = reply.data || {};
  const holderName = String(data.payee_name ?? "").trim();
  const validFlag = data.is_valid === true || data.is_valid === "true" || data.is_valid === 1;
  if (!validFlag || !holderName) return { verified: false, valid: false, holderName: "", bank };
  remember(userId, "upi", value, "", holderName, bank);
  return { verified: true, valid: true, holderName, bank };
}

/**
 * Returns the bank registered holder name for an account number + IFSC.
 * Uses penny drop: the bank credits Rs 1 to the account and returns the name.
 * Result: { verified, valid, holderName, bankName }.
 */
export async function verifyBankHolder(userId, accountNumber, ifsc) {
  const account = String(accountNumber || "").trim();
  const code = String(ifsc || "").trim().toUpperCase();
  if (!verificationConfigured()) throw new HttpError(503, "Bank account verification is not set up yet.");
  const prior = saved(userId, "bank", account, code);
  if (prior) {
    return { verified: true, valid: true, holderName: prior.holder_name, bankName: prior.bank_name || "" };
  }
  const reply = await bilapiPost("/v1/bank-verification-penny-drop", {
    account_number: account,
    ifsc: code,
  });
  if (!reply.ok) return { verified: false, valid: false, holderName: "", bankName: "" };
  const data = reply.data || {};
  const holderName = String(data.account_holder_name ?? "").trim();
  const bankName = String(data.bank_name ?? "").trim();
  const accountStatus = String(data.account_status ?? "").trim().toUpperCase();
  const validStatus = ["", "VALID", "SUCCESS", "ACTIVE", "VERIFIED"].includes(accountStatus);
  if (!holderName || !validStatus) return { verified: false, valid: false, holderName: "", bankName };
  remember(userId, "bank", account, code, holderName, bankName);
  return { verified: true, valid: true, holderName, bankName };
}

/** Stored verification for the given account or UPI ID, or null. */
export function savedVerification(userId, kind, value, ifsc = "") {
  return saved(userId, kind, String(value || "").trim().toLowerCase(), String(ifsc || "").trim().toUpperCase()) || null;
}
