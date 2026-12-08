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
    'Кэш сохраняется локально и открывается без интернета',
    'Нажмите Ctrl+K для быстрого поиска по всему дневнику',
    'В 3D-оценках Солнце перекрывает планеты за ним'
  ];

  const DEFAULT_BELLS = [
    { num: 1, start: '08:30', end: '09:15' },
    { num: 2, start: '09:25', end: '10:10' },
    { num: 3, start: '10:30', end: '11:15' },
    { num: 4, start: '11:35', end: '12:20' },
    { num: 5, start: '12:30', end: '13:15' },
    { num: 6, start: '13:25', end: '14:10' }
  ];

  const DEFAULT_CFG = {
    lessonsView: 'bubbles',
    showMascot: true,
    minimizeToTray: false,
    performance: 'AUTO',
    effects: { liquidGlassEnabled: true, animationsEnabled: true, blackHoleStarsEnabled: true },
    weather: { type: 'off', count: 48, speed: 1.0, size: 1.0, brightness: 0.78 },
    network: { routeMode: 'AUTO', proxyHost: '', proxyPort: 8080, proxyIsSocks: false, bgSyncMinutes: 5 }
  };

  let cfg = JSON.parse(JSON.stringify(DEFAULT_CFG));
  let notesMap = {};
  let bells = JSON.parse(JSON.stringify(DEFAULT_BELLS));
  let sessionAuth = null;
  let loginDiary = 'mosreg';
  let storeData = { profile: {}, lessons: [], homeworks: [], marks: [], subjectMarks: [], holidays: [] };
  let selectedDate = new Date();
  let selectedLessonId = null;
  let hwFilter = 'all';
  let hwSearch = '';
  let activeSettingsCat = 'appearance';
  let solarHandle = null;
  let bgTimer = null;

  // Focus timer state
  let focusPresetMin = 25;
  let focusRemainingSec = 25 * 60;
  let focusRunning = false;
  let focusLinkedTitle = 'Свободная фокус-сессия';

  function renderDotClock(el, text, step = 6) {
    if (!el) return;
    const cols = [];
    for (const ch of text) cols.push(DOT_DIGITS[ch] || DOT_DIGITS[':']);
    const totalCols = cols.reduce((s, g) => s + g[0].length, 0) + Math.max(0, cols.length - 1);
    const rOn = step * 0.40, rOff = step * 0.18;
    const w = totalCols * step, h = 7 * step;
    let circles = '';
    let xOff = 0;
    for (const g of cols) {
      for (let r = 0; r < 7; r++) {
        for (let c = 0; c < g[r].length; c++) {
          const on = g[r][c] === '1';
          circles += `<circle cx="${(xOff + c + 0.5) * step}" cy="${(r + 0.5) * step}" r="${on ? rOn : rOff}" fill="${on ? '#fff' : 'rgba(255,255,255,0.13)'}"/>`;
        }
      }
      xOff += g[0].length + 1;
    }
    el.innerHTML = `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${circles}</svg>`;
  }

  function updateClocks() {
    const now = new Date();
    const t = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
    renderDotClock(document.getElementById('login-clock'), t, 5);
    renderDotClock(document.getElementById('loading-clock'), t, 6);
    renderDotClock(document.getElementById('home-clock'), t, 6);

    const mm = String(Math.floor(focusRemainingSec / 60)).padStart(2, '0');
    const ss = String(focusRemainingSec % 60).padStart(2, '0');
    renderDotClock(document.getElementById('focus-clock'), `${mm}:${ss}`, 8);
    const mini = document.getElementById('btn-focus-mini');
    if (mini) {
      mini.classList.toggle('hidden', !focusRunning);
      mini.textContent = `${mm}:${ss}`;
    }

    const bellEl = document.getElementById('home-bell-status');
    if (bellEl) bellEl.textContent = computeBellLabel(now);
  }

  function parseMin(hhmm) {
    const p = String(hhmm || '').split(':');
    return p.length === 2 ? Number(p[0]) * 60 + Number(p[1]) : null;
  }

  function computeBellLabel(now) {
    const mins = now.getHours() * 60 + now.getMinutes();
    for (let i = 0; i < bells.length; i++) {
      const s = parseMin(bells[i].start), e = parseMin(bells[i].end);
      if (s == null || e == null) continue;
      if (mins >= s && mins < e) return `Урок ${bells[i].num} · до звонка ${Math.max(1, e - mins)} мин`;
      const next = bells[i + 1];
      if (next) {
        const ns = parseMin(next.start);
        if (ns != null && mins >= e && mins < ns) return `Перемена · до урока ${next.num} — ${Math.max(1, ns - mins)} мин`;
      }
    }
    return 'Учебные звонки на сегодня завершены';
  }

  setInterval(() => {
    if (focusRunning && focusRemainingSec > 0) {
      focusRemainingSec--;
      if (focusRemainingSec === 0) {
        focusRunning = false;
        document.getElementById('focus-toggle').textContent = 'Старт';
        window.myschool.notify('Фокус-таймер', 'Сессия завершена');
      }
    }
    updateClocks();
  }, 1000);

  function showView(id) {
    document.querySelectorAll('.view').forEach((v) => v.classList.remove('active'));
    document.getElementById(id).classList.add('active');
  }

  function switchTab(tab) {
    document.querySelectorAll('.nav-item[data-tab]').forEach((b) => b.classList.toggle('active', b.dataset.tab === tab));
    document.querySelectorAll('.tab-pane').forEach((p) => p.classList.toggle('active', p.id === `tab-${tab}`));
    if (tab === 'lessons') setTimeout(renderLessons, 30);
    if (tab === 'marks') setTimeout(() => window.dispatchEvent(new Event('resize')), 40);
  }

  function openModal(title, html) {
    document.getElementById('modal-title').textContent = title;
    document.getElementById('modal-body').innerHTML = html;
    document.getElementById('detail-modal').classList.remove('hidden');
  }
  document.getElementById('modal-close').onclick = () => document.getElementById('detail-modal').classList.add('hidden');

  function isWeekendOrHoliday(date) {
    const key = window.MySchoolAPI.isoDay(date);
    const hol = (storeData.holidays || []).find((h) => h.date === key);
    if (hol) return { red: true, label: hol.title || 'Каникулы' };
    const dow = date.getDay();
    if (dow === 0 || dow === 6) return { red: true, label: 'Выходной день' };
    return { red: false, label: '' };
  }

  function renderHome() {
    const today = new Date();
    const todayKey = window.MySchoolAPI.isoDay(today);
    document.getElementById('home-date-label').textContent = todayKey;

    const todayLessons = storeData.lessons.filter((l) => (l.start || '').startsWith(todayKey));
    const activeHw = storeData.homeworks.filter((h) => !h.isDone);
    const nums = storeData.marks.map((m) => Number(m.value)).filter((n) => !Number.isNaN(n) && n > 0);
    const avg = nums.length ? (nums.reduce((a, b) => a + b, 0) / nums.length).toFixed(2) : '—';

    document.getElementById('kpi-lessons').textContent = String(todayLessons.length);
    document.getElementById('kpi-hw').textContent = String(activeHw.length);
    document.getElementById('kpi-avg').textContent = avg;

    const tl = document.getElementById('home-timeline');
    tl.innerHTML = todayLessons.length
      ? todayLessons.map((l, i) => `<div class="timeline-row"><span class="mono muted">${String(i + 1).padStart(2, '0')}</span><strong>${l.subjectName}</strong><span class="mono muted">${(l.start || '').slice(11, 16)}–${(l.finish || '').slice(11, 16)}</span><span class="muted">каб. ${l.room || '—'}</span></div>`).join('')
      : '<div class="muted">На сегодня уроков нет</div>';

    document.getElementById('home-hw-list').innerHTML = activeHw.slice(0, 4).map((h) => `<div class="list-row"><span>${h.subjectName}</span><span class="muted">${(h.homework || '').slice(0, 32)}</span></div>`).join('') || '<div class="muted">Активных заданий нет</div>';
    document.getElementById('home-marks-list').innerHTML = storeData.marks.slice(0, 5).map((m) => `<div class="list-row"><span>${m.subjectName}</span><strong class="mono">${m.value}</strong></div>`).join('') || '<div class="muted">Оценок нет</div>';

    const hol = (storeData.holidays || [])[0];
    const holCard = document.getElementById('home-holiday-card');
    if (hol) {
      holCard.classList.remove('hidden');
      document.getElementById('home-holiday-text').textContent = `${hol.title} · ${hol.date}`;
    } else {
      holCard.classList.add('hidden');
    }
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
      const st = isWeekendOrHoliday(d);
      const btn = document.createElement('button');
      btn.className = `day-pill ${key === selKey ? 'active' : ''} ${st.red ? 'red-day' : ''}`;
      btn.innerHTML = `<span class="day-num">${d.getDate()}</span><span class="day-name">${names[i]}</span>`;
      btn.onclick = () => { selectedDate = d; renderWeekBar(); renderLessons(); };
      container.appendChild(btn);
    }
  }

  function selectLessonInspector(l) {
    selectedLessonId = l.id;
    document.getElementById('inspector-title').textContent = l.subjectName;
    document.getElementById('inspector-time').textContent = `${(l.start || '').slice(11, 16)}–${(l.finish || '').slice(11, 16)}`;
    document.getElementById('inspector-meta').textContent = `Кабинет ${l.room || '—'}${l.teacher ? ' · ' + l.teacher : ''}`;
    document.getElementById('inspector-details').innerHTML = `
      <div><strong>Оценка:</strong> ${l.mark || '—'}</div>
      <div><strong>Задание:</strong> ${l.hw || 'Не указано'}</div>
    `;
    const noteKey = `lesson:${l.subjectId || l.id}`;
    const ta = document.getElementById('inspector-note-input');
    ta.value = notesMap[noteKey] || '';
    ta.oninput = () => {
      notesMap[noteKey] = ta.value;
      window.myschool.writeStore('notes', notesMap);
    };
  }

  function renderLessons() {
    const stage = document.getElementById('lessons-stage');
    stage.innerHTML = '';
    const key = window.MySchoolAPI.isoDay(selectedDate);
    const dayLessons = storeData.lessons.filter((l) => (l.start || '').startsWith(key));

    if (dayLessons.length === 0) {
      const st = isWeekendOrHoliday(selectedDate);
      stage.innerHTML = `<div style="height:100%;display:flex;align-items:center;justify-content:center;flex-direction:column;gap:6px;"><div style="font-size:18px;font-weight:600;color:${st.red ? '#e55353' : '#fff'}">${st.red ? st.label : 'Занятий нет'}</div><div class="muted mono">${key}</div></div>`;
      return;
    }

    if (cfg.lessonsView === 'list') {
      const wrap = document.createElement('div');
      wrap.style.cssText = 'padding:14px;display:flex;flex-direction:column;gap:8px;';
      dayLessons.forEach((l, idx) => {
        const card = document.createElement('div');
        card.className = 'surface-card';
        card.style.cssText = 'padding:12px 14px;cursor:pointer;display:flex;justify-content:space-between;align-items:center;';
        card.innerHTML = `<div><strong>${String(idx + 1).padStart(2, '0')} · ${l.subjectName}</strong><div class="muted">${(l.start || '').slice(11, 16)}–${(l.finish || '').slice(11, 16)} · каб. ${l.room || '—'}</div></div><span class="mono">${l.mark || ''}</span>`;
        card.onclick = () => selectLessonInspector(l);
        wrap.appendChild(card);
      });
      stage.appendChild(wrap);
      return;
    }

    const rect = stage.getBoundingClientRect();
    const W = Math.max(480, rect.width || 620);
    const H = Math.max(380, rect.height || 440);

    const pts = dayLessons.map((_, idx) => {
      const t = dayLessons.length === 1 ? 0.5 : idx / (dayLessons.length - 1);
      const lane = idx % 2 === 0 ? 0.30 : 0.68;
      const jitter = ((idx * 37) % 10 - 5) * 0.015;
      return {
        x: W * (lane + jitter),
        y: H * (0.16 + t * 0.68),
        r: idx === 0 ? 54 : 46
      };
    });

    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('width', W); svg.setAttribute('height', H);
    svg.style.cssText = 'position:absolute;inset:0;pointer-events:none;';
    for (let i = 0; i < pts.length - 1; i++) {
      const a = pts[i], b = pts[i + 1];
      const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
      const midY = (a.y + b.y) * 0.5;
      path.setAttribute('d', `M ${a.x} ${a.y} C ${a.x} ${midY}, ${b.x} ${midY}, ${b.x} ${b.y}`);
      path.setAttribute('fill', 'none');
      path.setAttribute('stroke', 'rgba(255,255,255,0.34)');
      path.setAttribute('stroke-width', '1.6');
      path.setAttribute('stroke-dasharray', '6 5');
      svg.appendChild(path);
    }
    stage.appendChild(svg);

    dayLessons.forEach((l, idx) => {
      const p = pts[idx];
      const div = document.createElement('div');
      div.className = `bubble-node ${l.id === selectedLessonId ? 'selected' : ''}`;
      div.style.cssText = `width:${p.r * 2}px;height:${p.r * 2}px;left:${p.x - p.r}px;top:${p.y - p.r}px;`;
      div.innerHTML = `<span class="bubble-num">${String(idx + 1).padStart(2, '0')}</span><span class="bubble-title">${l.subjectName}</span><span class="bubble-meta">${(l.start || '').slice(11, 16)}</span>`;
      div.onclick = () => { selectLessonInspector(l); renderLessons(); };
      stage.appendChild(div);
    });
  }

  function renderHomeworks() {
    const list = document.getElementById('homeworks-list');
    list.innerHTML = '';
    const q = hwSearch.trim().toLowerCase();
    const filtered = storeData.homeworks.filter((h) => {
      if (hwFilter === 'active' && h.isDone) return false;
      if (hwFilter === 'done' && !h.isDone) return false;
      if (q && !h.subjectName.toLowerCase().includes(q) && !(h.homework || '').toLowerCase().includes(q)) return false;
      return true;
    });
    if (filtered.length === 0) {
      list.innerHTML = '<div class="muted">Заданий нет</div>';
      return;
    }
    filtered.forEach((h) => {
      const card = document.createElement('div');
      card.className = `surface-card hw-card ${h.isDone ? 'done' : ''}`;
      card.innerHTML = `
        <div class="hw-top">
          <strong>${h.subjectName}</strong>
          <span class="badge">${h.isDone ? 'Готово' : 'Активно'}</span>
        </div>
        <div class="muted">${h.homework || 'Без описания'}</div>
        <div class="hw-actions">
          <span class="mono muted">${h.date}</span>
          <div style="display:flex;gap:6px;">
            <button class="pill-btn btn-hw-focus">В фокус</button>
            <button class="pill-btn btn-hw-toggle">${h.isDone ? 'Вернуть' : 'Сделано'}</button>
          </div>
        </div>
      `;
      card.querySelector('.btn-hw-focus').onclick = () => {
        focusLinkedTitle = `${h.subjectName}: ${(h.homework || '').slice(0, 40)}`;
        document.getElementById('focus-linked').textContent = focusLinkedTitle;
        switchTab('focus');
      };
      card.querySelector('.btn-hw-toggle').onclick = async () => {
        const next = !h.isDone;
        h.isDone = next;
        renderHomeworks(); renderHome();
        await window.MySchoolAPI.toggleHomeworkDone(sessionAuth, h.id, next);
      };
      list.appendChild(card);
    });
  }

  function calcNeeded(marks, targetAvg, addVal, weight) {
    let sum = 0, wSum = 0;
    marks.forEach((m) => { sum += m.value * (m.weight || 1); wSum += (m.weight || 1); });
    if (wSum > 0 && sum / wSum >= targetAvg) return 0;
    if (addVal <= targetAvg) return null;
    for (let n = 1; n <= 30; n++) {
      if ((sum + n * weight * addVal) / (wSum + n * weight) >= targetAvg) return n;
    }
    return null;
  }

  function renderSubjectsAndDates() {
    const box = document.getElementById('marks-subjects-list');
    box.innerHTML = '';
    const subjects = storeData.subjectMarks || [];
    subjects.forEach((s) => {
      const simMarks = s.marks.map((m) => ({ value: m.value, weight: m.weight || 1 }));
      let goal = 4.5, addWeight = 1;
      const card = document.createElement('div');
      card.className = 'surface-card subj-card';

      const redraw = () => {
        let sum = 0, wSum = 0;
        simMarks.forEach((m) => { sum += m.value * m.weight; wSum += m.weight; });
        const curAvg = wSum ? (sum / wSum).toFixed(2) : '—';
        const needed = calcNeeded(simMarks, goal, goal >= 4 ? 5 : 4, addWeight);
        const hint = needed === 0 ? `Цель ${goal} достигнута` : (needed != null ? `До ${goal}: ещё ${needed}×«${goal >= 4 ? 5 : 4}» (×${addWeight})` : '—');
        card.innerHTML = `
          <div class="panel-head" style="margin:0;">
            <strong>${s.subjectName}</strong>
            <span class="mono" style="font-size:15px;font-weight:600;">${curAvg}</span>
          </div>
          <div class="mark-chips">
            ${simMarks.map((m, idx) => `<span class="mark-chip" data-rm="${idx}" title="Нажмите, чтобы убрать">${m.value}${m.weight > 1 ? '×' + m.weight : ''}</span>`).join('')}
            <button class="pill-btn" data-add="5">+5</button>
            <button class="pill-btn" data-add="4">+4</button>
          </div>
          <div class="calc-bar">
            <span class="muted" style="flex:1;">${hint}</span>
            <button class="pill-btn ${goal === 4.5 ? 'active' : ''}" data-goal="4.5">4.5</button>
            <button class="pill-btn ${goal === 4.0 ? 'active' : ''}" data-goal="4.0">4.0</button>
            <button class="pill-btn ${addWeight === 2 ? 'active' : ''}" data-w="2">×2</button>
          </div>
        `;
        card.querySelectorAll('[data-rm]').forEach((el) => {
          el.onclick = () => { simMarks.splice(Number(el.dataset.rm), 1); redraw(); };
        });
        card.querySelectorAll('[data-add]').forEach((el) => {
          el.onclick = () => { simMarks.push({ value: Number(el.dataset.add), weight: addWeight }); redraw(); };
        });
        card.querySelectorAll('[data-goal]').forEach((el) => {
          el.onclick = () => { goal = Number(el.dataset.goal); redraw(); };
        });
        card.querySelector('[data-w]').onclick = () => { addWeight = addWeight === 1 ? 2 : 1; redraw(); };
      };
      redraw();
      box.appendChild(card);
    });

    const datesBox = document.getElementById('marks-dates-list');
    datesBox.innerHTML = (storeData.marks || []).map((m) => `
      <div class="surface-card" style="padding:12px 14px;display:flex;justify-content:space-between;align-items:center;">
        <div><strong>${m.subjectName}</strong><div class="muted">${m.comment || 'Оценка'} · ${m.date}</div></div>
        <span class="mono" style="font-size:16px;font-weight:600;">${m.value}</span>
      </div>
    `).join('') || '<div class="muted">Оценок пока нет</div>';
  }

  function renderProfileAndBells() {
    const prof = storeData.profile || {};
    document.getElementById('profile-summary').innerHTML = `
      <div><strong>Ученик:</strong> ${prof.name || '—'}</div>
      <div><strong>Класс:</strong> ${prof.className || '—'}</div>
      <div><strong>Школа:</strong> ${prof.school || '—'}</div>
      <div class="muted">Уроков в кэше: ${storeData.lessons.length} · Заданий: ${storeData.homeworks.length} · Оценок: ${storeData.marks.length}</div>
    `;
    const editor = document.getElementById('bells-editor');
    editor.innerHTML = bells.map((b, i) => `
      <div class="bell-row">
        <span class="mono muted">Урок ${b.num}</span>
        <input class="bell-start" data-i="${i}" value="${b.start}" />
        <input class="bell-end" data-i="${i}" value="${b.end}" />
      </div>
    `).join('');
  }

  function renderSettingsDetail() {
    const box = document.getElementById('settings-detail');
    if (activeSettingsCat === 'appearance') {
      box.innerHTML = `
        <h3>Вид и маскот</h3>
        <div class="setting-row"><span>Режим уроков</span><div class="segmented segmented-sm"><button class="seg-btn ${cfg.lessonsView === 'bubbles' ? 'active' : ''}" data-lv="bubbles">Пузыри</button><button class="seg-btn ${cfg.lessonsView === 'list' ? 'active' : ''}" data-lv="list">Список</button></div></div>
        <div class="setting-row"><span>Маскот Люм в боковой панели</span><label class="switch"><input type="checkbox" id="s-mascot" ${cfg.showMascot ? 'checked' : ''}><span class="switch-track"></span></label></div>
        <div class="setting-row"><span>Сворачивать в трей при закрытии</span><label class="switch"><input type="checkbox" id="s-tray" ${cfg.minimizeToTray ? 'checked' : ''}><span class="switch-track"></span></label></div>
      `;
      box.querySelectorAll('[data-lv]').forEach((b) => { b.onclick = () => { cfg.lessonsView = b.dataset.lv; saveCfg(); renderSettingsDetail(); renderLessons(); }; });
      document.getElementById('s-mascot').onchange = (e) => { cfg.showMascot = e.target.checked; document.getElementById('sidebar-mascot-card').classList.toggle('hidden', !cfg.showMascot); saveCfg(); };
      document.getElementById('s-tray').onchange = (e) => { cfg.minimizeToTray = e.target.checked; saveCfg(); };
    } else if (activeSettingsCat === 'effects') {
      box.innerHTML = `
        <h3>Эффекты и производительность</h3>
        <div class="setting-row"><span>Эффект Liquid Glass</span><label class="switch"><input type="checkbox" id="s-glass" ${cfg.effects.liquidGlassEnabled ? 'checked' : ''}><span class="switch-track"></span></label></div>
        <div class="setting-row"><span>Анимации интерфейса</span><label class="switch"><input type="checkbox" id="s-anim" ${cfg.effects.animationsEnabled ? 'checked' : ''}><span class="switch-track"></span></label></div>
        <div class="setting-row"><span>Притягивание звёзд в 3D-оценках</span><label class="switch"><input type="checkbox" id="s-bh" ${cfg.effects.blackHoleStarsEnabled ? 'checked' : ''}><span class="switch-track"></span></label></div>
        <div class="setting-row"><span>Профиль производительности</span><div class="segmented segmented-sm"><button class="seg-btn ${cfg.performance === 'AUTO' ? 'active' : ''}" data-pf="AUTO">Авто</button><button class="seg-btn ${cfg.performance === 'HIGH' ? 'active' : ''}" data-pf="HIGH">Макс</button><button class="seg-btn ${cfg.performance === 'ECO' ? 'active' : ''}" data-pf="ECO">Эко</button></div></div>
      `;
      document.getElementById('s-glass').onchange = (e) => { cfg.effects.liquidGlassEnabled = e.target.checked; document.body.classList.toggle('glass-on', e.target.checked); saveCfg(); };
      document.getElementById('s-anim').onchange = (e) => { cfg.effects.animationsEnabled = e.target.checked; saveCfg(); };
      document.getElementById('s-bh').onchange = (e) => { cfg.effects.blackHoleStarsEnabled = e.target.checked; saveCfg(); };
      box.querySelectorAll('[data-pf]').forEach((b) => { b.onclick = () => { cfg.performance = b.dataset.pf; saveCfg(); renderSettingsDetail(); }; });
    } else if (activeSettingsCat === 'weather') {
      box.innerHTML = `
        <h3>Погода поверх интерфейса</h3>
        <div class="setting-row"><span>Тип частиц</span><div class="segmented segmented-sm">${[['off', 'Выкл'], ['snow', 'Снег'], ['rain', 'Дождь'], ['sakura', 'Сакура']].map(([k, l]) => `<button class="seg-btn ${cfg.weather.type === k ? 'active' : ''}" data-wt="${k}">${l}</button>`).join('')}</div></div>
        <div class="setting-row"><span>Количество (${cfg.weather.count})</span><input type="range" id="w-cnt" min="10" max="120" value="${cfg.weather.count}"></div>
        <div class="setting-row"><span>Скорость (${cfg.weather.speed.toFixed(1)}×)</span><input type="range" id="w-spd" min="0.3" max="2.5" step="0.1" value="${cfg.weather.speed}"></div>
      `;
      box.querySelectorAll('[data-wt]').forEach((b) => { b.onclick = () => { cfg.weather.type = b.dataset.wt; saveCfg(); renderSettingsDetail(); }; });
      document.getElementById('w-cnt').oninput = (e) => { cfg.weather.count = Number(e.target.value); saveCfg(); renderSettingsDetail(); };
      document.getElementById('w-spd').oninput = (e) => { cfg.weather.speed = Number(e.target.value); saveCfg(); renderSettingsDetail(); };
    } else if (activeSettingsCat === 'network') {
      box.innerHTML = `
        <h3>Сеть, VPN и фоновая синхронизация</h3>
        <div class="setting-row"><span>Маршрут</span><div class="segmented segmented-sm">${[['AUTO', 'Авто'], ['VPN_COMPAT', 'VPN'], ['CUSTOM_PROXY', 'Прокси']].map(([k, l]) => `<button class="seg-btn ${cfg.network.routeMode === k ? 'active' : ''}" data-rt="${k}">${l}</button>`).join('')}</div></div>
        <div class="setting-row"><span>Хост прокси</span><input id="n-host" value="${cfg.network.proxyHost || ''}" placeholder="127.0.0.1"></div>
        <div class="setting-row"><span>Порт прокси</span><input id="n-port" type="number" value="${cfg.network.proxyPort || 8080}" style="width:110px;"></div>
        <div class="setting-row"><span>Интервал фоновой проверки (${cfg.network.bgSyncMinutes} мин)</span><input type="range" id="n-bg" min="2" max="30" value="${cfg.network.bgSyncMinutes}"></div>
      `;
      box.querySelectorAll('[data-rt]').forEach((b) => { b.onclick = () => { cfg.network.routeMode = b.dataset.rt; window.myschool.setProxy(cfg.network); saveCfg(); renderSettingsDetail(); }; });
      document.getElementById('n-host').onchange = (e) => { cfg.network.proxyHost = e.target.value; window.myschool.setProxy(cfg.network); saveCfg(); };
      document.getElementById('n-port').onchange = (e) => { cfg.network.proxyPort = Number(e.target.value) || 8080; window.myschool.setProxy(cfg.network); saveCfg(); };
      document.getElementById('n-bg').oninput = (e) => { cfg.network.bgSyncMinutes = Number(e.target.value); saveCfg(); restartBgSync(); renderSettingsDetail(); };
    } else {
      box.innerHTML = `
        <h3>Конфиги JSON и горячие клавиши</h3>
        <div class="btn-row" style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="c-export" class="btn-secondary">Скопировать JSON</button>
          <button id="c-import" class="btn-secondary">Применить JSON из поля</button>
          <button id="c-reset" class="btn-secondary">Сбросить настройки</button>
        </div>
        <textarea id="c-json" rows="6" class="mono" placeholder="Вставьте JSON конфига...">${JSON.stringify(cfg, null, 2)}</textarea>
        <div class="muted">Горячие клавиши: Ctrl+K — быстрый поиск · 1–6 — переключение вкладок</div>
      `;
      document.getElementById('c-export').onclick = () => { navigator.clipboard.writeText(JSON.stringify(cfg, null, 2)); openModal('Конфиг JSON', '<p>Скопировано в буфер обмена.</p>'); };
      document.getElementById('c-import').onclick = () => {
        try {
          const parsed = JSON.parse(document.getElementById('c-json').value);
          cfg = Object.assign({}, DEFAULT_CFG, parsed);
          saveCfg(); applyClasses(); renderSettingsDetail();
          openModal('Конфиг применён', '<p>Настройки обновлены.</p>');
        } catch { openModal('Ошибка JSON', '<p>Проверьте корректность формата JSON.</p>'); }
      };
      document.getElementById('c-reset').onclick = () => { cfg = JSON.parse(JSON.stringify(DEFAULT_CFG)); saveCfg(); applyClasses(); renderSettingsDetail(); };
    }
  }

  function saveCfg() { window.myschool.writeStore('config', cfg); }
  function applyClasses() {
    document.body.classList.toggle('glass-on', Boolean(cfg.effects.liquidGlassEnabled));
    document.getElementById('sidebar-mascot-card').classList.toggle('hidden', !cfg.showMascot);
  }

  function startWeatherLoop() {
    const canvas = document.getElementById('weather-canvas');
    const ctx = canvas.getContext('2d');
    const drops = Array.from({ length: 120 }, () => ({ x: Math.random(), y: Math.random(), vy: 0.002 + Math.random() * 0.004 }));
    const resize = () => { canvas.width = window.innerWidth; canvas.height = window.innerHeight; };
    resize();
    window.addEventListener('resize', resize);
    const tick = () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      if (cfg.weather.type !== 'off' && cfg.effects.animationsEnabled && cfg.performance !== 'ECO') {
        const cap = Math.min(drops.length, cfg.weather.count || 48);
        ctx.fillStyle = cfg.weather.type === 'sakura' ? 'rgba(255,220,235,0.72)' : 'rgba(255,255,255,0.68)';
        for (let i = 0; i < cap; i++) {
          const d = drops[i];
          d.y = (d.y + d.vy * (cfg.weather.speed || 1) * (cfg.weather.type === 'rain' ? 3 : 1)) % 1.02;
          const x = d.x * canvas.width, y = d.y * canvas.height;
          if (cfg.weather.type === 'rain') ctx.fillRect(x, y, 1.2, 13);
          else { ctx.beginPath(); ctx.arc(x, y, 2.2, 0, Math.PI * 2); ctx.fill(); }
        }
      }
      requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }

  function restartBgSync() {
    if (bgTimer) clearInterval(bgTimer);
    if (!sessionAuth || sessionAuth.demo) return;
    const ms = Math.max(2, cfg.network.bgSyncMinutes || 5) * 60000;
    bgTimer = setInterval(async () => {
      try {
        const fresh = await window.MySchoolAPI.fetchLiveData(sessionAuth);
        if (fresh.marks.length > storeData.marks.length) {
          window.myschool.notify('Новые оценки', `Получено оценок: ${fresh.marks.length - storeData.marks.length}`);
        }
        storeData = fresh;
        await window.myschool.writeStore('cache', storeData);
        renderHome(); renderLessons(); renderHomeworks(); renderSubjectsAndDates();
        const now = new Date();
        document.getElementById('sync-status').textContent = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
      } catch {}
    }, ms);
  }

  function openCmdPalette() {
    const pal = document.getElementById('cmd-palette');
    const inp = document.getElementById('cmd-input');
    pal.classList.remove('hidden');
    inp.value = '';
    inp.focus();
    renderCmdResults('');
  }
  function closeCmdPalette() { document.getElementById('cmd-palette').classList.add('hidden'); }
  function renderCmdResults(q) {
    const box = document.getElementById('cmd-results');
    const s = q.trim().toLowerCase();
    const hits = [];
    [['home', 'Главная'], ['lessons', 'Уроки'], ['homeworks', 'Задания'], ['marks', 'Оценки 3D'], ['focus', 'Фокус и профиль'], ['settings', 'Настройки']].forEach(([tab, name]) => {
      if (!s || name.toLowerCase().includes(s)) hits.push({ title: name, meta: 'Раздел', run: () => switchTab(tab) });
    });
    storeData.homeworks.forEach((h) => {
      if (!s || h.subjectName.toLowerCase().includes(s) || (h.homework || '').toLowerCase().includes(s)) {
        hits.push({ title: h.subjectName, meta: (h.homework || '').slice(0, 44), run: () => switchTab('homeworks') });
      }
    });
    storeData.subjectMarks.forEach((sm) => {
      if (!s || sm.subjectName.toLowerCase().includes(s)) {
        hits.push({ title: sm.subjectName, meta: `Средний балл: ${sm.avg}`, run: () => { switchTab('marks'); document.querySelector('.marks-subtab[data-sub="subjects"]').click(); } });
      }
    });
    box.innerHTML = '';
    hits.slice(0, 12).forEach((h) => {
      const div = document.createElement('div');
      div.className = 'cmd-item';
      div.innerHTML = `<span>${h.title}</span><span class="muted">${h.meta}</span>`;
      div.onclick = () => { closeCmdPalette(); h.run(); };
      box.appendChild(div);
    });
  }

  async function enterApp(auth) {
    sessionAuth = auth;
    await window.myschool.writeStore('auth', auth);
    showView('view-loading');
    let dots = 0;
    const dotTimer = setInterval(() => { dots = (dots + 1) % 4; document.getElementById('loading-dots').textContent = '.'.repeat(dots); }, 320);
    document.getElementById('loading-fact').textContent = FACTS[Math.floor(Math.random() * FACTS.length)];
    document.getElementById('loading-bar').style.width = '50%';

    try {
      storeData = auth.demo ? window.MySchoolAPI.buildDemoData() : await window.MySchoolAPI.fetchLiveData(auth);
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

    const now = new Date();
    document.getElementById('sync-status').textContent = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;

    renderHome();
    renderWeekBar();
    renderLessons();
    renderHomeworks();
    renderSubjectsAndDates();
    renderProfileAndBells();
    renderSettingsDetail();
    restartBgSync();

    if (!solarHandle) {
      solarHandle = window.Solar3D.mountSolar3D(
        document.getElementById('solar-canvas'),
        document.getElementById('solar-hud'),
        () => storeData.marks,
        () => cfg,
        (planet, mark) => {
          const dr = document.getElementById('solar-drawer');
          dr.classList.remove('hidden');
          document.getElementById('solar-drawer-title').textContent = planet.name;
          document.getElementById('solar-drawer-body').innerHTML = mark
            ? `<p><strong>${mark.subjectName}</strong></p><p>Оценка: <strong>${mark.value}</strong> (×${mark.weight})</p><p class="muted">${mark.comment || ''}</p>`
            : '<p class="muted">Оценок за этот период на планете нет</p>';
        }
      );
      document.getElementById('solar-zoom-in').onclick = () => solarHandle.zoomIn();
      document.getElementById('solar-zoom-out').onclick = () => solarHandle.zoomOut();
      document.getElementById('solar-reset').onclick = () => solarHandle.reset();
      document.getElementById('solar-drawer-close').onclick = () => document.getElementById('solar-drawer').classList.add('hidden');
    }
  }

  // Controls
  document.getElementById('btn-min').onclick = () => window.myschool.minimize();
  document.getElementById('btn-max').onclick = () => window.myschool.maximize();
  document.getElementById('btn-close').onclick = () => window.myschool.close();
  document.getElementById('btn-sync').onclick = () => sessionAuth && enterApp(sessionAuth);
  document.getElementById('btn-logout').onclick = async () => {
    sessionAuth = null;
    if (bgTimer) clearInterval(bgTimer);
    await window.myschool.writeStore('auth', null);
    showView('view-login');
  };

  document.querySelectorAll('#login-platform-seg .seg-btn').forEach((b) => {
    b.onclick = () => {
      document.querySelectorAll('#login-platform-seg .seg-btn').forEach((x) => x.classList.remove('active'));
      b.classList.add('active');
      loginDiary = b.dataset.diary;
    };
  });

  const handleOAuth = async (mode) => {
    const errEl = document.getElementById('login-error');
    errEl.classList.add('hidden');
    const res = await window.myschool.openOAuth(loginDiary, mode);
    if (res && res.ok && res.token) {
      enterApp({ demo: false, diary: loginDiary, token: res.token });
    } else if (res && res.error) {
      errEl.textContent = res.error;
      errEl.classList.remove('hidden');
    }
  };
  document.getElementById('login-oauth').onclick = () => handleOAuth('esia');
  document.getElementById('login-password').onclick = () => handleOAuth('password');
  document.getElementById('login-token').onclick = () => {
    const t = document.getElementById('token-input').value.trim();
    if (t) enterApp({ demo: false, diary: loginDiary, token: t });
  };
  document.getElementById('login-demo').onclick = () => enterApp({ demo: true, diary: 'mes', token: 'demo' });

  document.querySelectorAll('.nav-item[data-tab]').forEach((b) => { b.onclick = () => switchTab(b.dataset.tab); });
  document.querySelectorAll('[data-jump]').forEach((el) => { el.onclick = () => switchTab(el.dataset.jump); });

  document.getElementById('week-prev').onclick = () => { selectedDate = new Date(selectedDate.getTime() - 7 * 86400000); renderWeekBar(); renderLessons(); };
  document.getElementById('week-next').onclick = () => { selectedDate = new Date(selectedDate.getTime() + 7 * 86400000); renderWeekBar(); renderLessons(); };
  document.getElementById('week-today').onclick = () => { selectedDate = new Date(); renderWeekBar(); renderLessons(); };

  document.querySelectorAll('#lessons-view-seg .seg-btn').forEach((b) => {
    b.onclick = () => {
      document.querySelectorAll('#lessons-view-seg .seg-btn').forEach((x) => x.classList.remove('active'));
      b.classList.add('active');
      cfg.lessonsView = b.dataset.view; saveCfg(); renderLessons();
    };
  });

  document.querySelectorAll('.hw-filter').forEach((b) => {
    b.onclick = () => {
      document.querySelectorAll('.hw-filter').forEach((x) => x.classList.remove('active'));
      b.classList.add('active');
      hwFilter = b.dataset.filter; renderHomeworks();
    };
  });
  document.getElementById('hw-search').oninput = (e) => { hwSearch = e.target.value; renderHomeworks(); };

  document.querySelectorAll('.marks-subtab').forEach((b) => {
    b.onclick = () => {
      document.querySelectorAll('.marks-subtab').forEach((x) => x.classList.remove('active'));
      document.querySelectorAll('.marks-subpane').forEach((p) => p.classList.remove('active'));
      b.classList.add('active');
      document.getElementById(`marks-sub-${b.dataset.sub}`).classList.add('active');
      if (b.dataset.sub === 'solar') window.dispatchEvent(new Event('resize'));
    };
  });

  document.querySelectorAll('.settings-nav-btn').forEach((b) => {
    b.onclick = () => {
      document.querySelectorAll('.settings-nav-btn').forEach((x) => x.classList.remove('active'));
      b.classList.add('active');
      activeSettingsCat = b.dataset.cat; renderSettingsDetail();
    };
  });

  // Focus controls
  document.getElementById('btn-open-focus').onclick = () => switchTab('focus');
  document.getElementById('btn-focus-mini').onclick = () => switchTab('focus');
  document.getElementById('focus-toggle').onclick = () => {
    if (focusRemainingSec === 0) focusRemainingSec = focusPresetMin * 60;
    focusRunning = !focusRunning;
    document.getElementById('focus-toggle').textContent = focusRunning ? 'Пауза' : 'Старт';
    updateClocks();
  };
  document.getElementById('focus-reset').onclick = () => {
    focusRunning = false;
    focusRemainingSec = focusPresetMin * 60;
    document.getElementById('focus-toggle').textContent = 'Старт';
    updateClocks();
  };
  document.querySelectorAll('.focus-preset').forEach((b) => {
    b.onclick = () => {
      document.querySelectorAll('.focus-preset').forEach((x) => x.classList.remove('active'));
      b.classList.add('active');
      focusRunning = false;
      focusPresetMin = Number(b.dataset.min);
      focusRemainingSec = focusPresetMin * 60;
      document.getElementById('focus-toggle').textContent = 'Старт';
      updateClocks();
    };
  });

  document.getElementById('bells-save').onclick = () => {
    const starts = document.querySelectorAll('.bell-start');
    const ends = document.querySelectorAll('.bell-end');
    bells = bells.map((b, i) => ({ num: b.num, start: starts[i].value, end: ends[i].value }));
    window.myschool.writeStore('bells', bells);
    openModal('Звонки сохранены', '<p>Расписание звонков обновлено.</p>');
  };

  // Command palette + keyboard shortcuts
  document.getElementById('btn-cmd-palette').onclick = openCmdPalette;
  document.getElementById('cmd-input').oninput = (e) => renderCmdResults(e.target.value);
  document.getElementById('cmd-palette').onclick = (e) => { if (e.target.id === 'cmd-palette') closeCmdPalette(); };
  window.addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); openCmdPalette(); }
    if (e.key === 'Escape') closeCmdPalette();
    if (!document.activeElement || !['INPUT', 'TEXTAREA'].includes(document.activeElement.tagName)) {
      const map = { '1': 'home', '2': 'lessons', '3': 'homeworks', '4': 'marks', '5': 'focus', '6': 'settings' };
      if (map[e.key] && document.getElementById('view-main').classList.contains('active')) switchTab(map[e.key]);
    }
  });

  (async function init() {
    const savedCfg = await window.myschool.readStore('config');
    if (savedCfg) cfg = Object.assign({}, DEFAULT_CFG, savedCfg);
    const savedNotes = await window.myschool.readStore('notes');
    if (savedNotes) notesMap = savedNotes;
    const savedBells = await window.myschool.readStore('bells');
    if (Array.isArray(savedBells) && savedBells.length) bells = savedBells;

    applyClasses();
    startWeatherLoop();
    updateClocks();

    window.MascotLum.mountLum(document.getElementById('login-mascot'), () => 'IDLE');
    window.MascotLum.mountLum(document.getElementById('loading-mascot'), () => 'FOCUSED');
    window.MascotLum.mountLum(document.getElementById('focus-mascot'), () => (focusRunning ? 'FOCUSED' : 'IDLE'));
    window.MascotLum.mountLum(document.getElementById('sidebar-lum'), () => (focusRunning ? 'FOCUSED' : 'IDLE'), (q) => {
      document.getElementById('sidebar-lum-quip').textContent = q;
    });

    const savedAuth = await window.myschool.readStore('auth');
    if (savedAuth && savedAuth.token) enterApp(savedAuth);
    else showView('view-login');
  })();
})();
