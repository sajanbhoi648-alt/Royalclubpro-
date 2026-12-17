// Account emails go out through Brevo, which has a free tier of 300 mails a day.
// The key and the sender address come from the hosting environment.

import { HttpError } from "./http.js";

const ENDPOINT = "https://api.brevo.com/v3/smtp/email";

const apiKey = () => String(process.env.BREVO_API_KEY || "").trim();
const fromEmail = () => String(process.env.EMAIL_FROM || "").trim();
const fromName = () => String(process.env.EMAIL_FROM_NAME || "Royal Club Pro").trim();

export const emailEnabled = () => apiKey().length > 0 && fromEmail().length > 0;

async function sendMail({ to, subject, html }) {
  if (!emailEnabled()) {
    throw new HttpError(
      503,
      "Email delivery is not set up on the server. Add BREVO_API_KEY and EMAIL_FROM in the API environment variables.",
    );
  }
  let res;
  try {
    res = await fetch(ENDPOINT, {
      method: "POST",
      headers: {
        "api-key": apiKey(),
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify({
        sender: { email: fromEmail(), name: fromName() },
        to: [{ email: to }],
        subject,
        htmlContent: html,
      }),
    });
  } catch {
    throw new HttpError(502, "Unable to reach the email service. Please try again.");
  }
  if (!res.ok) {
    const text = await res.text().catch(() => "");
    console.error(`email send failed http=${res.status} body=${text.slice(0, 300)}`);
    throw new HttpError(502, "The email service refused to send the message. Please try again.");
  }
}

const row = (label, value) =>
  `<tr><td style="padding:6px 0;color:#6b6b6b;font-size:14px">${label}</td>
   <td style="padding:6px 0;color:#1f1f1f;font-size:14px;font-weight:700;text-align:right">${value}</td></tr>`;

function frame(title, bodyHtml) {
  return `<div style="background:#fdf3ec;padding:24px;font-family:system-ui,-apple-system,'Segoe UI',Roboto,Arial,sans-serif">
  <div style="max-width:460px;margin:0 auto;background:#fff;border-radius:16px;padding:24px">
    <div style="font-size:18px;font-weight:800;color:#8E1C8C;margin-bottom:4px">Royal Club Pro</div>
    <div style="font-size:15px;color:#1f1f1f;font-weight:700;margin:12px 0 8px">${title}</div>
    ${bodyHtml}
    <div style="margin-top:20px;font-size:12px;color:#9a9a9a">Agar aapne ye request nahi ki, to kisi ko OTP na batao aur turant support se baat karo.</div>
  </div>
</div>`;
}

/** Sends the 6 digit code used to confirm a withdrawal. */
export async function sendWithdrawOtpEmail({ to, otp, name, amountRupees }) {
  const html = frame(
    "Withdrawal OTP",
    `<div style="font-size:13px;color:#3a3a3a;margin-bottom:12px">Hello ${name || "Member"}, apni withdrawal request confirm karne ke liye ye code daalo.</div>
     <div style="font-size:32px;letter-spacing:8px;font-weight:800;color:#24379E;text-align:center;padding:14px 0">${otp}</div>
     <table style="width:100%;border-collapse:collapse">
       ${row("Amount", `₹${amountRupees}`)}
       ${row("Valid for", "10 minutes")}
     </table>`,
  );
  await sendMail({ to, subject: `Royal Club Pro withdrawal OTP: ${otp}`, html });
}

/** Tells the member that a new sign-in happened. */
export async function sendLoginAlertEmail({ to, name, device, ip, at }) {
  const html = frame(
    "New sign-in",
    `<div style="font-size:13px;color:#3a3a3a;margin-bottom:12px">Hello ${name || "Member"}, aapke account me naye phone se login hua hai.</div>
     <table style="width:100%;border-collapse:collapse">
       ${row("Device", device || "Unknown device")}
       ${row("IP", ip || "unknown")}
       ${row("Time", at)}
     </table>`,
  );
  await sendMail({ to, subject: "Royal Club Pro: new sign-in on your account", html });
}

/** Sends the 6 digit code used to verify a member's email address. */
export async function sendEmailVerifyOtpEmail({ to, otp, name }) {
  const html = frame(
    "Verify your email",
    `<div style="font-size:13px;color:#3a3a3a;margin-bottom:12px">Hello ${name || "Member"}, apni email verify karne ke liye ye code daalo.</div>
     <div style="font-size:32px;letter-spacing:8px;font-weight:800;color:#24379E;text-align:center;padding:14px 0">${otp}</div>
     <table style="width:100%;border-collapse:collapse">
       ${row("Valid for", "10 minutes")}
     </table>`,
  );
  await sendMail({ to, subject: `Royal Club Pro email verification code: ${otp}`, html });
}
