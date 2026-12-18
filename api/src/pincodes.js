// PIN code -> city (district) and state lookup for the signup profile.
// The India Post directory (18,800+ PIN codes) is bundled with the API, so the
// lookup needs no other network call.
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const DATA_FILE = path.join(path.dirname(fileURLToPath(import.meta.url)), "pincodes.json");

let table = null;

function loadTable() {
  if (!table) table = JSON.parse(fs.readFileSync(DATA_FILE, "utf8"));
  return table;
}

/** Returns { pincode, city, state } for a valid 6-digit PIN code, else null. */
export function lookupPincode(raw) {
  const pin = String(raw ?? "").trim();
  if (!/^[1-9][0-9]{5}$/.test(pin)) return null;
  const hit = loadTable()[pin];
  if (!Array.isArray(hit)) return null;
  return { pincode: pin, city: String(hit[0] ?? ""), state: String(hit[1] ?? "") };
}
