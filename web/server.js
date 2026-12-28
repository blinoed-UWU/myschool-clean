'use strict';

const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const HOST = '127.0.0.1';
const PORT = Math.max(1, Math.min(65535, Number(process.env.PORT) || 4173));
const STATIC_DIR = __dirname;

const MES_AUTH_ISSUER = 'Bearer FqzGn1dTJ9BQCHgV0rmMjtYFIgaFf9TrGVEzgtju-zbtIbeJSkIyDcl0e2QMirTNpEqovTT8NvOLZI0XklVEIw';
const MES_SOFTWARE_STATEMENT = 'eyJ0eXAiOiJKV1QiLCJibGl0ejpraW5kIjoiU09GVF9TVE0iLCJhbGciOiJSUzI1NiJ9.eyJncmFudF90eXBlcyI6WyJhdXRob3JpemF0aW9uX2NvZGUiLCJwYXNzd29yZCIsImNsaWVudF9jcmVkZW50aWFscyIsInJlZnJlc2hfdG9rZW4iXSwic2NvcGUiOiJiaXJ0aGRheSBibGl0el9jaGFuZ2VfcGFzc3dvcmQgYmxpdHpfYXBpX3VzZWNfY2hnIGJsaXR6X3VzZXJfcmlnaHRzIGNvbnRhY3RzIG9wZW5pZCBwcm9maWxlIGJsaXR6X3JtX3JpZ2h0cyBibGl0el9hcGlfc3lzX3VzZXJfY2hnIGJsaXR6X2FwaV9zeXNfdXNlcnMgYmxpdHpfYXBpX3N5c191c2Vyc19jaGcgc25pbHMgYmxpdHpfYXBpX3N5c191c2VjX2NoZyBibGl0el9xcl9hdXRoIiwianRpIjoiYTVlM2NiMGQtYTBmYi00ZjI1LTk3ODctZTllYzRjOTFjM2ZkIiwic29mdHdhcmVfaWQiOiJkbmV2bmlrLm1vcy5ydSIsInNvZnR3YXJlX3ZlcnNpb24iOiIxIiwicmVzcG9uc2VfdHlwZXMiOlsiY29kZSIsInRva2VuIl0sImlhdCI6MTYzNjcyMzQzOSwiaXNzIjoiaHR0cHM6Ly9sb2dpbi5tb3MucnUiLCJyZWRpcmVjdF91cmlzIjpbImh0dHA6Ly9sb2NhbGhvc3QiLCJzaGVsbDovL2F1dGhwb3J0YWwiLCJkbmV2bmlrLW1lczovL29hdXRoMnJlZGlyZWN0IiwiaHR0cHM6Ly9zY2hvb2wubW9zLnJ1L2F1dGgvbWFpbi9jYWxsYmFjayIsImh0dHBzOi8vc2Nob29sLm1vcy5ydS92MS9vYXV0aC9jYWxsYmFjayIsImh0dHBzOi8vZG5ldm5pay5tb3MucnUvc3VkaXIiLCJodHRwczovL3NjaG9vbC5tb3MucnUvYXV0aC9jYWxsYmFjayIsImh0dHA6Ly9kbmV2bmlrLm1vcy5ydS9zdWRpciJdLCJhdWQiOlsiZG5ldm5pay5tb3MucnUiXX0.EERWGw5RGhLQ1vBiGrdG_eJrCyJEyan-H4UWT1gr4B9ZfP58pyJoVw5wTt8YFqzwbvHNQBnvrYfMCzOkHpsU7TxlETJpbWcWbnV5JI-inzXGyKCic2fAVauVCjos3v6AFiP6Uw6ZXIC6b9kQ5WgRVM66B9UwAB2MKTThTohJP7_MNZJ0RiOd8RLlvF4C7yfuqoGU2-KWLwr78ATniTvYFWszl8jAi_SiD9Ai1GWW4mO9-JQ01f4N9umC5Cy2tYiZhxbaz2rOsAQBBjY6rbCCJbCpb1lyGfs2qhhAB-ODGTq7W7r1WBlAm5EXlPpuW_9pi8uxdxiqjkG3d6xy7h7gtQ';

const ALLOWED_ORIGINS = new Set([
  'https://blinoed-uwu.github.io',
  `http://127.0.0.1:${PORT}`,
  `http://localhost:${PORT}`
]);

