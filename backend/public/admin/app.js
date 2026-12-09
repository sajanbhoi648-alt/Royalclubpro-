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
  ["gateways", "Payment Gateway"],
  ["orders", "Payment Orders"],
  ["deposits", "Deposits"],
  ["withdrawals", "Withdrawals"],
  ["members", "Members"],
  ["passbook", "Passbook"]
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
    gateways: loadGateways,
    orders: loadOrders,
    deposits: loadDeposits,
    withdrawals: loadWithdrawals,
    members: loadMembers,
    passbook: loadPassbook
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
