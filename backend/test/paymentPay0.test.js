import assert from "node:assert/strict";
import crypto from "node:crypto";
import { test } from "node:test";
import { createOtpDispatcher } from "../src/services/otpProvider.js";
import {
  createProviderOrder,
  encryptSecret,
  fetchProviderOrderStatus,
  pay0WebhookHash,
  verifyPay0WebhookHash
} from "../src/services/upiGateway.js";

/* Pay0 (pay0.shop) and Renflair SMS checks. */

function pay0Gateway(secret = "secret-key") {
  return {
    id: "GW1",
    provider: "PAY0",
    label: "Pay0",
    merchant_name: "Royal Club",
    upi_id: "",
    key_id: "api-key-123",
    key_secret: encryptSecret(secret),
    webhook_secret: ""
  };
}

function withFetch(handler, fn) {
  const original = globalThis.fetch;
  const calls = [];
  globalThis.fetch = async (url, options = {}) => {
    calls.push({ url: String(url), options });
    return handler(String(url), options);
  };
  return Promise.resolve(fn(calls)).finally(() => {
    globalThis.fetch = original;
  });
}

function jsonResponse(body, status = 200) {
  return {
    ok: status >= 200 && status < 300,
    status,
    async json() {
      return body;
    },
    async text() {
      return JSON.stringify(body);
    }
  };
}

test("the Pay0 webhook hash is HMAC-SHA256(order_id, secret)", () => {
  const expected = crypto.createHmac("sha256", "secret-key").update("ORDER123").digest("hex");
  assert.equal(pay0WebhookHash("ORDER123", "secret-key"), expected);
});

test("the Pay0 hash check accepts the right hash only", () => {
  const hash = pay0WebhookHash("ORDER123", "secret-key");
  assert.equal(verifyPay0WebhookHash({ orderId: "ORDER123", secret: "secret-key", hash }), true);
  assert.equal(verifyPay0WebhookHash({ orderId: "ORDER124", secret: "secret-key", hash }), false);
  assert.equal(verifyPay0WebhookHash({ orderId: "ORDER123", secret: "wrong", hash }), false);
  assert.equal(verifyPay0WebhookHash({ orderId: "ORDER123", secret: "secret-key", hash: "" }), false);
});

test("a Pay0 order is created with the documented form fields", async () => {
  await withFetch(
    () =>
      jsonResponse({
        status: true,
        message: "Order Created Successfully",
        result: {
          orderId: "PAY0-7788",
          payment_url: "https://pay.pay0.shop/payment/XYZ"
        }
      }),
    async (calls) => {
      const result = await createProviderOrder(pay0Gateway(), {
        amount: 500,
        orderRef: "UPO123",
        note: "Wallet Top-Up",
        user: { member_id: "M-1", full_name: "Test Member", phone: "9876543210" },
        callbackUrl: "https://api.royalclubpro.com/api/payments/webhook/pay0"
      });

      assert.equal(result.providerOrderId, "PAY0-7788");
      assert.equal(result.checkoutUrl, "https://pay.pay0.shop/payment/XYZ");

      const call = calls[0];
      assert.match(call.url, /^https:\/\/api\.pay0\.shop\/api\/v1\/create-order$/);
      assert.equal(call.options.method, "POST");
      assert.match(call.options.headers["Content-Type"], /x-www-form-urlencoded/);
      const form = new URLSearchParams(call.options.body);
      assert.equal(form.get("user_token"), "api-key-123");
      assert.equal(form.get("order-id"), "UPO123");
      assert.equal(form.get("amount"), "500.00");
      assert.equal(form.get("customer_mobile"), "9876543210");
      assert.equal(form.get("customer_name"), "Test Member");
      assert.equal(
        form.get("redirect_url"),
        "https://api.royalclubpro.com/api/payments/webhook/pay0"
      );
    }
  );
});

test("a failed Pay0 order throws a 502 with the provider message", async () => {
  await withFetch(
    () => jsonResponse({ status: false, message: "Your Plan Expired Please Renew" }),
    async () => {
      await assert.rejects(
        () =>
          createProviderOrder(pay0Gateway(), {
            amount: 500,
            orderRef: "UPO124",
            note: "",
            user: { member_id: "M-1", full_name: "Test Member", phone: "9876543210" }
          }),
        (err) => {
          assert.equal(err.statusCode, 502);
          assert.match(err.message, /Plan Expired/);
          return true;
        }
      );
    }
  );
});

test("Pay0 order status maps SUCCESS to PAID and PENDING to PENDING", async () => {
  await withFetch(
    () =>
      jsonResponse({
        status: true,
        message: "Transaction Successfully",
        result: { txnStatus: "SUCCESS", orderId: "UPO125", amount: "500", utr: "450545454245" }
      }),
    async (calls) => {
      const status = await fetchProviderOrderStatus(pay0Gateway(), "UPO125");
      assert.equal(status, "PAID");
      const form = new URLSearchParams(calls[0].options.body);
      assert.equal(form.get("user_token"), "api-key-123");
      assert.equal(form.get("order-id"), "UPO125");
      assert.match(calls[0].url, /check-order-status$/);
    }
  );

  await withFetch(
    () =>
      jsonResponse({
        status: true,
        result: { txnStatus: "PENDING", orderId: "UPO126", amount: "500" }
      }),
    async () => {
      assert.equal(await fetchProviderOrderStatus(pay0Gateway(), "UPO126"), "PENDING");
    }
  );
});

test("a broken Pay0 status reply stays PENDING", async () => {
  await withFetch(
    () => jsonResponse({ status: false, message: "Error Message" }),
    async () => {
      assert.equal(await fetchProviderOrderStatus(pay0Gateway(), "UPO127"), "PENDING");
    }
  );
});

test("Renflair SMS sends the API key, phone and OTP in the URL", async () => {
  const dispatcher = createOtpDispatcher({
    otpProvider: "renflair",
    renflairApiKey: "RENFLAIR123",
    renflairSmsUrl: "https://sms.renflair.in/V1.php",
    otpTtlMinutes: 10
  });
  assert.equal(dispatcher.isConfigured(), true);

  const original = globalThis.fetch;
  const calls = [];
  globalThis.fetch = async (url) => {
    calls.push(String(url));
    return { ok: true, status: 200, async text() { return "sent"; } };
  };
  try {
    await dispatcher.sendOtp({ recipient: "+91 98765 43210", otp: "4321", flowType: "PHONE_LOGIN" });
  } finally {
    globalThis.fetch = original;
  }

  assert.equal(calls.length, 1);
  const url = new URL(calls[0]);
  assert.equal(url.origin + url.pathname, "https://sms.renflair.in/V1.php");
  assert.equal(url.searchParams.get("API"), "RENFLAIR123");
  assert.equal(url.searchParams.get("PHONE"), "9876543210");
  assert.equal(url.searchParams.get("OTP"), "4321");
});

test("Renflair without an API key is reported as not configured", () => {
  const dispatcher = createOtpDispatcher({ otpProvider: "renflair", renflairApiKey: "" });
  assert.equal(dispatcher.isConfigured(), false);
});
