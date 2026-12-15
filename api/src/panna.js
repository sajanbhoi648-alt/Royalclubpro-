/** Matka panna in fixed order: digits 1..9 first, 0 last. "801" -> "180". */
export function canonicalPanna(value) {
  const text = String(value ?? "").replace(/\D/g, "");
  if (text.length !== 3) return text;
  return text
    .split("")
    .sort((a, b) => (a === "0" ? 10 : Number(a)) - (b === "0" ? 10 : Number(b)))
    .join("");
}

/** Splits a Sangam number such as "128-4" or "4-128" into its two parts. */
export function splitSangam(value) {
  const match = /^(\d{1,3})\s*[-/ ]\s*(\d{1,3})$/.exec(String(value ?? "").trim());
  return match ? [match[1], match[2]] : null;
}
