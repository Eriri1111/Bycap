const API = '/api';
const DEFAULT_MERCHANT_ID = '11111111-1111-1111-1111-111111111111';

const BASE_USER = {
  fullName: 'Alfonso David Araujo Patiño',
  username: 'AlfonsoAraujo15',
  email: 'alfonso@bycap.io',
  password: 'Araujo15'
};

const USERS_STORAGE_KEY = 'bycap_registered_users_v1';
const VOICE_STORAGE_KEY = 'bycap_voice_enabled_v1';
const CHANNEL_EXTRA_STORAGE_KEY = 'bycap_channel_extra_v1';
const TX_META_STORAGE_KEY = 'bycap_tx_meta_v1';
const LOC_STORAGE_KEY = 'bycap_loc_state_v1';

const ALL_PAYMENT_CHANNELS = ['NFC', 'NEQUI', 'CARD', 'PSE', 'DAVIPLATA', 'NU_BANK'];

const BUSINESS_TYPE_LABELS = {
  STORE: 'Store',
  RESTAURANT: 'Restaurant',
  GAS_STATION: 'Gas Station',
  SUPERMARKET: 'Supermarket',
  PHARMACY: 'Pharmacy',
  OTHER: 'Other'
};

function loadUsers() {
  try {
    const raw = localStorage.getItem(USERS_STORAGE_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    const list = Array.isArray(parsed) ? parsed : [];
    if (!list.some(u => u.username.toLowerCase() === BASE_USER.username.toLowerCase())) {
      list.unshift({ ...BASE_USER });
    }
    return list;
  } catch (e) {
    return [{ ...BASE_USER }];
  }
}

function saveUsers(users) {
  try {
    localStorage.setItem(USERS_STORAGE_KEY, JSON.stringify(users));
  } catch (e) {}
}

function isVoiceEnabled() {
  try {
    const v = localStorage.getItem(VOICE_STORAGE_KEY);
    return v === null ? true : v === 'true';
  } catch (e) {
    return true;
  }
}

function setVoiceEnabled(val) {
  try {
    localStorage.setItem(VOICE_STORAGE_KEY, String(Boolean(val)));
  } catch (e) {}
  updateVoiceButtonUi();
}

function speakAction(text) {
  if (!isVoiceEnabled()) return;
  if (typeof window === 'undefined' || !('speechSynthesis' in window)) return;
  try {
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = 'es-CO';
    utter.rate = 1.05;
    window.speechSynthesis.speak(utter);
  } catch (e) {}
}

function updateVoiceButtonUi() {
  const enabled = isVoiceEnabled();
  const label = document.getElementById('voiceLabel');
  const icon = document.getElementById('voiceIcon');
  if (label) label.textContent = enabled ? 'Voice ON' : 'Voice OFF';
  if (icon) icon.className = enabled ? 'ti ti-volume me-1' : 'ti ti-volume-off me-1';
}

function loadChannelExtra() {
  try {
    const raw = localStorage.getItem(CHANNEL_EXTRA_STORAGE_KEY);
    return raw ? JSON.parse(raw) : {};
  } catch (e) {
    return {};
  }
}

function saveChannelExtra(extra) {
  try {
    localStorage.setItem(CHANNEL_EXTRA_STORAGE_KEY, JSON.stringify(extra));
  } catch (e) {}
}

function addChannelExtraCents(method, cents) {
  const extra = loadChannelExtra();
  const key = String(method || 'NFC').toUpperCase();
  extra[key] = Number(extra[key] || 0) + Number(cents || 0);
  saveChannelExtra(extra);
}

function loadTxMetaMap() {
  try {
    const raw = localStorage.getItem(TX_META_STORAGE_KEY);
    return raw ? JSON.parse(raw) : {};
  } catch (e) {
    return {};
  }
}

function saveTxMeta(ref, meta) {
  if (!ref) return;
  try {
    const map = loadTxMetaMap();
    map[String(ref)] = meta;
    localStorage.setItem(TX_META_STORAGE_KEY, JSON.stringify(map));
  } catch (e) {}
}

function loadLocState() {
  try {
    const raw = localStorage.getItem(LOC_STORAGE_KEY);
    if (raw) return JSON.parse(raw);
  } catch (e) {}
  return {
    merchantInitialized: false,
    merchantName: 'Bycap Flagship Store Valledupar',
    locations: [],
    assignments: [],
    posBindings: [],
    caps: {}
  };
}

function saveLocState(state) {
  try {
    localStorage.setItem(LOC_STORAGE_KEY, JSON.stringify(state));
  } catch (e) {}
}

let locState = loadLocState();
let cachedTransactions = [];
let latestMetrics = null;
let latestEmployeesCount = 0;

if (window.location.search) {
  window.history.replaceState({}, document.title, window.location.pathname);
}

const fmtCop = (cents) =>
  new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 })
    .format((cents || 0) / 100);

function formatCop(amount = 0) {
  return new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0
  }).format(Number(amount || 0));
}

