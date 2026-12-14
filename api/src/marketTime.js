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

export function cutoffOf(market, side) {
  const explicit = side === "open" ? market.open_bid_last_time : market.close_bid_last_time;
  const fallback = side === "open" ? market.open_time : market.close_time;
  const minutes = minutesOf(explicit) ?? minutesOf(fallback);
  if (minutes === null) return null;
  if (explicit) return minutes;
  return minutes - Number(market.cutoff_minutes ?? 10);
}

/**
 * state.open  -> open bids can be placed now
 * state.close -> close bids can be placed now
 * state.playEnabled -> any bid can be placed now
 */
export function marketState(market, clock = istClock()) {
  const openCutoff = cutoffOf(market, "open");
  const closeCutoff = cutoffOf(market, "close");
  const now = clock.minutes;
  const dayOff =
    (clock.weekday === "Sat" && !market.saturday_open) ||
    (clock.weekday === "Sun" && !market.sunday_open);

  if (dayOff || !market.active) {
    return { open: false, close: false, playEnabled: false, statusMode: "CLOSED_FOR_TODAY", note: "Market is closed today." };
  }
  if (openCutoff !== null && now < openCutoff) {
    return { open: true, close: false, playEnabled: true, statusMode: "RUNNING_NOW", note: "" };
  }
  if (closeCutoff !== null && now < closeCutoff) {
    return { open: false, close: true, playEnabled: true, statusMode: "RUNNING_NOW", note: "" };
  }
  return { open: false, close: false, playEnabled: false, statusMode: "CLOSED_FOR_TODAY", note: "Bidding is closed for today." };
}
