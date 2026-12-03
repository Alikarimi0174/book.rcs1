const API_BASE = (() => {
  const host = window.location.hostname;
  if (host === 'app.mt-dev.ir' || host === 'mt-dev.ir' || host === 'www.mt-dev.ir') {
    return 'https://mt-dev.ir/api';
  }
  return `${window.location.origin}/api`;
})();

const STORAGE_KEYS = {
  ACCESS_TOKEN: 'Helal_access_token',
  REFRESH_TOKEN: 'Helal_refresh_token',
  USER: 'Helal_user',
  THEME: 'Helal_theme',
  LAST_SYNC: 'Helal_last_sync',
  SNAPSHOT: 'Helal_offline_snapshot'
};

const CREATOR_INFO = {
  name: 'علی اکبر کریمی',
  email: 'alikarimi0174@gmail.com',
  phone: '09016348994'
};

const DEFAULT_CATEGORIES = ['همه', 'فوریت حیاتی', 'سوختگی', 'خونریزی', 'تروما', 'مسدومیت و خفگی', 'احیای قلبی و تنفسی'];

const state = {
  activeTab: 'scenarios',
  theme: localStorage.getItem(STORAGE_KEYS.THEME) || 'light',
  accessToken: localStorage.getItem(STORAGE_KEYS.ACCESS_TOKEN) || '',
  refreshToken: localStorage.getItem(STORAGE_KEYS.REFRESH_TOKEN) || '',
  user: (() => {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEYS.USER) || 'null');
    } catch {
      return null;
    }
  })(),
  lastSync: Number(localStorage.getItem(STORAGE_KEYS.LAST_SYNC) || '0'),
  lastSyncStatus: 'آماده همگام‌سازی',
  isOnline: navigator.onLine,
  scenarioSearch: '',
  scenarioCategory: 'همه',
  courseSearch: '',
  courseCategory: 'همه',
  categories: [],
  scenarios: [],
  courses: [],
  resources: [],
  quizzes: [],
  centres: [],
  smsTemplates: [],
  attempts: [],
  selectedSmsId: '',
  userCoords: null,
  cprTimerId: null,
  cprCount: 0,
  cprActive: false,
  audioCtx: null
};

// Safe DOM builder — uses textContent for all dynamic values (no innerHTML XSS risk)
function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v === undefined || v === null || v === false) continue;
    if (k === 'class') {
      node.className = String(v);
    } else if (k === 'text') {
      node.textContent = String(v);
    } else if (k.startsWith('on') && typeof v === 'function') {
      node.addEventListener(k.slice(2).toLowerCase(), v);
    } else if (k === 'dataset' && typeof v === 'object') {
      for (const [dk, dv] of Object.entries(v)) {
        node.dataset[dk] = String(dv);
      }
    } else {
      node.setAttribute(k, v === true ? '' : String(v));
    }
  }
  const list = Array.isArray(children) ? children : [children];
  for (const child of list) {
    if (child === null || child === undefined || child === false) continue;
    if (typeof child === 'string' || typeof child === 'number') {
      node.appendChild(document.createTextNode(String(child)));
    } else {
      node.appendChild(child);
    }
  }
  return node;
}

function clearNode(node) {
  while (node.firstChild) {
    node.removeChild(node.firstChild);
  }
}

let toastTimer = null;
function showToast(msg) {
  const toastEl = document.getElementById('toast');
  if (!toastEl) return;
  toastEl.textContent = msg;
  toastEl.classList.remove('hidden');
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toastEl.classList.add('hidden');
  }, 3600);
}

function applyTheme() {
  document.documentElement.setAttribute('data-theme', state.theme === 'dark' ? 'dark' : 'light');
  localStorage.setItem(STORAGE_KEYS.THEME, state.theme);
}

function saveSession(token, refreshToken, user) {
  state.accessToken = token || '';
  state.refreshToken = refreshToken || '';
  state.user = user || null;
  if (token) localStorage.setItem(STORAGE_KEYS.ACCESS_TOKEN, token);
  else localStorage.removeItem(STORAGE_KEYS.ACCESS_TOKEN);
  if (refreshToken) localStorage.setItem(STORAGE_KEYS.REFRESH_TOKEN, refreshToken);
  else localStorage.removeItem(STORAGE_KEYS.REFRESH_TOKEN);
  if (user) localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(user));
  else localStorage.removeItem(STORAGE_KEYS.USER);
}

function saveOfflineSnapshot() {
  try {
    localStorage.setItem(
      STORAGE_KEYS.SNAPSHOT,
      JSON.stringify({
        categories: state.categories,
        scenarios: state.scenarios,
        courses: state.courses,
        resources: state.resources,
        quizzes: state.quizzes,
        centres: state.centres,
        smsTemplates: state.smsTemplates,
        attempts: state.attempts
      })
    );
  } catch {
    // Ignore quota errors
  }
}

function loadOfflineSnapshot() {
  try {
    const snap = JSON.parse(localStorage.getItem(STORAGE_KEYS.SNAPSHOT) || 'null');
    if (!snap) return;
    state.categories = snap.categories || [];
    state.scenarios = snap.scenarios || [];
    state.courses = snap.courses || [];
    state.resources = snap.resources || [];
    state.quizzes = snap.quizzes || [];
    state.centres = snap.centres || [];
    state.smsTemplates = snap.smsTemplates || [];
    state.attempts = snap.attempts || [];
  } catch {
    // Ignore parse errors
  }
}

