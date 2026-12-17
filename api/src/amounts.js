// Absolute money limits in paise. These apply on top of the per-market and
// per-setting limits so a bad setting or request cannot move a huge amount.

export const MAX_BID_PAISE = 10_000_000; // ₹1,00,000 for one bid
export const MAX_DEPOSIT_PAISE = 50_000_000; // ₹5,00,000 for one deposit
export const MAX_WITHDRAWAL_PAISE = 50_000_000; // ₹5,00,000 for one withdrawal
export const MAX_WALLET_ADJUST_PAISE = 100_000_000; // ₹10,00,000 per admin adjustment
export const MIN_MARKET_BID_PAISE = 100; // ₹1 for a market minimum bid
export const MAX_BIDS_PER_SLIP = 50;

/** Formats paise as an Indian rupee string: 5000000 -> "₹50,000". */
export function inr(paise) {
  return `₹${(Number(paise) / 100).toLocaleString("en-IN")}`;
}

/**
 * Reads amountPaise, or amount in rupees, and returns whole paise.
 * Returns NaN for missing or non-numeric values so callers can reject them.
 */
export function readAmountPaise(source) {
  const hasPaise = source?.amountPaise !== undefined && source?.amountPaise !== null && source?.amountPaise !== "";
  if (hasPaise) {
    const paise = Number(source.amountPaise);
    return Number.isFinite(paise) ? Math.round(paise) : NaN;
  }
  const hasRupees = source?.amount !== undefined && source?.amount !== null && source?.amount !== "";
  if (hasRupees) {
    const rupees = Number(source.amount);
    return Number.isFinite(rupees) ? Math.round(rupees * 100) : NaN;
  }
  return NaN;
}

export function validAmount(amountPaise) {
  return Number.isFinite(amountPaise) && amountPaise > 0;
}
