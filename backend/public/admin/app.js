/* Royal Club Pro — web admin console.
 * Talks to the same backend that serves this page, so no CORS is needed.
 * The admin token is stored in localStorage and sent as a Bearer header.
 */

const TOKEN_KEY = "rcp_admin_token";
const NAME_KEY = "rcp_admin_name";

const state = {
  token: localStorage.getItem(TOKEN_KEY) || "",
  adminName: localStorage.getItem(NAME_KEY) || "",
  page: "dashboard",
  editingGatewayId: "",
  filters: {}
};

const NAV = [
  ["dashboard", "Dashboard"],
  ["config", "App Config"],
  ["gateways", "Payment Gateway"],
  ["orders", "Payment Orders"],
  ["deposits", "Deposits"],
  ["withdrawals", "Withdrawals"],
  ["members", "Members"],
  ["markets", "Markets"],
  ["bids", "Bids"],
  ["passbook", "Passbook"],
  ["referrals", "Referrals"],
  ["tickets", "Support Tickets"],
  ["announcements", "Announcements"],
  ["broadcast", "Broadcast"],
  ["audit", "Audit Logs"]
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

function toast(message, isError = false) {
  const node = $("toast");
  node.textContent = message;
  node.className = "toast" + (isError ? " error" : "");
  node.hidden = false;
  clearTimeout(toast._t);
  toast._t = setTimeout(() => { node.hidden = true; }, 4200);
}

async function api(path, options = {}) {
  const headers = { "Content-Type": "application/json" };
  if (state.token) headers.Authorization = "Bearer " + state.token;
  const res = await fetch(path, {
    method: options.method || "GET",
    headers,
    body: options.body ? JSON.stringify(options.body) : undefined
  });
  let data = null;
  const text = await res.text();
  try { data = text ? JSON.parse(text) : null; } catch { data = { message: text }; }
  if (res.status === 401 && path !== "/admin/auth/login") {
    signOut(true);
    throw new Error("Session expired. Sign in again.");
  }
  if (!res.ok) {
    throw new Error((data && (data.message || data.error)) || "Request failed (" + res.status + ")");
  }
  return data;
}

/* ---------------------------------------------------------------- auth */

async function signIn(event) {
  event.preventDefault();
  const email = $("adminEmail").value.trim();
  const password = $("adminPassword").value;
  const errorBox = $("loginError");
  errorBox.hidden = true;
  $("loginBtn").disabled = true;
  try {
    const data = await api("/admin/auth/login", { method: "POST", body: { adminEmail: email, password } });
    state.token = data.accessToken;
    state.adminName = (data.admin && (data.admin.fullName || data.admin.email)) || email;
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
  if (!expired && state.token) {
    api("/admin/auth/logout", { method: "POST" }).catch(() => {});
  }
  state.token = "";
  state.adminName = "";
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
  go("dashboard");
}

/* ------------------------------------------------------------- routing */

function renderNav() {
  $("nav").innerHTML = NAV.map(
    ([key, label]) =>
      '<button class="nav-item' + (state.page === key ? " active" : "") + '" data-nav="' + key + '">' +
      esc(label) + "</button>"
  ).join("");
  $("nav").querySelectorAll("[data-nav]").forEach((btn) => {
    btn.addEventListener("click", () => go(btn.dataset.nav));
  });
}

function go(page) {
  state.page = page;
  state.editingGatewayId = "";
  renderNav();
  $("pageTitle").textContent = (NAV.find(([k]) => k === page) || [page, page])[1];
  $("content").innerHTML = '<div class="panel"><span class="muted">Loading…</span></div>';
  const loaders = {
    dashboard: loadDashboard,
    config: loadConfigPage,
    gateways: loadGateways,
    orders: loadOrders,
    deposits: loadDeposits,
    withdrawals: loadWithdrawals,
    members: loadMembers,
    markets: loadMarkets,
    bids: loadBids,
    passbook: loadPassbook,
    referrals: loadReferrals,
    tickets: loadTickets,
    announcements: loadAnnouncements,
    broadcast: loadBroadcast,
    audit: loadAudit
  };
  (loaders[page] || loadDashboard)();
}

/* ------------------------------------------------------------ dashboard */

async function loadDashboard() {
  try {
    const s = await api("/admin/summary");
    $("content").innerHTML =
      '<div class="cards">' +
      card("Total Members", s.totalUsers) +
      card("Active Members", s.activeUsers) +
      card("Wallet Balance", money(s.totalWalletBalance), true) +
      card("Pending Deposits", s.pendingDepositsCount + " · " + money(s.pendingDepositsAmount)) +
      card("Pending Withdrawals", s.pendingWithdrawalsCount + " · " + money(s.pendingWithdrawalsAmount)) +
      card("Open Tickets", s.openSupportTicketsCount) +
      "</div>";
  } catch (err) {
    showError(err);
  }
}

function card(label, value, accent = false) {
  return (
    '<div class="card' + (accent ? " accent" : "") + '"><div class="label">' + esc(label) +
    '</div><div class="value">' + esc(value) + "</div></div>"
  );
}

/* -------------------------------------------------------- payment gateway */

const PROVIDERS = [
  ["UPI_STATIC", "Any UPI ID (admin confirms the payment)"],
  ["RAZORPAY", "Razorpay"],
  ["CASHFREE", "Cashfree"],
  ["PAYTM", "Paytm PG"]
];

async function loadGateways() {
  try {
    const items = await api("/admin/payment-gateways");
    const editing = items.find((g) => g.id === state.editingGatewayId) || {};

    $("content").innerHTML =
      '<div class="panel">' +
        '<div class="panel-head"><h3>Merchant UPI accounts</h3>' +
        '<button class="btn small" id="newGatewayBtn">+ Connect Merchant</button></div>' +
        '<div class="note">Members pay to the UPI ID below. If the payer app shows ' +
        '“The receiver is not accepting payments on this UPI ID”, the saved UPI ID is wrong or ' +
        'is not open for payments. Open your Paytm, PhonePe or GPay app, copy the exact UPI ID ' +
        'from your profile or QR, and save it here. Typos are the usual cause.</div>' +
        '<div class="table-wrap"><table><thead><tr>' +
        "<th>Name</th><th>Provider</th><th>Merchant</th><th>UPI ID</th><th>Active</th><th></th>" +
        "</tr></thead><tbody>" +
        (items.length === 0
          ? '<tr><td colspan="6" class="muted">No merchant connected yet.</td></tr>'
          : items.map(gatewayRow).join("")) +
        "</tbody></table></div>" +
      "</div>" +
      '<div class="panel" id="gatewayFormPanel">' +
        "<h3>" + (state.editingGatewayId ? "Edit merchant account" : "Connect merchant account") + "</h3>" +
        '<form id="gatewayForm">' +
          '<div class="row">' +
            field("label", "Name", editing.label || "", "Paytm Merchant") +
            '<label>Provider<select id="provider">' +
              PROVIDERS.map(([v, t]) => '<option value="' + v + '"' +
                ((editing.provider || "UPI_STATIC") === v ? " selected" : "") + ">" + esc(t) + "</option>").join("") +
            "</select></label>" +
            field("merchantName", "Merchant name", editing.merchantName || "", "Paytm") +
          "</div>" +
          '<div class="row">' +
            field("upiId", "Merchant UPI ID", editing.upiId || "", "name@paytm") +
            field("keyId", "Key ID / MID (Razorpay, Cashfree, Paytm)", editing.keyId || "", "Optional for any UPI ID") +
          "</div>" +
          '<div class="row">' +
            field("keySecret", "Key secret / merchant key", "", state.editingGatewayId ? "Leave empty to keep the old one" : "Optional for any UPI ID") +
            field("webhookSecret", "Webhook secret", "", "Optional") +
            field("sortOrder", "Sort order", editing.sortOrder ?? 0, "1") +
          "</div>" +
          '<div class="row" style="align-items:center">' +
            '<label style="flex:0 0 auto"><input type="checkbox" id="isActive" style="width:auto"' +
              (editing.isActive === false ? "" : " checked") + " /> Active</label>" +
            '<button class="btn primary" type="submit">' +
              (state.editingGatewayId ? "Save Changes" : "Connect Merchant") + "</button>" +
            (state.editingGatewayId ? '<button class="btn" type="button" id="cancelEdit">Cancel</button>' : "") +
          "</div>" +
        "</form>" +
      "</div>";

    $("newGatewayBtn").addEventListener("click", () => {
      state.editingGatewayId = "";
      loadGateways();
    });
    if ($("cancelEdit")) {
      $("cancelEdit").addEventListener("click", () => {
        state.editingGatewayId = "";
        loadGateways();
      });
    }
    $("content").querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.editingGatewayId = btn.dataset.edit;
        loadGateways();
      });
    });
    $("content").querySelectorAll("[data-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => toggleGateway(btn.dataset.toggle, btn.dataset.next === "1"));
    });
    $("content").querySelectorAll("[data-delete]").forEach((btn) => {
      btn.addEventListener("click", () => deleteGateway(btn.dataset.delete));
    });
    $("gatewayForm").addEventListener("submit", saveGateway);
  } catch (err) {
    showError(err);
  }
}

