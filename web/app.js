(function () {
  'use strict';

  const API = window.MySchoolWebAPI;

  const STORAGE = {
    auth: 'msw_auth_v1',
    cache: 'msw_cache_v1',
    prefs: 'msw_prefs_v1',
    notes: 'msw_notes_v1',
    aliases: 'msw_aliases_v1',
    gdzBooks: 'msw_gdz_books_v1'
  };

  const TAB_ORDER = ['diary', 'homeworks', 'marks', 'finals', 'visits', 'ranking'];
  const BELL_RING_CIRC = 2 * Math.PI * 23; // 144.51
  const FOCUS_RING_CIRC = 2 * Math.PI * 58; // 364.42

  const BELL_PRESETS = {
    standard: [
      { n: 1, s: '08:30', e: '09:15' }, { n: 2, s: '09:25', e: '10:10' },
      { n: 3, s: '10:30', e: '11:15' }, { n: 4, s: '11:35', e: '12:20' },
      { n: 5, s: '12:30', e: '13:15' }, { n: 6, s: '13:25', e: '14:10' },
      { n: 7, s: '14:20', e: '15:05' }
    ],
    early: [
      { n: 1, s: '08:00', e: '08:45' }, { n: 2, s: '08:55', e: '09:40' },
      { n: 3, s: '10:00', e: '10:45' }, { n: 4, s: '11:05', e: '11:50' },
      { n: 5, s: '12:00', e: '12:45' }, { n: 6, s: '12:55', e: '13:40' }
    ],
    short: [
      { n: 1, s: '08:30', e: '09:05' }, { n: 2, s: '09:15', e: '09:50' },
      { n: 3, s: '10:05', e: '10:40' }, { n: 4, s: '10:55', e: '11:30' },
      { n: 5, s: '11:40', e: '12:15' }, { n: 6, s: '12:25', e: '13:00' }
    ],
    second: [
      { n: 1, s: '13:30', e: '14:15' }, { n: 2, s: '14:25', e: '15:10' },
      { n: 3, s: '15:30', e: '16:15' }, { n: 4, s: '16:25', e: '17:10' },
      { n: 5, s: '17:20', e: '18:05' }, { n: 6, s: '18:15', e: '19:00' }
    ]
  };

  const DEFAULT_PREFS = {
    light: 'soft',
    motion: 'silk',
    gpaTarget: 4.65,
    bellPreset: 'standard',
    showGdz: true,
    gdzGrade: 0
  };

  const DAY_NAMES = ['Воскресенье', 'Понедельник', 'Вторник', 'Среда', 'Четверг', 'Пятница', 'Суббота'];
  const DAY_SHORT = ['Вс', 'Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб'];
  const MONTHS_GEN = ['января', 'февраля', 'марта', 'апреля', 'мая', 'июня', 'июля', 'августа', 'сентября', 'октября', 'ноября', 'декабря'];
  const CHECK_SVG = '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path class="check-path" d="m5 12 5 5L20 7"/></svg>';
  const CHEVRON_SVG = '<svg class="chevron-icon" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg>';

  function loadJson(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function saveJson(key, val) {
    try { localStorage.setItem(key, JSON.stringify(val)); } catch {}
  }

  function esc(str) {
    return String(str == null ? '' : str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function safeUrl(url) {
    try {
      const u = new URL(url);
      return (u.protocol === 'https:' && (u.hostname === 'gdz.ru' || u.hostname === 'www.gdz.ru')) ? u.toString() : 'https://gdz.ru/';
    } catch {
      return 'https://gdz.ru/';
    }
  }

  function parseMin(hhmm) {
    const m = String(hhmm || '').match(/(\d{1,2}):(\d{2})/);
    return m ? Number(m[1]) * 60 + Number(m[2]) : null;
  }

  function timeHm(iso) {
    const m = String(iso || '').match(/T(\d{2}:\d{2})/);
    return m ? m[1] : String(iso || '').slice(0, 5);
  }

  function gradeClass(val) {
    const n = Number(val);
    if (n >= 4.5) return 'g5';
    if (n >= 3.5) return 'g4';
    if (n >= 2.5) return 'g3';
    if (n > 0) return 'g2';
    return '';
  }

  function initials(name, place) {
    const clean = String(name || '').trim();
    if (!clean || (clean.length > 26 && clean.includes('-'))) return `#${place}`;
    const parts = clean.split(/\s+/).filter(Boolean);
    if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
    return clean.slice(0, 2).toUpperCase();
  }

  function formatHumanDate(iso) {
    const [y, m, d] = String(iso || '').slice(0, 10).split('-').map(Number);
    if (!y || !m || !d) return String(iso || '');
    return `${d} ${MONTHS_GEN[m - 1] || ''}`;
  }

  function formatDaysAway(iso) {
    const [y, m, d] = String(iso || '').slice(0, 10).split('-').map(Number);
    if (!y || !m || !d) return '';
    const now = new Date();
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const target = new Date(y, m - 1, d);
    const diff = Math.round((target - today) / 86400000);
    if (diff === 0) return 'Сегодня';
    if (diff === 1) return 'Завтра';
    if (diff > 1) return `Через ${diff} дн.`;
    return formatHumanDate(iso);
  }

  function formatDuration(mins) {
    if (!Number.isFinite(mins) || mins <= 0) return '';
    const h = Math.floor(mins / 60);
    const m = mins % 60;
    if (!h) return `${m} мин`;
    if (!m) return `${h} ч`;
    return `${h} ч ${m} мин`;
  }

  function isReducedMotion() {
    return prefs.motion === 'minimal' || window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  }

  /* Smooth monotone cubic bezier SVG path builder */
  function buildSmoothPath(pts) {
    if (!pts.length) return '';
    if (pts.length === 1) return `M ${pts[0].x.toFixed(1)} ${pts[0].y.toFixed(1)}`;
    if (pts.length === 2) return `M ${pts[0].x.toFixed(1)} ${pts[0].y.toFixed(1)} L ${pts[1].x.toFixed(1)} ${pts[1].y.toFixed(1)}`;

    const n = pts.length;
    const dx = [];
    const dy = [];
    const slopes = [];
    for (let i = 0; i < n - 1; i++) {
      dx[i] = pts[i + 1].x - pts[i].x;
      dy[i] = pts[i + 1].y - pts[i].y;
      slopes[i] = dx[i] !== 0 ? dy[i] / dx[i] : 0;
    }

    const tangents = new Array(n);
    tangents[0] = slopes[0];
    tangents[n - 1] = slopes[n - 2];
    for (let i = 1; i < n - 1; i++) {
      if (slopes[i - 1] * slopes[i] <= 0) {
        tangents[i] = 0;
      } else {
        tangents[i] = (slopes[i - 1] + slopes[i]) / 2;
      }
    }

    // Fritsch-Carlson monotonicity clamp
    for (let i = 0; i < n - 1; i++) {
      if (slopes[i] === 0) {
        tangents[i] = 0;
        tangents[i + 1] = 0;
      } else {
        const a = tangents[i] / slopes[i];
        const b = tangents[i + 1] / slopes[i];
        const h = Math.hypot(a, b);
        if (h > 3) {
          const s = 3 / h;
          tangents[i] = s * a * slopes[i];
          tangents[i + 1] = s * b * slopes[i];
        }
      }
    }

    let d = `M ${pts[0].x.toFixed(1)} ${pts[0].y.toFixed(1)}`;
    for (let i = 0; i < n - 1; i++) {
      const seg = dx[i] / 3;
      const cx1 = pts[i].x + seg;
      const cy1 = pts[i].y + tangents[i] * seg;
      const cx2 = pts[i + 1].x - seg;
      const cy2 = pts[i + 1].y - tangents[i + 1] * seg;
      d += ` C ${cx1.toFixed(1)} ${cy1.toFixed(1)}, ${cx2.toFixed(1)} ${cy2.toFixed(1)}, ${pts[i + 1].x.toFixed(1)} ${pts[i + 1].y.toFixed(1)}`;
    }
    return d;
  }

  /* =========================
     STATE
     ========================= */
  let prefs = Object.assign({}, DEFAULT_PREFS, loadJson(STORAGE.prefs, {}));
  let notes = loadJson(STORAGE.notes, {});
  let aliases = loadJson(STORAGE.aliases, {});
  let gdzBooks = loadJson(STORAGE.gdzBooks, {});
  let auth = loadJson(STORAGE.auth, null);
  let data = loadJson(STORAGE.cache, null) || API.buildDemoData();

  let activeTab = 'diary';
  let diaryMode = 'week';
  let weekAnchor = API.getMonday(new Date());
  let selectedDayKey = API.isoDay(new Date());
  let openLessonId = null;

  let hwFilter = 'all';
  let hwSearch = '';
  let hwSelectedDay = null;
  let hwUserPicked = false;

  let finalsFilter = 'all';
  let marksSort = 'alpha';
  let marksPeriodChoice = 'current';
  const simMarks = new Map();
  const simWeights = new Map();
  let expandedSubjId = null;
  let authDiaryChoice = 'mosreg';
  let aliasTargetId = null;
  let gdzPickerCtx = null;
  let lastSyncAt = null;
  let isSyncing = false;
  const fetchedWeeks = new Set();

  let focusMinutes = 25;
  let focusLeft = 25 * 60;
  let focusRunning = false;
  let focusTimer = null;

  let cmdItems = [];
  let cmdSelectedIdx = 0;
  let lastTriggerEl = null;
  const overlayTimers = new WeakMap();

  /* =========================
     OVERLAY ENTER/EXIT HELPERS
     ========================= */
  function openOverlay(el, backdropEl, focusEl) {
    if (!el) return;
    if (document.activeElement && document.activeElement !== document.body) {
      lastTriggerEl = document.activeElement;
    }
    const prevTimer = overlayTimers.get(el);
    if (prevTimer) { clearTimeout(prevTimer); overlayTimers.delete(el); }
    if (backdropEl) {
      const bt = overlayTimers.get(backdropEl);
      if (bt) { clearTimeout(bt); overlayTimers.delete(backdropEl); }
      backdropEl.classList.remove('hidden');
      backdropEl.setAttribute('aria-hidden', 'false');
    }
    el.classList.remove('hidden');
    el.setAttribute('aria-hidden', 'false');
    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        if (backdropEl) backdropEl.classList.add('is-open');
        el.classList.add('is-open');
        if (focusEl) focusEl.focus({ preventScroll: true });
      });
    });
  }

  function closeOverlay(el, backdropEl, restoreFocus = true) {
    if (!el || el.classList.contains('hidden')) return;
    const prevTimer = overlayTimers.get(el);
    if (prevTimer) clearTimeout(prevTimer);
    if (backdropEl) {
      const bt = overlayTimers.get(backdropEl);
      if (bt) clearTimeout(bt);
      backdropEl.classList.remove('is-open');
      backdropEl.setAttribute('aria-hidden', 'true');
    }
    el.classList.remove('is-open');
    el.setAttribute('aria-hidden', 'true');

    const delay = isReducedMotion() ? 20 : 340;
    const tid = setTimeout(() => {
      if (!el.classList.contains('is-open')) {
        el.classList.add('hidden');
        if (backdropEl && !backdropEl.classList.contains('is-open')) {
          backdropEl.classList.add('hidden');
        }
      }
      overlayTimers.delete(el);
    }, delay);
    overlayTimers.set(el, tid);

    if (restoreFocus && lastTriggerEl && typeof lastTriggerEl.focus === 'function') {
      const toFocus = lastTriggerEl;
      lastTriggerEl = null;
      setTimeout(() => {
        if (document.contains(toFocus)) toFocus.focus({ preventScroll: true });
      }, 30);
    }
  }

  /* =========================
     TOASTS
     ========================= */
  function toast(message, isError = false) {
    const root = document.getElementById('toast-root');
    if (!root) return;
    const el = document.createElement('div');
    el.className = `toast-item${isError ? ' is-error' : ''}`;
    el.textContent = message;
    root.appendChild(el);
    requestAnimationFrame(() => el.classList.add('visible'));
    setTimeout(() => {
      el.classList.remove('visible');
      setTimeout(() => el.remove(), 340);
    }, 3200);
  }

  /* =========================
     PREFS, LIGHT & MOTION
     ========================= */
  function applyPrefs() {
    document.body.classList.remove('light-soft', 'light-calm', 'light-off', 'motion-silk', 'motion-crisp', 'motion-minimal');
    document.body.classList.add(`light-${prefs.light || 'soft'}`);
    document.body.classList.add(`motion-${prefs.motion || 'silk'}`);

    document.querySelectorAll('#pref-light .seg-btn').forEach((b) => b.classList.toggle('active', b.dataset.val === prefs.light));
    document.querySelectorAll('#pref-motion .seg-btn').forEach((b) => b.classList.toggle('active', b.dataset.val === prefs.motion));
    document.querySelectorAll('#pref-gpa-presets .chip-btn').forEach((b) => b.classList.toggle('active', Math.abs(Number(b.dataset.th) - prefs.gpaTarget) < 0.005));
    document.querySelectorAll('#pref-bells .chip-btn').forEach((b) => b.classList.toggle('active', b.dataset.bell === prefs.bellPreset));

    const gv = document.getElementById('pref-gpa-val');
    if (gv) gv.textContent = Number(prefs.gpaTarget).toFixed(2);
    const gs = document.getElementById('pref-gpa-slider');
    if (gs) gs.value = String(prefs.gpaTarget);
    const gdz = document.getElementById('pref-gdz');
    if (gdz) gdz.checked = Boolean(prefs.showGdz);
    const gg = document.getElementById('pref-gdz-grade');
    if (gg) gg.value = String(prefs.gdzGrade || 0);
  }

  function savePrefs() {
    saveJson(STORAGE.prefs, prefs);
    applyPrefs();
  }

  /* Smooth spring-lerped ambient cursor light */
  function initCursorLight() {
    const orb = document.getElementById('cursor-light');
    if (!orb) return;
    const fine = window.matchMedia('(hover: hover) and (pointer: fine)');
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)');
    if (!fine.matches || reduce.matches) return;

    let tx = window.innerWidth * 0.5;
    let ty = window.innerHeight * 0.3;
    let cx = tx;
    let cy = ty;
    let rafId = null;

    const step = () => {
      if (prefs.light === 'off' || prefs.motion === 'minimal' || document.hidden) {
        rafId = null;
        return;
      }
      cx += (tx - cx) * 0.075;
      cy += (ty - cy) * 0.075;
      orb.style.transform = `translate3d(${(cx - 310).toFixed(1)}px, ${(cy - 310).toFixed(1)}px, 0)`;
      if (Math.hypot(tx - cx, ty - cy) > 0.6) {
        rafId = requestAnimationFrame(step);
      } else {
        rafId = null;
      }
    };

    window.addEventListener('pointermove', (e) => {
      if (e.pointerType !== 'mouse') return;
      document.body.classList.add('cursor-active');
      tx = e.clientX;
      ty = e.clientY;
      if (!rafId) rafId = requestAnimationFrame(step);
    }, { passive: true });

    window.addEventListener('pointerleave', () => {
      document.body.classList.remove('cursor-active');
    });
  }

  /* Delegated per-card optical sheen (rAF-throttled, fine pointers only) */
  function initCardSheen() {
    const fine = window.matchMedia('(hover: hover) and (pointer: fine)');
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)');
    if (!fine.matches || reduce.matches) return;

    let pending = false;
    let lastEvent = null;

    document.addEventListener('pointermove', (e) => {
      if (e.pointerType !== 'mouse' || prefs.light === 'off') return;
      lastEvent = e;
      if (pending) return;
      pending = true;
      requestAnimationFrame(() => {
        pending = false;
        const ev = lastEvent;
        if (!ev) return;
        const card = ev.target && ev.target.closest ? ev.target.closest('.card') : null;
        if (!card) return;
        const rect = card.getBoundingClientRect();
        card.style.setProperty('--mx', `${(ev.clientX - rect.left).toFixed(1)}px`);
        card.style.setProperty('--my', `${(ev.clientY - rect.top).toFixed(1)}px`);
      });
    }, { passive: true });
  }

  /* Gliding top nav pill */
  function updateNavPill() {
    const nav = document.querySelector('.main-nav');
    const pill = document.getElementById('nav-pill-bg');
    const activeBtn = nav && nav.querySelector('.nav-link.active');
    if (!nav || !pill || !activeBtn) return;
    const navRect = nav.getBoundingClientRect();
    const btnRect = activeBtn.getBoundingClientRect();
    const left = btnRect.left - navRect.left + nav.scrollLeft;
    pill.style.width = `${btnRect.width}px`;
    pill.style.transform = `translate3d(${left}px, 0, 0)`;
    pill.style.opacity = '1';
  }

  /* Smooth number tween for KPI counters */
  function animateNumber(el, target, decimals = 0, suffix = '') {
    if (!el || !Number.isFinite(target)) return;
    if (isReducedMotion()) {
      el.textContent = target.toFixed(decimals) + suffix;
      return;
    }
    const startVal = Number(el.dataset.numVal);
    const from = Number.isFinite(startVal) ? startVal : target * 0.88;
    el.dataset.numVal = String(target);
    const start = performance.now();
    const dur = 480;
    const ease = (t) => 1 - Math.pow(1 - t, 3);
    const tick = (now) => {
      const p = Math.min(1, (now - start) / dur);
      const cur = from + (target - from) * ease(p);
      el.textContent = cur.toFixed(decimals) + suffix;
      if (p < 1) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }

  /* =========================
     DIRECTIONAL NAVIGATION
     ========================= */
  function switchTab(tab) {
    if (!TAB_ORDER.includes(tab)) return;
    const prevIdx = TAB_ORDER.indexOf(activeTab);
    const nextIdx = TAB_ORDER.indexOf(tab);
    const dirClass = tab === activeTab ? '' : (nextIdx > prevIdx ? 'enter-right' : 'enter-left');
    activeTab = tab;

    document.querySelectorAll('.nav-link').forEach((b) => {
      const isActive = b.dataset.tab === tab;
      b.classList.toggle('active', isActive);
      if (isActive) b.setAttribute('aria-current', 'page');
      else b.removeAttribute('aria-current');
    });

    document.querySelectorAll('.view').forEach((v) => {
      const isTarget = v.id === `view-${tab}`;
      v.classList.remove('enter-right', 'enter-left');
      v.classList.toggle('active', isTarget);
      if (isTarget && dirClass) {
        void v.offsetWidth;
        v.classList.add(dirClass);
      }
    });

    updateNavPill();
    if (tab === 'diary') renderDiary({ animate: true });
    if (tab === 'homeworks') {
      hwUserPicked = false;
      renderHomeworks({ animate: true });
    }
    if (tab === 'marks') renderMarks({ animate: true });
    if (tab === 'finals') renderFinals();
    if (tab === 'visits') renderVisits({ animate: true });
    if (tab === 'ranking') renderRanking({ animate: true });
  }

  /* =========================
     HEADER, ACCOUNT & SYNC
     ========================= */
  function updateAccountUi() {
    const label = document.getElementById('account-label');
    const av = document.getElementById('account-avatar');
    const pill = document.getElementById('btn-account');
    const banner = document.getElementById('mode-banner');
    const logoutBtn = document.getElementById('btn-auth-logout');
    const isLive = Boolean(auth && auth.token && !auth.demo);
    const name = (data.profile && data.profile.name) || (isLive ? 'Ученик' : 'Войти');
    const cls = (data.profile && data.profile.className) ? ` · ${data.profile.className}` : '';
    label.textContent = isLive ? `${name}${cls}` : 'Войти';
    av.textContent = isLive ? initials(name, 1) : 'Д';
    pill.classList.toggle('is-live', isLive);
    banner.classList.toggle('hidden', isLive);
    logoutBtn.classList.toggle('hidden', !isLive);
  }

  function onTokenRefreshed(newToken) {
    auth = Object.assign({}, auth, { token: newToken });
    saveJson(STORAGE.auth, auth);
  }

  function updateSyncFreshness() {
    const note = document.getElementById('settings-sync-note');
    const syncBtn = document.getElementById('btn-sync');
    if (lastSyncAt instanceof Date && !Number.isNaN(lastSyncAt.getTime())) {
      const hhmm = `${String(lastSyncAt.getHours()).padStart(2, '0')}:${String(lastSyncAt.getMinutes()).padStart(2, '0')}`;
      if (note) note.textContent = `MySchool Web 9.3.0 · обновлено ${hhmm}`;
      if (syncBtn) syncBtn.title = `Обновить данные (R) · обновлено ${hhmm}`;
    } else {
      if (note) note.textContent = 'MySchool Web 9.3.0 · прямое HTTPS-соединение';
      if (syncBtn) syncBtn.title = 'Обновить данные (R)';
    }
  }

  function updateRailHwCount() {
    const el = document.getElementById('rail-hw-count');
    if (!el) return;
    const activeHw = (data.homeworks || []).filter((h) => !h.isDone).length;
    el.textContent = activeHw ? `${activeHw} акт. ДЗ` : 'Все ДЗ готовы';
  }

  async function syncData(silent = false) {
    if (!auth || !auth.token || auth.demo) {
      if (!silent) toast('Войдите в аккаунт для обновления данных');
      return;
    }
    if (isSyncing) return;
    isSyncing = true;
    document.getElementById('btn-sync').classList.add('is-syncing');
    try {
      const next = await API.fetchLiveData(auth, data, onTokenRefreshed);
      data = next;
      lastSyncAt = new Date();
      saveJson(STORAGE.cache, data);
      updateSyncFreshness();
      updateAccountUi();
      renderAll();
      if (!silent) toast('Дневник обновлён');
    } catch (err) {
      toast(err.message || 'Не удалось обновить данные', true);
    } finally {
      isSyncing = false;
      document.getElementById('btn-sync').classList.remove('is-syncing');
    }
  }

  /* =========================
     OAUTH & AUTH
     ========================= */
  function currentReturnUrl() {
    const base = window.location.href.split('#')[0].split('?')[0];
    return base.endsWith('/') ? base : `${base}/`;
  }

  function updateAuthModalUi() {
    const bridge = API.getBridgeUrl();
    const badge = document.getElementById('auth-bridge-badge');
    const note = document.getElementById('auth-bridge-note');
    const pwBtn = document.getElementById('btn-oauth-password');
    if (badge) {
      if (bridge !== null) {
        badge.textContent = 'Прямой вход готов';
        badge.className = 'status-tag ready';
        if (note) note.textContent = 'Работает локальный помощник 127.0.0.1:4173';
      } else {
        badge.textContent = 'Автономный режим';
        badge.className = 'status-tag';
        if (note) note.textContent = 'Без локального помощника';
      }
    }
    if (pwBtn) {
      pwBtn.classList.toggle('hidden', authDiaryChoice === 'mes');
    }
  }

  function startOAuth(mode) {
    const bridge = API.getBridgeUrl();
    const returnTo = currentReturnUrl();
    if (bridge !== null) {
      const startUrl = `${bridge}/auth/start?diary=${encodeURIComponent(authDiaryChoice)}&mode=${encodeURIComponent(mode)}&return_to=${encodeURIComponent(returnTo)}`;
      window.location.href = startUrl;
      return;
    }
    if (authDiaryChoice === 'mosreg') {
      const st = (typeof crypto !== 'undefined' && crypto.randomUUID) ? crypto.randomUUID() : String(Date.now());
      const ep = mode === 'password'
        ? 'https://authedu.mosreg.ru/v3/auth/kauth/login'
        : 'https://authedu.mosreg.ru/v3/auth/esia/login';
      window.location.href = `${ep}?redirect_url=${encodeURIComponent(returnTo)}&state=${encodeURIComponent(st)}`;
      return;
    }
    const details = document.querySelector('.auth-details');
    if (details) details.open = true;
    const errEl = document.getElementById('auth-error');
    if (errEl) {
      errEl.textContent = 'Для входа в МЭШ без локального помощника вставьте JWT-токен вручную.';
      errEl.classList.remove('hidden');
    }
  }

  function intakeAuthFromUrl() {
    const h = window.location.hash || '';
    if (h.startsWith('#auth=')) {
      try {
        const b64 = h.slice(6).replace(/-/g, '+').replace(/_/g, '/');
        const padded = b64 + '='.repeat((4 - (b64.length % 4)) % 4);
        const parsed = JSON.parse(atob(padded));
        const cleanToken = API.sanitizeToken(parsed && parsed.token);
        if (cleanToken && cleanToken.split('.').length >= 3) {
          const diary = parsed.diary === 'mes' ? 'mes' : API.detectDiaryFromToken(cleanToken, 'mosreg');
          auth = { diary, token: cleanToken, demo: false };
          saveJson(STORAGE.auth, auth);
          history.replaceState(null, '', window.location.pathname + window.location.search);
          toast('Вход выполнен, загружаю дневник…');
          return true;
        }
      } catch {}
      history.replaceState(null, '', window.location.pathname + window.location.search);
      return false;
    }
    if (h.startsWith('#auth_error=')) {
      const msg = decodeURIComponent(h.slice(12));
      history.replaceState(null, '', window.location.pathname + window.location.search);
      toast(msg || 'Ошибка входа', true);
      openAuthModal();
      const errEl = document.getElementById('auth-error');
      if (errEl) { errEl.textContent = msg; errEl.classList.remove('hidden'); }
      return false;
    }
    const sp = new URLSearchParams(window.location.search);
    const code = sp.get('code');
    const st = sp.get('state');
    if (code && st) {
      const exchangeUrl = `https://authedu.mosreg.ru/v3/auth/token?code=${encodeURIComponent(code)}&state=${encodeURIComponent(st)}`;
      history.replaceState(null, '', window.location.pathname);
      openAuthModal();
      const codeBox = document.getElementById('oauth-code-box');
      const exLink = document.getElementById('oauth-exchange-link');
      const details = document.querySelector('.auth-details');
      if (codeBox && exLink) {
        exLink.href = exchangeUrl;
        codeBox.classList.remove('hidden');
      }
      if (details) details.open = true;
    }
    return false;
  }

  function openAuthModal() {
    document.getElementById('auth-error').classList.add('hidden');
    document.getElementById('auth-token-input').value = '';
    updateAuthModalUi();
    openOverlay(document.getElementById('auth-modal'), null, document.getElementById('auth-close'));
  }

  function closeAuthModal() {
    closeOverlay(document.getElementById('auth-modal'), null);
  }

  /* =========================
     COMPUTATIONS
     ========================= */
  function computeOverallGpa() {
    const list = (data.subjectMarks || []).filter((s) => Number(s.avg) > 0);
    if (!list.length) return 0;
    return list.reduce((acc, s) => acc + Number(s.avg), 0) / list.length;
  }

  function computeBellState() {
    const now = new Date();
    const nowMin = now.getHours() * 60 + now.getMinutes();
    const todayKey = API.isoDay(now);
    const todayLessons = (data.lessons || [])
      .filter((l) => !l.cancelled && String(l.start || '').slice(0, 10) === todayKey)
      .sort((a, b) => String(a.start).localeCompare(String(b.start)));

    const slots = todayLessons.length
      ? todayLessons.map((l, i) => ({
          label: l.subjectName,
          room: l.room,
          s: parseMin(timeHm(l.start)),
          e: parseMin(timeHm(l.finish)),
          n: i + 1
        })).filter((x) => x.s != null && x.e != null && x.e > x.s)
      : (BELL_PRESETS[prefs.bellPreset] || BELL_PRESETS.standard).map((b) => ({
          label: `Урок ${b.n}`,
          room: '',
          s: parseMin(b.s),
          e: parseMin(b.e),
          n: b.n
        }));

    for (let i = 0; i < slots.length; i++) {
      const cur = slots[i];
      if (nowMin >= cur.s && nowMin < cur.e) {
        const pct = ((nowMin - cur.s) / (cur.e - cur.s)) * 100;
        const left = cur.e - nowMin;
        return {
          headline: cur.label,
          detail: `Идёт сейчас · осталось ${left} мин${cur.room ? ` · каб. ${cur.room}` : ''}`,
          pct
        };
      }
      const next = slots[i + 1];
      if (next && nowMin >= cur.e && nowMin < next.s) {
        const pct = ((nowMin - cur.e) / (next.s - cur.e)) * 100;
        return {
          headline: 'Перемена',
          detail: `Через ${next.s - nowMin} мин — ${next.label}${next.room ? ` (каб. ${next.room})` : ''}`,
          pct
        };
      }
    }
    if (slots.length && nowMin < slots[0].s) {
      return {
        headline: 'До начала уроков',
        detail: `Первый урок в ${String(Math.floor(slots[0].s / 60)).padStart(2, '0')}:${String(slots[0].s % 60).padStart(2, '0')} — ${slots[0].label}`,
        pct: 0
      };
    }
    return {
      headline: 'Уроки завершены',
      detail: 'Хорошего вечера — задания уже на завтра',
      pct: 100
    };
  }

  function updateBellWidget() {
    const now = new Date();
    const clk = document.getElementById('bell-clock-now');
    if (clk) clk.textContent = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
    const st = computeBellState();
    const clamped = Math.max(0, Math.min(100, st.pct));
    const hl = document.getElementById('bell-headline');
    const dt = document.getElementById('bell-detail');
    const pr = document.getElementById('bell-progress');
    const ring = document.getElementById('bell-ring-progress');
    const pctEl = document.getElementById('bell-ring-pct');
    if (hl) hl.textContent = st.headline;
    if (dt) dt.textContent = st.detail;
    if (pr) pr.style.width = `${clamped.toFixed(1)}%`;
    if (ring) {
      ring.style.strokeDasharray = BELL_RING_CIRC.toFixed(2);
      ring.style.strokeDashoffset = (BELL_RING_CIRC * (1 - clamped / 100)).toFixed(2);
    }
    if (pctEl) pctEl.textContent = `${Math.round(clamped)}%`;
  }

  function computeSmartHwDay(dayKeys) {
    if (!dayKeys.length) return 'all';
    const now = new Date();
    const todayIso = API.isoDay(now);
    const tomorrowIso = API.isoDay(API.shiftDays(now, 1));
    const nowMin = now.getHours() * 60 + now.getMinutes();
    const todayLessons = (data.lessons || []).filter((l) => !l.cancelled && String(l.start || '').slice(0, 10) === todayIso);
    let lastEnd = 0;
    todayLessons.forEach((l) => {
      const m = parseMin(timeHm(l.finish));
      if (m != null && m > lastEnd) lastEnd = m;
    });
    const finished = todayLessons.length > 0 ? nowMin >= lastEnd : now.getHours() >= 16;
    const preferred = finished ? tomorrowIso : todayIso;
    if (dayKeys.includes(preferred)) return preferred;
    return dayKeys.find((k) => k >= preferred) || dayKeys[dayKeys.length - 1];
  }

  function gdzBookKey(match) {
    return `${match.grade}:${match.slug}`;
  }

  function buildGdzHtml(subjectName, hwText) {
    if (!prefs.showGdz || !hwText) return '';
    const g = API.resolveHomeworkGdz(subjectName, hwText, data.profile, prefs.gdzGrade);
    if (!g) return '';
    const payload = esc(JSON.stringify({ subjectName, hwText }));
    const links = g.tasks.length
      ? g.tasks.map((t) => `<a class="gdz-link" href="${esc(safeUrl(g.catalogUrl))}" target="_blank" rel="noopener noreferrer" data-gdz-kind="${esc(t.kind)}" data-gdz-num="${esc(t.number)}" data-gdz-part="${esc(t.partHint || '')}" data-gdz-subj="${esc(subjectName)}" data-gdz-hw="${esc(hwText)}">ГДЗ ${esc(t.label)}</a>`).join('')
      : `<a class="gdz-link" href="${esc(safeUrl(g.catalogUrl))}" target="_blank" rel="noopener noreferrer">GDZ.ru · ${esc(g.canonical)}</a>`;
    const pickBtn = (API.getBridgeUrl() !== null && g.grade)
      ? `<button class="gdz-book-pick" type="button" data-gdz-pick-subj="${esc(subjectName)}" data-gdz-pick-hw="${esc(hwText)}" title="Выбрать учебник GDZ.ru">Учебник</button>`
      : '';
    return `<div class="gdz-row" data-gdz-ctx="${payload}">${links}${pickBtn}</div>`;
  }

  async function openGdzPicker(subjectName, hwText) {
    const match = API.resolveHomeworkGdz(subjectName, hwText, data.profile, prefs.gdzGrade);
    if (!match || !match.grade) {
      toast('Не удалось определить класс или предмет для GDZ.ru', true);
      return;
    }
    gdzPickerCtx = match;
    const sub = document.getElementById('gdz-modal-sub');
    const list = document.getElementById('gdz-book-list');
    if (sub) sub.textContent = `${match.canonical} · ${match.grade} класс`;
    if (list) list.innerHTML = '<div class="subtle-text" style="padding:14px 4px;text-align:center;">Загрузка списка учебников…</div>';
    openOverlay(document.getElementById('gdz-modal'), null, document.getElementById('gdz-close'));

    const books = await API.fetchGdzBooks(match);
    if (!list || gdzPickerCtx !== match) return;
    if (!books.length) {
      list.innerHTML = '<div class="subtle-text" style="padding:14px 4px;text-align:center;">Не удалось загрузить учебники. Попробуйте позже.</div>';
      return;
    }
    const key = gdzBookKey(match);
    const saved = gdzBooks[key] || '';
    list.innerHTML = books.map((b) => `<button type="button" class="gdz-book-opt${saved === b.path ? ' active' : ''}" data-path="${esc(b.path)}"><span>${esc(b.title)}</span>${b.isSupplemental ? '<span class="status-tag">Пособие</span>' : ''}</button>`).join('');
    list.querySelectorAll('.gdz-book-opt').forEach((btn) => {
      btn.onclick = () => {
        const path = btn.dataset.path;
        gdzBooks[key] = path;
        saveJson(STORAGE.gdzBooks, gdzBooks);
        list.querySelectorAll('.gdz-book-opt').forEach((x) => x.classList.toggle('active', x === btn));
        toast('Учебник сохранён');
      };
    });
  }

  async function handleGdzClick(e) {
    const pickBtn = e.target.closest('button.gdz-book-pick');
    if (pickBtn) {
      e.preventDefault();
      openGdzPicker(pickBtn.dataset.gdzPickSubj, pickBtn.dataset.gdzPickHw);
      return;
    }
    const a = e.target.closest('a.gdz-link[data-gdz-num]');
    if (!a || API.getBridgeUrl() === null) return;
    e.preventDefault();
    const origText = a.textContent;
    a.textContent = 'Открываю…';
    try {
      const match = API.resolveHomeworkGdz(a.dataset.gdzSubj, a.dataset.gdzHw, data.profile, prefs.gdzGrade);
      const task = { kind: a.dataset.gdzKind, number: a.dataset.gdzNum, partHint: a.dataset.gdzPart ? Number(a.dataset.gdzPart) : null };
      const savedPath = (match && match.grade) ? (gdzBooks[gdzBookKey(match)] || null) : null;
      const url = await API.resolveDirectGdzUrl(match, task, savedPath);
      window.open(safeUrl(url), '_blank', 'noopener,noreferrer');
    } catch {
      window.open(safeUrl(a.href), '_blank', 'noopener,noreferrer');
    } finally {
      a.textContent = origText;
    }
  }

  function calcNeeded(marks, target, addVal, weight) {
    let s = 0, w = 0;
    marks.forEach((m) => { s += m.value * m.weight; w += m.weight; });
    if (w > 0 && s / w >= target) return 0;
    if (addVal <= target) return null;
    for (let n = 1; n <= 40; n++) {
      if ((s + n * weight * addVal) / (w + n * weight) >= target) return n;
    }
    return null;
  }

  function buildMiniSparkline(points) {
    if (!points || points.length < 2) return '';
    const w = 280, h = 44, pad = 4;
    const min = 2.5, max = 5.1;
    const coords = points.map((v, i) => ({
      x: pad + (i / (points.length - 1)) * (w - pad * 2),
      y: h - pad - ((Math.max(min, Math.min(max, v)) - min) / (max - min)) * (h - pad * 2)
    }));
    const dLine = buildSmoothPath(coords);
    const last = coords[coords.length - 1];
    const dArea = `${dLine} L ${last.x.toFixed(1)} ${h} L ${pad} ${h} Z`;
    return `<svg viewBox="0 0 ${w} ${h}" preserveAspectRatio="none" style="width:100%;height:100%;display:block;" aria-hidden="true">
      <defs><linearGradient id="railGrad" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#EFEFF2" stop-opacity="0.16"/><stop offset="100%" stop-color="#EFEFF2" stop-opacity="0"/></linearGradient></defs>
      <path d="${dArea}" fill="url(#railGrad)"/>
      <path d="${dLine}" fill="none" stroke="#EFEFF2" stroke-opacity="0.72" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>
      <circle cx="${last.x.toFixed(1)}" cy="${last.y.toFixed(1)}" r="2.8" fill="#EFEFF2"/>
    </svg>`;
  }

  /* =========================
     VIEW 1: DIARY
     ========================= */
  async function ensureWeekLoaded(anchor) {
    if (!auth || auth.demo || !data.profile || !data.profile.personId) return;
    const key = API.isoDay(API.getMonday(anchor));
    if (fetchedWeeks.has(key)) return;
    fetchedWeeks.add(key);
    const res = await API.fetchWeekEvents(auth, data.profile, anchor, onTokenRefreshed);
    if (res && res.lessons) {
      const keep = (data.lessons || []).filter((l) => {
        const dk = String(l.start || '').slice(0, 10);
        return dk < res.from || dk > res.to;
      });
      data.lessons = keep.concat(res.lessons);
      saveJson(STORAGE.cache, data);
      if (activeTab === 'diary') renderDiary({ animate: false });
    }
  }

  function renderDiary({ animate = false } = {}) {
    const mon = API.getMonday(weekAnchor);
    const sat = API.shiftDays(mon, 5);
    document.getElementById('week-range-label').textContent = `${mon.getDate()} ${MONTHS_GEN[mon.getMonth()].slice(0, 3)} — ${sat.getDate()} ${MONTHS_GEN[sat.getMonth()].slice(0, 3)}`;
    document.getElementById('diary-subtitle').textContent = (data.profile && data.profile.school)
      ? `${data.profile.school}${data.profile.className ? ` · ${data.profile.className}` : ''}`
      : 'Учебная неделя';

    document.querySelectorAll('#diary-mode-seg .seg-btn').forEach((b) => b.classList.toggle('active', b.dataset.dmode === diaryMode));

    const strip = document.getElementById('diary-day-strip');
    const now = new Date();
    const todayKey = API.isoDay(now);
    const nowMin = now.getHours() * 60 + now.getMinutes();
    const days = Array.from({ length: 6 }, (_, i) => API.shiftDays(mon, i));

    if (diaryMode === 'day') {
      strip.classList.remove('hidden');
      strip.innerHTML = '';
      if (!days.some((d) => API.isoDay(d) === selectedDayKey)) {
        selectedDayKey = days.some((d) => API.isoDay(d) === todayKey) ? todayKey : API.isoDay(days[0]);
      }
      days.forEach((d) => {
        const k = API.isoDay(d);
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.setAttribute('role', 'tab');
        btn.setAttribute('aria-selected', String(k === selectedDayKey));
        btn.className = `chip-btn${k === selectedDayKey ? ' active' : ''}`;
        btn.textContent = `${DAY_SHORT[d.getDay()]} ${d.getDate()}`;
        btn.onclick = () => { selectedDayKey = k; renderDiary({ animate: false }); };
        strip.appendChild(btn);
      });
    } else {
      strip.classList.add('hidden');
    }

    const container = document.getElementById('diary-days');
    container.innerHTML = '';
    const renderDays = diaryMode === 'day' ? days.filter((d) => API.isoDay(d) === selectedDayKey) : days;

    renderDays.forEach((d, dayIdx) => {
      const k = API.isoDay(d);
      const isToday = k === todayKey;
      const holiday = (data.holidays || []).find((h) => h.date === k);
      const dayLessons = (data.lessons || [])
        .filter((l) => String(l.start || '').slice(0, 10) === k)
        .sort((a, b) => String(a.start).localeCompare(String(b.start)));

      const card = document.createElement('article');
      card.className = `card day-card${animate ? ' stagger-in' : ''}${isToday ? ' is-today' : ''}${holiday ? ' is-holiday' : ''}`;
      if (animate) card.style.animationDelay = `${Math.min(dayIdx * 45, 220)}ms`;

      const headHtml = `
        <div class="day-card-head">
          <div class="day-title">${DAY_NAMES[d.getDay()]}${isToday ? '<span class="today-dot" title="Сегодня"></span>' : ''}</div>
          <span class="day-date-meta mono">${d.getDate()} ${MONTHS_GEN[d.getMonth()]}${holiday ? ` · ${esc(holiday.title)}` : (dayLessons.length ? ` · ${dayLessons.length} ур.` : '')}</span>
        </div>`;

      if (!dayLessons.length) {
        card.innerHTML = `${headHtml}<div class="day-empty">${holiday ? esc(holiday.title) : 'Занятий нет'}</div>`;
        container.appendChild(card);
        return;
      }

      const pieces = [];
      let prevEndMin = null;
      dayLessons.forEach((l) => {
        const sMin = parseMin(timeHm(l.start));
        const eMin = parseMin(timeHm(l.finish));
        if (prevEndMin != null && sMin != null) {
          const gap = sMin - prevEndMin;
          if (gap >= 15) {
            pieces.push(`<div class="break-divider mono">Перемена ${gap} мин</div>`);
          }
        }
        if (eMin != null) prevEndMin = eMin;

        const matchedHw = (data.homeworks || []).find((h) => h.date === k && h.subjectName.toLowerCase() === String(l.subjectName || '').toLowerCase());
        const hwText = (l.hw || (matchedHw && matchedHw.homework) || '').trim();
        const hwDone = Boolean(matchedHw && matchedHw.isDone);
        const isOpen = openLessonId === l.id;
        const isNow = isToday && !l.cancelled && sMin != null && eMin != null && nowMin >= sMin && nowMin < eMin;
        const noteKey = `${k}:${l.id}`;
        const badges = [
          isNow ? '<span class="status-tag live">Идёт</span>' : '',
          l.isControl ? `<span class="status-tag warn">${esc(l.controlLabel || 'КР')}</span>` : '',
          l.isMissed ? '<span class="status-tag warn">Пропуск</span>' : '',
          l.replaced ? '<span class="status-tag">Замена</span>' : '',
          l.cancelled ? '<span class="status-tag">Отменён</span>' : ''
        ].filter(Boolean).join('');

        const marksHtml = (l.marks && l.marks.length)
          ? l.marks.map((m) => `<span class="mark-badge ${gradeClass(m.value)}" title="${esc(m.comment || '')}">${esc(m.value)}</span>`).join('')
          : (l.mark ? `<span class="mark-badge ${gradeClass(l.mark)}">${esc(l.mark)}</span>` : '');

        const hwToggleHtml = matchedHw
          ? `<button class="lesson-hw-toggle${hwDone ? ' is-done' : ''}" type="button" data-hw-toggle="${esc(matchedHw.id)}">${hwDone ? 'Выполнено' : 'Отметить выполненным'}</button>`
          : '';

        pieces.push(`
          <div class="lesson-row${isOpen ? ' is-open' : ''}${isNow ? ' is-now' : ''}${l.cancelled ? ' is-cancelled' : ''}" data-lid="${esc(l.id)}">
            <button class="lesson-trigger" type="button" aria-expanded="${isOpen}">
              <span class="lesson-time mono">
                <span class="lesson-start">${esc(timeHm(l.start))}</span>
                <span class="lesson-end">${esc(timeHm(l.finish))}</span>
              </span>
              <span class="lesson-main">
                <span class="lesson-title-line">
                  <span class="lesson-subject">${esc(l.subjectName)}</span>
                  ${badges}
                </span>
                <span class="lesson-meta">${[l.room ? `каб. ${l.room}` : '', l.teacher].filter(Boolean).map(esc).join(' · ') || 'Урок'}</span>
                ${hwText ? `<span class="lesson-hw-preview${hwDone ? ' done' : ''}">${hwDone ? 'Готово: ' : ''}${esc(hwText)}</span>` : (l.lessonTheme ? `<span class="lesson-hw-preview">${esc(l.lessonTheme)}</span>` : '')}
              </span>
              <span class="lesson-side">${marksHtml}${CHEVRON_SVG}</span>
            </button>
            <div class="accordion">
              <div class="accordion-inner">
                <div class="lesson-detail-body">
                  ${l.lessonTheme ? `<p class="detail-line"><strong>Тема:</strong> ${esc(l.lessonTheme)}</p>` : ''}
                  ${hwText ? `<p class="detail-line"><strong>Домашнее задание:</strong> ${esc(hwText)}</p>` : ''}
                  ${(hwToggleHtml || hwText) ? `<div class="lesson-actions-row">${hwToggleHtml}${buildGdzHtml(l.subjectName, hwText)}</div>` : ''}
                  <div class="note-box">
                    <label class="card-label" for="note-${esc(noteKey)}">Личная заметка</label>
                    <textarea id="note-${esc(noteKey)}" class="note-input" rows="2" data-notekey="${esc(noteKey)}" placeholder="Например: взять циркуль или тетрадь…">${esc(notes[noteKey] || '')}</textarea>
                  </div>
                </div>
              </div>
            </div>
          </div>`);
      });

      card.innerHTML = `${headHtml}<div class="lesson-list">${pieces.join('')}</div>`;
      card.querySelectorAll('.lesson-trigger').forEach((btn) => {
        btn.onclick = () => {
          const row = btn.closest('.lesson-row');
          const id = row.dataset.lid;
          const willOpen = !row.classList.contains('is-open');
          openLessonId = willOpen ? (Number.isNaN(Number(id)) ? id : Number(id)) : null;
          row.classList.toggle('is-open', willOpen);
          btn.setAttribute('aria-expanded', String(willOpen));
        };
      });
      card.querySelectorAll('.lesson-hw-toggle').forEach((btn) => {
        btn.onclick = async () => {
          const id = btn.dataset.hwToggle;
          const hw = (data.homeworks || []).find((h) => String(h.id) === String(id));
          if (!hw) return;
          const prev = hw.isDone;
          hw.isDone = !prev;
          renderDiary({ animate: false });
          const ok = await API.toggleHomeworkDone(auth, hw.id, hw.isDone, onTokenRefreshed);
          if (!ok) {
            hw.isDone = prev;
            renderDiary({ animate: false });
            toast('Не удалось сохранить статус на портале', true);
          } else {
            saveJson(STORAGE.cache, data);
            updateRailHwCount();
          }
        };
      });
      card.querySelectorAll('.note-input').forEach((ta) => {
        ta.oninput = () => {
          notes[ta.dataset.notekey] = ta.value;
          saveJson(STORAGE.notes, notes);
        };
      });
      container.appendChild(card);
    });

    // Right rail
    updateBellWidget();
    const gpa = computeOverallGpa();
    const gpaEl = document.getElementById('rail-gpa');
    const gpaDeltaEl = document.getElementById('rail-gpa-delta');
    if (gpa > 0) {
      animateNumber(gpaEl, gpa, 2);
      const diff = gpa - prefs.gpaTarget;
      if (gpaDeltaEl) {
        gpaDeltaEl.textContent = diff >= 0 ? `Цель ${prefs.gpaTarget.toFixed(2)} достигнута` : `${diff.toFixed(2)} до ${prefs.gpaTarget.toFixed(2)}`;
        gpaDeltaEl.className = `subtle-text mono ${diff >= 0 ? 'delta-up' : ''}`;
      }
    } else {
      gpaEl.textContent = '—';
      if (gpaDeltaEl) gpaDeltaEl.textContent = '';
    }

    updateRailHwCount();

    const sortedMarks = (data.marks || []).slice().sort((a, b) => a.date.localeCompare(b.date));
    let cs = 0, cw = 0;
    const pts = sortedMarks.map((m) => { cs += m.value * m.weight; cw += m.weight; return cw ? cs / cw : 0; });
    document.getElementById('rail-sparkline').innerHTML = buildMiniSparkline(pts);

    const upcoming = (data.lessons || [])
      .filter((l) => !l.cancelled && l.isControl && String(l.start || '').slice(0, 10) >= todayKey)
      .sort((a, b) => String(a.start).localeCompare(String(b.start)))
      .slice(0, 5);
    document.getElementById('rail-tests-count').textContent = String(upcoming.length);
    const testsBox = document.getElementById('rail-tests');
    testsBox.innerHTML = upcoming.length
      ? upcoming.map((t) => {
          const dk = String(t.start || '').slice(0, 10);
          return `<div class="rail-item"><div><div class="rail-item-title">${esc(t.subjectName)}</div><div class="rail-item-sub">${esc(t.controlLabel || 'Работа')}</div></div><div class="rail-item-when"><div class="mono subtle-text">${esc(formatDaysAway(dk))}</div><div class="subtle-text" style="font-size:11px;color:var(--ink-muted)">${esc(formatHumanDate(dk))}</div></div></div>`;
        }).join('')
      : '<p class="subtle-text">На ближайшие дни контрольных нет.</p>';
  }

  /* =========================
     VIEW 2: HOMEWORKS
     ========================= */
  function renderHomeworks({ animate = false } = {}) {
    const q = hwSearch.trim().toLowerCase();
    const base = (data.homeworks || []).filter((h) => {
      if (hwFilter === 'active' && h.isDone) return false;
      if (hwFilter === 'done' && !h.isDone) return false;
      if (q && !h.subjectName.toLowerCase().includes(q) && !String(h.homework || '').toLowerCase().includes(q)) return false;
      return true;
    });

    const dayMap = new Map();
    base.forEach((h) => {
      const k = String(h.date || '').slice(0, 10);
      if (k) dayMap.set(k, (dayMap.get(k) || 0) + 1);
    });
    const days = Array.from(dayMap.keys()).sort();
    if (!hwUserPicked && days.length) {
      hwSelectedDay = computeSmartHwDay(days);
    } else if (hwSelectedDay && hwSelectedDay !== 'all' && !days.includes(hwSelectedDay)) {
      hwSelectedDay = days.length ? computeSmartHwDay(days) : 'all';
    }
    if (!hwSelectedDay) hwSelectedDay = 'all';

    const todayIso = API.isoDay(new Date());
    const tomorrowIso = API.isoDay(API.shiftDays(new Date(), 1));
    const strip = document.getElementById('hw-day-strip');
    strip.innerHTML = '';
    if (days.length) {
      const mkChip = (key, label) => {
        const b = document.createElement('button');
        b.type = 'button';
        b.setAttribute('role', 'tab');
        b.setAttribute('aria-selected', String(hwSelectedDay === key));
        b.className = `chip-btn${hwSelectedDay === key ? ' active' : ''}`;
        b.textContent = label;
        b.onclick = () => { hwUserPicked = true; hwSelectedDay = key; renderHomeworks({ animate: false }); };
        return b;
      };
      strip.appendChild(mkChip('all', `Все (${base.length})`));
      days.forEach((d) => {
        const pref = d === todayIso ? 'Сегодня · ' : (d === tomorrowIso ? 'Завтра · ' : '');
        strip.appendChild(mkChip(d, `${pref}${formatHumanDate(d)} (${dayMap.get(d)})`));
      });
    }

    const filtered = hwSelectedDay === 'all' ? base : base.filter((h) => String(h.date || '').slice(0, 10) === hwSelectedDay);
    const progWrap = document.getElementById('hw-progress-wrap');
    if (filtered.length) {
      const done = filtered.filter((h) => h.isDone).length;
      const pct = Math.round((done / filtered.length) * 100);
      progWrap.classList.remove('hidden');
      document.getElementById('hw-progress-fill').style.width = `${pct}%`;
      document.getElementById('hw-progress-text').textContent = `Выполнено ${done} из ${filtered.length} (${pct}%)`;
    } else {
      progWrap.classList.add('hidden');
    }

    const list = document.getElementById('hw-list');
    list.innerHTML = '';
    if (!filtered.length) {
      const hasFilter = Boolean(q || hwFilter !== 'all');
      list.innerHTML = `<div class="card empty-state"><h3>Здесь пусто</h3><p>${hasFilter ? 'По выбранному фильтру заданий не нашлось.' : 'На выбранный день заданий нет.'}</p>${hasFilter ? '<button id="hw-reset-filters" class="btn-secondary" type="button" style="margin-top:8px;">Сбросить фильтры</button>' : ''}</div>`;
      const rst = document.getElementById('hw-reset-filters');
      if (rst) {
        rst.onclick = () => {
          hwSearch = '';
          hwFilter = 'all';
          document.getElementById('hw-search').value = '';
          document.querySelectorAll('#hw-filter-seg .seg-btn').forEach((x) => x.classList.toggle('active', x.dataset.hfilter === 'all'));
          renderHomeworks({ animate: false });
        };
      }
      return;
    }

    filtered.forEach((h, idx) => {
      const card = document.createElement('article');
      card.className = `card card-interactive hw-card${animate ? ' stagger-in' : ''}${h.isDone ? ' is-done' : ''}`;
      if (animate) card.style.animationDelay = `${Math.min(idx * 36, 240)}ms`;
      const overdue = !h.isDone && h.date < todayIso;
      const dueTag = overdue
        ? '<span class="status-tag warn">Просрочено</span>'
        : (h.date === todayIso && !h.isDone ? '<span class="status-tag">Сегодня</span>' : '');

      card.innerHTML = `
        <div class="hw-card-top">
          <div class="hw-check-row">
            <button class="check-btn${h.isDone ? ' done' : ''}" type="button" aria-label="${h.isDone ? 'Отменить выполнение' : 'Отметить выполненным'}">${CHECK_SVG}</button>
            <div class="hw-subject">${esc(h.subjectName)}</div>
          </div>
          ${dueTag}
        </div>
        <p class="hw-text">${esc(h.homework || 'Без описания')}</p>
        ${buildGdzHtml(h.subjectName, h.homework || '')}
        <div class="hw-foot">
          <span class="mono subtle-text">${esc(formatHumanDate(h.date))}</span>
          <span class="subtle-text">${h.isDone ? 'Готово' : 'В работе'}</span>
        </div>`;

      card.querySelector('.check-btn').onclick = async () => {
        const prev = h.isDone;
        h.isDone = !prev;
        renderHomeworks({ animate: false });
        const ok = await API.toggleHomeworkDone(auth, h.id, h.isDone, onTokenRefreshed);
        if (!ok) {
          h.isDone = prev;
          renderHomeworks({ animate: false });
          toast('Не удалось сохранить статус на портале', true);
        } else {
          saveJson(STORAGE.cache, data);
          updateRailHwCount();
        }
      };
      list.appendChild(card);
    });
  }

  /* =========================
     VIEW 3: MARKS & CALCULATOR
     ========================= */
  function renderMarksChart({ animateDraw = true } = {}) {
    const wrap = document.getElementById('marks-chart-wrap');
    const box = document.getElementById('marks-chart');
    const tip = document.getElementById('marks-chart-tooltip');
    document.getElementById('marks-chart-target-label').textContent = `Цель ${Number(prefs.gpaTarget).toFixed(2)}`;
    const sorted = (data.marks || []).filter((m) => m.value > 0).slice().sort((a, b) => a.date.localeCompare(b.date));
    if (sorted.length < 2) {
      box.innerHTML = '<div class="empty-state" style="padding:48px 0;">Недостаточно оценок для построения графика</div>';
      return;
    }

    let cs = 0, cw = 0;
    const pts = sorted.map((m) => {
      cs += m.value * m.weight;
      cw += m.weight;
      return { val: cs / cw, mark: m.value, weight: m.weight, subj: m.subjectName, date: m.date, comment: m.comment };
    });

    const W = Math.max(320, Math.round(wrap.clientWidth || 900));
    const H = Math.max(200, Math.round(wrap.clientHeight || 248));
    const PL = 40, PR = 20, PT = 18, PB = 28;
    const min = 2.5, max = 5.1;
    const xOf = (i) => PL + (i / (pts.length - 1)) * (W - PL - PR);
    const yOf = (v) => H - PB - ((Math.max(min, Math.min(max, v)) - min) / (max - min)) * (H - PT - PB);

    const coords = pts.map((p, i) => ({ x: xOf(i), y: yOf(p.val) }));
    const pathD = buildSmoothPath(coords);
    const last = coords[coords.length - 1];
    const areaD = `${pathD} L ${last.x.toFixed(1)} ${H - PB} L ${PL} ${H - PB} Z`;
    const targetY = yOf(prefs.gpaTarget);

    // Date tick labels (start, mid, end)
    const tickIdx = Array.from(new Set([0, Math.floor((pts.length - 1) / 2), pts.length - 1]));

    box.innerHTML = `
      <svg class="chart-svg" viewBox="0 0 ${W} ${H}" width="${W}" height="${H}" role="img" aria-label="График динамики среднего балла">
        <defs>
          <linearGradient id="areaSilk" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#EFEFF2" stop-opacity="0.16"/>
            <stop offset="100%" stop-color="#EFEFF2" stop-opacity="0"/>
          </linearGradient>
        </defs>
        ${[3, 4, 5].map((g) => `<line x1="${PL}" y1="${yOf(g).toFixed(1)}" x2="${W - PR}" y2="${yOf(g).toFixed(1)}" stroke="rgba(239,239,242,0.065)"/><text x="${PL - 10}" y="${(yOf(g) + 4).toFixed(1)}" text-anchor="end" fill="#7C8494" font-size="11" font-family="JetBrains Mono, monospace">${g}.0</text>`).join('')}
        ${tickIdx.map((i) => `<text x="${xOf(i).toFixed(1)}" y="${H - 6}" text-anchor="${i === 0 ? 'start' : (i === pts.length - 1 ? 'end' : 'middle')}" fill="#7C8494" font-size="10.5" font-family="JetBrains Mono, monospace">${esc(formatHumanDate(pts[i].date))}</text>`).join('')}
        <line x1="${PL}" y1="${targetY.toFixed(1)}" x2="${W - PR}" y2="${targetY.toFixed(1)}" stroke="rgba(132,207,168,0.42)" stroke-dasharray="4 5"/>
        <path d="${areaD}" fill="url(#areaSilk)"/>
        <path id="chart-main-line" class="chart-line-path" d="${pathD}" fill="none" stroke="#EFEFF2" stroke-opacity="0.9" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        ${coords.map((c) => `<circle cx="${c.x.toFixed(1)}" cy="${c.y.toFixed(1)}" r="3.2" fill="#0B0D12" stroke="rgba(239,239,242,0.85)" stroke-width="1.4"/>`).join('')}
        <g id="chart-crosshair" class="chart-crosshair-group">
          <line id="chart-cross-line" x1="0" y1="${PT}" x2="0" y2="${H - PB}" stroke="rgba(239,239,242,0.28)" stroke-dasharray="3 4"/>
          <circle id="chart-cross-halo" cx="0" cy="0" r="9" fill="rgba(239,239,242,0.12)"/>
          <circle id="chart-cross-dot" cx="0" cy="0" r="4.5" fill="#EFEFF2" stroke="#07080A" stroke-width="2"/>
        </g>
        <rect id="chart-hit-area" x="${PL - 8}" y="${PT - 8}" width="${W - PL - PR + 16}" height="${H - PT - PB + 16}" fill="transparent" style="cursor:crosshair;"/>
      </svg>`;

    const line = document.getElementById('chart-main-line');
    if (line && typeof line.getTotalLength === 'function') {
      const len = line.getTotalLength();
      if (animateDraw && !isReducedMotion()) {
        line.style.strokeDasharray = `${len}`;
        line.style.strokeDashoffset = `${len}`;
      } else {
        line.style.strokeDasharray = 'none';
        line.style.strokeDashoffset = '0';
      }
    }

    const hit = document.getElementById('chart-hit-area');
    const cross = document.getElementById('chart-crosshair');
    const crossLine = document.getElementById('chart-cross-line');
    const crossHalo = document.getElementById('chart-cross-halo');
    const crossDot = document.getElementById('chart-cross-dot');

    const showPoint = (clientX) => {
      const wr = wrap.getBoundingClientRect();
      const relX = clientX - wr.left;
      let best = 0;
      let bestDist = Infinity;
      for (let i = 0; i < coords.length; i++) {
        const d = Math.abs(coords[i].x - relX);
        if (d < bestDist) { bestDist = d; best = i; }
      }
      const c = coords[best];
      const p = pts[best];
      crossLine.setAttribute('x1', c.x.toFixed(1));
      crossLine.setAttribute('x2', c.x.toFixed(1));
      crossHalo.setAttribute('cx', c.x.toFixed(1));
      crossHalo.setAttribute('cy', c.y.toFixed(1));
      crossDot.setAttribute('cx', c.x.toFixed(1));
      crossDot.setAttribute('cy', c.y.toFixed(1));
      cross.classList.add('visible');

      tip.innerHTML = `<strong>${esc(p.subj)}</strong> · оценка ${p.mark} (×${p.weight})<div class="subtle-text mono">${formatHumanDate(p.date)} · балл ${p.val.toFixed(2)}</div>`;
      tip.classList.remove('hidden');
      const tipW = tip.offsetWidth || 190;
      const tipH = tip.offsetHeight || 48;
      const left = Math.max(8, Math.min(wr.width - tipW - 8, c.x - tipW / 2));
      const top = c.y - tipH - 14 >= 4 ? c.y - tipH - 14 : c.y + 14;
      tip.style.left = `${left}px`;
      tip.style.top = `${top}px`;
    };

    const hidePoint = () => {
      cross.classList.remove('visible');
      tip.classList.add('hidden');
    };

    hit.addEventListener('pointermove', (e) => showPoint(e.clientX));
    hit.addEventListener('pointerdown', (e) => showPoint(e.clientX));
    hit.addEventListener('pointerleave', hidePoint);
  }

  function renderMarks({ animate = false } = {}) {
    const subjects = (data.subjectMarks || []).slice().sort((a, b) => {
      if (marksSort === 'asc') return (Number(a.avg) || 99) - (Number(b.avg) || 99);
      if (marksSort === 'desc') return (Number(b.avg) || -1) - (Number(a.avg) || -1);
      return String(a.subjectName || '').localeCompare(String(b.subjectName || ''), 'ru');
    });
    const periodNames = new Set();
    subjects.forEach((s) => (s.periods || []).forEach((p) => periodNames.add(p.title)));
    const pSeg = document.getElementById('marks-period-seg');
    pSeg.innerHTML = '';
    const choices = ['current', ...Array.from(periodNames)];
    choices.forEach((ch) => {
      const b = document.createElement('button');
      b.type = 'button';
      b.className = `seg-btn${marksPeriodChoice === ch ? ' active' : ''}`;
      b.textContent = ch === 'current' ? 'Текущий' : ch;
      b.onclick = () => { marksPeriodChoice = ch; renderMarks({ animate: false }); };
      pSeg.appendChild(b);
    });

    const allMarks = data.marks || [];
    const fives = allMarks.filter((m) => m.value === 5).length;
    const fours = allMarks.filter((m) => m.value === 4).length;
    const gpa = computeOverallGpa();
    const gpaDiff = gpa > 0 ? gpa - prefs.gpaTarget : 0;

    const strip = document.getElementById('marks-kpi-strip');
    strip.innerHTML = `
      <div class="card kpi-card"><div class="kpi-value" id="kpi-gpa-num">—</div><div class="kpi-label">Общий средний балл</div><div class="kpi-meta mono ${gpaDiff >= 0 ? 'delta-up' : ''}">${gpa > 0 ? (gpaDiff >= 0 ? `Цель ${prefs.gpaTarget.toFixed(2)} выполнена` : `${gpaDiff.toFixed(2)} до цели ${prefs.gpaTarget.toFixed(2)}`) : ''}</div></div>
      <div class="card kpi-card"><div class="kpi-value" style="color:var(--grade-5)">${fives}</div><div class="kpi-label">Пятёрок получено</div><div class="kpi-meta mono">${allMarks.length ? `${Math.round((fives / allMarks.length) * 100)}% от всех оценок` : ''}</div></div>
      <div class="card kpi-card"><div class="kpi-value" style="color:var(--grade-4)">${fours}</div><div class="kpi-label">Четвёрок получено</div><div class="kpi-meta mono">${allMarks.length ? `${Math.round((fours / allMarks.length) * 100)}% от всех оценок` : ''}</div></div>
      <div class="card kpi-card"><div class="kpi-value">${subjects.length}</div><div class="kpi-label">Предметов с оценками</div><div class="kpi-meta mono">Всего ${allMarks.length} оценок</div></div>`;
    if (gpa > 0) animateNumber(document.getElementById('kpi-gpa-num'), gpa, 2);

    renderMarksChart({ animateDraw: animate });

    const grid = document.getElementById('marks-subjects');
    grid.innerHTML = '';
    const targetPct = Math.max(0, Math.min(100, ((prefs.gpaTarget - 2) / 3) * 100));

    subjects.forEach((s, idx) => {
      const sims = simMarks.get(s.subjectId) || [];
      const curW = simWeights.get(s.subjectId) || 1;
      const baseMarks = (marksPeriodChoice !== 'current')
        ? ((s.periods || []).find((p) => p.title === marksPeriodChoice)?.marks || s.marks || [])
        : (s.marks || []);
      const combined = baseMarks.concat(sims);

      let baseAvg = Number(s.avg) || 0;
      if (marksPeriodChoice !== 'current') {
        const pd = (s.periods || []).find((p) => p.title === marksPeriodChoice);
        if (pd && pd.avg > 0) baseAvg = pd.avg;
      }
      let avg = baseAvg;
      if (sims.length && combined.length) {
        let sum = 0, wSum = 0;
        combined.forEach((m) => { sum += m.value * m.weight; wSum += m.weight; });
        avg = wSum ? sum / wSum : baseAvg;
      }

      const delta = sims.length ? avg - baseAvg : 0;
      const deltaHtml = (sims.length && Math.abs(delta) >= 0.005)
        ? `<span class="subj-delta ${delta > 0 ? 'up' : 'down'}">${delta > 0 ? '+' : ''}${delta.toFixed(2)}</span>`
        : '';

      const meterPct = avg > 0 ? Math.max(0, Math.min(100, ((avg - 2) / 3) * 100)) : 0;
      const need5 = calcNeeded(combined, prefs.gpaTarget, 5, curW);
      const hint = need5 === 0
        ? `Цель <strong>${prefs.gpaTarget.toFixed(2)}</strong> уже достигнута.`
        : (need5 ? `До ${prefs.gpaTarget.toFixed(2)}: нужно <strong>${need5}</strong> шт. «5» (вес ×${curW}).` : 'Повысьте вес оценки или добавьте пятёрки.');

      const isOpen = expandedSubjId === s.subjectId;
      const card = document.createElement('article');
      card.className = `card card-interactive subj-card${animate ? ' stagger-in' : ''}${isOpen ? ' is-open' : ''}`;
      if (animate) card.style.animationDelay = `${Math.min(idx * 34, 240)}ms`;
      card.innerHTML = `
        <button class="subj-head" type="button" aria-expanded="${isOpen}">
          <span class="subj-name">${esc(s.subjectName)}</span>
          <span class="subj-right">
            ${deltaHtml}
            <span class="subtle-text">${baseMarks.length} оц.</span>
            <span class="subj-avg ${gradeClass(avg)}">${avg > 0 ? avg.toFixed(2) : '—'}</span>
            ${CHEVRON_SVG}
          </span>
        </button>
        <div class="subj-meter" aria-hidden="true">
          <div class="subj-meter-fill ${gradeClass(avg)}" style="width:${meterPct.toFixed(1)}%"></div>
          <span class="subj-meter-target" style="left:${targetPct.toFixed(1)}%"></span>
        </div>
        <div class="marks-chips">
          ${baseMarks.map((m) => `<span class="mark-chip ${gradeClass(m.value)}" title="${esc([formatHumanDate(m.date), m.comment, `вес ×${m.weight}`].filter(Boolean).join(' · '))}">${m.value}${m.weight > 1 ? `<sub>${m.weight}</sub>` : ''}</span>`).join('')}
          ${sims.map((m, si) => `<button type="button" class="mark-chip sim ${gradeClass(m.value)}" data-sim-idx="${si}" title="Нажмите, чтобы убрать прогноз (вес ×${m.weight})">${m.value}${m.weight > 1 ? `<sub>${m.weight}</sub>` : ''}</button>`).join('')}
        </div>
        <div class="accordion">
          <div class="accordion-inner">
            <div class="calc-panel">
              <div class="calc-controls">
                <div class="calc-group">
                  ${[5, 4, 3, 2].map((v) => `<button class="chip-btn sim-add" type="button" data-v="${v}">+${v}</button>`).join('')}
                </div>
                <div class="calc-group">
                  ${[1, 2, 3, 5].map((w) => `<button class="chip-btn sim-w${curW === w ? ' active' : ''}" type="button" data-w="${w}">×${w}</button>`).join('')}
                  ${sims.length ? '<button class="text-btn sim-reset" type="button">Сброс</button>' : ''}
                </div>
              </div>
              <p class="calc-note">${hint}</p>
            </div>
          </div>
        </div>`;

      card.querySelector('.subj-head').onclick = () => {
        expandedSubjId = isOpen ? null : s.subjectId;
        renderMarks({ animate: false });
      };
      card.querySelectorAll('.sim-add').forEach((b) => {
        b.onclick = () => {
          const arr = (simMarks.get(s.subjectId) || []).slice();
          arr.push({ value: Number(b.dataset.v), weight: curW });
          simMarks.set(s.subjectId, arr);
          expandedSubjId = s.subjectId;
          renderMarks({ animate: false });
        };
      });
      card.querySelectorAll('.mark-chip.sim').forEach((b) => {
        b.onclick = () => {
          const arr = (simMarks.get(s.subjectId) || []).slice();
          arr.splice(Number(b.dataset.simIdx), 1);
          if (arr.length) simMarks.set(s.subjectId, arr);
          else simMarks.delete(s.subjectId);
          renderMarks({ animate: false });
        };
      });
      card.querySelectorAll('.sim-w').forEach((b) => {
        b.onclick = () => {
          simWeights.set(s.subjectId, Number(b.dataset.w));
          expandedSubjId = s.subjectId;
          renderMarks({ animate: false });
        };
      });
      const resetBtn = card.querySelector('.sim-reset');
      if (resetBtn) {
        resetBtn.onclick = () => {
          simMarks.delete(s.subjectId);
          renderMarks({ animate: false });
        };
      }
      grid.appendChild(card);
    });
  }

  /* =========================
     VIEW 4: FINALS
     ========================= */
  function renderFinals() {
    const subjects = (data.subjectMarks || []).slice().sort((a, b) => {
      if (marksSort === 'asc') return (Number(a.avg) || 99) - (Number(b.avg) || 99);
      if (marksSort === 'desc') return (Number(b.avg) || -1) - (Number(a.avg) || -1);
      return String(a.subjectName || '').localeCompare(String(b.subjectName || ''), 'ru');
    });
    const periodTitles = [];
    subjects.forEach((s) => (s.periods || []).forEach((p) => { if (!periodTitles.includes(p.title)) periodTitles.push(p.title); }));

    const filtered = subjects.filter((s) => {
      if (finalsFilter === 'risk') return Number(s.avg) > 0 && Number(s.avg) < 3.6;
      if (finalsFilter === 'top') return Number(s.avg) >= prefs.gpaTarget;
      return true;
    });

    const summary = document.getElementById('finals-summary');
    const gpa = computeOverallGpa();
    const riskCnt = subjects.filter((s) => Number(s.avg) > 0 && Number(s.avg) < 3.6).length;
    const topCnt = subjects.filter((s) => Number(s.avg) >= prefs.gpaTarget).length;
    summary.innerHTML = `
      <div class="card kpi-card"><div class="kpi-value">${gpa > 0 ? gpa.toFixed(2) : '—'}</div><div class="kpi-label">Итоговый средний балл</div></div>
      <div class="card kpi-card"><div class="kpi-value" style="color:var(--grade-5)">${topCnt}</div><div class="kpi-label">Идут на «5»</div></div>
      <div class="card kpi-card"><div class="kpi-value" style="color:var(--risk)">${riskCnt}</div><div class="kpi-label">В зоне риска</div></div>`;

    const colCount = periodTitles.length + 3;
    document.getElementById('finals-thead').innerHTML = `<tr><th>Предмет</th>${periodTitles.map((t) => `<th>${esc(t)}</th>`).join('')}<th>Динамика</th><th>Годовая</th></tr>`;
    document.getElementById('finals-tbody').innerHTML = filtered.length
      ? filtered.map((s) => {
          const pVals = periodTitles.map((t) => (s.periods || []).find((p) => p.title === t));
          const delta = (pVals.length >= 2 && pVals[0]?.avg > 0 && pVals[pVals.length - 1]?.avg > 0)
            ? pVals[pVals.length - 1].avg - pVals[0].avg
            : null;
          const deltaHtml = delta == null ? '<span class="subtle-text">—</span>'
            : `<span class="mono ${delta >= 0 ? 'delta-up' : 'delta-down'}">${delta >= 0 ? '+' : ''}${delta.toFixed(2)}</span>`;
          return `<tr>
            <td><strong>${esc(s.subjectName)}</strong></td>
            ${pVals.map((p) => {
              if (!p || !(p.avg > 0)) return '<td class="mono subtle-text">—</td>';
              const w = Math.max(0, Math.min(100, ((p.avg - 2) / 3) * 100));
              return `<td class="mono"><span class="cell-with-bar"><span>${p.avg.toFixed(2)}</span><span class="micro-bar" aria-hidden="true"><span class="${gradeClass(p.avg)}" style="width:${w.toFixed(0)}%"></span></span>${p.fixedValue ? `<span class="subtle-text">(${esc(p.fixedValue)})</span>` : ''}</span></td>`;
            }).join('')}
            <td>${deltaHtml}</td>
            <td><span class="mark-badge ${gradeClass(s.yearMark || s.avg)}">${esc(s.yearMark || (s.avg ? Math.round(s.avg) : '—'))}</span></td>
          </tr>`;
        }).join('')
      : `<tr><td colspan="${colCount}" class="subtle-text" style="text-align:center;padding:32px;">По этому фильтру предметов нет.</td></tr>`;
  }

  /* =========================
     VIEW 5: VISITS
     ========================= */
  function renderVisits({ animate = false } = {}) {
    const visits = data.visits || [];
    const warns = visits.filter((v) => v.isWarning).length;
    const missed = (data.lessons || []).filter((l) => l.isMissed).length;
    document.getElementById('visits-summary').innerHTML = `
      <div class="card kpi-card"><div class="kpi-value">${visits.length}</div><div class="kpi-label">Учебных дней отмечено</div></div>
      <div class="card kpi-card"><div class="kpi-value" style="color:${warns ? 'var(--risk)' : 'var(--ink-primary)'}">${warns}</div><div class="kpi-label">Опозданий / пометок</div></div>
      <div class="card kpi-card"><div class="kpi-value">${missed}</div><div class="kpi-label">Пропущено уроков</div></div>`;

    const list = document.getElementById('visits-list');
    if (!visits.length) {
      list.innerHTML = '<div class="card empty-state"><h3>Отметок пока нет</h3><p>Данные проходной появятся, если школа передаёт их в дневник.</p></div>';
      return;
    }

    const DAY_START = 450; // 07:30
    const DAY_SPAN = 600;  // 07:30 -> 17:30

    list.innerHTML = visits.map((v, i) => {
      const inMin = parseMin(v.inTime);
      const outMin = parseMin(v.outTime);
      const leftPct = inMin != null ? Math.max(0, Math.min(96, ((inMin - DAY_START) / DAY_SPAN) * 100)) : 0;
      const rightPct = outMin != null ? Math.max(leftPct + 4, Math.min(100, ((outMin - DAY_START) / DAY_SPAN) * 100)) : leftPct;
      const dur = (inMin != null && outMin != null && outMin > inMin) ? formatDuration(outMin - inMin) : '';
      return `
        <article class="card visit-card${animate ? ' stagger-in' : ''}${v.isWarning ? ' is-warn' : ''}"${animate ? ` style="animation-delay:${Math.min(i * 35, 220)}ms"` : ''}>
          <span class="mono">${esc(formatHumanDate(v.date))}</span>
          <div class="visit-time-col">
            <span class="mono subtle-text">${esc(v.inTime)} — ${esc(v.outTime)}</span>
            ${dur ? `<span class="visit-duration mono">${esc(dur)}</span>` : ''}
          </div>
          <div class="visit-span-col">
            <span class="visit-building">${esc(v.building)}</span>
            <div class="visit-span-track" aria-hidden="true">
              <span class="visit-span-fill" style="left:${leftPct.toFixed(1)}%;width:${(rightPct - leftPct).toFixed(1)}%"></span>
            </div>
          </div>
          <span class="status-tag${v.isWarning ? ' warn' : ''}">${esc(v.note)}</span>
        </article>`;
    }).join('');
  }

  /* =========================
     VIEW 6: RANKING
     ========================= */
  function resolveRankName(r) {
    if (r.isSelf) return (data.profile && data.profile.name) || 'Вы';
    if (r.demoName) return r.demoName;
    const cm = (data.classMembers || []).find((m) => m.personId && m.personId.toLowerCase() === String(r.personId || '').toLowerCase());
    if (cm && cm.fio) return cm.fio;
    return aliases[String(r.personId || '').toLowerCase()] || null;
  }

  function renderRanking({ animate = false } = {}) {
    const rows = data.ranking || [];
    const podium = document.getElementById('ranking-podium');
    const list = document.getElementById('ranking-list');
    const note = document.getElementById('ranking-note');
    if (!rows.length) {
      podium.innerHTML = '';
      note.classList.add('hidden');
      list.innerHTML = '<div class="card empty-state"><h3>Рейтинг недоступен</h3><p>Портал не передал данные о позициях в классе.</p></div>';
      return;
    }

    const top3 = rows.length >= 3 ? [rows[1], rows[0], rows[2]] : [];
    podium.innerHTML = top3.map((r) => {
      const name = resolveRankName(r);
      const barPct = Math.max(12, Math.min(100, ((r.avg - 2) / 3) * 100));
      return `<article class="card podium-card${r.place === 1 ? ' first' : ''}">
        <span class="mono subtle-text">#${r.place}</span>
        <span class="avatar-circle">${esc(initials(name, r.place))}</span>
        <div class="podium-meta">
          <div class="rank-name">${esc(name || `Ученик #${r.place}`)}</div>
          <div class="podium-bar" aria-hidden="true"><span style="width:${barPct.toFixed(1)}%"></span></div>
        </div>
        <span class="rank-avg ${gradeClass(r.avg)}">${r.avg.toFixed(2)}</span>
      </article>`;
    }).join('');

    const hasAnon = rows.some((r) => !resolveRankName(r));
    note.classList.toggle('hidden', !hasAnon);
    note.textContent = 'Портал скрывает имена одноклассников. Нажмите на любую строку, чтобы подписать её локально в этом браузере.';

    list.innerHTML = '';
    rows.forEach((r, idx) => {
      const name = resolveRankName(r);
      const delta = (r.prevPlace > 0 && r.prevPlace !== r.place) ? r.prevPlace - r.place : 0;
      const pct = Math.max(8, Math.min(100, ((r.avg - 2) / 3) * 100));
      const el = document.createElement('button');
      el.type = 'button';
      el.className = `card card-interactive rank-row${animate ? ' stagger-in' : ''}${r.isSelf ? ' is-self' : ''}`;
      el.style.setProperty('--rank-pct', `${pct.toFixed(1)}%`);
      if (animate) el.style.animationDelay = `${Math.min(idx * 32, 220)}ms`;
      el.innerHTML = `
        <span class="mono subtle-text">${r.place}</span>
        <span class="avatar-circle">${esc(initials(name, r.place))}</span>
        <span class="rank-name-line">
          <span class="rank-name">${esc(name || `Ученик #${r.place}`)}</span>
          ${r.isSelf ? '<span class="status-tag">Вы</span>' : ''}
          ${delta !== 0 ? `<span class="mono subtle-text ${delta > 0 ? 'delta-up' : 'delta-down'}">${delta > 0 ? '+' : ''}${delta}</span>` : ''}
          ${(!r.isSelf && !name) ? '<span class="rank-edit-hint">Подписать</span>' : ''}
        </span>
        <span class="rank-avg ${gradeClass(r.avg)}">${r.avg.toFixed(2)}</span>`;
      el.onclick = () => {
        if (r.isSelf) return;
        aliasTargetId = r.personId;
        document.getElementById('alias-input').value = aliases[String(r.personId || '').toLowerCase()] || '';
        openOverlay(document.getElementById('alias-modal'), null, document.getElementById('alias-input'));
      };
      list.appendChild(el);
    });
  }

  /* =========================
     FOCUS TIMER
     ========================= */
  function renderFocusClock() {
    const m = String(Math.floor(focusLeft / 60)).padStart(2, '0');
    const s = String(focusLeft % 60).padStart(2, '0');
    document.getElementById('focus-clock').textContent = `${m}:${s}`;
    document.getElementById('focus-pill-label').textContent = focusRunning ? `${m}:${s}` : 'Фокус';
    document.getElementById('focus-pill').classList.toggle('is-running', focusRunning);
    document.getElementById('focus-toggle').textContent = focusRunning ? 'Пауза' : 'Начать';
    const noteEl = document.getElementById('focus-mode-note');
    if (noteEl) noteEl.textContent = focusRunning ? 'Идёт сессия' : (focusLeft < focusMinutes * 60 ? 'На паузе' : 'Тихая сессия');
    const ring = document.getElementById('focus-ring-progress');
    if (ring) {
      const total = Math.max(1, focusMinutes * 60);
      const progress = 1 - focusLeft / total;
      ring.style.strokeDasharray = FOCUS_RING_CIRC.toFixed(2);
      ring.style.strokeDashoffset = (FOCUS_RING_CIRC * (1 - progress)).toFixed(2);
    }
  }

  /* =========================
     COMMAND PALETTE (INSTANT + KEYBOARD NAV)
     ========================= */
  function openCmd() {
    const bd = document.getElementById('cmd-backdrop');
    const input = document.getElementById('cmd-input');
    bd.classList.remove('hidden');
    bd.setAttribute('aria-hidden', 'false');
    input.value = '';
    cmdSelectedIdx = 0;
    renderCmdResults('');
    input.focus();
  }

  function closeCmd() {
    const bd = document.getElementById('cmd-backdrop');
    bd.classList.add('hidden');
    bd.setAttribute('aria-hidden', 'true');
  }

  function updateCmdSelection() {
    const box = document.getElementById('cmd-results');
    const buttons = box.querySelectorAll('.cmd-item');
    buttons.forEach((b, i) => {
      const sel = i === cmdSelectedIdx;
      b.classList.toggle('selected', sel);
      b.setAttribute('aria-selected', String(sel));
      if (sel) b.scrollIntoView({ block: 'nearest' });
    });
  }

  function renderCmdResults(query) {
    const q = query.trim().toLowerCase();
    const items = [
      { label: 'Дневник (расписание недели)', hint: '1', action: () => switchTab('diary') },
      { label: 'Задания', hint: '2', action: () => switchTab('homeworks') },
      { label: 'Оценки и калькулятор', hint: '3', action: () => switchTab('marks') },
      { label: 'Итоги четвертей', hint: '4', action: () => switchTab('finals') },
      { label: 'Посещаемость', hint: '5', action: () => switchTab('visits') },
      { label: 'Рейтинг класса', hint: '6', action: () => switchTab('ranking') },
      { label: 'Настройки вида и света', hint: '', action: openSettingsDrawer },
      { label: 'Подключение аккаунта / вход', hint: '', action: openAuthModal },
      { label: 'Обновить данные с портала', hint: 'R', action: () => syncData(false) },
      { label: 'Экспортировать неделю в .ics', hint: '', action: exportIcs }
    ];
    (data.subjectMarks || []).forEach((s) => {
      items.push({ label: `Предмет: ${s.subjectName}`, hint: s.avg ? s.avg.toFixed(2) : '', action: () => { expandedSubjId = s.subjectId; switchTab('marks'); } });
    });
    const hwSubjs = new Set();
    (data.homeworks || []).filter((h) => !h.isDone).forEach((h) => {
      if (hwSubjs.has(h.subjectName)) return;
      hwSubjs.add(h.subjectName);
      items.push({
        label: `ДЗ: ${h.subjectName}`,
        hint: formatHumanDate(h.date),
        action: () => {
          hwSearch = h.subjectName;
          hwUserPicked = true;
          hwSelectedDay = 'all';
          document.getElementById('hw-search').value = h.subjectName;
          switchTab('homeworks');
        }
      });
    });

    cmdItems = items.filter((it) => !q || it.label.toLowerCase().includes(q)).slice(0, 12);
    if (cmdSelectedIdx >= cmdItems.length) cmdSelectedIdx = Math.max(0, cmdItems.length - 1);

    const box = document.getElementById('cmd-results');
    box.innerHTML = '';
    if (!cmdItems.length) {
      box.innerHTML = '<div class="subtle-text" style="padding:18px;text-align:center;">Ничего не найдено</div>';
      return;
    }
    cmdItems.forEach((it, idx) => {
      const b = document.createElement('button');
      b.type = 'button';
      b.setAttribute('role', 'option');
      b.setAttribute('aria-selected', String(idx === cmdSelectedIdx));
      b.className = `cmd-item${idx === cmdSelectedIdx ? ' selected' : ''}`;
      b.innerHTML = `<span>${esc(it.label)}</span><span class="mono subtle-text">${esc(it.hint)}</span>`;
      b.onmouseenter = () => { cmdSelectedIdx = idx; updateCmdSelection(); };
      b.onclick = () => { closeCmd(); it.action(); };
      box.appendChild(b);
    });
  }

  function exportIcs() {
    const res = API.buildWeekIcs(data.lessons, weekAnchor);
    if (!res.count) { toast('На этой неделе нет уроков для экспорта'); return; }
    const blob = new Blob([res.content], { type: 'text/calendar;charset=utf-8' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = res.filename;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 2000);
    toast(`Скачано ${res.count} ур. в ${res.filename}`);
  }

  function openSettingsDrawer() {
    openOverlay(document.getElementById('settings-drawer'), document.getElementById('settings-backdrop'), document.getElementById('settings-close'));
  }

  function closeSettingsDrawer() {
    closeOverlay(document.getElementById('settings-drawer'), document.getElementById('settings-backdrop'));
  }

  function renderAll({ animate = false } = {}) {
    renderDiary({ animate });
    renderHomeworks({ animate });
    renderMarks({ animate });
    renderFinals();
    renderVisits({ animate });
    renderRanking({ animate });
  }

  /* =========================
     WIRE EVENTS
     ========================= */
  function bindEvents() {
    document.getElementById('brand-home').onclick = () => switchTab('diary');
    document.querySelectorAll('.nav-link').forEach((b) => { b.onclick = () => switchTab(b.dataset.tab); });
    document.querySelectorAll('[data-jump]').forEach((b) => { b.onclick = () => switchTab(b.dataset.jump); });

    document.getElementById('week-prev').onclick = () => { weekAnchor = API.shiftDays(weekAnchor, -7); renderDiary({ animate: false }); ensureWeekLoaded(weekAnchor); };
    document.getElementById('week-next').onclick = () => { weekAnchor = API.shiftDays(weekAnchor, 7); renderDiary({ animate: false }); ensureWeekLoaded(weekAnchor); };
    document.getElementById('btn-today').onclick = () => { weekAnchor = API.getMonday(new Date()); selectedDayKey = API.isoDay(new Date()); renderDiary({ animate: false }); };
    document.querySelectorAll('#diary-mode-seg .seg-btn').forEach((b) => {
      b.onclick = () => { diaryMode = b.dataset.dmode; renderDiary({ animate: false }); };
    });
    document.getElementById('btn-export-ics').onclick = exportIcs;

    document.getElementById('hw-search').oninput = (e) => { hwSearch = e.target.value; renderHomeworks({ animate: false }); };
    document.querySelectorAll('#hw-filter-seg .seg-btn').forEach((b) => {
      b.onclick = () => {
        hwFilter = b.dataset.hfilter;
        document.querySelectorAll('#hw-filter-seg .seg-btn').forEach((x) => x.classList.toggle('active', x === b));
        renderHomeworks({ animate: false });
      };
    });

    document.querySelectorAll('#finals-filter-seg .seg-btn').forEach((b) => {
      b.onclick = () => {
        finalsFilter = b.dataset.ffilter;
        document.querySelectorAll('#finals-filter-seg .seg-btn').forEach((x) => x.classList.toggle('active', x === b));
        renderFinals();
      };
    });

    document.querySelectorAll('#marks-sort-seg .seg-btn').forEach((b) => {
      b.onclick = () => {
        marksSort = b.dataset.msort;
        document.querySelectorAll('#marks-sort-seg .seg-btn').forEach((x) => x.classList.toggle('active', x === b));
        renderMarks({ animate: false });
      };
    });

    // Focus popover (smooth enter & exit)
    const fp = document.getElementById('focus-pill');
    const pop = document.getElementById('focus-popover');
    fp.onclick = (e) => {
      e.stopPropagation();
      const isOpen = pop.classList.contains('is-open');
      if (isOpen) {
        closeOverlay(pop, null, false);
        fp.setAttribute('aria-expanded', 'false');
      } else {
        openOverlay(pop, null, null);
        fp.setAttribute('aria-expanded', 'true');
      }
    };
    document.addEventListener('click', (e) => {
      if (pop.classList.contains('is-open') && !e.target.closest('.focus-anchor')) {
        closeOverlay(pop, null, false);
        fp.setAttribute('aria-expanded', 'false');
      }
    });
    document.querySelectorAll('.focus-preset').forEach((b) => {
      b.onclick = () => {
        focusMinutes = Number(b.dataset.min);
        focusRunning = false;
        clearInterval(focusTimer);
        focusLeft = focusMinutes * 60;
        document.querySelectorAll('.focus-preset').forEach((x) => x.classList.toggle('active', x === b));
        renderFocusClock();
      };
    });
    document.getElementById('focus-toggle').onclick = () => {
      if (focusRunning) {
        focusRunning = false;
        clearInterval(focusTimer);
      } else {
        focusRunning = true;
        focusTimer = setInterval(() => {
          focusLeft = Math.max(0, focusLeft - 1);
          renderFocusClock();
          if (focusLeft === 0) {
            focusRunning = false;
            clearInterval(focusTimer);
            toast('Сессия фокуса завершена');
          }
        }, 1000);
      }
      renderFocusClock();
    };
    document.getElementById('focus-reset').onclick = () => {
      focusRunning = false;
      clearInterval(focusTimer);
      focusLeft = focusMinutes * 60;
      renderFocusClock();
    };

    // Auth modal
    document.getElementById('btn-account').onclick = openAuthModal;
    document.getElementById('mode-banner-login').onclick = openAuthModal;
    document.getElementById('auth-close').onclick = closeAuthModal;
    document.getElementById('auth-modal').onclick = (e) => { if (e.target.id === 'auth-modal') closeAuthModal(); };
    document.querySelectorAll('#auth-platform-seg .seg-btn').forEach((b) => {
      b.onclick = () => {
        authDiaryChoice = b.dataset.diary;
        document.querySelectorAll('#auth-platform-seg .seg-btn').forEach((x) => x.classList.toggle('active', x === b));
        updateAuthModalUi();
      };
    });
    document.getElementById('btn-oauth-esia').onclick = () => startOAuth('esia');
    document.getElementById('btn-oauth-password').onclick = () => startOAuth('password');
    document.addEventListener('click', handleGdzClick);
    document.getElementById('btn-copy-console').onclick = async () => {
      const snippet = `(()=>{const re=/eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+/;let t=((document.cookie.match(/(?:aupd_token|auth_token|access_token)=([^;]+)/)||[])[1]||'');if(t)t=decodeURIComponent(t);if(!t)t=(document.cookie.match(re)||[])[0]||'';for(const st of [localStorage,sessionStorage]){if(t)break;try{for(let i=0;i<st.length;i++){const m=(st.getItem(st.key(i))||'').match(re);if(m){t=m[0];break;}}}catch{}}console.log(t||'ТОКЕН НЕ НАЙДЕН');if(t&&typeof copy==='function')copy(t);})();`;
      try {
        await navigator.clipboard.writeText(snippet);
        toast('Команда скопирована — вставьте её в консоль (F12)');
      } catch {
        toast('Не удалось скопировать команду', true);
      }
    };
    document.getElementById('btn-auth-submit').onclick = async () => {
      const raw = String(document.getElementById('auth-token-input').value || '').trim();
      const jwtMatch = raw.match(/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/);
      const clean = jwtMatch ? jwtMatch[0] : API.sanitizeToken(raw);
      const errEl = document.getElementById('auth-error');
      if (!clean || clean.split('.').length < 3) {
        errEl.textContent = 'Токен не распознан. Вставьте JWT вида eyJ… (с двумя точками), JSON или ссылку с токеном.';
        errEl.classList.remove('hidden');
        return;
      }
      errEl.classList.add('hidden');
      const diary = API.detectDiaryFromToken(clean, authDiaryChoice);
      auth = { diary, token: clean, demo: false };
      saveJson(STORAGE.auth, auth);
      closeAuthModal();
      updateAccountUi();
      await syncData(false);
    };
    document.getElementById('btn-auth-demo').onclick = () => {
      auth = { diary: 'mosreg', token: '', demo: true };
      saveJson(STORAGE.auth, auth);
      data = API.buildDemoData();
      saveJson(STORAGE.cache, data);
      closeAuthModal();
      updateAccountUi();
      renderAll();
      toast('Открыт демо-дневник');
    };
    document.getElementById('btn-auth-logout').onclick = () => {
      auth = null;
      notes = {};
      lastSyncAt = null;
      localStorage.removeItem(STORAGE.auth);
      localStorage.removeItem(STORAGE.cache);
      localStorage.removeItem(STORAGE.notes);
      data = API.buildDemoData();
      updateSyncFreshness();
      closeAuthModal();
      updateAccountUi();
      renderAll();
      toast('Вы вышли из аккаунта');
    };

    // Ranking alias modal
    const aliasModal = document.getElementById('alias-modal');
    document.getElementById('alias-close').onclick = () => closeOverlay(aliasModal, null);
    aliasModal.onclick = (e) => { if (e.target.id === 'alias-modal') closeOverlay(aliasModal, null); };
    document.getElementById('alias-clear').onclick = () => {
      if (aliasTargetId) delete aliases[String(aliasTargetId).toLowerCase()];
      saveJson(STORAGE.aliases, aliases);
      closeOverlay(aliasModal, null);
      renderRanking({ animate: false });
    };
    document.getElementById('alias-save').onclick = () => {
      if (aliasTargetId) {
        const val = document.getElementById('alias-input').value.trim();
        if (val) aliases[String(aliasTargetId).toLowerCase()] = val;
        else delete aliases[String(aliasTargetId).toLowerCase()];
        saveJson(STORAGE.aliases, aliases);
      }
      closeOverlay(aliasModal, null);
      renderRanking({ animate: false });
    };
    document.getElementById('alias-input').onkeydown = (e) => {
      if (e.key === 'Enter') {
        e.preventDefault();
        document.getElementById('alias-save').click();
      }
    };

    // Settings drawer
    document.getElementById('btn-settings').onclick = openSettingsDrawer;
    document.getElementById('settings-close').onclick = closeSettingsDrawer;
    document.getElementById('settings-backdrop').onclick = closeSettingsDrawer;
    document.getElementById('drawer-open-auth').onclick = () => {
      closeSettingsDrawer();
      setTimeout(openAuthModal, 120);
    };
    document.getElementById('drawer-clear-cache').onclick = () => {
      localStorage.removeItem(STORAGE.cache);
      if (auth && !auth.demo) syncData(false);
      else { data = API.buildDemoData(); renderAll(); toast('Кэш очищен'); }
    };

    document.querySelectorAll('#pref-light .seg-btn').forEach((b) => { b.onclick = () => { prefs.light = b.dataset.val; savePrefs(); }; });
    document.querySelectorAll('#pref-motion .seg-btn').forEach((b) => { b.onclick = () => { prefs.motion = b.dataset.val; savePrefs(); }; });
    document.querySelectorAll('#pref-gpa-presets .chip-btn').forEach((b) => {
      b.onclick = () => { prefs.gpaTarget = Number(b.dataset.th); savePrefs(); renderMarks({ animate: false }); renderFinals(); renderDiary({ animate: false }); };
    });
    document.getElementById('pref-gpa-slider').oninput = (e) => {
      prefs.gpaTarget = Number(e.target.value);
      document.getElementById('pref-gpa-val').textContent = prefs.gpaTarget.toFixed(2);
    };
    document.getElementById('pref-gpa-slider').onchange = () => { savePrefs(); renderMarks({ animate: false }); renderFinals(); renderDiary({ animate: false }); };
    document.querySelectorAll('#pref-bells .chip-btn').forEach((b) => {
      b.onclick = () => { prefs.bellPreset = b.dataset.bell; savePrefs(); updateBellWidget(); };
    });
    document.getElementById('pref-gdz').onchange = (e) => { prefs.showGdz = e.target.checked; savePrefs(); renderDiary({ animate: false }); renderHomeworks({ animate: false }); };
    document.getElementById('pref-gdz-grade').onchange = (e) => {
      prefs.gdzGrade = Math.max(0, Math.min(11, Math.round(Number(e.target.value) || 0)));
      savePrefs();
      renderDiary({ animate: false });
      renderHomeworks({ animate: false });
    };

    // GDZ textbook picker modal
    const gdzModal = document.getElementById('gdz-modal');
    if (gdzModal) {
      document.getElementById('gdz-close').onclick = () => closeOverlay(gdzModal, null);
      document.getElementById('gdz-done').onclick = () => closeOverlay(gdzModal, null);
      gdzModal.onclick = (e) => { if (e.target.id === 'gdz-modal') closeOverlay(gdzModal, null); };
      document.getElementById('gdz-reset-book').onclick = () => {
        if (!gdzPickerCtx) return;
        const key = gdzBookKey(gdzPickerCtx);
        delete gdzBooks[key];
        saveJson(STORAGE.gdzBooks, gdzBooks);
        document.querySelectorAll('#gdz-book-list .gdz-book-opt').forEach((x) => x.classList.remove('active'));
        toast('Включён автовыбор учебника');
      };
    }

    // Shortcuts modal
    const shortcutsModal = document.getElementById('shortcuts-modal');
    const shortcutsBtn = document.getElementById('btn-shortcuts');
    if (shortcutsModal && shortcutsBtn) {
      shortcutsBtn.onclick = () => openOverlay(shortcutsModal, null, document.getElementById('shortcuts-close'));
      document.getElementById('shortcuts-close').onclick = () => closeOverlay(shortcutsModal, null);
      shortcutsModal.onclick = (e) => { if (e.target.id === 'shortcuts-modal') closeOverlay(shortcutsModal, null); };
    }

    // Sync & Command Palette
    document.getElementById('btn-sync').onclick = () => syncData(false);
    document.getElementById('btn-cmd').onclick = openCmd;
    document.getElementById('cmd-backdrop').onclick = (e) => { if (e.target.id === 'cmd-backdrop') closeCmd(); };
    const cmdInput = document.getElementById('cmd-input');
    cmdInput.oninput = (e) => { cmdSelectedIdx = 0; renderCmdResults(e.target.value); };
    cmdInput.onkeydown = (e) => {
      if (!cmdItems.length) return;
      if (e.key === 'ArrowDown') {
        e.preventDefault();
        cmdSelectedIdx = (cmdSelectedIdx + 1) % cmdItems.length;
        updateCmdSelection();
      } else if (e.key === 'ArrowUp') {
        e.preventDefault();
        cmdSelectedIdx = (cmdSelectedIdx - 1 + cmdItems.length) % cmdItems.length;
        updateCmdSelection();
      } else if (e.key === 'Home') {
        e.preventDefault();
        cmdSelectedIdx = 0;
        updateCmdSelection();
      } else if (e.key === 'End') {
        e.preventDefault();
        cmdSelectedIdx = cmdItems.length - 1;
        updateCmdSelection();
      } else if (e.key === 'Enter') {
        e.preventDefault();
        const chosen = cmdItems[cmdSelectedIdx];
        if (chosen) { closeCmd(); chosen.action(); }
      }
    };

    // Keyboard shortcuts
    window.addEventListener('keydown', (e) => {
      const inInput = /INPUT|TEXTAREA|SELECT/.test((document.activeElement && document.activeElement.tagName) || '');
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        const bd = document.getElementById('cmd-backdrop');
        if (bd.classList.contains('hidden')) openCmd();
        else closeCmd();
        return;
      }
      if (e.key === 'Escape') {
        closeCmd();
        closeAuthModal();
        closeSettingsDrawer();
        closeOverlay(document.getElementById('alias-modal'), null);
        closeOverlay(document.getElementById('gdz-modal'), null);
        closeOverlay(document.getElementById('shortcuts-modal'), null);
        closeOverlay(document.getElementById('focus-popover'), null, false);
        document.getElementById('focus-pill').setAttribute('aria-expanded', 'false');
        return;
      }
      if (inInput || e.ctrlKey || e.metaKey || e.altKey) return;
      const tabMap = { '1': 'diary', '2': 'homeworks', '3': 'marks', '4': 'finals', '5': 'visits', '6': 'ranking' };
      if (tabMap[e.key]) switchTab(tabMap[e.key]);
      else if (e.key === 'r' || e.key === 'R') syncData(false);
      else if ((e.key === '[' || e.key === 'х' || e.key === 'Х') && activeTab === 'diary') document.getElementById('week-prev').click();
      else if ((e.key === ']' || e.key === 'ъ' || e.key === 'Ъ') && activeTab === 'diary') document.getElementById('week-next').click();
      else if (e.key === 't' || e.key === 'T' || e.key === 'е' || e.key === 'Е') {
        if (activeTab !== 'diary') switchTab('diary');
        document.getElementById('btn-today').click();
      } else if (e.key === ' ' && (document.activeElement === document.body || document.activeElement === document.documentElement)) {
        e.preventDefault();
        document.getElementById('focus-toggle').click();
      } else if (e.key === '?') {
        const sm = document.getElementById('shortcuts-modal');
        if (sm) {
          if (sm.classList.contains('is-open')) closeOverlay(sm, null);
          else openOverlay(sm, null, document.getElementById('shortcuts-close'));
        }
      }
    });

    window.addEventListener('resize', updateNavPill, { passive: true });
    if (typeof ResizeObserver !== 'undefined') {
      const nav = document.querySelector('.main-nav');
      if (nav) new ResizeObserver(updateNavPill).observe(nav);
      const chartWrap = document.getElementById('marks-chart-wrap');
      if (chartWrap) {
        let lastW = 0;
        new ResizeObserver(() => {
          const w = Math.round(chartWrap.clientWidth);
          if (w > 100 && w !== lastW && activeTab === 'marks') {
            lastW = w;
            renderMarksChart({ animateDraw: false });
          }
        }).observe(chartWrap);
      }
    }
  }

  /* =========================
     INIT
     ========================= */
  (async function init() {
    applyPrefs();
    bindEvents();
    initCursorLight();
    initCardSheen();
    renderFocusClock();
    await API.detectBridge(true);
    const gotHashAuth = intakeAuthFromUrl();
    updateAccountUi();
    updateAuthModalUi();
    renderAll({ animate: true });
    updateSyncFreshness();
    updateNavPill();
    setTimeout(updateNavPill, 160);
    setInterval(updateBellWidget, 30000);
    if ('serviceWorker' in navigator && (window.location.protocol === 'https:' || window.location.hostname === '127.0.0.1' || window.location.hostname === 'localhost')) {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    }
    if (gotHashAuth || (auth && auth.token && !auth.demo)) {
      syncData(true);
    }
  })();
})();
