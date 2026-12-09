import { fetchProviderOrderStatus } from "./upiGateway.js";

/**
 * Background payment watcher.
 *
 * Members often close the app right after paying. This job asks the merchant
 * account (Paytm / Razorpay / Cashfree) for the status of every pending order
 * and credits the wallet when the provider says PAID. It runs on a timer, so
 * no member action is needed.
 */
export function startPaymentWatcher({
  store,
  intervalSeconds = 60,
  logger = console,
  checkStatus = fetchProviderOrderStatus
}) {
  const intervalMs = Math.max(15, Number(intervalSeconds) || 60) * 1000;
  let timer = null;
  let running = false;

  async function tick() {
    if (running) return;
    running = true;
    try {
      const pending = await store.listPendingPaymentOrdersForSync({
        limit: 25,
        maxAgeMinutes: 60 * 24
      });
      for (const entry of pending) {
        const { order, gateway } = entry;
        if (!gateway || !order?.providerOrderId) continue;
        let status = "PENDING";
        try {
          status = await checkStatus(gateway, order.providerOrderId);
        } catch (err) {
          logger.warn?.(`[payment-watcher] status check failed for ${order.id}: ${err?.message}`);
          continue;
        }
        if (status === "PAID") {
          const result = await store.markPaymentOrderPaid(order.id, {
            adminNote: "Auto verified by background payment watcher"
          });
          if (result?.walletBalance !== undefined) {
            logger.log?.(`[payment-watcher] credited order ${order.id} (₹${order.amount})`);
          }
        } else if (status === "FAILED") {
          await store.markPaymentOrderFailed(order.id, "Provider reported a failed payment.");
          logger.log?.(`[payment-watcher] order ${order.id} failed at provider`);
        }
      }
    } catch (err) {
      logger.warn?.(`[payment-watcher] tick failed: ${err?.message}`);
    } finally {
      running = false;
    }
  }

  timer = setInterval(tick, intervalMs);
  if (typeof timer.unref === "function") timer.unref();
  const kickoff = setTimeout(() => {
    tick().catch(() => {});
  }, 5000);
  if (typeof kickoff.unref === "function") kickoff.unref();

  return {
    runOnce: tick,
    stop: () => {
      if (timer) clearInterval(timer);
      timer = null;
      clearTimeout(kickoff);
    }
  };
}
