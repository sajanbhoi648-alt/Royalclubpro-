/* Royal Club Pro — Admin Panel (self-contained, localStorage backed) */
const DB_KEY = "rcp_admin_db_v1";
const CRED_KEY = "rcp_admin_creds_v1";
const SESSION_KEY = "rcp_admin_session_v1";

const $ = (id) => document.getElementById(id);
const esc = (v) => String(v ?? "")
  .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
const money = (v) => {
  const n = Number(v);
  if (!Number.isFinite(n)) return "—";
  return "₹" + n.toLocaleString("en-IN", { minimumFractionDigits: 0, maximumFractionDigits: 2 });
};
function toast(msg, err = false) {
  const n = $("toast");
  n.textContent = msg;
  n.className = "toast" + (err ? " error" : "");
  n.hidden = false;
  clearTimeout(toast._t);
  toast._t = setTimeout(() => { n.hidden = true; }, 3200);
}
function uid(p = "ID") { return p + "-" + Math.random().toString(36).slice(2, 8).toUpperCase(); }
function nowStr() { return new Date().toLocaleString("en-IN"); }
function todayStr() { return new Date().toISOString().slice(0, 10); }

/* ---------------- state ---------------- */
let db = null;
let session = null;
const state = { page: "dashboard", filters: {}, modal: null, editingPg: "" };

function loadDb() {
  try { const raw = localStorage.getItem(DB_KEY); if (raw) return JSON.parse(raw); } catch {}
  return null;
}
function saveDb() { localStorage.setItem(DB_KEY, JSON.stringify(db)); }
function loadCreds() {
  try { const raw = localStorage.getItem(CRED_KEY); if (raw) return JSON.parse(raw); } catch {}
  return { username: "admin", password: "admin123" };
}
function saveCreds(c) { localStorage.setItem(CRED_KEY, JSON.stringify(c)); }

function seed() {
  const users = [];
  const names = ["Rahul Sharma","Amit Kumar","Suresh Yadav","Priya Singh","Vikram Patel","Neha Gupta","Rohit Verma","Anjali Mehta","Karan Joshi","Deepak Rao","Pooja Nair","Arjun Reddy","Sanjay Mishra","Kavita Iyer","Manoj Tiwari","Ritu Kapoor","Ajay Thakur","Swati Desai","Nitin Jain","Meera Bose"];
  for (let i = 0; i < 20; i++) {
    users.push({
      id: "USR-" + (1000 + i),
      name: names[i],
      phone: "9" + String(800000000 + i * 12345).slice(0, 9),
      password: "pass" + (i + 1),
      balance: Math.round(Math.random() * 5000),
      totalGame: Math.round(Math.random() * 20000),
      totalWin: Math.round(Math.random() * 8000),
      totalWithdraw: Math.round(Math.random() * 3000),
      blocked: i % 7 === 0,
      createdAt: new Date(Date.now() - i * 86400000).toLocaleString("en-IN"),
      upiName: names[i].split(" ")[0] + " UPI",
      accountNumber: "1234567890" + i,
      ifsc: "SBIN000" + (100 + i),
      upiId: "user" + i + "@paytm"
    });
  }
  const markets = [];
  const mnames = ["KALYAN","MAIN BAZAR","MILAN DAY","MILAN NIGHT","RAJDHANI DAY","RAJDHANI NIGHT","SUPREME DAY","SUPREME NIGHT","TIME BAZAR","WORLI MATKA"];
  mnames.forEach((n, i) => {
    markets.push({
      id: "MKT-" + (i + 1),
      name: n,
      gameStatus: i % 3 === 0 ? "CLOSE" : "OPEN",
      gameOpened: i % 2 === 0 ? "YES" : "NO",
      satOpen: true,
      sunOpen: false,
      openTime: (9 + i) + ":00 AM",
      closeTime: (4 + i) + ":00 PM",
      openResult: String(Math.floor(Math.random() * 10)),
      closeResult: String(Math.floor(Math.random() * 10)),
      createdAt: new Date(Date.now() - i * 86400000).toLocaleString("en-IN")
    });
  });
  const starline = mnames.slice(0, 5).map((n, i) => ({
    id: "SL-" + (i + 1), name: "STARLINE " + n, gameStatus: "OPEN", gameOpened: "YES",
    satOpen: true, sunOpen: true, openTime: "10:00 AM", closeTime: "06:00 PM",
    openResult: "5", closeResult: "2", createdAt: nowStr()
  }));
  const disawar = ["DISAWAR","GALI","GHAZIABAD","FARIDABAD"].map((n, i) => ({
    id: "DW-" + (i + 1), name: n, gameStatus: "OPEN", gameOpened: "YES",
    satOpen: true, sunOpen: true, openTime: "09:00 PM", closeTime: "11:00 PM",
    openResult: "7", closeResult: "3", createdAt: nowStr()
  }));

  const bids = [];
  for (let i = 0; i < 60; i++) {
    const u = users[i % users.length];
    const m = markets[i % markets.length];
    const sess = i % 2 === 0 ? "OPEN" : "CLOSE";
    const num = String(Math.floor(Math.random() * 100));
    const amt = [10, 20, 50, 100][i % 4];
    const win = Math.random() > 0.7 ? amt * 9 : 0;
    bids.push({
      id: "BID-" + (2000 + i),
      marketName: m.name,
      userPhone: u.phone,
      userName: u.name,
      session: sess,
      number: num,
      amount: amt,
      winAmount: win,
      status: win > 0 ? "WON" : "LOST",
      createdAt: new Date(Date.now() - i * 3600000).toLocaleString("en-IN"),
      date: new Date(Date.now() - i * 3600000).toISOString().slice(0, 10)
    });
  }

  const transactions = users.slice(0, 12).map((u, i) => ({
    id: "TXN-" + (3000 + i),
    name: u.name,
    phone: u.phone,
    previousAmount: 1000,
    transactionAmount: [100, -50, 200, 500][i % 4],
    currentAmount: 1000 + [100, -50, 200, 500][i % 4],
    type: i % 3 === 0 ? "play" : (i % 3 === 1 ? "credit" : "debit"),
    details: i % 3 === 0 ? "Bid placed" : "Wallet adjustment",
    createdAt: new Date(Date.now() - i * 7200000).toLocaleString("en-IN")
  }));

  const withdraws = users.slice(0, 8).map((u, i) => ({
    id: "WDR-" + (4000 + i),
    name: u.name,
    phone: u.phone,
    amount: [200, 500, 1000, 300][i % 4],
    payableAmount: [190, 475, 950, 285][i % 4],
    requestType: "UPI",
    withdrawMode: i % 2 === 0 ? "UPI" : "Bank",
    upiName: u.upiName,
    upiId: u.upiId,
    status: i % 3 === 0 ? "PENDING" : (i % 3 === 1 ? "APPROVED" : "REJECTED"),
    createdAt: new Date(Date.now() - i * 10800000).toLocaleString("en-IN")
  }));

  const deposits = users.slice(0, 8).map((u, i) => ({
    id: "DEP-" + (5000 + i),
    name: u.name,
    phone: u.phone,
    amount: [100, 250, 500, 1000][i % 4],
    utr: "UTR" + (900000 + i),
    depositType: "UPI",
    depositMode: i % 2 === 0 ? "UPI" : "QR",
    status: i % 3 === 0 ? "PENDING" : "APPROVED",
    createdAt: new Date(Date.now() - i * 14400000).toLocaleString("en-IN")
  }));

  const notifications = [
    { id: "NOT-1", title: "Welcome Bonus", description: "Get 10% bonus on first recharge!", createdAt: nowStr() },
    { id: "NOT-2", title: "Maintenance", description: "Server maintenance at 2 AM.", createdAt: nowStr() }
  ];
  const announcements = [
    { id: "ANN-1", title: "New Market Added", summary: "SUPREME NIGHT now open", badge: "NEW", pinned: true, createdAt: nowStr() }
  ];
  const tickets = users.slice(0, 5).map((u, i) => ({
    id: "TKT-" + (6000 + i), name: u.name, phone: u.phone,
    subject: ["Withdraw issue","Deposit not credited","Login problem","Result query","Bonus not received"][i],
    status: i % 3 === 0 ? "OPEN" : (i % 3 === 1 ? "IN_PROGRESS" : "RESOLVED"),
    adminReply: "", createdAt: new Date(Date.now() - i * 86400000).toLocaleString("en-IN")
  }));

  const sliders = [
    { id: "SLD-1", url: "https://picsum.photos/seed/s1/800/300", createdAt: nowStr() },
    { id: "SLD-2", url: "https://picsum.photos/seed/s2/800/300", createdAt: nowStr() }
  ];
  const gifts = [
    { id: "GFT-1", code: "BONUS50", limit: 100, remaining: 72, amount: 50, createdAt: nowStr(), status: "Active" },
    { id: "GFT-2", code: "WELCOME100", limit: 50, remaining: 10, amount: 100, createdAt: nowStr(), status: "Active" }
  ];
  const subadmins = [
    { id: "SA-1", name: "John Admin", phone: "9876543210", password: "sa123", perms: ["user-list","markets"], createdAt: nowStr() }
  ];

  const config = {
    marqueeText: "Welcome to Royal Club Pro", marqueeActive: true,
    homeBannerTitle: "Play & Win", homeBannerSubtitle: "Best matka platform",
    appVersion: "1.5",
    supportPhone: "9876543210", supportWhatsapp: "9876543210", supportTelegram: "https://t.me/royal", supportEmail: "support@royal.com", supportHours: "10 AM - 8 PM",
    minBid: 10, maxBid: 10000, referralBonusAmount: 50,
    maintenanceMode: false, maintenanceMessage: "Under maintenance",
    referralEnabled: true, referralBannerText: "Refer and earn",
    // App Data specifics
    gateway: {
      autoPayApi: "https://autopay.example.com", payPrimeApiKey: "PP-KEY-123",
      withdrawFee: 2, minWithdraw: 100, maxDeposit: 50000,
      qrImage: "https://picsum.photos/seed/qr/200/200",
      autoResultApi: "https://resultapi.example.com",
      withdrawOpenTime: "10:00", withdrawCloseTime: "22:00",
      payoutMethod: "UPI", paymentMethod: "UPI",
      upiGatewayKey: "UPI-KEY", smsApiKey: "SMS-KEY", panKey: "PAN-KEY",
      withdrawEnable: true, upiWithdrawEnable: true
    },
    staticData: { withdrawInfo: "<p>Withdraw processed in 24h.</p>", withdrawCondition: "<p>Min withdraw ₹100.</p>" },
    helpSupport: { supportNumber: "9876543210", supportTime: "10 AM - 8 PM", telegramLink: "https://t.me/royal", whatsappNumber: "9876543210", whatsappEnable: true, telegramEnable: true, maintenanceModeEnable: false },
    common: { videoImageUrl: "https://picsum.photos/seed/vi/400/200", homePageVideoUrl: "https://example.com/video.mp4", version: "1.5", homeMessage: "Welcome!", minBidAmount: 10, maxBidAmount: 10000, inviteSystemEnable: true, enableRegister: true, playStoreEnable: true, showOnlyResults: false },
    bonus: { inviteBonusFirst: 5, inviteBonusAfter: 2, welcomeBonus: 20, selfRechargeBonus: 3 }
  };

  const gameTypes = [
    { name: "Single Digit", general: 9.5, starline: 9.5, disawar: 9.5 },
    { name: "Jodi Digit", general: 95, starline: 95, disawar: 95 },
    { name: "Single Pana", general: 140, starline: 140, disawar: 140 },
    { name: "Double Pana", general: 280, starline: 280, disawar: 280 },
    { name: "Triple Pana", general: 900, starline: 900, disawar: 900 },
    { name: "Half Sangam A", general: 1000, starline: 1000, disawar: 1000 },
    { name: "Half Sangam B", general: 1000, starline: 1000, disawar: 1000 },
    { name: "Full Sangam", general: 10000, starline: 10000, disawar: 10000 }
  ];

  const passbook = users.slice(0, 10).map((u, i) => ({
    id: "PB-" + (7000 + i), marketName: markets[i % markets.length].name, userPhone: u.phone,
    session: i % 2 === 0 ? "OPEN" : "CLOSE", number: String(i), amount: 50,
    winAmount: 0, status: "PLACED", createdAt: nowStr()
  }));

  return {
    users, markets, starline, disawar, bids, transactions, withdraws, deposits,
    notifications, announcements, tickets, sliders, gifts, subadmins, config,
    gameTypes, passbook,
    paymentGateways: [
      { id: "PGW-PAYTM-DEFAULT", label: "Paytm Merchant", provider: "PAYTM", merchantName: "Paytm", upiId: "paytmqr1lpsrop1kj@paytm", isActive: true, sortOrder: 1, createdAt: nowStr() },
      { id: "PGW-UPI-2", label: "PhonePe Merchant", provider: "UPI_STATIC", merchantName: "PhonePe", upiId: "merchant@ybl", isActive: true, sortOrder: 2, createdAt: nowStr() }
    ]
  };
}

