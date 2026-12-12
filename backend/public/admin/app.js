/* ROYAL CLUB PRO — Admin Console (v2).
 * Single page console for every module: dashboard, sliders, gifts, profits,
 * users, app data, markets/results, game types, transactions, notifications,
 * sub admins, deposits and withdrawals.
 * It talks to the same backend that serves this page.
 */

const TOKEN_KEY = "rcp_admin_token";
const NAME_KEY = "rcp_admin_name";
const API_BASE = String((window.RCP_ADMIN_CONFIG && window.RCP_ADMIN_CONFIG.apiBase) || "").replace(/\/+$/, "");

const state = {
  token: localStorage.getItem(TOKEN_KEY) || "",
  adminName: localStorage.getItem(NAME_KEY) || "",
  route: "dashboard",
  markets: null,
  overview: null,
  appData: null,
  editingMarketId: "",
  navQuery: "",
  collapsed: (() => {
    try {
      return JSON.parse(localStorage.getItem("rcp_nav_collapsed") || "{}") || {};
    } catch {
      return {};
    }
  })()
};

/* Menu icons. One small stroke SVG per item, drawn with currentColor. */
const NAV_ICONS = {
  grid: '<rect x="3" y="3" width="7" height="7" rx="1.6"/><rect x="14" y="3" width="7" height="7" rx="1.6"/><rect x="3" y="14" width="7" height="7" rx="1.6"/><rect x="14" y="14" width="7" height="7" rx="1.6"/>',
  trend: '<path d="M3 17l6-6 4 4 8-8"/><path d="M21 7h-5M21 7v5"/>',
  users: '<circle cx="9" cy="8" r="3.2"/><path d="M2.8 20a6.2 6.2 0 0 1 12.4 0"/><path d="M17 5.2a3 3 0 0 1 0 5.6M18 14.4a5.6 5.6 0 0 1 3.2 5.6"/>',
  bank: '<path d="M3 10 12 4l9 6"/><path d="M5 10v8M9.5 10v8M14.5 10v8M19 10v8M3 20h18"/>',
  swap: '<path d="M4 8h13l-3-3M20 16H7l3 3"/>',
  book: '<path d="M4 4.5A2.5 2.5 0 0 1 6.5 2H20v18H6.5A2.5 2.5 0 0 1 4 17.5z"/><path d="M4 17.5A2.5 2.5 0 0 1 6.5 15H20"/>',
  share: '<circle cx="6" cy="12" r="2.6"/><circle cx="18" cy="5.5" r="2.6"/><circle cx="18" cy="18.5" r="2.6"/><path d="M8.4 10.8 15.6 6.8M8.4 13.2l7.2 4"/>',
  down: '<path d="M12 3v13M7 11l5 5 5-5M4 21h16"/>',
  up: '<path d="M12 21V8M7 13l5-5 5 5M4 3h16"/>',
  orders: '<path d="M6 3h12v18l-3-2-3 2-3-2-3 2z"/><path d="M9 8h6M9 12h6"/>',
  card: '<rect x="2.5" y="5" width="19" height="14" rx="2.6"/><path d="M2.5 10h19M6 15h4"/>',
  image: '<rect x="3" y="4" width="18" height="16" rx="2.4"/><circle cx="8.5" cy="9.5" r="1.6"/><path d="M21 16l-5-5-6 6"/>',
  gift: '<path d="M3 10h18v10H3zM3 6.5h18V10H3zM12 6.5V20"/><path d="M12 6.5C12 4 10.5 3 9 3.6S7.4 6.5 9.6 6.5zM12 6.5C12 4 13.5 3 15 3.6s1.6 2.9-.6 2.9z"/>',
  bell: '<path d="M6 9a6 6 0 1 1 12 0c0 4 1.6 5.4 1.6 5.4H4.4S6 13 6 9z"/><path d="M10 18.5a2.2 2.2 0 0 0 4 0"/>',
  megaphone: '<path d="M4 10v4l12 6V4zM4 10H3a1 1 0 0 0-1 1v2a1 1 0 0 0 1 1h1M16 8.5a4 4 0 0 1 0 7"/>',
  layers: '<path d="M12 3l9 5-9 5-9-5z"/><path d="M3 13l9 5 9-5"/>',
  chart: '<path d="M4 20V4M4 20h16"/><path d="M8 16v-5M12.5 16V7M17 16v-3"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13"/><circle cx="4" cy="6" r="1"/><circle cx="4" cy="12" r="1"/><circle cx="4" cy="18" r="1"/>',
  flag: '<path d="M5 21V4M5 4h12l-2 4 2 4H5"/>',
  target: '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="3.4"/><path d="M12 2v2M12 20v2M2 12h2M20 12h2"/>',
  trophy: '<path d="M8 4h8v5a4 4 0 0 1-8 0z"/><path d="M8 5H5v2a3 3 0 0 0 3 3M16 5h3v2a3 3 0 0 1-3 3M12 13v4M8 21h8M10 17h4"/>',
  activity: '<path d="M3 12h4l2.5-6 4 12 2.5-6h5"/>',
  check: '<circle cx="12" cy="12" r="9"/><path d="M8 12.5l2.6 2.6L16 9.5"/>',
  settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 14.5a1.6 1.6 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.6 1.6 0 0 0-1.8-.3 1.6 1.6 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.2a1.6 1.6 0 0 0-1-1.5 1.6 1.6 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.6 1.6 0 0 0 .3-1.8 1.6 1.6 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.2a1.6 1.6 0 0 0 1.5-1 1.6 1.6 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.6 1.6 0 0 0 1.8.3H9a1.6 1.6 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.2a1.6 1.6 0 0 0 1 1.5 1.6 1.6 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.6 1.6 0 0 0-.3 1.8V9a1.6 1.6 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.2a1.6 1.6 0 0 0-1.4 1z"/>',
  shield: '<path d="M12 3l8 3v6c0 5-3.4 8.2-8 9-4.6-.8-8-4-8-9V6z"/><path d="M9 12l2 2 4-4"/>',
  send: '<path d="M21 3 10.5 13.5M21 3l-6.6 18-3.9-7.5L3 9.6z"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5.5l3.5 2"/>',
  key: '<circle cx="8" cy="15" r="4"/><path d="M11 12l9-9M17 6l2.5 2.5M14.5 8.5 17 11"/>',
  life: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="3.4"/><path d="M5.6 5.6 9.6 9.6M18.4 5.6l-4 4M5.6 18.4l4-4M18.4 18.4l-4-4"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.6 2.6 3.8 5.7 3.8 9S14.6 18.4 12 21M12 3c-2.6 2.6-3.8 5.7-3.8 9S9.4 18.4 12 21"/>'
};

const NAV = [
  { title: "Overview", items: [["dashboard", "Dashboard", "grid"], ["profits", "Profits", "trend"]] },
  {
    title: "Members",
    items: [
      ["users", "Users", "users"],
      ["withdraw-details", "Withdraw Details", "bank"],
      ["transactions", "Transactions", "swap"],
      ["passbook", "Passbook", "book"],
      ["referrals", "Referrals", "share"]
    ]
  },
  {
    title: "Finance",
    items: [
      ["deposit-history", "Deposit Requests", "down"],
      ["withdraw-history", "Withdraw Requests", "up"],
      ["payment-orders", "Payment Orders", "orders"],
      ["payment-gateways", "UPI Gateways", "card"]
    ]
  },
  {
    title: "Content",
    items: [
      ["website", "Website Content", "globe"],
      ["slider-images", "Slider Images", "image"],
      ["gifts", "Gifts", "gift"],
      ["notifications", "Notifications", "bell"],
      ["announcements", "Announcements", "megaphone"]
    ]
  },
  {
    title: "Markets",
    items: [
      ["markets/markets", "Markets", "layers"],
      ["bids", "All Bids", "activity"],
      ["markets/charts", "Charts", "chart"],
      ["markets/records", "Records", "list"],
      ["markets/results", "Results", "flag"],
      ["markets/predictor", "Predictor", "target"],
      ["markets/win-history", "Win History", "trophy"],
      ["markets/digit-bid-load", "Market Record", "activity"],
      ["markets/settle-bids", "Settle Bids", "check"]
    ]
  },
  {
    title: "Star Line",
    items: [
      ["starline/markets", "StarLine Markets", "layers"],
      ["starline/records", "Records", "list"],
      ["starline/results", "Results", "flag"],
      ["starline/predictor", "Predictor", "target"],
      ["starline/win-history", "Win History", "trophy"]
    ]
  },
  {
    title: "App Data",
    items: [
      ["app-data/gateway", "Gateway Setting", "settings"],
      ["app-data/static", "Static Data", "book"],
      ["app-data/support", "Help and Support", "life"],
      ["app-data/common", "Common Setting", "settings"],
      ["app-data/bonus", "Bonus Setting", "gift"]
    ]
  },
  {
    title: "Setup",
    items: [
      ["game-types", "Game Types", "layers"],
      ["sub-admins", "Sub Admins", "shield"],
      ["support-tickets", "Support Chat", "life"],
      ["audit-logs", "Audit Logs", "clock"],
      ["push-setup", "Push Setup", "send"],
      ["change-password", "Change Password", "key"]
    ]
  }
];

const ROUTE_TITLES = {};
const ROUTE_GROUPS = {};
NAV.forEach((group) => group.items.forEach(([route, title]) => {
  ROUTE_TITLES[route] = title;
  ROUTE_GROUPS[route] = group.title;
}));

const WEBSITE_FIELDS = [
  ["brandName", "Brand Name", "text"],
  ["welcomeLabel", "Hero Small Line", "text"],
  ["heroTaglineA", "Tagline (normal part)", "text"],
  ["heroTaglineB", "Tagline (gold part)", "text"],
  ["welcomeLines", "Welcome Lines (one per line)", "textarea"],
  ["heroImage", "Hero Image URL", "text"],
  ["logoImage", "Logo Image URL", "text"],
  ["downloadButtonText", "Hero Download Button Text", "text"],
  ["downloadHeading", "Download Heading", "text"],
  ["downloadVersion", "APK Version Text", "text"],
  ["downloadSize", "APK Size Text", "text"],
  ["downloadNote", "APK Note", "text"],
  ["downloadUrl", "APK Download Link", "text"],
  ["ctaDownloadText", "Top Button: Download Text", "text"],
  ["ctaHowToText", "Top Button: How to Play Text", "text"],
  ["trustCards", "Trust Cards (Title | Subtitle, one per line)", "textarea"],
  ["winnersTitle", "Winners Heading", "text"],
  ["winners", "Winners (Name | Amount, one per line)", "textarea"],
  ["winnersNote", "Winners Note", "text"],
  ["ratesTitle", "Rates Heading", "text"],
  ["rates", "Game Rates (Name | Rate, one per line)", "textarea"],
  ["footerText", "Footer Text", "textarea"],
  ["ageNote", "18+ Note", "textarea"],
  ["copyrightText", "Copyright Text", "text"],
  ["legalPrivacy", "Privacy Policy (one paragraph per line)", "textarea"],
  ["legalTerms", "Terms & Conditions (one paragraph per line)", "textarea"],
  ["legalDisclaimer", "Disclaimer (one paragraph per line)", "textarea"],
  ["legalRules", "Game Rules (one paragraph per line)", "textarea"]
];

const APP_DATA_TITLES = {
  gateway: "Gateway Setting",
  static_data: "Static Data",
  support: "Help and Support",
  common: "Common Setting",
  bonus: "Bonus Setting"
};

const APP_DATA_FIELDS = {
  gateway: [
    ["autoPayApi", "AutoPay API", "text"],
    ["payPrime247Key", "PayPrime247 API Key", "text"],
    ["withdrawFee", "Withdraw Fee", "number"],
    ["minWithdraw", "Minimum Withdraw", "number"],
    ["maxDeposit", "Maximum Deposit", "number"],
    ["qrImage", "QR Image", "image"],
    ["autoResultApi", "Auto Result API", "text"],
    ["withdrawOpenTime", "Withdraw Open Time", "time"],
    ["withdrawCloseTime", "Withdraw Close Time", "time"],
    ["payoutMethod", "Payout Method", "text"],
    ["paymentMethod", "Payment Method", "text"],
    ["upiGatewayKey", "UPI Gateway KEY", "text"],
    ["smsApiKey", "SMS API Key", "text"],
    ["panKey", "Pan Key", "text"],
    ["withdrawEnable", "Withdraw Enable", "bool"],
    ["upiWithdrawEnable", "UPI Withdraw Enable", "bool"]
  ],
  static_data: [
    ["withdrawInformation", "Withdraw Information", "textarea"],
    ["withdrawCondition", "Withdraw Condition", "textarea"]
  ],
  support: [
    ["supportNumber", "Support Number", "text"],
    ["supportTime", "Support Time", "text"],
    ["telegramLink", "Telegram Link", "text"],
    ["whatsappNumber", "WhatsApp Number", "text"],
    ["whatsappEnable", "WhatsApp Enable", "bool"],
    ["telegramEnable", "Telegram Enable", "bool"],
    ["maintenanceMode", "Maintenance Mode Enable", "bool"]
  ],
  common: [
    ["videoImage", "Video Image", "image"],
    ["homePageVideo", "HomePage Video", "text"],
    ["version", "Version", "text"],
    ["homeMessage", "Home Message", "text"],
    ["minBid", "Minimum Bid Amount", "number"],
    ["maxBid", "Maximum Bid Amount", "number"],
    ["inviteSystemEnable", "Invite System Enable", "bool"],
    ["enableRegister", "Enable Register", "bool"],
    ["playStoreEnable", "Play Store Enable", "bool"],
    ["showOnlyResults", "Show Only Results", "bool"]
  ],
  bonus: [
    ["inviteBonusFirst", "Invite Bonus 1st Time (%)", "number"],
    ["inviteBonusAfter", "Invite Bonus After 1st Time (%)", "number"],
    ["welcomeBonus", "Welcome Bonus", "number"],
    ["selfRechargeBonus", "Self Recharge Bonus (%)", "number"]
  ]
};

const SUB_ADMIN_PERMISSIONS = [
  "add-bids",
  "add-balance",
  "auto-login-blocked-change",
  "edit-result",
  "markets",
  "create-markets",
  "edit-markets",
  "delete-users",
  "user-list",
  "create-starline-markets",
  "edit-starline-markets",
  "starline-markets",
  "starline-results",
  "game-types",
  "update-game-types",
  "transactions",
  "notifications",
  "deposit-history",
  "withdraw-history",
  "withdraw-request-accept",
  "withdraw-request-reject"
];

const $ = (id) => document.getElementById(id);