function escapeHtml(str = '') {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function appendAuditLog(message, spokenText = null) {
  const list = document.getElementById('auditLogList');
  if (!list) return;
  const item = document.createElement('li');
  item.className = 'list-group-item small';
  item.textContent = `[${new Date().toLocaleTimeString()}] ${message}`;
  list.prepend(item);
  if (spokenText) speakAction(spokenText);
}

const sleep = (ms) => new Promise(resolve => setTimeout(resolve, ms));

// ==================== VIEW SWITCHER ====================
function activateView(viewId) {
  const link = document.querySelector(`#sidebarNavList .nav-link[data-view="${viewId}"]`);
  const targetSection = document.getElementById(viewId);
  if (!link || !targetSection) return;

  document.querySelectorAll('#sidebarNavList .nav-link').forEach(l => l.classList.remove('active'));
  link.classList.add('active');

  document.querySelectorAll('.view-section').forEach(sec => sec.classList.remove('active'));
  targetSection.classList.add('active');

  const labelText = link.textContent.trim();
  const titleEl = document.getElementById('currentViewTitle');
  if (titleEl) titleEl.textContent = labelText;

  sessionStorage.setItem('bycap_active_view', viewId);
  speakAction(`Abriendo ${labelText}`);

  if (viewId === 'view-locations') {
    initBusinessLocationsModule();
  } else if (viewId === 'view-dashboard') {
    renderChannelBreakdown();
    renderDashboardExtras();
  } else if (viewId === 'view-ledger') {
    renderTransactionsTable();
  } else if (viewId === 'view-terminal') {
    populateTerminalLocationSelect();
  }
}

// ==================== LOGIN & REGISTER ====================
const loginScreen = document.getElementById('loginScreen');
const appShell = document.getElementById('appShell');
const loginForm = document.getElementById('loginForm');
const registerForm = document.getElementById('registerForm');
const tabShowLogin = document.getElementById('tabShowLogin');
const tabShowRegister = document.getElementById('tabShowRegister');

function switchAuthTab(mode) {
  const isRegister = mode === 'register';
  loginForm?.classList.toggle('d-none', isRegister);
  registerForm?.classList.toggle('d-none', !isRegister);
  tabShowLogin?.classList.toggle('btn-primary', !isRegister);
  tabShowLogin?.classList.toggle('btn-outline-primary', isRegister);
  tabShowRegister?.classList.toggle('btn-primary', isRegister);
  tabShowRegister?.classList.toggle('btn-outline-primary', !isRegister);
  speakAction(isRegister ? 'Formulario de crear cuenta' : 'Formulario de iniciar sesión');
}

tabShowLogin?.addEventListener('click', () => switchAuthTab('login'));
tabShowRegister?.addEventListener('click', () => switchAuthTab('register'));

function getUserStorageKey(username) {
  return `bycap_user_state_${String(username || 'guest').toLowerCase()}`;
}

function createEmptyUserState() {
  return {
    merchantInitialized: false,
    merchantName: 'New Merchant Workspace',
    locations: [],
    assignments: [],
    posBindings: [],
    caps: {},
    channelExtra: {},
    txMeta: {},
    localTransactions: []
  };
}

function loadCurrentUserState(username) {
  const key = getUserStorageKey(username);
  try {
    const raw = localStorage.getItem(key);
    if (raw) return { ...createEmptyUserState(), ...JSON.parse(raw) };
  } catch (e) {}

  // Si es la cuenta principal y aún no tiene clave propia, migra los datos actuales
  if (String(username).toLowerCase() === BASE_USER.username.toLowerCase()) {
    const migrated = {
      ...createEmptyUserState(),
      ...loadLocState(),
      channelExtra: loadChannelExtra(),
      txMeta: loadTxMetaMap()
    };
    saveCurrentUserState(username, migrated);
    return migrated;
  }

  const fresh = createEmptyUserState();
  saveCurrentUserState(username, fresh);
  return fresh;
}

function saveCurrentUserState(username, state = null) {
  const activeUser = username || sessionStorage.getItem('bycap_auth_user') || BASE_USER.username;
  const payload = state || {
    merchantInitialized: locState.merchantInitialized,
    merchantName: locState.merchantName,
    locations: locState.locations,
    assignments: locState.assignments,
    posBindings: locState.posBindings,
    caps: locState.caps,
    channelExtra: loadChannelExtra(),
    txMeta: loadTxMetaMap(),
    localTransactions: cachedTransactions
  };
  try {
    localStorage.setItem(getUserStorageKey(activeUser), JSON.stringify(payload));
  } catch (e) {}
}

function openDashboard(username, welcomeSpeech = null) {
  sessionStorage.setItem('bycap_auth_user', username);
  const userLabel = document.getElementById('activeUserLabel');
  if (userLabel) userLabel.textContent = username;

  const isBaseUser = String(username).toLowerCase() === BASE_USER.username.toLowerCase();
  const uState = loadCurrentUserState(username);

  locState = {
    merchantInitialized: uState.merchantInitialized,
    merchantName: uState.merchantName,
    locations: uState.locations || [],
    assignments: uState.assignments || [],
    posBindings: uState.posBindings || [],
    caps: uState.caps || {}
  };
  saveLocState(locState);
  saveChannelExtra(uState.channelExtra || {});
  localStorage.setItem(TX_META_STORAGE_KEY, JSON.stringify(uState.txMeta || {}));
  cachedTransactions = isBaseUser ? cachedTransactions : (uState.localTransactions || []);

  const auditList = document.getElementById('auditLogList');
  if (auditList && !isBaseUser) {
    auditList.innerHTML = `<li class="list-group-item text-secondary small">New workspace started for ${escapeHtml(username)}.</li>`;
  }

  if (loginScreen) loginScreen.classList.add('d-none');
  if (appShell) appShell.classList.remove('d-none');

  updateVoiceButtonUi();
  appendAuditLog(`User "${username}" signed in.`, welcomeSpeech || `Bienvenido ${username}`);
  loadAllData();
  initBusinessLocationsModule();

  const lastView = sessionStorage.getItem('bycap_active_view');
  if (lastView && document.getElementById(lastView)) {
    activateView(lastView);
  }
}

const savedUser = sessionStorage.getItem('bycap_auth_user');
if (savedUser) {
  openDashboard(savedUser);
}

loginForm?.addEventListener('submit', (e) => {
  e.preventDefault();
  const user = document.getElementById('loginUser').value.trim();
  const pass = document.getElementById('loginPass').value.trim();
  const errBox = document.getElementById('loginError');

  const users = loadUsers();
  const found = users.find(
    u => u.username.toLowerCase() === user.toLowerCase() && u.password === pass
  );

  if (found) {
    errBox?.classList.add('d-none');
    openDashboard(found.username, `Sesión iniciada como ${found.fullName || found.username}`);
  } else {
    errBox?.classList.remove('d-none');
    speakAction('Usuario o contraseña incorrectos');
  }
});

registerForm?.addEventListener('submit', async (e) => {
  e.preventDefault();
  const fullName = document.getElementById('regFullName').value.trim();
  const username = document.getElementById('regUsername').value.trim();
  const email = document.getElementById('regEmail').value.trim();
  const password = document.getElementById('regPassword').value.trim();
  const fb = document.getElementById('registerFeedback');

  if (!fullName || !username || !email || password.length < 4) return;

  const users = loadUsers();
  const exists = users.some(u => u.username.toLowerCase() === username.toLowerCase());
  if (exists) {
    if (fb) {
      fb.className = 'alert alert-danger py-2 small mb-3';
      fb.textContent = 'Ese nombre de usuario ya existe. Elige otro.';
      fb.classList.remove('d-none');
    }
    speakAction('Ese nombre de usuario ya existe');
    return;
  }

  users.push({ fullName, username, email, password });
  saveUsers(users);

  if (fb) {
    fb.className = 'alert alert-success py-2 small mb-3';
    fb.textContent = `Cuenta creada para ${fullName}. Entrando a Bycap...`;
    fb.classList.remove('d-none');
  }
  speakAction(`Cuenta creada para ${fullName}`);

  await sleep(500);
  registerForm.reset();
  fb?.classList.add('d-none');
  openDashboard(username, `Bienvenido a Bycap, ${fullName}`);
});

document.getElementById('btnLogout')?.addEventListener('click', () => {
  speakAction('Cerrando sesión');
  sessionStorage.removeItem('bycap_auth_user');
  sessionStorage.removeItem('bycap_active_view');
  appShell?.classList.add('d-none');
  loginScreen?.classList.remove('d-none');
  const u = document.getElementById('loginUser');
  const p = document.getElementById('loginPass');
  if (u) u.value = '';
  if (p) p.value = '';
});

document.getElementById('btnToggleVoice')?.addEventListener('click', () => {
  const next = !isVoiceEnabled();
  setVoiceEnabled(next);
  if (next) {
    speakAction('Voz activada');
  } else if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
  }
});

// ==================== COLLAPSIBLE SIDEBAR & NAVIGATION ====================
function toggleSidebar() {
  document.body.classList.toggle('sidebar-collapsed');
  const collapsed = document.body.classList.contains('sidebar-collapsed');
  const icon = document.getElementById('floatingTabIcon');
  if (icon) {
    icon.className = collapsed
      ? 'ti ti-layout-sidebar-left-expand fs-2'
      : 'ti ti-layout-sidebar-left-collapse fs-2';
  }
  speakAction(collapsed ? 'Barra lateral oculta' : 'Barra lateral visible');
}

document.getElementById('topSidebarToggle')?.addEventListener('click', toggleSidebar);
document.getElementById('floatingSidebarTab')?.addEventListener('click', toggleSidebar);

