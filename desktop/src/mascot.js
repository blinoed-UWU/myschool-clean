(function () {
  const SPRITES = {
    IDLE: '../assets/mascot/angel_idle.png',
    WALK: '../assets/mascot/angel_walk.png',
    PROUD: '../assets/mascot/angel_happy.png',
    HAPPY: '../assets/mascot/angel_happy.png',
    DRAGGED: '../assets/mascot/angel_dragged.png',
    DIZZY: '../assets/mascot/angel_dizzy.png',
    FOCUSED: '../assets/mascot/angel_study.png',
    STUDY: '../assets/mascot/angel_study.png',
    LOCKED: '../assets/mascot/angel_idle.png',
    SLEEPING: '../assets/mascot/angel_idle.png'
  };

  const ROUTE_QUIPS = {
    home: [
      'Держу баланс дня на своих весах',
      'Все уроки под контролем, проверь радар'
    ],
    lessons: [
      'Справедливое расписание без лишней суеты',
      'Нажми на урок — покажу кабинет и ДЗ'
    ],
    homeworks: [
      'Разберём задания по справедливости',
      'Сначала сложное, потом можно и отдохнуть'
    ],
    marks: [
      'Каждая пятёрка перевешивает чашу весов',
      'Оценка — это не приговор, а ориентир'
    ],
    focus: [
      'Тишина и концентрация — твои союзники',
      'Держим темп до самого звонка'
    ],
    settings: [
      'Подстрой интерфейс под свой вкус',
      'Можно перетаскивать и бросать меня по экрану'
    ]
  };

  const QUIPS = [
    'Весы справедливости на твоей стороне',
    'Кэш сохранён, интернет необязателен',
    'До перемены ближе, чем кажется',
    'Потяни меня вверх — проверю гравитацию',
    'Ошибок нет, идём ровно',
    'Фокус-таймер ждёт тебя'
  ];

  function spriteForMood(mood) {
    return SPRITES[String(mood || 'IDLE').toUpperCase()] || SPRITES.IDLE;
  }

  function renderAngelImg(mood = 'IDLE', size = 48) {
    const src = spriteForMood(mood);
    return `<img src="${src}" alt="Ангел справедливости" width="${size}" height="${size}" draggable="false" style="width:${size}px;height:${size}px;object-fit:contain;display:block;pointer-events:none;" />`;
  }

  function mountLum(container, getMood, onQuip) {
    if (!container) return null;
    let taps = 0;
    const draw = () => {
      const sz = Number(container.dataset.size || 48);
      container.innerHTML = renderAngelImg(getMood(), sz);
    };
    draw();
    container.style.cursor = 'pointer';
    container.onclick = () => {
      taps++;
      const q = QUIPS[taps % QUIPS.length];
      if (onQuip) onQuip(q, taps);
      draw();
    };
    return { refresh: draw };
  }

  function mountRoamingAngel(getTab, getCfg) {
    let layer = document.getElementById('angel-roam-layer');
    if (!layer) {
      layer = document.createElement('div');
      layer.id = 'angel-roam-layer';
      document.body.appendChild(layer);
    }
    layer.innerHTML = `
      <div id="angel-actor" class="angel-actor" style="display:none;">
        <div id="angel-bubble" class="angel-bubble hidden"></div>
        <img id="angel-sprite" class="angel-sprite" src="${SPRITES.IDLE}" alt="Ангел справедливости" draggable="false" />
      </div>
    `;

    const actor = document.getElementById('angel-actor');
    const sprite = document.getElementById('angel-sprite');
    const bubble = document.getElementById('angel-bubble');

    let x = 280;
    let y = 0;
    let vx = 42;
    let vy = 0;
    let facing = 1;
    let mode = 'idle';
    let modeTimer = 1.6;
    let dragging = false;
    let dragOffX = 0;
    let dragOffY = 0;
    let lastPX = 0;
    let lastPY = 0;
    let lastPT = 0;
    let moveDist = 0;
    let lastTab = '';
    let quipTimer = null;
    let lastFrame = performance.now();

    function showQuip(text, ms = 3200) {
      const c = getCfg();
      if (!c || !c.mascotSpeechEnabled) return;
      bubble.textContent = text;
      bubble.classList.remove('hidden');
      if (quipTimer) clearTimeout(quipTimer);
      quipTimer = setTimeout(() => { bubble.classList.add('hidden'); }, ms);
    }

    function setSprite(mood) {
      const target = spriteForMood(mood);
      if (!sprite.src.endsWith(target.replace(/^\.\.\//, ''))) {
        sprite.src = target;
      }
    }

    actor.onpointerdown = (e) => {
      if (e.button !== 0) return;
      e.preventDefault();
      actor.setPointerCapture(e.pointerId);
      dragging = true;
      mode = 'dragged';
      moveDist = 0;
      vx = 0;
      vy = 0;
      const rect = actor.getBoundingClientRect();
      dragOffX = e.clientX - rect.left;
      dragOffY = e.clientY - rect.top;
      lastPX = e.clientX;
      lastPY = e.clientY;
      lastPT = performance.now();
      setSprite('DRAGGED');
    };

    actor.onpointermove = (e) => {
      if (!dragging) return;
      const now = performance.now();
      const dt = Math.max(0.008, (now - lastPT) / 1000);
      const scale = Math.max(0.75, Math.min(1.35, Number((getCfg() || {}).mascotScale) || 1));
      const size = Math.round(78 * scale);
      const maxX = Math.max(0, window.innerWidth - size);
      const groundY = Math.max(0, window.innerHeight - size - 8);
      const nx = Math.max(0, Math.min(maxX, e.clientX - dragOffX));
      const ny = Math.max(46, Math.min(groundY, e.clientY - dragOffY));
      moveDist += Math.hypot(e.clientX - lastPX, e.clientY - lastPY);
      vx = Math.max(-1100, Math.min(1100, (e.clientX - lastPX) / dt));
      vy = Math.max(-1100, Math.min(1100, -(e.clientY - lastPY) / dt));
      x = nx;
      y = groundY - ny;
      lastPX = e.clientX;
      lastPY = e.clientY;
      lastPT = now;
    };

    const endDrag = (e) => {
      if (!dragging) return;
      dragging = false;
      try { actor.releasePointerCapture(e.pointerId); } catch {}
      if (moveDist < 8) {
        mode = 'happy';
        modeTimer = 1.1;
        vy = 220;
        const tab = getTab();
        const pool = ROUTE_QUIPS[tab] || QUIPS;
        showQuip(pool[Math.floor(Math.random() * pool.length)]);
        setSprite('HAPPY');
      } else {
        mode = 'air';
        setSprite(Math.hypot(vx, vy) > 480 ? 'DIZZY' : 'DRAGGED');
      }
    };
    actor.onpointerup = endDrag;
    actor.onpointercancel = endDrag;

    let lastSpriteSize = 0;
    function tick(now) {
      const dt = Math.min(0.05, (now - lastFrame) / 1000);
      lastFrame = now;
      const c = getCfg();
      const visible = Boolean(!document.hidden && c && c.showMascot && c.mascotRoamingEnabled && document.getElementById('view-main').classList.contains('active'));
      actor.style.display = visible ? 'flex' : 'none';
      if (visible) {
        const scale = Math.max(0.75, Math.min(1.35, Number(c.mascotScale) || 1));
        const size = Math.round(78 * scale);
        if (size !== lastSpriteSize) {
          lastSpriteSize = size;
          sprite.style.width = `${size}px`;
          sprite.style.height = `${size}px`;
        }
        const maxX = Math.max(0, window.innerWidth - size - 8);
        const minX = 64;

        const curTab = getTab();
        if (curTab !== lastTab) {
          lastTab = curTab;
          const pool = ROUTE_QUIPS[curTab];
          if (pool && pool.length && !dragging) {
            showQuip(pool[Math.floor(Math.random() * pool.length)], 2800);
          }
        }

        if (!dragging) {
          if (mode === 'air' || y > 0 || Math.abs(vy) > 1) {
            vy -= 1800 * dt;
            x += vx * dt;
            y += vy * dt;
            if (x < 0) { x = 0; vx = Math.abs(vx) * 0.6; facing = 1; }
            if (x > maxX) { x = maxX; vx = -Math.abs(vx) * 0.6; facing = -1; }
            if (y <= 0) {
              y = 0;
              if (Math.abs(vy) > 260) {
                vy = Math.abs(vy) * 0.42;
                vx *= 0.68;
                mode = 'air';
                setSprite('DIZZY');
              } else {
                vy = 0;
                const hard = Math.abs(vx) > 220;
                vx = 0;
                mode = hard ? 'dizzy' : 'idle';
                modeTimer = hard ? 1.8 : 1.4;
                setSprite(hard ? 'DIZZY' : 'IDLE');
                if (hard) showQuip('Ух, голова закружилась', 2200);
              }
            }
          } else {
            modeTimer -= dt;
            if (mode === 'walk') {
              x += vx * dt;
              if (x <= minX) { x = minX; vx = Math.abs(vx); facing = 1; }
              if (x >= maxX) { x = maxX; vx = -Math.abs(vx); facing = -1; }
              setSprite('WALK');
            } else if (mode === 'study') {
              setSprite('STUDY');
            } else if (mode === 'dizzy') {
              setSprite('DIZZY');
            } else if (mode === 'happy') {
              setSprite('HAPPY');
            } else {
              setSprite('IDLE');
            }
            if (modeTimer <= 0) {
              const r = Math.random();
              if (r < 0.56) {
                mode = 'walk';
                facing = Math.random() < 0.5 ? 1 : -1;
                vx = facing * (34 + Math.random() * 26);
                modeTimer = 2.4 + Math.random() * 3.0;
              } else if (r < 0.78) {
                mode = 'idle';
                vx = 0;
                modeTimer = 1.6 + Math.random() * 2.2;
              } else {
                mode = 'study';
                vx = 0;
                modeTimer = 2.2 + Math.random() * 2.2;
              }
            }
          }
        }

        actor.style.transform = `translate3d(${Math.round(x)}px, ${Math.round(-y)}px, 0)`;
        sprite.style.transform = `scaleX(${facing})`;
      }
      requestAnimationFrame(tick);
    }

    requestAnimationFrame(tick);
    return { showQuip };
  }

  window.MascotLum = {
    renderLumSvg: renderAngelImg,
    mountLum,
    mountRoamingAngel,
    QUIPS,
    ROUTE_QUIPS
  };
})();