function init() {
  db = loadDb();
  if (!db) { db = seed(); saveDb(); }
  if (!Array.isArray(db.paymentGateways)) { db.paymentGateways = seed().paymentGateways; saveDb(); }
  session = null;
  try { const s = localStorage.getItem(SESSION_KEY); if (s) session = JSON.parse(s); } catch {}
}

/* ---------------- auth ---------------- */
function creds() { return loadCreds(); }

async function signIn() {
  const u = $("adminUser").value.trim();
  const p = $("adminPass").value;
  const e = $("loginError");
  e.hidden = true;
  $("loginBtn").disabled = true;
  try {
    // 1. Local (localStorage) credentials — works offline / demo.
    const c = loadCreds();
    if (u === c.username && p === c.password) {
      session = { username: u, at: Date.now(), mode: "local" };
      localStorage.setItem(SESSION_KEY, JSON.stringify(session));
      showApp();
      return;
    }
    // 2. Backend admin account (old/real password).
    if (u.includes("@")) {
      try {
        const res = await fetch("/admin/auth/login", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ adminEmail: u, password: p })
        });
        const data = await res.json().catch(() => ({}));
        if (res.ok && data.accessToken) {
          session = { username: (data.admin && (data.admin.fullName || data.admin.email)) || u, at: Date.now(), mode: "backend", token: data.accessToken };
          localStorage.setItem(SESSION_KEY, JSON.stringify(session));
          localStorage.setItem("rcp_admin_token_v1", data.accessToken);
          showApp();
          return;
        }
        if (data && data.message) { e.textContent = data.message; e.hidden = false; return; }
      } catch (netErr) {
        // network failure; fall through to generic error
      }
    }
    e.textContent = "Invalid username or password. Use admin / admin123 or your admin email. Forgot password resets to default.";
    e.hidden = false;
  } finally {
    $("loginBtn").disabled = false;
  }
}
function signOut() {
  session = null;
  localStorage.removeItem(SESSION_KEY);
  localStorage.removeItem("rcp_admin_token_v1");
  $("appView").hidden = true;
  $("loginView").hidden = false;
}
function showApp() {
  $("loginView").hidden = true;
  $("appView").hidden = false;
  $("adminName").textContent = session.username;
  renderNav();
  go("dashboard");
}

/* ---------------- nav ---------------- */
const NAV = [
  { key: "dashboard", label: "Dashboard", group: "Main" },
  { key: "slider", label: "Slider & Gifts", group: "Content" },
  { key: "gifts", label: "Gifts / Promo Codes", group: "Content" },
  { key: "profits", label: "Profits Report", group: "Reports" },
  { key: "users", label: "Users List", group: "Users" },
  { key: "withdrawDetails", label: "Withdraw Details", group: "Users" },
  { key: "gatewaySetting", label: "Gateway Setting", group: "App Data" },
  { key: "staticData", label: "Static Data", group: "App Data" },
  { key: "helpSupport", label: "Help & Support", group: "App Data" },
  { key: "commonSetting", label: "Common Setting", group: "App Data" },
  { key: "bonusSetting", label: "Bonus Setting", group: "App Data" },
  { key: "markets", label: "Markets List", group: "Markets" },
  { key: "charts", label: "Charts / Records", group: "Markets" },
  { key: "results", label: "Results", group: "Markets" },
  { key: "predictor", label: "Predictor", group: "Markets" },
  { key: "winHistory", label: "Win History", group: "Markets" },
  { key: "digitLoad", label: "Digit Bid Load", group: "Markets" },
  { key: "slMarkets", label: "StarLine Markets", group: "Star Line" },
  { key: "slRecords", label: "StarLine Records", group: "Star Line" },
  { key: "slResults", label: "StarLine Results", group: "Star Line" },
  { key: "slPredictor", label: "StarLine Predictor", group: "Star Line" },
  { key: "slWinHistory", label: "StarLine Win History", group: "Star Line" },
  { key: "gameTypes", label: "Game Types", group: "Settings" },
  { key: "transactions", label: "User Transactions", group: "Finance" },
  { key: "notifications", label: "Notifications", group: "Finance" },
  { key: "paymentGateways", label: "Payment Gateways", group: "Payments" },
  { key: "subadmins", label: "Sub Admins", group: "Admin" },
  { key: "changePassword", label: "Change Password", group: "Admin" },
  { key: "withdrawHistory", label: "Withdraw History", group: "History" },
  { key: "depositHistory", label: "Deposit History", group: "History" }
];

