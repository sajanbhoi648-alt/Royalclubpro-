import { db } from "./db.js";
import { savedVerification, upiBankName } from "./verify.js";

const dayString = () => new Date().toISOString().slice(0, 10);

const CHART_MONTHS = [
  "Jan", "Feb", "Mar", "Apr", "May", "Jun",
  "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
];

/** Published results of one market, newest last, as ["Dec 15", "123-45-678"] rows. */
export function chartRowsFor(marketId) {
  const rows = db
    .prepare(
      `SELECT date, line FROM results
       WHERE market_id = ? AND cancelled = 0
         AND (open_panna IS NOT NULL OR close_panna IS NOT NULL)
         AND line <> '***-**-***'
       ORDER BY date DESC LIMIT 126`,
    )
    .all(marketId);
  return rows.reverse().map((row) => {
    const [, month, day] = String(row.date).split("-");
    const label = `${CHART_MONTHS[Number(month) - 1] || ""} ${day}`.trim();
    return [label, row.line];
  });
}

export function marketJson(row, date = dayString()) {
  if (!row) return null;
  const result =
    db
      .prepare("SELECT * FROM results WHERE market_id = ? AND date = ?")
      .get(row.id, date) || {};
  return {
    _id: row.id,
    id: row.id,
    slug: row.slug,
    name: row.name,
    openTime: row.open_time,
    closeTime: row.close_time,
    openBidLastTime: row.open_bid_last_time,
    closeBidLastTime: row.close_bid_last_time,
    cutoffMinutes: row.cutoff_minutes,
    active: Boolean(row.active),
    saturdayOpen: Boolean(row.saturday_open),
    sundayOpen: Boolean(row.sunday_open),
    jodiChartUrl: row.jodi_chart_url || "",
    pannaChartUrl: row.panna_chart_url || "",
    rateCard: JSON.parse(row.rate_card),
    limits: { minPaise: row.min_paise, maxPaise: row.max_paise },
    // Today's declared result, so the app can show the line on the market card.
    resultDate: result.date || date,
    resultDisplay: result.cancelled ? "Cancelled" : result.line || "",
    openPanna: result.open_panna || "",
    closePanna: result.close_panna || "",
    resultCancelled: Boolean(result.cancelled),
    declaredAt: result.close_declared_at || result.open_declared_at || "",
    // Every declared result of this market, so the app chart shows it.
    chartRows: chartRowsFor(row.id),
    statusMode: result.cancelled
      ? "CLOSED_FOR_TODAY"
      : result.close_panna
        ? "RESULT_DECLARED"
        : row.active
          ? "RUNNING_NOW"
          : "PAUSED",
    playEnabled: Boolean(row.active),
  };
}

export function resultJson(row) {
  if (!row) return null;
  return {
    _id: row.id,
    marketId: row.market_id,
    marketName: row.market_name,
    date: row.date,
    openPanna: row.open_panna || "",
    closePanna: row.close_panna || "",
    line: row.line,
    cancelled: Boolean(row.cancelled),
    openDeclaredAt: row.open_declared_at,
    closeDeclaredAt: row.close_declared_at,
    createdAt: row.created_at,
  };
}

export function bannerJson(row) {
  let translations = {};
  try {
    const parsed = row.translations ? JSON.parse(row.translations) : {};
    if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) translations = parsed;
  } catch {
    translations = {};
  }
  return {
    _id: row.id,
    title: row.title,
    translations,
    imageData: row.image_data || "",
    linkUrl: row.link_url || "",
    platform: row.platform,
    active: Boolean(row.active),
    sortOrder: row.sort_order,
  };
}

