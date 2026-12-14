import express from "express";
import { cors, HttpError } from "./http.js";
import { seed } from "./db.js";
import { adminRouter } from "./routes/admin.js";
import { appRouter } from "./routes/app.js";
import { publicRouter } from "./routes/public.js";
import { legacyAppRoutes } from "./legacy.js";
import { otpRouter } from "./otp.js";

const app = express();
app.disable("x-powered-by");
app.set("trust proxy", true);
app.use(cors);
app.use(express.json({ limit: process.env.JSON_LIMIT || "12mb" }));

app.get("/api/health", (_req, res) => {
  res.json({ ok: true, service: "royal-club-api", time: new Date().toISOString() });
});

app.use("/api", otpRouter);
app.use("/api", legacyAppRoutes);
app.use("/api", adminRouter);
app.use("/api", appRouter);
app.use("/api", publicRouter);

app.use((_req, res) => {
  res.status(404).json({ error: "Route not found." });
});

app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  const message =
    error instanceof HttpError ? error.message : error?.expose ? error.message : "Server error.";
  if (status >= 500) console.error(error);
  res.status(status).json({ error: message });
});

seed();

const port = Number(process.env.PORT || 4000);
app.listen(port, "0.0.0.0", () => {
  console.log(`ROYAL CLUB API listening on http://0.0.0.0:${port}/api`);
});