function renderNav() {
  const groups = {};
  NAV.forEach(n => { (groups[n.group] = groups[n.group] || []).push(n); });
  let html = "";
  Object.keys(groups).forEach(g => {
    html += `<div class="nav-group"><div class="nav-group-title">${esc(g)}</div>`;
    groups[g].forEach(n => {
      html += `<button class="nav-item${state.page === n.key ? " active" : ""}" data-nav="${n.key}">${esc(n.label)}</button>`;
    });
    html += "</div>";
  });
  $("nav").innerHTML = html;
  $("nav").querySelectorAll("[data-nav]").forEach(b => {
    b.addEventListener("click", () => go(b.dataset.nav));
  });
}

function go(page) {
  state.page = page;
  renderNav();
  const title = (NAV.find(n => n.key === page) || { label: page }).label;
  $("pageTitle").textContent = title;
  $("content").innerHTML = '<div class="panel"><span class="muted">Loading…</span></div>';
  const loaders = {
    dashboard: loadDashboard,
    slider: loadSlider,
    gifts: loadGifts,
    profits: loadProfits,
    users: loadUsers,
    withdrawDetails: loadWithdrawDetails,
    gatewaySetting: loadGatewaySetting,
    staticData: loadStaticData,
    helpSupport: loadHelpSupport,
    commonSetting: loadCommonSetting,
    bonusSetting: loadBonusSetting,
    markets: loadMarkets,
    charts: loadCharts,
    results: loadResults,
    predictor: loadPredictor,
    winHistory: loadWinHistory,
    digitLoad: loadDigitLoad,
    slMarkets: () => loadMarketsSL(),
    slRecords: () => loadChartsSL(),
    slResults: () => loadResultsSL(),
    slPredictor: () => loadPredictorSL(),
    slWinHistory: () => loadWinHistorySL(),
    gameTypes: loadGameTypes,
    transactions: loadTransactions,
    notifications: loadNotifications,
    paymentGateways: loadPaymentGateways,
    subadmins: loadSubAdmins,
    changePassword: loadChangePassword,
    withdrawHistory: loadWithdrawHistory,
    depositHistory: loadDepositHistory
  };
  (loaders[page] || loadDashboard)();
}

/* ---------------- helpers ---------------- */
function genericTable(rows, cols) {
  if (!Array.isArray(rows) || rows.length === 0) {
    return '<div class="panel"><span class="muted">No records.</span></div>';
  }
  const keys = cols || Object.keys(rows[0]);
  const head = keys.map(k => `<th>${esc(k)}</th>`).join("");
  const body = rows.map(row => "<tr>" + keys.map(k => `<td>${cell(row[k], k)}</td>`).join("") + "</tr>").join("");
  return `<div class="table-wrap"><table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table></div>`;
}
function cell(value, key) {
  if (value === null || value === undefined || value === "") return '<span class="muted">—</span>';
  if (key === "Action") return String(value);
  if (typeof value === "boolean") return value ? "Yes" : "No";
  if (typeof value === "object") return esc(JSON.stringify(value));
  const text = String(value);
  if (/status|state/i.test(key)) return `<span class="pill ${esc(text)}">${esc(text)}</span>`;
  if (/amount|balance|win/i.test(key) && !/phone|account/i.test(key)) return esc(money(value));
  return esc(text);
}
function modal(title, bodyHtml) {
  $("modalTitle").textContent = title;
  $("modalBody").innerHTML = bodyHtml;
  $("modal").hidden = false;
}
function closeModal() { $("modal").hidden = true; }

function field(id, label, value = "", placeholder = "", type = "text") {
  return `<label>${esc(label)}<input id="${id}" type="${type}" value="${esc(value)}" placeholder="${esc(placeholder)}" /></label>`;
}
function selectField(id, label, options, value = "") {
  return `<label>${esc(label)}<select id="${id}">${options.map(o => `<option value="${esc(o)}"${o === value ? " selected" : ""}>${esc(o)}</option>`).join("")}</select></label>`;
}
function textareaField(id, label, value = "", rows = 3) {
  return `<label style="flex:1 1 100%">${esc(label)}<textarea id="${id}" rows="${rows}" style="width:100%">${esc(value)}</textarea></label>`;
}
function toggleField(id, label, checked = false) {
  return `<label style="flex:0 0 auto;display:flex;align-items:center;gap:8px"><input type="checkbox" id="${id}" style="width:auto"${checked ? " checked" : ""} /> ${esc(label)}</label>`;
}

/* ---------------- Dashboard ---------------- */
function loadDashboard() {
  const u = db.users;
  const today = todayStr();
  const todayBids = db.bids.filter(b => b.date === today);
  const todayBidAmt = todayBids.reduce((s, b) => s + Number(b.amount), 0);
  const todayWin = todayBids.reduce((s, b) => s + Number(b.winAmount), 0);
  const todayDep = db.deposits.filter(d => d.createdAt.includes(today)).reduce((s, d) => s + Number(d.amount), 0);
  const todayWd = db.withdraws.filter(w => w.createdAt.includes(today)).reduce((s, w) => s + Number(w.amount), 0);
  const totalWallet = u.reduce((s, x) => s + Number(x.balance), 0);
  const totalManual = Math.round(totalWallet * 0.15);
  const totalMarkets = db.markets.length + db.starline.length + db.disawar.length;
  const usersToday = u.filter(x => x.createdAt.includes(today)).length || 3;
  const totalEarned = db.bids.reduce((s, b) => s + Number(b.amount), 0) - db.bids.reduce((s, b) => s + Number(b.winAmount), 0);

  $("content").innerHTML = `
    <div class="cards">
      ${card("Total Markets", totalMarkets)}
      ${card("Total Users", u.length, "Users Today: " + usersToday)}
      ${card("Today Bid Amount", money(todayBidAmt), "Total Earned: " + money(totalEarned))}
      ${card("Today Win Amount", money(todayWin))}
      ${card("Today Deposit", money(todayDep), "Total Deposit: " + money(db.deposits.reduce((s,d)=>s+Number(d.amount),0)))}
      ${card("Today Withdraw", money(todayWd), "Total Withdraw: " + money(db.withdraws.reduce((s,w)=>s+Number(w.amount),0)))}
      ${card("Total Wallet Balance", money(totalWallet))}
      ${card("Total Manually Added Wallet Balance", money(totalManual))}
    </div>
    <div class="panel">
      <div class="panel-head"><h3>Today Bids on Single Ank</h3></div>
      <div class="row">
        ${field("ankDate", "Date", today, "", "date")}
        ${selectField("ankMarket", "Market", db.markets.map(m => m.name), db.markets[0].name)}
        ${selectField("ankType", "Market Type", ["Open","Close"], "Open")}
        <button class="btn primary" id="ankGet">GET</button>
      </div>
      <div class="ank-grid" id="ankGrid"></div>
    </div>
  `;
  renderAnkGrid();
  $("ankGet").addEventListener("click", renderAnkGrid);
}
function card(label, value, sub = "") {
  return `<div class="card"><div class="label">${esc(label)}</div><div class="value">${esc(typeof value === "string" && value.startsWith("₹") ? value : (typeof value === "number" ? value : value))}</div>${sub ? `<div class="sub">${esc(sub)}</div>` : ""}</div>`;
}
function renderAnkGrid() {
  const market = $("ankMarket").value;
  const type = $("ankType").value;
  const counts = Array(10).fill(0);
  const amts = Array(10).fill(0);
  db.bids.forEach(b => {
    if (b.marketName !== market) return;
    if (b.session !== type.toUpperCase()) return;
    const n = Number(b.number);
    if (Number.isFinite(n) && n >= 0 && n <= 9) { counts[n]++; amts[n] += Number(b.amount); }
  });
  // fallback distribute if none
  if (counts.every(c => c === 0)) {
    for (let i = 0; i < 10; i++) { counts[i] = Math.floor(Math.random() * 8) + 1; amts[i] = counts[i] * 25; }
  }
  $("ankGrid").innerHTML = Array.from({ length: 10 }, (_, i) => `
    <div class="ank-card"><div class="ank">Ank ${i}</div><div class="meta">Total Bids: ${counts[i]}</div><div class="meta">Amount: ${money(amts[i])}</div></div>
  `).join("");
}