function esc(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function money(value) {
  const n = Number(value);
  if (!Number.isFinite(n)) return "—";
  return "₹" + n.toLocaleString("en-IN", { minimumFractionDigits: 0, maximumFractionDigits: 2 });
}

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

function toast(message, isError = false) {
  const node = $("toast");
  node.textContent = message;
  node.className = "toast" + (isError ? " error" : "");
  node.hidden = false;
  clearTimeout(toast._t);
  toast._t = setTimeout(() => {
    node.hidden = true;
  }, 4200);
}

/* Matka rule: the ank digit of a pana is the last digit of the digit sum.
 * 128 -> 1+2+8 = 11 -> 1. The backend uses the same rule when it declares. */
function panaDigit(pana) {
  const clean = String(pana ?? "").replace(/\D/g, "");
  if (clean.length !== 3) return "";
  const sum = clean.split("").reduce((total, ch) => total + Number(ch), 0);
  return String(sum % 10);
}

function clockNow() {
  return new Date().toLocaleTimeString("en-IN", { hour: "2-digit", minute: "2-digit" });
}

/* ------------------------------------------------------------ clock helpers
 * Market timings are written as "10:20 AM". These helpers format them while
 * you type and add minutes to them, so the timing fields fill by themselves.
 */

function parseClock(text) {
  const raw = String(text ?? "").trim().toUpperCase().replace(/[.\s]+/g, " ");
  if (!raw) return null;
  const match = raw.match(/^(\d{1,2})[: ]?(\d{2})?\s*(AM|PM)?$/);
  if (!match) return null;
  const hour = Number(match[1]);
  const minute = match[2] === undefined ? 0 : Number(match[2]);
  const meridiem = match[3] || "";
  if (hour > 23 || minute > 59) return null;
  if (meridiem && hour > 12) return null;
  const hour24 = meridiem
    ? (hour % 12) + (meridiem === "PM" ? 12 : 0)
    : hour;
  return { hour24, minute };
}

function formatClockMinutes(total) {
  const minutes = ((Math.round(total) % 1440) + 1440) % 1440;
  const hour24 = Math.floor(minutes / 60);
  const hour12 = hour24 % 12 === 0 ? 12 : hour24 % 12;
  return (
    String(hour12).padStart(2, "0") + ":" + String(minutes % 60).padStart(2, "0") + " " +
    (hour24 >= 12 ? "PM" : "AM")
  );
}

/* "10:20 am", "1020", "10.20" and "22:20" all become "10:20 PM" style text. */
function normalizeClock(text) {
  const parsed = parseClock(text);
  if (!parsed) return String(text ?? "").trim();
  return formatClockMinutes(parsed.hour24 * 60 + parsed.minute);
}

function clockToMinutes(text) {
  const parsed = parseClock(text);
  return parsed ? parsed.hour24 * 60 + parsed.minute : null;
}

function addMinutesToClock(text, minutes) {
  const base = clockToMinutes(text);
  if (base === null) return "";
  return formatClockMinutes(base + Number(minutes));
}

/* Format every timing box of the form when the writer leaves it. */
function bindClockInputs(root) {
  if (!root) return;
  root.querySelectorAll("input[data-clock]").forEach((input) => {
    input.addEventListener("blur", () => {
      const value = input.value.trim();
      if (!value) return;
      const fixed = normalizeClock(value);
      if (fixed && fixed !== value) input.value = fixed;
    });
  });
}

function timeInput(id, value = "", attrs = "") {
  return '<input id="' + id + '" value="' + esc(value) + '" data-clock="1" inputmode="text" autocomplete="off" ' + attrs + " />";
}

/* Top banner for a declared result. It slides down from the top edge. */
function showResultNotice(info) {
  const stack = $("noticeStack");
  if (!stack) return;
  while (stack.children.length >= 3) stack.firstElementChild.remove();
  const node = document.createElement("div");
  node.className = "notice";
  node.innerHTML =
    '<div class="notice-icon">&#10003;</div>' +
    '<div class="notice-body">' +
    '<div class="notice-title">Result Declared</div>' +
    '<div class="notice-market">' + esc(info.market || "Market") + "</div>" +
    '<div class="notice-meta">' + esc(info.session) + " session • " + esc(clockNow()) + "</div>" +
    '<div class="notice-values">' +
    '<span class="notice-chip"><b>' + esc(info.pana) + "</b><i>Pana</i></span>" +
    '<span class="notice-chip"><b>' + esc(info.digit) + "</b><i>Digit</i></span>" +
    (info.display ? '<span class="notice-chip"><b>' + esc(info.display) + "</b><i>Board</i></span>" : "") +
    (info.settled ? '<span class="notice-chip"><b>' + esc(info.settled) + "</b><i>Bids settled</i></span>" : "") +
    "</div></div>" +
    '<button class="notice-close" type="button" aria-label="Close">×</button>';
  stack.appendChild(node);
  const remove = () => {
    if (!node.isConnected) return;
    node.classList.add("out");
    setTimeout(() => node.remove(), 240);
  };
  node.querySelector(".notice-close").addEventListener("click", remove);
  setTimeout(remove, 9000);
}

async function api(path, options = {}) {
  const headers = { "Content-Type": "application/json" };
  if (state.token) headers.Authorization = "Bearer " + state.token;
  const res = await fetch(API_BASE + path, {
    method: options.method || "GET",
    headers,
    body: options.body ? JSON.stringify(options.body) : undefined
  });
  const text = await res.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = { message: text };
  }
  if (res.status === 401 && path !== "/admin/auth/login") {
    signOut(true);
    throw new Error("Session expired. Sign in again.");
  }
  if (!res.ok) {
    throw new Error((data && (data.message || data.error)) || "Request failed (" + res.status + ")");
  }
  return data;
}

/* ------------------------------------------------------------------ layout */

function panel(title, body, actions = "") {
  return (
    '<div class="panel">' +
    (title ? '<div class="panel-head"><h3>' + esc(title) + "</h3><div>" + actions + "</div></div>" : "") +
    body +
    "</div>"
  );
}

function card(labelText, value, sub = "") {
  return (
    '<div class="card"><div class="label">' +
    esc(labelText) +
    '</div><div class="value">' +
    esc(value) +
    "</div>" +
    (sub ? '<div class="sub">' + esc(sub) + "</div>" : "") +
    "</div>"
  );
}

function table(headers, rows, emptyText = "No records.") {
  return (
    '<div class="table-wrap"><table><thead><tr>' +
    headers.map((h) => "<th>" + esc(h) + "</th>").join("") +
    "</tr></thead><tbody>" +
    (rows.length === 0
      ? '<tr><td colspan="' + headers.length + '" class="muted">' + esc(emptyText) + "</td></tr>"
      : rows
          .map(
            (row) =>
              "<tr>" +
              row
                .map((cell, i) => '<td data-label="' + esc(headers[i] || "") + '">' + cell + "</td>")
                .join("") +
              "</tr>"
          )
          .join("")) +
    "</tbody></table></div>"
  );
}

function pill(text) {
  const value = String(text ?? "—");
  return '<span class="pill ' + esc(value.toUpperCase().replace(/[^A-Z]/g, "")) + '">' + esc(value) + "</span>";
}

function field(labelText, inputHtml, cls = "") {
  return '<label' + (cls ? ' class="' + cls + '"' : "") + ">" + esc(labelText) + inputHtml + "</label>";
}

function textInput(id, value = "", attrs = "") {
  return '<input id="' + id + '" value="' + esc(value) + '" ' + attrs + " />";
}

function numberInput(id, value = 0, attrs = "") {
  return '<input id="' + id + '" type="number" step="any" value="' + esc(value) + '" ' + attrs + " />";
}

function dateInput(id, value = todayIso()) {
  return '<input id="' + id + '" type="date" value="' + esc(value) + '" />';
}

function selectInput(id, options, value = "", attrs = "") {
  return (
    '<select id="' + id + '" ' + attrs + ">" +
    options
      .map(
        ([val, text]) =>
          '<option value="' + esc(val) + '"' + (String(val) === String(value) ? " selected" : "") + ">" + esc(text) + "</option>"
      )
      .join("") +
    "</select>"
  );
}

function checkInput(id, checked, labelText) {
  return (
    '<label class="check"><input id="' + id + '" type="checkbox"' + (checked ? " checked" : "") + " /> " +
    esc(labelText) +
    "</label>"
  );
}

function button(id, text, cls = "btn") {
  return '<button id="' + id + '" class="' + cls + '">' + esc(text) + "</button>";
}

function marketOptions(type = "", includeAll = false) {
  const list = (state.markets || []).filter((m) => !type || (m.marketType || "regular") === type);
  const options = list.map((m) => [m.id, m.marketName]);
  return includeAll ? [["", "All markets"], ...options] : options;
}

function openModal(title, html) {
  $("modalTitle").textContent = title;
  $("modalBody").innerHTML = html;
  $("modal").hidden = false;
}

function closeModal() {
  $("modal").hidden = true;
}

function bindImageInputs(root) {
  root.querySelectorAll("input[type=file][data-image-target]").forEach((input) => {
    input.addEventListener("change", () => {
      const file = input.files && input.files[0];
      if (!file) return;
      if (file.size > 2 * 1024 * 1024) {
        toast("Image is larger than 2 MB.", true);
        input.value = "";
        return;
      }
      const reader = new FileReader();
      reader.onload = () => {
        const target = input.dataset.imageTarget;
        const hidden = $("img_" + target);
        const preview = $("prev_" + target);
        if (hidden) hidden.value = String(reader.result || "");
        if (preview) {
          preview.src = String(reader.result || "");
          preview.hidden = false;
        }
      };
      reader.readAsDataURL(file);
    });
  });
}

function imageField(name, current) {
  const has = Boolean(current);
  return (
    '<label>Image<input type="file" accept="image/*" data-image-target="' + name + '" /></label>' +
    '<img id="prev_' + name + '" class="image-preview" src="' + esc(current || "") + '"' + (has ? "" : " hidden") + " />" +
    '<input id="img_' + name + '" type="hidden" value="' + esc(current || "") + '" />'
  );
}

/* -------------------------------------------------------------------- auth */

async function signIn(event) {
  event.preventDefault();
  const identifier = $("adminEmail").value.trim();
  const password = $("adminPassword").value;
  const errorBox = $("loginError");
  errorBox.hidden = true;
  $("loginBtn").disabled = true;
  try {
    const data = await api("/admin/auth/login", { method: "POST", body: { adminEmail: identifier, password } });
    state.token = data.accessToken;
    state.adminName = (data.admin && (data.admin.fullName || data.admin.email)) || identifier;
    localStorage.setItem(TOKEN_KEY, state.token);
    localStorage.setItem(NAME_KEY, state.adminName);
    showApp();
  } catch (err) {
    errorBox.textContent = err.message;
    errorBox.hidden = false;
  } finally {
    $("loginBtn").disabled = false;
  }
}

function signOut(expired = false) {
  if (!expired && state.token) api("/admin/auth/logout", { method: "POST" }).catch(() => {});
  state.token = "";
  state.adminName = "";
  state.markets = null;
  state.overview = null;
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(NAME_KEY);
  $("appView").hidden = true;
  $("loginView").hidden = false;
  if (expired) toast("Session expired. Sign in again.", true);
}

function showApp() {
  $("loginView").hidden = true;
  $("appView").hidden = false;
  $("adminName").textContent = state.adminName;
  renderNav();
  loadOverviewBadges();
  if (!location.hash || location.hash === "#") location.hash = "#/dashboard";
  else renderFromHash();
}

function navIcon(key) {
  const paths = NAV_ICONS[key] || NAV_ICONS.grid;
  return (
    '<svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" ' +
    'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + paths + "</svg>"
  );
}

function navBadge(route) {
  if (!state.overview) return "";
  if (route === "withdraw-history" && state.overview.pendingWithdrawalsCount) {
    return '<span class="badge">' + state.overview.pendingWithdrawalsCount + "</span>";
  }
  if (route === "deposit-history" && state.overview.pendingDepositsCount) {
    return '<span class="badge">' + state.overview.pendingDepositsCount + "</span>";
  }
  return "";
}

function renderNav() {
  const query = state.navQuery.trim().toLowerCase();
  const html = NAV.map((group) => {
    const items = group.items.filter(([, title]) => !query || title.toLowerCase().includes(query) || group.title.toLowerCase().includes(query));
    if (items.length === 0) return "";
    const collapsed = !query && Boolean(state.collapsed[group.title]);
    return (
      '<div class="nav-group' + (collapsed ? " collapsed" : "") + '">' +
      '<button type="button" class="nav-group-head" data-nav-group="' + esc(group.title) + '" aria-expanded="' + (!collapsed) + '">' +
      '<span class="nav-group-name">' + esc(group.title) + '</span>' +
      '<span class="nav-group-meta">' + items.length +
      '<svg class="chev" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6"/></svg></span>' +
      "</button>" +
      '<div class="nav-items">' +
      items
        .map(
          ([route, title, icon]) =>
            '<button type="button" class="nav-item' + (state.route === route ? " active" : "") + '" data-nav="' + esc(route) + '">' +
            navIcon(icon) + '<span class="nav-label">' + esc(title) + "</span>" + navBadge(route) + "</button>"
        )
        .join("") +
      "</div></div>"
    );
  }).join("");

  $("nav").innerHTML = html || '<p class="nav-empty">No menu matches "' + esc(state.navQuery) + '".</p>';
  $("nav").querySelectorAll("[data-nav]").forEach((btn) => {
    btn.addEventListener("click", () => {
      navigate(btn.dataset.nav);
      setNavOpen(false);
    });
  });
  $("nav").querySelectorAll("[data-nav-group]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const title = btn.dataset.navGroup;
      state.collapsed[title] = !state.collapsed[title];
      try {
        localStorage.setItem("rcp_nav_collapsed", JSON.stringify(state.collapsed));
      } catch {
        /* menu layout still works without storage */
      }
      renderNav();
    });
  });
}

function navigate(route) {
  if (location.hash === "#/" + route) render();
  else location.hash = "#/" + route;
}

function renderFromHash() {
  const route = (location.hash || "#/dashboard").replace(/^#\/?/, "") || "dashboard";
  state.route = route;
  if (!state.token) {
    $("loginView").hidden = false;
    $("appView").hidden = true;
    return;
  }
  $("loginView").hidden = true;
  $("appView").hidden = false;
  render();
}

async function loadOverviewBadges() {
  try {
    state.overview = await api("/admin/dashboard/overview");
    renderNav();
  } catch {
    /* sidebar badges are optional */
  }
}

async function ensureMarkets() {
  if (!state.markets) state.markets = await api("/admin/markets");
  return state.markets;
}

/* ------------------------------------------------------------------ router */

function render() {
  stopChatPolling();
  $("pageTitle").textContent = ROUTE_TITLES[state.route] || state.route;
  const crumb = $("pageCrumb");
  if (crumb) crumb.textContent = ROUTE_GROUPS[state.route] || "";
  $("content").innerHTML = '<div class="panel"><span class="muted">Loading…</span></div>';
  renderNav();
  const [page, sub] = state.route.split("/");
  const loaders = {
    dashboard: loadDashboard,
    profits: loadProfits,
    bids: loadBids,
    "slider-images": loadSliders,
    gifts: loadGifts,
    notifications: loadNotifications,
    users: loadUsers,
    "withdraw-details": loadWithdrawDetails,
    transactions: loadTransactions,
    "deposit-history": () => loadFinanceHistory("deposits"),
    "withdraw-history": () => loadFinanceHistory("withdrawals"),
    passbook: loadPassbook,
    referrals: loadReferrals,
    "payment-orders": loadPaymentOrders,
    "payment-gateways": loadPaymentGateways,
    announcements: loadAnnouncements,
    "support-tickets": loadSupportTickets,
    "audit-logs": loadAuditLogs,
    website: loadWebsite,
    "app-data": () => loadAppData(sub),
    markets: () => loadMarketsRoute(sub),
    starline: () => loadMarketsRoute(sub, "starline"),
    "game-types": loadGameTypes,
    "sub-admins": loadSubAdmins,
    "change-password": loadChangePassword,
    "push-setup": loadPushSetup
  };
  const loader = loaders[page];
  if (!loader) {
    loadDashboard();
    return;
  }
  Promise.resolve(loader()).catch(showError);
}

function showError(err) {
  toast(err.message || String(err), true);
  $("content").innerHTML = panel("Error", '<p class="error">' + esc(err.message || String(err)) + "</p>");
}

/* --------------------------------------------------------------- dashboard */

async function loadDashboard() {
  const [overview, markets] = await Promise.all([api("/admin/dashboard/overview"), ensureMarkets()]);
  state.overview = overview;
  renderNav();
  const o = overview;
  $("content").innerHTML =
    '<div class="cards">' +
    card("Total Markets", o.totalMarkets) +
    card("Total Users", o.totalUsers, "Users today: " + o.usersToday) +
    card("Total Bids", o.totalBidsCount, "Total bid amount: " + money(o.totalBidAmount)) +
    card("Today Bids", o.todayBidsCount, "Today amount: " + money(o.todayBidAmount)) +
    card("Today Bid Amount", money(o.todayBidAmount), "Total earned: " + money(o.totalEarned)) +
    card("Today Win Amount", money(o.todayWinAmount)) +
    card("Today Deposit", money(o.todayDeposit), "Total deposit: " + money(o.totalDeposit)) +
    card("Today Withdraw", money(o.todayWithdraw), "Total withdraw: " + money(o.totalWithdraw)) +
    card("Total Wallet Balance", money(o.totalWalletBalance)) +
    card("Manual Wallet Added", money(o.totalManualWallet)) +
    "</div>" +
    panel(
      "Today Bids on Single Ank",
      '<form id="ankFilter" class="form-grid">' +
        field("Date", dateInput("ankDate")) +
        field("Market Name", selectInput("ankMarket", marketOptions("", true))) +
        field("Market Type", selectInput("ankType", [["", "All"], ["OPEN", "Open"], ["CLOSE", "Close"]])) +
        '<div class="form-actions">' + button("ankSubmit", "GET", "btn primary") + "</div>" +
        "</form>" +
        '<div id="ankGrid" class="cards"></div>'
    );

  const current = todayIso();
  $("ankDate").value = current;
  const loadAnk = async () => {
    const params = new URLSearchParams({
      date: $("ankDate").value,
      market: $("ankMarket").value,
      type: $("ankType").value
    });
    const data = await api("/admin/dashboard/ank-bids?" + params.toString());
    $("ankGrid").innerHTML = data.items
      .map((item) =>
        card("Ank " + item.ank, money(item.totalAmount), "Total bids: " + item.totalBids)
      )
      .join("");
  };
  $("ankFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    loadAnk().catch(showError);
  });
  loadAnk().catch(showError);
}