function field(id, label, value, placeholder) {
  return (
    '<label>' + esc(label) +
    '<input id="' + id + '" value="' + esc(value) + '" placeholder="' + esc(placeholder || "") + '" />' +
    "</label>"
  );
}

function gatewayRow(g) {
  return (
    "<tr>" +
    "<td>" + esc(g.label || "—") + "</td>" +
    "<td>" + esc(g.provider || "—") + "</td>" +
    "<td>" + esc(g.merchantName || "—") + "</td>" +
    "<td>" + esc(g.upiId || "—") + "</td>" +
    '<td><span class="pill ' + (g.isActive ? "APPROVED" : "REJECTED") + '">' +
      (g.isActive ? "Active" : "Off") + "</span></td>" +
    '<td class="actions">' +
      '<button class="btn small" data-edit="' + esc(g.id) + '">Edit</button>' +
      '<button class="btn small" data-toggle="' + esc(g.id) + '" data-next="' + (g.isActive ? "0" : "1") + '">' +
        (g.isActive ? "Turn off" : "Turn on") + "</button>" +
      '<button class="btn small danger" data-delete="' + esc(g.id) + '">Delete</button>' +
    "</td></tr>"
  );
}

async function saveGateway(event) {
  event.preventDefault();
  const body = {
    label: $("label").value.trim(),
    provider: $("provider").value,
    merchantName: $("merchantName").value.trim(),
    upiId: $("upiId").value.trim(),
    keyId: $("keyId").value.trim(),
    keySecret: $("keySecret").value.trim(),
    webhookSecret: $("webhookSecret").value.trim(),
    isActive: $("isActive").checked,
    sortOrder: Number($("sortOrder").value || 0)
  };
  try {
    if (state.editingGatewayId) {
      await api("/admin/payment-gateways/" + encodeURIComponent(state.editingGatewayId), { method: "PATCH", body });
      toast("Merchant account updated.");
    } else {
      await api("/admin/payment-gateways", { method: "POST", body });
      toast("Merchant account connected.");
    }
    state.editingGatewayId = "";
    loadGateways();
  } catch (err) {
    toast(err.message, true);
  }
}

