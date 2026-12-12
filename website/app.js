/* ROYAL CLUB PRO — public website.
 * All page text comes from the admin console (Admin -> Website Content).
 * Market cards and results come from the same public API that the app uses,
 * so the website shows exactly the markets and results of the app.
 */
const API_BASE = "https://api.royalclubpro.store";
const CONFIG_URL = API_BASE + "/site-config";
const MARKETS_URL = API_BASE + "/markets";

/* Shown only when /site-config cannot be reached, so the page is never blank. */
const DEFAULT_CONFIG = {
  brandName: "ROYAL CLUB PRO",
  welcomeLabel: "Welcome to",
  heroTaglineA: "Play Big.",
  heroTaglineB: "Win Big.",
  welcomeLines:
    "✨ Welcome to new beginnings ✨\nनए आरंभ में आपका स्वागत है\nનવી શરૂઆતમાં તમારું સ્વાગત છે",
  heroImage: "./assets/hero.jpg",
  logoImage: "./assets/logo.jpg",
  downloadButtonText: "DOWNLOAD APP",
  downloadHeading: "Get Royal Club Pro",
  downloadVersion: "Version 1.70",
  downloadSize: "6 MB",
  downloadNote: "Android 8 and above",
  downloadUrl:
    "https://github.com/sajanbhoi648-alt/Royalclubpro-/releases/latest/download/royalclubpro.apk",
  ctaDownloadText: "Download App",
  ctaHowToText: "How to Play",
  trustCards:
    "5 Star Rated | Players' Top Choice\nFast Withdrawal | No Delay Payments\n24/7 Live Help | Dedicated VIP Care\n100% Safe & Secure | Fully Protected System",
  winnersTitle: "Today's Top Winners",
  winners:
    "Rahul Verma | ₹94,520\nPriya Nair | ₹91,300\nSameer Khan | ₹88,150\nDeepak Sahu | ₹83,940\nAnil Yadav | ₹79,610\nKavita Rao | ₹76,280\nManoj Tiwari | ₹72,430\nSunita Patel | ₹69,800\nVikas Joshi | ₹66,120\nRamesh Gupta | ₹62,750",
  winnersNote: "Sample winner board. Live payouts show inside the app.",
  ratesTitle: "Games Rates",
  rates:
    "Single Digit | 1 Ka 95\nJodi Digit | 1 Ka 950\nSingle Panna | 1 Ka 1400\nDouble Panna | 1 Ka 2800\nTriple Panna | 1 Ka 7000\nRed Jodi | 1 Ka 950\nHalf Sangam | 1 Ka 10000\nFull Sangam | 1 Ka 10000",
  footerText:
    "Royal Club Pro is an Android app for Satta Matka markets. Results, charts and wallet services run inside the app. This website gives app download, market timings and game rates only.",
  ageNote: "Players must be 18 or older to register. Underage play is not allowed.",
  copyrightText: "Royal Club Pro. All Rights Reserved.",
  legalPrivacy:
    "We collect only the details you give at sign up: mobile number, name and wallet activity.\nWe use this data to run your account, process deposits and withdrawals, and send result alerts.\nWe do not sell your data. Write to in-app support to ask for a copy or deletion of your data.",
  legalTerms:
    "You must be 18 or older to register and play.\nOne account per player. Multiple accounts can be closed.\nWallet balance is for play inside the app and is not transferable.\nBids placed on a market cannot be changed after that market closes.",
  legalDisclaimer:
    "This website gives app download, market timings and game rates. It does not take bids or payments.\nResults and wallet services work only inside the Royal Club Pro app.\nPlay with care. Do not spend money you cannot afford to lose.",
  legalRules:
    "Single Digit: pick one digit for open or close. Rate 1 Ka 95.\nJodi: pick a two-digit pair. Rate 1 Ka 950.\nSingle Panna, Double Panna and Triple Panna follow the standard 3-digit rules.\nHalf Sangam and Full Sangam pair a panna with a digit or another panna.\nA bid is valid only before the market close time shown in the app."
};

const TRUST_ICONS = [
  '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M12 3l2.6 5.4 6 .8-4.4 4.2 1.1 6-5.3-2.9-5.3 2.9 1.1-6L3.4 9.2l6-.8z"/></svg>',
  '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><rect x="3" y="6" width="18" height="12" rx="2"/><path d="M3 10h18M7 14h3"/></svg>',
  '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M4 13a8 8 0 1114 5"/><rect x="2" y="12" width="4" height="7" rx="1.5"/><rect x="18" y="12" width="4" height="7" rx="1.5"/><path d="M20 19a3 3 0 01-3 3h-3"/></svg>',
  '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M12 3l7 3v6c0 4.2-3 7.4-7 9-4-1.6-7-4.8-7-9V6z"/><path d="M9 12l2 2 4-4"/></svg>'
];