/* ---------------------------------------------------------------- sliders */

async function loadSliders() {
  const items = await api("/admin/sliders");
  $("content").innerHTML =
    panel(
      "Add slider image",
      '<form id="sliderForm" class="form-grid">' +
        field("Title", textInput("sliderTitle", "", 'placeholder="Festival banner"')) +
        imageField("slider", "") +
        '<div class="form-actions">' +
        '<button class="btn primary" type="submit">Add</button>' +
        "</div></form>"
    ) +
    panel(
      "Slider images",
      '<div class="slider-list">' +
        (items.length === 0
          ? '<p class="muted">No slider images yet.</p>'
          : items
              .map(
                (item) =>
                  '<div class="slider-item"><img src="' + esc(item.image) + '" alt="' + esc(item.title) + '" />' +
                  '<div class="grow"><b>' + esc(item.title || "Untitled") + "</b><div class=\"muted tiny\">" + esc(item.createdAt) + "</div></div>" +
                  '<button class="btn danger small" data-delete-slider="' + esc(item.id) + '">Delete</button></div>'
              )
              .join("")) +
        "</div>"
    );

  bindImageInputs($("content"));
  $("sliderForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await api("/admin/sliders", {
        method: "POST",
        body: { title: $("sliderTitle").value.trim(), image: $("img_slider").value }
      });
      toast("Slider image added.");
      loadSliders();
    } catch (err) {
      toast(err.message, true);
    }
  });
  $("content").querySelectorAll("[data-delete-slider]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this slider image?")) return;
      try {
        await api("/admin/sliders/" + encodeURIComponent(btn.dataset.deleteSlider), { method: "DELETE" });
        toast("Slider image deleted.");
        loadSliders();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* ------------------------------------------------------------------- gifts */

async function loadGifts() {
  const items = await api("/admin/gifts");
  $("content").innerHTML =
    panel(
      "Create gift",
      '<form id="giftForm" class="form-grid">' +
        field("User Limit", numberInput("giftLimit", 10, 'min="1"')) +
        field("Amount", numberInput("giftAmount", 50, 'min="1"')) +
        '<div class="form-actions"><button class="btn primary" type="submit">Submit</button></div>' +
        "</form>"
    ) +
    panel(
      "Gift codes",
      table(
        ["ID", "Limit", "Remaining", "Amount", "Created At", "Status", "Code", "Action"],
        items.map((g) => [
          esc(g.id),
          esc(g.limit),
          esc(g.remaining),
          money(g.amount),
          esc(g.createdAt),
          pill(g.status),
          "<code>" + esc(g.code) + "</code>",
          '<button class="btn small" data-gift-toggle="' + esc(g.id) + '" data-status="' +
            (g.status === "ACTIVE" ? "INACTIVE" : "ACTIVE") + '">' +
            (g.status === "ACTIVE" ? "Disable" : "Enable") +
            '</button> <button class="btn danger small" data-gift-delete="' + esc(g.id) + '">Delete</button>'
        ]),
        "No gift codes yet."
      )
    );

  $("giftForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await api("/admin/gifts", {
        method: "POST",
        body: { userLimit: Number($("giftLimit").value), amount: Number($("giftAmount").value) }
      });
      toast("Gift created.");
      loadGifts();
    } catch (err) {
      toast(err.message, true);
    }
  });
  $("content").querySelectorAll("[data-gift-toggle]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await api("/admin/gifts/" + encodeURIComponent(btn.dataset.giftToggle) + "/status", {
          method: "PATCH",
          body: { status: btn.dataset.status }
        });
        loadGifts();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
  $("content").querySelectorAll("[data-gift-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this gift?")) return;
      try {
        await api("/admin/gifts/" + encodeURIComponent(btn.dataset.giftDelete), { method: "DELETE" });
        loadGifts();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* ----------------------------------------------------------------- profits */

function profitPanel(scope, title) {
  const year = new Date().getFullYear();
  const months = [["all", "All months"]].concat(
    Array.from({ length: 12 }, (_, i) => [String(i + 1), new Date(2000, i, 1).toLocaleString("en-US", { month: "long" })])
  );
  const days = [["all", "All days"]].concat(Array.from({ length: 31 }, (_, i) => [String(i + 1), String(i + 1)]));
  return panel(
    title,
    '<div class="form-grid">' +
      field("Year", numberInput("profitYear_" + scope, year, 'min="2020" max="2100"')) +
      field("Select month", selectInput("profitMonth_" + scope, months)) +
      field("Select day", selectInput("profitDay_" + scope, days)) +
      '<div class="form-actions">' + button("profitGet_" + scope, "Get") + "</div>" +
      "</div>" +
      '<div id="profitResult_' + scope + '" class="cards"></div>'
  );
}

async function loadProfits() {
  $("content").innerHTML =
    profitPanel("markets", "Markets Profit") +
    profitPanel("starline", "StarLine Markets Profit") +
    profitPanel("disawar", "Disawar Markets Profit");
  ["markets", "starline", "disawar"].forEach((scope) => {
    $("profitGet_" + scope).addEventListener("click", async () => {
      try {
        const params = new URLSearchParams({
          type: scope,
          year: $("profitYear_" + scope).value,
          month: $("profitMonth_" + scope).value,
          day: $("profitDay_" + scope).value
        });
        const r = await api("/admin/profits?" + params.toString());
        $("profitResult_" + scope).innerHTML =
          card("Bid Amount", money(r.bidAmount), "Bids: " + r.totalBids) +
          card("Win Amount", money(r.winAmount)) +
          card(r.profit >= 0 ? "Profit" : "Loss", money(Math.abs(r.profit)));
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* ------------------------------------------------------------------- users */

async function loadUsers(searchQuery = "") {
  const items = await api("/admin/users" + (searchQuery ? "?search=" + encodeURIComponent(searchQuery) : ""));
  $("content").innerHTML =
    panel(
      "Users",
      '<form id="userSearch" class="form-grid">' +
        field("Search", textInput("userQuery", "", 'placeholder="Name, phone or member id"')) +
        '<div class="form-actions"><button class="btn primary" type="submit">Search</button></div>' +
        "</form>" +
        table(
          [
            "ID",
            "Name",
            "Phone",
            "Password",
            "Balance",
            "Total Game Amount",
            "Total Win",
            "Total Withdraw",
            "Blocked/Unblocked",
            "Created At",
            "Action"
          ],
          items.map((u) => [
            esc(u.memberId || u.id),
            esc(u.fullName),
            esc(u.phone),
            '<span class="muted">••••••••</span>',
            money(u.walletBalance),
            money(u.totalBidAmount),
            money(u.totalWinAmount || 0),
            money(u.totalWithdraw || 0),
            pill(u.status === "Active" ? "Unblocked" : "Blocked"),
            esc(u.createdAt || u.lastActive || ""),
            '<button class="btn small" data-user-details="' + esc(u.id) + '">Details</button> ' +
              '<button class="btn small" data-user-block="' + esc(u.id) + '" data-status="' +
              (u.status === "Active" ? "Blocked" : "Active") + '">' +
              (u.status === "Active" ? "Block" : "Unblock") +
              "</button> " +
              '<button class="btn small" data-user-credit="' + esc(u.id) + '">+ Balance</button> ' +
              '<button class="btn small" data-user-debit="' + esc(u.id) + '">- Balance</button> ' +
              '<a class="btn small" target="_blank" rel="noopener" href="https://wa.me/' +
              esc(String(u.phone || "").replace(/\D/g, "")) +
              '">WhatsApp</a>'
          ]),
          "No users found."
        )
    );

  $("userQuery").value = searchQuery;
  $("userSearch").addEventListener("submit", (event) => {
    event.preventDefault();
    loadUsers($("userQuery").value.trim()).catch(showError);
  });

  bindUserActions();

  function bindUserActions() {
    $("content").querySelectorAll("[data-user-block]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        try {
          await api("/admin/users/" + encodeURIComponent(btn.dataset.userBlock) + "/status", {
            method: "PATCH",
            body: { status: btn.dataset.status }
          });
          toast("User status updated.");
          loadUsers();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
    $("content").querySelectorAll("[data-user-credit], [data-user-debit]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const isCredit = btn.hasAttribute("data-user-credit");
        const userId = isCredit ? btn.dataset.userCredit : btn.dataset.userDebit;
        const amount = Number(prompt(isCredit ? "Amount to add (₹)" : "Amount to deduct (₹)", "100"));
        if (!amount) return;
        const reason = prompt("Reason for this adjustment", "Manual adjustment");
        if (!reason || reason.trim().length < 3) {
          toast("Enter a reason with at least 3 characters.", true);
          return;
        }
        try {
          await api("/admin/users/" + encodeURIComponent(userId) + "/wallet-adjust", {
            method: "POST",
            body: { direction: isCredit ? "CREDIT" : "DEBIT", amount, reason: reason.trim() }
          });
          toast("Wallet updated.");
          loadUsers();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
    $("content").querySelectorAll("[data-user-details]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        try {
          const d = await api("/admin/users/" + encodeURIComponent(btn.dataset.userDetails) + "/details");
          openModal(
            d.fullName + " • " + d.memberId,
            '<div class="detail-grid">' +
              "<div><b>Phone</b><br>" + esc(d.phone) + "</div>" +
              "<div><b>Email</b><br>" + esc(d.email || "—") + "</div>" +
              "<div><b>Status</b><br>" + esc(d.status) + "</div>" +
              "<div><b>Wallet</b><br>" + money(d.walletBalance) + "</div>" +
              "<div><b>Total Game</b><br>" + money(d.totalBidAmount) + "</div>" +
              "<div><b>Total Win</b><br>" + money(d.totalWinAmount) + "</div>" +
              "<div><b>Total Withdraw</b><br>" + money(d.totalWithdraw) + "</div>" +
              "<div><b>Total Deposit</b><br>" + money(d.totalDeposit) + "</div>" +
              "<div><b>UPI ID</b><br>" + esc(d.upiIdOrPhone || "—") + "</div>" +
              "<div><b>Bank A/C</b><br>" + esc(d.bankAccountNumber || "—") + "</div>" +
              "<div><b>IFSC</b><br>" + esc(d.ifscCode || "—") + "</div>" +
              "<div><b>Created</b><br>" + esc(d.createdAt) + "</div>" +
              "</div>"
          );
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  }
}

/* -------------------------------------------------------- withdraw details */

async function loadWithdrawDetails() {
  const items = await api("/admin/withdraw-details");
  $("content").innerHTML = panel(
    "Withdraw Details",
    table(
      ["ID", "Name", "Phone", "UPI Name", "Account Number", "Account IFSC Code", "UPI ID", "Created At"],
      items.map((u) => [
        esc(u.id),
        esc(u.name),
        esc(u.phone),
        esc(u.upiName),
        esc(u.accountNumber),
        esc(u.ifscCode),
        esc(u.upiId),
        esc(u.createdAt)
      ]),
      "No payout details saved yet."
    )
  );
}

/* ----------------------------------------------------------------- app data */

function appDataInput(type, key, value) {
  if (type === "bool") return checkInput("ad_" + key, Boolean(value), "Enable");
  if (type === "number") return numberInput("ad_" + key, value === undefined || value === null ? 0 : value);
  if (type === "textarea") return '<textarea id="ad_' + key + '" rows="8">' + esc(value || "") + "</textarea>";
  if (type === "image") return imageField(key, value || "");
  if (type === "time") return '<input id="ad_' + key + '" type="time" value="' + esc(value || "") + '" />';
  return textInput("ad_" + key, value || "");
}

async function loadAppData(section) {
  const data = await api("/admin/app-data");
  const key = section === "static" ? "static_data" : section || "gateway";
  const fields = APP_DATA_FIELDS[key];
  if (!fields) {
    navigate("app-data/gateway");
    return;
  }
  const values = data[key] || {};
  $("content").innerHTML =
    '<div class="tabs">' +
    Object.keys(APP_DATA_TITLES)
      .map(
        (s) =>
          '<a class="tab' + (s === key ? " active" : "") + '" href="#/app-data/' +
          (s === "static_data" ? "static" : s) + '">' + esc(APP_DATA_TITLES[s]) + "</a>"
      )
      .join("") +
    "</div>" +
    panel(
      APP_DATA_TITLES[key],
      '<form id="appDataForm" class="form-grid">' +
        fields.map(([name, labelText, type]) => field(labelText, appDataInput(type, name, values[name]))).join("") +
        '<div class="form-actions"><button class="btn primary" type="submit">Save</button></div>' +
        "</form>"
    );
  bindImageInputs($("content"));
  $("appDataForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const body = {};
    fields.forEach(([name, , type]) => {
      if (type === "bool") body[name] = $("ad_" + name).checked;
      else if (type === "number") body[name] = Number($("ad_" + name).value);
      else if (type === "image") body[name] = $("img_" + name) ? $("img_" + name).value : "";
      else body[name] = $("ad_" + name).value;
    });
    try {
      await api("/admin/app-data/" + key, { method: "PUT", body });
      toast(APP_DATA_TITLES[key] + " saved.");
    } catch (err) {
      toast(err.message, true);
    }
  });
}

/* --------------------------------------------------------- website content */

async function loadWebsite() {
  const data = await api("/admin/app-data");
  const values = data.website || {};
  $("content").innerHTML =
    panel(
      "Website Content",
      '<p class="muted tiny">This text shows on royalclubpro.store. In list fields, write one entry per line and separate the two parts with "|". Market names, timings and results come from the Markets page.</p>' +
        '<form id="websiteForm" class="form-grid">' +
        WEBSITE_FIELDS.map(([name, labelText, type]) => {
          const value = values[name] === undefined || values[name] === null ? "" : values[name];
          if (type === "textarea") {
            return field(
              labelText,
              '<textarea id="ws_' + name + '" rows="5">' + esc(value) + "</textarea>"
            );
          }
          return field(labelText, textInput("ws_" + name, value));
        }).join("") +
        '<div class="form-actions"><button class="btn primary" type="submit">Save Website</button>' +
        ' <a class="btn" href="https://royalclubpro.store" target="_blank" rel="noopener">Open Website</a></div>' +
        "</form>"
    );
  $("websiteForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const body = {};
    WEBSITE_FIELDS.forEach(([name]) => {
      body[name] = $("ws_" + name).value;
    });
    try {
      await api("/admin/app-data/website", { method: "PUT", body });
      toast("Website saved. Reload the website to see it.");
    } catch (err) {
      toast(err.message, true);
    }
  });
}

/* ----------------------------------------------------------------- markets */

/* Common satta timings. One tap fills both timing boxes. */
const MARKET_TIMING_PRESETS = [
  ["10:15 AM", "11:15 AM"],
  ["01:00 PM", "02:00 PM"],
  ["02:30 PM", "04:30 PM"],
  ["05:00 PM", "07:00 PM"],
  ["07:30 PM", "09:30 PM"],
  ["09:20 PM", "11:50 PM"]
];

/* The last used market settings come back on the next new market, so the
 * writer does not type the same timings again and again. */
function savedMarketDefaults() {
  try {
    return JSON.parse(localStorage.getItem("rcp_market_defaults") || "{}") || {};
  } catch {
    return {};
  }
}

function marketForm(market) {
  const m = market || {};
  if (!m.id) {
    const saved = savedMarketDefaults();
    ["marketType", "gameStatus", "openTime", "closeTime", "saturdayOpen", "sundayOpen"].forEach((key) => {
      if (m[key] === undefined && saved[key] !== undefined) m[key] = saved[key];
    });
  }
  const others = (state.markets || []).filter((x) => x.id !== m.id);
  return (
    '<form id="marketForm" class="form-grid market-grid">' +
    field("ID", textInput("mkId", m.id || "", "readonly"), "wide") +
    field("Market Name", textInput("mkName", m.marketName || ""), "wide") +
    field("Market Type", selectInput("mkType", [["regular", "Regular"], ["starline", "StarLine"], ["disawar", "Disawar"]], m.marketType || "regular"), "half") +
    field("Game Status", selectInput("mkGameStatus", [["OPEN", "OPEN"], ["CLOSE", "CLOSE"]], m.gameStatus || "OPEN"), "half") +
    field("Game Opened", selectInput("mkOpened", [["yes", "YES"], ["no", "NO"]], m.isOpen ? "yes" : "no"), "half") +
    field(
      "Copy timing from",
      selectInput("mkCopyFrom", [["", "Choose a market"], ...others.map((x) => [x.id, x.marketName])]) +
        '<div class="field-hint">Fills both timings, type and weekend days.</div>',
      "half"
    ) +
    field("Saturday Open", selectInput("mkSat", [["yes", "YES"], ["no", "NO"]], m.saturdayOpen === false ? "no" : "yes"), "half") +
    field("Sunday Open", selectInput("mkSun", [["yes", "YES"], ["no", "NO"]], m.sundayOpen === false ? "no" : "yes"), "half") +
    '<div class="timing-help full">' +
    '<span class="timing-help-title">Quick timing</span>' +
    MARKET_TIMING_PRESETS.map(
      ([open, close]) =>
        '<button type="button" class="chip" data-timing-open="' + esc(open) + '" data-timing-close="' + esc(close) + '">' +
        esc(open) + " – " + esc(close) + "</button>"
    ).join("") +
    "</div>" +
    field("Open Time", timeInput("mkOpenTime", m.openTime || "", 'placeholder="10:20 AM"')) +
    field("Close Time", timeInput("mkCloseTime", m.closeTime || "", 'placeholder="12:00 PM"')) +
    field(
      "Close after",
      selectInput("mkDuration", [["", "Manual"], ["60", "1 hour"], ["90", "1.5 hours"], ["120", "2 hours"], ["150", "2.5 hours"], ["180", "3 hours"], ["240", "4 hours"]]) +
        '<div class="field-hint">Fills the close time from the open time.</div>'
    ) +
    field(
      "Open Result",
      textInput("mkOpenResult", m.openResult || "", 'placeholder="128 or ---" maxlength="3" inputmode="numeric"') +
        '<div class="field-hint">Open pana or open digit.</div>'
    ) +
    field(
      "Close Result",
      textInput("mkCloseResult", m.closeResult || "", 'placeholder="359 or ---" maxlength="3" inputmode="numeric"') +
        '<div class="field-hint">Close pana or close digit.</div>'
    ) +
    field(
      "Jodi (auto)",
      textInput("mkJodi", "", 'readonly placeholder="Auto"') +
        '<div class="field-hint">Open digit + close digit. Saves by itself.</div>'
    ) +
    '<div class="form-actions">' +
    '<button class="btn primary" type="submit">' + (m.id ? "Save Market" : "Create Market") + "</button>" +
    (m.id ? '<button type="button" class="btn" id="marketReset">New Market</button>' : "") +
    "</div></form>"
  );
}

function resultDigit(value) {
  const text = String(value ?? "").trim();
  if (!text || /^-+$/.test(text)) return "";
  const digits = text.replace(/\D/g, "");
  if (!digits) return "";
  if (digits.length === 1) return digits;
  return panaDigit(digits);
}

function bindMarketForm() {
  const form = $("marketForm");
  bindClockInputs(form);

  const syncJodi = () => {
    const open = resultDigit($("mkOpenResult").value);
    const close = resultDigit($("mkCloseResult").value);
    $("mkJodi").value = open && close ? open + close : "";
  };
  syncJodi();
  ["mkOpenResult", "mkCloseResult"].forEach((id) => {
    $(id).addEventListener("input", syncJodi);
  });

  const fillClose = () => {
    const minutes = $("mkDuration").value;
    if (!minutes) return;
    const open = $("mkOpenTime").value.trim();
    if (!open) {
      toast("Write the open time first.", true);
      $("mkOpenTime").focus();
      return;
    }
    $("mkCloseTime").value = addMinutesToClock(open, minutes);
  };
  $("mkDuration").addEventListener("change", fillClose);
  $("mkOpenTime").addEventListener("blur", fillClose);

  form.querySelectorAll("[data-timing-open]").forEach((chip) => {
    chip.addEventListener("click", () => {
      $("mkOpenTime").value = chip.dataset.timingOpen;
      $("mkCloseTime").value = chip.dataset.timingClose;
      $("mkDuration").value = "";
    });
  });

  /* Copy every setting from an existing market, so the writer types less. */
  $("mkCopyFrom").addEventListener("change", () => {
    const source = (state.markets || []).find((x) => x.id === $("mkCopyFrom").value);
    if (!source) return;
    $("mkType").value = source.marketType || "regular";
    $("mkOpenTime").value = source.openTime || "";
    $("mkCloseTime").value = source.closeTime || "";
    $("mkSat").value = source.saturdayOpen === false ? "no" : "yes";
    $("mkSun").value = source.sundayOpen === false ? "no" : "yes";
    $("mkDuration").value = "";
    toast("Timing copied from " + source.marketName + ".");
  });

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const id = $("mkId").value.trim();
    const body = {
      marketName: $("mkName").value.trim(),
      marketType: $("mkType").value,
      gameStatus: $("mkGameStatus").value,
      isOpen: $("mkOpened").value === "yes",
      saturdayOpen: $("mkSat").value === "yes",
      sundayOpen: $("mkSun").value === "yes",
      openTime: normalizeClock($("mkOpenTime").value.trim()),
      closeTime: normalizeClock($("mkCloseTime").value.trim()),
      openResult: $("mkOpenResult").value.trim() || "---",
      closeResult: $("mkCloseResult").value.trim() || "---"
    };
    if (!body.marketName || !body.openTime || !body.closeTime) {
      toast("Enter market name, open time and close time.", true);
      return;
    }
    if (clockToMinutes(body.openTime) === null || clockToMinutes(body.closeTime) === null) {
      toast("Open time and close time must look like 10:20 AM.", true);
      return;
    }
    const badResult = [body.openResult, body.closeResult].find((v) => v !== "---" && !/^\d{1,3}$/.test(v));
    if (badResult !== undefined) {
      toast("Result must be 1 to 3 digits, or leave it empty.", true);
      return;
    }
    try {
      if (id) await api("/admin/markets/" + encodeURIComponent(id), { method: "PATCH", body });
      else await api("/admin/markets", { method: "POST", body });
      try {
        localStorage.setItem(
          "rcp_market_defaults",
          JSON.stringify({
            marketType: body.marketType,
            gameStatus: body.gameStatus,
            openTime: body.openTime,
            closeTime: body.closeTime,
            saturdayOpen: body.saturdayOpen,
            sundayOpen: body.sundayOpen
          })
        );
      } catch {
        /* the form still works without storage */
      }
      toast(id ? "Market saved." : "Market created.");
      state.markets = null;
      state.editingMarketId = "";
      render();
    } catch (err) {
      toast(err.message, true);
    }
  });
  if ($("marketReset")) {
    $("marketReset").addEventListener("click", () => {
      state.editingMarketId = "";
      loadMarketsRoute("markets", state.route.startsWith("starline") ? "starline" : "");
    });
  }
}

async function loadMarketsRoute(sub, type = "") {
  if (sub === "markets") return loadManageMarkets(type);
  if (sub === "results") return loadResults(type);
  if (sub === "predictor") return loadPredictor(type);
  if (sub === "win-history") return loadWinHistory(type);
  if (sub === "digit-bid-load") return loadDigitBidLoad();
  if (sub === "settle-bids") return loadSettleBids();
  if (sub === "charts") return loadChartEditor(type);
  return loadMarketRecords(type);
}

async function loadManageMarkets(type = "") {
  const all = await ensureMarkets();
  const list = all.filter((m) => !type || (m.marketType || "regular") === type);
  const editing = list.find((m) => m.id === state.editingMarketId) || null;
  const label = type === "starline" ? "StarLine Market" : "Market";

  $("content").innerHTML =
    panel(editing ? "Edit " + label + ": " + editing.marketName : "Create New " + label, marketForm(editing || { marketType: type || "regular" })) +
    panel(
      (type === "starline" ? "StarLine " : "") + "Markets (" + list.length + ")",
      '<div class="form-grid" style="margin-bottom:12px">' +
        field("Search", textInput("mkSearch", "", 'placeholder="Market name" autocomplete="off"')) +
        "</div>" +
        '<div id="marketTable"></div>'
    );

  bindMarketForm();

  const renderMarketTable = () => {
    const q = ($("mkSearch")?.value || "").trim().toLowerCase();
    const rows = q ? list.filter((m) => String(m.marketName || "").toLowerCase().includes(q)) : list;
    $("marketTable").innerHTML = table(
      [
        "Market Name",
        "Type",
        "Open Time",
        "Close Time",
        "Game Status",
        "Open Result",
        "Close Result",
        "Sat",
        "Sun",
        "Action"
      ],
      rows.map((m) => [
        esc(m.marketName),
        esc(m.marketType || "regular"),
        esc(m.openTime),
        esc(m.closeTime),
        esc(m.gameStatus || (m.isOpen ? "OPEN" : "CLOSE")),
        esc(m.openResult || "---"),
        esc(m.closeResult || "---"),
        esc(m.saturdayOpen === false ? "NO" : "YES"),
        esc(m.sundayOpen === false ? "NO" : "YES"),
        '<button class="btn small" data-edit-market="' + esc(m.id) + '">Edit</button>'
      ]),
      q ? "No market matches this name." : "No markets yet. Use the form above to create one."
    );
    $("marketTable").querySelectorAll("[data-edit-market]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.editingMarketId = btn.dataset.editMarket;
        loadManageMarkets(type).catch(showError);
      });
    });
  };
  renderMarketTable();
  $("mkSearch").addEventListener("input", renderMarketTable);
}

async function loadMarketRecords(type = "") {
  const markets = await ensureMarkets();
  const list = markets.filter((m) => !type || (m.marketType || "regular") === type);
  $("content").innerHTML =
    panel(
      (type === "starline" ? "StarLine" : "") + " Records",
      '<form id="recordFilter" class="form-grid">' +
        field("Market", selectInput("recMarket", [['', 'All markets']].concat(list.map((m) => [m.marketName, m.marketName])))) +
        field("Date", textInput("recDate", "", 'placeholder="Today if empty"')) +
        field("User", textInput("recUser", "", 'placeholder="Name / phone"')) +
        field("Status", selectInput("recStatus", [["", "All"], ["PLACED", "PLACED"], ["WON", "WON"], ["LOST", "LOST"], ["SETTLED", "SETTLED"]])) +
        '<div class="form-actions"><button class="btn primary" type="submit">GET</button></div>' +
        "</form>" +
        '<div id="recordTable"></div>'
    );

  const loadRecords = async () => {
    const params = new URLSearchParams({
      market: $("recMarket").value,
      date: $("recDate").value.trim(),
      user: $("recUser").value.trim(),
      status: $("recStatus").value
    });
    const bids = await api("/admin/bids?" + params.toString());
    const filtered = bids;
    $("recordTable").innerHTML = table(
      ["ID", "Market Name", "User Phone", "Session", "Number", "Amount", "Win Amount", "Status", "Created At", "Action"],
      filtered.map((b) => [
        esc(b.id),
        esc(b.marketName),
        esc(b.userPhone),
        esc(b.sessionLabel),
        esc(b.numberValue),
        money(b.amount),
        money(b.payoutAmount || 0),
        pill(b.statusLabel),
        esc(b.createdAt || b.dateLabel),
        b.statusLabel === "PLACED"
          ? '<button class="btn small" data-settle="' + esc(b.id) + '" data-outcome="WON">Win</button> ' +
            '<button class="btn small" data-settle="' + esc(b.id) + '" data-outcome="LOST">Loss</button>'
          : '<span class="muted">Settled</span>'
      ]),
      "No bid records found."
    );
    $("recordTable").querySelectorAll("[data-settle]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        if (!confirm("Settle this bid as " + btn.dataset.outcome + "?")) return;
        try {
          await api("/admin/bids/" + encodeURIComponent(btn.dataset.settle) + "/settle", {
            method: "PATCH",
            body: { outcome: btn.dataset.outcome }
          });
          toast("Bid settled.");
          loadRecords();
        } catch (err) {
          toast(err.message, true);
        }
      });
    });
  };
  $("recordFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    loadRecords().catch(showError);
  });
  loadRecords().catch(showError);
}

