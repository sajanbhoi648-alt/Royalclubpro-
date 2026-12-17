// The Android app talks to old PHP-style paths (signup.php, login.php, session.php).
// Map those paths onto the new routes so the app keeps working without a rebuild.

const ROUTES = new Map([
  ["/login.php", "/auth/login"],
  ["/signup.php", "/auth/signup"],
  ["/session.php", "/me"],
]);

const toRupees = (value) => Math.round(Number(value)) / 100;

const withBalance = (user) => {
  if (!user || typeof user !== "object" || Array.isArray(user)) return user;
  const paise = Number(user.balancePaise ?? user.walletPaise ?? NaN);
  if (!Number.isFinite(paise)) return user;
  return { ...user, wallet_balance: toRupees(paise), balance: toRupees(paise) };
};

const enrich = (payload) => {
  if (!payload || typeof payload !== "object" || Array.isArray(payload)) return payload;
  const out = { ...payload };
  if (out.accessToken && !out.token) out.token = out.accessToken;
  if (out.refreshToken && !out.refresh_token) out.refresh_token = out.refreshToken;
  if (out.user) out.user = withBalance(out.user);
  return withBalance(out);
};

export function legacyAppRoutes(req, res, next) {
  const path = String(req.path || "").toLowerCase();
  if (!ROUTES.has(path)) return next();

  const body = req.body && typeof req.body === "object" ? req.body : {};

  if (path === "/signup.php") {
    req.url = ROUTES.get(path);
    req.body = {
      phone: body.phone,
      password: body.password,
      name: body.full_name ?? body.fullName ?? body.name,
      email: body.email,
      referralCode: body.referral_code ?? body.referralCode,
    };
  } else if (path === "/login.php") {
    req.url = ROUTES.get(path);
    req.body = {
      phone: body.phone ?? body.login_id ?? body.username ?? body.email,
      password: body.password,
    };
  } else if (req.method === "POST") {
    const action = String(body.action ?? "").toLowerCase();
    if (action === "refresh") {
      req.url = "/auth/refresh";
      req.body = { refreshToken: body.refresh_token ?? body.refreshToken };
    } else if (action === "logout") {
      req.url = "/auth/logout";
      req.body = {};
    } else if (action === "verify_mpin") {
      req.url = "/auth/mpin/verify";
      req.body = { mpin: body.mpin };
    } else if (action === "set_mpin") {
      req.url = "/auth/mpin/set";
      req.body = { mpin: body.mpin };
    } else {
      return next();
    }
  } else {
    req.url = ROUTES.get(path);
  }

  const originalJson = res.json.bind(res);
  res.json = (payload) => originalJson(enrich(payload));
  return next();
}