const STATUS_LABELS = {
  RUNNING_NOW: "Running Now",
  RUNNING_FOR_CLOSE: "Running for Close",
  CLOSED_FOR_TODAY: "Closed for Today",
  PAUSED: "Paused"
};

const LEGAL_KEYS = {
  privacy: ["legalPrivacy", "Privacy Policy"],
  terms: ["legalTerms", "Terms & Conditions"],
  disclaimer: ["legalDisclaimer", "Disclaimer"],
  rules: ["legalRules", "Game Rules"]
};

let CFG = { ...DEFAULT_CONFIG };

function esc(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function lines(value) {
  return String(value ?? "")
    .split("\n")
    .map((line) => line.trim())
    .filter(Boolean);
}

function pairs(value) {
  return lines(value)
    .map((line) => {
      const index = line.indexOf("|");
      if (index === -1) return [line, ""];
      return [line.slice(0, index).trim(), line.slice(index + 1).trim()];
    })
    .filter(([first]) => first);
}

function brandHtml(name) {
  const parts = String(name || "").trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "";
  const last = parts.pop();
  return (parts.length ? esc(parts.join(" ")) + " " : "") + "<b>" + esc(last) + "</b>";
}

function setText(id, value) {
  const el = document.getElementById(id);
  if (el) el.textContent = value;
}

function renderTrust() {
  const cards = pairs(CFG.trustCards);
  document.getElementById("trustGrid").innerHTML = cards
    .map(
      ([title, sub], i) =>
        '<div class="trust-card">' +
        (TRUST_ICONS[i % TRUST_ICONS.length] || "") +
        "<b>" + esc(title) + "</b><span>" + esc(sub) + "</span></div>"
    )
    .join("");
}

/* The APK that ships with the site. It is used when the configured download
 * link is broken, so a download never fails. */
const LOCAL_APK = "./RoyalClubPro-v1.70.apk";

/* Point every download button at the admin link. If that file is missing on the
 * server (a broken or older link saved in the admin panel), fall back to the
 * APK that ships with the site, so a download never fails. */
function setDownloadLinks(apkUrl) {
  const apply = (url) => {
    ["downloadLink", "heroDownloadBtn", "headCta", "ctaDownload", "barDownload"].forEach((id) => {
      const link = document.getElementById(id);
      if (!link || !url) return;
      link.href = url;
      if (/^https?:\/\//i.test(url)) {
        link.removeAttribute("download");
      } else {
        link.setAttribute("download", "");
      }
    });
  };
  apply(apkUrl);
  if (!apkUrl) return;
  fetch(apkUrl, { method: "HEAD", cache: "no-store" })
    .then((res) => {
      if (!res.ok && apkUrl !== LOCAL_APK) apply(LOCAL_APK);
    })
    .catch(() => {});
}

function renderSite() {
  const brand = String(CFG.brandName || DEFAULT_CONFIG.brandName).trim();
  const nameHtml = brandHtml(brand);

  document.title = brand + " — " + CFG.heroTaglineA + " " + CFG.heroTaglineB + " | Satta Matka App";

  ["brandLogo", "footLogo"].forEach((id) => {
    const img = document.getElementById(id);
    if (img && CFG.logoImage) {
      img.src = CFG.logoImage;
      img.alt = brand;
    }
  });
  ["brandName", "footName"].forEach((id) => {
    const el = document.getElementById(id);
    if (el) el.innerHTML = nameHtml;
  });

  setText("welcomeLabel", CFG.welcomeLabel);
  setText("heroBrand", brand);
  const tag = document.getElementById("heroTag");
  if (tag) {
    tag.innerHTML =
      esc(CFG.heroTaglineA) + " <span>" + esc(CFG.heroTaglineB) + "</span>";
  }
  const welcome = document.getElementById("welcomeLines");
  if (welcome) {
    welcome.innerHTML = lines(CFG.welcomeLines)
      .map((line) => "<p>" + esc(line) + "</p>")
      .join("");
  }
  const hero = document.getElementById("heroImage");
  if (hero && CFG.heroImage) {
    hero.src = CFG.heroImage;
    hero.alt = "Welcome to " + brand;
  }

  setText("heroDownloadText", CFG.downloadButtonText);
  setText("headCta", CFG.ctaDownloadText);
  setText("ctaDownload", CFG.ctaDownloadText);
  setText("ctaHow", CFG.ctaHowToText);

  renderTrust();

  setText("winnersTitle", CFG.winnersTitle);
  setText("winnersNote", CFG.winnersNote);
  document.getElementById("winnersList").innerHTML = pairs(CFG.winners)
    .map(
      ([name, amount], i) =>
        '<div class="win"><b>' + (i + 1) + '</b><div class="nm">' + esc(name) +
        '<span>Winner</span></div><div class="amt">' + esc(amount) + "</div></div>"
    )
    .join("");

  setText("ratesTitle", CFG.ratesTitle);
  document.getElementById("ratesList").innerHTML = pairs(CFG.rates)
    .map(
      ([name, rate]) =>
        '<div class="rate"><h3>' + esc(name) + "</h3><span>" + esc(rate) + "</span></div>"
    )
    .join("");

  setText("downloadHeading", CFG.downloadHeading);
  const meta = [CFG.downloadVersion, CFG.downloadSize, CFG.downloadNote]
    .map((part) => String(part || "").trim())
    .filter(Boolean)
    .join(" • ");
  setText("downloadMeta", meta);
  setDownloadLinks(String(CFG.downloadUrl || DEFAULT_CONFIG.downloadUrl).trim());
  setText("downloadBtnText", "Download APK");
  setText("barDownloadText", CFG.ctaDownloadText || "Download");

  setText("footLegal", CFG.footerText);
  setText("ageNote", CFG.ageNote);
  const copy = document.getElementById("copyLine");
  if (copy) {
    copy.textContent =
      "Copyright © " + new Date().getFullYear() + " " +
      String(CFG.copyrightText || DEFAULT_CONFIG.copyrightText);
  }

  refreshMotion();
}

async function loadConfig() {
  try {
    const res = await fetch(CONFIG_URL, { headers: { Accept: "application/json" } });
    if (!res.ok) throw new Error("bad status");
    const data = await res.json();
    if (!data || typeof data !== "object") throw new Error("bad config");
    CFG = { ...DEFAULT_CONFIG, ...data };
  } catch (err) {
    CFG = { ...DEFAULT_CONFIG };
  }
  renderSite();
}

function statusOf(market) {
  const mode =
    market.statusMode || (market.isOpen === false ? "CLOSED_FOR_TODAY" : "RUNNING_NOW");
  const text = STATUS_LABELS[mode] || "Running Now";
  const cls = mode === "RUNNING_NOW" || mode === "RUNNING_FOR_CLOSE" ? "run" : "close";
  return { text, cls };
}

function renderMarkets(markets) {
  const list = Array.isArray(markets) ? markets : [];

  if (list.length === 0) {
    document.getElementById("ttRows").innerHTML =
      '<p class="loading">No markets right now.</p>';
    document.getElementById("gamesList").innerHTML =
      '<p class="loading">No markets right now.</p>';
    document.getElementById("recJodi").innerHTML = "";
    document.getElementById("recPana").innerHTML = "";
    refreshMotion();
    return;
  }

  document.getElementById("ttRows").innerHTML = list
    .map(
      (m) =>
        '<div class="tt-row"><span>' + esc(m.marketName) + '</span><span class="t">' +
        esc(m.openTime) + '</span><span class="t">' + esc(m.closeTime) + "</span></div>"
    )
    .join("");

  document.getElementById("gamesList").innerHTML = list
    .map((m) => {
      const st = statusOf(m);
      return (
        '<article class="game"><div class="game-top">' +
        '<span class="game-name">' + esc(m.marketName) + '</span>' +
        '<span class="status ' + st.cls + '">' + esc(st.text) + "</span></div>" +
        '<div class="res">' + esc(m.resultDisplay || "*** - ** - ***") + "</div>" +
        '<div class="game-actions"><a class="chart" href="#download">Chart</a>' +
        '<a class="play" href="#download">Play</a></div></article>'
      );
    })
    .join("");

  const names = list
    .map((m) => '<a href="#games">' + esc(m.marketName) + "</a>")
    .join("");
  document.getElementById("recJodi").innerHTML = names;
  document.getElementById("recPana").innerHTML = names;

  refreshMotion();
}

async function loadMarkets() {
  try {
    const res = await fetch(MARKETS_URL, { headers: { Accept: "application/json" } });
    if (!res.ok) throw new Error("bad status");
    const data = await res.json();
    renderMarkets(data);
  } catch (err) {
    document.getElementById("ttRows").innerHTML =
      '<p class="loading">Markets could not load. Please refresh after some time.</p>';
    document.getElementById("gamesList").innerHTML =
      '<p class="loading">Markets could not load. Please refresh after some time.</p>';
  }
}

function initNav() {
  const nav = document.getElementById("nav");
  const burger = document.getElementById("burger");
  burger.addEventListener("click", () => {
    const open = nav.classList.toggle("open");
    burger.classList.toggle("open", open);
    burger.setAttribute("aria-expanded", open ? "true" : "false");
  });
  nav.querySelectorAll("a").forEach((a) =>
    a.addEventListener("click", () => {
      nav.classList.remove("open");
      burger.classList.remove("open");
      burger.setAttribute("aria-expanded", "false");
    })
  );
}

function initLegal() {
  const dlg = document.getElementById("legal");
  const title = document.getElementById("legalTitle");
  const body = document.getElementById("legalBody");
  document.querySelectorAll("[data-legal]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const entry = LEGAL_KEYS[btn.dataset.legal];
      if (!entry) return;
      title.textContent = entry[1];
      body.innerHTML = lines(CFG[entry[0]])
        .map((paragraph) => "<p>" + esc(paragraph) + "</p>")
        .join("");
      dlg.showModal();
    });
  });
  document.getElementById("legalClose").addEventListener("click", () => dlg.close());
  dlg.addEventListener("click", (e) => {
    if (e.target === dlg) dlg.close();
  });
}

