export class OtpProviderNotConfiguredError extends Error {
  constructor(message) {
    super(message);
    this.name = "OtpProviderNotConfiguredError";
    this.statusCode = 503;
  }
}

export class OtpDeliveryError extends Error {
  constructor(message) {
    super(message);
    this.name = "OtpDeliveryError";
    this.statusCode = 502;
  }
}

export function createOtpDispatcher(config) {
  return {
    isConfigured() {
      switch (config.otpProvider) {
        case "webhook":
          return Boolean(config.otpSmsWebhookUrl);
        case "twilio":
          return Boolean(config.twilioAccountSid && config.twilioAuthToken && config.twilioFromNumber);
        case "fast2sms":
          return Boolean(config.fast2smsApiKey);
        default:
          return false;
      }
    },

    async sendOtp({ recipient, otp, flowType }) {
      const purpose =
        flowType === "RESET_PASSWORD" ? "password reset" : "ROYAL CLUB PRO verification";
      const text = `Your ${purpose} OTP is ${otp}. Valid for ${config.otpTtlMinutes} minutes. Do not share this code.`;

      if (config.otpProvider === "webhook" && config.otpSmsWebhookUrl) {
        const headers = { "Content-Type": "application/json" };
        if (config.otpSmsWebhookSecret) {
          headers.Authorization = `Bearer ${config.otpSmsWebhookSecret}`;
        }
        const resp = await fetch(config.otpSmsWebhookUrl, {
          method: "POST",
          headers,
          body: JSON.stringify({ to: recipient, otp, flow_type: flowType, message: text })
        });
        if (!resp.ok) {
          throw new OtpDeliveryError(`OTP webhook rejected delivery (${resp.status}).`);
        }
        return;
      }

      if (
        config.otpProvider === "twilio" &&
        config.twilioAccountSid &&
        config.twilioAuthToken &&
        config.twilioFromNumber
      ) {
        const url = `https://api.twilio.com/2010-04-01/Accounts/${encodeURIComponent(
          config.twilioAccountSid
        )}/Messages.json`;
        const auth = Buffer.from(`${config.twilioAccountSid}:${config.twilioAuthToken}`).toString(
          "base64"
        );
        const body = new URLSearchParams({
          To: recipient,
          From: config.twilioFromNumber,
          Body: text
        });
        const resp = await fetch(url, {
          method: "POST",
          headers: {
            Authorization: `Basic ${auth}`,
            "Content-Type": "application/x-www-form-urlencoded"
          },
          body: body.toString()
        });
        if (!resp.ok) {
          throw new OtpDeliveryError(`Twilio SMS delivery failed (${resp.status}).`);
        }
        return;
      }

      if (config.otpProvider === "fast2sms" && config.fast2smsApiKey) {
        const digits = String(recipient).replace(/\D/g, "").slice(-10);
        const resp = await fetch("https://www.fast2sms.com/dev/bulkV2", {
          method: "POST",
          headers: {
            authorization: config.fast2smsApiKey,
            "Content-Type": "application/json"
          },
          body: JSON.stringify({
            route: "otp",
            variables_values: otp,
            numbers: digits
          })
        });
        if (!resp.ok) {
          throw new OtpDeliveryError(`Fast2SMS delivery failed (${resp.status}).`);
        }
        return;
      }

      throw new OtpProviderNotConfiguredError(
        "Real SMS OTP provider is not configured on the server. Set OTP_PROVIDER and provider credentials in environment variables."
      );
    }
  };
}