async function toggleGateway(id, next) {
  try {
    await api("/admin/payment-gateways/" + encodeURIComponent(id), { method: "PATCH", body: { isActive: next } });
    toast(next ? "Merchant account turned on." : "Merchant account turned off.");
    loadGateways();
  } catch (err) {
    toast(err.message, true);
  }
}

async function deleteGateway(id) {
  if (!confirm("Delete this merchant account?")) return;
  try {
    await api("/admin/payment-gateways/" + encodeURIComponent(id), { method: "DELETE" });
    toast("Merchant account deleted.");
    loadGateways();
  } catch (err) {
    toast(err.message, true);
  }
}

/* ---------------------------------------------------------- lists/tables */

function genericTable(rows) {
  if (!Array.isArray(rows) || rows.length === 0) {
    return '<div class="panel"><span class="muted">No records.</span></div>';
  }
  const keys = Array.from(
    rows.slice(0, 8).reduce((set, row) => {
      Object.keys(row || {}).forEach((k) => set.add(k));
      return set;
    }, new Set())
  );
  const head = keys.map((k) => "<th>" + esc(k.replace(/([A-Z])/g, " $1").replace(/^./, (c) => c.toUpperCase())) + "</th>").join("");
  const body = rows
    .map((row) => "<tr>" + keys.map((k) => "<td>" + cell(row[k], k) + "</td>").join("") + "</tr>")
    .join("");
  return '<div class="table-wrap"><table><thead><tr>' + head + "</tr></thead><tbody>" + body + "</tbody></table></div>";
}

function cell(value, key) {
  if (value === null || value === undefined || value === "") return '<span class="muted">—</span>';
  if (typeof value === "boolean") return value ? "Yes" : "No";
  if (typeof value === "object") return esc(JSON.stringify(value));
  const text = String(value);
  if (/status|state/i.test(key)) return '<span class="pill ' + esc(text.toUpperCase()) + '">' + esc(text) + "</span>";
  if (/amount|balance/i.test(key)) return esc(money(value));
  return esc(text);
}

function filterBar(id, placeholder, current) {
  return (
    '<div class="panel"><form id="' + id + '" class="row">' +
    '<label>Search<input id="filterInput" value="' + esc(current || "") + '" placeholder="' + esc(placeholder) + '" /></label>' +
    '<button class="btn" type="submit">Apply</button></form></div>'
  );
}

async function loadOrders() {
  try {
    const items = await api("/admin/payment-orders");
    $("content").innerHTML = '<div class="panel"><h3>UPI payment orders</h3>' + genericTable(items) + "</div>";
  } catch (err) {
    showError(err);
  }
}

async function loadDeposits() {
  try {
    const items = await api("/admin/deposits");
    $("content").innerHTML =
      '<div class="panel"><h3>Deposit requests</h3>' + genericTable(items) + "</div>" +
      '<div class="panel"><h3>Review a deposit</h3>' +
      '<div class="note">Order ID comes from the table above. Approve credits the member wallet.</div>' +
      '<form id="depositReview" class="row">' +
      '<label>Order ID<input id="reviewId" placeholder="DEP-…" /></label>' +
      '<label>Note<input id="reviewNote" placeholder="Optional note" /></label>' +
      '<button class="btn primary" type="submit" data-action="APPROVE">Approve</button>' +
      '<button class="btn danger" type="submit" data-action="REJECT">Reject</button>' +
      "</form></div>";
    $("depositReview").querySelectorAll("button[data-action]").forEach((btn) => {
      btn.addEventListener("click", (event) => reviewRecord(event, "deposits", btn.dataset.action, loadDeposits));
    });
  } catch (err) {
    showError(err);
  }
}