const ALLOWED_RETURN_URLS = new Set([
  'https://blinoed-uwu.github.io/myschool-clean/',
  `http://127.0.0.1:${PORT}/`,
  `http://localhost:${PORT}/`
]);

const ALLOWED_PROXY_HOSTS = new Set([
  'authedu.mosreg.ru',
  'myschool.mosreg.ru',
  'school.mos.ru',
  'dnevnik.mos.ru',
  'login.mos.ru'
]);

const ALLOWED_METHODS = new Set(['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS']);
const GDZ_PATH_RE = /^\/class-(?:1[01]|[1-9])\/[a-z0-9_-]+(?:\/[a-z0-9_-]+)?\/$/i;

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.ico': 'image/x-icon',
  '.woff2': 'font/woff2'
};

const pendingOAuth = new Map();
const gdzPageCache = new Map();
const gdzCookies = new Map();

function randomPkceVerifier(len = 80) {
  return crypto.randomBytes(len).toString('base64url').slice(0, len);
}

function prunePendingOAuth() {
  const cutoff = Date.now() - 15 * 60 * 1000;
  for (const [k, v] of pendingOAuth.entries()) {
    if (!v || v.createdAt < cutoff) pendingOAuth.delete(k);
  }
}

function normalizeReturnUrl(raw) {
  if (!raw) return `http://127.0.0.1:${PORT}/`;
  try {
    const u = new URL(String(raw));
    const clean = `${u.origin}${u.pathname.endsWith('/') ? u.pathname : `${u.pathname}/`}`;
    if (ALLOWED_RETURN_URLS.has(clean)) return clean;
  } catch {}
  return `http://127.0.0.1:${PORT}/`;
}

function applyCors(req, res) {
  const origin = req.headers.origin;
  if (origin && ALLOWED_ORIGINS.has(origin)) {
    res.setHeader('Access-Control-Allow-Origin', origin);
    res.setHeader('Vary', 'Origin');
  }
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');
  res.setHeader('Access-Control-Allow-Private-Network', 'true');
  res.setHeader('Access-Control-Max-Age', '600');
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Referrer-Policy', 'no-referrer');
  res.setHeader('X-Frame-Options', 'DENY');
}

function isOriginAllowed(req) {
  const origin = req.headers.origin;
  return !origin || ALLOWED_ORIGINS.has(origin);
}

async function readResponseTextCapped(res, maxBytes) {
  const cl = Number(res.headers.get('content-length') || 0);
  if (cl > maxBytes) throw new Error('Response too large');
  if (!res.body || typeof res.body.getReader !== 'function') {
    const txt = await res.text();
    if (Buffer.byteLength(txt, 'utf8') > maxBytes) throw new Error('Response too large');
    return txt;
  }
  const reader = res.body.getReader();
  const chunks = [];
  let total = 0;
  try {
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel().catch(() => {});
        throw new Error('Response too large');
      }
      chunks.push(Buffer.from(value));
    }
  } finally {
    try { reader.releaseLock(); } catch {}
  }
  return Buffer.concat(chunks).toString('utf8');
}

function sendJson(res, status, obj) {
  const body = JSON.stringify(obj);
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
  res.end(body);
}

function redirect(res, location) {
  res.writeHead(302, { Location: location, 'Cache-Control': 'no-store' });
  res.end();
}

function readBody(req, limitBytes = 256 * 1024) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > limitBytes) {
        reject(new Error('Body too large'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
    req.on('error', reject);
  });
}

function base64UrlJson(obj) {
  return Buffer.from(JSON.stringify(obj), 'utf8').toString('base64url');
}

function captureCookies(headers) {
  const list = typeof headers.getSetCookie === 'function' ? headers.getSetCookie() : [];
  for (const raw of list) {
    const pair = String(raw || '').split(';')[0];
    const eq = pair.indexOf('=');
    if (eq > 0) {
      const k = pair.slice(0, eq).trim();
      const v = pair.slice(eq + 1).trim();
      if (k) {
        if (gdzCookies.size >= 64 && !gdzCookies.has(k)) {
          const oldest = gdzCookies.keys().next().value;
          if (oldest) gdzCookies.delete(oldest);
        }
        gdzCookies.set(k, v);
      }
    }
  }
}