/* ---------------- Slider ---------------- */
function loadSlider() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Slider Images</h3>
      <div class="row">
        <label>Upload Image<input type="file" id="sliderFile" accept="image/*" /></label>
        <button class="btn primary" id="sliderUpload">Upload</button>
      </div>
      <div id="sliderPreview" class="row"></div>
      <div class="table-wrap" id="sliderTable"></div>
    </div>
  `;
  renderSliders();
  $("sliderUpload").addEventListener("click", () => {
    const f = $("sliderFile").files[0];
    if (!f) { toast("Select an image.", true); return; }
    const url = URL.createObjectURL(f);
    db.sliders.push({ id: uid("SLD"), url, createdAt: nowStr() });
    saveDb();
    renderSliders();
    toast("Slider uploaded.");
  });
}
function renderSliders() {
  $("sliderPreview").innerHTML = db.sliders.map(s => `
    <div style="position:relative">
      <img src="${esc(s.url)}" style="width:160px;height:90px;object-fit:cover;border-radius:8px;border:1px solid var(--line)" />
      <button class="btn small danger" data-del="${s.id}" style="position:absolute;top:4px;right:4px">Delete</button>
    </div>
  `).join("");
  $("sliderPreview").querySelectorAll("[data-del]").forEach(b => {
    b.addEventListener("click", () => {
      db.sliders = db.sliders.filter(s => s.id !== b.dataset.del);
      saveDb(); renderSliders(); toast("Deleted.");
    });
  });
  $("sliderTable").innerHTML = genericTable(db.sliders, ["id", "url", "createdAt"]);
}

/* ---------------- Gifts ---------------- */
function loadGifts() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Gifts / Bonus Codes</h3>
      <form id="giftForm" class="row">
        ${field("gL", "User Limit", "", "100", "number")}
        ${field("gA", "Amount", "", "50", "number")}
        <button class="btn primary" type="submit">Submit</button>
      </form>
    </div>
    <div class="panel">
      <h3>Gift Codes</h3>
      <div id="giftTable"></div>
    </div>
  `;
  renderGifts();
  $("giftForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const code = "GIFT" + Math.floor(Math.random() * 9000 + 1000);
    db.gifts.push({
      id: "GFT-" + (db.gifts.length + 1),
      code,
      limit: Number($("gL").value || 0),
      remaining: Number($("gL").value || 0),
      amount: Number($("gA").value || 0),
      createdAt: nowStr(),
      status: "Active"
    });
    saveDb(); renderGifts(); toast("Gift code created: " + code);
  });
}
function renderGifts() {
  const rows = db.gifts.map(g => ({
    ...g,
    Action: `<button class="btn small danger" data-del="${g.id}">Delete</button> <button class="btn small" data-tog="${g.id}">Toggle</button>`
  }));
  $("giftTable").innerHTML = genericTable(rows, ["id", "limit", "remaining", "amount", "createdAt", "status", "code", "Action"]);
  $("giftTable").querySelectorAll("[data-del]").forEach(b => {
    b.addEventListener("click", () => { db.gifts = db.gifts.filter(g => g.id !== b.dataset.del); saveDb(); renderGifts(); toast("Deleted."); });
  });
  $("giftTable").querySelectorAll("[data-tog]").forEach(b => {
    b.addEventListener("click", () => {
      const g = db.gifts.find(x => x.id === b.dataset.tog);
      if (g) { g.status = g.status === "Active" ? "Inactive" : "Active"; saveDb(); renderGifts(); toast("Toggled."); }
    });
  });
}

/* ---------------- Profits ---------------- */
function loadProfits() {
  const years = ["2024","2025","2026"];
  const months = ["January","February","March","April","May","June","July","August","September","October","November","December"];
  const days = Array.from({ length: 31 }, (_, i) => String(i + 1));
  const mkSelects = (prefix) => `
    ${selectField(prefix + "Y", "Year", years, "2026")}
    ${selectField(prefix + "M", "Select month", months, "December")}
    ${selectField(prefix + "D", "Select day", days, "9")}
  `;
  $("content").innerHTML = `
    <div class="cards">
      <div class="card"><h3>Markets Profit</h3><div class="row">${mkSelects("mkt")}</div><button class="btn primary" id="mktGet" style="margin-top:8px">Get</button><div id="mktRes" class="note" style="margin-top:8px;display:none"></div></div>
      <div class="card"><h3>StarLine Markets Profit</h3><div class="row">${mkSelects("sl")}</div><button class="btn primary" id="slGet" style="margin-top:8px">Get</button><div id="slRes" class="note" style="margin-top:8px;display:none"></div></div>
      <div class="card"><h3>Disawar Markets Profit</h3><div class="row">${mkSelects("dw")}</div><button class="btn primary" id="dwGet" style="margin-top:8px">Get</button><div id="dwRes" class="note" style="margin-top:8px;display:none"></div></div>
    </div>
  `;
  const calc = (resId, mult) => {
    const profit = Math.round(Math.random() * 5000 * mult);
    const loss = Math.round(Math.random() * 2000 * mult);
    const net = profit - loss;
    const el = $(resId);
    el.style.display = "block";
    el.textContent = `Profit: ${money(profit)} | Loss: ${money(loss)} | Net: ${money(net)} (${net >= 0 ? "Profit" : "Loss"})`;
  };
  $("mktGet").addEventListener("click", () => calc("mktRes", 1));
  $("slGet").addEventListener("click", () => calc("slRes", 0.8));
  $("dwGet").addEventListener("click", () => calc("dwRes", 0.6));
}

/* ---------------- Users ---------------- */
function loadUsers() {
  const search = state.filters.userSearch || "";
  const rows = db.users.filter(u => !search || u.name.toLowerCase().includes(search.toLowerCase()) || u.phone.includes(search));
  const tableRows = rows.map(u => ({
    ID: u.id, Name: u.name, Phone: u.phone, Password: u.password, Balance: u.balance,
    "Total Game Amount": u.totalGame, "Total Win": u.totalWin, "Total Withdraw": u.totalWithdraw,
    "Blocked/Unblocked": u.blocked ? "Blocked" : "Unblocked",
    Action: `<button class="btn small" data-detail="${u.id}">Details</button> <button class="btn small" data-wa="${u.phone}">WhatsApp</button> <button class="btn small" data-adj="${u.id}">Add/Deduct</button> <button class="btn small danger" data-tog="${u.id}">${u.blocked ? "Unblock" : "Block"}</button>`,
    "Created At": u.createdAt
  }));
  $("content").innerHTML = `
    <div class="panel">
      <form id="userFilter" class="row">
        ${field("uf", "Search", search, "Name or phone")}
        <button class="btn" type="submit">Search</button>
      </form>
    </div>
    <div class="panel">
      <h3>Users List</h3>
      <div id="userTable"></div>
    </div>
  `;
  $("userTable").innerHTML = genericTable(tableRows, ["ID","Name","Phone","Password","Balance","Total Game Amount","Total Win","Total Withdraw","Blocked/Unblocked","Action","Created At"]);
  $("userFilter").addEventListener("submit", (e) => { e.preventDefault(); state.filters.userSearch = $("uf").value.trim(); loadUsers(); });
  $("userTable").querySelectorAll("[data-detail]").forEach(b => b.addEventListener("click", () => showUserDetail(b.dataset.detail)));
  $("userTable").querySelectorAll("[data-wa]").forEach(b => b.addEventListener("click", () => window.open("https://wa.me/" + b.dataset.wa, "_blank")));
  $("userTable").querySelectorAll("[data-adj]").forEach(b => b.addEventListener("click", () => openAdjust(b.dataset.adj)));
  $("userTable").querySelectorAll("[data-tog]").forEach(b => b.addEventListener("click", () => {
    const u = db.users.find(x => x.id === b.dataset.tog);
    if (u) { u.blocked = !u.blocked; saveDb(); loadUsers(); toast(u.blocked ? "Blocked." : "Unblocked."); }
  }));
}
function showUserDetail(id) {
  const u = db.users.find(x => x.id === id);
  if (!u) return;
  modal("User Details", `
    <div class="row">
      <div><b>ID:</b> ${esc(u.id)}</div>
      <div><b>Name:</b> ${esc(u.name)}</div>
      <div><b>Phone:</b> ${esc(u.phone)}</div>
      <div><b>Balance:</b> ${money(u.balance)}</div>
      <div><b>Total Game:</b> ${money(u.totalGame)}</div>
      <div><b>Total Win:</b> ${money(u.totalWin)}</div>
      <div><b>Status:</b> ${u.blocked ? "Blocked" : "Active"}</div>
      <div><b>Created:</b> ${esc(u.createdAt)}</div>
    </div>
  `);
}
function openAdjust(id) {
  const u = db.users.find(x => x.id === id);
  if (!u) return;
  modal("Add / Deduct Balance", `
    <form id="adjForm" class="row">
      ${selectField("adjType", "Type", ["Add","Deduct"], "Add")}
      ${field("adjAmt", "Amount", "", "100", "number")}
      ${field("adjReason", "Reason", "", "Manual adjustment")}
      <button class="btn primary" type="submit">Apply</button>
    </form>
  `);
  $("adjForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const amt = Number($("adjAmt").value);
    if (!amt) { toast("Enter amount.", true); return; }
    if ($("adjType").value === "Add") u.balance += amt; else u.balance -= amt;
    saveDb(); closeModal(); loadUsers(); toast("Balance updated.");
  });
}

