const params = new URLSearchParams(window.location.search);
let marketId = params.get("market")?.trim() ?? "";
const marketName = params.get("name")?.trim() || "Royal Club Pro Market";
const configuredApiUrl =
  typeof window.LANDING_CONFIG?.apiBaseUrl === "string"
    ? window.LANDING_CONFIG.apiBaseUrl.trim()
    : "";
const apiBaseUrl = configuredApiUrl.replace(/\/+$/, "");

const MAX_WEEKS = 18;
const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

const titleElement = document.querySelector("#chart-page-title");
const statusElement = document.querySelector("#chart-status");
const tableElement = document.querySelector("#chart-table");
const tableBodyElement = document.querySelector("#chart-table-body");
const refreshButton = document.querySelector("#chart-refresh");
const jodiTab = document.querySelector("#chart-tab-jodi");
const panelTab = document.querySelector("#chart-tab-panel");

// "Jodi Chart" shows the 2 digit jodi, "Panel Chart" shows open panna, jodi and close panna.
let activeTab = params.get("mode") === "Jodi" ? "jodi" : "panel";
let latestEntries = [];

const escapeHtml = (value) =>
  String(value).replace(
    /[&<>"']/g,
    (character) =>
      ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#039;",
      })[character],
  );

// Same red jodi pairs as the app.
const RED_JODIS = new Set([
  "00", "05", "11", "16", "22", "27", "33", "38", "44", "49",
  "50", "55", "61", "66", "72", "77", "83", "88", "94", "99",
]);

const parseResultParts = (rawResult) => {
  const cleaned = String(rawResult ?? "").trim();
  const fullMatch = /^(\d{3}|\*{3})-(\d{2}|\d\*|\*\d|\*{2})-(\d{3}|\*{3})$/.exec(cleaned);
  if (fullMatch) {
    return { openPanna: fullMatch[1], jodi: fullMatch[2], closePanna: fullMatch[3] };
  }
  const openMatch = /^(\d{3})-(\d)\*?$/.exec(cleaned);
  if (openMatch) {
    return { openPanna: openMatch[1], jodi: `${openMatch[2]}*`, closePanna: "***" };
  }
  const closeMatch = /^\*?-(\d)-(\d{3})$/.exec(cleaned);
  if (closeMatch) {
    return { openPanna: "***", jodi: `*${closeMatch[1]}`, closePanna: closeMatch[2] };
  }
  return { openPanna: "***", jodi: "**", closePanna: "***" };
};

const toUtcDate = (isoDate) => {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(isoDate ?? "").trim());
  if (!match) return null;
  return new Date(Date.UTC(Number(match[1]), Number(match[2]) - 1, Number(match[3])));
};