async function loadChartEditor(type = "") {
  const markets = (await ensureMarkets()).filter((m) => !type || (m.marketType || "regular") === type);
  const options = markets.map((m) => [m.id, m.marketName]);
  $("content").innerHTML =
    panel(
      "Market Chart Rows",
      '<form id="chartForm" class="form-grid">' +
        field("Market", selectInput("chartMarket", options)) +
        field("Rows (one per line: Mon DD=open - jodi - close)", '<textarea id="chartRows" rows="10" placeholder="Dec 09=128 - 49 - 359"></textarea>') +
        '<div class="form-actions"><button class="btn primary" type="submit">Save Chart</button></div>' +
        "</form>"
    ) +
    panel("Bid Records", '<div id="chartRecords"></div>');

  const fillRows = () => {
    const market = markets.find((m) => m.id === $("chartMarket").value);
    $("chartRows").value = (market?.chartRows || []).map(([d, v]) => d + "=" + v).join("\n");
  };
  fillRows();
  $("chartMarket").addEventListener("change", fillRows);
  $("chartForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const rows = $("chartRows")
      .value.split("\n")
      .map((line) => line.trim())
      .filter(Boolean)
      .map((line) => {
        const idx = line.indexOf("=");
        return { dateLabel: line.slice(0, idx).trim(), resultDisplay: line.slice(idx + 1).trim() };
      })
      .filter((r) => r.dateLabel);
    if (rows.length === 0) {
      toast("Add at least one chart row.", true);
      return;
    }
    try {
      await api("/admin/markets/" + encodeURIComponent($("chartMarket").value) + "/charts", {
        method: "PUT",
        body: { rows }
      });
      state.markets = null;
      toast("Chart rows saved.");
    } catch (err) {
      toast(err.message, true);
    }
  });
  $("chartRecords").innerHTML = '<span class="muted">Open Records to see bids for this market.</span>';
}