async function refreshAccessTokenIfPossible() {
  if (!state.refreshToken) return false;
  try {
    const resp = await fetch(`${API_BASE}/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: state.refreshToken })
    });
    if (!resp.ok) {
      saveSession('', '', null);
      return false;
    }
    const data = await resp.json();
    if (data.token) {
      saveSession(data.token, data.refreshToken || state.refreshToken, data.user || state.user);
      return true;
    }
    return false;
  } catch {
    return false;
  }
}

async function apiFetch(path, options = {}, retryOnAuth = true) {
  const headers = new Headers(options.headers || {});
  if (state.accessToken) {
    headers.set('Authorization', `Bearer ${state.accessToken}`);
  }
  if (!(options.body instanceof FormData) && options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  const resp = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (resp.status === 401 && retryOnAuth && state.refreshToken) {
    const ok = await refreshAccessTokenIfPossible();
    if (ok) {
      return apiFetch(path, options, false);
    }
  }
  return resp;
}

function mergeById(existingList, incomingList) {
  const map = new Map();
  existingList.forEach((item) => map.set(item.id, item));
  incomingList.forEach((item) => {
    if (item.isDeleted) {
      map.delete(item.id);
    } else {
      map.set(item.id, item);
    }
  });
  return Array.from(map.values());
}

async function syncAllData({ full = false } = {}) {
  try {
    const since = full ? 0 : state.lastSync;
    const resp = await apiFetch(`/sync/pull?since=${since}`);
    if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
    const data = await resp.json();

    if (full || since === 0) {
      state.categories = (data.categories || []).filter((x) => !x.isDeleted);
      state.scenarios = (data.scenarios || []).filter((x) => !x.isDeleted);
      state.courses = (data.courses || []).filter((x) => !x.isDeleted);
      state.resources = (data.resources || []).filter((x) => !x.isDeleted);
      state.quizzes = (data.quizzes || []).filter((x) => !x.isDeleted);
      state.centres = (data.centres || []).filter((x) => !x.isDeleted);
      state.smsTemplates = (data.smsTemplates || []).filter((x) => !x.isDeleted);
      state.attempts = (data.attempts || []).filter((x) => !x.isDeleted);
    } else {
      state.categories = mergeById(state.categories, data.categories || []);
      state.scenarios = mergeById(state.scenarios, data.scenarios || []);
      state.courses = mergeById(state.courses, data.courses || []);
      state.resources = mergeById(state.resources, data.resources || []);
      state.quizzes = mergeById(state.quizzes, data.quizzes || []);
      state.centres = mergeById(state.centres, data.centres || []);
      state.smsTemplates = mergeById(state.smsTemplates, data.smsTemplates || []);
      state.attempts = mergeById(state.attempts, data.attempts || []);
    }

    if (state.user) {
      const meResp = await apiFetch('/auth/me');
      if (meResp.ok) {
        const me = await meResp.json();
        saveSession(state.accessToken, state.refreshToken, me);
      }
      const attResp = await apiFetch(`/users/${encodeURIComponent(state.user.id)}/attempts`);
      if (attResp.ok) {
        state.attempts = await attResp.json();
      }
    }

    state.lastSync = data.serverTimestamp || Date.now();
    localStorage.setItem(STORAGE_KEYS.LAST_SYNC, String(state.lastSync));
    state.lastSyncStatus = `همگام‌شده • ${new Date().toLocaleTimeString('fa-IR')}`;
    saveOfflineSnapshot();
    render();
    return true;
  } catch (err) {
    state.lastSyncStatus = 'حالت آفلاین (کش محلی فعال)';
    renderHeader();
    return false;
  }
}

// Speech Synthesis (fa-IR)
function speakPersian(text) {
  if (!('speechSynthesis' in window)) {
    showToast('مرورگر شما از خواندن صوتی متن پشتیبانی نمی‌کند.');
    return;
  }
  window.speechSynthesis.cancel();
  const utt = new SpeechSynthesisUtterance(text);
  utt.lang = 'fa-IR';
  utt.rate = 0.95;
  window.speechSynthesis.speak(utt);
}

function stopSpeech() {
  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
  }
}

// Web Audio API 110 BPM CPR Metronome
function playCprTick(isCycleReset) {
  try {
    if (!state.audioCtx) {
      const AudioContextCtor = window.AudioContext || window.webkitAudioContext;
      state.audioCtx = new AudioContextCtor();
    }
    const ctx = state.audioCtx;
    if (ctx.state === 'suspended') ctx.resume();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = 'sine';
    osc.frequency.value = isCycleReset ? 980 : 720;
    gain.gain.setValueAtTime(0.2, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.08);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.09);
  } catch {
    // Ignore audio errors
  }
}

function toggleCprMetronome(pulseEl, countEl) {
  if (state.cprActive) {
    clearInterval(state.cprTimerId);
    state.cprTimerId = null;
    state.cprActive = false;
    state.cprCount = 0;
    if (countEl) countEl.textContent = '0/30';
    return false;
  }
  state.cprActive = true;
  state.cprCount = 0;
  const intervalMs = Math.round(60000 / 110);
  const step = () => {
    state.cprCount = (state.cprCount % 30) + 1;
    playCprTick(state.cprCount === 1);
    if (countEl) countEl.textContent = `${state.cprCount}/30`;
    if (pulseEl) {
      pulseEl.classList.add('beat');
      setTimeout(() => pulseEl.classList.remove('beat'), 110);
    }
  };
  step();
  state.cprTimerId = setInterval(step, intervalMs);
  return true;
}

function stopCprMetronome() {
  if (state.cprTimerId) {
    clearInterval(state.cprTimerId);
    state.cprTimerId = null;
  }
  state.cprActive = false;
  state.cprCount = 0;
}

function haversineKm(lat1, lon1, lat2, lon2) {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLon / 2) ** 2;
  return R * (2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
}

function openModal(contentNode) {
  const backdrop = document.getElementById('modal-backdrop');
  const card = document.getElementById('modal-card');
  clearNode(card);
  card.appendChild(contentNode);
  backdrop.classList.remove('hidden');
}

function closeModal() {
  stopSpeech();
  stopCprMetronome();
  document.getElementById('modal-backdrop').classList.add('hidden');
}

function showAuthModal(initialMode = 'login') {
  let mode = initialMode;
  const container = el('div');

  function draw() {
    clearNode(container);
    const natInput = el('input', { class: 'input', type: 'text', inputmode: 'numeric', placeholder: 'کد ملی ۱۰ رقمی (مثلاً 0079182348)' });
    const mobInput = el('input', { class: 'input', type: 'tel', inputmode: 'tel', placeholder: 'شماره موبایل (مثلاً 09123456789)' });
    const passInput = el('input', { class: 'input', type: 'password', placeholder: 'رمز عبور (اختیاری در ورود سریع)' });
    const nameInput = el('input', { class: 'input', type: 'text', placeholder: 'نام و نام خانوادگی' });
    const provInput = el('input', { class: 'input', type: 'text', value: 'تهران', placeholder: 'استان فعالیت' });
    const roleSelect = el('select', { class: 'select' }, [
      el('option', { value: 'STUDENT', text: 'فراگیر / داوطلب امداد' }),
      el('option', { value: 'INSTRUCTOR', text: 'مربی رسمی هلال احمر' })
    ]);
    const licenseInput = el('input', { class: 'input', type: 'text', placeholder: 'شناسه مدرسی (برای مربی حداقل ۴ کاراکتر)' });
    const licenseGroup = el('div', { class: 'form-group hidden' }, [
      el('label', { class: 'form-label', text: 'کد یا شناسه مدرسی' }),
      licenseInput
    ]);
    roleSelect.addEventListener('change', () => {
      if (roleSelect.value === 'INSTRUCTOR') licenseGroup.classList.remove('hidden');
      else licenseGroup.classList.add('hidden');
    });

    const errBox = el('p', { class: 'badge badge-critical hidden' });

    const form = el('form', {
      onSubmit: async (e) => {
        e.preventDefault();
        errBox.classList.add('hidden');
        try {
          const endpoint = mode === 'login' ? '/auth/login' : '/auth/register';
          const body =
            mode === 'login'
              ? {
                  nationalCode: natInput.value.trim(),
                  mobileNumber: mobInput.value.trim(),
                  password: passInput.value || undefined
                }
              : {
                  nationalCode: natInput.value.trim(),
                  mobileNumber: mobInput.value.trim(),
                  fullName: nameInput.value.trim(),
                  activityProvince: provInput.value.trim() || 'تهران',
                  birthPlace: provInput.value.trim() || 'تهران',
                  role: roleSelect.value,
                  licenseId: licenseInput.value.trim(),
                  password: passInput.value || undefined
                };
          const resp = await fetch(`${API_BASE}${endpoint}`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
          });
          const data = await resp.json();
          if (!resp.ok || !data.success) {
            errBox.textContent = data.message || 'خطا در احراز هویت';
            errBox.classList.remove('hidden');
            return;
          }
          saveSession(data.token, data.refreshToken, data.user);
          closeModal();
          showToast(data.message || 'خوش آمدید');
          await syncAllData({ full: true });
        } catch {
          errBox.textContent = 'عدم دسترسی به سرور mt-dev.ir';
          errBox.classList.remove('hidden');
        }
      }
    });

    form.append(
      el('div', { class: 'row-between' }, [
        el('h2', { class: 'section-title', text: mode === 'login' ? 'ورود یکپارچه (وب و اندروید)' : 'ثبت‌نام یکپارچه هلال احمر' }),
        el('button', { type: 'button', class: 'btn btn-outline btn-sm', text: 'بستن', onClick: closeModal })
      ]),
      el('p', { class: 'text-muted', text: 'حساب کاربری شما بین اپلیکیشن اندروید و وب‌اپ app.mt-dev.ir مشترک است.' }),
      el('div', { class: 'chip-row' }, [
        el('button', {
          type: 'button',
          class: `chip ${mode === 'login' ? 'active' : ''}`,
          text: 'ورود به حساب',
          onClick: () => { mode = 'login'; draw(); }
        }),
        el('button', {
          type: 'button',
          class: `chip ${mode === 'register' ? 'active' : ''}`,
          text: 'ایجاد حساب جدید',
          onClick: () => { mode = 'register'; draw(); }
        })
      ]),
      errBox,
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'کد ملی' }), natInput]),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'شماره موبایل' }), mobInput]),
      ...(mode === 'register'
        ? [
            el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'نام و نام خانوادگی' }), nameInput]),
            el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'استان فعالیت' }), provInput]),
            el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'نقش کاربری' }), roleSelect]),
            licenseGroup
          ]
        : []),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'رمز عبور' }), passInput]),
      el('button', { type: 'submit', class: 'btn btn-primary', style: 'width:100%', text: mode === 'login' ? 'ورود به سامانه' : 'ثبت‌نام و اتصال به سرور' })
    );
    container.appendChild(form);
  }

  draw();
  openModal(container);
}

function showScenarioDetailModal(sc) {
  const pulse = el('div', { class: 'cpr-pulse', text: 'CPR' });
  const countLabel = el('span', { class: 'badge badge-critical', text: '0/30' });
  const cprBtn = el('button', {
    type: 'button',
    class: 'btn btn-primary btn-sm',
    text: 'شروع مترونوم احیا (۱۱۰ ضربه)',
    onClick: () => {
      const running = toggleCprMetronome(pulse, countLabel);
      cprBtn.textContent = running ? 'توقف مترونوم' : 'شروع مترونوم احیا (۱۱۰ ضربه)';
    }
  });

  const modal = el('div', {}, [
    el('div', { class: 'row-between' }, [
      el('h2', { class: 'section-title', text: sc.title }),
      el('button', { type: 'button', class: 'btn btn-outline btn-sm', text: 'بستن', onClick: closeModal })
    ]),
    el('p', { class: 'text-muted', text: `${sc.subtitle || ''} • گروه هدف: ${sc.targetGroup || 'عموم'}` }),
    el('div', { class: 'card', style: 'background: var(--red-soft); border-color: rgba(200,16,46,0.3);' }, [
      el('strong', { text: 'اقدام حیاتی اول: ' }),
      el('span', { text: sc.priorityAction || sc.overview })
    ]),
    el('div', { class: 'row-actions' }, [
      el('button', {
        type: 'button',
        class: 'btn btn-secondary btn-sm',
        text: 'خواندن صوتی مراحل (TTS)',
        onClick: () => speakPersian(`${sc.title}. ${sc.priorityAction}. ${(sc.steps || []).join('. ')}`)
      }),
      el('button', { type: 'button', class: 'btn btn-outline btn-sm', text: 'توقف صدا', onClick: stopSpeech }),
      el('a', { href: `tel:${sc.callNumber || '115'}`, class: 'btn btn-primary btn-sm', text: `تماس فوری ${sc.callNumber || '115'}` })
    ]),
    el('div', { class: 'cpr-box' }, [
      pulse,
      el('div', {}, [
        el('div', { style: 'font-weight:800', text: 'مترونوم هوشمند ماساژ قلبی (۱۱۰ BPM)' }),
        countLabel
      ]),
      cprBtn
    ]),
    el('h3', { text: 'مراحل گام‌به‌گام اقدام:' }),
    el('ol', { class: 'step-list' }, (sc.steps || []).map((st) => el('li', { class: 'step-item', text: st }))),
    ...(sc.warningNotes && sc.warningNotes.length
      ? [
          el('h3', { text: 'هشدارهای ایمنی:' }),
          el('ul', { class: 'step-list' }, sc.warningNotes.map((w) => el('li', { class: 'step-item', text: w })))
        ]
      : [])
  ]);
  openModal(modal);
}

function showCourseDetailModal(course) {
  const modal = el('div', {}, [
    el('div', { class: 'row-between' }, [
      el('h2', { class: 'section-title', text: course.title }),
      el('button', { type: 'button', class: 'btn btn-outline btn-sm', text: 'بستن', onClick: closeModal })
    ]),
    el('p', { class: 'text-muted', text: `${course.category} • امتیاز دوره: ${course.points}` }),
    el('p', { text: course.overview || course.shortDesc }),
    el('div', { class: 'row-actions' }, [
      el('button', {
        type: 'button',
        class: 'btn btn-secondary btn-sm',
        text: 'خواندن صوتی درس',
        onClick: () => speakPersian(`${course.title}. ${course.overview}. ${(course.steps || []).join('. ')}`)
      }),
      el('button', { type: 'button', class: 'btn btn-outline btn-sm', text: 'توقف صدا', onClick: stopSpeech })
    ]),
    el('h3', { text: 'گام‌های اجرایی:' }),
    el('ol', { class: 'step-list' }, (course.steps || []).map((s) => el('li', { class: 'step-item', text: s }))),
    ...(course.dos && course.dos.length
      ? [el('h3', { text: 'بایدها:' }), el('ul', { class: 'step-list' }, course.dos.map((d) => el('li', { text: d })))]
      : []),
    ...(course.donts && course.donts.length
      ? [el('h3', { text: 'نبایدها:' }), el('ul', { class: 'step-list' }, course.donts.map((d) => el('li', { text: d })))]
      : [])
  ]);
  openModal(modal);
}

function showQuizRunnerModal(quiz) {
  if (!state.user) {
    showToast('برای شرکت در آزمون و ثبت در کارنامه مشترک وارد حساب خود شوید.');
    showAuthModal('login');
    return;
  }
  const questions = Array.isArray(quiz.questions) ? quiz.questions : [];
  const answers = {};
  const wrapper = el('div');

  function renderQuizForm() {
    clearNode(wrapper);
    wrapper.append(
      el('div', { class: 'row-between' }, [
        el('h2', { class: 'section-title', text: quiz.title }),
        el('button', { type: 'button', class: 'btn btn-outline btn-sm', text: 'انصراف', onClick: closeModal })
      ]),
      el('p', { class: 'text-muted', text: `حداقل نمره قبولی: ${quiz.passThreshold}% • تعداد سوالات: ${questions.length}` })
    );

    questions.forEach((q, idx) => {
      const qCard = el('div', { class: 'card' }, [
        el('p', { style: 'font-weight:800', text: `${idx + 1}. ${q.questionText}` })
      ]);
      (q.options || []).forEach((opt, optIdx) => {
        const btn = el('button', {
          type: 'button',
          class: `quiz-option ${answers[q.id] === optIdx ? 'selected' : ''}`,
          text: opt,
          onClick: () => {
            answers[q.id] = optIdx;
            renderQuizForm();
          }
        });
        qCard.appendChild(btn);
      });
      wrapper.appendChild(qCard);
    });

    wrapper.appendChild(
      el('button', {
        type: 'button',
        class: 'btn btn-primary',
        style: 'width:100%',
        text: 'ثبت نهایی آزمون در سرور mt-dev.ir',
        onClick: async () => {
          try {
            const resp = await apiFetch(`/quizzes/${encodeURIComponent(quiz.id)}/submit`, {
              method: 'POST',
              body: JSON.stringify({
                attemptUuid: `att_web_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
                platform: 'WEB',
                answers,
                completedAt: Date.now()
              })
            });
            const result = await resp.json();
            if (!resp.ok) {
              showToast(result.message || 'خطا در ثبت آزمون');
              return;
            }
            closeModal();
            showToast(`نمره شما: ${result.scorePercentage}% (${result.passed ? 'قبول شد' : 'نیاز به مرور مجدد'})`);
            await syncAllData({ full: false });
          } catch {
            showToast('خطای شبکه هنگام ثبت آزمون');
          }
        }
      })
    );
  }

  renderQuizForm();
  openModal(wrapper);
}

