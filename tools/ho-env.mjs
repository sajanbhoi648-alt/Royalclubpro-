import fs from "node:fs";

const TOKEN = process.env.HOSTINGER_API_TOKEN;
const USER = process.env.HO_USER || "u172717197";
const DOMAIN = process.env.HO_DOMAIN || "api.royalclubpro.com";
const SITE = `https://developers.hostinger.com/api/hosting/v1/accounts/${USER}/websites/${DOMAIN}`;

const ho = async (method, path, body) => {
  const res = await fetch(`${SITE}${path}`, {
    method,
    headers: { Authorization: `Bearer ${TOKEN}`, "Content-Type": "application/json" },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let data = text;
  try {
    data = JSON.parse(text);
  } catch {
    /* keep text */
  }
  return { status: res.status, data };
};

const step = process.argv[2] || "get";

if (step === "get") {
  console.log(JSON.stringify((await ho("GET", "/nodejs/builds/settings/env")).data));
} else if (step === "set") {
  const env_vars = JSON.parse(fs.readFileSync(process.argv[3], "utf8"));
  const res = await ho("PUT", "/nodejs/builds/settings/env", { env_vars });
  console.log("put env:", res.status, JSON.stringify(res.data).slice(0, 200));
  const after = (await ho("GET", "/nodejs/builds/settings/env")).data;
  const list = after?.env_vars || after || [];
  console.log("keys after:", list.map((item) => item.key).join(","));
} else if (step === "restart") {
  console.log("restart:", JSON.stringify(await ho("POST", "/nodejs/server/restart")).slice(0, 200));
}
