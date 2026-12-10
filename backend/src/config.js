import "dotenv/config";

function parsePositiveInt(raw, fallback) {
  const n = Number.parseInt(raw ?? "", 10);
  return Number.isFinite(n) && n > 0 ? n : fallback;
}

export function loadConfig(overrides = {}) {
  const nodeEnv = overrides.nodeEnv ?? process.env.NODE_ENV ?? "development";
  const databaseSslRaw = overrides.databaseSsl ?? process.env.DATABASE_SSL;
  const databaseSsl =
    databaseSslRaw !== undefined
      ? databaseSslRaw === "true"
      : nodeEnv === "production";

  return {
    port: parsePositiveInt(overrides.port ?? process.env.PORT, 10000),
    nodeEnv,
    databaseUrl: overrides.databaseUrl ?? process.env.DATABASE_URL ?? "",
    // Hostinger gives host/name/user/password for MySQL. These win over the URL.
    databaseHost: overrides.databaseHost ?? process.env.DB_HOST ?? "",
    databasePort: parsePositiveInt(overrides.databasePort ?? process.env.DB_PORT, 3306),
    databaseName: overrides.databaseName ?? process.env.DB_NAME ?? "",
    databaseUser: overrides.databaseUser ?? process.env.DB_USER ?? "",
    databasePassword: overrides.databasePassword ?? process.env.DB_PASSWORD ?? "",
    databaseSsl,
    accessTokenTtlSeconds: parsePositiveInt(
      overrides.accessTokenTtlSeconds ?? process.env.ACCESS_TOKEN_TTL_SECONDS,
      900
    ),
    refreshTokenTtlDays: parsePositiveInt(
      overrides.refreshTokenTtlDays ?? process.env.REFRESH_TOKEN_TTL_DAYS,
      30
    ),
    adminTokenTtlHours: parsePositiveInt(
      overrides.adminTokenTtlHours ?? process.env.ADMIN_TOKEN_TTL_HOURS,
      12
    ),
    otpTtlMinutes: parsePositiveInt(
      overrides.otpTtlMinutes ?? process.env.OTP_TTL_MINUTES,
      10
    ),
    otpResendCooldownSeconds: parsePositiveInt(
      overrides.otpResendCooldownSeconds ?? process.env.OTP_RESEND_COOLDOWN_SECONDS,
      60
    ),
    signupRequireOtp:
      (overrides.signupRequireOtp ?? process.env.SIGNUP_REQUIRE_OTP) === "true",
    otpProvider: (overrides.otpProvider ?? process.env.OTP_PROVIDER ?? "none").toLowerCase(),
    otpSmsWebhookUrl: overrides.otpSmsWebhookUrl ?? process.env.OTP_SMS_WEBHOOK_URL ?? "",
    otpSmsWebhookSecret: overrides.otpSmsWebhookSecret ?? process.env.OTP_SMS_WEBHOOK_SECRET ?? "",
    twilioAccountSid: overrides.twilioAccountSid ?? process.env.TWILIO_ACCOUNT_SID ?? "",
    twilioAuthToken: overrides.twilioAuthToken ?? process.env.TWILIO_AUTH_TOKEN ?? "",
    twilioFromNumber: overrides.twilioFromNumber ?? process.env.TWILIO_FROM_NUMBER ?? "",
    fast2smsApiKey: overrides.fast2smsApiKey ?? process.env.FAST2SMS_API_KEY ?? "",
    publicBaseUrl: overrides.publicBaseUrl ?? process.env.PUBLIC_BASE_URL ?? "",
    paymentWatcherIntervalSeconds: parsePositiveInt(
      overrides.paymentWatcherIntervalSeconds ?? process.env.PAYMENT_WATCHER_INTERVAL_SECONDS,
      60
    ),
    renflairApiKey: overrides.renflairApiKey ?? process.env.RENFLAIR_API_KEY ?? "",
    renflairSmsUrl:
      overrides.renflairSmsUrl ?? process.env.RENFLAIR_SMS_URL ?? "https://sms.renflair.in/V1.php",
    bootstrapAdminEmail: String(
      overrides.bootstrapAdminEmail ?? process.env.BOOTSTRAP_ADMIN_EMAIL ?? ""
    )
      .trim()
      .toLowerCase(),
    bootstrapAdminPassword:
      overrides.bootstrapAdminPassword ?? process.env.BOOTSTRAP_ADMIN_PASSWORD ?? "",
    bootstrapAdminName:
      (overrides.bootstrapAdminName ?? process.env.BOOTSTRAP_ADMIN_NAME ?? "Royal Club Admin").trim(),
    bootstrapAdminRole:
      (overrides.bootstrapAdminRole ?? process.env.BOOTSTRAP_ADMIN_ROLE ?? "Super Admin").trim()
  };
}
