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

/** Returns { hi: { q, a }, kn: { q, a }, ... } for one FAQ. */
export async function translateFaq(question, answer) {
  const out = {};
  await Promise.all(
    FAQ_LANGUAGE_CODES.map(async (code) => {
      try {
        const [q, a] = await Promise.all([
          translateText(question, code),
          translateText(answer, code),
        ]);
        if (q && a) out[code] = { q, a };
      } catch (error) {
        console.error(`FAQ translation failed for ${code}: ${error.message}`);
      }
    }),
  );
  return out;
}