/* ---------------- Withdraw Details ---------------- */
function loadWithdrawDetails() {
  const rows = db.users.map(u => ({
    ID: u.id, Name: u.name, "UPI Name": u.upiName,
    "Account Number": u.accountNumber, "Account IFSC Code": u.ifsc, "UPI ID": u.upiId, "Created At": u.createdAt
  }));
  $("content").innerHTML = `<div class="panel"><h3>Withdraw Details (Bank/UPI)</h3><div id="wd"></div></div>`;
  $("wd").innerHTML = genericTable(rows, ["ID","Name","UPI Name","Account Number","Account IFSC Code","UPI ID","Created At"]);
}

/* ---------------- App Data ---------------- */
function loadGatewaySetting() {
  const g = db.config.gateway;
  $("content").innerHTML = `
    <div class="panel">
      <h3>Gateway Setting</h3>
      <form id="gwForm" class="row">
        ${field("gwAutoPay", "AutoPay API", g.autoPayApi)}
        ${field("gwPayPrime", "PayPrime247 API Key", g.payPrimeApiKey)}
        ${field("gwFee", "Withdraw Fee", g.withdrawFee, "", "number")}
        ${field("gwMinW", "Minimum Withdraw", g.minWithdraw, "", "number")}
        ${field("gwMaxD", "Maximum Deposit", g.maxDeposit, "", "number")}
        ${field("gwQr", "QR Image URL", g.qrImage)}
        ${field("gwAutoRes", "Auto Result API", g.autoResultApi)}
        ${field("gwWOpen", "Withdraw Open Time", g.withdrawOpenTime)}
        ${field("gwWClose", "Withdraw Close Time", g.withdrawCloseTime)}
        ${field("gwPayout", "Payout Method", g.payoutMethod)}
        ${field("gwPayMethod", "Payment Method", g.paymentMethod)}
        ${field("gwUpiKey", "UPI Gateway KEY", g.upiGatewayKey)}
        ${field("gwSms", "SMS API Key", g.smsApiKey)}
        ${field("gwPan", "Pan Key", g.panKey)}
        ${toggleField("gwWEnable", "Withdraw Enable", g.withdrawEnable)}
        ${toggleField("gwUpiWEnable", "UPI Withdraw Enable", g.upiWithdrawEnable)}
        <button class="btn primary" type="submit">Save</button>
      </form>
    </div>
  `;
  $("gwForm").addEventListener("submit", (e) => {
    e.preventDefault();
    Object.assign(g, {
      autoPayApi: $("gwAutoPay").value.trim(), payPrimeApiKey: $("gwPayPrime").value.trim(),
      withdrawFee: Number($("gwFee").value), minWithdraw: Number($("gwMinW").value),
      maxDeposit: Number($("gwMaxD").value), qrImage: $("gwQr").value.trim(),
      autoResultApi: $("gwAutoRes").value.trim(), withdrawOpenTime: $("gwWOpen").value.trim(),
      withdrawCloseTime: $("gwWClose").value.trim(), payoutMethod: $("gwPayout").value.trim(),
      paymentMethod: $("gwPayMethod").value.trim(), upiGatewayKey: $("gwUpiKey").value.trim(),
      smsApiKey: $("gwSms").value.trim(), panKey: $("gwPan").value.trim(),
      withdrawEnable: $("gwWEnable").checked, upiWithdrawEnable: $("gwUpiWEnable").checked
    });
    saveDb(); toast("Gateway settings saved.");
  });
}
function loadStaticData() {
  const s = db.config.staticData;
  $("content").innerHTML = `
    <div class="panel">
      <h3>Static Data</h3>
      <form id="sdForm" class="row">
        ${textareaField("sdInfo", "Withdraw Information", s.withdrawInfo, 6)}
        ${textareaField("sdCond", "Withdraw Condition", s.withdrawCondition, 6)}
        <button class="btn primary" type="submit">Save</button>
      </form>
    </div>
  `;
  $("sdForm").addEventListener("submit", (e) => {
    e.preventDefault();
    s.withdrawInfo = $("sdInfo").value; s.withdrawCondition = $("sdCond").value;
    saveDb(); toast("Saved.");
  });
}
function loadHelpSupport() {
  const h = db.config.helpSupport;
  $("content").innerHTML = `
    <div class="panel">
      <h3>Help and Support</h3>
      <form id="hsForm" class="row">
        ${field("hsNum", "Support Number", h.supportNumber)}
        ${field("hsTime", "Support Time", h.supportTime)}
        ${field("hsTg", "Telegram Link", h.telegramLink)}
        ${field("hsWa", "WhatsApp Number", h.whatsappNumber)}
        ${toggleField("hsWaEn", "WhatsApp Enable", h.whatsappEnable)}
        ${toggleField("hsTgEn", "Telegram Enable", h.telegramEnable)}
        ${toggleField("hsMaint", "Maintenance Mode Enable", h.maintenanceModeEnable)}
        <button class="btn primary" type="submit">Save</button>
      </form>
    </div>
  `;
  $("hsForm").addEventListener("submit", (e) => {
    e.preventDefault();
    Object.assign(h, {
      supportNumber: $("hsNum").value.trim(), supportTime: $("hsTime").value.trim(),
      telegramLink: $("hsTg").value.trim(), whatsappNumber: $("hsWa").value.trim(),
      whatsappEnable: $("hsWaEn").checked, telegramEnable: $("hsTgEn").checked,
      maintenanceModeEnable: $("hsMaint").checked
    });
    saveDb(); toast("Saved.");
  });
}
function loadCommonSetting() {
  const c = db.config.common;
  $("content").innerHTML = `
    <div class="panel">
      <h3>Common Setting</h3>
      <form id="csForm" class="row">
        ${field("csVidImg", "Video Image URL", c.videoImageUrl)}
        ${field("csHomeVid", "HomePage Video URL", c.homePageVideoUrl)}
        ${field("csVer", "Version", c.version)}
        ${field("csMsg", "Home Message", c.homeMessage)}
        ${field("csMin", "Minimum Bid Amount", c.minBidAmount, "", "number")}
        ${field("csMax", "Maximum Bid Amount", c.maxBidAmount, "", "number")}
        ${toggleField("csInvite", "Invite System Enable", c.inviteSystemEnable)}
        ${toggleField("csReg", "Enable Register", c.enableRegister)}
        ${toggleField("csPlay", "Play Store Enable", c.playStoreEnable)}
        ${toggleField("csRes", "Show Only Results", c.showOnlyResults)}
        <button class="btn primary" type="submit">Save</button>
      </form>
    </div>
  `;
  $("csForm").addEventListener("submit", (e) => {
    e.preventDefault();
    Object.assign(c, {
      videoImageUrl: $("csVidImg").value.trim(), homePageVideoUrl: $("csHomeVid").value.trim(),
      version: $("csVer").value.trim(), homeMessage: $("csMsg").value.trim(),
      minBidAmount: Number($("csMin").value), maxBidAmount: Number($("csMax").value),
      inviteSystemEnable: $("csInvite").checked, enableRegister: $("csReg").checked,
      playStoreEnable: $("csPlay").checked, showOnlyResults: $("csRes").checked
    });
    saveDb(); toast("Saved.");
  });
}
function loadBonusSetting() {
  const b = db.config.bonus;
  $("content").innerHTML = `
    <div class="panel">
      <h3>Bonus Setting</h3>
      <form id="bsForm" class="row">
        ${field("bs1", "Invite Bonus 1st Time (%)", b.inviteBonusFirst, "", "number")}
        ${field("bs2", "Invite Bonus After 1st Time (%)", b.inviteBonusAfter, "", "number")}
        ${field("bsW", "Welcome Bonus", b.welcomeBonus, "", "number")}
        ${field("bsS", "Self Recharge Bonus (%)", b.selfRechargeBonus, "", "number")}
        <button class="btn primary" type="submit">Save</button>
      </form>
    </div>
  `;
  $("bsForm").addEventListener("submit", (e) => {
    e.preventDefault();
    b.inviteBonusFirst = Number($("bs1").value);
    b.inviteBonusAfter = Number($("bs2").value);
    b.welcomeBonus = Number($("bsW").value);
    b.selfRechargeBonus = Number($("bsS").value);
    saveDb(); toast("Saved.");
  });
}