async function downloadResourceFile(resItem) {
  if (!resItem.allowDownload && !(state.user && (state.user.role === 'INSTRUCTOR' || state.user.role === 'ADMIN'))) {
    showToast('مجوز دانلود این فایل توسط مربی غیرفعال شده است.');
    return;
  }
  try {
    const metaResp = await apiFetch(`/files/${encodeURIComponent(resItem.fileId || resItem.id)}/metadata`);
    if (!metaResp.ok) {
      showToast('اطلاعات فایل روی سرور یافت نشد.');
      return;
    }
    const meta = await metaResp.json();
    const downloadUrl = meta.downloadUrl.startsWith('http')
      ? meta.downloadUrl
      : `${API_BASE.replace(/\/api$/, '')}${meta.downloadUrl}`;
    window.open(downloadUrl, '_blank', 'noopener,noreferrer');
    showToast(`دریافت فایل آغاز شد (${meta.fileName})`);
  } catch {
    showToast('خطا در دریافت لینک دانلود امن');
  }
}

function renderScenariosTab(main) {
  main.appendChild(
    el('div', { class: 'card card-hero' }, [
      el('div', { class: 'row-between' }, [
        el('div', {}, [
          el('h2', { class: 'section-title', text: 'کمک‌های اولیه و اقدام فوری' }),
          el('p', { class: 'text-muted', text: 'راهنمای آفلاین صحنه حادثه، مترونوم احیای قلبی و تماس مستقیم ۱۱۵ / ۱۱۲' })
        ]),
        el('div', { class: 'row-actions' }, [
          el('a', { href: 'tel:115', class: 'btn btn-outline', style: 'background:#fff;color:#C8102E', text: 'تماس ۱۱۵' }),
          el('a', { href: 'tel:112', class: 'btn btn-secondary', text: 'امداد ۱۱۲' })
        ])
      ])
    ])
  );

  const searchInput = el('input', {
    class: 'input',
    type: 'search',
    value: state.scenarioSearch,
    placeholder: 'جستجوی فوریت (مثلاً احیا، سوختگی، خونریزی، خفگی...)',
    onInput: (e) => {
      state.scenarioSearch = e.target.value;
      renderMain();
    }
  });
  main.appendChild(el('div', { class: 'form-group' }, [searchInput]));

  const cats = Array.from(new Set([...DEFAULT_CATEGORIES, ...state.scenarios.map((s) => s.category).filter(Boolean)]));
  main.appendChild(
    el(
      'div',
      { class: 'chip-row' },
      cats.map((c) =>
        el('button', {
          type: 'button',
          class: `chip ${state.scenarioCategory === c ? 'active' : ''}`,
          text: c,
          onClick: () => {
            state.scenarioCategory = c;
            renderMain();
          }
        })
      )
    )
  );

  const q = state.scenarioSearch.trim().toLowerCase();
  const filtered = state.scenarios.filter((s) => {
    const catOk = state.scenarioCategory === 'همه' || s.category === state.scenarioCategory;
    const qOk =
      !q ||
      (s.title || '').toLowerCase().includes(q) ||
      (s.subtitle || '').toLowerCase().includes(q) ||
      (s.priorityAction || '').toLowerCase().includes(q);
    return catOk && qOk;
  });

  if (!filtered.length) {
    main.appendChild(el('div', { class: 'card', text: 'سناریویی مطابق فیلتر یافت نشد.' }));
    return;
  }

  main.appendChild(
    el(
      'div',
      { class: 'grid-2' },
      filtered.map((sc) =>
        el('article', { class: 'card' }, [
          el('div', { class: 'row-between' }, [
            el('span', { class: `badge ${sc.severity === 'CRITICAL' ? 'badge-critical' : 'badge-navy'}`, text: sc.category || 'فوریت' }),
            el('span', { class: 'badge', text: `اورژانس ${sc.callNumber || '115'}` })
          ]),
          el('h3', { style: 'margin:10px 0 6px', text: sc.title }),
          el('p', { class: 'text-muted', text: sc.priorityAction || sc.subtitle }),
          el('div', { class: 'row-actions' }, [
            el('button', {
              type: 'button',
              class: 'btn btn-primary btn-sm',
              text: 'مشاهده گام‌ها و مترونوم',
              onClick: () => showScenarioDetailModal(sc)
            }),
            el('button', {
              type: 'button',
              class: 'btn btn-outline btn-sm',
              text: 'پخش صوتی',
              onClick: () => speakPersian(`${sc.title}. ${sc.priorityAction}`)
            })
          ])
        ])
      )
    )
  );
}