/* ---------- cinematic motion: reveal, tilt, parallax, progress ---------- */
const MOTION_QUERY = window.matchMedia("(prefers-reduced-motion: reduce)");
const canAnimate = () => !MOTION_QUERY.matches;
const canHover = () => window.matchMedia("(hover: hover) and (pointer: fine)").matches;

const REVEAL_SELECTOR = [
  ".hero-copy > *",
  ".hero-stage",
  ".trust-card",
  ".sec-head",
  ".winners",
  ".rates",
  ".tt-card",
  ".games",
  ".rec-col",
  ".steps > div",
  ".faq details",
  ".download-in > *",
  ".foot-top > *"
].join(",");

let revealObserver = null;
let progressBar = null;

function initProgress() {
  if (progressBar) return;
  progressBar = document.createElement("div");
  progressBar.className = "scroll-progress";
  progressBar.setAttribute("aria-hidden", "true");
  document.body.appendChild(progressBar);

  let queued = false;
  const paint = () => {
    queued = false;
    const max = document.documentElement.scrollHeight - window.innerHeight;
    const ratio = max > 0 ? Math.min(1, Math.max(0, window.scrollY / max)) : 0;
    progressBar.style.transform = "scaleX(" + ratio + ")";
  };
  window.addEventListener("scroll", () => {
    if (queued) return;
    queued = true;
    requestAnimationFrame(paint);
  }, { passive: true });
  window.addEventListener("resize", paint, { passive: true });
  paint();
}

