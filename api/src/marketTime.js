// Market open/close state from the clock. The server runs in UTC, so every
// comparison uses India time (Asia/Kolkata).
const IST = "Asia/Kolkata";

export function istClock(date = new Date()) {
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: IST,
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
    weekday: "short",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);
  const get = (type) => parts.find((part) => part.type === type)?.value || "";
  const hour = Number(get("hour")) % 24;
  return {
    minutes: hour * 60 + Number(get("minute")),
    weekday: get("weekday"),
    date: `${get("year")}-${get("month")}-${get("day")}`,
  };
}

export function minutesOf(value) {
  const text = String(value ?? "").trim();
  if (!text) return null;
  if (/(am|pm)/i.test(text)) {
    const match = /^(\d{1,2}):(\d{2})\s*(AM|PM)$/i.exec(text);
    if (!match) return null;
    let hour = Number(match[1]) % 12;
    if (/pm/i.test(match[3])) hour += 12;
    return hour * 60 + Number(match[2]);
  }
  const match = /^(\d{1,2}):(\d{2})$/.exec(text);
  if (!match) return null;
  return Number(match[1]) * 60 + Number(match[2]);
}

/** Minutes after midnight for the admin-set open or close time. */
function timeOf(market, side) {
  return minutesOf(side === "open" ? market.open_time : market.close_time);
}

export function cutoffOf(market, side) {
  const explicit = side === "open" ? market.open_bid_last_time : market.close_bid_last_time;
  const fallback = side === "open" ? market.open_time : market.close_time;
  const minutes = minutesOf(explicit) ?? minutesOf(fallback);
  if (minutes === null) return null;
  if (explicit) return minutes;
  return minutes - Number(market.cutoff_minutes ?? 10);
}

/**
 * True while close bids can be placed.
 * The member can pick close bid from 12:00 AM until close time.
 * After the open result is declared, only close bids run until close time.
 * Overnight market (open 11:59 PM, close 1:00 AM): close bids run up to 1:00 AM.
 */
export function closeBidsOpen(market, clock = istClock()) {
  const openAt = timeOf(market, "open");
  const closeAt = timeOf(market, "close");
  if (closeAt === null) return false;
  const now = clock.minutes;
  if (openAt !== null && closeAt < openAt) {
    return now >= openAt || now < closeAt;
  }
  return now < closeAt;
}

/**
 * state.open  -> open bids can be placed now
 * state.close -> close bids can be placed now
 * state.playEnabled -> any bid can be placed now
 *
 * The matka day starts at 12:00 AM:
 * - 12:00 AM to open time: OPEN session, the member can pick open or close bid.
 * - open time to close time: CLOSE session, only close bid.
 * - after close time: market closed until the next 12:00 AM.
 */
export function marketState(market, clock = istClock()) {
  const openAt = timeOf(market, "open");
  const closeAt = timeOf(market, "close");
  const now = clock.minutes;
  const dayOff =
    (clock.weekday === "Sat" && !market.saturday_open) ||
    (clock.weekday === "Sun" && !market.sunday_open);

  if (dayOff || !market.active || openAt === null || closeAt === null) {
    return { open: false, close: false, playEnabled: false, statusMode: "CLOSED_FOR_TODAY", note: "Market is closed today." };
  }
  // A market whose close time is before its open time runs past midnight.
  const overnight = closeAt < openAt;
  const inClose = overnight
    ? now >= openAt || now < closeAt
    : now >= openAt && now < closeAt;
  const inOpen = overnight
    ? now >= closeAt && now < openAt
    : now < openAt;
  if (inOpen) {
    // During the open half the member can choose open bid or close bid.
    return { open: true, close: true, playEnabled: true, statusMode: "RUNNING_NOW", note: "" };
  }
  if (inClose) {
    return { open: false, close: true, playEnabled: true, statusMode: "RUNNING_NOW", note: "" };
  }
  return { open: false, close: false, playEnabled: false, statusMode: "CLOSED_FOR_TODAY", note: "Bidding is closed for today." };
}