document.querySelectorAll('#sidebarNavList .nav-link').forEach(link => {
  link.addEventListener('click', (e) => {
    e.preventDefault();
    activateView(link.getAttribute('data-view'));
  });
});

// ==================== DATA LOADING & DASHBOARD STATS ====================
function renderChannelBreakdown() {
  const box = document.getElementById('channelBreakdownBox');
  const topBadge = document.getElementById('topChannelBadge');
  if (!box) return;

  const baseMap = latestMetrics?.volumeByMethodCents || {};
  const extraMap = loadChannelExtra();

  const merged = {};
  ALL_PAYMENT_CHANNELS.forEach(ch => {
    merged[ch] = Number(baseMap[ch] || 0) + Number(extraMap[ch] || 0);
  });
  Object.entries(baseMap).forEach(([ch, val]) => {
    merged[ch] = (merged[ch] || 0) + Number(val || 0);
  });
  Object.entries(extraMap).forEach(([ch, val]) => {
    if (!ALL_PAYMENT_CHANNELS.includes(ch)) {
      merged[ch] = (merged[ch] || 0) + Number(val || 0);
    }
  });

  const entries = Object.entries(merged).sort((a, b) => Number(b[1]) - Number(a[1]));
  const totalSum = entries.reduce((acc, [, v]) => acc + Number(v || 0), 0) || 1;

  if (topBadge && entries.length > 0) {
    topBadge.textContent = `Top: ${entries[0][0]}`;
  }

  box.innerHTML = entries.map(([method, cents]) => {
    const pct = Math.round((Number(cents) / totalSum) * 100);
    return `
      <div class="mb-3">
        <div class="d-flex justify-content-between mb-1">
          <strong>${escapeHtml(method)}</strong>
          <span>${fmtCop(cents)} (${pct}%)</span>
        </div>
        <div class="progress progress-sm">
          <div class="progress-bar bg-primary" style="width: ${pct}%"></div>
        </div>
      </div>
    `;
  }).join('');
}

function renderDashboardExtras() {
  const capBox = document.getElementById('dashLocationCapStats');
  const recentBox = document.getElementById('dashRecentTxList');
  const badgeEl = document.getElementById('dashTxSummaryBadge');

  const approvedCount = cachedTransactions.filter(t => t.status === 'APPROVED').length;
  const declinedCount = cachedTransactions.filter(t => t.status === 'DECLINED').length;
  if (badgeEl) {
    badgeEl.textContent = `${approvedCount} Approved / ${declinedCount} Declined`;
  }

  if (capBox) {
    const locs = Array.isArray(locState.locations) ? locState.locations : [];
    if (locs.length === 0) {
      capBox.innerHTML = `<div class="text-secondary small">No locations synced yet. Open <b>Business Locations</b> to load from DB.</div>`;
    } else {
      const ranked = [...locs]
        .map(l => {
          const cap = Number(locState.caps?.[l.id] || 5000000);
          const processed = Number(l.processedToday || 0);
          const pct = Math.min(100, Math.round((processed / Math.max(cap, 1)) * 100));
          return { ...l, cap, processed, pct };
        })
        .sort((a, b) => b.processed - a.processed)
        .slice(0, 5);

      capBox.innerHTML = ranked.map(item => `
        <div class="mb-2 pb-2 border-bottom border-secondary-subtle">
          <div class="d-flex justify-content-between small mb-1">
            <span>
              <b>${escapeHtml(item.name)}</b>
              <span class="text-secondary">(${escapeHtml(item.code)})</span>
            </span>
            <span><b>${formatCop(item.processed)}</b> / ${formatCop(item.cap)} (${item.pct}%)</span>
          </div>
          <div class="progress progress-sm">
            <div class="progress-bar ${item.pct >= 90 ? 'bg-danger' : item.pct >= 70 ? 'bg-warning' : 'bg-success'}" style="width: ${item.pct}%"></div>
          </div>
        </div>
      `).join('');
    }
  }

  if (recentBox) {
    const latest = [...cachedTransactions].reverse().slice(0, 4);
    if (latest.length === 0) {
      recentBox.innerHTML = `<div class="text-secondary">No recent transactions available.</div>`;
    } else {
      recentBox.innerHTML = latest.map(tx => {
        const info = resolveTransactionInfo(tx);
        return `
          <div class="d-flex justify-content-between align-items-center py-1 border-bottom border-secondary-subtle">
            <div>
              <code>${escapeHtml(tx.reference || 'TX')}</code>
              <span class="badge bg-azure-lt ms-1">${escapeHtml(info.method)}</span>
              <span class="text-secondary ms-1">· ${escapeHtml(info.businessName)}</span>
            </div>
            <div>
              <b class="me-2">${fmtCop(tx.amountInCents)}</b>
              <span class="badge ${tx.status === 'APPROVED' ? 'bg-green-lt' : 'bg-red-lt'}">${escapeHtml(tx.status || '')}</span>
            </div>
          </div>
        `;
      }).join('');
    }
  }
}

async function loadAllData() {
  try {
    const [health, metrics, txs, emps] = await Promise.all([
      fetch(`${API}/health`).then(r => r.ok ? r.json() : null).catch(() => null),
      fetch(`${API}/dashboard/metrics`).then(r => r.ok ? r.json() : null).catch(() => null),
      fetch(`${API}/transactions`).then(r => r.ok ? r.json() : []).catch(() => []),
      fetch(`${API}/employees`).then(r => r.ok ? r.json() : []).catch(() => [])
    ]);

    const badge = document.getElementById('dbStatusBadge');
    if (badge) {
      badge.textContent = health && health.databaseEngine
        ? `● ${health.databaseEngine} Connected`
        : '● H2 Embedded Connected';
    }

    const activeUser = sessionStorage.getItem('bycap_auth_user') || BASE_USER.username;
    const isBaseUser = String(activeUser).toLowerCase() === BASE_USER.username.toLowerCase();
    const uState = loadCurrentUserState(activeUser);

    cachedTransactions = isBaseUser
      ? (Array.isArray(txs) ? txs : [])
      : (Array.isArray(uState.localTransactions) ? uState.localTransactions : []);
    latestMetrics = metrics;
    latestEmployeesCount = Array.isArray(emps) ? emps.length : 0;

    const volEl = document.getElementById('kpiVolume');
    const txEl = document.getElementById('kpiTotalTx');
    const rateEl = document.getElementById('kpiApprovalRate');
    const avgEl = document.getElementById('kpiAvgTicket');
    const teamEl = document.getElementById('kpiTeam');

    const extraTotalCents = Object.values(loadChannelExtra()).reduce((a, b) => a + Number(b || 0), 0);
    const totalCents = Number(metrics?.totalApprovedAmountCents || 0) + extraTotalCents;
    const totalCount = Number(metrics?.totalTransactionsCount || cachedTransactions.length || 0);
    const avgCents = totalCount > 0 ? Math.round(totalCents / totalCount) : 0;

    if (volEl) volEl.textContent = fmtCop(totalCents);
    if (txEl) txEl.textContent = totalCount;
    if (rateEl) rateEl.textContent = `${metrics?.approvalRate ?? 100}%`;
    if (avgEl) avgEl.textContent = fmtCop(avgCents);
    if (teamEl) teamEl.textContent = latestEmployeesCount;

    renderChannelBreakdown();
    renderTransactionsTable();
    renderEmployeesTable(Array.isArray(emps) ? emps : []);
    renderDashboardExtras();
    appendAuditLog(`Synced ${cachedTransactions.length} transactions and ${latestEmployeesCount} staff records.`);
  } catch (err) {
    console.error('Failed to load dashboard data:', err);
  }
}

