// Translates FAQ text into the five app languages through Google Translate's public endpoint.
// A failed translation never breaks FAQ save or load; English is used as the fallback.

export const FAQ_LANGUAGE_CODES = ["hi", "kn", "te", "mr", "gu"];

const TRANSLATE_TIMEOUT_MS = 8000;

async function translateText(text, target) {
  const input = String(text ?? "").trim();
  if (!input) return "";
  const url =
    "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" +
    encodeURIComponent(target) +
    "&dt=t&q=" +
    encodeURIComponent(input);
  const res = await fetch(url, { signal: AbortSignal.timeout(TRANSLATE_TIMEOUT_MS) });
  if (!res.ok) throw new Error(`translate ${target} -> HTTP ${res.status}`);
  const data = await res.json();
  const parts = Array.isArray(data?.[0]) ? data[0] : [];
  const out = parts
    .map((part) => (Array.isArray(part) ? part[0] ?? "" : ""))
    .join("")
    .trim();
  if (!out) throw new Error(`translate ${target} -> empty result`);
  return out;
}

/** Reads the stored translations JSON safely. Returns {} when missing or broken. */
export function parseTranslations(raw) {
  if (!raw) return {};
  if (typeof raw === "object") return raw;
  try {
    const value = JSON.parse(String(raw));
    return value && typeof value === "object" && !Array.isArray(value) ? value : {};
  } catch {
    return {};
  }
}

/** Returns { hi: "...", kn: "...", ... } for one text. */
export async function translateAll(text) {
  const out = {};
  await Promise.all(
    FAQ_LANGUAGE_CODES.map(async (code) => {
      try {
        const value = await translateText(text, code);
        if (value) out[code] = value;
      } catch (error) {
        console.error(`Translation failed for ${code}: ${error.message}`);
      }
    }),
  );
  return out;
}

/** Returns { hi: { q, a }, kn: { q, a }, ... } for one FAQ. */
export async function translateFaq(question, answer) {
  const [q, a] = await Promise.all([translateAll(question), translateAll(answer)]);
  const out = {};
  for (const code of FAQ_LANGUAGE_CODES) {
    if (q[code] && a[code]) out[code] = { q: q[code], a: a[code] };
  }
  return out;
}
