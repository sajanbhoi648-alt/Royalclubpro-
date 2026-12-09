/* ROYAL CLUB PRO — Admin Console (v2).
 * Single page console for every module: dashboard, sliders, gifts, profits,
 * users, app data, markets/results, game types, transactions, notifications,
 * sub admins, deposits and withdrawals.
 * It talks to the same backend that serves this page.
 */

const TOKEN_KEY = "rcp_admin_token";
const NAME_KEY = "rcp_admin_name";

const state = {
  token: localStorage.getItem(TOKEN_KEY) || "",
  adminName: localStorage.getItem(NAME_KEY) || "",
  route: "dashboard",
  markets: null,
  overview: null,
  appData: null,
  editingMarketId: ""
};

const NAV = [
  { title: "Overview", items: [["dashboard", "Dashboard"], ["profits", "Profits"]] },
  {
    title: "Content",
    items: [["slider-images", "Slider Images"], ["gifts", "Gifts"], ["notifications", "Notifications"]]
  },
  {
    title: "Members",
    items: [
      ["users", "Users"],
      ["withdraw-details", "Withdraw Details"],
      ["transactions", "Transactions"],
      ["deposit-history", "Deposit History"],
      ["withdraw-history", "Withdraw History"]
    ]
  },
  {
    title: "App Data",
    items: [
      ["app-data/gateway", "Gateway Setting"],
      ["app-data/static", "Static Data"],
      ["app-data/support", "Help and Support"],
      ["app-data/common", "Common Setting"],
      ["app-data/bonus", "Bonus Setting"]
    ]
  },
  {
    title: "Markets",
    items: [
      ["markets/markets", "Markets"],
      ["markets/charts", "Charts"],
      ["markets/records", "Records"],
      ["markets/results", "Results"],
      ["markets/predictor", "Predictor"],
      ["markets/win-history", "Win History"],
      ["markets/digit-bid-load", "Digit Bid Load"]
    ]
  },
  {
    title: "Star Line",
    items: [
      ["starline/markets", "StarLine Markets"],
      ["starline/records", "Records"],
      ["starline/results", "Results"],
      ["starline/predictor", "Predictor"],
      ["starline/win-history", "Win History"]
    ]
  },
    { title: "Setup", items: [["game-types", "Game Types"], ["sub-admins", "Sub Admins"], ["push-setup", "Push Setup"], ["change-password", "Change Password"]] }
];

const ROUTE_TITLES = {};
NAV.forEach((group) => group.items.forEach(([route, title]) => (ROUTE_TITLES[route] = title)));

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
  const res = await fetch(path, {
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
      : rows.map((row) => "<tr>" + row.map((cell) => "<td>" + cell + "</td>").join("") + "</tr>").join("")) +
    "</tbody></table></div>"
  );
}

function pill(text) {
  const value = String(text ?? "—");
  return '<span class="pill ' + esc(value.toUpperCase().replace(/[^A-Z]/g, "")) + '">' + esc(value) + "</span>";
}

