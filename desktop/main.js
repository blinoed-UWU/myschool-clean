const { app, BrowserWindow, ipcMain, session } = require('electron');
const path = require('path');
const fs = require('fs');
const crypto = require('crypto');

let mainWindow = null;

function createWindow() {
  const isSmoke = process.argv.includes('--smoke-test');
  mainWindow = new BrowserWindow({
    width: 1180,
    height: 780,
    minWidth: 880,
    minHeight: 620,
    show: !isSmoke,
    frame: false,
    backgroundColor: '#000000',
    icon: path.join(__dirname, 'assets', 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });

  if (isSmoke) {
    const errors = [];
    const timer = setTimeout(() => {
      console.error('SMOKE_TIMEOUT', errors);
      app.exit(1);
    }, 15000);
    mainWindow.webContents.on('console-message', (_, level, msg) => {
      if (level >= 3) errors.push(msg);
    });
    mainWindow.webContents.on('render-process-gone', () => {
      clearTimeout(timer);
      console.error('RENDER_PROCESS_GONE');
      app.exit(1);
    });
    mainWindow.webContents.once('did-finish-load', async () => {
      try {
        const result = await mainWindow.webContents.executeJavaScript(`
          (async () => {
            const wait = (ms) => new Promise((r) => setTimeout(r, ms));
            document.getElementById('login-demo').click();
            await wait(350);
            const mainActive = document.getElementById('view-main').classList.contains('active');
            const bubbles = document.querySelectorAll('#lessons-stage .bubble-node').length;
            document.querySelector('.nav-item[data-tab="homeworks"]').click();
            await wait(100);
            const hwCards = document.querySelectorAll('#homeworks-list .card-item').length;
            document.querySelector('.nav-item[data-tab="home"]').click();
            await wait(100);
            const kpiLessons = document.getElementById('kpi-lessons').textContent;
            document.querySelector('.nav-item[data-tab="marks"]').click();
            await wait(150);
            const solar = document.getElementById('solar-canvas').getBoundingClientRect();
            document.querySelector('.nav-item[data-tab="settings"]').click();
            await wait(100);
            const settingsCards = document.querySelectorAll('#settings-container .settings-card').length;
            return { mainActive, bubbles, hwCards, kpiLessons, solarW: solar.width, solarH: solar.height, settingsCards };
          })();
        `);
        clearTimeout(timer);
        if (!result.mainActive || result.bubbles < 5 || result.hwCards < 1 || result.solarW < 50 || result.settingsCards < 2 || errors.length > 0) {
          console.error('SMOKE_ASSERT_FAIL', JSON.stringify(result), errors);
          app.exit(1);
          return;
        }
        console.log('ELECTRON_SMOKE_PASS', JSON.stringify(result));
        app.exit(0);
      } catch (e) {
        clearTimeout(timer);
        console.error('SMOKE_ERR', e);
        app.exit(1);
      }
    });
  }

  mainWindow.loadFile(path.join(__dirname, 'src', 'index.html'));
  mainWindow.on('closed', () => {
    mainWindow = null;
  });
}

app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});

ipcMain.on('window:minimize', () => {
  if (mainWindow) mainWindow.minimize();
});

ipcMain.on('window:maximize', () => {
  if (!mainWindow) return;
  if (mainWindow.isMaximized()) mainWindow.unmaximize();
  else mainWindow.maximize();
});

ipcMain.on('window:close', () => {
  if (mainWindow) mainWindow.close();
});

function storePath(name) {
  const safe = String(name || 'store').replace(/[^a-zA-Z0-9_-]/g, '');
  return path.join(app.getPath('userData'), `${safe}.json`);
}

ipcMain.handle('storage:read', async (_, name) => {
  try {
    const file = storePath(name);
    if (!fs.existsSync(file)) return null;
    return JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch {
    return null;
  }
});

ipcMain.handle('storage:write', async (_, name, data) => {
  try {
    const file = storePath(name);
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, JSON.stringify(data, null, 2), 'utf8');
    return true;
  } catch {
    return false;
  }
});

ipcMain.handle('net:set-proxy', async (_, cfg) => {
  try {
    if (!cfg || cfg.routeMode !== 'CUSTOM_PROXY' || !cfg.proxyHost) {
      await session.defaultSession.setProxy({ mode: 'direct' });
      return { ok: true, mode: 'direct' };
    }
    const scheme = cfg.proxyIsSocks ? 'socks5' : 'http';
    const port = Number(cfg.proxyPort) || 8080;
    const proxyRules = `${scheme}://${cfg.proxyHost.trim()}:${port}`;
    await session.defaultSession.setProxy({ proxyRules });
    return { ok: true, mode: proxyRules };
  } catch (err) {
    return { ok: false, error: String(err) };
  }
});

ipcMain.handle('api:request', async (_, { url, method = 'GET', headers = {}, body = null }) => {
  try {
    const res = await fetch(url, {
      method,
      headers,
      body: body ? (typeof body === 'string' ? body : JSON.stringify(body)) : undefined
    });
    const text = await res.text();
    let json = null;
    try { json = JSON.parse(text); } catch {}
    return { ok: res.ok, status: res.status, text, json };
  } catch (err) {
    return { ok: false, status: 0, error: String(err) };
  }
});

ipcMain.handle('auth:open-oauth', async (_, diary) => {
  return new Promise((resolve) => {
    const isMosreg = diary === 'mosreg';
    const state = crypto.randomBytes(16).toString('hex');
    const authUrl = isMosreg
      ? `https://authedu.mosreg.ru/v3/auth/esia/login?redirect_url=${encodeURIComponent('dnevnik-mes://authRegionRedirect')}&state=${state}`
      : `https://login.mos.ru/sps/oauth/ae?response_type=code&client_id=dnevnik.mos.ru&scope=${encodeURIComponent('birthday contacts openid profile snils')}&redirect_uri=${encodeURIComponent('dnevnik-mes://oauth2redirect')}&state=${state}`;

    const authWin = new BrowserWindow({
      width: 520,
      height: 740,
      parent: mainWindow || undefined,
      modal: true,
      backgroundColor: '#000000',
      title: isMosreg ? 'Вход в Мою школу МО' : 'Вход в МЭШ',
      webPreferences: {
        nodeIntegration: false,
        contextIsolation: true
      }
    });

    let settled = false;
    const finish = (payload) => {
      if (settled) return;
      settled = true;
      if (!authWin.isDestroyed()) authWin.close();
      resolve(payload);
    };

    const inspectUrl = (targetUrl) => {
      if (!targetUrl) return false;
      if (targetUrl.startsWith('dnevnik-mes://') || targetUrl.includes('code=') || targetUrl.includes('token=')) {
        try {
          const parsed = new URL(targetUrl.replace('dnevnik-mes://', 'https://local.redirect/'));
          const code = parsed.searchParams.get('code');
          const token = parsed.searchParams.get('token') || parsed.searchParams.get('access_token');
          if (code || token) {
            finish({ ok: true, code, token, diary });
            return true;
          }
        } catch {}
      }
      return false;
    };

    authWin.webContents.on('will-redirect', (event, url) => {
      if (inspectUrl(url)) event.preventDefault();
    });
    authWin.webContents.on('will-navigate', (event, url) => {
      if (inspectUrl(url)) event.preventDefault();
    });
    authWin.on('closed', () => {
      if (!settled) resolve({ ok: false, cancelled: true });
    });
    authWin.loadURL(authUrl);
  });
});