function renderLearningTab(main) {
  main.appendChild(
    el('div', { class: 'section-header' }, [
      el('div', {}, [
        el('h2', { class: 'section-title', text: 'دوره‌های تخصصی، فایل‌های کلاسی و آزمون‌ها' }),
        el('p', { class: 'section-desc', text: 'تمامی دوره‌ها، جزوات و آزمون‌های مربیان به صورت دوطرفه با اپلیکیشن اندروید همگام است.' })
      ]),
      el('button', {
        type: 'button',
        class: 'btn btn-outline btn-sm',
        text: 'بروزرسانی از سرور',
        onClick: () => syncAllData({ full: false }).then((ok) => showToast(ok ? 'بروزرسانی انجام شد' : 'حالت آفلاین'))
      })
    ])
  );

  // Courses
  main.appendChild(el('h3', { text: `دوره‌های آموزشی (${state.courses.length})` }));
  main.appendChild(
    el(
      'div',
      { class: 'grid-2' },
      state.courses.map((course) =>
        el('article', { class: 'card' }, [
          el('div', { class: 'row-between' }, [
            el('span', { class: 'badge badge-navy', text: course.category }),
            el('span', { class: 'badge badge-success', text: `${course.points || 60} امتیاز` })
          ]),
          el('h4', { style: 'margin:10px 0 6px', text: course.title }),
          el('p', { class: 'text-muted', text: course.shortDesc || course.overview }),
          el('div', { class: 'row-actions' }, [
            el('button', {
              type: 'button',
              class: 'btn btn-primary btn-sm',
              text: 'مطالعه گام‌به‌گام',
              onClick: () => showCourseDetailModal(course)
            })
          ])
        ])
      )
    )
  );

  // Quizzes
  main.appendChild(el('h3', { style: 'margin-top:22px', text: `آزمون‌های آنلاین و آفلاین (${state.quizzes.length})` }));
  main.appendChild(
    el(
      'div',
      { class: 'grid-2' },
      state.quizzes.map((quiz) =>
        el('article', { class: 'card' }, [
          el('div', { class: 'row-between' }, [
            el('span', { class: 'badge badge-critical', text: quiz.scope === 'NATIONWIDE' ? 'کشوری' : `استانی (${quiz.instructorProvince})` }),
            el('span', { class: 'badge', text: `${(quiz.questions || []).length} سوال` })
          ]),
          el('h4', { style: 'margin:10px 0 6px', text: quiz.title }),
          el('p', { class: 'text-muted', text: `${quiz.description || ''} • مربی: ${quiz.instructorName}` }),
          el('div', { class: 'row-actions' }, [
            el('button', {
              type: 'button',
              class: 'btn btn-secondary btn-sm',
              text: 'شروع آزمون',
              onClick: () => showQuizRunnerModal(quiz)
            })
          ])
        ])
      )
    )
  );

  // Resources
  main.appendChild(el('h3', { style: 'margin-top:22px', text: `فایل‌ها و منابع کلاسی مربیان (${state.resources.length})` }));
  main.appendChild(
    el(
      'div',
      { class: 'grid-2' },
      state.resources.map((resItem) =>
        el('article', { class: 'card' }, [
          el('div', { class: 'row-between' }, [
            el('span', { class: 'badge badge-navy', text: `${resItem.fileType || 'FILE'} • ${resItem.fileSize || ''}` }),
            el('span', { class: 'badge', text: resItem.scope === 'NATIONWIDE' ? 'کشوری' : resItem.province })
          ]),
          el('h4', { style: 'margin:10px 0 6px', text: resItem.title }),
          el('p', { class: 'text-muted', text: `${resItem.description || ''} • مربی: ${resItem.instructorName}` }),
          el('div', { class: 'row-actions' }, [
            el('button', {
              type: 'button',
              class: resItem.allowDownload ? 'btn btn-success btn-sm' : 'btn btn-outline btn-sm',
              text: resItem.allowDownload ? 'دانلود ایمن فایل' : 'دانلود غیرفعال (فقط نمایش)',
              onClick: () => downloadResourceFile(resItem)
            })
          ])
        ])
      )
    )
  );
}