function cookieHeader() {
  const parts = [];
  for (const [k, v] of gdzCookies.entries()) parts.push(`${k}=${v}`);
  return parts.join('; ');
}

function sanitizeHeaders(rawHeaders) {
  const out = {};
  if (!rawHeaders || typeof rawHeaders !== 'object') return out;
  for (const [k, v] of Object.entries(rawHeaders)) {
    const lk = String(k || '').toLowerCase();
    if (lk === 'host' || lk === 'origin' || lk === 'referer' || lk === 'content-length' || lk === 'connection') continue;
    out[k] = String(v == null ? '' : v).replace(/[\r\n]/g, '');
  }
  return out;
}

async function activateToken(diary, token) {
  const base = diary === 'mes' ? 'https://dnevnik.mos.ru/' : 'https://myschool.mosreg.ru/';
  const ctrl = new AbortController();
  const tid = setTimeout(() => ctrl.abort(), 5000);
  try {
    await fetch(`${base}acl/api/users/profile_info`, {
      method: 'GET',
      headers: {
        'auth-token': token,
        'partner-source-id': 'MOBILE',
        'Accept': 'application/json'
      },
      signal: ctrl.signal
    });
  } catch {} finally {
    clearTimeout(tid);
  }
}

async function handleAuthStart(reqUrl, res) {
  prunePendingOAuth();
  const diary = reqUrl.searchParams.get('diary') === 'mes' ? 'mes' : 'mosreg';
  const mode = reqUrl.searchParams.get('mode') === 'password' ? 'password' : 'esia';
  const returnTo = normalizeReturnUrl(reqUrl.searchParams.get('return_to'));
  const state = crypto.randomUUID();
  const callbackUrl = `http://127.0.0.1:${PORT}/auth/callback`;

  if (diary === 'mosreg') {
    pendingOAuth.set(state, { diary, mode, returnTo, createdAt: Date.now() });
    const endpoint = mode === 'password'
      ? 'https://authedu.mosreg.ru/v3/auth/kauth/login'
      : 'https://authedu.mosreg.ru/v3/auth/esia/login';
    const target = `${endpoint}?redirect_url=${encodeURIComponent(callbackUrl)}&state=${encodeURIComponent(state)}`;
    return redirect(res, target);
  }

  try {
    const regRes = await fetch('https://login.mos.ru/sps/oauth/register', {
      method: 'POST',
      headers: {
        'Authorization': MES_AUTH_ISSUER,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        software_id: 'dnevnik.mos.ru',
        device_type: 'android_phone',
        software_statement: MES_SOFTWARE_STATEMENT
      })
    });
    if (!regRes.ok) {
      return redirect(res, `${returnTo}#auth_error=${encodeURIComponent(`mos.ru registration HTTP ${regRes.status}`)}`);
    }
    const regJson = await regRes.json();
    const clientId = regJson.client_id || '';
    const clientSecret = regJson.client_secret || '';
    if (!clientId || !clientSecret) {
      return redirect(res, `${returnTo}#auth_error=${encodeURIComponent('mos.ru не вернул client_id / client_secret')}`);
    }
    const codeVerifier = randomPkceVerifier(80);
    const challenge = crypto.createHash('sha256').update(codeVerifier).digest('base64url');
    const redirectUri = `http://localhost:${PORT}/auth/callback`;
    pendingOAuth.set(state, { diary: 'mes', mode, returnTo, clientId, clientSecret, codeVerifier, redirectUri, createdAt: Date.now() });
    const params = new URLSearchParams({
      scope: 'birthday contacts openid profile snils blitz_change_password blitz_user_rights blitz_qr_auth',
      access_type: 'offline',
      response_type: 'code',
      client_id: clientId,
      redirect_uri: redirectUri,
      state,
      prompt: 'login',
      code_challenge: challenge,
      code_challenge_method: 'S256',
      bip_action_hint: 'used_sms'
    });
    return redirect(res, `https://login.mos.ru/sps/oauth/ae?${params.toString()}`);
  } catch (err) {
    return redirect(res, `${returnTo}#auth_error=${encodeURIComponent(String(err.message || err))}`);
  }
}