async function loadResults(type = "") {
  const markets = (await ensureMarkets()).filter((m) => !type || (m.marketType || "regular") === type);
  const history = await api("/admin/results/history");
  $("content").innerHTML =
    panel(
      "Declare Result",
      '<form id="resultForm" class="form-grid">' +
        field("Date", dateInput("rsDate")) +
        field("Market", selectInput("rsMarket", markets.map((m) => [m.id, m.marketName]))) +
        field("Session", selectInput("rsSession", [["OPEN", "Open"], ["CLOSE", "Close"]])) +
        field("Percentage", selectInput("rsPercentage", [["no", "No"], ["yes", "Yes"]])) +
        field(
          "Pana",
          textInput("rsPana", "", 'placeholder="128" maxlength="3" inputmode="numeric"') +
            '<div class="field-hint">3 digits. The digit fills by itself.</div>'
        ) +
        field(
          "Digit (auto)",
          textInput("rsDigit", "", 'placeholder="Auto" maxlength="1" readonly') +
            '<div class="field-hint">Last digit of the pana sum.</div>'
        ) +
        '<label class="check"><input id="rsSettle" type="checkbox" /> Settle bids now</label>' +
        '<div class="form-actions">' +
        '<button class="btn" type="button" id="rsShowWinners">Show Winners</button> ' +
        '<button class="btn primary" type="submit">Save</button>' +
        "</div></form>" +
        '<div id="resultOut"></div>'
    ) +
    panel(
      "Previous Results (" + history.length + ")",
      '<div class="form-grid" style="margin-bottom:12px">' +
        field("Search", textInput("rsHistSearch", "", 'placeholder="Market, pana or digit" autocomplete="off"')) +
        field("Session", selectInput("rsHistSession", [["", "All sessions"], ["OPEN", "Open"], ["CLOSE", "Close"]])) +
        "</div>" +
        '<div id="historyTable"></div>'
    );

  /* The session fills by itself: before the close time it is open, else close. */
  const autoSession = () => {
    const market = markets.find((x) => x.id === $("rsMarket").value);
    if (!market) return;
    const closeMinutes = clockToMinutes(market.closeTime);
    const now = new Date();
    const nowMinutes = now.getHours() * 60 + now.getMinutes();
    $("rsSession").value = closeMinutes === null || nowMinutes < closeMinutes ? "OPEN" : "CLOSE";
  };
  $("rsMarket").addEventListener("change", autoSession);
  autoSession();

  /* preview: true lists the winners and writes nothing. */
  const declare = async (preview = false) => {
    const pana = $("rsPana").value.trim();
    const body = {
      date: $("rsDate").value,
      marketId: $("rsMarket").value,
      session: $("rsSession").value,
      percentage: $("rsPercentage").value,
      pana,
      digit: panaDigit(pana),
      settle: $("rsSettle").checked,
      preview
    };
    if (!body.marketId) throw new Error("Select a market first.");
    if (!/^\d{3}$/.test(pana)) throw new Error("Pana must have exactly 3 digits.");
    return api("/admin/markets/declare-result", { method: "POST", body });
  };

  const fillDigit = () => {
    $("rsDigit").value = panaDigit($("rsPana").value);
  };
  $("rsPana").addEventListener("input", fillDigit);
  fillDigit();

  $("rsShowWinners").addEventListener("click", async () => {
    try {
      const r = await declare(true);
      $("resultOut").innerHTML = panel(
        "Winners Preview • " + r.resultDisplay,
        '<p class="muted tiny">Preview only. Nothing is saved. Check the list, then press Save Result.</p>' +
          table(
            ["Member", "Phone", "Session", "Type", "Number", "Amount", "Win Amount"],
            (r.winners || []).map((w) => [
              esc(w.memberId || w.name),
              esc(w.phone),
              esc(w.session),
              esc(w.gameType),
              esc(w.number),
              money(w.amount),
              money(w.winAmount)
            ]),
            "No winning bids for this number."
          )
      );
      toast("Preview ready. Result is not saved.");
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("resultForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const marketSelect = $("rsMarket");
    const info = {
      market: marketSelect.options[marketSelect.selectedIndex]?.text || "",
      session: $("rsSession").value,
      pana: $("rsPana").value.trim(),
      digit: panaDigit($("rsPana").value)
    };
    try {
      const r = await declare();
      info.display = r.resultDisplay;
      if (r.settle && r.settle.settledCount !== undefined) {
        info.settled = r.settle.settledCount + " / " + r.settle.wonCount + " won";
      }
      showResultNotice(info);
      toast("Result saved.");
      $("rsPana").value = "";
      $("rsDigit").value = "";
      $("resultOut").innerHTML = "";
      state.markets = null;
      loadResults(type);
    } catch (err) {
      toast(err.message, true);
    }
  });

  /* The history table redraws from the full list, so the filter is instant. */
  const renderHistory = () => {
    const q = ($("rsHistSearch")?.value || "").trim().toLowerCase();
    const sessionFilter = $("rsHistSession")?.value || "";
    const list = history.filter((h) => {
      if (sessionFilter && String(h.session || "").toUpperCase() !== sessionFilter) return false;
      if (!q) return true;
      return [h.marketName, h.pana, h.digit, h.declaredBy, h.createdAt]
        .join(" ")
        .toLowerCase()
        .includes(q);
    });
    $("historyTable").innerHTML = table(
      ["Date", "Market", "Session", "Pana", "Digit", "Declared By", "Action"],
      list.map((h) => [
        esc(h.createdAt),
        esc(h.marketName),
        esc(h.session),
        esc(h.pana),
        esc(h.digit),
        esc(h.declaredBy),
        '<button class="btn danger small" data-revert="' + esc(h.id) + '">Revert</button>'
      ]),
      q || sessionFilter ? "No result matches this filter." : "No declared results yet."
    );
    $("historyTable").querySelectorAll("[data-revert]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        if (!confirm("Revert this result? The other session stays as it is. Paid winnings are not taken back.")) return;
        btn.disabled = true;
        try {
          await api("/admin/results/" + encodeURIComponent(btn.dataset.revert) + "/revert", { method: "POST" });
          toast("Result reverted.");
          state.markets = null;
          loadResults(type);
        } catch (err) {
          btn.disabled = false;
          toast(err.message, true);
        }
      });
    });
  };
  renderHistory();
  $("rsHistSearch").addEventListener("input", renderHistory);
  $("rsHistSession").addEventListener("change", renderHistory);
}

async function loadPredictor(type = "") {
  const markets = (await ensureMarkets()).filter((m) => !type || (m.marketType || "regular") === type);
  $("content").innerHTML = panel(
    "Predictor",
    '<form id="predictForm" class="form-grid">' +
      field("Date", dateInput("pdDate")) +
      field("Market", selectInput("pdMarket", markets.map((m) => [m.id, m.marketName]))) +
      field("Session", selectInput("pdSession", [["OPEN", "Open"], ["CLOSE", "Close"]])) +
      field("Pana", textInput("pdPana", "", 'placeholder="128" maxlength="3"')) +
      field("Digit", textInput("pdDigit", "", 'placeholder="5" maxlength="1"')) +
      '<div class="form-actions"><button class="btn primary" type="submit">Predict</button></div>' +
      "</form>" +
      '<div id="predictOut" class="cards"></div>'
  );

  $("predictForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const r = await api("/admin/markets/predict", {
        method: "POST",
        body: {
          marketId: $("pdMarket").value,
          session: $("pdSession").value,
          pana: $("pdPana").value.trim(),
          digit: $("pdDigit").value.trim()
        }
      });
      $("predictOut").innerHTML =
        card("Total Bids", r.totalBids, money(r.bidAmount)) +
        card("Matched Bids", r.matchedBids, money(r.matchedAmount)) +
        card("Payout Exposure", money(r.payoutExposure)) +
        card(r.profitIfThisWins >= 0 ? "Profit If This Wins" : "Loss If This Wins", money(Math.abs(r.profitIfThisWins)));
    } catch (err) {
      toast(err.message, true);
    }
  });
}

async function loadWinHistory(type = "") {
  const items = await api("/admin/win-history?type=" + encodeURIComponent(type === "starline" ? "starline" : ""));
  $("content").innerHTML = panel(
    "Win History",
    table(
      ["ID", "Market Name", "Winner Name", "Session", "Amount", "Number", "Win Amount", "Created At"],
      items.map((w) => [
        esc(w.id),
        esc(w.marketName),
        esc(w.winnerName),
        esc(w.session),
        money(w.amount),
        esc(w.number),
        money(w.winAmount),
        esc(w.createdAt)
      ]),
      "No winning bids yet."
    )
  );
}

const MARKET_RECORD_COLUMNS = [
  ["jodi", "Jodi Digit"],
  ["halfSangamA", "Half Sangam A"],
  ["halfSangamB", "Half Sangam B"],
  ["fullSangam", "Full Sangam"],
  ["singleDigit", "Single Digit"],
  ["singlePana", "Single Pana"],
  ["doublePana", "Double Pana"],
  ["triplePana", "Triple Pana"]
];

/* General Markets Record: one row of totals per game type for a date,
 * a market and a market time. The table can be copied to the clipboard. */
async function loadDigitBidLoad() {
  await ensureMarkets();
  $("content").innerHTML = panel(
    "General Markets Record",
    '<form id="loadForm" class="form-grid">' +
      field("Date", dateInput("dlDate")) +
      field("Market Name", selectInput("dlMarket", marketOptions("", true))) +
      field(
        "Market Time",
        selectInput("dlType", [["", "All"], ["OPEN", "Open"], ["CLOSE", "Close"]]) +
          '<div class="field-hint">Open shows open bids. Close shows close, jodi and sangam bids.</div>'
      ) +
      '<div class="form-actions">' +
        '<button class="btn primary" type="submit">GET</button> ' +
        '<button class="btn" type="button" id="dlCopy">Copy to Clipboard</button>' +
        "</div>" +
      "</form>" +
      '<div id="loadOut"></div>'
  );

  let lastRecord = null;
  const load = async () => {
    const params = new URLSearchParams({
      date: $("dlDate").value,
      market: $("dlMarket").value,
      type: $("dlType").value
    });
    const r = await api("/admin/digit-bid-load?" + params.toString());
    lastRecord = r;
    $("loadOut").innerHTML =
      '<p class="muted tiny">Date ' +
      esc(r.date) +
      " • " +
      esc(r.market) +
      " • " +
      esc(r.marketTime === "ALL" ? "All sessions" : r.marketTime) +
      " • Bids " +
      esc(r.totalBids) +
      " • Total " +
      money(r.totalAmount) +
      "</p>" +
      table(
        ["Sr No."].concat(MARKET_RECORD_COLUMNS.map(([, label]) => label)),
        [["Total."].concat(MARKET_RECORD_COLUMNS.map(([key]) => money(r[key])))],
        "No bids for this date."
      );
  };

  $("dlCopy").addEventListener("click", () => {
    if (!lastRecord) {
      toast("Press GET first.", true);
      return;
    }
    const lines = [
      ["Sr No."].concat(MARKET_RECORD_COLUMNS.map(([, label]) => label)).join("\t"),
      ["Total."].concat(MARKET_RECORD_COLUMNS.map(([key]) => String(Number(lastRecord[key]) || 0))).join("\t")
    ].join("\n");
    const done = () => toast("Record copied to clipboard.");
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(lines).then(done, () => copyWithArea(lines, done));
    } else {
      copyWithArea(lines, done);
    }
  });

  $("loadForm").addEventListener("submit", (event) => {
    event.preventDefault();
    load().catch(showError);
  });
  load().catch(showError);
}

/* Older phone browsers have no clipboard API. The textarea is the fallback. */
function copyWithArea(text, done) {
  const area = document.createElement("textarea");
  area.value = text;
  area.setAttribute("readonly", "readonly");
  area.style.position = "fixed";
  area.style.opacity = "0";
  document.body.appendChild(area);
  area.select();
  try {
    document.execCommand("copy");
    done();
  } catch {
    toast("Copy did not work on this browser.", true);
  } finally {
    area.remove();
  }
}

/* -------------------------------------------------------------- game types */

const GAME_TYPE_LABELS = {
  general: [
    "single_digit",
    "jodi_digit",
    "single_pana",
    "double_pana",
    "triple_pana",
    "half_sangam_a",
    "half_sangam_b",
    "full_sangam"
  ],
  star_line: ["single_digit", "single_pana", "double_pana", "triple_pana"],
  disawar: ["jodi", "andar", "bahar"]
};