function renderInstructorTab(main) {
  if (!state.user || (state.user.role !== 'INSTRUCTOR' && state.user.role !== 'ADMIN')) {
    main.appendChild(el('div', { class: 'card', text: 'این بخش مخصوص مربیان رسمی هلال احمر است.' }));
    return;
  }

  main.appendChild(
    el('div', { class: 'section-header' }, [
      el('div', {}, [
        el('h2', { class: 'section-title', text: 'پنل مدیریت مربی (همگام‌سازی سراسری)' }),
        el('p', { class: 'section-desc', text: 'هر دوره، فایل، آزمون یا پایگاهی که اینجا ثبت کنید بلافاصله در اپلیکیشن اندروید و وب‌سایت منتشر می‌شود.' })
      ])
    ])
  );

  // 1. Create Course
  const cTitle = el('input', { class: 'input', placeholder: 'عنوان دوره آموزشی' });
  const cCat = el('input', { class: 'input', value: 'احیای قلبی و تنفسی', placeholder: 'دسته‌بندی' });
  const cDesc = el('input', { class: 'input', placeholder: 'خلاصه کوتاه' });
  const cSteps = el('textarea', { class: 'textarea', placeholder: 'مراحل گام‌به‌گام (هر گام در یک خط)' });
  main.appendChild(
    el('form', {
      class: 'card',
      onSubmit: async (e) => {
        e.preventDefault();
        if (!cTitle.value.trim()) return showToast('عنوان دوره را وارد کنید.');
        const resp = await apiFetch('/courses', {
          method: 'POST',
          body: JSON.stringify({
            title: cTitle.value.trim(),
            category: cCat.value.trim() || 'احیای قلبی و تنفسی',
            shortDesc: cDesc.value.trim(),
            overview: cDesc.value.trim(),
            points: 80,
            steps: cSteps.value.split('\n').map((s) => s.trim()).filter(Boolean)
          })
        });
        if (resp.ok) {
          cTitle.value = '';
          cDesc.value = '';
          cSteps.value = '';
          showToast('دوره جدید ثبت و آماده همگام‌سازی در اندروید شد.');
          await syncAllData({ full: false });
        } else {
          showToast('خطا در ثبت دوره');
        }
      }
    }, [
      el('h3', { text: 'ایجاد دوره جدید' }),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'عنوان دوره' }), cTitle]),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'دسته‌بندی' }), cCat]),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'توضیح کوتاه' }), cDesc]),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'مراحل گام‌به‌گام' }), cSteps]),
      el('button', { type: 'submit', class: 'btn btn-primary', text: 'انتشار دوره در سرور mt-dev.ir' })
    ])
  );

  // 2. Upload Resource Multipart
  const rTitle = el('input', { class: 'input', placeholder: 'عنوان جزوه / فایل چندرسانه‌ای' });
  const rDesc = el('input', { class: 'input', placeholder: 'توضیح فایل' });
  const rScope = el('select', { class: 'select' }, [
    el('option', { value: 'PROVINCIAL', text: 'استانی' }),
    el('option', { value: 'NATIONWIDE', text: 'کشوری (همه کاربران)' })
  ]);
  const rAllow = el('select', { class: 'select' }, [
    el('option', { value: 'true', text: 'مجوز دانلود فعال' }),
    el('option', { value: 'false', text: 'فقط نمایش (دانلود غیرفعال)' })
  ]);
  const rFile = el('input', { class: 'input', type: 'file' });
  main.appendChild(
    el('form', {
      class: 'card',
      onSubmit: async (e) => {
        e.preventDefault();
        if (!rTitle.value.trim()) return showToast('عنوان فایل را وارد کنید.');
        const fd = new FormData();
        const meta = {
          title: rTitle.value.trim(),
          description: rDesc.value.trim(),
          scope: rScope.value,
          province: state.user.activityProvince || 'تهران',
          allowDownload: rAllow.value === 'true',
          fileType: 'PDF'
        };
        fd.append('metadata', JSON.stringify(meta));
        if (rFile.files && rFile.files[0]) {
          fd.append('file', rFile.files[0]);
        }
        const resp = await apiFetch('/resources', { method: 'POST', body: fd });
        if (resp.ok) {
          rTitle.value = '';
          rDesc.value = '';
          rFile.value = '';
          showToast('فایل کلاسی روی سرور mt-dev.ir ذخیره و منتشر شد.');
          await syncAllData({ full: false });
        } else {
          showToast('خطا در بارگذاری فایل');
        }
      }
    }, [
      el('h3', { text: 'بارگذاری فایل کلاسی (PDF / تصویر / ویدئو)' }),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'عنوان فایل' }), rTitle]),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'توضیحات' }), rDesc]),
      el('div', { class: 'grid-2' }, [
        el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'گستره انتشار' }), rScope]),
        el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'مجوز دانلود' }), rAllow])
      ]),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'انتخاب فایل' }), rFile]),
      el('button', { type: 'submit', class: 'btn btn-secondary', text: 'آپلود و همگام‌سازی فایل' })
    ])
  );

  // 3. Create Quiz
  const qTitle = el('input', { class: 'input', placeholder: 'عنوان آزمون' });
  const qQuestion = el('input', { class: 'input', placeholder: 'صورت سوال اول' });
  const qOpt0 = el('input', { class: 'input', placeholder: 'گزینه ۱' });
  const qOpt1 = el('input', { class: 'input', placeholder: 'گزینه ۲' });
  const qOpt2 = el('input', { class: 'input', placeholder: 'گزینه ۳' });
  const qCorrect = el('select', { class: 'select' }, [
    el('option', { value: '0', text: 'گزینه ۱ صحیح است' }),
    el('option', { value: '1', text: 'گزینه ۲ صحیح است' }),
    el('option', { value: '2', text: 'گزینه ۳ صحیح است' })
  ]);
  main.appendChild(
    el('form', {
      class: 'card',
      onSubmit: async (e) => {
        e.preventDefault();
        if (!qTitle.value.trim() || !qQuestion.value.trim()) return showToast('عنوان آزمون و سوال را وارد کنید.');
        const resp = await apiFetch('/quizzes', {
          method: 'POST',
          body: JSON.stringify({
            title: qTitle.value.trim(),
            description: 'آزمون ایجاد شده در وب‌سایت app.mt-dev.ir',
            scope: 'NATIONWIDE',
            timeLimitMinutes: 15,
            passThreshold: 60,
            questions: [
              {
                id: 1,
                questionText: qQuestion.value.trim(),
                options: [qOpt0.value.trim() || 'گزینه ۱', qOpt1.value.trim() || 'گزینه ۲', qOpt2.value.trim() || 'گزینه ۳'],
                correctOptionIndex: Number(qCorrect.value),
                explanation: 'ثبت شده توسط مربی در پنل یکپارچه'
              }
            ]
          })
        });
        if (resp.ok) {
          qTitle.value = '';
          qQuestion.value = '';
          qOpt0.value = '';
          qOpt1.value = '';
          qOpt2.value = '';
          showToast('آزمون جدید منتشر شد و برای فراگیران اندروید و وب فعال است.');
          await syncAllData({ full: false });
        } else {
          showToast('خطا در ایجاد آزمون');
        }
      }
    }, [
      el('h3', { text: 'ساخت آزمون جدید' }),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'عنوان آزمون' }), qTitle]),
      el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'متن سوال' }), qQuestion]),
      el('div', { class: 'grid-3' }, [qOpt0, qOpt1, qOpt2]),
      el('div', { class: 'form-group', style: 'margin-top:10px' }, [el('label', { class: 'form-label', text: 'گزینه صحیح' }), qCorrect]),
      el('button', { type: 'submit', class: 'btn btn-success', text: 'انتشار آزمون' })
    ])
  );

  // 4. Manage Existing Courses (Soft Delete)
  main.appendChild(
    el('div', { class: 'card' }, [
      el('h3', { text: 'مدیریت دوره‌های موجود (حذف نرم همگام)' }),
      ...state.courses.map((c) =>
        el('div', { class: 'row-between', style: 'padding:8px 0;border-bottom:1px solid var(--border)' }, [
          el('span', { text: `${c.title} (${c.category})` }),
          el('button', {
            type: 'button',
            class: 'btn btn-danger btn-sm',
            text: 'حذف',
            onClick: async () => {
              const resp = await apiFetch(`/courses/${encodeURIComponent(c.id)}`, { method: 'DELETE' });
              if (resp.ok) {
                showToast('دوره به صورت نرم حذف و در همگام‌سازی بعدی از دستگاه‌ها پاک می‌شود.');
                await syncAllData({ full: false });
              }
            }
          })
        ])
      )
    ])
  );
}