// ==================== TRANSACTION LEDGER WITH BUSINESS & FILTERS ====================
function inferMethodFromTx(tx, meta) {
  if (meta && meta.method) return String(meta.method).toUpperCase();
  if (tx.paymentMethod) return String(tx.paymentMethod).toUpperCase();
  const gw = String(tx.gatewayTransactionId || '').toLowerCase();
  if (gw.includes('nequi')) return 'NEQUI';
  if (gw.includes('daviplata')) return 'DAVIPLATA';
  if (gw.includes('nu')) return 'NU_BANK';
  if (gw.includes('card')) return 'CARD';
  if (gw.includes('pse')) return 'PSE';
  return 'NFC';
}

function resolveTransactionInfo(tx) {
  const metaMap = loadTxMetaMap();
  const meta = metaMap[String(tx.reference || '')] || null;
  const method = inferMethodFromTx(tx, meta);

  let businessName = meta?.businessName || '';
  let businessType = meta?.businessType || '';

  if (!businessName && Array.isArray(locState.locations) && locState.locations.length > 0) {
    const activeLocs = locState.locations.filter(l => l.status === 'ACTIVE');
    const pool = activeLocs.length > 0 ? activeLocs : locState.locations;
    const refStr = String(tx.reference || '');
    let hash = 0;
    for (let i = 0; i < refStr.length; i++) {
      hash = (hash * 31 + refStr.charCodeAt(i)) >>> 0;
    }
    const picked = pool[hash % pool.length];
    businessName = picked.name;
    businessType = picked.type || 'STORE';
  }

  if (!businessName) {
    businessName = 'Bycap Flagship Valledupar';
    businessType = 'STORE';
  }
  if (!businessType) {
    businessType = 'STORE';
  }

  const businessTypeLabel = BUSINESS_TYPE_LABELS[businessType] || businessType;
  return { method, businessName, businessType, businessTypeLabel };
}

function renderTransactionsTable() {
  const tbody = document.getElementById('tablerTxBody');
  if (!tbody) return;

  const q = (document.getElementById('ledgerSearch')?.value || '').trim().toLowerCase();
  const statusFilter = document.getElementById('ledgerStatusFilter')?.value || 'ALL';
  const typeFilter = document.getElementById('ledgerBusinessTypeFilter')?.value || 'ALL';
  const methodFilter = document.getElementById('ledgerMethodFilter')?.value || 'ALL';

  const filtered = cachedTransactions.filter(tx => {
    const info = resolveTransactionInfo(tx);
    const matchesQ =
      !q ||
      (tx.reference || '').toLowerCase().includes(q) ||
      (tx.customerName || '').toLowerCase().includes(q) ||
      (tx.customerEmail || '').toLowerCase().includes(q) ||
      (tx.gatewayTransactionId || '').toLowerCase().includes(q) ||
      info.businessName.toLowerCase().includes(q) ||
      info.businessTypeLabel.toLowerCase().includes(q) ||
      info.method.toLowerCase().includes(q);

    const matchesStatus = statusFilter === 'ALL' || tx.status === statusFilter;
    const matchesType = typeFilter === 'ALL' || info.businessType === typeFilter;
    const matchesMethod = methodFilter === 'ALL' || info.method === methodFilter;

    return matchesQ && matchesStatus && matchesType && matchesMethod;
  });

  if (filtered.length === 0) {
    tbody.innerHTML = `<tr><td colspan="7" class="text-center text-secondary py-4">No transactions match the selected filters.</td></tr>`;
    return;
  }

  tbody.innerHTML = filtered.map(tx => {
    const info = resolveTransactionInfo(tx);
    return `
      <tr>
        <td><code>${escapeHtml(tx.reference)}</code></td>
        <td>
          <div>${escapeHtml(tx.customerName || 'Customer')}</div>
          <div class="text-secondary small">${escapeHtml(tx.customerEmail || '')}</div>
        </td>
        <td>
          <div class="fw-semibold">${escapeHtml(info.businessName)}</div>
          <span class="badge bg-purple-lt">${escapeHtml(info.businessTypeLabel)}</span>
        </td>
        <td><span class="badge bg-azure-lt">${escapeHtml(info.method)}</span></td>
        <td><strong>${fmtCop(tx.amountInCents)}</strong></td>
        <td><span class="badge ${tx.status === 'APPROVED' ? 'bg-green-lt' : 'bg-red-lt'}">${escapeHtml(tx.status)}</span></td>
        <td class="text-secondary small"><code>${escapeHtml(tx.gatewayTransactionId || '-')}</code></td>
      </tr>
    `;
  }).join('');
}

['ledgerSearch', 'ledgerStatusFilter', 'ledgerBusinessTypeFilter', 'ledgerMethodFilter'].forEach(id => {
  document.getElementById(id)?.addEventListener('input', renderTransactionsTable);
  document.getElementById(id)?.addEventListener('change', renderTransactionsTable);
});

// ==================== PAYMENTS & ADD MONEY LOADING ====================
async function submitPayment({ customerName, customerEmail, amountCop, paymentMethodCode, token }) {
  const backendMethod = ['NFC', 'CARD', 'PSE', 'NEQUI'].includes(paymentMethodCode)
    ? paymentMethodCode
    : 'NFC';
const activeUser = sessionStorage.getItem('bycap_auth_user') || BASE_USER.username;
    if (String(activeUser).toLowerCase() !== BASE_USER.username.toLowerCase() && res.ok) {
      const uState = loadCurrentUserState(activeUser);
      uState.localTransactions = [data, ...(uState.localTransactions || [])];
      saveCurrentUserState(activeUser, uState);
      cachedTransactions = uState.localTransactions;
      renderTransactionsTable();
      renderDashboardExtras();
    }
  try {
    const res = await fetch(`${API}/transactions`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        customerName,
        customerEmail,
        amountInCents: Math.round(Number(amountCop)) * 100,
        paymentMethodCode: backendMethod,
        token
      })
    });
    const data = await res.json();
    await loadAllData();
    appendAuditLog(`Transaction ${data.reference || ''} (${paymentMethodCode}) -> ${data.status}`);
    return { ok: res.ok, data };
  } catch (err) {
    return {
      ok: false,
      data: { message: 'Could not reach payment backend.' }
    };
  }
}
function findLocationByIdOrFallback(locationId) {
  if (!Array.isArray(locState.locations) || locState.locations.length === 0) return null;
  const found = locState.locations.find((l) => String(l.id) === String(locationId));
  if (found) return found;
  return locState.locations.find((l) => l.status === 'ACTIVE') || locState.locations[0];
}

function addProcessedToLocation(locationId, amountCop) {
  const targetLoc = findLocationByIdOrFallback(locationId);
  if (!targetLoc) return null;

  targetLoc.processedToday = Number(targetLoc.processedToday || 0) + Number(amountCop || 0);
  if (!locState.caps) locState.caps = {};
  if (!locState.caps[targetLoc.id]) locState.caps[targetLoc.id] = 5000000;

  saveLocState(locState);

  const capSelect = document.getElementById('cap-location-id');
  if (capSelect) capSelect.value = targetLoc.id;

  renderAllLocationViews();
  return targetLoc;
}