async function loadWithdrawals() {
  try {
    const items = await api("/admin/withdrawals");
    $("content").innerHTML =
      '<div class="panel"><h3>Withdrawal requests</h3>' + genericTable(items) + "</div>" +
      '<div class="panel"><h3>Review a withdrawal</h3>' +
      '<div class="note">Approve pays out the amount. Reject returns the money to the wallet.</div>' +
      '<form id="withdrawalReview" class="row">' +
      '<label>Request ID<input id="reviewId" placeholder="WDR-…" /></label>' +
      '<label>Note<input id="reviewNote" placeholder="Optional note" /></label>' +
      '<button class="btn primary" type="submit" data-action="APPROVE">Approve</button>' +
      '<button class="btn danger" type="submit" data-action="REJECT">Reject</button>' +
      "</form></div>";
    $("withdrawalReview").querySelectorAll("button[data-action]").forEach((btn) => {
      btn.addEventListener("click", (event) => reviewRecord(event, "withdrawals", btn.dataset.action, loadWithdrawals));
    });
  } catch (err) {
    showError(err);
  }
}

async function reviewRecord(event, kind, action, reload) {
  event.preventDefault();
  const id = $("reviewId").value.trim();
  const adminNote = $("reviewNote").value.trim();
  if (!id) {
    toast("Enter the record ID.", true);
    return;
  }
  try {
    await api("/admin/" + kind + "/" + encodeURIComponent(id) + "/review", {
      method: "PATCH",
      body: { action, adminNote }
    });
    toast(action === "APPROVE" ? "Approved." : "Rejected.");
    $("reviewId").value = "";
    reload();
  } catch (err) {
    toast(err.message, true);
  }
}

async function loadMembers() {
  try {
    const items = await api("/admin/users?search=" + encodeURIComponent(state.filters.members || ""));
    $("content").innerHTML =
      filterBar("memberFilter", "Name, phone or member ID", state.filters.members) +
      '<div class="panel"><h3>Members</h3>' + genericTable(items) + "</div>" +
      '<div class="panel"><h3>Member actions</h3>' +
      '<form id="memberAction" class="row">' +
      '<label>Member ID<input id="memberId" placeholder="member id from the table" /></label>' +
      '<label>Action<select id="memberActionType">' +
      '<option value="status">Change status</option>' +
      '<option value="credit">Add money (credit)</option>' +
      '<option value="debit">Cut money (debit)</option>' +
      "</select></label>" +
      '<label>Value<input id="memberValue" placeholder="Active / Suspended / Blocked, or amount" /></label>' +
      '<label>Reason<input id="memberReason" placeholder="Reason or note" /></label>' +
      '<button class="btn primary" type="submit">Apply</button>' +
      "</form></div>";
    $("memberFilter").addEventListener("submit", (event) => {
      event.preventDefault();
      state.filters.members = $("filterInput").value.trim();
      loadMembers();
    });
    $("memberAction").addEventListener("submit", applyMemberAction);
  } catch (err) {
    showError(err);
  }
}

async function applyMemberAction(event) {
  event.preventDefault();
  const id = $("memberId").value.trim();
  const type = $("memberActionType").value;
  const value = $("memberValue").value.trim();
  const reason = $("memberReason").value.trim();
  if (!id || !value) {
    toast("Enter the member ID and a value.", true);
    return;
  }
  try {
    if (type === "status") {
      await api("/admin/users/" + encodeURIComponent(id) + "/status", {
        method: "PATCH",
        body: { status: value, reason }
      });
      toast("Member status changed.");
    } else {
      await api("/admin/users/" + encodeURIComponent(id) + "/wallet-adjust", {
        method: "POST",
        body: { direction: type === "credit" ? "CREDIT" : "DEBIT", amount: Number(value), reason }
      });
      toast("Wallet updated.");
    }
    loadMembers();
  } catch (err) {
    toast(err.message, true);
  }
}

async function loadPassbook() {
  try {
    const items = await api("/admin/passbook");
    $("content").innerHTML = '<div class="panel"><h3>Passbook entries</h3>' + genericTable(items) + "</div>";
  } catch (err) {
    showError(err);
  }
}

/* --------------------------------------------------------------- helpers */

function showError(err) {
  $("content").innerHTML =
    '<div class="panel"><h3>Could not load this page</h3><p class="muted">' + esc(err.message) + "</p></div>";
}

/* -------------------------------------------------------------- config */