async function loadGameTypes() {
  const data = await api("/admin/game-types");
  $("content").innerHTML = Object.keys(GAME_TYPE_LABELS)
    .map((scope) =>
      panel(
        scope === "star_line" ? "Star Line" : scope.charAt(0).toUpperCase() + scope.slice(1),
        '<form id="gt_' + scope + '" class="form-grid">' +
          GAME_TYPE_LABELS[scope]
            .map((key) => field(key.replace(/_/g, " "), numberInput("gt_" + scope + "_" + key, data[scope]?.[key] ?? 0)))
            .join("") +
          '<div class="form-actions"><button class="btn primary" type="submit">Save</button></div></form>'
      )
    )
    .join("");

  Object.keys(GAME_TYPE_LABELS).forEach((scope) => {
    $("gt_" + scope).addEventListener("submit", async (event) => {
      event.preventDefault();
      const multipliers = {};
      GAME_TYPE_LABELS[scope].forEach((key) => {
        multipliers[key] = Number($("gt_" + scope + "_" + key).value);
      });
      try {
        await api("/admin/game-types", { method: "PUT", body: { scope, multipliers } });
        toast("Game type multipliers saved.");
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* -------------------------------------------------------------------- bids */

async function loadBids() {
  await ensureMarkets();
  $("content").innerHTML = panel(
    "All Bids",
    '<form id="bidFilter" class="form-grid">' +
      field("Date", dateInput("bidDate")) +
      field("Market", selectInput("bidMarket", marketOptions("", true))) +
      field("Status", selectInput("bidStatus", [["", "All"], ["PLACED", "Placed"], ["WON", "Won"], ["LOST", "Lost"]])) +
      field("Search", textInput("bidSearch", "", 'placeholder="Name, phone, member ID or bid ID"')) +
      '<div class="form-actions"><button class="btn primary" type="submit">Apply</button></div>' +
      '</form><div id="bidCards" class="cards"></div><div id="bidTable"></div>'
  );
  const load = async () => {
    const params = new URLSearchParams({
      date: $("bidDate").value,
      market: $("bidMarket").value,
      status: $("bidStatus").value,
      search: $("bidSearch").value
    });
    const data = await api("/admin/bids?" + params.toString());
    $("bidCards").innerHTML =
      card("Total Bids", data.summary.totalBids) +
      card("Total Bid Amount", money(data.summary.totalAmount)) +
      card("Total Win Amount", money(data.summary.totalWin));
    $("bidTable").innerHTML = table(
      ["Bid ID", "Member", "Phone", "Market", "Session", "Type", "Number", "Amount", "Status", "Win", "Date"],
      data.items.map((b) => [
        esc(b.id),
        esc(b.name || b.memberId),
        esc(b.phone),
        esc(b.marketName),
        esc(b.session),
        esc(b.gameType),
        esc(b.number),
        money(b.amount),
        pill(b.status),
        money(b.winAmount),
        esc(b.createdAt)
      ]),
      "No bids found."
    );
  };
  $("bidFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    load().catch(showError);
  });
  load().catch(showError);
}

/* ------------------------------------------------------------ transactions */

async function loadTransactions() {
  $("content").innerHTML = panel(
    "Transactions",
    '<form id="txFilter" class="form-grid">' +
      field("Type", selectInput("txType", [["", "All"], ["play", "Play"], ["credit", "Credit"], ["debit", "Debit"]])) +
      field("Search", textInput("txSearch", "", 'placeholder="Name, phone or ID"')) +
      '<div class="form-actions"><button class="btn primary" type="submit">Apply</button></div>' +
      "</form><div id=\"txCards\" class=\"cards\"></div><div id=\"txTable\"></div>"
  );
  const load = async () => {
    const items = await api(
      "/admin/transactions?type=" + encodeURIComponent($("txType").value) + "&search=" + encodeURIComponent($("txSearch").value)
    );
    const sums = items.reduce(
      (acc, t) => {
        const amt = Number(t.transactionAmount) || 0;
        if (t.type === "credit") acc.credit += amt;
        else if (t.type === "play") acc.play += amt;
        else acc.debit += amt;
        return acc;
      },
      { credit: 0, debit: 0, play: 0 }
    );
    $("txCards").innerHTML =
      card("Shown Entries", items.length, "Latest 500") +
      card("Total Credit", money(sums.credit)) +
      card("Total Debit", money(sums.debit)) +
      card("Total Play", money(sums.play));
    $("txTable").innerHTML = table(
      ["ID", "Name", "Phone", "Previous Amount", "Transaction Amount", "Current Amount", "Type", "Details", "Created At"],
      items.map((t) => [
        esc(t.id),
        esc(t.name),
        esc(t.phone),
        money(t.previousAmount),
        money(t.transactionAmount),
        money(t.currentAmount),
        pill(t.type),
        esc(t.details),
        esc(t.createdAt)
      ]),
      "No transactions found."
    );
  };
  $("txFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    load().catch(showError);
  });
  load().catch(showError);
}

/* ----------------------------------------------------------- notifications */

async function loadNotifications() {
  const [campaigns, failed, templates, broadcasts] = await Promise.all([
    api("/admin/campaigns").catch(() => []),
    api("/admin/notification-log?status=failed").catch(() => []),
    api("/admin/notification-templates").catch(() => []),
    api("/admin/notifications").catch(() => [])
  ]);

  $("content").innerHTML =
    panel(
      "New Notification",
      '<form id="notifForm" class="form-grid">' +
        field("Type", selectInput("notifType", [["offer", "Offer"], ["notice", "Notice"]])) +
        field(
          "Title <span id=\"notifTitleCount\" class=\"muted\">0/40</span>",
          '<input id="notifTitle" type="text" maxlength="40" placeholder="Weekend bonus">'
        ) +
        field(
          "Message <span id=\"notifBodyCount\" class=\"muted\">0/120</span>",
          '<textarea id="notifBody" rows="3" maxlength="120" placeholder="₹50 bonus added. Valid till 30 Dec."></textarea>'
        ) +
        field("Image URL (optional)", textInput("notifImage", "")) +
        field("Deep link (optional)", textInput("notifLink", "", 'placeholder="game/12"')) +
        field("Audience",
          '<select id="notifAudience"><option value="all">All users</option>' +
          '<option value="filter">Filter</option></select>') +
        field("Min balance", textInput("notifMinBalance", "0")) +
        field("Active in last (days)", textInput("notifActiveDays", "")) +
        field("Test member id (for a test send)", textInput("notifTestUser", "", 'placeholder="Member user id"')) +
        '<div class="form-actions">' +
          '<button class="btn primary" type="submit">Send now</button>' +
          '<button class="btn secondary" type="button" id="notifDraftBtn">Save draft</button>' +
          '<button class="btn secondary" type="button" id="notifTestBtn">Send test to my device</button>' +
        "</div>" +
        "</form>" +
        '<div class="notif-preview">' +
          '<p class="muted">Tray preview</p>' +
          '<div class="notif-card"><strong id="notifPreviewTitle">Title</strong><p id="notifPreviewBody">Message</p></div>' +
        "</div>"
    ) +
    panel(
      "Campaigns",
      table(
        ["Title", "Type", "Status", "Sent", "Failed", "Created", "Action"],
        campaigns.map((c) => [
          esc(c.title),
          esc(c.type),
          pill(c.status),
          esc(c.sentCount),
          esc(c.failCount),
          esc(c.createdAt),
          '<button class="btn secondary small" data-campaign-test="' + esc(c.id) + '">Test</button> ' +
            (c.status === "draft"
              ? '<button class="btn primary small" data-campaign-send="' + esc(c.id) + '">Send</button>'
              : "")
        ]),
        "No campaigns yet."
      )
    ) +
    panel(
      "Failed pushes",
      table(
        ["Member", "Title", "Error", "Time", "Action"],
        failed.map((f) => [
          esc(f.userName || f.userId || "-"),
          esc(f.title || "-"),
          esc(f.error || "-"),
          esc(f.createdAt),
          '<button class="btn secondary small" data-log-retry="' + esc(f.id) + '">Retry</button>'
        ]),
        "No failed pushes. Good."
      )
    ) +
    panel(
      "Templates",
      '<p class="muted">Change the text here. The app uses the server text, so no app update is needed.</p>' +
        table(
          ["Type", "Title", "Body", "Custom", "Action"],
          templates.map((t) => [
            esc(t.type),
            esc(t.title),
            esc(t.body),
            t.isActive ? "Yes" : "No",
            '<button class="btn secondary small" data-template-edit="' + esc(t.type) + '">Edit</button>'
          ]),
          "No templates found."
        )
    ) +
    panel(
      "Sent broadcasts",
      table(
        ["ID", "Title", "Description", "Created At", "Action"],
        broadcasts.map((n) => [
          esc(n.id),
          esc(n.title),
          esc(n.description),
          esc(n.createdAt),
          '<button class="btn danger small" data-notif-delete="' + esc(n.id) + '">Delete</button>'
        ]),
        "No broadcasts yet."
      )
    );

  const syncPreview = () => {
    const title = $("notifTitle").value.trim();
    const body = $("notifBody").value.trim();
    $("notifTitleCount").textContent = title.length + "/40";
    $("notifBodyCount").textContent = body.length + "/120";
    $("notifPreviewTitle").textContent = title || "Title";
    $("notifPreviewBody").textContent = body || "Message";
  };
  $("notifTitle").addEventListener("input", syncPreview);
  $("notifBody").addEventListener("input", syncPreview);
  syncPreview();

  const readForm = () => {
    const filtered = $("notifAudience").value === "filter";
    return {
      title: $("notifTitle").value.trim(),
      body: $("notifBody").value.trim(),
      type: $("notifType").value,
      imageUrl: $("notifImage").value.trim(),
      deepLink: $("notifLink").value.trim(),
      audience: filtered
        ? {
            min_balance: Number($("notifMinBalance").value) || 0,
            last_active_days: Number($("notifActiveDays").value) || 0
          }
        : {}
    };
  };

  const createCampaign = async () => {
    const form = readForm();
    if (!form.title || !form.body) throw new Error("Enter a title and a message.");
    return api("/admin/campaigns", { method: "POST", body: form });
  };

  $("notifDraftBtn").addEventListener("click", async () => {
    try {
      const saved = await createCampaign();
      toast("Draft saved. " + (saved.audienceCount || 0) + " members match.");
      loadNotifications().catch(showError);
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("notifForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const saved = await createCampaign();
      const reach = saved.audienceCount || 0;
      if (!confirm("This will reach " + reach + " members. Continue?")) return;
      await api("/admin/campaigns/" + encodeURIComponent(saved.id) + "/send", {
        method: "POST",
        body: { confirm: true }
      });
      toast("Campaign sending started. Check the list for progress.");
      loadNotifications().catch(showError);
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("notifTestBtn").addEventListener("click", async () => {
    try {
      const userId = $("notifTestUser").value.trim();
      if (!userId) throw new Error("Enter a member id for the test phone.");
      const saved = await createCampaign();
      const response = await api(
        "/admin/campaigns/" + encodeURIComponent(saved.id) + "/test",
        { method: "POST", body: { userId } }
      );
      toast(response.message || "Test sent.");
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("content").querySelectorAll("[data-campaign-send]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        const stats = await api("/admin/campaigns/" + encodeURIComponent(btn.dataset.campaignSend) + "/stats");
        if (!confirm("This will reach " + (stats.audienceCount || 0) + " members. Continue?")) return;
        await api("/admin/campaigns/" + encodeURIComponent(btn.dataset.campaignSend) + "/send", {
          method: "POST",
          body: { confirm: true }
        });
        toast("Campaign sending started.");
        loadNotifications().catch(showError);
      } catch (err) {
        toast(err.message, true);
      }
    });
  });

  $("content").querySelectorAll("[data-campaign-test]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        const userId = prompt("Member user id for the test phone:");
        if (!userId) return;
        const response = await api(
          "/admin/campaigns/" + encodeURIComponent(btn.dataset.campaignTest) + "/test",
          { method: "POST", body: { userId: userId.trim() } }
        );
        toast(response.message || "Test sent.");
      } catch (err) {
        toast(err.message, true);
      }
    });
  });

  $("content").querySelectorAll("[data-log-retry]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await api("/admin/notification-log/" + encodeURIComponent(btn.dataset.logRetry) + "/retry", { method: "POST" });
        toast("Retry sent.");
        loadNotifications().catch(showError);
      } catch (err) {
        toast(err.message, true);
      }
    });
  });

  $("content").querySelectorAll("[data-template-edit]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const item = templates.find((t) => t.type === btn.dataset.templateEdit);
      if (!item) return;
      const title = prompt("Title (40 characters max, use {amount} and other values):", item.title);
      if (title === null) return;
      const body = prompt("Message (120 characters max):", item.body);
      if (body === null) return;
      try {
        await api("/admin/notification-templates/" + encodeURIComponent(item.type), {
          method: "PUT",
          body: { title, body, isActive: true }
        });
        toast("Template saved.");
        loadNotifications().catch(showError);
      } catch (err) {
        toast(err.message, true);
      }
    });
  });

  $("content").querySelectorAll("[data-notif-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this notification?")) return;
      try {
        await api("/admin/notifications/" + encodeURIComponent(btn.dataset.notifDelete), { method: "DELETE" });
        loadNotifications().catch(showError);
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* ----------------------------------------------------------- push setup */

async function loadPushSetup() {
  const status = await api("/admin/push/settings");
  const line = status.configured
    ? "Push is ready. Source: " + esc(status.source) + ". Project: " + esc(status.projectId) + ". Registered devices: " + esc(status.devices) + "."
    : "Push is not set up yet. Follow the steps below.";
  $("content").innerHTML =
    panel(
      "Push Status",
      '<p class="' + (status.configured ? "ok" : "error") + '">' + line + "</p>" +
        '<p class="muted">Channel: ' + esc(status.channelId || "rcp_top_alerts") + " | Topic: " + esc(status.topic || "royal_club_all") + "</p>" +
        (status.lastError ? '<p class="error">Last error: ' + esc(status.lastError) + "</p>" : "")
    ) +
    panel(
      "Set Up Push (one time)",
      '<p class="muted">1. Open the Firebase console for this project. 2. Go to Project settings, then Service accounts. 3. Click Generate new private key and download the JSON file. 4. Open that file, copy all of its text, and paste it below. 5. Click Save, then click Send Test Push.</p>' +
        '<form id="pushForm" class="form-grid">' +
        field("Firebase project id (optional)", textInput("pushProjectId", status.projectId || "")) +
        field("Service account JSON", '<textarea id="pushJson" rows="8" placeholder="{ &quot;type&quot;: &quot;service_account&quot;, ... }"></textarea>') +
        '<div class="form-actions">' +
        '<button class="btn primary" type="submit">Save</button>' +
        '<button class="btn secondary" type="button" id="pushTestBtn">Send Test Push</button>' +
        "</div>" +
        "</form>" +
        '<p id="pushResult" class="muted"></p>'
    );

  $("pushForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const response = await api("/admin/push/settings", {
        method: "PUT",
        body: { serviceAccountJson: $("pushJson").value.trim(), projectId: $("pushProjectId").value.trim() }
      });
      toast("Push settings saved.");
      const result = response && response.status ? response.status : null;
      if (result) {
        $("pushResult").textContent = result.configured ? "Push is now ready." : "Push is still not ready.";
      }
      loadPushSetup();
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("pushTestBtn").addEventListener("click", async () => {
    try {
      const response = await api("/admin/push/test", { method: "POST" });
      const push = response && response.push;
      const msg = push ? "Sent: " + (push.sent || 0) + ", failed: " + (push.failed || 0) + (push.error ? " (" + push.error + ")" : "") : (response.message || "Done.");
      $("pushResult").textContent = msg;
      toast(msg, !(push && push.ok));
    } catch (err) {
      toast(err.message, true);
    }
  });
}

/* --------------------------------------------------------------- sub admins */

async function loadSubAdmins() {
  const items = await api("/admin/sub-admins");
  $("content").innerHTML =
    panel(
      "Create Sub Admin",
      '<form id="subForm" class="form-grid">' +
        field("Name", textInput("subName", "")) +
        field("Phone", textInput("subPhone", "")) +
        field("Password", '<input id="subPassword" type="password" />') +
        field("Confirm Password", '<input id="subPassword2" type="password" />') +
        '<div class="permissions"><b>Permissions</b><div class="permission-grid">' +
        SUB_ADMIN_PERMISSIONS.map(
          (p) => '<label class="check"><input type="checkbox" class="perm" value="' + esc(p) + '" /> ' + esc(p) + "</label>"
        ).join("") +
        "</div></div>" +
        '<div class="form-actions"><button class="btn primary" type="submit">Create</button></div>' +
        "</form>"
    ) +
    panel(
      "Sub Admins",
      table(
        ["ID", "Name", "Phone", "Blocked", "Permissions", "Action", "Created At"],
        items.map((s) => [
          esc(s.id),
          esc(s.name),
          esc(s.phone),
          s.blocked ? pill("Blocked") : pill("Active"),
          esc((s.permissions || []).join(", ") || "—"),
          '<button class="btn small" data-sub-block="' + esc(s.id) + '" data-blocked="' + (s.blocked ? "no" : "yes") + '">' +
            (s.blocked ? "Unblock" : "Block") +
            '</button> <button class="btn danger small" data-sub-delete="' + esc(s.id) + '">Delete</button>',
          esc(s.createdAt)
        ]),
        "No sub admins yet."
      )
    );

  $("subForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const permissions = Array.from($("content").querySelectorAll(".perm:checked")).map((c) => c.value);
    try {
      await api("/admin/sub-admins", {
        method: "POST",
        body: {
          name: $("subName").value.trim(),
          phone: $("subPhone").value.trim(),
          password: $("subPassword").value,
          confirmPassword: $("subPassword2").value,
          permissions
        }
      });
      toast("Sub admin created.");
      loadSubAdmins();
    } catch (err) {
      toast(err.message, true);
    }
  });
  $("content").querySelectorAll("[data-sub-block]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await api("/admin/sub-admins/" + encodeURIComponent(btn.dataset.subBlock), {
          method: "PATCH",
          body: { blocked: btn.dataset.blocked === "yes" }
        });
        loadSubAdmins();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
  $("content").querySelectorAll("[data-sub-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this sub admin?")) return;
      try {
        await api("/admin/sub-admins/" + encodeURIComponent(btn.dataset.subDelete), { method: "DELETE" });
        loadSubAdmins();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* ------------------------------------------------------- deposits/withdraw */

async function loadFinanceHistory(kind) {
  const isDeposit = kind === "deposits";
  const items = await api("/admin/" + kind + "?status=" + encodeURIComponent(state[isDeposit ? "depositStatus" : "withdrawStatus"] || ""));
  const headers = isDeposit
    ? ["ID", "Member", "Phone", "Amount", "Method", "UTR", "Status", "Created At", "Action"]
    : ["ID", "Member", "Phone", "Amount", "Method", "Destination", "Txn Ref", "Status", "Created At", "Action"];
  const rows = items.map((item) => {
    const action =
      item.status === "PENDING"
        ? '<button class="btn small" data-review="' + esc(item.id) + '" data-kind="' + kind + '" data-action="APPROVE">Approve</button> ' +
          '<button class="btn danger small" data-review="' + esc(item.id) + '" data-kind="' + kind + '" data-action="REJECT">Reject</button>'
        : '<span class="muted">Reviewed</span>';
    const base = [
      esc(item.id),
      esc(item.userName),
      esc(item.userPhone),
      money(item.amount),
      esc(item.method),
      esc(item.status)
    ];
    if (isDeposit) {
      return [base[0], base[1], base[2], base[3], base[4], esc(item.utr || item.referenceCode || "—"), pill(base[5]), esc(item.timestamp), action];
    }
    return [
      base[0],
      base[1],
      base[2],
      base[3],
      base[4],
      esc(item.destination || ""),
      esc(item.txnRef || "—"),
      pill(base[5]),
      esc(item.timestamp),
      action
    ];
  });

  $("content").innerHTML = panel(
    isDeposit ? "Deposit History" : "Withdraw History",
    '<form id="financeFilter" class="form-grid">' +
      field("Status", selectInput("finStatus", [["", "All"], ["PENDING", "Pending"], ["APPROVED", "Approved"], ["REJECTED", "Rejected"], ["CREDITED", "Credited"], ["COMPLETED", "Completed"]], state[isDeposit ? "depositStatus" : "withdrawStatus"] || "")) +
      '<div class="form-actions"><button class="btn primary" type="submit">Apply</button></div>' +
      "</form>" +
      table(headers, rows, "No records found.")
  );

  $("financeFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    state[isDeposit ? "depositStatus" : "withdrawStatus"] = $("finStatus").value;
    loadFinanceHistory(kind).catch(showError);
  });
  $("content").querySelectorAll("[data-review]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const action = btn.dataset.action;
      const isDepositRow = btn.dataset.kind === "deposits";
      const body = { action };
      // A rejection always needs a reason. A withdrawal approval always needs
      // the reference of the money the admin sent. The server checks both too.
      if (action === "REJECT") {
        const reason = (prompt("Rejection reason (5 characters or more):") || "").trim();
        if (reason.length < 5) {
          toast("Write a rejection reason of 5 characters or more.", true);
          return;
        }
        body.adminNote = reason;
      } else if (!isDepositRow) {
        const ref = (prompt("Transfer reference (UTR) of the money you sent:") || "").trim();
        if (ref.length < 4) {
          toast("Transfer reference is required. Nothing changed.", true);
          return;
        }
        body.txnRef = ref;
      } else {
        const utr = (prompt("Bank UTR (optional). Press Cancel to skip:") || "").trim();
        if (utr) body.utr = utr;
      }
      const verb = action === "APPROVE" ? "Approve" : "Reject";
      if (!confirm(verb + " " + btn.dataset.review + "?")) return;
      try {
        await api("/admin/" + btn.dataset.kind + "/" + encodeURIComponent(btn.dataset.review) + "/review", {
          method: "PATCH",
          body
        });
        toast("Request " + action.toLowerCase() + "d.");
        loadFinanceHistory(kind);
        loadOverviewBadges();
      } catch (err) {
        toast(err.message, true);
        loadFinanceHistory(kind);
      }
    });
  });
}

/* --------------------------------------------------------- change password */

function loadChangePassword() {
  $("content").innerHTML = panel(
    "Change Password",
    '<form id="passwordForm" class="form-grid">' +
      field("Current Password", '<input id="pwCurrent" type="password" autocomplete="current-password" />') +
      field("New Password", '<input id="pwNew" type="password" autocomplete="new-password" />') +
      field("Confirm Password", '<input id="pwConfirm" type="password" autocomplete="new-password" />') +
      '<div class="form-actions"><button class="btn primary" type="submit">Save</button></div>' +
      "</form>"
  );
  $("passwordForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const res = await api("/admin/auth/change-password", {
        method: "POST",
        body: {
          currentPassword: $("pwCurrent").value,
          newPassword: $("pwNew").value,
          confirmPassword: $("pwConfirm").value
        }
      });
      toast(res.message || "Password updated.");
      $("passwordForm").reset();
    } catch (err) {
      toast(err.message, true);
    }
  });
}