async function executeDashboardQuickCharge(amountCop) {
  const cleanAmount = Number(amountCop || 0);
  const selectedLocId = document.getElementById('quickNfcLocationSelect')?.value || '';
  const selectedMethod = document.getElementById('quickNfcMethodSelect')?.value || 'NFC';
  const loaderEl = document.getElementById('quickNfcLoader');
  const loaderText = document.getElementById('quickNfcLoaderText');
  const alertDiv = document.getElementById('quickNfcAlert');

  if (!cleanAmount || cleanAmount < 100) {
    if (alertDiv) {
      alertDiv.innerHTML = `<div class="alert alert-warning small mb-0">Enter a valid amount ($100 COP or more).</div>`;
    }
    speakAction('Ingresa un monto válido');
    return;
  }

  const targetPreview = findLocationByIdOrFallback(selectedLocId);
  const locNamePreview = targetPreview ? targetPreview.name : 'la sede seleccionada';

  if (loaderText) {
    loaderText.textContent = `Adding ${formatCop(cleanAmount)} via ${selectedMethod} to ${locNamePreview}...`;
  }
  loaderEl?.classList.remove('d-none');
  if (alertDiv) alertDiv.innerHTML = '';
  speakAction(`Agregando ${cleanAmount} pesos por ${selectedMethod} en ${locNamePreview}`);

  const interactiveBtns = document.querySelectorAll('.quick-nfc-btn, #btnQuickCustomCharge');
  interactiveBtns.forEach(b => (b.disabled = true));

  try {
    await sleep(650);
    const result = await submitPayment({
      customerName: `${selectedMethod} Quick Customer`,
      customerEmail: `${selectedMethod.toLowerCase()}@bycap.io`,
      amountCop: cleanAmount,
      paymentMethodCode: selectedMethod,
      token: `tok_quick_${selectedMethod.toLowerCase()}`
    });

    if (result.ok) {
      addChannelExtraCents(selectedMethod, cleanAmount * 100);
      const updatedLoc = addProcessedToLocation(selectedLocId, cleanAmount);
      const locLabel = updatedLoc ? updatedLoc.name : 'Selected Location';

      if (result.data.reference) {
        saveTxMeta(result.data.reference, {
          method: selectedMethod,
          businessName: locLabel,
          businessType: updatedLoc?.type || 'STORE'
        });
      }

      renderTransactionsTable();
      renderChannelBreakdown();
      renderDashboardExtras();

      if (alertDiv) {
        alertDiv.innerHTML = `
          <div class="alert alert-success small mb-0">
            Added ${formatCop(cleanAmount)} (${escapeHtml(selectedMethod)}): <code>${escapeHtml(result.data.reference)}</code><br>
            Debited in <b>${escapeHtml(locLabel)}</b> &amp; updated Daily Cap.
          </div>`;
      }
      speakAction(`Pago aprobado por ${cleanAmount} pesos en ${locLabel}`);
    } else if (alertDiv) {
      alertDiv.innerHTML = `<div class="alert alert-danger small mb-0">${escapeHtml(result.data.message || 'Payment failed')}</div>`;
      speakAction('No se pudo completar el cobro');
    }
  } finally {
    loaderEl?.classList.add('d-none');
    interactiveBtns.forEach(b => (b.disabled = false));
  }
}

document.getElementById('tablerPayForm')?.addEventListener('submit', async (e) => {
  e.preventDefault();
  const amountCop = Number(document.getElementById('payAmount').value);
  const method = document.getElementById('payMethod').value;
  const selectedLocId = document.getElementById('payLocationSelect')?.value || '';
  const targetLoc = findLocationByIdOrFallback(selectedLocId);
  const locName = targetLoc ? targetLoc.name : 'Bycap Flagship Valledupar';
  const locType = targetLoc?.type || 'STORE';

  const loader = document.getElementById('terminalChargeLoader');
  const loaderText = document.getElementById('terminalChargeLoaderText');
  const submitBtn = document.getElementById('btnTerminalAuthorize');

  if (loaderText) loaderText.textContent = `Adding ${formatCop(amountCop)} via ${method} in ${locName}...`;
  loader?.classList.remove('d-none');
  if (submitBtn) submitBtn.disabled = true;
  speakAction(`Autorizando pago de ${amountCop} pesos por ${method} en ${locName}`);

  try {
    await sleep(600);
    const result = await submitPayment({
      customerName: document.getElementById('payName').value,
      customerEmail: document.getElementById('payEmail').value,
      amountCop,
      paymentMethodCode: method,
      token: document.getElementById('payToken').value
    });

    const box = document.getElementById('terminalReceiptBox');
    if (!box) return;
    if (result.ok) {
      if (result.data.reference) {
        saveTxMeta(result.data.reference, {
          method,
          businessName: locName,
          businessType: locType
        });
      }
      if (result.data.status === 'APPROVED') {
        addChannelExtraCents(method, amountCop * 100);
        addProcessedToLocation(selectedLocId, amountCop);
        renderChannelBreakdown();
      }
      renderTransactionsTable();
      renderDashboardExtras();

      box.innerHTML = `
        <div class="alert ${result.data.status === 'APPROVED' ? 'alert-success' : 'alert-danger'} mb-0">
          <strong>Status: ${escapeHtml(result.data.status)}</strong><br>
          Reference: <code>${escapeHtml(result.data.reference)}</code><br>
          Debited Business: <b>${escapeHtml(locName)}</b> (${escapeHtml(method)})<br>
          Amount: ${fmtCop(result.data.amountInCents)}<br>
          Message: ${escapeHtml(result.data.gatewayMessage || '')}
        </div>`;
      speakAction(`Transacción ${result.data.status}`);
    } else {
      box.innerHTML = `<div class="alert alert-danger mb-0">${escapeHtml(result.data.message || 'Payment failed')}</div>`;
    }
  } finally {
    loader?.classList.add('d-none');
    if (submitBtn) submitBtn.disabled = false;
  }
});

document.querySelectorAll('.quick-nfc-btn').forEach(btn => {
  btn.addEventListener('click', async () => {
    await executeDashboardQuickCharge(Number(btn.getAttribute('data-amount')));
  });
});

document.getElementById('btnQuickCustomCharge')?.addEventListener('click', async () => {
  const input = document.getElementById('quickCustomAmount');
  await executeDashboardQuickCharge(Number(input?.value || 0));
});

document.getElementById('quickCustomAmount')?.addEventListener('keydown', async (e) => {
  if (e.key === 'Enter') {
    e.preventDefault();
    await executeDashboardQuickCharge(Number(e.target.value || 0));
  }
});

document.getElementById('btnDashGoLocations')?.addEventListener('click', () => activateView('view-locations'));
document.getElementById('btnDashGoTerminal')?.addEventListener('click', () => activateView('view-terminal'));
document.getElementById('btnDashGoLedger')?.addEventListener('click', () => activateView('view-ledger'));
document.getElementById('btnDashResetDailyCaps')?.addEventListener('click', () => {
  if (!Array.isArray(locState.locations)) return;
  locState.locations.forEach(l => { l.processedToday = 0; });
  saveLocState(locState);
  renderAllLocationViews();
  appendAuditLog('Reset processedToday across all business locations.', 'Acumulados diarios reiniciados a cero');
});

