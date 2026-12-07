(function () {
  const PLANETS = [
    { name: 'Меркурий', primary: '#B8C0CC', secondary: '#6B7482', rim: '#E4EAF2', r: 8, orbit: 0.19, craters: true },
    { name: 'Венера', primary: '#F2CF88', secondary: '#C58A48', rim: '#FFEBC2', r: 11, orbit: 0.27, bands: true },
    { name: 'Земля', primary: '#4CA8FF', secondary: '#1A4F8B', rim: '#AEE2FF', r: 12, orbit: 0.35, earth: true },
    { name: 'Марс', primary: '#EC7452', secondary: '#8C3121', rim: '#FFB296', r: 9, orbit: 0.43, craters: true },
    { name: 'Юпитер', primary: '#E6BA8A', secondary: '#A46B48', rim: '#FFE0BE', r: 19, orbit: 0.58, bands: true, spot: true },
    { name: 'Сатурн', primary: '#F3DDA2', secondary: '#B3965B', rim: '#FFF2CE', r: 16, orbit: 0.72, bands: true, rings: true },
    { name: 'Уран', primary: '#88EDFA', secondary: '#3E98AD', rim: '#D2FAFF', r: 13, orbit: 0.85, rings: true },
    { name: 'Нептун', primary: '#567CFF', secondary: '#1E328A', rim: '#A6BCFF', r: 13, orbit: 0.96, bands: true }
  ];

  function createStarSphere(count = 260) {
    const stars = [];
    for (let i = 0; i < count; i++) {
      const t = (i * 2.39996) % (Math.PI * 2);
      const u = ((i / count) * 2) - 1;
      const s = Math.sqrt(Math.max(0, 1 - u * u));
      stars.push({ x: s * Math.cos(t), y: u, z: s * Math.sin(t), r: 0.8 + (i % 3) * 0.5, a: 0.25 + ((i * 17) % 60) / 100 });
    }
    return stars;
  }

  function project3D(x, y, z, yawDeg, pitchDeg, cx, cy, baseScale) {
    const yaw = (yawDeg * Math.PI) / 180;
    const pitch = (pitchDeg * Math.PI) / 180;
    const cosY = Math.cos(yaw), sinY = Math.sin(yaw);
    const cosP = Math.cos(pitch), sinP = Math.sin(pitch);
    const rx = x * cosY - z * sinY;
    const rz0 = x * sinY + z * cosY;
    const ry = y * cosP - rz0 * sinP;
    const rz = y * sinP + rz0 * cosP;
    const dist = Math.max(220, baseScale * 3.4);
    const scale = Math.min(2.2, Math.max(0.45, dist / Math.max(dist * 0.25, dist - rz)));
    return { x: cx + rx * scale, y: cy + ry * scale, z: rz, scale };
  }

  function mountSolar3D(canvas, hud, getMarks, getConfig) {
    const ctx = canvas.getContext('2d');
    const stars = createStarSphere(260);
    let yaw = 24, pitch = 38, zoom = 1.0, panX = 0, panY = 0;
    let dragging = false, lastX = 0, lastY = 0;
    let pointerHold = null, wellStrength = 0;
    let spin = 0;

    function resize() {
      const rect = canvas.parentElement.getBoundingClientRect();
      canvas.width = Math.max(320, rect.width);
      canvas.height = Math.max(320, rect.height);
    }
    resize();
    window.addEventListener('resize', resize);

    canvas.addEventListener('mousedown', (e) => {
      dragging = true;
      lastX = e.clientX;
      lastY = e.clientY;
      const rect = canvas.getBoundingClientRect();
      pointerHold = { x: e.clientX - rect.left, y: e.clientY - rect.top };
    });
    window.addEventListener('mousemove', (e) => {
      const rect = canvas.getBoundingClientRect();
      if (dragging) {
        const dx = e.clientX - lastX;
        const dy = e.clientY - lastY;
        lastX = e.clientX;
        lastY = e.clientY;
        yaw = (yaw + dx * 0.35) % 360;
        pitch = Math.max(-82, Math.min(82, pitch + dy * 0.28));
        pointerHold = { x: e.clientX - rect.left, y: e.clientY - rect.top };
      }
    });
    window.addEventListener('mouseup', () => {
      dragging = false;
      pointerHold = null;
    });
    canvas.addEventListener('wheel', (e) => {
      e.preventDefault();
      zoom = Math.max(0.65, Math.min(10.0, zoom * (e.deltaY < 0 ? 1.12 : 0.89)));
    }, { passive: false });

    function frame() {
      spin = (spin + 0.25) % 360;
      const cfg = getConfig();
      const targetWell = (cfg.effects.blackHoleStarsEnabled && pointerHold) ? 1 : 0;
      wellStrength += (targetWell - wellStrength) * 0.14;

      const w = canvas.width, h = canvas.height;
      ctx.fillStyle = '#000';
      ctx.fillRect(0, 0, w, h);

      // 3D starfield
      const fov = Math.max(w, h) * 0.62;
      const yawR = (yaw * Math.PI) / 180, pitchR = (pitch * Math.PI) / 180;
      const cY = Math.cos(yawR), sY = Math.sin(yawR), cP = Math.cos(pitchR), sP = Math.sin(pitchR);
      for (const st of stars) {
        const rx = st.x * cY - st.z * sY;
        const rz0 = st.x * sY + st.z * cY;
        const ry = st.y * cP - rz0 * sP;
        const rz = st.y * sP + rz0 * cP;
        if (rz < -0.15) continue;
        const denom = Math.max(0.35, 1.15 + rz);
        let sx = w * 0.5 + (rx / denom) * fov;
        let sy = h * 0.5 + (ry / denom) * fov;
        if (pointerHold && wellStrength > 0.01) {
          const dx = pointerHold.x - sx, dy = pointerHold.y - sy;
          const dist = Math.hypot(dx, dy);
          if (dist < 220 && dist > 1) {
            const f = (1 - dist / 220);
            sx += dx * f * f * wellStrength * 0.72;
            sy += dy * f * f * wellStrength * 0.72;
          }
        }
        ctx.fillStyle = `rgba(255,255,255,${Math.min(0.95, st.a / denom)})`;
        ctx.beginPath();
        ctx.arc(sx, sy, Math.max(0.7, st.r / denom), 0, Math.PI * 2);
        ctx.fill();
      }

      const cx = w * 0.5 + panX, cy = h * 0.5 + panY;
      const sysR = Math.min(w, h) * 0.42 * zoom;

      // Orbits
      for (const p of PLANETS) {
        ctx.strokeStyle = 'rgba(255,255,255,0.16)';
        ctx.lineWidth = 1;
        ctx.beginPath();
        for (let i = 0; i <= 48; i++) {
          const a = (i / 48) * Math.PI * 2;
          const pt = project3D(Math.cos(a) * sysR * p.orbit, 0, Math.sin(a) * sysR * p.orbit, yaw, pitch, cx, cy, sysR);
          if (i === 0) ctx.moveTo(pt.x, pt.y);
          else ctx.lineTo(pt.x, pt.y);
        }
        ctx.stroke();
      }

      // Sun
      const sunR = Math.max(14, Math.min(80, sysR * 0.085));
      const sg = ctx.createRadialGradient(cx, cy, 2, cx, cy, sunR * 2.4);
      sg.addColorStop(0, '#FFF8DF');
      sg.addColorStop(0.45, 'rgba(255,213,120,0.65)');
      sg.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = sg;
      ctx.beginPath();
      ctx.arc(cx, cy, sunR * 2.4, 0, Math.PI * 2);
      ctx.fill();

      // Planets sorted by Z
      const marks = getMarks();
      const projected = PLANETS.map((p, idx) => {
        const ang = (idx * 0.82) + spin * 0.002 * (1 / (idx + 1));
        const pt = project3D(Math.cos(ang) * sysR * p.orbit, 0, Math.sin(ang) * sysR * p.orbit, yaw, pitch, cx, cy, sysR);
        return { p, pt, mark: marks[idx] || null };
      }).sort((a, b) => a.pt.z - b.pt.z);

      for (const { p, pt, mark } of projected) {
        const pr = Math.max(4, p.r * Math.min(4.8, zoom * 0.9) * pt.scale);
        ctx.save();
        ctx.beginPath();
        ctx.arc(pt.x, pt.y, pr, 0, Math.PI * 2);
        ctx.clip();
        const lx = cx - pt.x, ly = cy - pt.y, len = Math.max(1, Math.hypot(lx, ly));
        const grad = ctx.createRadialGradient(pt.x + (lx / len) * pr * 0.4, pt.y + (ly / len) * pr * 0.4, pr * 0.1, pt.x, pt.y, pr * 1.45);
        grad.addColorStop(0, p.rim);
        grad.addColorStop(0.45, p.primary);
        grad.addColorStop(0.82, p.secondary);
        grad.addColorStop(1, '#040507');
        ctx.fillStyle = grad;
        ctx.fillRect(pt.x - pr, pt.y - pr, pr * 2, pr * 2);
        ctx.restore();

        if (p.rings) {
          ctx.strokeStyle = 'rgba(255,242,206,0.65)';
          ctx.lineWidth = Math.max(1.5, pr * 0.18);
          ctx.beginPath();
          ctx.ellipse(pt.x, pt.y, pr * 2.1, pr * 0.55, -0.22, 0, Math.PI * 2);
          ctx.stroke();
        }
        if (mark) {
          ctx.fillStyle = '#fff';
          ctx.font = '11px monospace';
          ctx.fillText(`${mark.subjectName.slice(0, 10)}: ${mark.value}`, pt.x + pr + 6, pt.y + 4);
        }
      }

      hud.textContent = `Азимут ${Math.round(((yaw % 360) + 360) % 360)} deg | Наклон ${Math.round(pitch)} deg | ${zoom.toFixed(1)}x`;
      requestAnimationFrame(frame);
    }
    requestAnimationFrame(frame);

    return {
      zoomIn: () => { zoom = Math.min(10.0, zoom * 1.35); },
      zoomOut: () => { zoom = Math.max(0.65, zoom * 0.74); },
      reset: () => { yaw = 24; pitch = 38; zoom = 1.0; panX = 0; panY = 0; }
    };
  }

  window.Solar3D = { mountSolar3D };
})();