function armReveal() {
  if (!canAnimate() || !("IntersectionObserver" in window)) return;
  if (!revealObserver) {
    revealObserver = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("in");
        revealObserver.unobserve(entry.target);
      });
    }, { threshold: 0.12, rootMargin: "0px 0px -6% 0px" });
  }
  document.querySelectorAll(REVEAL_SELECTOR).forEach((el, index) => {
    if (el.dataset.revealed) return;
    el.dataset.revealed = "1";
    el.classList.add("reveal");
    el.style.transitionDelay = (index % 6) * 65 + "ms";
    revealObserver.observe(el);
  });
}

function initTilt() {
  if (!canAnimate() || !canHover()) return;
  document.querySelectorAll(".trust-card, .game, .rate, .win, .steps > div").forEach((card) => {
    if (card.dataset.tilt) return;
    card.dataset.tilt = "1";
    card.classList.add("tilt", "spot");
    card.addEventListener("pointermove", (event) => {
      const rect = card.getBoundingClientRect();
      const px = (event.clientX - rect.left) / rect.width;
      const py = (event.clientY - rect.top) / rect.height;
      card.style.setProperty("--mx", px * 100 + "%");
      card.style.setProperty("--my", py * 100 + "%");
      card.style.transform =
        "perspective(760px) rotateX(" + (0.5 - py) * 7 + "deg) rotateY(" +
        (px - 0.5) * 7 + "deg) translateY(-4px)";
    });
    card.addEventListener("pointerleave", () => {
      card.style.transform = "";
      card.style.removeProperty("--mx");
      card.style.removeProperty("--my");
    });
  });
}