function renderSosTab(main) {
  main.appendChild(
    el('div', { class: 'card card-hero' }, [
      el('h2', { class: 'section-title', text: 'امداد فوری SOS و موقعیت‌یاب ۱۱۲' }),
      el('p', { class: 'text-muted', text: 'ارسال سریع پیامک موقعیت مکانی به ۱۱۲ و مسیریابی نزدیک‌ترین پایگاه‌های جمعیت هلال احمر' }),
      el('div', { class: 'row-actions' }, [
        el('button', {
          type: 'button',
          class: 'btn btn-outline',
          style: 'background:#fff;color:#C8102E',
          text: state.userCoords
            ? `موقعیت ثبت شد (${state.userCoords.lat.toFixed(4)}, ${state.userCoords.lng.toFixed(4)})`
            : 'دریافت موقعیت GPS من',
          onClick: () => {
            if (!navigator.geolocation) {
              showToast('مرورگر از موقعیت‌یاب GPS پشتیبانی نمی‌کند.');
              return;
            }
            navigator.geolocation.getCurrentPosition(
              (pos) => {
                state.userCoords = { lat: pos.coords.latitude, lng: pos.coords.longitude };
                showToast('مختصات جغرافیایی دریافت شد.');
                renderMain();
              },
              () => showToast('دسترسی به موقعیت مکانی رد شد یا در دسترس نیست.')
            );
          }
        }),
        el('a', { href: 'tel:112', class: 'btn btn-secondary', text: 'تماس با ندای امداد ۱۱۲' })
      ])
    ])
  );

  // SMS Template Composer
  const templates = state.smsTemplates.length
    ? state.smsTemplates
    : [{ id: 'default_sos', title: 'درخواست امداد فوری ۱۱۲', messageBody: 'نیاز فوری به اعزام تیم امداد و نجات هلال احمر.' }];
  const selectedTpl = templates.find((t) => t.id === state.selectedSmsId) || templates[0];
  const locLine = state.userCoords
    ? `\nموقعیت: https://maps.google.com/?q=${state.userCoords.lat.toFixed(5)},${state.userCoords.lng.toFixed(5)}`
    : '\nموقعیت: در حال ارسال از وب‌اپ هلال احمر';
  const smsBody = `امداد ۱۱۲ - ${selectedTpl.title}\n${selectedTpl.messageBody}${locLine}`;

  main.appendChild(
    el('div', { class: 'card' }, [
      el('h3', { text: 'الگوهای آماده پیامک اضطراری ۱۱۲' }),
      el(
        'div',
        { class: 'chip-row' },
        templates.map((tpl) =>
          el('button', {
            type: 'button',
            class: `chip ${tpl.id === selectedTpl.id ? 'active' : ''}`,
            text: tpl.title,
            onClick: () => {
              state.selectedSmsId = tpl.id;
              renderMain();
            }
          })
        )
      ),
      el('textarea', { class: 'textarea', readonly: true, text: smsBody }),
      el('div', { class: 'row-actions' }, [
        el('a', {
          href: `sms:112?body=${encodeURIComponent(smsBody)}`,
          class: 'btn btn-primary',
          text: 'باز کردن در پیامک (۱۱۲)'
        }),
        el('button', {
          type: 'button',
          class: 'btn btn-outline',
          text: 'کپی متن پیامک',
          onClick: async () => {
            try {
              await navigator.clipboard.writeText(smsBody);
              showToast('متن پیامک امداد کپی شد.');
            } catch {
              showToast('امکان کپی خودکار وجود ندارد.');
            }
          }
        })
      ])
    ])
  );

  // Nearest Centres
  const sortedCentres = [...state.centres].map((c) => ({
    ...c,
    distanceKm: state.userCoords ? haversineKm(state.userCoords.lat, state.userCoords.lng, c.latitude, c.longitude) : null
  }));
  sortedCentres.sort((a, b) => (a.distanceKm ?? 9999) - (b.distanceKm ?? 9999));

  main.appendChild(el('h3', { text: `پایگاه‌ها و مراکز هلال احمر (${sortedCentres.length})` }));
  main.appendChild(
    el(
      'div',
      { class: 'grid-2' },
      sortedCentres.map((c) =>
        el('article', { class: 'card' }, [
          el('div', { class: 'row-between' }, [
            el('strong', { text: c.title }),
            el('span', { class: 'badge badge-success', text: c.distanceKm != null ? `${c.distanceKm.toFixed(1)} کیلومتر` : `${c.province} - ${c.city}` })
          ]),
          el('p', { class: 'text-muted', text: `${c.address} • تلفن: ${c.phone}` }),
          el('div', { class: 'row-actions' }, [
            el('a', {
              href: `https://www.google.com/maps/dir/?api=1&destination=${c.latitude},${c.longitude}`,
              target: '_blank',
              rel: 'noopener noreferrer',
              class: 'btn btn-secondary btn-sm',
              text: 'مسیریابی گوگل مپس'
            }),
            el('a', { href: `tel:${c.phone}`, class: 'btn btn-outline btn-sm', text: 'تماس با مرکز' })
          ])
        ])
      )
    )
  );
}

