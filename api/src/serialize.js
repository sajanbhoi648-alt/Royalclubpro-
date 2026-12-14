import { db } from "./db.js";

const dayString = () => new Date().toISOString().slice(0, 10);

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
  return {
    _id: row.id,
    title: row.title,
    imageData: row.image_data || "",
    linkUrl: row.link_url || "",
    platform: row.platform,
    active: Boolean(row.active),
    sortOrder: row.sort_order,
  };
}

export function faqJson(row) {
  return {
    _id: row.id,
    question: row.question,
    answer: row.answer,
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
  return {
    _id: row.id,
    userId: row.user_id,
    userName: user.name || "",
    userPhone: user.phone || "",
    userEmail: user.email || "",
    userBalancePaise: user.balance_paise ?? 0,
    amountPaise: row.amount_paise,
    method: row.method,
    paymentDetails: row.payment_details ? JSON.parse(row.payment_details) : {},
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
