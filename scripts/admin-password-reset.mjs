// Admin login reset tool for the Royal Club Pro API (MongoDB).
//
// The live API (https://api.royalclubpro.com/api) has no "forgot password"
// route. This script reads the admin account from the database and, when you
// ask it to, writes a new password hash.
//
// Run it on the API server (where the API runs), because MONGODB_URI is set
// there.
//
//   # 1. See the admin email(s) and the field names in use
//   MONGODB_URI="..." node scripts/admin-password-reset.mjs --list
//
//   # 2. Set a new password for one admin
//   MONGODB_URI="..." node scripts/admin-password-reset.mjs \
//     --email you@example.com --password "NewPass123" \
//     --collection admins --hash-field passwordHash
//
// Put MONGODB_URI in an env var. Do not paste it into a file.
//
// Requires: npm i mongodb bcryptjs

import { MongoClient } from "mongodb";
import bcrypt from "bcryptjs";

const args = process.argv.slice(2);
const get = (name, fallback = undefined) => {
  const i = args.indexOf(`--${name}`);
  return i === -1 ? fallback : args[i + 1];
};
const flag = (name) => args.includes(`--${name}`);

const uri = process.env.MONGODB_URI;
if (!uri) {
  console.error("MONGODB_URI is not set. Export it first, then run again.");
  process.exit(1);
}

const email = get("email");
const password = get("password");
const listOnly = flag("list");

const client = new MongoClient(uri);
await client.connect();
const db = client.db(process.env.MONGODB_DB || undefined);

const looksLikeAdmin = (doc) =>
  typeof doc?.email === "string" &&
  Object.keys(doc).some((k) => /pass/i.test(k));

if (listOnly || !email) {
  console.log(`Database: ${db.databaseName}`);
  const collections = await db.listCollections().toArray();
  for (const { name } of collections) {
    const docs = await db.collection(name).find({}).limit(200).toArray();
    const admins = docs.filter(looksLikeAdmin);
    if (admins.length === 0) continue;
    console.log(`\nCollection: ${name}`);
    for (const doc of admins) {
      const hashField = Object.keys(doc).find((k) => /pass/i.test(k));
      const hash = String(doc[hashField] ?? "");
      console.log(`  email: ${doc.email}`);
      console.log(`  hash field: ${hashField}`);
      console.log(
        `  hash looks like: ${
          hash.startsWith("$2")
            ? "bcrypt"
            : hash.startsWith("$argon2")
              ? "argon2 (this script cannot write it)"
              : hash.includes(":") && hash.length < 200
                ? "scrypt/salt:hash (this script cannot write it)"
                : "unknown"
        }`,
      );
    }
  }
  console.log(
    "\nNext: add --email <admin email> --password <new password> --collection <collection> --hash-field <hash field>",
  );
  await client.close();
  process.exit(0);
}

if (!password || password.length < 8) {
  console.error("Give --password with at least 8 characters.");
  process.exit(1);
}

const collection = get("collection");
const hashField = get("hash-field", "passwordHash");
if (!collection) {
  console.error("Give --collection (run --list first to see it).");
  process.exit(1);
}

const hash = await bcrypt.hash(password, 10);
const result = await db
  .collection(collection)
  .updateOne({ email }, { $set: { [hashField]: hash } });

if (result.matchedCount === 0) {
  console.error(`No admin with email ${email} in ${collection}.`);
  process.exit(1);
}

console.log(`Password updated for ${email} in ${collection}.${hashField}`);
await client.close();
