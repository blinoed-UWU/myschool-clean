(function () {
  const DOT_DIGITS = {
    '0': ['01110', '10001', '10011', '10101', '11001', '10001', '01110'],
    '1': ['00100', '01100', '00100', '00100', '00100', '00100', '01110'],
    '2': ['01110', '10001', '00001', '00110', '01000', '10000', '11111'],
    '3': ['11110', '00001', '00001', '01110', '00001', '00001', '11110'],
    '4': ['00010', '00110', '01010', '10010', '11111', '00010', '00010'],
    '5': ['11111', '10000', '11110', '00001', '00001', '10001', '01110'],
    '6': ['01110', '10000', '10000', '11110', '10001', '10001', '01110'],
    '7': ['11111', '00001', '00010', '00100', '01000', '01000', '01000'],
    '8': ['01110', '10001', '10001', '01110', '10001', '10001', '01110'],
    '9': ['01110', '10001', '10001', '01111', '00001', '00001', '01110'],
    ':': ['00000', '00100', '00100', '00000', '00100', '00100', '00000']
  };

  const FACTS = [
    'Орбиты планет в оценках считаются по эпохе J2000',
    'Это вообще кто-то читает?',
    'Данные кэшируются локально и доступны без интернета',
    'В разделе оценок можно вращать 3D-камеру и приближать до 10x'
  ];

  const DEFAULT_CFG = {
    lessonsView: 'bubbles',
    homeworksView: 'list',
    effects: { liquidGlassEnabled: true, animationsEnabled: true, waveRepulsionEnabled: true, blackHoleStarsEnabled: true },
    weather: { type: 'off', count: 48, speed: 1.0, size: 1.0, brightness: 0.78 },
    network: { routeMode: 'AUTO', proxyHost: '', proxyPort: 8080, proxyIsSocks: false, bgSyncMinutes: 5 }
  };

  let cfg = JSON.parse(JSON.stringify(DEFAULT_CFG));
  let sessionAuth = null;
  let storeData = { lessons: [], homeworks: [], marks: [], holidays: [] };
  let selectedDate = new Date();
  let hwFilter = 'all';
  let solarHandle = null;

  function renderDotClock(el, text) {
    if (!el) return;
    const cols = [];
    for (const ch of text) {
      const g = DOT_DIGITS[ch] || DOT_DIGITS[':'];
      cols.push(g);
    }
    const totalCols = cols.reduce((s, g) => s + g[0].length, 0) + Math.max(0, cols.length - 1);
    const step = 6, rOn = 2.4, rOff = 1.1;
    const w = totalCols * step, h = 7 * step;
    let circles = '';
    let xOff = 0;
    for (const g of cols) {
      for (let r = 0; r < 7; r++) {
        for (let c = 0; c < g[r].length; c++) {
          const on = g[r][c] === '1';
          circles += `<circle cx="${(xOff + c + 0.5) * step}" cy="${(r + 0.5) * step}" r="${on ? rOn : rOff}" fill="${on ? '#fff' : 'rgba(255,255,255,0.14)'}"/>`;
        }
      }
      xOff += g[0].length + 1;
    }
    el.innerHTML = `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${circles}</svg>`;
  }

  function updateClocks() {
    const now = new Date();
    const t = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
    renderDotClock(document.getElementById('login-clock'), t);
    renderDotClock(document.getElementById('loading-clock'), t);
    renderDotClock(document.getElementById('home-clock'), t);
  }
  setInterval(updateClocks, 1000);
  updateClocks();

  function showView(id) {
    document.querySelectorAll('.view').forEach((v) => v.classList.remove('active'));
    document.getElementById(id).classList.add('active');
  }

  function applyBodyClasses() {
    document.body.classList.toggle('glass-on', Boolean(cfg.effects.liquidGlassEnabled));
  }

  function isWeekendOrHoliday(date) {
    const dow = date.getDay();
    if (dow === 0 || dow === 6) return { red: true, label: 'Выходной день' };
    return { red: false, label: '' };
  }

  function renderWeekBar() {
    const container = document.getElementById('week-days');
    container.innerHTML = '';
    const dow = (selectedDate.getDay() + 6) % 7;
    const monday = new Date(selectedDate.getTime() - dow * 86400000);
    const names = ['пн', 'вт', 'ср', 'чт', 'пт', 'сб', 'вс'];
    const selKey = window.MySchoolAPI.isoDay(selectedDate);

    for (let i = 0; i < 7; i++) {
      const d = new Date(monday.getTime() + i * 86400000);
      const key = window.MySchoolAPI.isoDay(d);
      const status = isWeekendOrHoliday(d);
      const btn = document.createElement('button');
      btn.className = `day-pill ${key === selKey ? 'active' : ''} ${status.red ? 'red-day' : ''}`;
      btn.innerHTML = `<span class="day-num">${d.getDate()}</span><span class="day-name">${names[i]}</span>`;
      btn.onclick = () => {
        selectedDate = d;
        renderWeekBar();
        renderLessons();
      };
      container.appendChild(btn);
    }
  }

  function openModal(title, html) {
    document.getElementById('modal-title').textContent = title;
    document.getElementById('modal-body').innerHTML = html;
    document.getElementById('detail-modal').classList.remove('hidden');
  }
  document.getElementById('modal-close').onclick = () => document.getElementById('detail-modal').classList.add('hidden');

  function renderLessons() {
    const stage = document.getElementById('lessons-stage');
    stage.innerHTML = '';
    const key = window.MySchoolAPI.isoDay(selectedDate);
    const dayLessons = storeData.lessons.filter((l) => (l.start || '').startsWith(key));

    if (dayLessons.length === 0) {
      const st = isWeekendOrHoliday(selectedDate);
      stage.innerHTML = `<div style="height:100%;display:flex;align-items:center;justify-content:center;flex-direction:column;gap:8px;"><div style="font-size:18px;font-weight:700;color:${st.red ? '#e55353' : '#fff'}">${st.red ? st.label : 'Занятий нет'}</div><div class="muted">${key}</div></div>`;
      return;
    }

    if (cfg.lessonsView === 'list') {
      const wrap = document.createElement('div');
      wrap.style.padding = '14px';
      wrap.style.display = 'flex';
      wrap.style.flexDirection = 'column';
      wrap.style.gap = '8px';
      dayLessons.forEach((l, idx) => {
        const card = document.createElement('div');
        card.className = 'glass-panel card-item';
        card.innerHTML = `<h4>${String(idx + 1).padStart(2, '0')} · ${l.subjectName}</h4><div class="muted">${(l.start || '').slice(11, 16)}–${(l.finish || '').slice(11, 16)} · каб. ${l.room || '—'}</div>`;
        card.onclick = () => openModal(l.subjectName, `<p>Время: ${(l.start || '').slice(11, 16)} – ${(l.finish || '').slice(11, 16)}</p><p>Кабинет: ${l.room || '—'}</p><p>Задание: ${l.hw || 'Нет'}</p>`);
        wrap.appendChild(card);
      });
      stage.appendChild(wrap);
      return;
    }

    const rect = stage.getBoundingClientRect();
    const W = Math.max(520, rect.width || 720);
    const H = Math.max(400, rect.height || 480);

    // SVG connector lines
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('width', W);
    svg.setAttribute('height', H);
    svg.style.position = 'absolute';
    svg.style.inset = '0';
    svg.style.pointerEvents = 'none';
    stage.appendChild(svg);

    const pts = dayLessons.map((_, idx) => {
      const t = dayLessons.length === 1 ? 0.5 : idx / (dayLessons.length - 1);
      const x = W * (0.25 + ((idx % 2 === 0 ? 0.14 : 0.62) + ((idx * 13) % 10) * 0.01));
      const y = H * (0.18 + t * 0.64);
      return { x, y, r: idx === 0 ? 60 : 48 };
    });

    for (let i = 0; i < pts.length - 1; i++) {
      const line = document.createElementNS('http://www.w3.org/2000/svg', 'line');
      line.setAttribute('x1', pts[i].x);
      line.setAttribute('y1', pts[i].y);
      line.setAttribute('x2', pts[i + 1].x);
      line.setAttribute('y2', pts[i + 1].y);
      line.setAttribute('stroke', 'rgba(255,255,255,0.42)');
      line.setAttribute('stroke-width', '2');
      line.setAttribute('stroke-dasharray', '7 6');
      svg.appendChild(line);
    }

    dayLessons.forEach((l, idx) => {
      const p = pts[idx];
      const div = document.createElement('div');
      div.className = 'bubble-node';
      div.style.width = `${p.r * 2}px`;
      div.style.height = `${p.r * 2}px`;
      div.style.left = `${p.x - p.r}px`;
      div.style.top = `${p.y - p.r}px`;
      div.innerHTML = `<span class="bubble-num">${String(idx + 1).padStart(2, '0')}</span><span class="bubble-title">${l.subjectName}</span><span class="bubble-meta">${(l.start || '').slice(11, 16)}</span>`;
      div.onclick = () => openModal(l.subjectName, `<p>Время: ${(l.start || '').slice(11, 16)} – ${(l.finish || '').slice(11, 16)}</p><p>Кабинет: ${l.room || '—'}</p><p>Задание: ${l.hw || 'Нет'}</p>`);
      stage.appendChild(div);
    });
  }

  function renderHomeworks() {
    const list = document.getElementById('homeworks-list');
    list.innerHTML = '';
    const filtered = storeData.homeworks.filter((h) => {
      if (hwFilter === 'active') return !h.isDone;
      if (hwFilter === 'done') return h.isDone;
      return true;
    });
    if (filtered.length === 0) {
      list.innerHTML = '<div class="muted">Заданий нет</div>';
      return;
    }
    filtered.forEach((h) => {
      const card = document.createElement('div');
      card.className = 'glass-panel card-item';
      card.innerHTML = `<h4>${h.subjectName}</h4><p class="muted">${h.homework || 'Без текста'}</p><p style="margin-top:8px;font-size:11px;">${h.isDone ? 'Готово' : 'Активно'} · ${h.date}</p>`;
      card.onclick = () => openModal(h.subjectName, `<p>${h.homework || 'Без описания'}</p><p class="muted" style="margin-top:8px;">Дата: ${h.date}</p>`);
      list.appendChild(card);
    });
  }

  function renderHome() {
    const todayKey = window.MySchoolAPI.isoDay(new Date());
    const todayLessons = storeData.lessons.filter((l) => (l.start || '').startsWith(todayKey));
    const activeHw = storeData.homeworks.filter((h) => !h.isDone);
    const nums = storeData.marks.map((m) => Number(m.value)).filter((n) => !Number.isNaN(n) && n > 0);
    const avg = nums.length ? (nums.reduce((a, b) => a + b, 0) / nums.length).toFixed(2) : '—';

    document.getElementById('kpi-lessons').textContent = String(todayLessons.length);
    document.getElementById('kpi-hw').textContent = String(activeHw.length);
    document.getElementById('kpi-avg').textContent = avg;
    document.getElementById('home-status').textContent = todayLessons.length ? `Уроков сегодня: ${todayLessons.length}` : 'Сегодня уроков нет';

    const hwBox = document.getElementById('home-hw-list');
    hwBox.innerHTML = activeHw.slice(0, 4).map((h) => `<div class="list-row"><span>${h.subjectName}</span><span class="muted">${(h.homework || '').slice(0, 28)}</span></div>`).join('') || '<div class="muted">Активных заданий нет</div>';

    const mkBox = document.getElementById('home-marks-list');
    mkBox.innerHTML = storeData.marks.slice(0, 5).map((m) => `<div class="list-row"><span>${m.subjectName}</span><strong>${m.value}</strong></div>`).join('') || '<div class="muted">Оценок нет</div>';
  }

  function renderSettings() {
    const box = document.getElementById('settings-container');
    box.innerHTML = `
      <div class="glass-panel settings-card">
        <h3>Экраны и вид</h3>
        <div class="toggle-line"><span>Вид уроков</span><select id="set-lessons-view"><option value="bubbles" ${cfg.lessonsView === 'bubbles' ? 'selected' : ''}>Пузыри</option><option value="list" ${cfg.lessonsView === 'list' ? 'selected' : ''}>Список</option></select></div>
        <div class="toggle-line"><span>Эффект Liquid Glass</span><input type="checkbox" id="set-glass" ${cfg.effects.liquidGlassEnabled ? 'checked' : ''} /></div>
        <div class="toggle-line"><span>Притягивание звёзд</span><input type="checkbox" id="set-magnet" ${cfg.effects.blackHoleStarsEnabled ? 'checked' : ''} /></div>
      </div>
      <div class="glass-panel settings-card">
        <h3>Погода</h3>
        <div class="toggle-line"><span>Тип</span><select id="set-weather"><option value="off">Выкл</option><option value="snow" ${cfg.weather.type === 'snow' ? 'selected' : ''}>Снег</option><option value="rain" ${cfg.weather.type === 'rain' ? 'selected' : ''}>Дождь</option><option value="sakura" ${cfg.weather.type === 'sakura' ? 'selected' : ''}>Сакура</option></select></div>
      </div>
      <div class="glass-panel settings-card">
        <h3>Сеть и конфиги</h3>
        <div class="toggle-line"><span>Маршрут</span><select id="set-route"><option value="AUTO">Авто</option><option value="VPN_COMPAT" ${cfg.network.routeMode === 'VPN_COMPAT' ? 'selected' : ''}>Совместимость с VPN</option><option value="CUSTOM_PROXY" ${cfg.network.routeMode === 'CUSTOM_PROXY' ? 'selected' : ''}>Свой прокси</option></select></div>
        <input id="set-proxy-host" placeholder="Хост прокси" value="${cfg.network.proxyHost || ''}" />
        <button id="btn-export-cfg" class="btn-secondary">Скопировать конфиг JSON</button>
      </div>
    `;
    document.getElementById('set-lessons-view').onchange = (e) => { cfg.lessonsView = e.target.value; saveCfg(); renderLessons(); };
    document.getElementById('set-glass').onchange = (e) => { cfg.effects.liquidGlassEnabled = e.target.checked; applyBodyClasses(); saveCfg(); };
    document.getElementById('set-magnet').onchange = (e) => { cfg.effects.blackHoleStarsEnabled = e.target.checked; saveCfg(); };
    document.getElementById('set-weather').onchange = (e) => { cfg.weather.type = e.target.value; saveCfg(); };
    document.getElementById('set-route').onchange = (e) => { cfg.network.routeMode = e.target.value; window.myschool.setProxy(cfg.network); saveCfg(); };
    document.getElementById('set-proxy-host').onchange = (e) => { cfg.network.proxyHost = e.target.value; window.myschool.setProxy(cfg.network); saveCfg(); };
    document.getElementById('btn-export-cfg').onclick = () => {
      navigator.clipboard.writeText(JSON.stringify(cfg, null, 2));
      openModal('Конфиг JSON', '<p>Текущие настройки скопированы в буфер обмена.</p>');
    };
  }

  function saveCfg() {
    window.myschool.writeStore('config', cfg);
  }

  function startWeatherLoop() {
    const canvas = document.getElementById('weather-canvas');
    const ctx = canvas.getContext('2d');
    const drops = Array.from({ length: 55 }, () => ({ x: Math.random(), y: Math.random(), vy: 0.002 + Math.random() * 0.004 }));
    function resize() { canvas.width = window.innerWidth; canvas.height = window.innerHeight; }
    resize();
    window.addEventListener('resize', resize);
    function tick() {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      if (cfg.weather.type !== 'off') {
        ctx.fillStyle = cfg.weather.type === 'sakura' ? 'rgba(255,220,235,0.75)' : 'rgba(255,255,255,0.72)';
        for (const d of drops) {
          d.y = (d.y + d.vy * (cfg.weather.type === 'rain' ? 3 : 1)) % 1.02;
          const x = d.x * canvas.width, y = d.y * canvas.height;
          if (cfg.weather.type === 'rain') {
            ctx.fillRect(x, y, 1.2, 14);
          } else {
            ctx.beginPath();
            ctx.arc(x, y, 2.5, 0, Math.PI * 2);
            ctx.fill();
          }
        }
      }
      requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }

  async function enterApp(auth) {
    sessionAuth = auth;
    await window.myschool.writeStore('auth', auth);
    showView('view-loading');
    let dots = 0;
    const dotTimer = setInterval(() => {
      dots = (dots + 1) % 4;
      document.getElementById('loading-dots').textContent = '.'.repeat(dots);
    }, 350);
    document.getElementById('loading-fact').textContent = FACTS[Math.floor(Math.random() * FACTS.length)];
    document.getElementById('loading-bar').style.width = '45%';

    try {
      if (auth.demo) {
        storeData = window.MySchoolAPI.buildDemoData();
      } else {
        storeData = await window.MySchoolAPI.fetchLiveData(auth);
      }
      await window.myschool.writeStore('cache', storeData);
      document.getElementById('offline-badge').classList.add('hidden');
    } catch {
      const cached = await window.myschool.readStore('cache');
      if (cached) {
        storeData = cached;
        document.getElementById('offline-badge').classList.remove('hidden');
      } else {
        storeData = window.MySchoolAPI.buildDemoData();
      }
    }

    document.getElementById('loading-bar').style.width = '100%';
    clearInterval(dotTimer);
    showView('view-main');
    renderWeekBar();
    renderLessons();
    renderHomeworks();
    renderHome();
    renderSettings();
    if (!solarHandle) {
      solarHandle = window.Solar3D.mountSolar3D(
        document.getElementById('solar-canvas'),
        document.getElementById('solar-hud'),
        () => storeData.marks,
        () => cfg
      );
      document.getElementById('solar-zoom-in').onclick = () => solarHandle.zoomIn();
      document.getElementById('solar-zoom-out').onclick = () => solarHandle.zoomOut();
      document.getElementById('solar-reset').onclick = () => solarHandle.reset();
    }
  }

  // Wire controls
  document.getElementById('btn-min').onclick = () => window.myschool.minimize();
  document.getElementById('btn-max').onclick = () => window.myschool.maximize();
  document.getElementById('btn-close').onclick = () => window.myschool.close();
  document.getElementById('btn-sync').onclick = () => sessionAuth && enterApp(sessionAuth);
  document.getElementById('btn-logout').onclick = async () => {
    sessionAuth = null;
    await window.myschool.writeStore('auth', null);
    showView('view-login');
  };

  document.getElementById('login-demo').onclick = () => enterApp({ demo: true, diary: 'mes', token: 'demo' });
  document.getElementById('login-token').onclick = () => {
    const t = document.getElementById('token-input').value.trim();
    if (t) enterApp({ demo: false, diary: 'mosreg', token: t });
  };
  document.getElementById('login-mosreg').onclick = async () => {
    const res = await window.myschool.openOAuth('mosreg');
    if (res && res.ok && (res.token || res.code)) enterApp({ demo: false, diary: 'mosreg', token: res.token || res.code });
  };
  document.getElementById('login-mes').onclick = async () => {
    const res = await window.myschool.openOAuth('mes');
    if (res && res.ok && (res.token || res.code)) enterApp({ demo: false, diary: 'mes', token: res.token || res.code });
  };

  document.getElementById('week-prev').onclick = () => {
    selectedDate = new Date(selectedDate.getTime() - 7 * 86400000);
    renderWeekBar(); renderLessons();
  };
  document.getElementById('week-next').onclick = () => {
    selectedDate = new Date(selectedDate.getTime() + 7 * 86400000);
    renderWeekBar(); renderLessons();
  };

  document.querySelectorAll('.nav-item[data-tab]').forEach((btn) => {
    btn.onclick = () => {
      document.querySelectorAll('.nav-item[data-tab]').forEach((b) => b.classList.remove('active'));
      document.querySelectorAll('.tab-pane').forEach((p) => p.classList.remove('active'));
      btn.classList.add('active');
      document.getElementById(`tab-${btn.dataset.tab}`).classList.add('active');
      if (btn.dataset.tab === 'lessons') renderLessons();
    };
  });

  document.querySelectorAll('.hw-filter').forEach((btn) => {
    btn.onclick = () => {
      document.querySelectorAll('.hw-filter').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      hwFilter = btn.dataset.filter;
      renderHomeworks();
    };
  });

  document.querySelectorAll('.kpi-card[data-jump]').forEach((card) => {
    card.onclick = () => {
      const target = card.dataset.jump;
      const btn = document.querySelector(`.nav-item[data-tab="${target}"]`);
      if (btn) btn.click();
    };
  });

  (async function init() {
    const savedCfg = await window.myschool.readStore('config');
    if (savedCfg) cfg = Object.assign({}, DEFAULT_CFG, savedCfg);
    applyBodyClasses();
    startWeatherLoop();
    const savedAuth = await window.myschool.readStore('auth');
    if (savedAuth && savedAuth.token) {
      enterApp(savedAuth);
    } else {
      showView('view-login');
    }
  })();
})();