function field(labelText, inputHtml) {
  return "<label>" + esc(labelText) + inputHtml + "</label>";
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

function renderNav() {
  $("nav").innerHTML = NAV.map((group) => {
    const items = group.items
      .map(([route, title]) => {
        let badge = "";
        if (state.overview) {
          if (route === "withdraw-history" && state.overview.pendingWithdrawalsCount) {
            badge = '<span class="badge">' + state.overview.pendingWithdrawalsCount + "</span>";
          }
          if (route === "deposit-history" && state.overview.pendingDepositsCount) {
            badge = '<span class="badge">' + state.overview.pendingDepositsCount + "</span>";
          }
        }
        return (
          '<button class="nav-item' + (state.route === route ? " active" : "") + '" data-nav="' + route + '">' +
          esc(title) + badge + "</button>"
        );
      })
      .join("");
    return '<div class="nav-group"><div class="nav-title">' + esc(group.title) + "</div>" + items + "</div>";
  }).join("");
  $("nav").querySelectorAll("[data-nav]").forEach((btn) => {
    btn.addEventListener("click", () => navigate(btn.dataset.nav));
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
  $("pageTitle").textContent = ROUTE_TITLES[state.route] || state.route;
  $("content").innerHTML = '<div class="panel"><span class="muted">Loading…</span></div>';
  renderNav();
  const [page, sub] = state.route.split("/");
  const loaders = {
    dashboard: loadDashboard,
    profits: loadProfits,
    "slider-images": loadSliders,
    gifts: loadGifts,
    notifications: loadNotifications,
    users: loadUsers,
    "withdraw-details": loadWithdrawDetails,
    transactions: loadTransactions,
    "deposit-history": () => loadFinanceHistory("deposits"),
    "withdraw-history": () => loadFinanceHistory("withdrawals"),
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

/* ----------------------------------------------------------------- markets */

function marketForm(market) {
  const m = market || {};
  return (
    '<form id="marketForm" class="form-grid">' +
    field("ID", textInput("mkId", m.id || "", "readonly")) +
    field("Market Name", textInput("mkName", m.marketName || "")) +
    field("Market Type", selectInput("mkType", [["regular", "Regular"], ["starline", "StarLine"], ["disawar", "Disawar"]], m.marketType || "regular")) +
    field("Game Status", selectInput("mkGameStatus", [["OPEN", "OPEN"], ["CLOSE", "CLOSE"]], m.gameStatus || "OPEN")) +
    field("Game Opened", selectInput("mkOpened", [["yes", "YES"], ["no", "NO"]], m.isOpen ? "yes" : "no")) +
    field("Saturday Open", selectInput("mkSat", [["yes", "YES"], ["no", "NO"]], m.saturdayOpen === false ? "no" : "yes")) +
    field("Sunday Open", selectInput("mkSun", [["yes", "YES"], ["no", "NO"]], m.sundayOpen === false ? "no" : "yes")) +
    field("Open Time", textInput("mkOpenTime", m.openTime || "", 'placeholder="10:20 AM"')) +
    field("Close Time", textInput("mkCloseTime", m.closeTime || "", 'placeholder="12:00 PM"')) +
    field("Open Result", textInput("mkOpenResult", m.openResult || "---", 'placeholder="128"')) +
    field("Close Result", textInput("mkCloseResult", m.closeResult || "---", 'placeholder="359"')) +
    '<div class="form-actions">' +
    '<button class="btn primary" type="submit">' + (m.id ? "Save Market" : "Create Market") + "</button>" +
    (m.id ? '<button type="button" class="btn" id="marketReset">New Market</button>' : "") +
    "</div></form>"
  );
}

function bindMarketForm() {
  $("marketForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const id = $("mkId").value.trim();
    const body = {
      marketName: $("mkName").value.trim(),
      marketType: $("mkType").value,
      gameStatus: $("mkGameStatus").value,
      isOpen: $("mkOpened").value === "yes",
      saturdayOpen: $("mkSat").value === "yes",
      sundayOpen: $("mkSun").value === "yes",
      openTime: $("mkOpenTime").value.trim(),
      closeTime: $("mkCloseTime").value.trim(),
      openResult: $("mkOpenResult").value.trim(),
      closeResult: $("mkCloseResult").value.trim()
    };
    if (!body.marketName || !body.openTime || !body.closeTime) {
      toast("Enter market name, open time and close time.", true);
      return;
    }
    try {
      if (id) await api("/admin/markets/" + encodeURIComponent(id), { method: "PATCH", body });
      else await api("/admin/markets", { method: "POST", body });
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
      table(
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
        list.map((m) => [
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
        "No markets yet. Use the form above to create one."
      )
    );

  bindMarketForm();
  $("content").querySelectorAll("[data-edit-market]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.editingMarketId = btn.dataset.editMarket;
      loadManageMarkets(type).catch(showError);
    });
  });
}

async function loadMarketRecords(type = "") {
  const markets = await ensureMarkets();
  const list = markets.filter((m) => !type || (m.marketType || "regular") === type);
  $("content").innerHTML =
    panel(
      (type === "starline" ? "StarLine" : "") + " Records",
      '<form id="recordFilter" class="form-grid">' +
        field("Market", selectInput("recMarket", [['', 'All markets']].concat(list.map((m) => [m.marketName, m.marketName])))) +
        field("Date", textInput("recDate", "", 'placeholder="09/12/2026"')) +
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
      "Previous Results",
      '<div id="historyTable">' +
        table(
          ["Date", "Market", "Session", "Pana", "Digit", "Declared By", "Action"],
          history.map((h) => [
            esc(h.createdAt),
            esc(h.marketName),
            esc(h.session),
            esc(h.pana),
            esc(h.digit),
            esc(h.declaredBy),
            '<button class="btn danger small" data-revert="' + esc(h.id) + '">Revert</button>'
          ]),
          "No declared results yet."
        ) +
        "</div>"
    );

  const declare = async () => {
    const body = {
      date: $("rsDate").value,
      marketId: $("rsMarket").value,
      session: $("rsSession").value,
      percentage: $("rsPercentage").value,
      pana: $("rsPana").value.trim(),
      digit: panaDigit($("rsPana").value),
      settle: $("rsSettle").checked
    };
    if (!body.marketId) throw new Error("Select a market.");
    return api("/admin/markets/declare-result", { method: "POST", body });
  };

  const fillDigit = () => {
    $("rsDigit").value = panaDigit($("rsPana").value);
  };
  $("rsPana").addEventListener("input", fillDigit);
  fillDigit();

  $("rsShowWinners").addEventListener("click", async () => {
    try {
      const r = await declare();
      $("resultOut").innerHTML = panel(
        "Winners • " + r.resultDisplay,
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
      loadResults(type);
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
      $("rsPana").value = "";
      $("rsDigit").value = "";
      state.markets = null;
      loadResults(type);
    } catch (err) {
      toast(err.message, true);
    }
  });

  $("content").querySelectorAll("[data-revert]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Revert this result to the previous value?")) return;
      try {
        await api("/admin/results/" + encodeURIComponent(btn.dataset.revert) + "/revert", { method: "POST" });
        toast("Result reverted.");
        state.markets = null;
        loadResults(type);
      } catch (err) {
        toast(err.message, true);
      }
    });
  });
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

async function loadDigitBidLoad() {
  const markets = await ensureMarkets();
  $("content").innerHTML = panel(
    "Digit Bid Load",
    '<form id="loadForm" class="form-grid">' +
      field("Date", dateInput("dlDate")) +
      field("Market Name", selectInput("dlMarket", marketOptions("", true))) +
      field("Market Type", selectInput("dlType", [["", "All"], ["OPEN", "Open"], ["CLOSE", "Close"]])) +
      '<div class="form-actions"><button class="btn primary" type="submit">GET</button></div>' +
      "</form>" +
      '<div id="loadOut" class="cards"></div>'
  );
  const load = async () => {
    const params = new URLSearchParams({
      date: $("dlDate").value,
      market: $("dlMarket").value,
      type: $("dlType").value
    });
    const r = await api("/admin/digit-bid-load?" + params.toString());
    $("loadOut").innerHTML =
      card("Jodi", money(r.jodi)) +
      card("Half Sangam A", money(r.halfSangamA)) +
      card("Half Sangam B", money(r.halfSangamB)) +
      card("Full Sangam", money(r.fullSangam)) +
      card("Single Digit", money(r.singleDigit)) +
      card("Single Pana", money(r.singlePana)) +
      card("Double Pana", money(r.doublePana)) +
      card("Triple Pana", money(r.triplePana)) +
      card("Total", money(r.totalAmount), "Bids: " + r.totalBids);
  };
  $("loadForm").addEventListener("submit", (event) => {
    event.preventDefault();
    load().catch(showError);
  });
  load().catch(showError);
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

/* ------------------------------------------------------------ transactions */

async function loadTransactions() {
  $("content").innerHTML = panel(
    "Transactions",
    '<form id="txFilter" class="form-grid">' +
      field("Type", selectInput("txType", [["", "All"], ["play", "Play"], ["credit", "Credit"], ["debit", "Debit"]])) +
      field("Search", textInput("txSearch", "", 'placeholder="Name, phone or ID"')) +
      '<div class="form-actions"><button class="btn primary" type="submit">Apply</button></div>' +
      "</form><div id=\"txTable\"></div>"
  );
  const load = async () => {
    const items = await api(
      "/admin/transactions?type=" + encodeURIComponent($("txType").value) + "&search=" + encodeURIComponent($("txSearch").value)
    );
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
  const items = await api("/admin/notifications");
  $("content").innerHTML =
    panel(
      "Send Notification",
      '<form id="notifForm" class="form-grid">' +
        field("Title", textInput("notifTitle", "")) +
        field("Description", '<textarea id="notifBody" rows="4"></textarea>') +
        '<div class="form-actions"><button class="btn primary" type="submit">Submit</button></div>' +
        "</form>"
    ) +
    panel(
      "Notifications",
      table(
        ["ID", "Title", "Description", "Created At", "Action"],
        items.map((n) => [
          esc(n.id),
          esc(n.title),
          esc(n.description),
          esc(n.createdAt),
          '<button class="btn danger small" data-notif-delete="' + esc(n.id) + '">Delete</button>'
        ]),
        "No notifications sent yet."
      )
    );

  $("notifForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const response = await api("/admin/notifications/send", {
        method: "POST",
        body: { title: $("notifTitle").value.trim(), description: $("notifBody").value.trim() }
      });
      const push = response && response.push;
      const msg = push
        ? "Notification saved. Push: " + (push.sent || 0) + " sent" + (push.error ? " (" + push.error + ")" : "") + "."
        : "Notification saved.";
      toast(msg, !push || !push.ok);
      loadNotifications();
    } catch (err) {
      toast(err.message, true);
    }
  });
  $("content").querySelectorAll("[data-notif-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this notification?")) return;
      try {
        await api("/admin/notifications/" + encodeURIComponent(btn.dataset.notifDelete), { method: "DELETE" });
        loadNotifications();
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
        '<p class="muted">Channel: ' + esc(status.channelId || "rcp_live_alerts") + " | Topic: " + esc(status.topic || "royal_club_all") + "</p>" +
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
    ? ["ID", "Member", "Phone", "Amount", "Method", "Status", "Created At", "Action"]
    : ["ID", "Member", "Phone", "Amount", "Method", "Destination", "Status", "Created At", "Action"];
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
      return [base[0], base[1], base[2], base[3], base[4], pill(base[5]), esc(item.timestamp), action];
    }
    return [base[0], base[1], base[2], base[3], base[4], esc(item.destination || ""), pill(base[5]), esc(item.timestamp), action];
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
      if (!confirm(btn.dataset.action + " this request?")) return;
      try {
        await api("/admin/" + btn.dataset.kind + "/" + encodeURIComponent(btn.dataset.review) + "/review", {
          method: "PATCH",
          body: { action: btn.dataset.action, adminNote: "" }
        });
        toast("Request " + btn.dataset.action.toLowerCase() + "d.");
        loadFinanceHistory(kind);
        loadOverviewBadges();
      } catch (err) {
        toast(err.message, true);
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

/* -------------------------------------------------------------------- boot */

function boot() {
  $("loginForm").addEventListener("submit", signIn);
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
