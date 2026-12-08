(function () {
  const QUIPS = [
    'Орбита стабильна, двоек на радаре нет',
    'Кэш сохранён, интернет необязателен',
    'До перемены ближе, чем кажется',
    'Секрет пятёрки: не забыть про ДЗ в пятницу',
    'Все планеты на своих местах',
    'Фокус-таймер ждёт тебя'
  ];

  function renderLumSvg(mood = 'IDLE', size = 44, lookX = 0, lookY = 0) {
    let eyes = '';
    const lx = Math.max(-2.2, Math.min(2.2, lookX));
    const ly = Math.max(-1.6, Math.min(1.6, lookY));
    if (mood === 'LOCKED') {
      eyes = `<rect x="14" y="24" width="9" height="6" rx="3" fill="#fff"/>
              <rect x="27" y="24" width="9" height="6" rx="3" fill="#fff"/>`;
    } else if (mood === 'SLEEPING') {
      eyes = `<line x1="15" y1="27" x2="22" y2="27" stroke="#fff" stroke-width="1.8" stroke-linecap="round"/>
              <line x1="28" y1="27" x2="35" y2="27" stroke="#fff" stroke-width="1.8" stroke-linecap="round"/>`;
    } else if (mood === 'FOCUSED') {
      eyes = `<rect x="${15.5 + lx}" y="${25.5 + ly}" width="6.5" height="3" rx="1.5" fill="#fff"/>
              <rect x="${28 + lx}" y="${25.5 + ly}" width="6.5" height="3" rx="1.5" fill="#fff"/>`;
    } else if (mood === 'DIZZY') {
      eyes = `<circle cx="18.5" cy="27" r="3" fill="none" stroke="#fff" stroke-width="1.5"/>
              <circle cx="31.5" cy="27" r="2.2" fill="none" stroke="#fff" stroke-width="1.5"/>`;
    } else {
      eyes = `<circle cx="${18.5 + lx}" cy="${26.5 + ly}" r="2.6" fill="#fff"/>
              <circle cx="${31.5 + lx}" cy="${26.5 + ly}" r="2.6" fill="#fff"/>`;
      if (mood === 'PROUD') {
        eyes += `<path d="M21 32.5 Q25 36 29 32.5" fill="none" stroke="#fff" stroke-width="1.4" stroke-linecap="round"/>`;
      }
    }
    const nose = mood === 'LOCKED' ? '' : `<circle cx="25" cy="30.5" r="1.2" fill="rgba(255,255,255,0.65)"/>`;

    return `<svg width="${size}" height="${size}" viewBox="0 0 50 50" fill="none">
      <ellipse cx="25" cy="9" rx="17" ry="4.5" stroke="rgba(255,255,255,0.28)" stroke-width="1.1"/>
      <circle cx="${mood === 'FOCUSED' ? 40 : 10}" cy="10" r="2.3" fill="#fff"/>
      <polygon points="12,21 15,10 22,16" fill="#111" stroke="#fff" stroke-width="1.5" stroke-linejoin="round"/>
      <polygon points="38,21 35,10 28,16" fill="#111" stroke="#fff" stroke-width="1.5" stroke-linejoin="round"/>
      <circle cx="25" cy="28" r="14" fill="#090909" stroke="#fff" stroke-width="1.6"/>
      ${eyes}
      ${nose}
    </svg>`;
  }

  function mountLum(container, getMood, onQuip) {
    if (!container) return;
    let taps = 0;
    let lookX = 0, lookY = 0;
    const draw = () => {
      container.innerHTML = renderLumSvg(getMood(), Number(container.dataset.size || 42), lookX, lookY);
    };
    draw();
    container.style.cursor = 'pointer';
    container.onclick = () => {
      taps++;
      const q = QUIPS[taps % QUIPS.length];
      if (onQuip) onQuip(q, taps);
      draw();
    };
    window.addEventListener('mousemove', (e) => {
      const rect = container.getBoundingClientRect();
      if (rect.width === 0) return;
      const dx = e.clientX - (rect.left + rect.width * 0.5);
      const dy = e.clientY - (rect.top + rect.height * 0.5);
      const len = Math.max(1, Math.hypot(dx, dy));
      lookX = (dx / len) * 1.8;
      lookY = (dy / len) * 1.2;
      draw();
    });
    return { refresh: draw };
  }

  window.MascotLum = { renderLumSvg, mountLum, QUIPS };
})();