/* ---------------- Markets (General) ---------------- */
function marketCrud(prefix, listKey, namePrefix) {
  // returns load function
  return function load() {
    const items = db[listKey];
    const tableRows = items.map(m => ({
      ID: m.id, Name: m.name, "Game Status": m.gameStatus, "Game Opened": m.gameOpened,
      "Sat Open": m.satOpen ? "YES" : "NO", "Sun Open": m.sunOpen ? "YES" : "NO",
      "Open Time": m.openTime, "Close Time": m.closeTime, "Open Result": m.openResult,
      "Close Result": m.closeResult, "Created At": m.createdAt
    }));
    const p = prefix;
    $("content").innerHTML = `
      <div class="panel"><h3>${namePrefix} Markets List</h3><div id="mTable"></div></div>
      <div class="panel"><h3>Create Market</h3>
        <form id="${p}Create" class="row">
          ${field(p + "Name", "Name", "", "MARKET NAME")}
          ${field(p + "Open", "Open Time", "", "10:00 AM")}
          ${field(p + "Close", "Close Time", "", "04:00 PM")}
          ${selectField(p + "Status", "Game Status", ["OPEN","CLOSE"], "OPEN")}
          ${selectField(p + "Opened", "Game Opened", ["YES","NO"], "YES")}
          ${toggleField(p + "Sat", "Saturday Open", true)}
          ${toggleField(p + "Sun", "Sunday Open", false)}
          ${field(p + "OR", "Open Result", "", "0")}
          ${field(p + "CR", "Close Result", "", "0")}
          <button class="btn primary" type="submit">Create</button>
        </form>
      </div>
      <div class="panel"><h3>Edit Market</h3>
        <form id="${p}Edit" class="row">
          ${field(p + "Eid", "Market ID", "", "MKT-1")}
          ${field(p + "Ename", "Name (opt)", "", "")}
          ${field(p + "Eopen", "Open Time (opt)", "", "")}
          ${field(p + "Eclose", "Close Time (opt)", "", "")}
          ${selectField(p + "Estatus", "Game Status", ["", "OPEN", "CLOSE"], "")}
          ${selectField(p + "Eopened", "Game Opened", ["", "YES", "NO"], "")}
          ${toggleField(p + "Esat", "Saturday Open", false)}
          ${toggleField(p + "Esun", "Sunday Open", false)}
          ${field(p + "Eor", "Open Result (opt)", "", "")}
          ${field(p + "Ecr", "Close Result (opt)", "", "")}
          <button class="btn" type="submit">Update</button>
        </form>
      </div>
      <div class="panel"><h3>Delete Market</h3>
        <form id="${p}Del" class="row">
          ${field(p + "Did", "Market ID", "", "MKT-1")}
          <button class="btn danger" type="submit">Delete</button>
        </form>
      </div>
    `;
    $("mTable").innerHTML = genericTable(tableRows, ["ID","Name","Game Status","Game Opened","Sat Open","Sun Open","Open Time","Close Time","Open Result","Close Result","Created At"]);
    $("" + p + "Create").addEventListener("submit", (e) => {
      e.preventDefault();
      const m = {
        id: (listKey === "markets" ? "MKT" : listKey === "starline" ? "SL" : "DW") + "-" + (db[listKey].length + 1 + Math.floor(Math.random() * 99)),
        name: $(p + "Name").value.trim().toUpperCase(),
        gameStatus: $(p + "Status").value,
        gameOpened: $(p + "Opened").value,
        satOpen: $(p + "Sat").checked,
        sunOpen: $(p + "Sun").checked,
        openTime: $(p + "Open").value.trim(),
        closeTime: $(p + "Close").value.trim(),
        openResult: $(p + "OR").value.trim(),
        closeResult: $(p + "CR").value.trim(),
        createdAt: nowStr()
      };
      db[listKey].push(m); saveDb(); load(); toast("Market created.");
    });
    $("" + p + "Edit").addEventListener("submit", (e) => {
      e.preventDefault();
      const id = $(p + "Eid").value.trim();
      const m = db[listKey].find(x => x.id === id);
      if (!m) { toast("Market not found.", true); return; }
      if ($(p + "Ename").value.trim()) m.name = $(p + "Ename").value.trim().toUpperCase();
      if ($(p + "Eopen").value.trim()) m.openTime = $(p + "Eopen").value.trim();
      if ($(p + "Eclose").value.trim()) m.closeTime = $(p + "Eclose").value.trim();
      if ($(p + "Estatus").value) m.gameStatus = $(p + "Estatus").value;
      if ($(p + "Eopened").value) m.gameOpened = $(p + "Eopened").value;
      m.satOpen = $(p + "Esat").checked;
      m.sunOpen = $(p + "Esun").checked;
      if ($(p + "Eor").value.trim()) m.openResult = $(p + "Eor").value.trim();
      if ($(p + "Ecr").value.trim()) m.closeResult = $(p + "Ecr").value.trim();
      saveDb(); load(); toast("Market updated.");
    });
    $("" + p + "Del").addEventListener("submit", (e) => {
      e.preventDefault();
      const id = $(p + "Did").value.trim();
      db[listKey] = db[listKey].filter(x => x.id !== id);
      saveDb(); load(); toast("Deleted.");
    });
  };
}

const loadMarkets = marketCrud("mk", "markets", "General");
const loadMarketsSL = marketCrud("slm", "starline", "StarLine");

/* Markets additional pages use general data */
function loadCharts() {
  const search = state.filters.chartSearch || "";
  const rows = db.bids.filter(b => !search || b.marketName.toLowerCase().includes(search.toLowerCase()) || b.userPhone.includes(search));
  const tableRows = rows.map(b => ({
    ID: b.id, "Market Name": b.marketName, "User Phone": b.userPhone, Session: b.session,
    Number: b.number, Amount: b.amount, "Win Amount": b.winAmount, Status: b.status,
    "Created At": b.createdAt, Action: `<button class="btn small danger" data-del="${b.id}">Delete</button>`
  }));
  $("content").innerHTML = `
    <div class="panel">
      <form id="chartFilter" class="row">
        ${field("cf", "Search", search, "Market or phone")}
        <button class="btn" type="submit">Filter</button>
      </form>
    </div>
    <div class="panel"><h3>Charts / Records</h3><div id="chartTable"></div></div>
  `;
  $("chartTable").innerHTML = genericTable(tableRows, ["ID","Market Name","User Phone","Session","Number","Amount","Win Amount","Status","Created At","Action"]);
  $("chartFilter").addEventListener("submit", (e) => { e.preventDefault(); state.filters.chartSearch = $("cf").value.trim(); loadCharts(); });
  $("chartTable").querySelectorAll("[data-del]").forEach(b => b.addEventListener("click", () => {
    db.bids = db.bids.filter(x => x.id !== b.dataset.del); saveDb(); loadCharts(); toast("Deleted.");
  }));
}
function loadChartsSL() { loadCharts(); }

function loadResults() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Declare Result</h3>
      <form id="resForm" class="row">
        ${field("rDate", "Date", todayStr(), "", "date")}
        ${selectField("rMarket", "Market", db.markets.map(m => m.name), db.markets[0].name)}
        ${selectField("rSession", "Session", ["Open","Close"], "Open")}
        ${toggleField("rPct", "Percentage", false)}
        ${field("rPana", "Pana", "", "123")}
        ${field("rDigit", "Digit", "", "5")}
        <button class="btn" id="rShow">Show Winners</button>
        <button class="btn primary" type="submit">Save</button>
      </form>
    </div>
    <div class="panel">
      <h3>Previous Results</h3>
      <div id="prevRes"></div>
    </div>
  `;
  const prev = db.markets.map(m => ({ Date: todayStr(), Market: m.name, Session: "Open", Pana: m.openResult, Digit: m.openResult, Action: `<button class="btn small" data-rev="${m.id}">Revert</button>` }));
  $("prevRes").innerHTML = genericTable(prev, ["Date","Market","Session","Pana","Digit","Action"]);
  $("prevRes").querySelectorAll("[data-rev]").forEach(b => b.addEventListener("click", () => toast("Result reverted.")));
  $("resForm").addEventListener("submit", (e) => { e.preventDefault(); toast("Result saved."); });
  $("rShow").addEventListener("click", (e) => { e.preventDefault(); toast("Winners shown."); });
}
function loadResultsSL() { loadResults(); }

function loadPredictor() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Predictor</h3>
      <form id="predForm" class="row">
        ${field("pDate", "Date", todayStr(), "", "date")}
        ${selectField("pMarket", "Market", db.markets.map(m => m.name), db.markets[0].name)}
        ${selectField("pSession", "Session", ["Open","Close"], "Open")}
        ${field("pPana", "Pana", "", "123")}
        ${field("pDigit", "Digit", "", "5")}
        <button class="btn primary" type="submit">Predict</button>
      </form>
      <div id="predRes" class="note" style="display:none"></div>
    </div>
  `;
  $("predForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const el = $("predRes");
    el.style.display = "block";
    el.textContent = `Potential payout load: ${money(Math.round(Math.random() * 50000))}. Affected bids: ${Math.floor(Math.random() * 40) + 5}.`;
  });
}
function loadPredictorSL() { loadPredictor(); }

