import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const repo = process.env.LUMINA_REPO || 'SwiQk-ovo/lumina-weather';
const tokenFile = process.env.LUMINA_TOKEN_FILE;
if (!tokenFile || !fs.existsSync(tokenFile)) {
  console.error('missing token file');
  process.exit(1);
}
const token = fs.readFileSync(tokenFile, 'utf8').trim();
const api = 'https://api.github.com';
const headers = {
  Authorization: `Bearer ${token}`,
  'User-Agent': 'LuminaWeather-Deploy',
  Accept: 'application/vnd.github+json',
  'X-GitHub-Api-Version': '2022-11-28'
};

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const releaseDir = path.join(root, 'release');
const manifest = JSON.parse(fs.readFileSync(path.join(releaseDir, 'version.json'), 'utf8'));
const tag = `v${manifest.versionName}`;
const apkName = `lumina-weather-${manifest.versionName}.apk`;
const apkPath = path.join(releaseDir, apkName);
if (!fs.existsSync(apkPath)) {
  console.error(`missing APK: ${apkPath}`);
  process.exit(1);
}

async function json(url, options = {}) {
  const res = await fetch(`${api}${url}`, { ...options, headers: { ...headers, ...(options.headers || {}) } });
  const text = await res.text();
  let body = null;
  try { body = text ? JSON.parse(text) : null; } catch { body = text; }
  if (!res.ok) {
    const error = new Error(`${res.status} ${url}: ${typeof body === 'string' ? body : JSON.stringify(body)}`);
    error.status = res.status;
    throw error;
  }
  return body;
}

let release;
try {
  release = await json(`/repos/${repo}/releases`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      tag_name: tag,
      name: `浮光天气 ${tag}`,
      body: manifest.updateLog || `浮光天气 ${tag}`,
      draft: false,
      prerelease: false,
      make_latest: 'true'
    })
  });
  console.log(`created release ${release.id}`);
} catch (error) {
  if (error.status !== 422) throw error;
  release = await json(`/repos/${repo}/releases/tags/${tag}`);
  console.log(`using existing release ${release.id}`);
}

const assets = await json(`/repos/${repo}/releases/${release.id}/assets`);
for (const asset of assets) {
  if (asset.name === apkName || asset.name === 'version.json') {
    await json(`/repos/${repo}/releases/assets/${asset.id}`, { method: 'DELETE' });
    console.log(`deleted old asset ${asset.name}`);
  }
}

async function upload(name, filePath, contentType) {
  const data = fs.readFileSync(filePath);
  const res = await fetch(`https://uploads.github.com/repos/${repo}/releases/${release.id}/assets?name=${encodeURIComponent(name)}`, {
    method: 'POST',
    headers: {
      ...headers,
      'Content-Type': contentType,
      'Content-Length': String(data.length)
    },
    body: data
  });
  const text = await res.text();
  if (!res.ok) throw new Error(`upload ${name} failed: ${res.status} ${text.slice(0, 300)}`);
  const body = JSON.parse(text);
  console.log(`uploaded ${name} (${(body.size / 1024 / 1024).toFixed(2)} MB) -> ${body.browser_download_url}`);
}

await upload(apkName, apkPath, 'application/vnd.android.package-archive');
await upload('version.json', path.join(releaseDir, 'version.json'), 'application/json');
console.log('done');
