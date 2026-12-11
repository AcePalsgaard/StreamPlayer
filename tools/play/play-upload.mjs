// Upload an AAB to a Google Play track via the Play Developer API.
// Usage: node play-upload.mjs <aab> --version-code N --name "61 (2026.12)" --notes notes.txt [--track beta] [--commit]
//   --track: production | beta (open testing) | alpha (closed testing) | internal. Default: beta.
//   Without --commit: validate only, then delete the edit.
import { readFileSync } from "node:fs";
import { createSign } from "node:crypto";
import { homedir } from "node:os";
import { join } from "node:path";

const pkg = "dk.Android.Cpmonster.StreamPlayer";
const aab = process.argv[2];
const commit = process.argv.includes("--commit");
const arg = (n, d) => { const i = process.argv.indexOf(n); return i > 0 ? process.argv[i + 1] : d; };
const track = arg("--track", "beta");
const expectedCode = Number(arg("--version-code"));
const releaseName = arg("--name");
const notesFile = arg("--notes");
if (!aab || !expectedCode || !releaseName || !notesFile) {
  console.error("Missing <aab>, --version-code, --name or --notes"); process.exit(1);
}
const notes = readFileSync(notesFile, "utf8").trim();
const key = JSON.parse(readFileSync(join(homedir(), ".keys", "gen-lang-client-0418284192-29ae594645cb.json"), "utf8"));
const b64 = (b) => Buffer.from(b).toString("base64url");
const now = Math.floor(Date.now() / 1000);
const unsigned = b64(JSON.stringify({ alg: "RS256", typ: "JWT" })) + "." + b64(JSON.stringify({
  iss: key.client_email, scope: "https://www.googleapis.com/auth/androidpublisher",
  aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600 }));
const jwt = unsigned + "." + createSign("RSA-SHA256").update(unsigned).sign(key.private_key, "base64url");
const tok = await (await fetch("https://oauth2.googleapis.com/token", { method: "POST",
  headers: { "Content-Type": "application/x-www-form-urlencoded" },
  body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: jwt }) })).json();
if (!tok.access_token) { console.error("Auth failed:", tok.error_description ?? tok.error); process.exit(1); }
const h = { Authorization: `Bearer ${tok.access_token}` };
const base = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${pkg}`;
const api = async (method, path, body) => {
  const r = await fetch(base + path, { method, headers: { ...h, ...(body ? { "Content-Type": "application/json" } : {}) },
    body: body ? JSON.stringify(body) : undefined });
  if (!r.ok) throw new Error(`${method} ${path}: ${r.status} ${await r.text()}`);
  return r.status === 204 || method === "DELETE" ? null : r.json();
};

const edit = await api("POST", "/edits");
let done = false;
try {
  const up = await fetch(`https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/${pkg}/edits/${edit.id}/bundles?uploadType=media`,
    { method: "POST", headers: { ...h, "Content-Type": "application/octet-stream" }, body: readFileSync(aab) });
  if (!up.ok) throw new Error(`upload: ${up.status} ${await up.text()}`);
  const bundle = await up.json();
  console.log("Uploaded versionCode", bundle.versionCode);
  if (bundle.versionCode !== expectedCode) throw new Error("unexpected versionCode " + bundle.versionCode);
  await api("PUT", `/edits/${edit.id}/tracks/${track}`, { track, releases: [{
    name: releaseName, versionCodes: [String(bundle.versionCode)], status: "completed",
    releaseNotes: [{ language: "en-GB", text: notes }] }] });
  const v = await api("POST", `/edits/${edit.id}:validate`);
  console.log("Validated edit", v.id, "for track", track);
  if (commit) { const c = await api("POST", `/edits/${edit.id}:commit`); console.log("Committed edit", c.id); done = true; }
} finally {
  if (!done) await api("DELETE", `/edits/${edit.id}`).catch(() => {});
}