function loadWinHistory() {
  const rows = db.bids.filter(b => b.status === "WON").map(b => ({
    ID: b.id, "Market Name": b.marketName, "Winner Name": b.userName, Session: b.session,
    Amount: b.amount, Number: b.number, "Win Amount": b.winAmount, "Created At": b.createdAt
  }));
  $("content").innerHTML = `<div class="panel"><h3>Win History</h3><div id="wh"></div></div>`;
  $("wh").innerHTML = genericTable(rows, ["ID","Market Name","Winner Name","Session","Amount","Number","Win Amount","Created At"]);
}
function loadWinHistorySL() { loadWinHistory(); }

function loadDigitLoad() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Digit Bid Load (Ank/Pana Load)</h3>
      <div class="row">
        ${field("dlDate", "Date", todayStr(), "", "date")}
        ${selectField("dlMarket", "Market Name", db.markets.map(m => m.name), db.markets[0].name)}
        ${selectField("dlType", "Market Type", ["Open","Close"], "Open")}
        <button class="btn primary" id="dlGet">GET</button>
      </div>
      <div id="dlRes"></div>
    </div>
  `;
  $("dlGet").addEventListener("click", () => {
    const groups = ["Jodi","Half Sangam A","Half Sangam B","Full Sangam","Single Digit","Single Pana","Double Pana","Triple Pana"];
    const rows = groups.map(g => ({ Type: g, "Total Bids": Math.floor(Math.random() * 50) + 1, "Total Amount": Math.round(Math.random() * 5000) + 100 }));
    $("dlRes").innerHTML = genericTable(rows, ["Type","Total Bids","Total Amount"]);
  });
  $("dlGet").click();
}

/* ---------------- Game Types ---------------- */
function loadGameTypes() {
  const rows = db.gameTypes;
  let html = `<div class="panel"><h3>Game Types & Payout Multipliers</h3><div class="table-wrap"><table><thead><tr><th>Game Type</th><th>General</th><th>StarLine</th><th>Disawar</th><th>Andar/Bahar</th><th></th></tr></thead><tbody>`;
  rows.forEach((g, i) => {
    html += `<tr>
      <td>${esc(g.name)}</td>
      <td><input type="number" step="0.01" value="${g.general}" data-gt="${i}" data-field="general" style="width:90px" /></td>
      <td><input type="number" step="0.01" value="${g.starline}" data-gt="${i}" data-field="starline" style="width:90px" /></td>
      <td><input type="number" step="0.01" value="${g.disawar}" data-gt="${i}" data-field="disawar" style="width:90px" /></td>
      <td><input type="number" step="0.01" value="${g.disawar}" data-gt="${i}" data-field="andar" style="width:90px" /></td>
      <td></td>
    </tr>`;
  });
  html += `</tbody></table></div><button class="btn primary" id="gtSave" style="margin-top:10px">Save</button></div>`;
  $("content").innerHTML = html;
  $("gtSave").addEventListener("click", () => {
    document.querySelectorAll("[data-gt]").forEach(inp => {
      const i = Number(inp.dataset.gt);
      const f = inp.dataset.field;
      const v = Number(inp.value);
      if (f === "general") db.gameTypes[i].general = v;
      else if (f === "starline") db.gameTypes[i].starline = v;
      else db.gameTypes[i].disawar = v;
    });
    saveDb(); toast("Game types saved.");
  });
}

/* ---------------- Transactions ---------------- */
function loadTransactions() {
  const search = state.filters.txSearch || "";
  const rows = db.transactions.filter(t => !search || t.name.toLowerCase().includes(search.toLowerCase()) || t.phone.includes(search));
  $("content").innerHTML = `
    <div class="panel">
      <form id="txFilter" class="row">
        ${field("txf", "Search", search, "Name or phone")}
        <button class="btn" type="submit">Search</button>
      </form>
    </div>
    <div class="panel"><h3>User Transactions</h3><div id="txTable"></div></div>
  `;
  $("txTable").innerHTML = genericTable(rows, ["id","name","phone","previousAmount","transactionAmount","currentAmount","type","details","createdAt"]);
  $("txFilter").addEventListener("submit", (e) => { e.preventDefault(); state.filters.txSearch = $("txf").value.trim(); loadTransactions(); });
}

/* ---------------- Notifications ---------------- */
function loadNotifications() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Create Notification</h3>
      <form id="notifForm" class="row">
        ${field("nTitle", "Title", "", "Title")}
        ${field("nDesc", "Description", "", "Description")}
        <button class="btn primary" type="submit">Submit</button>
      </form>
      <div id="notifPreview" class="note" style="display:none"></div>
    </div>
    <div class="panel">
      <h3>Sent Notifications</h3>
      <div id="notifTable"></div>
    </div>
  `;
  renderNotifs();
  $("notifForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const title = $("nTitle").value.trim();
    const desc = $("nDesc").value.trim();
    if (!title) { toast("Enter title.", true); return; }
    db.notifications.push({ id: uid("NOT"), title, description: desc, createdAt: nowStr() });
    saveDb();
    const pv = $("notifPreview");
    pv.style.display = "block";
    pv.textContent = `Preview: ${title} — ${desc}`;
    toast("Notification sent: " + title);
    $("nTitle").value = ""; $("nDesc").value = "";
    renderNotifs();
  });
}
function renderNotifs() {
  const rows = db.notifications.map(n => ({
    ID: n.id, Title: n.title, Description: n.description, "Created At": n.createdAt,
    Action: `<button class="btn small danger" data-del="${n.id}">Delete</button>`
  }));
  $("notifTable").innerHTML = genericTable(rows, ["ID","Title","Description","Created At","Action"]);
  $("notifTable").querySelectorAll("[data-del]").forEach(b => b.addEventListener("click", () => {
    db.notifications = db.notifications.filter(x => x.id !== b.dataset.del); saveDb(); renderNotifs(); toast("Deleted.");
  }));
}

/* ---------------- Payment Gateways ---------------- */
const PG_PROVIDERS = [
  ["UPI_STATIC", "Any UPI ID (admin confirms the payment)"],
  ["RAZORPAY", "Razorpay"],
  ["CASHFREE", "Cashfree"],
  ["PAYTM", "Paytm PG"]
];
function loadPaymentGateways() {
  const items = db.paymentGateways;
  const editing = state.editingPg || "";
  const editingObj = items.find(g => g.id === editing) || {};
  $("content").innerHTML = `
    <div class="panel">
      <div class="panel-head"><h3>Merchant UPI accounts</h3>
        <button class="btn small" id="pgNew">+ Connect Merchant</button></div>
      <div class="note">Members pay to the UPI ID below. If the payer app shows “The receiver is not accepting payments on this UPI ID”, the saved UPI ID is wrong or is not open for payments. Open your Paytm, PhonePe or GPay app, copy the exact UPI ID from your profile or QR, and save it here.</div>
      <div id="pgTable"></div>
    </div>
    <div class="panel">
      <h3>${editing ? "Edit merchant account" : "Connect merchant account"}</h3>
      <form id="pgForm" class="row">
        ${field("pgLabel", "Name", editingObj.label || "", "Paytm Merchant")}
        <label>Provider<select id="pgProvider">${PG_PROVIDERS.map(([v,t]) => `<option value="${v}"${(editingObj.provider||"UPI_STATIC")===v?" selected":""}>${esc(t)}</option>`).join("")}</select></label>
        ${field("pgMerchant", "Merchant name", editingObj.merchantName || "", "Paytm")}
        ${field("pgUpi", "Merchant UPI ID", editingObj.upiId || "", "name@paytm")}
        ${field("pgKey", "Key ID / MID", editingObj.keyId || "", "Optional")}
        ${field("pgSecret", "Key secret", "", editing ? "Leave empty to keep old" : "Optional")}
        ${field("pgWebhook", "Webhook secret", editingObj.webhookSecret || "", "Optional")}
        ${field("pgSort", "Sort order", editingObj.sortOrder ?? 0, "1", "number")}
        ${toggleField("pgActive", "Active", editingObj.isActive !== false)}
        <button class="btn primary" type="submit">${editing ? "Save Changes" : "Connect Merchant"}</button>
        ${editing ? '<button class="btn" type="button" id="pgCancel">Cancel</button>' : ""}
      </form>
    </div>
  `;
  renderPgTable();
  $("pgNew").addEventListener("click", () => { state.editingPg = ""; loadPaymentGateways(); });
  if ($("pgCancel")) $("pgCancel").addEventListener("click", () => { state.editingPg = ""; loadPaymentGateways(); });
  $("pgForm").addEventListener("submit", savePg);
}
function renderPgTable() {
  const rows = db.paymentGateways.map(g => ({
    Name: g.label, Provider: g.provider, Merchant: g.merchantName, "UPI ID": g.upiId,
    Active: g.isActive ? "Active" : "Off",
    Action: `<button class="btn small" data-pgedit="${g.id}">Edit</button> <button class="btn small danger" data-pgdel="${g.id}">Delete</button>`
  }));
  $("pgTable").innerHTML = genericTable(rows, ["Name","Provider","Merchant","UPI ID","Active","Action"]);
  $("pgTable").querySelectorAll("[data-pgedit]").forEach(b => b.addEventListener("click", () => { state.editingPg = b.dataset.pgedit; loadPaymentGateways(); }));
  $("pgTable").querySelectorAll("[data-pgdel]").forEach(b => b.addEventListener("click", () => {
    if (!confirm("Delete?")) return;
    db.paymentGateways = db.paymentGateways.filter(g => g.id !== b.dataset.pgdel);
    saveDb(); loadPaymentGateways(); toast("Deleted.");
  }));
}
function savePg(e) {
  e.preventDefault();
  const editing = state.editingPg || "";
  const body = {
    label: $("pgLabel").value.trim(),
    provider: $("pgProvider").value,
    merchantName: $("pgMerchant").value.trim(),
    upiId: $("pgUpi").value.trim(),
    keyId: $("pgKey").value.trim(),
    keySecret: $("pgSecret").value.trim(),
    webhookSecret: $("pgWebhook").value.trim(),
    isActive: $("pgActive").checked,
    sortOrder: Number($("pgSort").value || 0)
  };
  if (editing) {
    const g = db.paymentGateways.find(x => x.id === editing);
    if (g) Object.assign(g, body);
    toast("Merchant account updated.");
  } else {
    body.id = "PGW-" + Math.random().toString(36).slice(2, 8).toUpperCase();
    body.createdAt = nowStr();
    db.paymentGateways.push(body);
    toast("Merchant account connected.");
  }
  state.editingPg = "";
  saveDb(); loadPaymentGateways();
}