async function handleAuthCallback(reqUrl, res) {
  prunePendingOAuth();
  const retState = reqUrl.searchParams.get('state') || '';
  const pending = pendingOAuth.get(retState) || null;
  if (retState && pending) pendingOAuth.delete(retState);

  const returnTo = pending ? pending.returnTo : `http://127.0.0.1:${PORT}/`;
  const diary = pending ? pending.diary : 'mosreg';
  const authError = reqUrl.searchParams.get('error_description') || reqUrl.searchParams.get('error');
  if (authError) {
    return redirect(res, `${returnTo}#auth_error=${encodeURIComponent(authError)}`);
  }

  const directToken = reqUrl.searchParams.get('token') || reqUrl.searchParams.get('access_token');
  if (directToken && directToken.split('.').length >= 3) {
    await activateToken(diary, directToken);
    return redirect(res, `${returnTo}#auth=${base64UrlJson({ diary, token: directToken })}`);
  }

  const code = reqUrl.searchParams.get('code');
  if (!code) {
    return redirect(res, `${returnTo}#auth_error=${encodeURIComponent('Портал не вернул код авторизации.')}`);
  }

  try {
    if (diary === 'mosreg') {
      const exRes = await fetch(`https://authedu.mosreg.ru/v3/auth/token?code=${encodeURIComponent(code)}&state=${encodeURIComponent(retState)}`);
      const exText = await exRes.text();
      let exJson = null;
      try { exJson = JSON.parse(exText); } catch {}
      const tok = exJson && (exJson.token || exJson.access_token || exJson.jwt);
      if (!tok) {
        return redirect(res, `${returnTo}#auth_error=${encodeURIComponent(`Не удалось обменять код на токен (HTTP ${exRes.status}).`)}`);
      }
      await activateToken('mosreg', tok);
      return redirect(res, `${returnTo}#auth=${base64UrlJson({ diary: 'mosreg', token: tok })}`);
    }

    if (!pending || !pending.clientId || !pending.clientSecret || !pending.codeVerifier) {
      return redirect(res, `${returnTo}#auth_error=${encodeURIComponent('Сессия входа МЭШ истекла. Попробуйте снова.')}`);
    }
    const basic = Buffer.from(`${pending.clientId}:${pending.clientSecret}`).toString('base64');
    const form = new URLSearchParams({
      grant_type: 'authorization_code',
      redirect_uri: pending.redirectUri || `http://localhost:${PORT}/auth/callback`,
      code,
      code_verifier: pending.codeVerifier
    });
    const teRes = await fetch('https://login.mos.ru/sps/oauth/te', {
      method: 'POST',
      headers: {
        'Authorization': `Basic ${basic}`,
        'Content-Type': 'application/x-www-form-urlencoded'
      },
      body: form.toString()
    });
    const teJson = await teRes.json().catch(() => ({}));
    const mosToken = teJson && teJson.access_token;
    if (!mosToken) {
      return redirect(res, `${returnTo}#auth_error=${encodeURIComponent('Ошибка получения токена mos.ru.')}`);
    }
    const sudirRes = await fetch('https://school.mos.ru/v3/auth/sudir/auth', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        user_authentication_for_mobile_request: { mos_access_token: mosToken }
      })
    });
    const sudirJson = await sudirRes.json().catch(() => ({}));
    const meshToken = sudirJson && sudirJson.user_authentication_for_mobile_response && sudirJson.user_authentication_for_mobile_response.mesh_access_token;
    if (!meshToken) {
      return redirect(res, `${returnTo}#auth_error=${encodeURIComponent('Ошибка обмена токена МЭШ.')}`);
    }
    await activateToken('mes', meshToken);
    return redirect(res, `${returnTo}#auth=${base64UrlJson({ diary: 'mes', token: meshToken })}`);
  } catch (err) {
    return redirect(res, `${returnTo}#auth_error=${encodeURIComponent(String(err.message || err))}`);
  }
}