async function loadConfigPage() {
  try {
    const c = await api("/admin/config");
    state.config = c;
    $("content").innerHTML =
      '<div class="panel"><h3>App configuration</h3>' +
      '<form id="configForm">' +
      '<div class="row">' +
      field("cfgMarqueeText", "Marquee text", c.marqueeText || "", "") +
      '<label style="flex:0 0 auto"><input type="checkbox" id="cfgMarqueeActive" style="width:auto"' + (c.marqueeActive ? " checked" : "") + ' /> Marquee active</label>' +
      '</div>' +
      '<div class="row">' +
      field("cfgHomeBannerTitle", "Home banner title", c.homeBannerTitle || "", "") +
      field("cfgHomeBannerSubtitle", "Home banner subtitle", c.homeBannerSubtitle || "", "") +
      field("cfgAppVersion", "App version", c.appVersion || "", "") +
      '</div>' +
      '<div class="row">' +
      field("cfgSupportPhone", "Support phone", c.supportPhone || "", "") +
      field("cfgSupportWhatsapp", "Support WhatsApp", c.supportWhatsapp || "", "") +
      field("cfgSupportTelegram", "Support Telegram", c.supportTelegram || "", "") +
      '</div>' +
      '<div class="row">' +
      field("cfgSupportEmail", "Support email", c.supportEmail || "", "") +
      field("cfgSupportHours", "Support hours", c.supportHours || "", "") +
      '</div>' +
      '<div class="row">' +
      field("cfgMinBid", "Minimum bid", c.minBid ?? "", "") +
      field("cfgMaxBid", "Maximum bid", c.maxBid ?? "", "") +
      field("cfgReferralBonusAmount", "Referral bonus amount", c.referralBonusAmount ?? "", "") +
      '</div>' +
      '<div class="row">' +
      '<label style="flex:0 0 auto"><input type="checkbox" id="cfgMaintenanceMode" style="width:auto"' + (c.maintenanceMode ? " checked" : "") + ' /> Maintenance mode</label>' +
      '<label style="flex:0 0 auto"><input type="checkbox" id="cfgReferralEnabled" style="width:auto"' + (c.referralEnabled ? " checked" : "") + ' /> Referrals enabled</label>' +
      '</div>' +
      '<div class="row">' +
      field("cfgMaintenanceMessage", "Maintenance message", c.maintenanceMessage || "", "") +
      field("cfgReferralBannerText", "Referral banner text", c.referralBannerText || "", "") +
      '</div>' +
      '<button class="btn primary" type="submit">Save configuration</button>' +
      '</form></div>';
    $("configForm").addEventListener("submit", saveConfig);
  } catch (err) {
    showError(err);
  }
}

async function saveConfig(event) {
  event.preventDefault();
  const body = {
    marqueeText: $("cfgMarqueeText").value.trim(),
    marqueeActive: $("cfgMarqueeActive").checked,
    homeBannerTitle: $("cfgHomeBannerTitle").value.trim(),
    homeBannerSubtitle: $("cfgHomeBannerSubtitle").value.trim(),
    appVersion: $("cfgAppVersion").value.trim(),
    supportPhone: $("cfgSupportPhone").value.trim(),
    supportWhatsapp: $("cfgSupportWhatsapp").value.trim(),
    supportTelegram: $("cfgSupportTelegram").value.trim(),
    supportEmail: $("cfgSupportEmail").value.trim(),
    supportHours: $("cfgSupportHours").value.trim(),
    minBid: Number($("cfgMinBid").value || 0),
    maxBid: Number($("cfgMaxBid").value || 0),
    referralBonusAmount: Number($("cfgReferralBonusAmount").value || 0),
    maintenanceMode: $("cfgMaintenanceMode").checked,
    maintenanceMessage: $("cfgMaintenanceMessage").value.trim(),
    referralEnabled: $("cfgReferralEnabled").checked,
    referralBannerText: $("cfgReferralBannerText").value.trim()
  };
  try {
    await api("/admin/config", { method: "PUT", body });
    toast("Configuration saved.");
    loadConfigPage();
  } catch (err) {
    toast(err.message, true);
  }
}

/* -------------------------------------------------------------- markets */

async function loadMarkets() {
  try {
    const items = await api("/admin/markets");
    $("content").innerHTML =
      '<div class="panel"><h3>Markets</h3>' + genericTable(items) + '</div>' +
      '<div class="panel"><h3>Create market</h3>' +
      '<form id="marketCreate" class="row">' +
      field("mkName", "Market name", "", "ANMOL MORNING") +
      field("mkOpen", "Open time", "", "10:20 AM") +
      field("mkClose", "Close time", "", "12:00 PM") +
      '<label>Status mode<select id="mkMode"><option value="RUNNING_NOW">RUNNING_NOW</option><option value="RESULT_DECLARED">RESULT_DECLARED</option><option value="CLOSED">CLOSED</option></select></label>' +
      field("mkSort", "Sort order", "99", "99") +
      '<label style="flex:0 0 auto"><input type="checkbox" id="mkOpenFlag" style="width:auto" checked /> Open</label>' +
      '<label style="flex:0 0 auto"><input type="checkbox" id="mkPlay" style="width:auto" checked /> Play enabled</label>' +
      '<button class="btn primary" type="submit">Create</button>' +
      '</form></div>' +
      '<div class="panel"><h3>Update market</h3>' +
      '<form id="marketUpdate" class="row">' +
      field("muId", "Market ID", "", "mkt-1") +
      field("muName", "Name (optional)", "", "") +
      field("muOpen", "Open time (optional)", "", "") +
      field("muClose", "Close time (optional)", "", "") +
      field("muResult", "Result display (optional)", "", "") +
      '<label>Status mode<select id="muMode"><option value="">(keep)</option><option value="RUNNING_NOW">RUNNING_NOW</option><option value="RESULT_DECLARED">RESULT_DECLARED</option><option value="CLOSED">CLOSED</option></select></label>' +
      field("muSort", "Sort order (optional)", "", "") +
      '<label style="flex:0 0 auto"><input type="checkbox" id="muOpenFlag" style="width:auto" /> Open</label>' +
      '<label style="flex:0 0 auto"><input type="checkbox" id="muPlay" style="width:auto" /> Play enabled</label>' +
      '<button class="btn" type="submit">Update</button>' +
      '</form></div>' +
      '<div class="panel"><h3>Reorder markets</h3>' +
      '<form id="marketReorder" class="row">' +
      field("mrIds", "Ordered IDs (comma separated)", "", "mkt-1, mkt-2, …") +
      '<button class="btn" type="submit">Reorder</button>' +
      '</form></div>' +
      '<div class="panel"><h3>Bulk settle market bids</h3>' +
      '<form id="marketSettle" class="row">' +
      field("msMarket", "Market ID or name", "", "mkt-1 or KALYAN") +
      field("msOpen", "Open panna", "", "") +
      field("msJodi", "Jodi", "", "") +
      field("msClose", "Close panna", "", "") +
      '<label>Session<select id="msSession"><option value="ALL">ALL</option><option value="OPEN">OPEN</option><option value="CLOSE">CLOSE</option></select></label>' +
      '<button class="btn primary" type="submit">Settle</button>' +
      '</form></div>' +
      '<div class="panel"><h3>Update market charts</h3>' +
      '<form id="marketCharts" class="row">' +
      field("mcId", "Market ID", "", "mkt-1") +
      '<label style="flex:1 1 100%">Rows (one per line: date,result)<textarea id="mcRows" rows="4" style="width:100%"></textarea></label>' +
      '<button class="btn" type="submit">Save charts</button>' +
      '</form></div>';
    $("marketCreate").addEventListener("submit", createMarket);
    $("marketUpdate").addEventListener("submit", updateMarket);
    $("marketReorder").addEventListener("submit", reorderMarkets);
    $("marketSettle").addEventListener("submit", settleMarketBids);
    $("marketCharts").addEventListener("submit", updateMarketCharts);
  } catch (err) {
    showError(err);
  }
}