/* --------------------------------------------------------------- passbook */

async function loadPassbook() {
  $("content").innerHTML = panel(
    "Passbook",
    '<form id="pbFilter" class="form-grid">' +
      field("Transaction Type", textInput("pbType", "", 'placeholder="DEPOSIT, WITHDRAW, BID, WIN"')) +
      field("Search", textInput("pbSearch", "", 'placeholder="Name, phone, title or reference"')) +
      '<div class="form-actions"><button class="btn primary" type="submit">Search</button></div>' +
      "</form>" +
      '<div id="pbSummary" class="cards"></div>' +
      '<div id="pbTable"></div>'
  );

  const load = async () => {
    const items = await api(
      "/admin/passbook?type=" + encodeURIComponent($("pbType").value.trim()) +
        "&search=" + encodeURIComponent($("pbSearch").value.trim())
    );
    const credit = items.filter((i) => !i.isDebit).reduce((s, i) => s + Number(i.amount || 0), 0);
    const debit = items.filter((i) => i.isDebit).reduce((s, i) => s + Number(i.amount || 0), 0);
    $("pbSummary").innerHTML =
      card("Entries", items.length) + card("Total Credit", money(credit)) + card("Total Debit", money(debit));
    $("pbTable").innerHTML = table(
      ["ID", "Member", "Phone", "Title", "Reference", "Category", "Type", "Amount", "Balance After", "Date"],
      items.map((i) => [
        esc(i.id),
        esc(i.userName),
        esc(i.userPhone),
        esc(i.title),
        esc(i.referenceCode || "—"),
        esc(i.categoryLabel || "—"),
        pill(i.transactionType || (i.isDebit ? "DEBIT" : "CREDIT")),
        (i.isDebit ? '<span class="amount-out">- ' : '<span class="amount-in">+ ') + money(i.amount) + "</span>",
        money(i.balanceAfter),
        esc(i.dateTimeLabel)
      ]),
      "No passbook entries found."
    );
  };
  $("pbFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    load().catch(showError);
  });
  load().catch(showError);
}

/* -------------------------------------------------------------- referrals */

async function loadReferrals() {
  const d = await api("/admin/referrals");
  $("content").innerHTML =
    '<div class="cards">' +
    card("Referral System", d.referralEnabled ? "Enabled" : "Disabled") +
    card("Referral Bonus", money(d.referralBonusAmount)) +
    card("Referred Users", d.totalReferredUsers) +
    card("Active Referrers", d.activeReferrersCount) +
    "</div>" +
    panel(
      "Referral Overview",
      (d.referralBannerText ? '<p class="note">' + esc(d.referralBannerText) + "</p>" : "") +
        table(
          ["Referrer Code", "Referrer", "Member ID", "Referred Users", "Last Joined"],
          (d.entries || []).map((e) => [
            "<code>" + esc(e.referrerCode) + "</code>",
            esc(e.referrerName),
            esc(e.referrerMemberId),
            esc(e.referredCount),
            esc(e.latestJoinedAt || "—")
          ]),
          "No referral activity yet."
        )
    );
}

/* -------------------------------------------------------- payment orders */

async function loadPaymentOrders() {
  $("content").innerHTML = panel(
    "Payment Orders",
    '<form id="poFilter" class="form-grid">' +
      field("Status", selectInput("poStatus", [["", "All"], ["PENDING", "Pending"], ["PAID", "Paid"], ["FAILED", "Failed"], ["EXPIRED", "Expired"]])) +
      '<div class="form-actions"><button class="btn primary" type="submit">Apply</button></div>' +
      "</form>" +
      '<div id="poTable"></div>'
  );
  const load = async () => {
    const items = await api("/admin/payment-orders?status=" + encodeURIComponent($("poStatus").value));
    $("poTable").innerHTML = table(
      ["Order ID", "Member", "Phone", "Amount", "Gateway", "Provider", "Status", "Created At", "Paid At"],
      items.map((o) => [
        esc(o.id),
        esc(o.userName),
        esc(o.userPhone),
        money(o.amount),
        esc(o.gatewayLabel || "—"),
        esc(o.provider),
        pill(o.status),
        esc(o.createdAt),
        esc(o.paidAt || "—")
      ]),
      "No payment orders found."
    );
  };
  $("poFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    load().catch(showError);
  });
  load().catch(showError);
}

/* ------------------------------------------------------ payment gateways */

async function loadPaymentGateways() {
  let items = [];
  let loadError = "";
  try {
    items = (await api("/admin/payment-gateways")) || [];
  } catch (err) {
    loadError = err && err.message ? err.message : "Failed to load gateways.";
  }
  $("content").innerHTML =
    panel(
      "Connect Payment Gateway",
      '<form id="gatewayForm" class="form-grid">' +
        field("Gateway Name", textInput("gwLabel", "", 'placeholder="Main UPI" maxlength="80"')) +
        field("Provider", selectInput("gwProvider", [["UPI_STATIC", "UPI Static (manual QR)"], ["PAY0", "Pay0 (pay0.shop)"], ["RAZORPAY", "Razorpay"], ["CASHFREE", "Cashfree"], ["PAYTM", "Paytm"]])) +
        field("Merchant Name", textInput("gwMerchant", "")) +
        '<div id="gwUpiWrap">' + field("Merchant UPI ID", textInput("gwUpi", "", 'placeholder="name@bank"')) + '</div>' +
        field("Key ID", textInput("gwKeyId", "", 'placeholder="Pay0: API key (user_token)"')) +
        field("Key Secret", '<input id="gwKeySecret" type="password" autocomplete="off" placeholder="Pay0: Secret key" />') +
        field("Webhook Secret", '<input id="gwWebhookSecret" type="password" autocomplete="off" placeholder="Pay0: secret used for the hash" />') +
        field("Sort Order", numberInput("gwSort", 0)) +
        field("Status", checkInput("gwActive", true, "Active")) +
        '<div class="form-actions"><button class="btn primary" type="submit">Connect Gateway</button></div>' +
        "</form>" +
        '<p class="field-hint">UPI Static needs only the merchant UPI ID. Pay0 needs the API key (user_token) and the Secret key; the merchant UPI ID can stay empty. Other providers need a Key ID and Key Secret.</p>' + '<p class="field-hint">Pay0 webhook URL: <code>https://api.royalclubpro.store/payments/webhook/pay0</code></p>'
    ) +
    panel(
      "Connected Gateways",
      table(
        ["ID", "Name", "Provider", "Merchant", "UPI ID", "Active", "Sort", "Created At", "Action"],
        items.map((g) => [
          esc(g.id),
          esc(g.label),
          esc(g.provider),
          esc(g.merchantName || "—"),
          esc(g.upiId || "—"),
          pill(g.isActive ? "Active" : "Inactive"),
          esc(g.sortOrder),
          esc(g.createdAt),
          '<button class="btn small" data-gw-toggle="' + esc(g.id) + '" data-active="' + (g.isActive ? "no" : "yes") + '">' +
            (g.isActive ? "Disable" : "Enable") +
            '</button> <button class="btn danger small" data-gw-delete="' + esc(g.id) + '">Delete</button>'
        ]),
        "No gateway connected yet."
      )
    ) + (loadError ? '<p class="field-hint" style="color:#c00">Error loading gateways: ' + esc(loadError) + '</p>' : "");

  function toggleGatewayFields() {
    const wrap = $("gwUpiWrap");
    if (wrap) wrap.style.display = $("gwProvider").value === "PAY0" ? "none" : "";
  }
  $("gwProvider").addEventListener("change", toggleGatewayFields);
  toggleGatewayFields();

  $("gatewayForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await api("/admin/payment-gateways", {
        method: "POST",
        body: {
          label: $("gwLabel").value.trim(),
          provider: $("gwProvider").value,
          merchantName: $("gwMerchant").value.trim(),
          upiId: $("gwUpi").value.trim(),
          keyId: $("gwKeyId").value.trim(),
          keySecret: $("gwKeySecret").value,
          webhookSecret: $("gwWebhookSecret").value,
          sortOrder: Number($("gwSort").value) || 0,
          isActive: $("gwActive").checked
        }
      });
      toast("Payment gateway connected.");
      loadPaymentGateways();
    } catch (err) {
      toast(err.message, true);
    }
  });
  $("content").querySelectorAll("[data-gw-toggle]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await api("/admin/payment-gateways/" + encodeURIComponent(btn.dataset.gwToggle), {
          method: "PATCH",
          body: { isActive: btn.dataset.active === "yes" }
        });
        toast("Gateway status updated.");
        loadPaymentGateways();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
  $("content").querySelectorAll("[data-gw-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this payment gateway?")) return;
      try {
        await api("/admin/payment-gateways/" + encodeURIComponent(btn.dataset.gwDelete), { method: "DELETE" });
        toast("Payment gateway removed.");
        loadPaymentGateways();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* ---------------------------------------------------------- announcements */

async function loadAnnouncements() {
  const items = await api("/admin/announcements");
  $("content").innerHTML =
    panel(
      "Publish Announcement",
      '<form id="annForm" class="form-grid">' +
        field("Title", textInput("annTitle", "")) +
        field("Badge", textInput("annBadge", "ADMIN", 'maxlength="20"')) +
        field("Summary", '<textarea id="annSummary" rows="4" placeholder="Short announcement text"></textarea>') +
        '<div class="form-actions"><button class="btn primary" type="submit">Publish and Push</button></div>' +
        "</form>"
    ) +
    panel(
      "Announcements",
      table(
        ["Title", "Summary", "Badge", "Pinned", "Created At", "Action"],
        items.map((a) => [
          esc(a.title),
          esc(a.summary),
          pill(a.badge),
          a.isPinned ? pill("Pinned") : '<span class="muted">No</span>',
          esc(a.timestamp),
          '<button class="btn small" data-ann-pin="' + esc(a.id) + '" data-pinned="' + (a.isPinned ? "no" : "yes") + '">' +
            (a.isPinned ? "Unpin" : "Pin") +
            '</button> <button class="btn danger small" data-ann-delete="' + esc(a.id) + '">Delete</button>'
        ]),
        "No announcements yet."
      )
    );

  $("annForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const res = await api("/admin/announcements", {
        method: "POST",
        body: {
          title: $("annTitle").value.trim(),
          summary: $("annSummary").value.trim(),
          badge: $("annBadge").value.trim() || "ADMIN"
        }
      });
      const push = res && res.push;
      toast(push ? "Announcement published. Push sent: " + (push.sent || 0) + "." : "Announcement published.", Boolean(push && !push.ok));
      loadAnnouncements();
    } catch (err) {
      toast(err.message, true);
    }
  });
  $("content").querySelectorAll("[data-ann-pin]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await api("/admin/announcements/" + encodeURIComponent(btn.dataset.annPin), {
          method: "PATCH",
          body: { isPinned: btn.dataset.pinned === "yes" }
        });
        loadAnnouncements();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
  $("content").querySelectorAll("[data-ann-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this announcement?")) return;
      try {
        await api("/admin/announcements/" + encodeURIComponent(btn.dataset.annDelete), { method: "DELETE" });
        toast("Announcement removed.");
        loadAnnouncements();
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
}

/* ---------------------------------------------------------- support chat */

const chatDesk = {
  threads: [],
  filter: "OPEN",
  query: "",
  activeId: "",
  timer: null,
  attachment: null
};

const CHAT_STATUS_LABELS = {
  OPEN: "Open",
  IN_PROGRESS: "In progress",
  RESOLVED: "Closed"
};

const CHAT_KIND_LABELS = { IMAGE: "Photo", VIDEO: "Video", AUDIO: "Audio" };

function stopChatPolling() {
  if (chatDesk.timer) {
    clearInterval(chatDesk.timer);
    chatDesk.timer = null;
  }
}

function chatInitials(name) {
  const parts = String(name || "Member").trim().split(/\s+/).slice(0, 2);
  const text = parts.map((part) => part.charAt(0)).join("").toUpperCase();
  return text || "M";
}

function chatAttachmentHtml(attachment) {
  if (!attachment) return "";
  const url = /^https?:/i.test(attachment.url) ? attachment.url : API_BASE + attachment.url;
  if (attachment.kind === "IMAGE") {
    return (
      '<a class="chat-photo" href="' + esc(url) + '" target="_blank" rel="noopener">' +
      '<img src="' + esc(url) + '" alt="Chat photo" loading="lazy" />' +
      "</a>"
    );
  }
  const isVideo = attachment.kind === "VIDEO";
  return (
    '<a class="chat-file" href="' + esc(url) + '" target="_blank" rel="noopener">' +
    (isVideo ? "Open video" : "Open audio") +
    (attachment.fileName ? " • " + esc(attachment.fileName) : "") +
    "</a>"
  );
}

function chatBubbleHtml(message) {
  const isAdmin = String(message.sender || "").toUpperCase() === "ADMIN";
  const name = isAdmin ? message.senderName || "Support Team" : message.senderName || "Member";
  return (
    '<div class="chat-msg ' + (isAdmin ? "out" : "in") + '">' +
      '<div class="chat-bubble">' +
      (isAdmin ? "" : '<div class="chat-sender">' + esc(name) + "</div>") +
      (message.body ? '<div class="chat-text">' + esc(message.body) + "</div>" : "") +
      chatAttachmentHtml(message.attachment) +
      '<div class="chat-meta">' + esc(message.createdAt || "") + (isAdmin ? "  ✓✓" : "") + "</div>" +
      "</div>" +
      "</div>"
  );
}

function readFileAsBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const text = String(reader.result || "");
      resolve(text.slice(text.indexOf(",") + 1));
    };
    reader.onerror = () => reject(new Error("Could not read the selected file."));
    reader.readAsDataURL(file);
  });
}

function chatFileKind(file) {
  const mime = String((file && file.type) || "");
  if (mime.startsWith("image/")) return "IMAGE";
  if (mime.startsWith("video/")) return "VIDEO";
  if (mime.startsWith("audio/")) return "AUDIO";
  return "";
}

function visibleChatThreads() {
  const query = chatDesk.query.trim().toLowerCase();
  return chatDesk.threads.filter((thread) => {
    if (chatDesk.filter === "OPEN" && thread.status === "RESOLVED") return false;
    if (chatDesk.filter === "RESOLVED" && thread.status !== "RESOLVED") return false;
    if (!query) return true;
    return [thread.userName, thread.userPhone, thread.reason, thread.category, thread.id]
      .join(" ")
      .toLowerCase()
      .includes(query);
  });
}

function chatThreadHtml(thread) {
  const unread = Number(thread.adminUnread || 0);
  const preview = String(thread.lastMessage || "").trim() || thread.category || "";
  return (
    '<button type="button" class="chat-thread' + (thread.id === chatDesk.activeId ? " active" : "") + '" data-chat-thread="' + esc(thread.id) + '">' +
    '<span class="chat-avatar">' + esc(chatInitials(thread.userName)) + "</span>" +
    '<span class="chat-thread-body">' +
    '<span class="chat-thread-top"><b>' + esc(thread.userName || "Member") + "</b>" +
    "<i>" + esc(thread.lastMessageAt || "") + "</i></span>" +
    '<span class="chat-thread-sub">' + esc(preview.slice(0, 64)) + "</span>" +
    '<span class="chat-thread-tags"><span class="chat-tag">' + esc(thread.reason || thread.category || "Support") + "</span>" +
    (thread.status === "RESOLVED"
      ? '<span class="chat-tag done">Closed</span>'
      : '<span class="chat-tag open">Open</span>') +
    (unread > 0 ? '<span class="chat-unread">' + unread + "</span>" : "") +
    "</span></span></button>"
  );
}

function renderChatThreads() {
  const box = $("chatThreadList");
  if (!box) return;
  const list = visibleChatThreads();
  box.innerHTML = list.length
    ? list.map(chatThreadHtml).join("")
    : '<p class="chat-empty-small">' +
      (chatDesk.filter === "RESOLVED" ? "No closed chats yet." : "No chats yet.") +
      "</p>";
  box.querySelectorAll("[data-chat-thread]").forEach((btn) => {
    btn.addEventListener("click", () => {
      if (btn.dataset.chatThread) openChatThread(btn.dataset.chatThread);
    });
  });
  const count = $("chatOpenCount");
  if (count) {
    const openCount = chatDesk.threads.filter((thread) => thread.status !== "RESOLVED").length;
    count.textContent = openCount + (openCount === 1 ? " open chat" : " open chats");
  }
}