async function handleApiProxy(req, res) {
  if (!isOriginAllowed(req)) {
    return sendJson(res, 403, { ok: false, status: 403, error: 'Disallowed origin' });
  }
  let payload;
  try {
    const raw = await readBody(req);
    payload = JSON.parse(raw || '{}');
  } catch {
    return sendJson(res, 400, { ok: false, status: 400, error: 'Invalid JSON body' });
  }

  let target;
  try {
    target = new URL(String(payload.url || ''));
  } catch {
    return sendJson(res, 403, { ok: false, status: 403, error: 'Invalid URL' });
  }

  if (target.protocol !== 'https:' || !ALLOWED_PROXY_HOSTS.has(target.hostname.toLowerCase())) {
    return sendJson(res, 403, { ok: false, status: 403, error: 'Blocked host' });
  }

  const method = String(payload.method || 'GET').toUpperCase();
  if (!ALLOWED_METHODS.has(method)) {
    return sendJson(res, 405, { ok: false, status: 405, error: 'Method not allowed' });
  }

  const ctrl = new AbortController();
  const tid = setTimeout(() => ctrl.abort(), 14000);
  try {
    let curUrl = target.toString();
    let reqHeaders = sanitizeHeaders(payload.headers);
    let upstream = null;
    for (let hop = 0; hop <= 5; hop++) {
      const curParsed = new URL(curUrl);
      const opts = {
        method,
        redirect: 'manual',
        headers: reqHeaders,
        signal: ctrl.signal
      };
      if (payload.body != null && method !== 'GET' && method !== 'HEAD') {
        opts.body = typeof payload.body === 'string' ? payload.body : JSON.stringify(payload.body);
      }
      upstream = await fetch(curUrl, opts);
      if (upstream.status >= 300 && upstream.status < 400) {
        const loc = upstream.headers.get('location');
        if (!loc || hop === 5) return sendJson(res, 403, { ok: false, status: 403, error: 'Redirect blocked' });
        const next = new URL(loc, curUrl);
        if (next.protocol !== 'https:' || !ALLOWED_PROXY_HOSTS.has(next.hostname.toLowerCase())) {
          return sendJson(res, 403, { ok: false, status: 403, error: 'Blocked redirect host' });
        }
        if (next.hostname.toLowerCase() !== curParsed.hostname.toLowerCase()) {
          const stripped = {};
          for (const [hk, hv] of Object.entries(reqHeaders)) {
            const lhk = hk.toLowerCase();
            if (lhk !== 'authorization' && lhk !== 'auth-token') stripped[hk] = hv;
          }
          reqHeaders = stripped;
        }
        curUrl = next.toString();
        continue;
      }
      break;
    }
    const text = await readResponseTextCapped(upstream, 10 * 1024 * 1024);
    let json = null;
    try { json = text ? JSON.parse(text) : null; } catch {}
    return sendJson(res, 200, { ok: upstream.ok, status: upstream.status, json, text });
  } catch (err) {
    return sendJson(res, 200, { ok: false, status: 0, error: String(err.message || err) });
  } finally {
    clearTimeout(tid);
  }
}

const GDZ_CACHE_TTL_MS = 30 * 60 * 1000;
const ALLOWED_GDZ_HOSTS = new Set(['gdz.ru', 'www.gdz.ru']);

