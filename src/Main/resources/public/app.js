const API = '/api/v1';
const files = {};

// Навигация
document.querySelectorAll('.nav-item').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.nav-item').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
    document.getElementById('view-' + btn.dataset.view).classList.add('active');
  });
});

// Загрузка файлов
document.querySelectorAll('.upload-card').forEach(card => {
  const kind = card.dataset.kind;
  const input = card.querySelector('input[type=file]');
  card.addEventListener('click', () => input.click());
  card.addEventListener('dragover', e => { e.preventDefault(); card.classList.add('dragover'); });
  card.addEventListener('dragleave', () => card.classList.remove('dragover'));
  card.addEventListener('drop', e => {
    e.preventDefault();
    card.classList.remove('dragover');
    if (e.dataTransfer.files.length) {
      input.files = e.dataTransfer.files;
      handleFile(kind, input.files[0], card);
    }
  });
  input.addEventListener('change', () => {
    if (input.files.length) handleFile(kind, input.files[0], card);
  });
});

function handleFile(kind, file, card) {
  files[kind] = file;
  card.querySelector('.upload-status').textContent = file.name;
  card.classList.add('loaded');
}

// Генерация
document.getElementById('generate-btn').addEventListener('click', async () => {
  const result = document.getElementById('result');
  result.classList.remove('hidden');
  result.textContent = 'Генерация...';
  const fd = new FormData();
  for (const [k, v] of Object.entries(files)) fd.append(k, v);
  const group = document.getElementById('group-input').value.trim();
  if (group) fd.append('group', group);

  try {
    const res = await fetch(API + '/reports/generate', { method: 'POST', body: fd });
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || 'Ошибка');
    result.innerHTML = `<a class="btn primary" href="${data.downloadUrl}">Скачать журнал</a>`;
  } catch (e) {
    result.textContent = 'Ошибка: ' + e.message;
  }
});

// Справочники
async function loadSubjects() {
  const list = document.getElementById('subject-list');
  const data = await (await fetch(API + '/catalog/subjects')).json();
  list.innerHTML = data.map(s => `
    <li>
      <span><b>${s.fgosName}</b>${s.scheduleName ? ' · ' + s.scheduleName : ''}</span>
      <button data-id="${s.id}" class="btn ghost delete-subject">✕</button>
    </li>`).join('');
  list.querySelectorAll('.delete-subject').forEach(b => b.addEventListener('click', async () => {
    await fetch(API + '/catalog/subjects/' + b.dataset.id, { method: 'DELETE' });
    loadSubjects();
  }));
}

async function loadTeachers() {
  const list = document.getElementById('teacher-list');
  const data = await (await fetch(API + '/catalog/teachers')).json();
  list.innerHTML = data.map(t => `
    <li>
      <span>${t.fullName}</span>
      <button data-id="${t.id}" class="btn ghost delete-teacher">✕</button>
    </li>`).join('');
  list.querySelectorAll('.delete-teacher').forEach(b => b.addEventListener('click', async () => {
    await fetch(API + '/catalog/teachers/' + b.dataset.id, { method: 'DELETE' });
    loadTeachers();
  }));
}

document.getElementById('subject-form').addEventListener('submit', async e => {
  e.preventDefault();
  const fd = new FormData(e.target);
  await fetch(API + '/catalog/subjects', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ fgosName: fd.get('fgosName'), scheduleName: fd.get('scheduleName') })
  });
  e.target.reset();
  loadSubjects();
});

document.getElementById('teacher-form').addEventListener('submit', async e => {
  e.preventDefault();
  const fd = new FormData(e.target);
  await fetch(API + '/catalog/teachers', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ fullName: fd.get('fullName') })
  });
  e.target.reset();
  loadTeachers();
});

// Health-check
(async function () {
  const dot = document.getElementById('health-dot');
  const text = document.getElementById('health-text');
  try {
    const r = await fetch(API + '/health');
    if (!r.ok) throw new Error();
    dot.classList.add('ok');
    text.textContent = 'Сервис доступен';
  } catch {
    dot.classList.add('err');
    text.textContent = 'Сервис недоступен';
  }
})();

loadSubjects();
loadTeachers();