async function createMarket(event) {
  event.preventDefault();
  const body = {
    marketName: $("mkName").value.trim(),
    openTime: $("mkOpen").value.trim(),
    closeTime: $("mkClose").value.trim(),
    statusMode: $("mkMode").value,
    playEnabled: $("mkPlay").checked,
    isOpen: $("mkOpenFlag").checked,
    sortOrder: Number($("mkSort").value || 99)
  };
  try {
    await api("/admin/markets", { method: "POST", body });
    toast("Market created.");
    loadMarkets();
  } catch (err) { toast(err.message, true); }
}

async function updateMarket(event) {
  event.preventDefault();
  const id = $("muId").value.trim();
  if (!id) { toast("Enter a market ID.", true); return; }
  const patch = {};
  if ($("muName").value.trim()) patch.marketName = $("muName").value.trim();
  if ($("muOpen").value.trim()) patch.openTime = $("muOpen").value.trim();
  if ($("muClose").value.trim()) patch.closeTime = $("muClose").value.trim();
  if ($("muResult").value.trim()) patch.resultDisplay = $("muResult").value.trim();
  if ($("muMode").value) patch.statusMode = $("muMode").value;
  if ($("muSort").value.trim()) patch.sortOrder = Number($("muSort").value);
  patch.isOpen = $("muOpenFlag").checked;
  patch.playEnabled = $("muPlay").checked;
  try {
    const r = await api("/admin/markets/" + encodeURIComponent(id), { method: "PATCH", body: patch });
    const pushMsg = r && r.push ? (r.push.ok ? ` Push sent (${r.push.sent}).` : ` Push failed: ${r.push.error || "unknown"}.`) : "";
    toast("Market updated." + pushMsg);
    loadMarkets();
  } catch (err) { toast(err.message, true); }
}

async function reorderMarkets(event) {
  event.preventDefault();
  const orderedIds = $("mrIds").value.split(",").map((s) => s.trim()).filter(Boolean);
  try {
    await api("/admin/markets/reorder", { method: "PATCH", body: { orderedIds } });
    toast("Markets reordered.");
    loadMarkets();
  } catch (err) { toast(err.message, true); }
}

async function settleMarketBids(event) {
  event.preventDefault();
  const market = $("msMarket").value.trim();
  if (!market) { toast("Enter a market.", true); return; }
  const body = {
    openPanna: $("msOpen").value.trim(),
    jodi: $("msJodi").value.trim(),
    closePanna: $("msClose").value.trim(),
    session: $("msSession").value
  };
  try {
    const r = await api("/admin/markets/" + encodeURIComponent(market) + "/settle-bids", { method: "POST", body });
    toast("Settled. " + JSON.stringify(r));
    loadMarkets();
  } catch (err) { toast(err.message, true); }
}

async function updateMarketCharts(event) {
  event.preventDefault();
  const id = $("mcId").value.trim();
  const rows = $("mcRows").value.trim().split("\n").map((line) => {
    const parts = line.split(/[,|]/).map((s) => s.trim());
    return [parts[0] || "", parts[1] || ""];
  }).filter((r) => r[0] || r[1]);
  try {
    await api("/admin/markets/" + encodeURIComponent(id) + "/charts", { method: "PUT", body: { rows } });
    toast("Charts updated.");
  } catch (err) { toast(err.message, true); }
}

