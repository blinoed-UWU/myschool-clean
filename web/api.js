(function () {
  'use strict';

  const TEST_KEYWORDS_RE = /(?:контрольн|самостоятельн|проверочн|диктант|лабораторн|тестирован|\bтест\b|зач[её]т|экзамен|\bвпр\b|\bогэ\b|\bегэ\b|диагностическ|итогов)/i;
  const EXCLUDED_GDZ_SUBJECTS = [
    'физкультур', 'физическая культ', 'музык', 'изобразительн',
    'технолог', 'разговоры о важном', 'орксэ', 'основы религиоз',
    'обж', 'основы безопасности', 'хореограф', 'ритмик', 'проектная деятельн'
  ];

  function isoDay(d) {
    const dt = d instanceof Date ? d : new Date(d);
    const y = dt.getFullYear();
    const m = String(dt.getMonth() + 1).padStart(2, '0');
    const day = String(dt.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function shiftDays(base, delta) {
    const d = new Date(base.getFullYear(), base.getMonth(), base.getDate());
    d.setDate(d.getDate() + delta);
    return d;
  }

  function getMonday(date) {
    const d = new Date(date.getFullYear(), date.getMonth(), date.getDate());
    const dow = (d.getDay() + 6) % 7;
    d.setDate(d.getDate() - dow);
    return d;
  }

  function decodeJwtPayload(token) {
    try {
      const clean = String(token || '').replace(/^Bearer\s+/i, '').trim();
      const parts = clean.split('.');
      if (parts.length < 3) return null;
      const b64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
      const padded = b64 + '='.repeat((4 - (b64.length % 4)) % 4);
      const bin = atob(padded);
      const bytes = Uint8Array.from(bin, (c) => c.charCodeAt(0));
      return JSON.parse(new TextDecoder().decode(bytes));
    } catch {
      return null;
    }
  }

  function detectDiaryFromToken(token, fallback) {
    const p = decodeJwtPayload(token);
    if (!p) return fallback || 'mosreg';
    const blob = JSON.stringify(p).toLowerCase();
    if (blob.includes('mosreg') || blob.includes('mo.ru')) return 'mosreg';
    if (blob.includes('school.mos.ru') || blob.includes('dnevnik.mos.ru') || blob.includes('mos.ru')) return 'mes';
    return fallback || 'mosreg';
  }

  function sanitizeToken(raw) {
    return String(raw || '').replace(/^Bearer\s+/i, '').replace(/[\r\n\t]+/g, '').trim();
  }

  function portalBase(diary) {
    return diary === 'mes' ? 'https://school.mos.ru/' : 'https://authedu.mosreg.ru/';
  }

  function makeWebHeaders(token, extra) {
    const clean = sanitizeToken(token);
    return Object.assign({
      'Accept': 'application/json',
      'auth-token': clean,
      'Authorization': `Bearer ${clean}`,
      'x-mes-subsystem': 'familyweb'
    }, extra || {});
  }

  async function fetchJson(url, opts) {
    const res = await fetch(url, opts);
    let json = null;
    const text = await res.text().catch(() => '');
    try {
      json = text ? JSON.parse(text) : null;
    } catch {}
    return { ok: res.ok, status: res.status, json, text };
  }

  async function tryRefreshMosregToken(auth) {
    if (!auth || auth.diary !== 'mosreg' || !auth.token) return null;
    try {
      const res = await fetch('https://authedu.mosreg.ru/v2/token/refresh', {
        method: 'GET',
        headers: { 'Authorization': `Bearer ${sanitizeToken(auth.token)}` }
      });
      if (!res.ok) return null;
      const raw = (await res.text()).trim().replace(/^"|"$/g, '');
      let nextToken = raw;
      if (raw.startsWith('{')) {
        const parsed = JSON.parse(raw);
        nextToken = parsed.token || parsed.access_token || parsed.jwt || '';
      }
      if (nextToken && nextToken.split('.').length >= 3) {
        return nextToken;
      }
    } catch {}
    return null;
  }

  function normalizeSubjectMarks(rawList) {
    if (!Array.isArray(rawList)) return null;
    return rawList.map((item) => {
      const periods = Array.isArray(item.periods) ? item.periods : [];
      const mappedPeriods = periods.map((p) => ({
        title: p.title || p.name || p.short_name || 'Период',
        startIso: String(p.start_iso || p.start_date || p.begin_date || '').slice(0, 10),
        endIso: String(p.end_iso || p.end_date || '').slice(0, 10),
        avg: Number(String(p.avg_five || p.value || 0).replace(',', '.')) || 0,
        fixedValue: p.fixed_value != null ? String(p.fixed_value) : '',
        marks: Array.isArray(p.marks) ? p.marks.map((m) => ({
          id: m.id || Math.random(),
          value: Number(m.value) || 0,
          weight: Math.max(1, Number(m.weight || 1)),
          date: String(m.date || m.lesson_date || m.created_at || '').slice(0, 10),
          comment: [m.control_form_name, m.comment].filter(Boolean).join(' · ')
        })).filter((m) => m.value > 0) : []
      }));

      const todayIso = isoDay(new Date());
      let currentIdx = mappedPeriods.findIndex((p) => p.startIso && p.endIso && todayIso >= p.startIso && todayIso <= p.endIso);
      if (currentIdx < 0) {
        for (let i = mappedPeriods.length - 1; i >= 0; i--) {
          if (mappedPeriods[i].marks.length > 0 || mappedPeriods[i].avg > 0) {
            currentIdx = i;
            break;
          }
        }
      }
      if (currentIdx < 0) currentIdx = Math.max(0, mappedPeriods.length - 1);
      const curPeriod = mappedPeriods[currentIdx] || { marks: [], avg: 0, title: 'Текущий' };

      const directMarks = Array.isArray(item.marks)
        ? item.marks.map((m) => ({
            id: m.id || Math.random(),
            value: Number(m.value) || 0,
            weight: Math.max(1, Number(m.weight || 1)),
            date: String(m.date || m.lesson_date || '').slice(0, 10),
            comment: [m.control_form_name, m.comment].filter(Boolean).join(' · ')
          })).filter((m) => m.value > 0)
        : [];

      const marks = curPeriod.marks.length ? curPeriod.marks : directMarks;
      let avg = Number(String(item.avg_five || curPeriod.avg || 0).replace(',', '.')) || 0;
      if (avg <= 0 && marks.length > 0) {
        let s = 0, w = 0;
        marks.forEach((m) => { s += m.value * m.weight; w += m.weight; });
        avg = w > 0 ? s / w : 0;
      }

      return {
        subjectId: item.subject_id || item.id || 0,
        subjectName: item.subject_name || item.name || 'Предмет',
        avg: Number(avg.toFixed(2)),
        dynamic: String(item.dynamic || '').toUpperCase(),
        yearMark: item.year_mark != null ? String(item.year_mark) : (item.fixed_value != null ? String(item.fixed_value) : ''),
        currentPeriodIdx: currentIdx,
        periods: mappedPeriods,
        marks
      };
    });
  }

  function mapRawEvent(a, idx) {
    const hwDescs = (a.homework && Array.isArray(a.homework.descriptions) && a.homework.descriptions.length)
      ? a.homework.descriptions
      : (a.homework && Array.isArray(a.homework.entries)
        ? a.homework.entries.map((e) => e.description || e.homework).filter(Boolean)
        : []);
    const hwText = hwDescs.join('; ');
    const themeText = a.lesson_theme || a.lesson_name || a.description || '';
    const marksList = Array.isArray(a.marks) ? a.marks : [];
    const controlMark = marksList.find((m) => m && (m.is_exam || Number(m.weight || 1) >= 2 || TEST_KEYWORDS_RE.test(m.control_form_name || '')));
    const hasControlObj = Boolean(a.control && (typeof a.control === 'string' ? a.control.trim() : true));
    const isControl = Boolean(hasControlObj || controlMark || TEST_KEYWORDS_RE.test(themeText) || TEST_KEYWORDS_RE.test(hwText));
    const controlLabel = (controlMark && controlMark.control_form_name)
      || (typeof a.control === 'string' ? a.control : '')
      || (isControl ? 'Контрольная' : '');
    return {
      id: a.id || (idx + 1),
      subjectId: a.subject_id || 0,
      subjectName: a.subject_name || a.title || 'Урок',
      start: a.start_at || a.begin_utc || '',
      finish: a.finish_at || a.end_utc || '',
      room: a.room_number || a.room_name || a.place || '',
      teacher: typeof a.author_name === 'string' ? a.author_name : '',
      lessonTheme: themeText,
      marks: marksList.map((m) => ({
        value: String(m.value || ''),
        weight: Math.max(1, Number(m.weight || 1)),
        comment: [m.control_form_name, m.comment].filter(Boolean).join(' · ')
      })).filter((m) => m.value),
      mark: marksList.length ? marksList.map((m) => m.value).filter(Boolean).join(', ') : null,
      hw: hwText,
      isControl,
      controlLabel,
      isMissed: Boolean(a.is_missed_lesson || a.absence_reason_id || a.nonattendance_reason_id),
      cancelled: Boolean(a.cancelled),
      replaced: Boolean(a.replaced)
    };
  }

  async function fetchLiveData(auth, prevData, onTokenRefreshed) {
    const base = portalBase(auth.diary);
    const apiBase = `${base}api/`;
    let token = sanitizeToken(auth.token);
    let headers = makeWebHeaders(token);

    let profRes = await fetchJson(`${apiBase}family/web/v1/profile`, { headers });

    if ((profRes.status === 401 || profRes.status === 403) && auth.diary === 'mosreg') {
      const refreshed = await tryRefreshMosregToken({ diary: auth.diary, token });
      if (refreshed) {
        token = refreshed;
        if (typeof onTokenRefreshed === 'function') onTokenRefreshed(token);
        headers = makeWebHeaders(token);
        profRes = await fetchJson(`${apiBase}family/web/v1/profile`, { headers });
      }
    }

    if (!profRes.ok || !profRes.json) {
      if (profRes.status === 401 || profRes.status === 403) {
        throw new Error('Сессия истекла или доступ запрещён. Войдите заново.');
      }
      throw new Error(`Портал не ответил (HTTP ${profRes.status || 'ERR'}).`);
    }

    const child = (profRes.json.children && profRes.json.children[0]) || {};
    const studentId = child.studentId || child.id;
    const personId = child.contingent_guid || child.contingentGuid || child.person_id || child.personId || String(studentId);
    const profileId = (profRes.json.profile && profRes.json.profile.id) || studentId;
    const profType = String((profRes.json.profile && profRes.json.profile.type) || '').toLowerCase();
    const mesRole = (profType.includes('parent') || profType.includes('representative')) ? 'parent' : 'student';

    const now = new Date();
    const fromEv = shiftDays(now, -14);
    const toEv = shiftDays(now, 21);
    const fromMarks = shiftDays(now, -60);
    const fromVisits = shiftDays(now, -30);

    const reqHeaders = makeWebHeaders(token, { 'profile-id': String(profileId), 'x-mes-role': mesRole });

    const [evRes, hwRes, mkRes, subjRes, perRes] = await Promise.all([
      fetchJson(`${base}api/eventcalendar/v1/api/events?person_ids=${encodeURIComponent(personId)}&begin_date=${isoDay(fromEv)}&end_date=${isoDay(toEv)}&expand=homework,marks`, { headers: reqHeaders }),
      fetchJson(`${apiBase}family/web/v1/homeworks?student_id=${studentId}&from=${isoDay(fromEv)}&to=${isoDay(toEv)}`, { headers: reqHeaders }),
      fetchJson(`${apiBase}family/web/v1/marks?student_id=${studentId}&from=${isoDay(fromMarks)}&to=${isoDay(now)}`, { headers: reqHeaders }),
      fetchJson(`${apiBase}family/web/v1/subject_marks?student_id=${studentId}`, { headers: reqHeaders }),
      fetchJson(`${apiBase}family/web/v1/periods_schedules?student_id=${studentId}&from=${isoDay(now)}&to=${isoDay(shiftDays(now, 90))}`, { headers: reqHeaders })
    ]);

    let finalSubjRes = subjRes;
    if (!finalSubjRes.ok || !finalSubjRes.json) {
      finalSubjRes = await fetchJson(`${apiBase}family/web/v1/subject_marks/short?student_id=${studentId}`, { headers: reqHeaders }).catch(() => ({ ok: false }));
    }

    let visits = null;
    try {
      const contractId = (profRes.json.profile && profRes.json.profile.contract_id) || child.contract_id || null;
      if (contractId) {
        const vRes = await fetchJson(`${apiBase}family/web/v1/visits?contract_id=${encodeURIComponent(contractId)}&from=${isoDay(fromVisits)}&to=${isoDay(now)}`, { headers: reqHeaders });
        if (vRes.ok && vRes.json && Array.isArray(vRes.json.payload)) {
          const flat = [];
          for (const dayEntry of vRes.json.payload) {
            const dStr = String(dayEntry.date || '').slice(0, 10);
            const list = Array.isArray(dayEntry.visits) ? dayEntry.visits : [];
            for (const v of list) {
              flat.push({
                date: dStr,
                inTime: String(v.in || '').slice(0, 5) || '—',
                outTime: String(v.out || '').slice(0, 5) || '—',
                duration: String(v.duration || '').trim() || '—',
                building: v.short_name || v.address || 'Школа',
                isWarning: Boolean(v.is_warning),
                note: v.is_warning ? 'Внимание' : (v.type || 'Вход / выход')
              });
            }
          }
          flat.sort((a, b) => b.date.localeCompare(a.date));
          visits = flat;
        }
      }
    } catch {}

    let ranking = null;
    try {
      const rankRes = await fetchJson(`${base}api/ej/rating/v1/rank/class?personId=${encodeURIComponent(personId)}&date=${isoDay(now)}`, { headers: reqHeaders });
      if (rankRes.ok && Array.isArray(rankRes.json)) {
        ranking = rankRes.json.map((r) => ({
          personId: String(r.personId || r.person_id || ''),
          place: Number(r.rank && r.rank.rankPlace) || 0,
          prevPlace: Number(r.previousRank && r.previousRank.rankPlace) || 0,
          avg: Number(r.rank && r.rank.averageMarkFive) || 0,
          isSelf: String(r.personId || r.person_id || '').toLowerCase() === String(personId).toLowerCase()
        })).filter((r) => r.place > 0).sort((a, b) => a.place - b.place);
      }
    } catch {}

    const prev = prevData || {};
    const rawEvents = evRes.ok ? ((evRes.json && (evRes.json.response || evRes.json.events || evRes.json)) || []) : null;
    const lessons = Array.isArray(rawEvents) ? rawEvents.map(mapRawEvent) : (prev.lessons || []);

    const homeworks = (hwRes.ok && hwRes.json && Array.isArray(hwRes.json.payload))
      ? hwRes.json.payload.map((h) => ({
          id: h.homework_entry_student_id || h.homework_entry_id || Math.random(),
          subjectName: h.subject_name || 'Предмет',
          homework: h.homework || '',
          description: h.description || '',
          date: String(h.date || isoDay(now)).slice(0, 10),
          isDone: Boolean(h.is_done)
        }))
      : (prev.homeworks || []);

    const marks = (mkRes.ok && mkRes.json && Array.isArray(mkRes.json.payload))
      ? mkRes.json.payload.map((m) => ({
          id: m.id || Math.random(),
          subjectId: m.subject_id || 0,
          subjectName: m.subject_name || 'Предмет',
          value: Number(m.value) || 0,
          weight: Math.max(1, Number(m.weight || 1)),
          date: String(m.date || m.lesson_date || isoDay(now)).slice(0, 10),
          comment: [m.control_form_name, m.comment].filter(Boolean).join(' · ')
        })).filter((m) => m.value > 0)
      : (prev.marks || []);

    const subjRaw = finalSubjRes && finalSubjRes.ok
      ? (Array.isArray(finalSubjRes.json) ? finalSubjRes.json : (finalSubjRes.json && finalSubjRes.json.payload) || [])
      : null;
    const subjectMarks = normalizeSubjectMarks(subjRaw) || (prev.subjectMarks || []);

    const holidays = (perRes.ok && Array.isArray(perRes.json))
      ? perRes.json.filter((p) => p.type === 'HOLIDAY' || (p.title && p.title.toLowerCase().includes('каникул'))).map((p) => ({
          title: p.title || 'Каникулы',
          date: String(p.begin_date || p.date || '').slice(0, 10)
        }))
      : (prev.holidays || []);

    return {
      profile: {
        name: [child.last_name, child.first_name].filter(Boolean).join(' ') || 'Ученик',
        fullName: [child.last_name, child.first_name, child.middle_name].filter(Boolean).join(' ') || 'Ученик',
        className: child.class_name || '',
        classLevelId: Number(child.class_level_id) || 0,
        school: (child.school && child.school.short_name) || '',
        studentId,
        profileId,
        personId,
        mesRole
      },
      lessons,
      homeworks,
      marks,
      subjectMarks,
      visits: visits !== null ? visits : (prev.visits || []),
      ranking: ranking !== null ? ranking : (prev.ranking || []),
      holidays,
      loadedRange: { from: isoDay(fromEv), to: isoDay(toEv) }
    };
  }

  async function fetchWeekEvents(auth, profile, anchorDate) {
    if (!auth || auth.demo || !profile || !profile.personId) return null;
    const base = portalBase(auth.diary);
    const mon = getMonday(anchorDate);
    const sun = shiftDays(mon, 6);
    const headers = makeWebHeaders(auth.token, {
      'profile-id': String(profile.profileId || profile.studentId || ''),
      'x-mes-role': profile.mesRole || 'student'
    });
    const res = await fetchJson(
      `${base}api/eventcalendar/v1/api/events?person_ids=${encodeURIComponent(profile.personId)}&begin_date=${isoDay(mon)}&end_date=${isoDay(sun)}&expand=homework,marks`,
      { headers }
    );
    if (!res.ok || !res.json) return null;
    const raw = res.json.response || res.json.events || res.json;
    if (!Array.isArray(raw)) return null;
    return {
      from: isoDay(mon),
      to: isoDay(sun),
      lessons: raw.map(mapRawEvent)
    };
  }

  async function toggleHomeworkDone(auth, homeworkId, makeDone) {
    if (!auth || auth.demo) return true;
    const numId = Number(homeworkId);
    if (!Number.isInteger(numId) || numId <= 0) return false;
    const base = portalBase(auth.diary);
    const res = await fetch(`${base}api/family/web/v1/homeworks/${numId}/done`, {
      method: makeDone ? 'POST' : 'DELETE',
      headers: makeWebHeaders(auth.token)
    });
    return res.ok;
  }

  /* =========================
     AUTO-GDZ HELPER
     ========================= */
  function mapSubjectToGdz(rawSubject) {
    const lower = String(rawSubject || '').toLowerCase().replace(/ё/g, 'е').trim();
    if (!lower || lower === 'изо' || lower === 'труд' || EXCLUDED_GDZ_SUBJECTS.some((t) => lower.includes(t))) return null;
    if (lower.includes('алгебр')) return { canonical: 'Алгебра', slug: 'algebra' };
    if (lower.includes('геометр')) return { canonical: 'Геометрия', slug: 'geometria' };
    if (lower.includes('вероятност') && lower.includes('статист')) return { canonical: 'Вероятность и статистика', slug: 'matematika' };
    if (lower.includes('матем')) return { canonical: 'Математика', slug: 'matematika' };
    if ((lower.includes('русск') || lower.includes('рус.')) && (lower.includes('язык') || lower.includes('яз') || lower === 'русский' || lower === 'рус.')) return { canonical: 'Русский язык', slug: 'russkii_yazik' };
    if (lower.includes('литератур') || lower === 'лит.' || lower === 'лит-ра') return { canonical: 'Литература', slug: 'literatura' };
    if (lower.includes('англ') || lower.includes('иностранн') || lower.includes('english')) return { canonical: 'Английский язык', slug: 'english' };
    if (lower.includes('немец')) return { canonical: 'Немецкий язык', slug: 'nemeckiy_yazik' };
    if (lower.includes('француз')) return { canonical: 'Французский язык', slug: 'francuzskiy_yazik' };
    if (lower.includes('испанск')) return { canonical: 'Испанский язык', slug: 'spanish' };
    if (lower.includes('физик') || lower === 'физ.') return { canonical: 'Физика', slug: 'fizika' };
    if (lower.includes('хими')) return { canonical: 'Химия', slug: 'himiya' };
    if (lower.includes('биолог') || lower === 'биол.') return { canonical: 'Биология', slug: 'biologiya' };
    if (lower.includes('географ') || lower === 'геогр.') return { canonical: 'География', slug: 'geografiya' };
    if (lower.includes('истори') || lower === 'ист.') return { canonical: 'История', slug: 'istoriya' };
    if (lower.includes('обществозн') || lower.includes('обществ.')) return { canonical: 'Обществознание', slug: 'obshhestvoznanie' };
    if (lower.includes('информат') || lower === 'инф.') return { canonical: 'Информатика', slug: 'informatika' };
    if (lower.includes('окружающ')) return { canonical: 'Окружающий мир', slug: 'okruzhajushhij_mir' };
    if (lower.includes('черчен')) return { canonical: 'Черчение', slug: 'cherchenie' };
    return null;
  }

  function resolveGrade(profile, overrideGrade) {
    const ov = Number(overrideGrade) || 0;
    if (ov >= 1 && ov <= 11) return ov;
    if (!profile) return null;
    const lvl = Number(profile.classLevelId) || 0;
    if (lvl >= 1 && lvl <= 11) return lvl;
    const m = String(profile.className || '').trim().match(/^\s*(\d{1,2})/);
    if (m) {
      const g = Number(m[1]);
      if (g >= 1 && g <= 11) return g;
    }
    return null;
  }

  function expandGdzNumbers(rawGroup) {
    const out = [];
    const normalized = String(rawGroup || '')
      .replace(/\([^)]*\)/g, ' ')
      .replace(/\s+(?<![а-яёa-z])и(?![а-яёa-z])\s+/gi, ',')
      .replace(/[а-яёa-z]+/gi, '');
    for (const part of normalized.split(/[,;]/)) {
      const clean = part.trim();
      if (!clean) continue;
      const r = clean.split(/[-–—]/);
      if (r.length === 2) {
        const s = Number(r[0].trim());
        const e = Number(r[1].trim());
        if (Number.isInteger(s) && Number.isInteger(e) && s > 0 && e >= s) {
          if (e - s >= 1 && e - s <= 5) {
            for (let n = s; n <= e; n++) out.push(String(n));
          } else {
            out.push(String(s));
            if (e !== s) out.push(String(e));
          }
          continue;
        }
      }
      const single = Number(clean);
      if (Number.isInteger(single) && single > 0) out.push(String(single));
    }
    return out;
  }

  function extractHomeworkTasks(text) {
    const combined = String(text || '').trim();
    if (!combined) return [];
    const scrubbed = combined
      .replace(/\b\d{1,2}\.\d{1,2}(?:\.\d{2,4})?\b/g, ' ')
      .replace(/\b\d{1,2}:\d{2}\b/g, ' ');
    const tasks = [];
    const seen = new Set();

    const exRe = /(?:№+|номер(?:а|ов)?|упр(?:ажнени[еяй])?\.?|зад(?:ач[аи]|ани[еяй])?\.?|ex\.?|task)\s*([0-9]{1,4}[а-яёa-z]?(?:\([^)]*\))?(?:(?:\s*[-–—,;]|\s+(?<![а-яёa-z])и(?![а-яёa-z]))\s*[0-9]{1,4}[а-яёa-z]?(?:\([^)]*\))?)*)/gi;
    const pgRe = /(?:стр(?:аниц[аы])?\.?|(?:^|[\s,(])с\.|(?:^|[\s,(])p\.)\s*([0-9]{1,4}(?:\s*[-–—]\s*[0-9]{1,4})?)/gi;
    const prRe = /(?:§+|пар(?:аграф)?\.?|(?:^|[\s,(])п\.)\s*([0-9]{1,3}(?:\s*[-–—]\s*[0-9]{1,3})?)/gi;

    let m;
    while ((m = exRe.exec(scrubbed)) !== null) {
      const isUpr = m[0].trim().toLowerCase().startsWith('упр');
      for (const n of expandGdzNumbers(m[1])) {
        const num = Number(n);
        if (num >= 1900 && num <= 2100) continue;
        const k = `ex:${n}`;
        if (!seen.has(k)) {
          seen.add(k);
          tasks.push({ kind: 'ex', number: n, label: isUpr ? `Упр. ${n}` : `№ ${n}` });
        }
      }
    }
    while ((m = pgRe.exec(scrubbed)) !== null) {
      for (const n of expandGdzNumbers(m[1])) {
        const k = `pg:${n}`;
        if (!seen.has(k)) {
          seen.add(k);
          tasks.push({ kind: 'pg', number: n, label: `Стр. ${n}` });
        }
      }
    }
    while ((m = prRe.exec(scrubbed)) !== null) {
      for (const n of expandGdzNumbers(m[1])) {
        const k = `pr:${n}`;
        if (!seen.has(k)) {
          seen.add(k);
          tasks.push({ kind: 'pr', number: n, label: `§ ${n}` });
        }
      }
    }
    return tasks.slice(0, 6);
  }

  function resolveHomeworkGdz(subjectName, hwText, profile, gradeOverride) {
    const mapped = mapSubjectToGdz(subjectName);
    if (!mapped) return null;
    const grade = resolveGrade(profile, gradeOverride);
    const catalogUrl = grade ? `https://gdz.ru/class-${grade}/${mapped.slug}/` : 'https://gdz.ru/';
    const tasks = extractHomeworkTasks(hwText);
    const isWorkbook = /(?:рабоч(?:ая|ей)\s*тетрад|workbook|(?<![а-яёa-z])рт(?![а-яёa-z])|(?<![a-z])wb(?![a-z]))/i.test(String(hwText || ''));
    return {
      canonical: mapped.canonical,
      slug: mapped.slug,
      grade,
      catalogUrl,
      isWorkbook,
      tasks
    };
  }

  /* =========================
     ICS EXPORT
     ========================= */
  function buildWeekIcs(lessons, anchorDate) {
    const mon = getMonday(anchorDate);
    const sun = shiftDays(mon, 6);
    const fromKey = isoDay(mon);
    const toKey = isoDay(sun);
    const pad = (n) => String(n).padStart(2, '0');
    const toUtc = (iso) => {
      const d = new Date(iso);
      if (Number.isNaN(d.getTime())) return null;
      return `${d.getUTCFullYear()}${pad(d.getUTCMonth() + 1)}${pad(d.getUTCDate())}T${pad(d.getUTCHours())}${pad(d.getUTCMinutes())}00Z`;
    };
    const esc = (s) => String(s || '').replace(/\\/g, '\\\\').replace(/;/g, '\\;').replace(/,/g, '\\,').replace(/\n/g, '\\n');
    const lines = [
      'BEGIN:VCALENDAR',
      'VERSION:2.0',
      'PRODID:-//MySchool Clean//Web//RU',
      'CALSCALE:GREGORIAN'
    ];
    let count = 0;
    (lessons || []).forEach((l) => {
      if (l.cancelled) return;
      const dayKey = String(l.start || '').slice(0, 10);
      if (dayKey < fromKey || dayKey > toKey) return;
      const dtStart = toUtc(l.start);
      const dtEnd = toUtc(l.finish);
      if (!dtStart || !dtEnd) return;
      count++;
      lines.push(
        'BEGIN:VEVENT',
        `UID:${l.id}-${dayKey}@myschool-web`,
        `DTSTART:${dtStart}`,
        `DTEND:${dtEnd}`,
        `SUMMARY:${esc(l.subjectName)}`,
        `LOCATION:${esc(l.room ? `Каб. ${l.room}` : '')}`,
        `DESCRIPTION:${esc([l.lessonTheme, l.hw ? `ДЗ: ${l.hw}` : ''].filter(Boolean).join('\n'))}`,
        'END:VEVENT'
      );
    });
    lines.push('END:VCALENDAR');
    return { content: lines.join('\r\n') + '\r\n', count, filename: `raspisanie-${fromKey}.ics` };
  }

  /* =========================
     REALISTIC DEMO DATA
     ========================= */
  function buildDemoData() {
    const today = new Date();
    const monday = getMonday(today);
    const dow = (today.getDay() + 6) % 7;

    const templates = [
      [
        { subj: 'Алгебра', s: '08:30', f: '09:15', room: '304', teacher: 'Иванова Е. В.', theme: 'Квадратные неравенства и метод интервалов', mark: '5', w: 2, hw: 'Номера 412 и 415, выучить правило знаков', ctrl: false },
        { subj: 'Русский язык', s: '09:25', f: '10:10', room: '211', teacher: 'Смирнова О. А.', theme: 'Сложноподчинённые предложения с несколькими придаточными', mark: null, hw: 'Упр. 88 (а, б), подчеркнуть грамматические основы', ctrl: false },
        { subj: 'Физика', s: '10:30', f: '11:15', room: '402', teacher: 'Петров А. Н.', theme: 'Закон Ома для участка цепи', mark: '5', w: 3, hw: '§ 19, задачи 1-3 в тетради', ctrl: true, clabel: 'Лабораторная' },
        { subj: 'История', s: '11:35', f: '12:20', room: '116', teacher: 'Кузнецова Т. С.', theme: 'Эпоха реформ второй половины XIX века', mark: '4', w: 1, hw: 'Конспект главы 6, вопросы в конце параграфа', ctrl: false },
        { subj: 'Информатика', s: '12:30', f: '13:15', room: '205', teacher: 'Волков Д. М.', theme: 'Поиск в ширину на графах', mark: null, hw: 'Решить две задачи на обход графа', ctrl: false }
      ],
      [
        { subj: 'Геометрия', s: '08:30', f: '09:15', room: '304', teacher: 'Иванова Е. В.', theme: 'Теорема косинусов и решение треугольников', mark: null, hw: '№ 1025, № 1027 — записать решение с чертежом', ctrl: false },
        { subj: 'Английский язык', s: '09:25', f: '10:10', room: '108', teacher: 'Белова М. К.', theme: 'Проверочная: Conditionals', mark: '5', w: 2, hw: 'РТ стр. 14, упр. 3, написать короткое эссе', ctrl: true, clabel: 'Проверочная' },
        { subj: 'Литература', s: '10:30', f: '11:15', room: '211', teacher: 'Смирнова О. А.', theme: 'Лирические отступления и образ рассказчика', mark: null, hw: 'Прочитать главы 3-4, отметить ключевые цитаты', ctrl: false },
        { subj: 'Химия', s: '11:35', f: '12:20', room: '318', teacher: 'Соколов И. П.', theme: 'Окислительно-восстановительные реакции', mark: '4', w: 1, hw: 'Уравнять 5 реакций методом электронного баланса', ctrl: false }
      ],
      [
        { subj: 'Алгебра', s: '08:30', f: '09:15', room: '304', teacher: 'Иванова Е. В.', theme: 'Системы рациональных неравенств', mark: null, hw: '№ 421-423, повторить теорему Виета', ctrl: false },
        { subj: 'Физика', s: '09:25', f: '10:10', room: '402', teacher: 'Петров А. Н.', theme: 'Последовательное и параллельное соединение проводников', mark: null, hw: '§ 20, задачи 4-6', ctrl: false },
        { subj: 'Биология', s: '10:30', f: '11:15', room: '312', teacher: 'Орлова Н. И.', theme: 'Строение и функции нервной системы', mark: '5', w: 1, hw: 'Зарисовать схему рефлекторной дуги', ctrl: false },
        { subj: 'Обществознание', s: '11:35', f: '12:20', room: '119', teacher: 'Кузнецова Т. С.', theme: 'Правовое государство и разделение властей', mark: null, hw: '§ 12, разобрать ситуацию на стр. 94', ctrl: false },
        { subj: 'Физкультура', s: '12:30', f: '13:15', room: 'Зал', teacher: 'Морозов С. В.', theme: 'Волейбол: приём и передача мяча', mark: null, hw: '', ctrl: false }
      ]
    ];

    const lessons = [];
    for (let d = 0; d < 12; d++) {
      if (d === 5 || d === 6) continue;
      const dt = shiftDays(monday, d);
      const dayKey = isoDay(dt);
      const list = templates[d % templates.length];
      list.forEach((item, idx) => {
        const isBigCtrl = d === 8 && idx === 0;
        lessons.push({
          id: (d + 1) * 100 + idx,
          subjectId: (idx % 6) + 1,
          subjectName: item.subj,
          start: `${dayKey}T${item.s}:00`,
          finish: `${dayKey}T${item.f}:00`,
          room: item.room,
          teacher: item.teacher,
          lessonTheme: isBigCtrl ? 'Итоговая контрольная работа по теме «Неравенства»' : item.theme,
          marks: (d === dow && item.mark) ? [{ value: item.mark, weight: item.w || 1, comment: item.clabel || 'Работа на уроке' }] : [],
          mark: d === dow ? item.mark : null,
          hw: item.hw,
          isControl: Boolean(item.ctrl || isBigCtrl),
          controlLabel: isBigCtrl ? 'Контрольная' : (item.clabel || ''),
          isMissed: d === 0 && idx === 4,
          cancelled: false,
          replaced: d === dow && idx === 2
        });
      });
    }

    const todayStr = isoDay(today);
    const yesterdayStr = isoDay(shiftDays(today, -1));
    const tomorrowStr = isoDay(shiftDays(today, 1));
    const in3Str = isoDay(shiftDays(today, 3));

    const homeworks = [
      { id: 201, subjectName: 'Алгебра', homework: 'Номера 412 и 415 — подготовка к контрольной работе', date: todayStr, isDone: false },
      { id: 202, subjectName: 'Русский язык', homework: 'Упр. 88 (а, б), синтаксический разбор предложений', date: todayStr, isDone: true },
      { id: 203, subjectName: 'Физика', homework: 'Параграф 19, задачи 1-3 на закон Ома', date: yesterdayStr, isDone: false },
      { id: 204, subjectName: 'Геометрия', homework: '№ 1025, № 1027 с чертежом и доказательством', date: tomorrowStr, isDone: false },
      { id: 205, subjectName: 'Английский язык', homework: 'РТ стр. 14, упр. 3 — подготовить короткое эссе', date: tomorrowStr, isDone: false },
      { id: 206, subjectName: 'Информатика', homework: 'Решить 2 задачи на поиск в ширину (BFS)', date: tomorrowStr, isDone: true },
      { id: 207, subjectName: 'Химия', homework: 'Уравнять 5 реакций методом электронного баланса', date: in3Str, isDone: false }
    ];

    const marks = [
      { id: 301, subjectId: 1, subjectName: 'Алгебра', value: 5, weight: 2, date: todayStr, comment: 'Контрольная работа' },
      { id: 302, subjectId: 3, subjectName: 'Физика', value: 5, weight: 3, date: isoDay(shiftDays(today, -1)), comment: 'Лабораторная работа' },
      { id: 303, subjectId: 4, subjectName: 'История', value: 4, weight: 1, date: isoDay(shiftDays(today, -2)), comment: 'Устный ответ' },
      { id: 304, subjectId: 6, subjectName: 'Английский язык', value: 5, weight: 2, date: isoDay(shiftDays(today, -4)), comment: 'Проверочная работа' },
      { id: 305, subjectId: 1, subjectName: 'Алгебра', value: 4, weight: 2, date: isoDay(shiftDays(today, -6)), comment: 'Самостоятельная работа' },
      { id: 306, subjectId: 2, subjectName: 'Русский язык', value: 5, weight: 2, date: isoDay(shiftDays(today, -7)), comment: 'Диктант' },
      { id: 307, subjectId: 3, subjectName: 'Физика', value: 4, weight: 2, date: isoDay(shiftDays(today, -9)), comment: 'Решение задач' },
      { id: 308, subjectId: 4, subjectName: 'История', value: 3, weight: 1, date: isoDay(shiftDays(today, -12)), comment: 'Тест по датам' },
      { id: 309, subjectId: 5, subjectName: 'Информатика', value: 5, weight: 2, date: isoDay(shiftDays(today, -15)), comment: 'Практическая работа' },
      { id: 310, subjectId: 1, subjectName: 'Алгебра', value: 5, weight: 1, date: isoDay(shiftDays(today, -17)), comment: 'Работа у доски' },
      { id: 311, subjectId: 2, subjectName: 'Русский язык', value: 5, weight: 1, date: isoDay(shiftDays(today, -20)), comment: 'Упражнение' },
      { id: 312, subjectId: 6, subjectName: 'Английский язык', value: 4, weight: 1, date: isoDay(shiftDays(today, -24)), comment: 'Аудирование' }
    ];

    const subjectMarks = [
      {
        subjectId: 1, subjectName: 'Алгебра', avg: 4.6, dynamic: 'UP', yearMark: '5', currentPeriodIdx: 1,
        periods: [
          { title: 'I четв.', avg: 4.4, fixedValue: '4', marks: [] },
          { title: 'II четв.', avg: 4.6, fixedValue: '', marks: [] }
        ],
        marks: [
          { id: 11, value: 5, weight: 1, date: isoDay(shiftDays(today, -17)), comment: 'Работа у доски' },
          { id: 12, value: 4, weight: 2, date: isoDay(shiftDays(today, -6)), comment: 'Самостоятельная' },
          { id: 13, value: 5, weight: 2, date: todayStr, comment: 'Контрольная' }
        ]
      },
      {
        subjectId: 2, subjectName: 'Русский язык', avg: 4.8, dynamic: 'UP', yearMark: '5', currentPeriodIdx: 1,
        periods: [
          { title: 'I четв.', avg: 4.65, fixedValue: '5', marks: [] },
          { title: 'II четв.', avg: 4.8, fixedValue: '', marks: [] }
        ],
        marks: [
          { id: 21, value: 5, weight: 1, date: isoDay(shiftDays(today, -20)), comment: 'Упражнение' },
          { id: 22, value: 4, weight: 1, date: isoDay(shiftDays(today, -11)), comment: 'Изложение' },
          { id: 23, value: 5, weight: 2, date: isoDay(shiftDays(today, -7)), comment: 'Диктант' }
        ]
      },
      {
        subjectId: 3, subjectName: 'Физика', avg: 4.6, dynamic: 'UP', yearMark: '5', currentPeriodIdx: 1,
        periods: [
          { title: 'I четв.', avg: 4.35, fixedValue: '4', marks: [] },
          { title: 'II четв.', avg: 4.6, fixedValue: '', marks: [] }
        ],
        marks: [
          { id: 31, value: 4, weight: 2, date: isoDay(shiftDays(today, -9)), comment: 'Задачи' },
          { id: 32, value: 5, weight: 3, date: isoDay(shiftDays(today, -1)), comment: 'Лабораторная' }
        ]
      },
      {
        subjectId: 4, subjectName: 'История', avg: 3.75, dynamic: 'DOWN', yearMark: '4', currentPeriodIdx: 1,
        periods: [
          { title: 'I четв.', avg: 4.2, fixedValue: '4', marks: [] },
          { title: 'II четв.', avg: 3.75, fixedValue: '', marks: [] }
        ],
        marks: [
          { id: 41, value: 3, weight: 1, date: isoDay(shiftDays(today, -12)), comment: 'Тест по датам' },
          { id: 42, value: 4, weight: 1, date: isoDay(shiftDays(today, -2)), comment: 'Устный ответ' },
          { id: 43, value: 4, weight: 2, date: isoDay(shiftDays(today, -14)), comment: 'Семинар' }
        ]
      },
      {
        subjectId: 5, subjectName: 'Информатика', avg: 5.0, dynamic: 'UP', yearMark: '5', currentPeriodIdx: 1,
        periods: [
          { title: 'I четв.', avg: 4.9, fixedValue: '5', marks: [] },
          { title: 'II четв.', avg: 5.0, fixedValue: '', marks: [] }
        ],
        marks: [
          { id: 51, value: 5, weight: 2, date: isoDay(shiftDays(today, -15)), comment: 'Практическая' },
          { id: 52, value: 5, weight: 1, date: isoDay(shiftDays(today, -5)), comment: 'Опрос' }
        ]
      },
      {
        subjectId: 6, subjectName: 'Английский язык', avg: 4.67, dynamic: 'UP', yearMark: '5', currentPeriodIdx: 1,
        periods: [
          { title: 'I четв.', avg: 4.55, fixedValue: '5', marks: [] },
          { title: 'II четв.', avg: 4.67, fixedValue: '', marks: [] }
        ],
        marks: [
          { id: 61, value: 4, weight: 1, date: isoDay(shiftDays(today, -24)), comment: 'Аудирование' },
          { id: 62, value: 5, weight: 2, date: isoDay(shiftDays(today, -4)), comment: 'Проверочная' }
        ]
      }
    ];

    const visits = [
      { date: todayStr, inTime: '08:14', outTime: '13:22', duration: '5 ч 08 м', building: 'Главный корпус', isWarning: false, note: 'Вход и выход' },
      { date: isoDay(shiftDays(today, -1)), inTime: '08:19', outTime: '14:05', duration: '5 ч 46 м', building: 'Главный корпус', isWarning: false, note: 'Вход и выход' },
      { date: isoDay(shiftDays(today, -2)), inTime: '08:37', outTime: '13:18', duration: '4 ч 41 м', building: 'Главный корпус', isWarning: true, note: 'Опоздание 7 мин' },
      { date: isoDay(shiftDays(today, -3)), inTime: '08:12', outTime: '13:25', duration: '5 ч 13 м', building: 'Главный корпус', isWarning: false, note: 'Вход и выход' },
      { date: isoDay(shiftDays(today, -4)), inTime: '08:21', outTime: '12:30', duration: '4 ч 09 м', building: 'Главный корпус', isWarning: false, note: 'Вход и выход' }
    ];

    const ranking = [
      { personId: 'demo-p1', place: 1, prevPlace: 1, avg: 4.92, isSelf: false, demoName: 'Алина Соколова' },
      { personId: 'demo-p2', place: 2, prevPlace: 3, avg: 4.78, isSelf: false, demoName: 'Дмитрий Орлов' },
      { personId: 'demo-self', place: 3, prevPlace: 4, avg: 4.64, isSelf: true, demoName: 'Демо Ученик' },
      { personId: 'demo-p4', place: 4, prevPlace: 2, avg: 4.55, isSelf: false, demoName: 'София Морозова' },
      { personId: 'demo-p5', place: 5, prevPlace: 5, avg: 4.41, isSelf: false, demoName: 'Артём Волков' },
      { personId: 'demo-p6', place: 6, prevPlace: 7, avg: 4.28, isSelf: false, demoName: 'Екатерина Лебедева' },
      { personId: 'demo-p7', place: 7, prevPlace: 6, avg: 4.12, isSelf: false, demoName: 'Максим Новиков' }
    ];

    return {
      profile: {
        name: 'Демо Ученик',
        fullName: 'Демо Ученик',
        className: '9А',
        classLevelId: 9,
        school: 'Лицей № 1',
        personId: 'demo-self',
        mesRole: 'student'
      },
      lessons,
      homeworks,
      marks,
      subjectMarks,
      visits,
      ranking,
      holidays: [{ title: 'Зимние каникулы', date: isoDay(shiftDays(today, 9)) }],
      loadedRange: { from: isoDay(monday), to: isoDay(shiftDays(monday, 14)) }
    };
  }

  window.MySchoolWebAPI = {
    TEST_KEYWORDS_RE,
    isoDay,
    shiftDays,
    getMonday,
    decodeJwtPayload,
    detectDiaryFromToken,
    sanitizeToken,
    fetchLiveData,
    fetchWeekEvents,
    toggleHomeworkDone,
    resolveHomeworkGdz,
    buildWeekIcs,
    buildDemoData
  };
})();