async function handleGdzPage(req, reqUrl, res) {
  if (!isOriginAllowed(req)) {
    return sendJson(res, 403, { ok: false, status: 403, error: 'Disallowed origin' });
  }
  const clean = String(reqUrl.searchParams.get('path') || '').trim();
  if (!clean || clean.includes('..') || clean.includes('?') || clean.includes('#') || !GDZ_PATH_RE.test(clean)) {
    return sendJson(res, 403, { ok: false, status: 403, error: 'Invalid GDZ path' });
  }

  const cacheKey = clean.toLowerCase();
  if (gdzPageCache.has(cacheKey)) {
    const hit = gdzPageCache.get(cacheKey);
    if (hit && (Date.now() - hit.ts) < GDZ_CACHE_TTL_MS) {
      return sendJson(res, 200, { ok: true, status: 200, html: hit.html, finalPath: hit.finalPath });
    }
    gdzPageCache.delete(cacheKey);
  }

  const ctrl = new AbortController();
  const tid = setTimeout(() => ctrl.abort(), 7500);
  try {
    let curUrl = `https://gdz.ru${clean}`;
    let finalPath = clean;
    let upstream = null;
    for (let hop = 0; hop <= 3; hop++) {
      const headers = {
        'Accept': 'text/html,application/xhtml+xml',
        'Accept-Language': 'ru-RU,ru;q=0.9',
        'User-Agent': 'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36'
      };
      const ck = cookieHeader();
      if (ck) headers.Cookie = ck;

      upstream = await fetch(curUrl, {
        method: 'GET',
        redirect: 'manual',
        headers,
        signal: ctrl.signal
      });
      captureCookies(upstream.headers);
      if (upstream.status >= 300 && upstream.status < 400) {
        const loc = upstream.headers.get('location');
        if (!loc || hop === 3) return sendJson(res, 403, { ok: false, status: 403, error: 'Redirect blocked' });
        const next = new URL(loc, curUrl);
        if (next.protocol !== 'https:' || !ALLOWED_GDZ_HOSTS.has(next.hostname.toLowerCase())) {
          return sendJson(res, 403, { ok: false, status: 403, error: 'Blocked redirect host' });
        }
        curUrl = next.toString();
        if (GDZ_PATH_RE.test(next.pathname)) finalPath = next.pathname;
        continue;
      }
      break;
    }
    if (!upstream || !upstream.ok) {
      return sendJson(res, 200, { ok: false, status: upstream ? upstream.status : 0 });
    }
    const html = await readResponseTextCapped(upstream, 2 * 1024 * 1024);
    if (html) {
      if (gdzPageCache.size >= 64) {
        const firstKey = gdzPageCache.keys().next().value;
        if (firstKey) gdzPageCache.delete(firstKey);
      }
      gdzPageCache.set(cacheKey, { html, finalPath, ts: Date.now() });
    }
    return sendJson(res, 200, { ok: true, status: upstream.status, html, finalPath });
  } catch (err) {
    return sendJson(res, 200, { ok: false, status: 0, error: String(err.message || err) });
  } finally {
    clearTimeout(tid);
  }
}

function serveStatic(reqUrl, res) {
  let reqPath;
  try {
    reqPath = decodeURIComponent(reqUrl.pathname);
  } catch {
    res.writeHead(400);
    res.end('Bad Request');
    return;
  }
  if (reqPath === '/') reqPath = '/index.html';
  const resolved = path.resolve(STATIC_DIR, `.${reqPath}`);
  if (!resolved.startsWith(STATIC_DIR + path.sep)) {
    res.writeHead(403);
    res.end('Forbidden');
    return;
  }
  const baseName = path.basename(resolved);
  if (baseName === 'server.js') {
    res.writeHead(404);
    res.end('Not Found');
    return;
  }
  fs.readFile(resolved, (err, data) => {
    if (err) {
      res.writeHead(404);
      res.end('Not Found');
      return;
    }
    const ext = path.extname(resolved).toLowerCase();
    res.writeHead(200, {
      'Content-Type': MIME_TYPES[ext] || 'application/octet-stream',
      'Cache-Control': (ext === '.html' || baseName === 'sw.js') ? 'no-store' : 'public, max-age=300'
    });
    res.end(data);
  });
}

const server = http.createServer(async (req, res) => {
  applyCors(req, res);
  if (req.method === 'OPTIONS') {
    res.writeHead(204);
    res.end();
    return;
  }

  let reqUrl;
  try {
    reqUrl = new URL(req.url || '/', `http://${HOST}:${PORT}`);
  } catch {
    res.writeHead(400);
    res.end('Bad Request');
    return;
  }

  if (reqUrl.pathname === '/health' && req.method === 'GET') {
    return sendJson(res, 200, { ok: true, service: 'myschool-web', version: '9.3.0' });
  }
  if (reqUrl.pathname === '/auth/start' && req.method === 'GET') {
    return handleAuthStart(reqUrl, res);
  }
  if (reqUrl.pathname === '/auth/callback' && req.method === 'GET') {
    return handleAuthCallback(reqUrl, res);
  }
  if (reqUrl.pathname === '/api/proxy' && req.method === 'POST') {
    return handleApiProxy(req, res);
  }
  if (reqUrl.pathname === '/api/gdz-page' && req.method === 'GET') {
    return handleGdzPage(req, reqUrl, res);
  }
  if (req.method === 'GET' || req.method === 'HEAD') {
    return serveStatic(reqUrl, res);
  }
  res.writeHead(404);
  res.end('Not Found');
});

server.listen(PORT, HOST, () => {
  console.log(`MySchool Web server listening on http://${HOST}:${PORT}`);
});