function renderProfileTab(main) {
  if (!state.user) {
    main.appendChild(
      el('div', { class: 'card' }, [
        el('h2', { class: 'section-title', text: 'پروفایل یکپارچه و کارنامه مشترک' }),
        el('p', { class: 'text-muted', text: 'با کد ملی و شماره موبایل خود وارد شوید تا امتیازها، کارت سلامت و کارنامه آزمون‌های اندروید و وب را مشاهده کنید.' }),
        el('button', { type: 'button', class: 'btn btn-primary', text: 'ورود یا ثبت‌نام', onClick: () => showAuthModal('login') })
      ])
    );
    return;
  }

  main.appendChild(
    el('div', { class: 'card card-hero' }, [
      el('div', { class: 'row-between' }, [
        el('div', {}, [
          el('h2', { class: 'section-title', text: state.user.name }),
          el('p', {
            class: 'text-muted',
            text: `${state.user.role === 'INSTRUCTOR' ? 'مربی رسمی' : 'فراگیر'} • کد ملی: ${state.user.nationalCode} • استان: ${state.user.activityProvince}`
          })
        ]),
        el('span', { class: 'badge', style: 'background:#fff;color:#C8102E;font-size:1rem', text: `${state.user.totalPoints || 0} امتیاز` })
      ])
    ])
  );

  // Health Card Form
  const bloodInput = el('input', { class: 'input', value: state.user.bloodGroup || 'نامشخص' });
  const emergInput = el('input', { class: 'input', value: state.user.emergencyContact || '' });
  const notesInput = el('input', { class: 'input', value: state.user.specialNotes || '' });

  main.appendChild(
    el('form', {
      class: 'card',
      onSubmit: async (e) => {
        e.preventDefault();
        const resp = await apiFetch('/auth/profile', {
          method: 'PUT',
          body: JSON.stringify({
            bloodGroup: bloodInput.value.trim(),
            emergencyContact: emergInput.value.trim(),
            specialNotes: notesInput.value.trim()
          })
        });
        if (resp.ok) {
          const updated = await resp.json();
          saveSession(state.accessToken, state.refreshToken, updated);
          showToast('کارت سلامت اضطراری ذخیره و همگام‌سازی شد.');
          render();
        } else {
          showToast('خطا در ذخیره پروفایل');
        }
      }
    }, [
      el('h3', { text: 'کارت سلامت اضطراری (همگام با اندروید)' }),
      el('div', { class: 'grid-3' }, [
        el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'گروه خونی' }), bloodInput]),
        el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'شماره تماس اضطراری' }), emergInput]),
        el('div', { class: 'form-group' }, [el('label', { class: 'form-label', text: 'حساسیت یا بیماری خاص' }), notesInput])
      ]),
      el('button', { type: 'submit', class: 'btn btn-primary', text: 'ذخیره اطلاعات سلامت' })
    ])
  );

  // Unified Report Card (ANDROID + WEB)
  main.appendChild(
    el('div', { class: 'card' }, [
      el('h3', { text: `کارنامه مشترک آزمون‌ها (${state.attempts.length})` }),
      ...(state.attempts.length
        ? state.attempts.map((a) =>
            el('div', { class: 'row-between', style: 'padding:10px 0;border-bottom:1px solid var(--border)' }, [
              el('div', {}, [
                el('strong', { text: a.examTitle }),
                el('div', { class: 'text-muted', text: `پلتفرم: ${a.platform === 'ANDROID' ? 'اپلیکیشن اندروید' : 'وب‌سایت app.mt-dev.ir'} • صحیح: ${a.correctCount}/${a.totalCount}` })
              ]),
              el('span', { class: `badge ${a.passed ? 'badge-success' : 'badge-critical'}`, text: `${a.scorePercentage}%` })
            ])
          )
        : [el('p', { class: 'text-muted', text: 'هنوز آزمونی ثبت نشده است.' })])
    ])
  );
}