function initHeroParallax() {
  if (!canAnimate() || !canHover()) return;
  const hero = document.querySelector(".hero");
  const art = hero && hero.querySelector(".hero-art");
  if (!hero || !art) return;
  hero.addEventListener("pointermove", (event) => {
    const rect = hero.getBoundingClientRect();
    const x = (event.clientX - rect.left) / rect.width - 0.5;
    const y = (event.clientY - rect.top) / rect.height - 0.5;
    art.style.transform =
      "translate3d(" + x * -16 + "px, " + y * -12 + "px, 0)";
  });
  hero.addEventListener("pointerleave", () => { art.style.transform = ""; });
}

function refreshMotion() {
  try {
    armReveal();
    initTilt();
  } catch (err) {
    document.querySelectorAll(".reveal").forEach((el) => el.classList.add("in"));
  }
}

/* seamless result ticker: the track is doubled, the CSS loops it by half */
function initTicker() {
  const track = document.getElementById("tickerTrack");
  if (!track || track.dataset.looped) return;
  track.dataset.looped = "1";
  track.innerHTML += track.innerHTML;
}

/* count-up numbers in the hero */
function initCounters() {
  const nodes = document.querySelectorAll("[data-count]");
  if (!nodes.length) return;
  if (!canAnimate()) {
    nodes.forEach((el) => {
      el.textContent = Number(el.dataset.count || 0).toLocaleString("en-US") + (el.dataset.suffix || "");
    });
    return;
  }
  const run = (el) => {
    const target = Number(el.dataset.count || 0);
    const suffix = el.dataset.suffix || "";
    const start = performance.now();
    const step = (now) => {
      const p = Math.min(1, (now - start) / 1200);
      const eased = 1 - Math.pow(1 - p, 3);
      el.textContent = Math.round(target * eased).toLocaleString("en-US") + suffix;
      if (p < 1) requestAnimationFrame(step);
    };
    requestAnimationFrame(step);
  };
  if (!("IntersectionObserver" in window)) {
    nodes.forEach(run);
    return;
  }
  const io = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      run(entry.target);
      io.unobserve(entry.target);
    });
  }, { threshold: 0.4 });
  nodes.forEach((el) => io.observe(el));
}

/* highlight the nav link of the section on screen */
function initNavSpy() {
  const links = Array.from(document.querySelectorAll(".nav a[href^='#']"));
  if (!links.length || !("IntersectionObserver" in window)) return;
  const map = new Map();
  links.forEach((link) => {
    const target = document.querySelector(link.getAttribute("href"));
    if (target) map.set(target, link);
  });
  const spy = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      links.forEach((l) => l.classList.remove("is-active"));
      const link = map.get(entry.target);
      if (link) link.classList.add("is-active");
    });
  }, { rootMargin: "-45% 0px -50% 0px" });
  map.forEach((_link, section) => spy.observe(section));
}

/* Hide the fixed mobile download bar over the download section, the menu and
 * the legal dialog, so it never sits on another button. */
function initMobileBar() {
  const bar = document.getElementById("mobileBar");
  if (!bar) return;
  const hideOn = [document.getElementById("download"), document.getElementById("legal")].filter(Boolean);
  const seen = new Set();
  const nav = document.getElementById("nav");
  const burger = document.getElementById("burger");
  const sync = () =>
    bar.classList.toggle("is-hidden", seen.size > 0 || nav.classList.contains("open"));
  const watcher = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) seen.add(entry.target);
      else seen.delete(entry.target);
    });
    sync();
  }, { threshold: 0 });
  hideOn.forEach((el) => watcher.observe(el));
  burger.addEventListener("click", sync);
  nav.querySelectorAll("a").forEach((a) => a.addEventListener("click", sync));
}

initProgress();
initHeroParallax();
initTicker();
initCounters();
initNavSpy();
refreshMotion();

initNav();
initLegal();
initMobileBar();
loadConfig();
loadMarkets();
// Keep results fresh: the site shows what the admin declares in the app.
setInterval(loadMarkets, 60000);