/* --------------------------------------------------------------- bids */

async function loadBids() {
  try {
    const qs = new URLSearchParams();
    const market = (state.filters.bidsMarket || "").trim();
    const date = (state.filters.bidsDate || "").trim();
    const user = (state.filters.bidsUser || "").trim();
    const status = (state.filters.bidsStatus || "").trim();
    if (market) qs.set("market", market);
    if (date) qs.set("date", date);
    if (user) qs.set("user", user);
    if (status) qs.set("status", status);
    const items = await api("/admin/bids" + (qs.toString() ? "?" + qs.toString() : ""));
    $("content").innerHTML =
      '<div class="panel"><h3>Bids</h3>' + genericTable(items) + '</div>' +
      '<div class="panel"><h3>Filter bids</h3>' +
      '<form id="bidFilter" class="row">' +
      field("bfMarket", "Market", market, "") +
      field("bfDate", "Date", date, "") +
      field("bfUser", "User", user, "") +
      field("bfStatus", "Status", status, "PLACED / WON / LOST") +
      '<button class="btn" type="submit">Apply</button>' +
      '</form></div>' +
      '<div class="panel"><h3>Settle a bid</h3>' +
      '<form id="bidSettle" class="row">' +
      field("bsId", "Bid ID", "", "BID-…") +
      '<label>Outcome<select id="bsOutcome"><option value="WON">WON</option><option value="LOST">LOST</option><option value="REFUNDED">REFUNDED</option></select></label>' +
      field("bsPayout", "Payout amount (optional)", "", "") +
      '<button class="btn primary" type="submit">Settle</button>' +
      '</form></div>';
    $("bidFilter").addEventListener("submit", (e) => {
      e.preventDefault();
      state.filters.bidsMarket = $("bfMarket").value.trim();
      state.filters.bidsDate = $("bfDate").value.trim();
      state.filters.bidsUser = $("bfUser").value.trim();
      state.filters.bidsStatus = $("bfStatus").value.trim();
      loadBids();
    });
    $("bidSettle").addEventListener("submit", settleBid);
  } catch (err) {
    showError(err);
  }
}

async function settleBid(event) {
  event.preventDefault();
  const id = $("bsId").value.trim();
  if (!id) { toast("Enter a bid ID.", true); return; }
  const body = { outcome: $("bsOutcome").value };
  const payout = $("bsPayout").value.trim();
  if (payout) body.payoutAmount = Number(payout);
  try {
    await api("/admin/bids/" + encodeURIComponent(id) + "/settle", { method: "PATCH", body });
    toast("Bid settled.");
    loadBids();
  } catch (err) { toast(err.message, true); }
}

/* ----------------------------------------------------------- referrals */

async function loadReferrals() {
  try {
    const o = await api("/admin/referrals");
    $("content").innerHTML =
      '<div class="cards">' +
      card("Referrals enabled", o.referralEnabled ? "Yes" : "No") +
      card("Bonus amount", money(o.referralBonusAmount), true) +
      card("Total referred", o.totalReferredUsers) +
      card("Active referrers", o.activeReferrersCount) +
      '</div>' +
      '<div class="panel"><h3>Referrers</h3>' + genericTable(o.entries || []) + '</div>';
  } catch (err) {
    showError(err);
  }
}

/* ------------------------------------------------------------- tickets */

async function loadTickets() {
  try {
    const items = await api("/admin/support/tickets");
    $("content").innerHTML =
      '<div class="panel"><h3>Support tickets</h3>' + genericTable(items) + '</div>' +
      '<div class="panel"><h3>Update a ticket</h3>' +
      '<form id="ticketUpdate" class="row">' +
      field("tuId", "Ticket ID", "", "TKT-…") +
      '<label>Status<select id="tuStatus"><option value="">(keep)</option><option value="OPEN">OPEN</option><option value="IN_PROGRESS">IN_PROGRESS</option><option value="RESOLVED">RESOLVED</option></select></label>' +
      field("tuReply", "Admin reply (optional)", "", "") +
      '<button class="btn primary" type="submit">Update</button>' +
      '</form></div>';
    $("ticketUpdate").addEventListener("submit", updateTicket);
  } catch (err) {
    showError(err);
  }
}

async function updateTicket(event) {
  event.preventDefault();
  const id = $("tuId").value.trim();
  if (!id) { toast("Enter a ticket ID.", true); return; }
  const body = {};
  if ($("tuStatus").value) body.status = $("tuStatus").value;
  if ($("tuReply").value.trim()) body.adminReply = $("tuReply").value.trim();
  try {
    await api("/admin/support/tickets/" + encodeURIComponent(id), { method: "PATCH", body });
    toast("Ticket updated.");
    loadTickets();
  } catch (err) { toast(err.message, true); }
}

/* --------------------------------------------------- announcements */

