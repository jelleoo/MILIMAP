import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

// Read only the two public settings. Never print keys, tokens or raw server errors.
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../..');
const properties = fs.readFileSync(path.join(root, 'apps/android/local.properties'), 'utf8');
const setting = name => properties.split(/\r?\n/).find(line => line.startsWith(`${name}=`))?.slice(name.length + 1).trim();
const url = setting('SUPABASE_URL');
const key = setting('SUPABASE_PUBLISHABLE_KEY');
if (!/^https:\/\/[a-z0-9-]+\.supabase\.co$/.test(url ?? '') || !key?.startsWith('sb_publishable_')) throw Error('Public project settings required');
for (const [name, endpoint, expected] of [
  ['business registry', '/rest/v1/businesses?select=id&limit=1', 200],
  ['public ratings', '/rest/v1/review_summaries?select=*&limit=1', 200],
  ['private favorites blocked', '/rest/v1/favorites?select=*&limit=1', 401],
  ['private profiles blocked', '/rest/v1/profiles?select=*&limit=1', 401],
]) {
  const response = await fetch(url + endpoint, { headers: { apikey: key, Prefer: 'timezone=Asia/Seoul' }, signal: AbortSignal.timeout(20000) });
  const text = await response.text();
  const pass = expected === 401 ? [401, 403].includes(response.status) : response.status === expected;
  console.log(JSON.stringify({ check: name, status: response.status, pass, timezoneApplied: response.headers.get('preference-applied')?.includes('timezone=Asia/Seoul'), rows: pass && expected === 200 ? JSON.parse(text).length : undefined }));
  if (!pass) process.exitCode = 1;
}