// ==================== TEAM & WEBHOOK ====================
function renderEmployeesTable(emps) {
  const tbody = document.getElementById('teamTableBody');
  if (!tbody) return;
  tbody.innerHTML = emps.map(emp => `
    <tr>
      <td>${escapeHtml(emp.fullName)}</td>
      <td class="text-secondary">${escapeHtml(emp.email)}</td>
      <td><span class="badge bg-purple-lt">${escapeHtml(emp.role)}</span></td>
      <td><span class="badge bg-green-lt">${emp.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
    </tr>
  `).join('');
}

document.getElementById('employeeForm')?.addEventListener('submit', async (e) => {
  e.preventDefault();
  const empName = document.getElementById('empName').value;
  const res = await fetch(`${API}/employees`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      fullName: empName,
      email: document.getElementById('empEmail').value,
      role: document.getElementById('empRole').value
    })
  });
  if (res.ok) {
    document.getElementById('empName').value = '';
    document.getElementById('empEmail').value = '';
    await loadAllData();
    appendAuditLog(`New merchant employee "${empName}" saved.`, `Empleado ${empName} registrado`);
  }
});

document.getElementById('btnSendWebhook')?.addEventListener('click', async () => {
  const reference = document.getElementById('whReference').value.trim();
  const status = document.getElementById('whStatus').value;
  const amountInCents = Number(document.getElementById('whAmountCents').value);
  const timestamp = Math.floor(Date.now() / 1000);
  const wompiTransactionId = `wompi_evt_${Date.now()}`;
  const raw = `${wompiTransactionId}${status}${amountInCents}COP${timestamp}prod_events_bycap_secret_2026`;

  const buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(raw));
  const signature = Array.from(new Uint8Array(buf)).map(b => b.toString(16).padStart(2, '0')).join('');

  const res = await fetch(`${API}/transactions/webhook/wompi`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      reference,
      wompiTransactionId,
      status,
      amountInCents,
      currency: 'COP',
      timestamp,
      signature
    })
  });
  const data = await res.json();
  const out = document.getElementById('webhookOutput');
  if (out) out.textContent = JSON.stringify(data, null, 2);
  await loadAllData();
  appendAuditLog(`Dispatched webhook for ${reference || 'N/A'}.`, `Webhook enviado con estado ${status}`);
});

document.getElementById('btnSyncAll')?.addEventListener('click', async () => {
  speakAction('Sincronizando datos');
  await loadAllData();
  await syncLocationsFromDb();
});

// ==================== BYCAP BUSINESS LOCATIONS (DB + 4 MODULES + 6 TYPES) ====================
function renderMerchantBanner() {
  const titleEl = document.getElementById('merchant-status-title');
  const descEl = document.getElementById('merchant-status-desc');
  const bannerEl = document.getElementById('merchant-bootstrap-banner');
  if (!titleEl || !descEl || !bannerEl) return;

  if (locState.merchantInitialized || locState.locations.length > 0) {
    bannerEl.classList.remove('border-warning');
    bannerEl.classList.add('border-success');
    titleEl.className = 'fw-bold text-success';
    titleEl.textContent = `Merchant Active: ${locState.merchantName}`;
    descEl.innerHTML = `Synced with H2 DB for merchant <code>${DEFAULT_MERCHANT_ID}</code> (${locState.locations.length} locations).`;
  } else {
    bannerEl.classList.remove('border-success');
    bannerEl.classList.add('border-warning');
    titleEl.className = 'fw-bold text-yellow';
    titleEl.textContent = 'Merchant Bootstrap & Health Check';
    descEl.innerHTML = `Merchant ID <code>${DEFAULT_MERCHANT_ID}</code>. Click <b>Sync DB Locations</b> to load from database.`;
  }
}

async function syncLocationsFromDb() {
  try {
    const res = await fetch(`${API}/merchants/${DEFAULT_MERCHANT_ID}/locations`);
    if (!res.ok) return false;
    const rows = await res.json();
    if (!Array.isArray(rows)) return false;

    locState.merchantInitialized = true;
    const prevById = new Map((locState.locations || []).map(x => [String(x.id), x]));

    locState.locations = rows.map((r, idx) => {
      const id = String(r.id || r.code || `LOC-${idx + 1}`);
      const prev = prevById.get(id);
      return {
        id,
        name: r.name,
        code: r.code,
        type: r.businessType || r.type || 'OTHER',
        address: r.address || '',
        city: r.city || 'Valledupar',
        department: r.department || 'Cesar',
        status: r.status || 'ACTIVE',
        processedToday: prev ? prev.processedToday : 0
      };
    });

    locState.locations.forEach((l) => {
      if (!locState.caps[l.id]) locState.caps[l.id] = 5000000;
    });

    saveLocState(locState);
    renderAllLocationViews();
    return true;
  } catch (err) {
    return false;
  }
}

function runLocationHealthCheck() {
  const box = document.getElementById('location-health-checklist');
  if (!box) return;
  box.classList.remove('d-none');
  speakAction('Ejecutando chequeo de sedes');

  if (locState.locations.length === 0) {
    box.innerHTML = `<span class="text-warning">⚠ No business locations loaded yet. Click <b>Sync DB Locations</b>.</span>`;
    return;
  }

  const items = locState.locations.map((loc) => {
    const staffCount = locState.assignments.filter((a) => String(a.locationId) === String(loc.id)).length;
    const posCount = locState.posBindings.filter((p) => String(p.locationId) === String(loc.id)).length;
    const ready = loc.status === 'ACTIVE' && staffCount > 0 && posCount > 0;
    const badge = ready
      ? `<span class="badge bg-green-lt text-success">READY FOR NFC</span>`
      : `<span class="badge bg-yellow-lt text-warning">NEEDS SETUP</span>`;
    return `<div class="d-flex justify-content-between py-1 border-bottom border-secondary-subtle">
      <span><b>${escapeHtml(loc.name)}</b> (${escapeHtml(loc.code)}) — Staff: ${staffCount} | POS: ${posCount}</span>
      ${badge}
    </div>`;
  });
  box.innerHTML = items.join('');
}

function populateTerminalLocationSelect() {
  const payLocEl = document.getElementById('payLocationSelect');
  if (!payLocEl) return;
  const prev = payLocEl.value;
  const list = locState.locations || [];
  if (list.length === 0) {
    payLocEl.innerHTML = `<option value="">Bycap Flagship Valledupar (STORE)</option>`;
    return;
  }
  payLocEl.innerHTML = list
    .map(l => `<option value="${escapeHtml(l.id)}" ${l.status === 'CLOSED' ? 'disabled' : ''}>${escapeHtml(l.name)} (${escapeHtml(BUSINESS_TYPE_LABELS[l.type] || l.type)})</option>`)
    .join('');
  if (prev && list.some(l => String(l.id) === String(prev))) {
    payLocEl.value = prev;
  } else {
    const firstActive = list.find(l => l.status === 'ACTIVE');
    if (firstActive) payLocEl.value = firstActive.id;
  }
}

function populateLocationSelects() {
  const selects = ['assign-location-id', 'pos-location-id', 'cap-location-id'];
  selects.forEach((id) => {
    const el = document.getElementById(id);
    if (!el) return;
    const prev = el.value;
    if (locState.locations.length === 0) {
      el.innerHTML = `<option value="">No locations available</option>`;
      return;
    }
    el.innerHTML = locState.locations
      .map((l) => `<option value="${escapeHtml(l.id)}">${escapeHtml(l.name)} (${escapeHtml(l.status)})</option>`)
      .join('');
    if (prev && locState.locations.some((l) => String(l.id) === String(prev))) {
      el.value = prev;
    }
  });
}