async function loadAnnouncements() {
  try {
    const items = await api("/admin/announcements");
    $("content").innerHTML =
      '<div class="panel"><h3>Announcements</h3>' + genericTable(items) + '</div>' +
      '<div class="panel"><h3>Create announcement</h3>' +
      '<form id="annCreate" class="row">' +
      field("acTitle", "Title", "", "") +
      field("acSummary", "Summary", "", "") +
      field("acBadge", "Badge", "ADMIN", "") +
      '<button class="btn primary" type="submit">Create</button>' +
      '</form></div>' +
      '<div class="panel"><h3>Update announcement</h3>' +
      '<form id="annUpdate" class="row">' +
      field("auId", "Announcement ID", "", "ANN-…") +
      field("auTitle", "Title (optional)", "", "") +
      field("auSummary", "Summary (optional)", "", "") +
      field("auBadge", "Badge (optional)", "", "") +
      '<label style="flex:0 0 auto"><input type="checkbox" id="auPinned" style="width:auto" /> Pinned</label>' +
      '<button class="btn" type="submit">Update</button>' +
      '</form></div>' +
      '<div class="panel"><h3>Delete announcement</h3>' +
      '<form id="annDelete" class="row">' +
      field("adId", "Announcement ID", "", "ANN-…") +
      '<button class="btn danger" type="submit">Delete</button>' +
      '</form></div>';
    $("annCreate").addEventListener("submit", createAnnouncement);
    $("annUpdate").addEventListener("submit", updateAnnouncement);
    $("annDelete").addEventListener("submit", deleteAnnouncement);
  } catch (err) {
    showError(err);
  }
}

async function createAnnouncement(event) {
  event.preventDefault();
  const body = {
    title: $("acTitle").value.trim(),
    summary: $("acSummary").value.trim(),
    badge: $("acBadge").value.trim() || "ADMIN"
  };
  try {
          const r = await api("/admin/announcements", { method: "POST", body });
      const pushMsg = r && r.push ? (r.push.ok ? ` Push sent (${r.push.sent}).` : ` Push failed: ${r.push.error || "unknown"}.`) : "";
      toast("Announcement created." + pushMsg);
    loadAnnouncements();
  } catch (err) { toast(err.message, true); }
}

async function updateAnnouncement(event) {
  event.preventDefault();
  const id = $("auId").value.trim();
  if (!id) { toast("Enter an announcement ID.", true); return; }
  const patch = {};
  if ($("auTitle").value.trim()) patch.title = $("auTitle").value.trim();
  if ($("auSummary").value.trim()) patch.summary = $("auSummary").value.trim();
  if ($("auBadge").value.trim()) patch.badge = $("auBadge").value.trim();
  patch.isPinned = $("auPinned").checked;
  try {
    await api("/admin/announcements/" + encodeURIComponent(id), { method: "PATCH", body: patch });
    toast("Announcement updated.");
    loadAnnouncements();
  } catch (err) { toast(err.message, true); }
}

async function deleteAnnouncement(event) {
  event.preventDefault();
  const id = $("adId").value.trim();
  if (!id) { toast("Enter an announcement ID.", true); return; }
  if (!confirm("Delete this announcement?")) return;
  try {
    await api("/admin/announcements/" + encodeURIComponent(id), { method: "DELETE" });
    toast("Announcement deleted.");
    loadAnnouncements();
  } catch (err) { toast(err.message, true); }
}

/* ----------------------------------------------------------- broadcast */

async function loadBroadcast() {
  $("content").innerHTML =
    '<div class="panel"><h3>Broadcast notification</h3>' +
    '<form id="broadcastForm" class="row">' +
    field("bcTitle", "Title", "", "") +
    field("bcBody", "Message body", "", "") +
    '<label>Category<select id="bcCategory"><option value="ANNOUNCEMENT">ANNOUNCEMENT</option><option value="PROMO">PROMO</option><option value="ALERT">ALERT</option></select></label>' +
    '<button class="btn primary" type="submit">Broadcast to all members</button>' +
    '</form></div>';
  $("broadcastForm").addEventListener("submit", sendBroadcast);
}

async function sendBroadcast(event) {
  event.preventDefault();
  const body = {
    title: $("bcTitle").value.trim(),
    body: $("bcBody").value.trim(),
    category: $("bcCategory").value
  };
  try {
    const r = await api("/admin/notifications/broadcast", { method: "POST", body });
    const pushMsg = r && r.push ? (r.push.ok ? ` Push sent (${r.push.sent}).` : ` Push failed: ${r.push.error || "unknown"}.`) : "";
    toast("Notification broadcast published." + pushMsg);
    $("bcTitle").value = "";
    $("bcBody").value = "";
  } catch (err) { toast(err.message, true); }
}

/* --------------------------------------------------------------- audit */

async function loadAudit() {
  try {
    const items = await api("/admin/audit-logs");
    $("content").innerHTML = '<div class="panel"><h3>Audit logs</h3>' + genericTable(items) + '</div>';
  } catch (err) {
    showError(err);
  }
}

/* ------------------------------------------------------------- bootstrap */

document.addEventListener("DOMContentLoaded", () => {
  $("loginForm").addEventListener("submit", signIn);
  $("logoutBtn").addEventListener("click", () => signOut(false));
  $("refreshBtn").addEventListener("click", () => go(state.page));
  if (state.token) {
    showApp();
  } else {
    $("loginView").hidden = false;
  }
});