function chatEmptyPaneHtml() {
  return (
    '<div class="chat-empty">' +
    '<div class="chat-empty-icon">💬</div>' +
    "<h3>Select a chat</h3>" +
    '<p class="muted">Pick a member chat on the left. Reply with text, a photo, a video or an audio note.</p>' +
    "</div>"
  );
}

function scrollChatToEnd() {
  const box = $("chatMessages");
  if (box) box.scrollTop = box.scrollHeight;
}

function renderChatAttachmentPreview() {
  const box = $("chatAttachPreview");
  if (!box) return;
  const pending = chatDesk.attachment;
  if (!pending) {
    box.hidden = true;
    box.innerHTML = "";
    return;
  }
  box.hidden = false;
  box.innerHTML =
    '<span class="chat-attach-chip"><b>' + esc(CHAT_KIND_LABELS[pending.kind] || "File") + "</b>" +
    esc(pending.file.name) +
    "</span>" +
    '<button type="button" class="chat-attach-clear" id="chatAttachClear" aria-label="Remove attachment">×</button>';
  $("chatAttachClear").addEventListener("click", () => {
    chatDesk.attachment = null;
    renderChatAttachmentPreview();
  });
}

async function loadSupportTickets() {
  stopChatPolling();
  chatDesk.activeId = "";
  chatDesk.attachment = null;
  chatDesk.query = "";
  chatDesk.threads = await api("/admin/support/chats");
  $("content").innerHTML = panel(
    "Support Chat",
    '<div class="chat-desk" id="chatDesk">' +
    '<aside class="chat-list">' +
    '<div class="chat-list-head">' +
    '<div><h3>Live chats</h3><span id="chatOpenCount" class="muted tiny"></span></div>' +
    '<button type="button" class="btn small" id="chatRefresh">Refresh</button>' +
    "</div>" +
    '<input id="chatSearch" class="chat-search" type="search" placeholder="Search name, phone or reason" autocomplete="off" />' +
    '<div class="chat-filters">' +
    '<button type="button" class="chat-filter active" data-chat-filter="OPEN">Open</button>' +
    '<button type="button" class="chat-filter" data-chat-filter="RESOLVED">Closed</button>' +
    '<button type="button" class="chat-filter" data-chat-filter="ALL">All</button>' +
    "</div>" +
    '<div class="chat-threads" id="chatThreadList"></div>' +
    "</aside>" +
    '<section class="chat-pane" id="chatPane">' + chatEmptyPaneHtml() + "</section>" +
    "</div>"
  );

  $("chatRefresh").addEventListener("click", () => {
    Promise.resolve(loadSupportTickets()).catch(showError);
  });
  $("chatSearch").addEventListener("input", () => {
    chatDesk.query = $("chatSearch").value;
    renderChatThreads();
  });
  $("content").querySelectorAll("[data-chat-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      chatDesk.filter = btn.dataset.chatFilter;
      $("content").querySelectorAll("[data-chat-filter]").forEach((node) => {
        node.classList.toggle("active", node === btn);
      });
      renderChatThreads();
    });
  });

  renderChatThreads();
  const first = visibleChatThreads()[0];
  if (first) openChatThread(first.id);
}

async function openChatThread(threadId) {
  stopChatPolling();
  chatDesk.activeId = threadId;
  chatDesk.attachment = null;
  const desk = $("chatDesk");
  if (desk) desk.classList.add("has-active");
  renderChatThreads();
  $("chatPane").innerHTML = '<div class="chat-empty"><span class="muted">Loading chat…</span></div>';
  try {
    const thread = await api("/admin/support/chats/" + encodeURIComponent(threadId));
    renderChatPane(thread);
    startChatPolling(threadId);
    refreshChatListQuietly();
  } catch (err) {
    toast(err.message, true);
  }
}

function renderChatPane(thread) {
  const closed = thread.status === "RESOLVED";
  $("chatPane").innerHTML =
    '<div class="chat-pane-head">' +
    '<button type="button" class="chat-back" id="chatBack" aria-label="Back to chats">‹</button>' +
    '<span class="chat-avatar big">' + esc(chatInitials(thread.userName)) + "</span>" +
    '<div class="chat-pane-who">' +
    "<b>" + esc(thread.userName || "Member") + "</b>" +
    '<span class="muted tiny">' + esc(thread.userPhone || "") + " • " +
    esc(CHAT_STATUS_LABELS[thread.status] || thread.status) + "</span>" +
    "</div>" +
    (closed ? "" : '<button type="button" class="btn small" id="chatClose">Close chat</button>') +
    "</div>" +
    '<div class="chat-ticket">' +
    "<span><b>Problem</b> " + esc(thread.category || "—") + "</span>" +
    "<span><b>Reason</b> " + esc(thread.reason || "—") + "</span>" +
    "<span><b>Chat ID</b> " + esc(thread.id) + "</span>" +
    "</div>" +
    '<div class="chat-messages" id="chatMessages">' +
    ((thread.messages || []).map(chatBubbleHtml).join("") ||
      '<p class="chat-empty-small">No messages yet.</p>') +
    "</div>" +
    (closed
      ? '<div class="chat-closed">This chat is closed. The member can start a new chat.</div>'
      : '<div class="chat-composer">' +
      '<input id="chatFile" type="file" accept="image/*,video/*,audio/*" hidden />' +
      '<button type="button" class="chat-round" id="chatAttach" title="Attach photo, video or audio">+</button>' +
      '<div class="chat-input-wrap">' +
      '<div class="chat-attach-preview" id="chatAttachPreview" hidden></div>' +
      '<textarea id="chatReply" rows="1" placeholder="Message"></textarea>' +
      "</div>" +
      '<button type="button" class="chat-round send" id="chatSend" title="Send reply">➤</button>' +
      "</div>");

  scrollChatToEnd();
  $("chatBack").addEventListener("click", backToChatList);
  if (closed) return;

  $("chatClose").addEventListener("click", () => closeChatThread(thread.id));
  $("chatAttach").addEventListener("click", () => $("chatFile").click());
  $("chatFile").addEventListener("change", () => {
    const file = $("chatFile").files && $("chatFile").files[0];
    if (!file) return;
    if (file.size > 6 * 1024 * 1024) {
      toast("The file is larger than 6 MB.", true);
      $("chatFile").value = "";
      return;
    }
    const kind = chatFileKind(file);
    if (!kind) {
      toast("Choose an image, a video or an audio file.", true);
      $("chatFile").value = "";
      return;
    }
    chatDesk.attachment = { file, kind };
    renderChatAttachmentPreview();
    $("chatFile").value = "";
  });
  $("chatSend").addEventListener("click", () => sendChatReply(thread.id));
  $("chatReply").addEventListener("keydown", (event) => {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      sendChatReply(thread.id);
    }
  });
  $("chatReply").focus();
}

async function sendChatReply(threadId) {
  const input = $("chatReply");
  const sendBtn = $("chatSend");
  if (!input || !sendBtn || sendBtn.disabled) return;
  const body = input.value.trim();
  const pending = chatDesk.attachment;
  if (!body && !pending) {
    toast("Write a message or attach a file.", true);
    return;
  }
  sendBtn.disabled = true;
  try {
    let attachment = null;
    if (pending) {
      attachment = {
        kind: pending.kind,
        mime: pending.file.type || "",
        fileName: pending.file.name,
        dataBase64: await readFileAsBase64(pending.file)
      };
    }
    await api("/admin/support/chats/" + encodeURIComponent(threadId) + "/messages", {
      method: "POST",
      body: { body, attachment }
    });
    chatDesk.attachment = null;
    input.value = "";
    renderChatAttachmentPreview();
    await refreshChatMessages(threadId);
    refreshChatListQuietly();
  } catch (err) {
    toast(err.message, true);
  } finally {
    sendBtn.disabled = false;
    input.focus();
  }
}

async function refreshChatMessages(threadId) {
  const box = $("chatMessages");
  if (!box) return;
  const thread = await api("/admin/support/chats/" + encodeURIComponent(threadId));
  if (chatDesk.activeId !== threadId) return;
  box.innerHTML =
    (thread.messages || []).map(chatBubbleHtml).join("") ||
    '<p class="chat-empty-small">No messages yet.</p>';
  scrollChatToEnd();
}

async function refreshChatListQuietly() {
  try {
    chatDesk.threads = await api("/admin/support/chats");
    renderChatThreads();
  } catch {
    /* keep the list that is already on screen */
  }
}

function startChatPolling(threadId) {
  stopChatPolling();
  chatDesk.timer = setInterval(() => {
    if (document.visibilityState !== "visible") return;
    if (chatDesk.activeId !== threadId) return;
    refreshChatMessages(threadId).catch(() => {});
    refreshChatListQuietly();
  }, 8000);
}

async function closeChatThread(threadId) {
  if (!window.confirm("Close this chat? The member can start a new chat.")) return;
  try {
    await api("/admin/support/chats/" + encodeURIComponent(threadId) + "/close", {
      method: "POST",
      body: {}
    });
    toast("Chat closed.");
    stopChatPolling();
    await loadSupportTickets();
  } catch (err) {
    toast(err.message, true);
  }
}

function backToChatList() {
  stopChatPolling();
  chatDesk.activeId = "";
  chatDesk.attachment = null;
  const desk = $("chatDesk");
  if (desk) desk.classList.remove("has-active");
  const pane = $("chatPane");
  if (pane) pane.innerHTML = chatEmptyPaneHtml();
  renderChatThreads();
}

/* ------------------------------------------------------------- audit logs */

async function loadAuditLogs() {
  const items = await api("/admin/audit-logs");
  $("content").innerHTML = panel(
    "Admin Audit Logs",
    '<form id="auditFilter" class="form-grid">' +
      field("Search", textInput("auditQuery", "", 'placeholder="Actor, action or target"')) +
      '<div class="form-actions"><button class="btn primary" type="submit">Search</button></div>' +
      "</form>" +
      '<div id="auditTable"></div>'
  );
  const draw = () => {
    const q = $("auditQuery").value.trim().toLowerCase();
    const list = items.filter(
      (i) => !q || [i.actor, i.action, i.target].join(" ").toLowerCase().includes(q)
    );
    $("auditTable").innerHTML = table(
      ["Timestamp", "Actor", "Action", "Target"],
      list.map((i) => [esc(i.timestamp), esc(i.actor), esc(i.action), esc(i.target)]),
      "No audit logs found."
    );
  };
  $("auditFilter").addEventListener("submit", (event) => {
    event.preventDefault();
    draw();
  });
  draw();
}

/* ------------------------------------------------------------ settle bids */

async function loadSettleBids() {
  const markets = await ensureMarkets();
  $("content").innerHTML = panel(
    "Settle Market Bids",
    '<form id="settleForm" class="form-grid">' +
      field("Market", selectInput("stMarket", markets.map((m) => [m.id, m.marketName]))) +
      field("Session", selectInput("stSession", [["ALL", "All sessions"], ["OPEN", "Open"], ["CLOSE", "Close"]])) +
      field("Open Panna", textInput("stOpenPanna", "", 'placeholder="128" maxlength="3" inputmode="numeric"')) +
      field("Jodi (auto)", textInput("stJodi", "", 'placeholder="Auto" maxlength="2" inputmode="numeric"')) +
      field("Close Panna", textInput("stClosePanna", "", 'placeholder="359" maxlength="3" inputmode="numeric"')) +
      '<div class="form-actions">' + button("stSubmit", "Settle Bids", "btn primary") + "</div>" +
      "</form>" +
      '<p class="note">Enter the result numbers for this market. The jodi fills by itself from the two pannas. Bids that need a missing number stay pending and can be settled later.</p>' +
      '<div id="settleOut" class="cards"></div>'
  );

  const syncSettleJodi = () => {
    const open = panaDigit($("stOpenPanna").value);
    const close = panaDigit($("stClosePanna").value);
    if (open && close) $("stJodi").value = open + close;
    else if (!$("stJodi").dataset.manual) $("stJodi").value = "";
  };
  ["stOpenPanna", "stClosePanna"].forEach((id) => $(id).addEventListener("input", syncSettleJodi));
  $("stJodi").addEventListener("input", () => {
    $("stJodi").dataset.manual = "1";
  });

  $("stSubmit").addEventListener("click", async (event) => {
    event.preventDefault();
    const marketId = $("stMarket").value;
    if (!marketId) {
      toast("Select a market.", true);
      return;
    }
    const body = {
      session: $("stSession").value,
      openPanna: $("stOpenPanna").value.trim(),
      jodi: $("stJodi").value.trim(),
      closePanna: $("stClosePanna").value.trim()
    };
    if (!body.openPanna && !body.jodi && !body.closePanna) {
      toast("Enter Open Panna, Jodi or Close Panna.", true);
      return;
    }
    if (!confirm("Settle the bids of this market now?")) return;
    try {
      const r = await api("/admin/markets/" + encodeURIComponent(marketId) + "/settle-bids", {
        method: "POST",
        body
      });
      $("settleOut").innerHTML =
        card("Settled Bids", r.settledCount) +
        card("Won", r.wonCount) +
        card("Lost", r.lostCount) +
        card("Pending / Skipped", r.skippedCount || 0) +
        card("Total Payout", money(r.totalPayout));
      toast("Bids settled. Won " + r.wonCount + ", lost " + r.lostCount + ".");
    } catch (err) {
      toast(err.message, true);
    }
  });
}

/* -------------------------------------------------------------------- boot */

function setNavOpen(open) {
  const sidebar = $("sidebar");
  if (sidebar) sidebar.classList.toggle("open", !!open);
  document.body.classList.toggle("nav-open", !!open);
}

function boot() {
  $("loginForm").addEventListener("submit", signIn);
  $("navSearch").addEventListener("input", () => {
    state.navQuery = $("navSearch").value;
    renderNav();
  });
  $("menuBtn").addEventListener("click", () => {
    setNavOpen(!$("sidebar").classList.contains("open"));
  });
  const navBackdrop = document.createElement("div");
  navBackdrop.className = "nav-backdrop";
  navBackdrop.addEventListener("click", () => setNavOpen(false));
  document.body.appendChild(navBackdrop);
  window.addEventListener("keydown", (event) => {
    if (event.key === "Escape") setNavOpen(false);
  });
  $("logoutBtn").addEventListener("click", () => signOut(false));
  $("refreshBtn").addEventListener("click", () => {
    state.markets = null;
    render();
  });
  $("modalClose").addEventListener("click", closeModal);
  $("modal").addEventListener("click", (event) => {
    if (event.target === $("modal")) closeModal();
  });
  window.addEventListener("hashchange", renderFromHash);

  $("forgotLink").addEventListener("click", (event) => {
    event.preventDefault();
    $("loginForm").hidden = true;
    $("forgotPanel").hidden = false;
  });
  $("backToLogin").addEventListener("click", (event) => {
    event.preventDefault();
    $("forgotPanel").hidden = true;
    $("loginForm").hidden = false;
  });
  $("forgotSend").addEventListener("click", async () => {
    const errorBox = $("forgotError");
    errorBox.hidden = true;
    try {
      const res = await api("/admin/auth/forgot-password", {
        method: "POST",
        body: { adminEmail: $("forgotLogin").value.trim() }
      });
      const note = $("forgotCodeNote");
      note.hidden = false;
      note.textContent = res.resetCode
        ? res.message + " Reset code: " + res.resetCode
        : res.message;
    } catch (err) {
      errorBox.textContent = err.message;
      errorBox.hidden = false;
    }
  });
  $("resetSubmit").addEventListener("click", async () => {
    const errorBox = $("forgotError");
    errorBox.hidden = true;
    try {
      const res = await api("/admin/auth/reset-password", {
        method: "POST",
        body: {
          adminEmail: $("forgotLogin").value.trim(),
          code: $("resetCode").value.trim(),
          newPassword: $("resetPassword").value,
          confirmPassword: $("resetPassword2").value
        }
      });
      toast(res.message || "Password reset.");
      $("forgotPanel").hidden = true;
      $("loginForm").hidden = false;
    } catch (err) {
      errorBox.textContent = err.message;
      errorBox.hidden = false;
    }
  });

  if (state.token) showApp();
  else {
    $("loginView").hidden = false;
    $("appView").hidden = true;
  }
}

boot();
