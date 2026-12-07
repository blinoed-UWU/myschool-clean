(function () {
  function isoDay(d) {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function buildDemoData() {
    const today = new Date();
    const todayStr = isoDay(today);
    const lessons = [
      { id: 101, subjectName: 'Алгебра', start: `${todayStr}T08:30:00`, finish: `${todayStr}T09:15:00`, room: '304', mark: '5', hw: 'Номера 412, 415' },
      { id: 102, subjectName: 'Русский язык', start: `${todayStr}T09:25:00`, finish: `${todayStr}T10:10:00`, room: '211', mark: null, hw: 'Упражнение 88' },
      { id: 103, subjectName: 'Физика', start: `${todayStr}T10:30:00`, finish: `${todayStr}T11:15:00`, room: '402', mark: '5', hw: 'Параграф 19, задачи 1-3' },
      { id: 104, subjectName: 'История', start: `${todayStr}T11:35:00`, finish: `${todayStr}T12:20:00`, room: '115', mark: '4', hw: 'Конспект главы 6' },
      { id: 105, subjectName: 'Информатика', start: `${todayStr}T12:30:00`, finish: `${todayStr}T13:15:00`, room: '205', mark: null, hw: 'Решить 2 задачи на графы' }
    ];
    const homeworks = lessons.map((l, idx) => ({
      id: 200 + idx,
      subjectName: l.subjectName,
      homework: l.hw,
      date: todayStr,
      isDone: idx === 1
    }));
    const marks = [
      { id: 301, subjectName: 'Алгебра', value: '5', weight: 2, date: todayStr, comment: 'Контрольная работа' },
      { id: 302, subjectName: 'Физика', value: '5', weight: 1, date: todayStr, comment: 'Лабораторная' },
      { id: 303, subjectName: 'История', value: '4', weight: 1, date: todayStr, comment: 'Устный ответ' },
      { id: 304, subjectName: 'Английский', value: '5', weight: 1, date: todayStr, comment: 'Эссе' }
    ];
    return { lessons, homeworks, marks, holidays: [] };
  }

  async function fetchLiveData(sessionAuth) {
    const base = sessionAuth.diary === 'mosreg' ? 'https://authedu.mosreg.ru/api/' : 'https://school.mos.ru/api/';
    const headers = {
      'Authorization': `Bearer ${sessionAuth.token}`,
      'auth-token': sessionAuth.token,
      'Accept': 'application/json'
    };
    const profRes = await window.myschool.apiRequest({
      url: `${base}family/mobile/v1/profile`,
      headers
    });
    if (!profRes.ok || !profRes.json) {
      throw new Error(`HTTP ${profRes.status || 'ERR'}`);
    }
    const child = (profRes.json.children && profRes.json.children[0]) || {};
    const studentId = child.studentId || child.id;
    const now = new Date();
    const from = new Date(now.getTime() - 7 * 86400000);
    const to = new Date(now.getTime() + 14 * 86400000);

    const [evRes, hwRes, mkRes] = await Promise.all([
      window.myschool.apiRequest({
        url: `${base}family/mobile/v1/schedule?student_id=${studentId}&date=${isoDay(now)}`,
        headers
      }),
      window.myschool.apiRequest({
        url: `${base}family/mobile/v1/homeworks?student_id=${studentId}&from=${isoDay(from)}&to=${isoDay(to)}`,
        headers
      }),
      window.myschool.apiRequest({
        url: `${base}family/mobile/v1/marks?student_id=${studentId}&from=${isoDay(from)}&to=${isoDay(now)}`,
        headers
      })
    ]);

    const lessons = ((evRes.json && evRes.json.activities) || []).map((a, i) => ({
      id: a.id || i + 1,
      subjectName: (a.lesson && a.lesson.subject_name) || a.title || 'Урок',
      start: a.begin_utc || '',
      finish: a.end_utc || '',
      room: a.room_number || '',
      mark: null,
      hw: ''
    }));
    const homeworks = ((hwRes.json && hwRes.json.payload) || []).map((h) => ({
      id: h.homework_entry_student_id || Math.random(),
      subjectName: h.subject_name || 'Предмет',
      homework: h.homework || '',
      date: h.date || isoDay(now),
      isDone: Boolean(h.is_done)
    }));
    const marks = ((mkRes.json && mkRes.json.payload) || []).map((m) => ({
      id: m.id || Math.random(),
      subjectName: m.subject_name || 'Предмет',
      value: String(m.value || ''),
      weight: Number(m.weight || 1),
      date: m.lesson_date || isoDay(now),
      comment: m.control_form_name || ''
    }));

    return { lessons, homeworks, marks, holidays: [] };
  }

  window.MySchoolAPI = { isoDay, buildDemoData, fetchLiveData };
})();
