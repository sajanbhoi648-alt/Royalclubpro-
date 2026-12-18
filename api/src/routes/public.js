import { Router } from "express";
import fs from "node:fs";
import path from "node:path";
import { db, getSettings, now, saveSettings } from "../db.js";
import { appReleaseJson, bannerJson, faqJson, marketJson } from "../serialize.js";
import { parseTranslations, translateAll, translateFaq } from "../translate.js";
import { lookupPincode } from "../pincodes.js";

export const publicRouter = Router();

// Missing translations are filled in the background. The app polls these routes
// every 15 seconds, so a slow translation call must never hold the response.
const pendingTranslationJobs = new Set();
function fillTranslationsInBackground(key, work) {
  if (pendingTranslationJobs.has(key)) return;
  pendingTranslationJobs.add(key);
  Promise.resolve()
    .then(work)
    .catch((error) => console.error(`background translation ${key} failed: ${error.message}`))
    .finally(() => pendingTranslationJobs.delete(key));
}

publicRouter.get("/settings", (_req, res) => {
  res.json({ _id: "settings", ...getSettings() });
});

// Signup profile: fills city and state from the 6-digit PIN code.
publicRouter.get("/pincode/:pin", (req, res) => {
  const found = lookupPincode(req.params.pin);
  if (!found) return res.status(404).json({ error: "PIN code not found." });
  return res.json(found);
});

publicRouter.get("/markets", (_req, res) => {
  const rows = db
    .prepare("SELECT * FROM markets WHERE active = 1 ORDER BY sort_order, name")
    .all();
  res.json(rows.map(marketJson));
});

// Website chart: published results of one market, oldest first.
publicRouter.get("/markets/:id/chart", (req, res) => {
  const market = db.prepare("SELECT id, name FROM markets WHERE id = ?").get(req.params.id);
  if (!market) return res.status(404).json({ error: "Market not found." });
  const rows = db
    .prepare(
      `SELECT date, line FROM results
       WHERE market_id = ? AND cancelled = 0
         AND (open_panna IS NOT NULL OR close_panna IS NOT NULL)
         AND line <> '***-**-***'
       ORDER BY date ASC LIMIT 300`,
    )
    .all(market.id);
  return res.json({
    marketId: market.id,
    marketName: market.name,
    entries: rows.map((row) => ({ date: row.date, result: row.line })),
  });
});

publicRouter.get("/banners", (req, res, next) => {
  try {
    const platform = req.query.platform === "app" ? "app" : "website";
    const rows = db
      .prepare(
        "SELECT * FROM banners WHERE active = 1 AND platform IN (?, 'both') ORDER BY sort_order, created_at",
      )
      .all(platform);
    // Older banners may not have title translations yet; fill them once in the
    // background and save them. The response is sent right away.
    for (const row of rows) {
      if (Object.keys(parseTranslations(row.translations)).length > 0) continue;
      fillTranslationsInBackground(`banner:${row.id}`, async () => {
        const translations = await translateAll(row.title);
        if (Object.keys(translations).length === 0) return;
        db.prepare("UPDATE banners SET translations = ? WHERE id = ?").run(
          JSON.stringify(translations),
          row.id,
        );
      });
    }
    res.json(rows.map(bannerJson));
  } catch (error) {
    next(error);
  }
});

publicRouter.get("/faqs", (_req, res, next) => {
  try {
    const rows = db.prepare("SELECT * FROM faqs WHERE active = 1 ORDER BY sort_order, created_at").all();
    // Older FAQs may not have translations yet; fill them once in the background
    // and save them. The response is sent right away.
    for (const row of rows) {
      if (Object.keys(parseTranslations(row.translations)).length > 0) continue;
      fillTranslationsInBackground(`faq:${row.id}`, async () => {
        const translations = await translateFaq(row.question, row.answer);
        if (Object.keys(translations).length === 0) return;
        db.prepare("UPDATE faqs SET translations = ?, updated_at = ? WHERE id = ?").run(
          JSON.stringify(translations),
          now(),
          row.id,
        );
      });
    }
    res.json(rows.map(faqJson));
  } catch (error) {
    next(error);
  }
});

