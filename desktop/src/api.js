(function () {
  function isoDay(d) {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function buildDemoData() {
    const today = new Date();
    const lessons = [];
    const dow = (today.getDay() + 6) % 7;
    const monday = new Date(today.getTime() - dow * 86400000);

    const templates = [
      [
        { subj: 'Алгебра', s: '08:30', f: '09:15', room: '304', teacher: 'Иванова Е.В.', mark: '5', hw: 'Номера 412, 415' },
        { subj: 'Русский язык', s: '09:25', f: '10:10', room: '211', teacher: 'Смирнова О.А.', mark: null, hw: 'Упражнение 88' },
        { subj: 'Физика', s: '10:30', f: '11:15', room: '402', teacher: 'Петров А.С.', mark: '5', hw: 'Параграф 19, задачи 1-3' },
        { subj: 'История', s: '11:35', f: '12:20', room: '115', teacher: 'Козлова Н.И.', mark: '4', hw: 'Конспект главы 6' },
        { subj: 'Информатика', s: '12:30', f: '13:15', room: '205', teacher: 'Волков Д.М.', mark: null, hw: 'Решить 2 задачи на графы' }
      ],
      [
        { subj: 'Геометрия', s: '08:30', f: '09:15', room: '304', teacher: 'Иванова Е.В.', mark: null, hw: 'Теорема косинусов, № 1025' },
        { subj: 'Английский язык', s: '09:25', f: '10:10', room: '108', teacher: 'Белова М.К.', mark: '5', hw: 'Essay: Space exploration' },
        { subj: 'Литература', s: '10:30', f: '11:15', room: '211', teacher: 'Смирнова О.А.', mark: null, hw: 'Прочитать главы 3-4' },
        { subj: 'Химия', s: '11:35', f: '12:20', room: '318', teacher: 'Соколов И.П.', mark: '4', hw: 'Уравнения реакций' }
      ]
    ];

    for (let d = 0; d < 5; d++) {
      const dateObj = new Date(monday.getTime() + d * 86400000);
      const dayKey = isoDay(dateObj);
      const list = templates[d % templates.length];
      list.forEach((item, idx) => {
        lessons.push({
          id: (d + 1) * 100 + idx,
          subjectId: idx + 1,
          subjectName: item.subj,
          start: `${dayKey}T${item.s}:00`,
          finish: `${dayKey}T${item.f}:00`,
          room: item.room,
          teacher: item.teacher,
          mark: d === dow ? item.mark : null,
          hw: item.hw
        });
      });
    }

    const todayStr = isoDay(today);
    const homeworks = [
      { id: 201, subjectName: 'Алгебра', homework: 'Номера 412, 415 — квадратные уравнения', date: todayStr, isDone: false },
      { id: 202, subjectName: 'Русский язык', homework: 'Упражнение 88, синтаксический разбор', date: todayStr, isDone: true },
      { id: 203, subjectName: 'Физика', homework: 'Параграф 19, задачи 1-3 на закон Ома', date: todayStr, isDone: false },
      { id: 204, subjectName: 'История', homework: 'Конспект главы 6', date: todayStr, isDone: false },
      { id: 205, subjectName: 'Информатика', homework: 'Решить 2 задачи на обход графа (BFS)', date: todayStr, isDone: false },
      { id: 206, subjectName: 'Английский язык', homework: 'Написать эссе 180 слов', date: todayStr, isDone: true }
    ];

    const marks = [
      { id: 301, subjectId: 1, subjectName: 'Алгебра', value: '5', weight: 2, date: todayStr, comment: 'Контрольная работа' },
      { id: 302, subjectId: 3, subjectName: 'Физика', value: '5', weight: 1, date: todayStr, comment: 'Лабораторная работа' },
      { id: 303, subjectId: 4, subjectName: 'История', value: '4', weight: 1, date: todayStr, comment: 'Устный ответ' },
      { id: 304, subjectId: 6, subjectName: 'Английский язык', value: '5', weight: 1, date: todayStr, comment: 'Эссе' },
      { id: 305, subjectId: 1, subjectName: 'Алгебра', value: '4', weight: 1, date: todayStr, comment: 'Самостоятельная' },
      { id: 306, subjectId: 2, subjectName: 'Русский язык', value: '5', weight: 1, date: todayStr, comment: 'Диктант' }
    ];

    const subjectMarks = [
      { subjectId: 1, subjectName: 'Алгебра', avg: 4.67, marks: [{ value: 5, weight: 2 }, { value: 4, weight: 1 }] },
      { subjectId: 2, subjectName: 'Русский язык', avg: 5.00, marks: [{ value: 5, weight: 1 }] },
      { subjectId: 3, subjectName: 'Физика', avg: 5.00, marks: [{ value: 5, weight: 1 }] },
      { subjectId: 4, subjectName: 'История', avg: 4.00, marks: [{ value: 4, weight: 1 }] },
      { subjectId: 6, subjectName: 'Английский язык', avg: 5.00, marks: [{ value: 5, weight: 1 }] }
    ];

    const futureHoliday = new Date(today.getTime() + 18 * 86400000);
    return {
      profile: { name: 'Демо-ученик', className: '9А', school: 'Лицей (Демо-режим)' },
      lessons,
      homeworks,
      marks,
      subjectMarks,
      holidays: [{ title: 'Зимние каникулы', date: isoDay(futureHoliday) }]
    };
  }

  async function fetchLiveData(sessionAuth) {
    const isMosreg = sessionAuth.diary === 'mosreg';
    const apiBase = isMosreg ? 'https://authedu.mosreg.ru/api/' : 'https://school.mos.ru/api/';
    const secBase = isMosreg ? 'https://authedu.mosreg.ru/' : 'https://school.mos.ru/';
    const headers = {
      'Authorization': `Bearer ${sessionAuth.token}`,
      'auth-token': sessionAuth.token,
      'X-Mes-Subsystem': 'familymp',
      'Client-Type': 'diary-mobile',
      'Accept': 'application/json'
    };

    const profRes = await window.myschool.apiRequest({
      url: `${apiBase}family/mobile/v1/profile`,
      headers
    });
    if (!profRes.ok || !profRes.json) {
      throw new Error(`HTTP ${profRes.status || 'ERR'}`);
    }
    const child = (profRes.json.children && profRes.json.children[0]) || {};
    const studentId = child.studentId || child.id;
    const personId = child.contingentGuid || child.personId || String(studentId);
    const profileId = (profRes.json.profile && profRes.json.profile.id) || studentId;

    const now = new Date();
    const from = new Date(now.getTime() - 14 * 86400000);
    const to = new Date(now.getTime() + 21 * 86400000);

    const [evRes, hwRes, mkRes, subjRes, perRes] = await Promise.all([
      window.myschool.apiRequest({
        url: `${secBase}api/eventcalendar/v1/api/events?person_ids=${encodeURIComponent(personId)}&begin_date=${isoDay(from)}&end_date=${isoDay(to)}&expand=homework,marks`,
        headers: Object.assign({}, headers, { 'X-Mes-Role': 'student' })
      }),
      window.myschool.apiRequest({
        url: `${apiBase}family/mobile/v1/homeworks?student_id=${studentId}&from=${isoDay(from)}&to=${isoDay(to)}`,
        headers
      }),
      window.myschool.apiRequest({
        url: `${apiBase}family/mobile/v1/marks?student_id=${studentId}&from=${isoDay(from)}&to=${isoDay(now)}`,
        headers
      }),
      window.myschool.apiRequest({
        url: `${apiBase}family/mobile/v1/subject_marks/short?student_id=${studentId}`,
        headers
      }),
      window.myschool.apiRequest({
        url: `${apiBase}family/mobile/v1/periods_schedules?student_id=${studentId}&from=${isoDay(now)}&to=${isoDay(new Date(now.getTime() + 90 * 86400000))}`,
        headers: Object.assign({}, headers, { 'profile-id': String(profileId) })
      })
    ]);

    const rawEvents = (evRes.json && (evRes.json.response || evRes.json.events || evRes.json)) || [];
    const lessons = (Array.isArray(rawEvents) ? rawEvents : []).map((a, i) => ({
      id: a.id || i + 1,
      subjectId: a.subject_id || 0,
      subjectName: a.subject_name || a.title || 'Урок',
      start: a.start_at || a.begin_utc || '',
      finish: a.finish_at || a.end_utc || '',
      room: a.room_number || a.place || '',
      teacher: '',
      mark: (a.marks && a.marks[0] && a.marks[0].value) || null,
      hw: (a.homework && a.homework.entries && a.homework.entries[0] && a.homework.entries[0].homework) || ''
    }));

    const homeworks = ((hwRes.json && hwRes.json.payload) || []).map((h) => ({
      id: h.homework_entry_student_id || h.homework_entry_id || Math.random(),
      subjectName: h.subject_name || 'Предмет',
      homework: h.homework || '',
      date: h.date || isoDay(now),
      isDone: Boolean(h.is_done)
    }));

    const marks = ((mkRes.json && mkRes.json.payload) || []).map((m) => ({
      id: m.id || Math.random(),
      subjectId: m.subject_id || 0,
      subjectName: m.subject_name || 'Предмет',
      value: String(m.value || ''),
      weight: Number(m.weight || 1),
      date: m.lesson_date || isoDay(now),
      comment: m.control_form_name || ''
    }));

    const subjectMarks = (Array.isArray(subjRes.json) ? subjRes.json : (subjRes.json && subjRes.json.payload) || []).map((s) => {
      const cp = s.current_period || {};
      const mList = (cp.marks || []).map((m) => ({ value: Number(m.value), weight: Number(m.weight || 1) })).filter((x) => !Number.isNaN(x.value));
      return {
        subjectId: s.subject_id || 0,
        subjectName: s.subject_name || 'Предмет',
        avg: Number(cp.value) || 0,
        marks: mList
      };
    });

    const holidays = (Array.isArray(perRes.json) ? perRes.json : []).filter((p) => p.type === 'HOLIDAY' || (p.title && p.title.toLowerCase().includes('каникул'))).map((p) => ({
      title: p.title || 'Каникулы',
      date: (p.begin_date || p.date || '').slice(0, 10)
    }));

    return {
      profile: {
        name: [child.last_name, child.first_name].filter(Boolean).join(' ') || 'Ученик',
        className: child.class_name || '',
        school: (child.school && child.school.short_name) || ''
      },
      lessons,
      homeworks,
      marks,
      subjectMarks,
      holidays
    };
  }

  async function toggleHomeworkDone(sessionAuth, homeworkId, makeDone) {
    if (!sessionAuth || sessionAuth.demo) return true;
    const isMosreg = sessionAuth.diary === 'mosreg';
    const apiBase = isMosreg ? 'https://authedu.mosreg.ru/api/' : 'https://school.mos.ru/api/';
    const res = await window.myschool.apiRequest({
      url: `${apiBase}family/mobile/v1/homeworks/${homeworkId}/done`,
      method: makeDone ? 'POST' : 'DELETE',
      headers: {
        'Authorization': `Bearer ${sessionAuth.token}`,
        'auth-token': sessionAuth.token,
        'X-Mes-Subsystem': 'familymp',
        'Client-Type': 'diary-mobile'
      }
    });
    return res.ok;
  }

  window.MySchoolAPI = { isoDay, buildDemoData, fetchLiveData, toggleHomeworkDone };
})();