function populateQuickNfcLocationSelect() {
  const selectEl = document.getElementById('quickNfcLocationSelect');
  if (!selectEl) return;

  const prev = selectEl.value;
  const list = locState.locations || [];

  if (list.length === 0) {
    selectEl.innerHTML = `<option value="">Default Merchant (Bycap Flagship)</option>`;
    return;
  }

  selectEl.innerHTML = list
    .map((l) => {
      const disabled = l.status === 'CLOSED' ? 'disabled' : '';
      return `<option value="${escapeHtml(l.id)}" ${disabled}>${escapeHtml(l.name)} (${escapeHtml(l.code)}) — ${escapeHtml(l.status)}</option>`;
    })
    .join('');

  if (prev && list.some((l) => String(l.id) === String(prev))) {
    selectEl.value = prev;
  } else {
    const firstActive = list.find((l) => l.status === 'ACTIVE');
    if (firstActive) selectEl.value = firstActive.id;
  }
}

function renderLocationsTable() {
  const tbody = document.getElementById('locations-tbody');
  if (!tbody) return;

  const q = (document.getElementById('loc-search')?.value || '').trim().toLowerCase();
  const typeFilter = document.getElementById('loc-filter-type')?.value || 'ALL';
  const statusFilter = document.getElementById('loc-filter-status')?.value || 'ALL';

  document.getElementById('loc-kpi-total').textContent = locState.locations.length;
  document.getElementById('loc-kpi-active').textContent = locState.locations.filter((l) => l.status === 'ACTIVE').length;
  document.getElementById('loc-kpi-inactive').textContent = locState.locations.filter((l) => l.status === 'INACTIVE').length;
  document.getElementById('loc-kpi-closed').textContent = locState.locations.filter((l) => l.status === 'CLOSED').length;

  const filtered = locState.locations.filter((l) => {
    const matchText =
      !q ||
      (l.name || '').toLowerCase().includes(q) ||
      (l.code || '').toLowerCase().includes(q) ||
      (l.city || '').toLowerCase().includes(q);
    const matchType = typeFilter === 'ALL' || l.type === typeFilter;
    const matchStatus = statusFilter === 'ALL' || l.status === statusFilter;
    return matchText && matchType && matchStatus;
  });

  if (filtered.length === 0) {
    tbody.innerHTML = `<tr><td colspan="5" class="text-center text-secondary py-3">No locations match the current filter.</td></tr>`;
    return;
  }

  tbody.innerHTML = filtered
    .map((l) => {
      const badgeClass =
        l.status === 'ACTIVE'
          ? 'bg-green-lt text-success'
          : l.status === 'INACTIVE'
          ? 'bg-yellow-lt text-warning'
          : 'bg-red-lt text-danger';

      const nextStatusBtn =
        l.status === 'CLOSED'
          ? `<button type="button" class="btn btn-sm btn-outline-secondary" disabled title="CLOSED location cannot change status">Closed</button>`
          : `<button type="button" class="btn btn-sm btn-outline-warning me-1" onclick="cycleLocationStatus('${escapeHtml(l.id)}')">Toggle Status</button>
             <button type="button" class="btn btn-sm btn-outline-danger" onclick="closeLocation('${escapeHtml(l.id)}')">Close</button>`;

      const typeLabel = BUSINESS_TYPE_LABELS[l.type] || l.type;

      return `<tr>
        <td><div class="fw-semibold">${escapeHtml(l.name)}</div><div class="text-secondary small">${escapeHtml(l.code)}</div></td>
        <td><span class="badge bg-azure-lt">${escapeHtml(typeLabel)}</span></td>
        <td>${escapeHtml(l.city || '-')}</td>
        <td><span class="badge ${badgeClass}">${escapeHtml(l.status)}</span></td>
        <td class="text-end">${nextStatusBtn}</td>
      </tr>`;
    })
    .join('');
}

async function patchLocationStatus(id, newStatus) {
  try {
    await fetch(`${API}/locations/${id}/status`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status: newStatus })
    });
  } catch (e) {}
}

window.cycleLocationStatus = async function (id) {
  const loc = locState.locations.find((x) => String(x.id) === String(id));
  if (!loc || loc.status === 'CLOSED') return;
  const nextStatus = loc.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
  loc.status = nextStatus;
  saveLocState(locState);
  renderAllLocationViews();
  speakAction(`Sede ${loc.name} cambiada a ${nextStatus}`);
  await patchLocationStatus(id, nextStatus);
};

window.closeLocation = async function (id) {
  const loc = locState.locations.find((x) => String(x.id) === String(id));
  if (!loc) return;
  loc.status = 'CLOSED';
  saveLocState(locState);
  renderAllLocationViews();
  speakAction(`Sede ${loc.name} cerrada`);
  await patchLocationStatus(id, 'CLOSED');
};

function renderAssignments() {
  const container = document.getElementById('staff-assignments-list');
  if (!container) return;
  if (locState.assignments.length === 0) {
    container.innerHTML = `<div class="text-secondary">No staff assigned to locations yet.</div>`;
    return;
  }
  container.innerHTML = locState.assignments
    .map((a, idx) => {
      const loc = locState.locations.find((l) => String(l.id) === String(a.locationId));
      return `<div class="d-flex justify-content-between align-items-center py-1 border-bottom border-secondary-subtle">
        <span><b>${escapeHtml(a.staffName)}</b> <span class="badge bg-azure-lt text-primary">${escapeHtml(a.role)}</span> → ${escapeHtml(loc ? loc.name : a.locationId)}</span>
        <button type="button" class="btn btn-sm btn-outline-danger py-0 px-2" onclick="removeAssignment(${idx})">Remove</button>
      </div>`;
    })
    .join('');
}

window.removeAssignment = function (idx) {
  locState.assignments.splice(idx, 1);
  saveLocState(locState);
  renderAssignments();
  speakAction('Asignación removida');
};

function renderPosBindings() {
  const container = document.getElementById('pos-bindings-list');
  if (!container) return;
  if (locState.posBindings.length === 0) {
    container.innerHTML = `<div class="text-secondary">No POS / NFC readers bound to locations yet.</div>`;
    return;
  }
  container.innerHTML = locState.posBindings
    .map((p, idx) => {
      const loc = locState.locations.find((l) => String(l.id) === String(p.locationId));
      const isLocClosed = !loc || loc.status !== 'ACTIVE';
      const statusBadge = isLocClosed
        ? `<span class="badge bg-red-lt text-danger">BLOCKED (Location ${loc ? loc.status : 'Missing'})</span>`
        : `<span class="badge bg-green-lt text-success">ONLINE (${escapeHtml(p.protocol)})</span>`;
      return `<div class="d-flex justify-content-between align-items-center py-1 border-bottom border-secondary-subtle">
        <span><code>${escapeHtml(p.terminalCode)}</code> → ${escapeHtml(loc ? loc.name : p.locationId)} ${statusBadge}</span>
        <button type="button" class="btn btn-sm btn-outline-danger py-0 px-2" onclick="removePosBinding(${idx})">Unbind</button>
      </div>`;
    })
    .join('');
}