publicRouter.get("/app-config", (_req, res, next) => {
  try {
    const settings = getSettings();
    const ticker = String(settings.noticeTickerText ?? "");
    if (ticker.trim() && Object.keys(parseTranslations(settings.noticeTickerTranslations)).length === 0) {
      fillTranslationsInBackground("ticker", async () => {
        const translations = await translateAll(ticker);
        if (Object.keys(translations).length > 0) saveSettings({ noticeTickerTranslations: translations });
      });
    }
    const release = db
      .prepare("SELECT * FROM app_releases WHERE active = 1 ORDER BY version_code DESC LIMIT 1")
      .get();
    res.json({
      maintenanceMode: settings.maintenanceMode,
      noticeTickerText: settings.noticeTickerText,
      noticeTickerTranslations: settings.noticeTickerTranslations || {},
      noticeBoardHtml: settings.noticeBoardHtml,
    whatsappNumber: settings.whatsappNumber,
    telegramLink: settings.telegramLink,
    minDepositPaise: settings.minDepositPaise,
    minWithdrawalPaise: settings.minWithdrawalPaise,
    maxWithdrawalPaise: settings.maxWithdrawalPaise,
    withdrawEnabled: settings.withdrawEnabled,
    upiWithdrawEnabled: settings.upiWithdrawEnabled,
    latestRelease: release
      ? {
          versionCode: release.version_code,
          versionName: release.version_name,
          releaseNotes: release.release_notes || "",
          downloadUrl: `/api/app-releases/${release.id}/download`,
          forceUpdate: Boolean(release.force_update),
          fileSizeBytes: release.file_size_bytes,
        }
      : null,
    });
  } catch (error) {
    next(error);
  }
});

publicRouter.get("/app-releases/latest", (_req, res) => {
  const row = db
    .prepare("SELECT * FROM app_releases WHERE active = 1 ORDER BY version_code DESC LIMIT 1")
    .get();
  if (!row) return res.status(404).json({ error: "No app release found." });
  return res.json({ ...appReleaseJson(row), downloadUrl: `/api/app-releases/${row.id}/download` });
});

// Website download button polls this route. It never fails, so the site can keep
// its own static APK link when the admin has not uploaded a release yet.
publicRouter.get("/app-update/latest", (req, res) => {
  const row = db
    .prepare("SELECT * FROM app_releases WHERE active = 1 ORDER BY version_code DESC LIMIT 1")
    .get();
  if (!row) return res.json({ available: false, downloadUrl: "" });
  const filePath = path.join(process.env.DATA_DIR || path.join(process.cwd(), "data"), "apk", row.file_name);
  if (!fs.existsSync(filePath)) return res.json({ available: false, downloadUrl: "" });
  const origin = `${req.protocol}://${req.get("host")}`;
  return res.json({
    available: true,
    downloadUrl: `${origin}/api/app-releases/${row.id}/download`,
    versionCode: row.version_code,
    versionName: row.version_name,
    releaseNotes: row.release_notes || "",
    forceUpdate: Boolean(row.force_update),
    fileSizeBytes: row.file_size_bytes,
    sha256: row.sha256 || "",
    createdAt: row.created_at,
  });
});

publicRouter.get("/app-releases/:id/download", (req, res, next) => {
  const row = db.prepare("SELECT * FROM app_releases WHERE id = ?").get(req.params.id);
  if (!row) return next();
  const apkDir = path.resolve(process.env.DATA_DIR || path.join(process.cwd(), "data"), "apk");
  const filePath = path.resolve(apkDir, String(row.file_name || ""));
  if (path.dirname(filePath) !== apkDir || !fs.existsSync(filePath)) {
    return res.status(404).json({ error: "APK file is missing on the server." });
  }
  const downloadName = String(row.file_name).replace(/["\r\n]/g, "");
  res.setHeader("Content-Type", "application/vnd.android.package-archive");
  res.setHeader("Content-Disposition", `attachment; filename="${downloadName}"`);
  return fs.createReadStream(filePath).pipe(res);
});