const formatIsoDate = (date) => {
  const year = date.getUTCFullYear();
  const month = String(date.getUTCMonth() + 1).padStart(2, "0");
  const day = String(date.getUTCDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};

// Admin chart rows look like ["Dec 15", "123-45-678"]; turn them into dated entries.
const rowsToEntries = (rows) => {
  const now = new Date();
  const entries = [];
  for (const row of Array.isArray(rows) ? rows : []) {
    if (!Array.isArray(row) || row.length < 2) continue;
    const label = String(row[0] ?? "").trim();
    const result = String(row[1] ?? "").trim();
    const match = /^([A-Za-z]{3})\s+(\d{1,2})$/.exec(label);
    if (!match || !result) continue;
    const monthIndex = MONTHS.findIndex(
      (month) => month.toLowerCase() === match[1].toLowerCase(),
    );
    if (monthIndex < 0) continue;
    let date = new Date(Date.UTC(now.getUTCFullYear(), monthIndex, Number(match[2])));
    if (date.getTime() > now.getTime()) {
      date = new Date(Date.UTC(now.getUTCFullYear() - 1, monthIndex, Number(match[2])));
    }
    entries.push({ date: formatIsoDate(date), result });
  }
  return entries;
};

// One table for every day: open panna, jodi and close panna together.
const buildWeeklyRows = (entries) => {
  const byDate = new Map();
  for (const entry of entries) {
    if (!entry || typeof entry.date !== "string" || typeof entry.result !== "string") continue;
    if (!toUtcDate(entry.date)) continue;
    byDate.set(entry.date, entry.result);
  }

  const weeks = new Map();
  for (const dateStr of byDate.keys()) {
    const date = toUtcDate(dateStr);
    if (!date) continue;
    const weekday = (date.getUTCDay() + 6) % 7;
    const monday = new Date(date);
    monday.setUTCDate(date.getUTCDate() - weekday);
    const mondayKey = formatIsoDate(monday);
    if (!weeks.has(mondayKey)) {
      const days = [];
      for (let offset = 0; offset < 7; offset += 1) {
        const dayDate = new Date(monday);
        dayDate.setUTCDate(monday.getUTCDate() + offset);
        days.push(formatIsoDate(dayDate));
      }
      const sunday = new Date(monday);
      sunday.setUTCDate(monday.getUTCDate() + 6);
      weeks.set(mondayKey, { start: mondayKey, end: formatIsoDate(sunday), days });
    }
  }

  return [...weeks.values()]
    .sort((a, b) => a.start.localeCompare(b.start))
    .slice(-MAX_WEEKS)
    .map((week) => {
      const cells = week.days
        .map((dayStr) => {
          const raw = byDate.get(dayStr);
          const parts = raw
            ? parseResultParts(raw)
            : { openPanna: "***", jodi: "**", closePanna: "***" };
          const pending = parts.jodi.includes("*") || parts.jodi.includes("-");
          const red = !pending && RED_JODIS.has(parts.jodi);
          const cls = `${pending ? " pending" : ""}${red ? " red-digit" : ""}`;
          if (activeTab === "jodi") {
            return `<td class="chart-day-cell"><span class="tbb${cls}">${escapeHtml(parts.jodi)}</span></td>`;
          }
          const openDigits = parts.openPanna.padEnd(3, "*").slice(0, 3).split("");
          const closeDigits = parts.closePanna.padEnd(3, "*").slice(0, 3).split("");
          const vertical = (digits) =>
            digits.map((digit) => `<span>${escapeHtml(digit)}</span>`).join("");
          return `
            <td class="chart-day-cell">
              <div class="chart-panel-cell${cls}">
                <span class="tnn">${vertical(openDigits)}</span>
                <span class="tbb">${escapeHtml(parts.jodi)}</span>
                <span class="tnn">${vertical(closeDigits)}</span>
              </div>
            </td>
          `;
        })
        .join("");

      return `
        <tr>
          <td class="chart-date-cell">
            <span class="chart-week-date">${escapeHtml(week.start)}</span>
            <span class="chart-week-to">To</span>
            <span class="chart-week-date">${escapeHtml(week.end)}</span>
          </td>
          ${cells}
        </tr>
      `;
    })
    .join("");
};

const readCachedHistory = () => {
  try {
    const fromUrl = JSON.parse(params.get("history") || "[]");
    if (Array.isArray(fromUrl) && fromUrl.length > 0) return fromUrl;
  } catch {
    // Fall through to browser storage.
  }

  try {
    const keys = [
      `royal-club-chart:${marketId}`,
      `royal-club-chart:${marketName.toLowerCase()}`,
    ];
    for (const key of keys) {
      const stored = JSON.parse(window.localStorage.getItem(key) || "[]");
      if (Array.isArray(stored) && stored.length > 0) return stored;
    }
  } catch {
    // Missing storage is handled as an empty chart.
  }

  return [];
};

const saveCachedHistory = (entries) => {
  try {
    const payload = JSON.stringify(entries.slice(-120));
    if (marketId) window.localStorage.setItem(`royal-club-chart:${marketId}`, payload);
    window.localStorage.setItem(`royal-club-chart:${marketName.toLowerCase()}`, payload);
  } catch {
    // Ignore storage quota errors.
  }
};

let cachedEntries = readCachedHistory().filter(
  (entry) =>
    entry &&
    typeof entry === "object" &&
    typeof entry.date === "string" &&
    typeof entry.result === "string",
);

const renderChart = (entries, message) => {
  const markup = buildWeeklyRows(entries);
  tableBodyElement.innerHTML = markup;
  tableElement.hidden = !markup;
  statusElement.textContent = message;
  statusElement.hidden = !message;
};

const loadChart = async () => {
  refreshButton.disabled = true;
  if (cachedEntries.length > 0) {
    renderChart(cachedEntries, "");
  } else {
    statusElement.textContent = "Loading chart...";
    statusElement.hidden = false;
  }

  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 10_000);

  try {
    let matchedMarket = null;
    if (!/^[\da-f]{24}$/i.test(marketId)) {
      const marketsResponse = await fetch(`${apiBaseUrl}/markets`, {
        headers: { Accept: "application/json" },
        signal: controller.signal,
      });
      if (!marketsResponse.ok) {
        throw new Error(`Market lookup failed with status ${marketsResponse.status}.`);
      }
      const marketsPayload = await marketsResponse.json();
      matchedMarket = Array.isArray(marketsPayload)
        ? marketsPayload.find(
            (market) =>
              typeof market?.name === "string" &&
              market.name.trim().toLowerCase() === marketName.toLowerCase(),
          )
        : null;
      if (!matchedMarket) {
        throw new Error("This market is not available on the server yet.");
      }
      marketId = String(matchedMarket.id ?? matchedMarket._id ?? "");
      if (Array.isArray(matchedMarket.chartRows) && matchedMarket.chartRows.length > 0) {
        const fromRows = rowsToEntries(matchedMarket.chartRows);
        if (fromRows.length > 0) {
          cachedEntries = fromRows;
          saveCachedHistory(cachedEntries);
          renderChart(cachedEntries, "");
        }
      }
    }

    let entries = [];
    const response = await fetch(
      `${apiBaseUrl}/markets/${encodeURIComponent(marketId)}/chart`,
      { headers: { Accept: "application/json" }, signal: controller.signal },
    );
    if (response.ok) {
      const payload = await response.json();
      entries = Array.isArray(payload.entries) ? payload.entries : [];
    } else if (matchedMarket && Array.isArray(matchedMarket.chartRows)) {
      entries = rowsToEntries(matchedMarket.chartRows);
    } else if (!response.ok) {
      throw new Error(`Chart request failed with status ${response.status}.`);
    }

    latestEntries = entries;
    cachedEntries = entries;
    if (entries.length > 0) {
      saveCachedHistory(entries);
    }
    renderChart(
      entries,
      entries.length > 0 ? "" : "No chart results have been published for this market yet.",
    );
  } catch (error) {
    if (cachedEntries.length > 0) {
      renderChart(cachedEntries, "");
      return;
    }
    const connectionFailed =
      error instanceof TypeError ||
      (error instanceof Error && /failed to fetch|network|load failed/i.test(error.message));
    renderChart(
      [],
      connectionFailed
        ? "Chart data will appear once connected to the Royal Club Pro API server."
        : error instanceof Error
          ? error.message
          : "The market chart could not be loaded.",
    );
  } finally {
    window.clearTimeout(timeout);
    refreshButton.disabled = false;
  }
};

const syncTabs = () => {
  const isJodi = activeTab === "jodi";
  jodiTab.classList.toggle("active", isJodi);
  panelTab.classList.toggle("active", !isJodi);
  jodiTab.setAttribute("aria-selected", String(isJodi));
  panelTab.setAttribute("aria-selected", String(!isJodi));
};

const updateTitle = () => {
  const label = activeTab === "jodi" ? "Jodi" : "Panel";
  titleElement.textContent = `${marketName} ${label} Chart`;
  document.title = `${marketName} ${label} Chart - Royal Club Pro`;
};

const redraw = () => {
  const entries = latestEntries.length > 0 ? latestEntries : cachedEntries;
  renderChart(entries, entries.length > 0 ? "" : statusElement.textContent);
};

jodiTab.addEventListener("click", () => {
  activeTab = "jodi";
  syncTabs();
  updateTitle();
  redraw();
});
panelTab.addEventListener("click", () => {
  activeTab = "panel";
  syncTabs();
  updateTitle();
  redraw();
});

syncTabs();
updateTitle();
document.querySelector("#current-year").textContent = String(new Date().getFullYear());
refreshButton.addEventListener("click", () => {
  void loadChart();
});
setInterval(() => {
  void loadChart();
}, 30_000);

void loadChart();