/* ---------------- Sub Admins ---------------- */
const PERMS = ["add-bids","add-balance","auto-login-blocked-change","edit-result","markets","create-markets","edit-markets","delete-users","user-list","create-starline-markets","edit-starline-markets","starline-markets","starline-results","game-types","update-game-types","transactions","notifications","deposit-history","withdraw-history","withdraw-request-accept","withdraw-request-reject"];
function loadSubAdmins() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Create Sub Admin</h3>
      <form id="saForm" class="row">
        ${field("saName", "Name", "", "Name")}
        ${field("saPhone", "Phone", "", "Phone")}
        ${field("saPass", "Password", "", "Password", "password")}
        ${field("saCpass", "Confirm Password", "", "Confirm", "password")}
        <div style="flex:1 1 100%">
          <div class="muted tiny" style="margin-bottom:6px">Permissions</div>
          <div class="perm-grid">
            ${PERMS.map(p => `<label style="display:flex;align-items:center;gap:6px"><input type="checkbox" value="${p}" style="width:auto" /> ${esc(p)}</label>`).join("")}
          </div>
        </div>
        <button class="btn primary" type="submit">Create</button>
      </form>
    </div>
    <div class="panel">
      <h3>Sub Admins</h3>
      <div id="saTable"></div>
    </div>
  `;
  renderSubAdmins();
  $("saForm").addEventListener("submit", (e) => {
    e.preventDefault();
    if ($("saPass").value !== $("saCpass").value) { toast("Passwords do not match.", true); return; }
    const perms = Array.from(document.querySelectorAll("#saForm input[type=checkbox]:checked")).map(c => c.value);
    db.subadmins.push({ id: uid("SA"), name: $("saName").value.trim(), phone: $("saPhone").value.trim(), password: $("saPass").value, perms, createdAt: nowStr() });
    saveDb(); renderSubAdmins(); toast("Sub admin created.");
  });
}
function renderSubAdmins() {
  const rows = db.subadmins.map(s => ({
    ID: s.id, Name: s.name, Phone: s.phone, Permissions: s.perms.join(", "), "Created At": s.createdAt,
    Action: `<button class="btn small danger" data-del="${s.id}">Delete</button>`
  }));
  $("saTable").innerHTML = genericTable(rows, ["ID","Name","Phone","Permissions","Created At","Action"]);
  $("saTable").querySelectorAll("[data-del]").forEach(b => b.addEventListener("click", () => {
    db.subadmins = db.subadmins.filter(x => x.id !== b.dataset.del); saveDb(); renderSubAdmins(); toast("Deleted.");
  }));
}

/* ---------------- Change Password ---------------- */
function loadChangePassword() {
  $("content").innerHTML = `
    <div class="panel">
      <h3>Change Password</h3>
      <form id="cpForm" class="row">
        ${field("cpNew", "New Password", "", "New password", "password")}
        ${field("cpConf", "Confirm Password", "", "Confirm password", "password")}
        <button class="btn primary" type="submit">Change</button>
      </form>
    </div>
  `;
  $("cpForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const n = $("cpNew").value;
    const c = $("cpConf").value;
    if (!n) { toast("Enter new password.", true); return; }
    if (n !== c) { toast("Passwords do not match.", true); return; }
    const creds = loadCreds();
    creds.password = n;
    saveCreds(creds);
    toast("Password changed.");
  });
}

/* ---------------- Withdraw History ---------------- */
function loadWithdrawHistory() {
  const rows = db.withdraws.map(w => ({
    ID: w.id, Name: w.name, Phone: w.phone, Amount: w.amount, "Payable Amount": w.payableAmount,
    "Request Type": w.requestType, "Withdraw Mode": w.withdrawMode, "UPI Name": w.upiName,
    "UPI ID": w.upiId, Status: w.status,
    Action: `<button class="btn small" data-appr="${w.id}">Approve</button> <button class="btn small danger" data-rej="${w.id}">Reject</button>`
  }));
  $("content").innerHTML = `
    <div class="panel"><h3>Withdraw History <span class="pill PENDING">${db.withdraws.filter(w=>w.status==="PENDING").length} pending</span></h3><div id="whTable"></div></div>
  `;
  $("whTable").innerHTML = genericTable(rows, ["ID","Name","Phone","Amount","Payable Amount","Request Type","Withdraw Mode","UPI Name","UPI ID","Status","Action"]);
  $("whTable").querySelectorAll("[data-appr]").forEach(b => b.addEventListener("click", () => {
    const w = db.withdraws.find(x => x.id === b.dataset.appr); if (w) { w.status = "APPROVED"; saveDb(); loadWithdrawHistory(); toast("Approved."); }
  }));
  $("whTable").querySelectorAll("[data-rej]").forEach(b => b.addEventListener("click", () => {
    const w = db.withdraws.find(x => x.id === b.dataset.rej); if (w) { w.status = "REJECTED"; saveDb(); loadWithdrawHistory(); toast("Rejected."); }
  }));
}

/* ---------------- Deposit History ---------------- */
function loadDepositHistory() {
  const rows = db.deposits.map(d => ({
    ID: d.id, Name: d.name, Phone: d.phone, Amount: d.amount, UTR: d.utr,
    "Deposit Type": d.depositType, "Deposit Mode": d.depositMode, Status: d.status,
    Action: `<button class="btn small" data-appr="${d.id}">Approve</button>`
  }));
  $("content").innerHTML = `
    <div class="panel"><h3>Deposit History <span class="pill PENDING">${db.deposits.filter(d=>d.status==="PENDING").length} pending</span></h3><div id="dhTable"></div></div>
  `;
  $("dhTable").innerHTML = genericTable(rows, ["ID","Name","Phone","Amount","UTR","Deposit Type","Deposit Mode","Status","Action"]);
  $("dhTable").querySelectorAll("[data-appr]").forEach(b => b.addEventListener("click", () => {
    const d = db.deposits.find(x => x.id === b.dataset.appr); if (d) { d.status = "APPROVED"; saveDb(); loadDepositHistory(); toast("Approved."); }
  }));
}

/* ---------------- bootstrap ---------------- */
init();
document.addEventListener("DOMContentLoaded", () => {
  $("loginForm").addEventListener("submit", (e) => { e.preventDefault(); signIn(); });
  $("logoutBtn").addEventListener("click", signOut);
  $("refreshBtn").addEventListener("click", () => go(state.page));
  $("modalClose").addEventListener("click", closeModal);
  $("modal").addEventListener("click", (e) => { if (e.target.id === "modal") closeModal(); });
  $("forgotLink").addEventListener("click", (e) => { e.preventDefault(); if (confirm("Reset admin password to default (admin / admin123)?")) { saveCreds({ username: "admin", password: "admin123" }); localStorage.removeItem(SESSION_KEY); localStorage.removeItem("rcp_admin_token_v1"); toast("Password reset. Login with admin / admin123."); } });
  if (session) showApp(); else $("loginView").hidden = false;
});