function renderSettingsTab(main) {
  main.appendChild(
    el('div', { class: 'section-header' }, [
      el('h2', { class: 'section-title', text: 'تنظیمات و اطلاعات سامانه' })
    ])
  );

  main.appendChild(
    el('div', { class: 'card' }, [
      el('div', { class: 'row-between' }, [
        el('div', {}, [
          el('h3', { style: 'margin:0', text: 'وضعیت همگام‌سازی با سرور mt-dev.ir' }),
          el('p', { class: 'text-muted', text: state.lastSyncStatus })
        ]),
        el('button', {
          type: 'button',
          class: 'btn btn-primary btn-sm',
          text: 'همگام‌سازی اکنون',
          onClick: () => syncAllData({ full: false }).then((ok) => showToast(ok ? 'همگام‌سازی کامل شد' : 'اتصال برقرار نشد؛ حالت آفلاین'))
        })
      ]),
      el('hr', { style: 'border:0;border-top:1px solid var(--border);margin:14px 0' }),
      el('div', { class: 'row-between' }, [
        el('div', {}, [
          el('h3', { style: 'margin:0', text: 'حالت نمایش (روز / شب اضطراری)' }),
          el('p', { class: 'text-muted', text: state.theme === 'dark' ? 'تم شب اضطراری فعال است' : 'تم روشن استاندارد فعال است' })
        ]),
        el('button', {
          type: 'button',
          class: 'btn btn-outline btn-sm',
          text: state.theme === 'dark' ? 'تغییر به تم روشن' : 'تغییر به تم شب',
          onClick: () => {
            state.theme = state.theme === 'dark' ? 'light' : 'dark';
            applyTheme();
            render();
          }
        })
      ]),
      ...(state.user
        ? [
            el('hr', { style: 'border:0;border-top:1px solid var(--border);margin:14px 0' }),
            el('button', {
              type: 'button',
              class: 'btn btn-danger',
              text: 'خروج از حساب کاربری',
              onClick: () => {
                saveSession('', '', null);
                state.attempts = [];
                showToast('از حساب کاربری خارج شدید.');
                render();
              }
            })
          ]
        : [])
    ])
  );

  main.appendChild(
    el('div', { class: 'card' }, [
      el('h3', { text: 'مشخصات توسعه‌دهنده و مالکیت سامانه' }),
      el('p', { text: `طراح و توسعه‌دهنده: ${CREATOR_INFO.name}` }),
      el('p', { text: `ایمیل پشتیبانی: ${CREATOR_INFO.email}` }),
      el('p', { text: `شماره تماس: ${CREATOR_INFO.phone}` }),
      el('p', { class: 'text-muted', text: 'سلب مسئولیت پزشکی: محتوای آموزشی جهت کمک‌های اولیه اولیه بوده و جایگزین تشخیص پزشک یا تماس با اورژانس ۱۱۵/۱۱۲ نیست.' })
    ])
  );
}

function getTabs() {
  const tabs = [
    { id: 'scenarios', label: 'کمک کنید', shortLabel: 'کمک کنید' },
    { id: 'learning', label: 'آموزش و آزمون', shortLabel: 'آموزش' }
  ];
  if (state.user && (state.user.role === 'INSTRUCTOR' || state.user.role === 'ADMIN')) {
    tabs.push({ id: 'instructor', label: 'پنل مربی', shortLabel: 'مربی' });
  }
  tabs.push(
    { id: 'sos', label: 'SOS فوری', shortLabel: 'SOS' },
    { id: 'profile', label: 'پروفایل و کارنامه', shortLabel: 'پروفایل' },
    { id: 'settings', label: 'تنظیمات', shortLabel: 'تنظیمات' }
  );
  return tabs;
}

function renderHeader() {
  const badge = document.getElementById('sync-badge');
  const authBtn = document.getElementById('auth-header-btn');
  if (badge) {
    badge.textContent = state.isOnline ? 'آنلاین • mt-dev.ir' : 'آفلاین (کش محلی)';
    badge.className = `status-pill ${state.isOnline ? '' : 'offline'}`;
  }
  if (authBtn) {
    authBtn.textContent = state.user ? `${state.user.name}` : 'ورود / ثبت‌نام';
  }
}

function renderNavs() {
  const tabs = getTabs();
  if (!tabs.some((t) => t.id === state.activeTab)) {
    state.activeTab = 'scenarios';
  }
  const sideNav = document.getElementById('side-nav');
  const bottomNav = document.getElementById('bottom-nav');
  clearNode(sideNav);
  clearNode(bottomNav);

  tabs.forEach((tab) => {
    sideNav.appendChild(
      el('button', {
        type: 'button',
        class: `nav-item ${state.activeTab === tab.id ? 'active' : ''}`,
        text: tab.label,
        onClick: () => {
          state.activeTab = tab.id;
          render();
        }
      })
    );
    bottomNav.appendChild(
      el('button', {
        type: 'button',
        class: `bottom-nav-btn ${state.activeTab === tab.id ? 'active' : ''}`,
        text: tab.shortLabel,
        onClick: () => {
          state.activeTab = tab.id;
          render();
        }
      })
    );
  });
}

function renderMain() {
  const main = document.getElementById('main-content');
  clearNode(main);
  switch (state.activeTab) {
    case 'learning':
      renderLearningTab(main);
      break;
    case 'instructor':
      renderInstructorTab(main);
      break;
    case 'sos':
      renderSosTab(main);
      break;
    case 'profile':
      renderProfileTab(main);
      break;
    case 'settings':
      renderSettingsTab(main);
      break;
    default:
      renderScenariosTab(main);
      break;
  }
}

function render() {
  renderHeader();
  renderNavs();
  renderMain();
}

function initEvents() {
  document.getElementById('theme-toggle-btn')?.addEventListener('click', () => {
    state.theme = state.theme === 'dark' ? 'light' : 'dark';
    applyTheme();
    render();
  });

  document.getElementById('auth-header-btn')?.addEventListener('click', () => {
    if (state.user) {
      state.activeTab = 'profile';
      render();
    } else {
      showAuthModal('login');
    }
  });

  document.getElementById('modal-backdrop')?.addEventListener('click', (e) => {
    if (e.target && e.target.id === 'modal-backdrop') {
      closeModal();
    }
  });

  window.addEventListener('online', () => {
    state.isOnline = true;
    syncAllData({ full: false });
  });
  window.addEventListener('offline', () => {
    state.isOnline = false;
    renderHeader();
  });

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  }
}

applyTheme();
loadOfflineSnapshot();
initEvents();
render();
syncAllData({ full: state.lastSync === 0 });