export function faqJson(row) {
  let translations = {};
  try {
    const parsed = row.translations ? JSON.parse(row.translations) : {};
    if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) translations = parsed;
  } catch {
    translations = {};
  }
  return {
    _id: row.id,
    question: row.question,
    answer: row.answer,
    translations,
    active: Boolean(row.active),
    sortOrder: row.sort_order,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

export function bidJson(row) {
  return {
    _id: row.id,
    id: row.id,
    slipId: row.slip_id,
    marketId: row.market_id,
    marketName: row.market_name,
    date: row.date,
    session: row.session,
    game: row.game,
    number: row.number,
    amountPaise: row.amount_paise,
    winningPaise: row.winning_paise ?? null,
    status: row.status,
    createdAt: row.created_at,
    // Shapes used by the Android app (RoyalClubAdminDtos.kt).
    sessionLabel: String(row.session || "").toUpperCase(),
    referenceValue: row.number,
    dateLabel: row.date,
    statusLabel: row.status,
    gameType: row.game,
    numberValue: row.number,
    amount: row.amount_paise / 100,
    multiplier: row.rate_denominator ? Math.round((row.rate_numerator * 10) / row.rate_denominator) : 0,
    payoutAmount: (row.winning_paise ?? 0) / 100,
  };
}

export function transactionJson(row) {
  const user = db.prepare("SELECT name, phone FROM users WHERE id = ?").get(row.user_id) || {};
  return {
    _id: row.id,
    userId: row.user_id,
    userName: user.name || "",
    phone: user.phone || "",
    previousAmountPaise: row.previous_balance_paise,
    amountPaise: row.amount_paise,
    balanceAfterPaise: row.balance_after_paise,
    kind: row.kind,
    typeLabel: typeLabel(row.kind, row.direction),
    details: row.particulars || "",
    referenceId: row.reference_id || "",
    createdAt: row.created_at,
    category: category(row.kind),
    // Shapes used by the Android app (MemberPassbookDto).
    id: row.id,
    title: typeLabel(row.kind),
    referenceCode: row.reference_id || "",
    dateTimeLabel: row.created_at,
    categoryLabel: category(row.kind),
    transactionType: row.kind,
    gameType: row.kind === "bet" ? "Bid" : "",
    session: "",
    numberValue: "",
    isDebit: row.direction === "debit",
    amount: row.amount_paise / 100,
    balanceBefore: row.previous_balance_paise / 100,
    balanceAfter: row.balance_after_paise / 100,
  };
}

const GAME_LABELS = {
  single: "Single Digit",
  jodi: "Jodi",
  sp: "Single Panna",
  dp: "Double Panna",
  tp: "Triple Panna",
  halfsangam: "Half Sangam",
  fullsangam: "Full Sangam",
};

function gameLabel(game) {
  const key = String(game || "").trim();
  return GAME_LABELS[key.toLowerCase()] || key;
}

function inr(paise) {
  const value = (Number(paise) || 0) / 100;
  return `₹${value.toFixed(2)}`;
}

function safeJson(value) {
  if (!value) return {};
  if (typeof value === "object") return value;
  try {
    return JSON.parse(value);
  } catch {
    return {};
  }
}

function bidFields(bids) {
  const games = [...new Set(bids.map((bid) => gameLabel(bid.game)).filter(Boolean))].join(", ");
  const sessions = [...new Set(bids.map((bid) => String(bid.session || "").toUpperCase()).filter(Boolean))].join(", ");
  const numbers = bids.map((bid) => String(bid.number || "").trim()).filter(Boolean).join(", ");
  return { games, sessions, numbers };
}

function bidDetails(bids, kind, amountPaise) {
  if (!bids.length) return "";
  const head = `${bids[0].market_name} • ${String(bids[0].session || "").toUpperCase()} • ${bids[0].date}`;
  const lines = bids.map((bid) => `${gameLabel(bid.game)} ${bid.number} • ${inr(bid.amount_paise)}`);
  if (kind === "bet" && bids.length > 1) {
    lines.push(`Total bids: ${bids.length} • Total ${inr(amountPaise)}`);
  }
  return [head, ...lines].join("\n");
}

function withdrawalDetails(row) {
  const item = db.prepare("SELECT * FROM withdrawals WHERE id = ?").get(row.reference_id);
  if (!item) return { details: row.particulars || "" };
  const pay = safeJson(item.payment_details);
  const method = item.method === "bank" ? "Bank transfer" : "UPI";
  const destination =
    item.method === "bank"
      ? [pay.bankName || pay.bank_name, pay.accountNumber || pay.account_number, pay.ifscCode || pay.ifsc_code]
          .map((part) => String(part || "").trim())
          .filter(Boolean)
          .join(" • ")
      : [pay.upiName || pay.holderName, pay.upiId || pay.upi_id || pay.upiIdOrPhone]
          .map((part) => String(part || "").trim())
          .filter(Boolean)
          .join(" • ");
  const status =
    item.status === "approved" ? "Approved" : item.status === "rejected" ? "Rejected" : "Pending review";
  const lines = [`Withdrawal ${status}`, method];
  if (destination) lines.push(destination);
  if (item.admin_note) lines.push(`Note: ${item.admin_note}`);
  return { details: lines.join("\n") };
}

function depositDetails(row) {
  const item = db.prepare("SELECT * FROM deposits WHERE id = ?").get(row.reference_id);
  if (!item) return { details: row.particulars || "" };
  const provider = String(item.provider || "UPI");
  const label = /pay0|auto|upi/i.test(provider) ? "UPI" : provider;
  const lines = [`Deposit ${item.status === "success" || item.status === "paid" ? "credited" : item.status || "credited"}`, label];
  if (item.provider_order_id) lines.push(`Order ID: ${item.provider_order_id}`);
  return { details: lines.join("\n") };
}

/** Passbook entry with full bid, win, withdrawal and deposit details. */
export function passbookJson(row) {
  const base = transactionJson(row);
  const kind = String(row.kind || "").toLowerCase();
  if (kind === "bet" && row.reference_id) {
    const bids = db
      .prepare("SELECT * FROM bids WHERE slip_id = ? ORDER BY created_at")
      .all(row.reference_id);
    if (bids.length) {
      const fields = bidFields(bids);
      return {
        ...base,
        gameType: fields.games,
        session: fields.sessions,
        numberValue: fields.numbers,
        details: bidDetails(bids, kind, row.amount_paise),
      };
    }
  }
  if (["win", "reversal", "refund"].includes(kind) && row.reference_id) {
    const bid = db.prepare("SELECT * FROM bids WHERE id = ?").get(row.reference_id);
    if (bid) {
      const fields = bidFields([bid]);
      const head = `${bid.market_name} • ${String(bid.session || "").toUpperCase()} • ${gameLabel(bid.game)} ${bid.number}`;
      return {
        ...base,
        gameType: fields.games,
        session: fields.sessions,
        numberValue: fields.numbers,
        details: [head, `${inr(row.amount_paise)} ${base.title}`].join("\n"),
      };
    }
  }
  if (kind === "withdrawal" && row.reference_id) {
    return { ...base, ...withdrawalDetails(row) };
  }
  if (kind === "deposit" && row.reference_id) {
    return { ...base, ...depositDetails(row) };
  }
  return base;
}

function typeLabel(kind) {
  switch (kind) {
    case "deposit":
      return "Deposit";
    case "withdrawal":
      return "Withdrawal";
    case "bet":
      return "Bid placed";
    case "win":
      return "Winning";
    case "bonus":
      return "Bonus";
    case "adjustment":
      return "Wallet adjustment";
    default:
      return "Transaction";
  }
}

function category(kind) {
  if (kind === "deposit") return "deposit";
  if (kind === "withdrawal") return "withdrawal";
  if (kind === "bet") return "bet";
  return "credit";
}

export function withdrawalRequestJson(row) {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(row.user_id) || {};
  let paymentDetails = {};
  try {
    paymentDetails = row.payment_details ? JSON.parse(row.payment_details) : {};
  } catch {
    paymentDetails = {};
  }
  if (!paymentDetails || typeof paymentDetails !== "object" || Array.isArray(paymentDetails)) paymentDetails = {};
  // Holder name confirmed by the verification service when the member saved
  // these details. The admin sees it next to the account number or UPI ID.
  let verifiedName = "";
  let verifiedAt = "";
  let upiBank = "";
  if (row.method === "bank" && paymentDetails.accountNumber) {
    const check = savedVerification(row.user_id, "bank", paymentDetails.accountNumber, paymentDetails.ifscCode || "");
    if (check) {
      verifiedName = check.holder_name || "";
      verifiedAt = check.verified_at || "";
    }
  } else if (row.method === "upi" && paymentDetails.upiId) {
    const check = savedVerification(row.user_id, "upi", paymentDetails.upiId, "");
    if (check) {
      verifiedName = check.holder_name || "";
      verifiedAt = check.verified_at || "";
    }
    upiBank = (check && check.bank_name) || upiBankName(paymentDetails.upiId);
  }
  return {
    _id: row.id,
    userId: row.user_id,
    userName: user.name || "",
    userPhone: user.phone || "",
    userEmail: user.email || "",
    userBalancePaise: user.balance_paise ?? 0,
    amountPaise: row.amount_paise,
    method: row.method,
    paymentDetails: { ...paymentDetails, verifiedName, verifiedAt, upiBank },
    status: row.status,
    adminNote: row.admin_note || "",
    reviewedAt: row.reviewed_at,
    createdAt: row.created_at,
  };
}

export function depositJson(row) {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(row.user_id) || {};
  return {
    _id: row.id,
    userId: row.user_id,
    userName: user.name || "",
    phone: user.phone || "",
    amountPaise: row.amount_paise,
    provider: row.provider,
    providerOrderId: row.provider_order_id || "",
    status: row.status,
    createdAt: row.created_at,
    paidAt: row.paid_at,
  };
}

export function appReleaseJson(row) {
  return {
    _id: row.id,
    versionCode: row.version_code,
    versionName: row.version_name,
    releaseNotes: row.release_notes || "",
    fileName: row.file_name,
    fileSizeBytes: row.file_size_bytes,
    sha256: row.sha256 || "",
    forceUpdate: Boolean(row.force_update),
    active: Boolean(row.active),
    createdAt: row.created_at,
  };
}