window.removePosBinding = function (idx) {
  locState.posBindings.splice(idx, 1);
  saveLocState(locState);
  renderPosBindings();
  speakAction('Terminal desvinculada');
};

function renderSettlementCapPanel() {
  const panel = document.getElementById('settlement-cap-panel');
  const selectEl = document.getElementById('cap-location-id');
  const inputEl = document.getElementById('cap-amount-input');
  if (!panel || !selectEl) return;

  const locId = selectEl.value;
  const loc = locState.locations.find((l) => String(l.id) === String(locId));
  if (!loc) {
    panel.innerHTML = `<div class="text-secondary">Select a location to monitor daily settlement caps.</div>`;
    return;
  }

  const cap = Number(locState.caps[loc.id] || 5000000);
  const processed = Number(loc.processedToday || 0);
  const pct = Math.min(100, Math.round((processed / Math.max(cap, 1)) * 100));
  if (inputEl && document.activeElement !== inputEl) {
    inputEl.value = cap;
  }

  panel.innerHTML = `
    <div class="d-flex justify-content-between mb-1">
      <span>Processed today: <b>${formatCop(processed)}</b></span>
      <span>Daily cap: <b>${formatCop(cap)}</b> (${pct}%)</span>
    </div>
    <div class="progress progress-sm">
      <div class="progress-bar ${pct >= 90 ? 'bg-danger' : pct >= 70 ? 'bg-warning' : 'bg-success'}" style="width: ${pct}%"></div>
    </div>
  `;
}

function renderAllLocationViews() {
  renderMerchantBanner();
  populateLocationSelects();
  populateQuickNfcLocationSelect();
  populateTerminalLocationSelect();
  renderLocationsTable();
  renderAssignments();
  renderPosBindings();
  renderSettlementCapPanel();
  renderDashboardExtras();
  renderTransactionsTable();
}

function initBusinessLocationsModule() {
  if (!window.__bycapLocBound) {
    window.__bycapLocBound = true;

    document.getElementById('btn-init-demo-merchant')?.addEventListener('click', async () => {
      speakAction('Sincronizando sedes desde la base de datos');
      await syncLocationsFromDb();
    });
    document.getElementById('btn-run-health-check')?.addEventListener('click', runLocationHealthCheck);

    document.getElementById('form-register-location')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      e.stopPropagation();

      const name = document.getElementById('loc-name').value.trim();
      const code = document.getElementById('loc-code').value.trim().toUpperCase();
      const businessType = document.getElementById('loc-type').value;
      const address = document.getElementById('loc-address').value.trim();
      const city = document.getElementById('loc-city').value.trim() || 'Valledupar';
      const department = document.getElementById('loc-department').value.trim() || 'Cesar';
      const phone = document.getElementById('loc-phone')?.value.trim() || null;
      const email = document.getElementById('loc-email')?.value.trim() || null;
      if (!name || !code) return;

      const payload = {
        name,
        code,
        businessType,
        address,
        city,
        department,
        country: 'Colombia',
        phone,
        email
      };

      try {
        const res = await fetch(`${API}/merchants/${DEFAULT_MERCHANT_ID}/locations`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload)
        });

        if (res.ok) {
          e.target.reset();
          document.getElementById('loc-city').value = 'Valledupar';
          document.getElementById('loc-department').value = 'Cesar';
          await syncLocationsFromDb();
          appendAuditLog(`Saved location ${name} (${code}) to DB.`, `Sede ${name} guardada`);
          return;
        }
      } catch (err) {}

      const id = `${code}-${Date.now().toString().slice(-4)}`;
      locState.locations.push({
        id,
        name,
        code,
        type: businessType,
        address,
        city,
        department,
        status: 'ACTIVE',
        processedToday: 0
      });
      locState.caps[id] = 5000000;
      saveLocState(locState);
      renderAllLocationViews();
      speakAction(`Sede ${name} registrada`);
    });

    ['loc-search', 'loc-filter-type', 'loc-filter-status'].forEach((id) => {
      document.getElementById(id)?.addEventListener('input', renderLocationsTable);
      document.getElementById(id)?.addEventListener('change', renderLocationsTable);
    });

    document.getElementById('form-assign-staff')?.addEventListener('submit', (e) => {
      e.preventDefault();
      e.stopPropagation();

      const locationId = document.getElementById('assign-location-id').value;
      const staffName = document.getElementById('assign-staff-name').value.trim();
      const role = document.getElementById('assign-staff-role').value;
      const loc = locState.locations.find((l) => String(l.id) === String(locationId));
      if (!loc) return;
      if (loc.status === 'CLOSED') {
        alert('No se puede asignar personal a una sede en estado CLOSED.');
        return;
      }
      const exists = locState.assignments.some(
        (a) => String(a.locationId) === String(locationId) && a.staffName.toLowerCase() === staffName.toLowerCase()
      );
      if (exists) {
        alert('Ese empleado ya está asignado a esta sede.');
        return;
      }
      locState.assignments.push({ locationId, staffName, role });
      saveLocState(locState);
      document.getElementById('assign-staff-name').value = '';
      renderAssignments();
      speakAction(`${staffName} asignado a ${loc.name}`);
    });

    document.getElementById('form-bind-pos')?.addEventListener('submit', (e) => {
      e.preventDefault();
      e.stopPropagation();

      const locationId = document.getElementById('pos-location-id').value;
      const terminalCode = document.getElementById('pos-terminal-code').value.trim().toUpperCase();
      const protocol = document.getElementById('pos-protocol').value;
      if (!locationId || !terminalCode) return;

      const existingIdx = locState.posBindings.findIndex((p) => p.terminalCode === terminalCode);
      if (existingIdx >= 0) {
        locState.posBindings[existingIdx] = { locationId, terminalCode, protocol };
      } else {
        locState.posBindings.push({ locationId, terminalCode, protocol });
      }
      saveLocState(locState);
      document.getElementById('pos-terminal-code').value = '';
      renderPosBindings();
      speakAction(`Terminal ${terminalCode} vinculada`);
    });

    document.getElementById('cap-location-id')?.addEventListener('change', renderSettlementCapPanel);
    document.getElementById('btn-save-cap')?.addEventListener('click', () => {
      const locId = document.getElementById('cap-location-id').value;
      const val = Number(document.getElementById('cap-amount-input').value || 0);
      if (!locId || val <= 0) return;
      locState.caps[locId] = val;
      saveLocState(locState);
      renderSettlementCapPanel();
      renderDashboardExtras();
      speakAction(`Tope diario actualizado a ${val} pesos`);
    });

    document.getElementById('btn-close-location-batch')?.addEventListener('click', () => {
      const locId = document.getElementById('cap-location-id').value;
      const loc = locState.locations.find((l) => String(l.id) === String(locId));
      if (!loc) return;
      alert(`Corte de caja generado para ${loc.name}: ${formatCop(loc.processedToday || 0)}. Reiniciando acumulado diario a $0.`);
      loc.processedToday = 0;
      saveLocState(locState);
      renderSettlementCapPanel();
      renderDashboardExtras();
      speakAction(`Corte de caja realizado para ${loc.name}`);
    });
  }

  renderAllLocationViews();
  syncLocationsFromDb();
}

document.addEventListener('DOMContentLoaded', () => {
  updateVoiceButtonUi();
  if (appShell && !appShell.classList.contains('d-none')) {
    initBusinessLocationsModule();
  }
});
//all in one