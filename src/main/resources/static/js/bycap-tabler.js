const API = '/api';

const REGISTERED_CREDENTIALS = {
  username: 'AlfonsoAraujo15',
  password: 'Araujo15'
};

let cachedTransactions = [];

if (window.location.search) {
  window.history.replaceState({}, document.title, window.location.pathname);
}

const fmtCop = (cents) =>
  new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 })
    .format((cents || 0) / 100);

function appendAuditLog(message) {
  const list = document.getElementById('auditLogList');
  if (!list) return;
  const item = document.createElement('li');
  item.className = 'list-group-item small';
  item.textContent = `[${new Date().toLocaleTimeString()}] ${message}`;
  list.prepend(item);
}

// ==================== VIEW SWITCHER ====================
function activateView(viewId) {
  const link = document.querySelector(`#sidebarNavList .nav-link[data-view="${viewId}"]`);
  const targetSection = document.getElementById(viewId);
  if (!link || !targetSection) return;

  document.querySelectorAll('#sidebarNavList .nav-link').forEach(l => l.classList.remove('active'));
  link.classList.add('active');

  document.querySelectorAll('.view-section').forEach(sec => sec.classList.remove('active'));
  targetSection.classList.add('active');
  document.getElementById('currentViewTitle').textContent = link.textContent.trim();
  sessionStorage.setItem('bycap_active_view', viewId);

  if (viewId === 'view-locations') {
    initBusinessLocationsModule();
  }
}

// ==================== LOGIN ====================
const loginScreen = document.getElementById('loginScreen');
const appShell = document.getElementById('appShell');

function openDashboard(username) {
  sessionStorage.setItem('bycap_auth_user', username);
  document.getElementById('activeUserLabel').textContent = username;
  loginScreen.classList.add('d-none');
  appShell.classList.remove('d-none');
  appendAuditLog(`User "${username}" signed in.`);
  loadAllData();
  initBusinessLocationsModule();

  const lastView = sessionStorage.getItem('bycap_active_view');
  if (lastView && document.getElementById(lastView)) {
    activateView(lastView);
  }
}

const savedUser = sessionStorage.getItem('bycap_auth_user');
if (savedUser === REGISTERED_CREDENTIALS.username) {
  openDashboard(savedUser);
}

document.getElementById('loginForm').addEventListener('submit', (e) => {
  e.preventDefault();
  const user = document.getElementById('loginUser').value.trim();
  const pass = document.getElementById('loginPass').value.trim();
  const errBox = document.getElementById('loginError');

  if (user === REGISTERED_CREDENTIALS.username && pass === REGISTERED_CREDENTIALS.password) {
    errBox.classList.add('d-none');
    openDashboard(user);
  } else {
    errBox.classList.remove('d-none');
  }
});

document.getElementById('btnLogout').addEventListener('click', () => {
  sessionStorage.removeItem('bycap_auth_user');
  sessionStorage.removeItem('bycap_active_view');
  appShell.classList.add('d-none');
  loginScreen.classList.remove('d-none');
  document.getElementById('loginUser').value = '';
  document.getElementById('loginPass').value = '';
});

// ==================== COLLAPSIBLE SIDEBAR & NAVIGATION ====================
function toggleSidebar() {
  document.body.classList.toggle('sidebar-collapsed');
  const collapsed = document.body.classList.contains('sidebar-collapsed');
  const icon = document.getElementById('floatingTabIcon');
  icon.className = collapsed
    ? 'ti ti-layout-sidebar-left-expand fs-2'
    : 'ti ti-layout-sidebar-left-collapse fs-2';
}

document.getElementById('topSidebarToggle').addEventListener('click', toggleSidebar);
document.getElementById('floatingSidebarTab').addEventListener('click', toggleSidebar);

document.querySelectorAll('#sidebarNavList .nav-link').forEach(link => {
  link.addEventListener('click', (e) => {
    e.preventDefault();
    activateView(link.getAttribute('data-view'));
  });
});

// ==================== DATA LOADING ====================
async function loadAllData() {
  try {
    const [health, metrics, txs, emps] = await Promise.all([
      fetch(`${API}/health`).then(r => r.json()),
      fetch(`${API}/dashboard/metrics`).then(r => r.json()),
      fetch(`${API}/transactions`).then(r => r.json()),
      fetch(`${API}/employees`).then(r => r.json())
    ]);

    cachedTransactions = txs;

    document.getElementById('dbStatusBadge').textContent = `● ${health.databaseEngine} Connected`;
    document.getElementById('kpiVolume').textContent = fmtCop(metrics.totalApprovedAmountCents);
    document.getElementById('kpiTotalTx').textContent = metrics.totalTransactionsCount;
    document.getElementById('kpiApprovalRate').textContent = `${metrics.approvalRate}%`;
    document.getElementById('kpiTeam').textContent = emps.length;

    const byMethod = metrics.volumeByMethodCents || {};
    const totalApproved = metrics.totalApprovedAmountCents || 1;
    document.getElementById('channelBreakdownBox').innerHTML = Object.entries(byMethod).map(([method, cents]) => {
      const pct = Math.round((cents / totalApproved) * 100);
      return `
        <div class="mb-3">
          <div class="d-flex justify-content-between mb-1">
            <strong>${method}</strong>
            <span>${fmtCop(cents)} (${pct}%)</span>
          </div>
          <div class="progress progress-sm">
            <div class="progress-bar bg-primary" style="width: ${pct}%"></div>
          </div>
        </div>
      `;
    }).join('');

    renderTransactionsTable();
    renderEmployeesTable(emps);
    appendAuditLog(`Synced ${txs.length} transactions and ${emps.length} staff records.`);
  } catch (err) {
    console.error('Failed to load dashboard data:', err);
  }
}

function renderTransactionsTable() {
  const q = document.getElementById('ledgerSearch').value.toLowerCase();
  const statusFilter = document.getElementById('ledgerStatusFilter').value;

  const filtered = cachedTransactions.filter(tx => {
    const matchesQ = (tx.reference || '').toLowerCase().includes(q) ||
                     (tx.customerName || '').toLowerCase().includes(q) ||
                     (tx.customerEmail || '').toLowerCase().includes(q);
    const matchesStatus = statusFilter === 'ALL' || tx.status === statusFilter;
    return matchesQ && matchesStatus;
  });

  document.getElementById('tablerTxBody').innerHTML = filtered.map(tx => `
    <tr>
      <td><code>${tx.reference}</code></td>
      <td>
        <div>${tx.customerName || 'Customer'}</div>
        <div class="text-secondary small">${tx.customerEmail || ''}</div>
      </td>
      <td><span class="badge bg-azure-lt">${tx.paymentMethod}</span></td>
      <td><strong>${fmtCop(tx.amountInCents)}</strong></td>
      <td><span class="badge ${tx.status === 'APPROVED' ? 'bg-green-lt' : 'bg-red-lt'}">${tx.status}</span></td>
      <td class="text-secondary small"><code>${tx.gatewayTransactionId || '-'}</code></td>
    </tr>
  `).join('');
}

document.getElementById('ledgerSearch').addEventListener('input', renderTransactionsTable);
document.getElementById('ledgerStatusFilter').addEventListener('change', renderTransactionsTable);

// ==================== PAYMENTS ====================
async function submitPayment({ customerName, customerEmail, amountCop, paymentMethodCode, token }) {
  const res = await fetch(`${API}/transactions`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      customerName,
      customerEmail,
      amountInCents: amountCop * 100,
      paymentMethodCode,
      token
    })
  });
  const data = await res.json();
  await loadAllData();
  appendAuditLog(`Transaction ${data.reference || ''} (${paymentMethodCode}) -> ${data.status}`);
  return { ok: res.ok, data };
}

document.getElementById('tablerPayForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const result = await submitPayment({
    customerName: document.getElementById('payName').value,
    customerEmail: document.getElementById('payEmail').value,
    amountCop: Number(document.getElementById('payAmount').value),
    paymentMethodCode: document.getElementById('payMethod').value,
    token: document.getElementById('payToken').value
  });

  const box = document.getElementById('terminalReceiptBox');
  if (result.ok) {
    box.innerHTML = `
      <div class="alert ${result.data.status === 'APPROVED' ? 'alert-success' : 'alert-danger'} mb-0">
        <strong>Status: ${result.data.status}</strong><br>
        Reference: <code>${result.data.reference}</code><br>
        Amount: ${fmtCop(result.data.amountInCents)}<br>
        Message: ${result.data.gatewayMessage}
      </div>`;
  } else {
    box.innerHTML = `<div class="alert alert-danger mb-0">${result.data.message || 'Payment failed'}</div>`;
  }
});

document.querySelectorAll('.quick-nfc-btn').forEach(btn => {
  btn.addEventListener('click', async () => {
    const amountCop = Number(btn.getAttribute('data-amount'));
    const result = await submitPayment({
      customerName: 'NFC Tap Customer',
      customerEmail: 'nfc@bycap.io',
      amountCop,
      paymentMethodCode: 'NFC',
      token: 'tok_nfc_tap'
    });
    const alertDiv = document.getElementById('quickNfcAlert');
    if (result.ok) {
      alertDiv.innerHTML = `<div class="alert alert-success small mb-0">Approved NFC: <code>${result.data.reference}</code> (${fmtCop(result.data.amountInCents)})</div>`;
    }
  });
});

// ==================== TEAM & WEBHOOK ====================
function renderEmployeesTable(emps) {
  document.getElementById('teamTableBody').innerHTML = emps.map(emp => `
    <tr>
      <td>${emp.fullName}</td>
      <td class="text-secondary">${emp.email}</td>
      <td><span class="badge bg-purple-lt">${emp.role}</span></td>
      <td><span class="badge bg-green-lt">${emp.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
    </tr>
  `).join('');
}

document.getElementById('employeeForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const res = await fetch(`${API}/employees`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      fullName: document.getElementById('empName').value,
      email: document.getElementById('empEmail').value,
      role: document.getElementById('empRole').value
    })
  });
  if (res.ok) {
    document.getElementById('empName').value = '';
    document.getElementById('empEmail').value = '';
    await loadAllData();
    appendAuditLog('New merchant employee saved.');
  }
});

document.getElementById('btnSendWebhook').addEventListener('click', async () => {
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
  document.getElementById('webhookOutput').textContent = JSON.stringify(data, null, 2);
  await loadAllData();
  appendAuditLog(`Dispatched webhook for ${reference || 'N/A'}.`);
});

document.getElementById('btnSyncAll').addEventListener('click', loadAllData);

// ==================== BYCAP BUSINESS LOCATIONS (4 MODULES + 6 TYPES) ====================
const DEFAULT_MERCHANT_ID = '11111111-1111-1111-1111-111111111111';
const LOC_STORAGE_KEY = 'bycap_loc_state_v1';

const BUSINESS_TYPE_LABELS = {
  STORE: 'Store',
  RESTAURANT: 'Restaurant',
  SERVICE: 'Service',
  SUPERMARKET: 'Supermarket / Retail',
  PHARMACY: 'Pharmacy & Health',
  OTHER: 'Other'
};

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
  localStorage.setItem(LOC_STORAGE_KEY, JSON.stringify(state));
}

let locState = loadLocState();

function escapeHtml(str = '') {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function formatCop(amount = 0) {
  return new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0
  }).format(Number(amount || 0));
}

function renderMerchantBanner() {
  const titleEl = document.getElementById('merchant-status-title');
  const descEl = document.getElementById('merchant-status-desc');
  const bannerEl = document.getElementById('merchant-bootstrap-banner');
  if (!titleEl || !descEl || !bannerEl) return;

  if (locState.merchantInitialized) {
    bannerEl.classList.remove('border-warning');
    bannerEl.classList.add('border-success');
    titleEl.className = 'fw-bold text-success';
    titleEl.textContent = `Merchant Active: ${locState.merchantName}`;
    descEl.innerHTML = `Merchant ID <code>${DEFAULT_MERCHANT_ID}</code> ready for location &amp; POS operations.`;
  } else {
    bannerEl.classList.remove('border-success');
    bannerEl.classList.add('border-warning');
    titleEl.className = 'fw-bold text-yellow';
    titleEl.textContent = 'Merchant Missing in Local Environment';
    descEl.innerHTML = `Merchant <code>${DEFAULT_MERCHANT_ID}</code> is not initialized yet. Click <b>Initialize Demo Merchant</b> to unlock locations.`;
  }
}

async function initDemoMerchant() {
  try {
    await fetch('/api/merchants/seed', { method: 'POST' }).catch(() => null);
  } catch (e) {}

  locState.merchantInitialized = true;
  if (locState.locations.length === 0) {
    locState.locations.push({
      id: 'LOC-VDP-01',
      name: 'Sede Principal Valledupar',
      code: 'VDP-001',
      type: 'STORE',
      address: 'Carrera 9 #15-40',
      city: 'Valledupar',
      department: 'Cesar',
      status: 'ACTIVE',
      processedToday: 1450000
    });
    locState.caps['LOC-VDP-01'] = 5000000;
  }
  saveLocState(locState);
  renderAllLocationViews();
  appendAuditLog(`Initialized merchant ${DEFAULT_MERCHANT_ID} and default location.`);
}

function runLocationHealthCheck() {
  const box = document.getElementById('location-health-checklist');
  if (!box) return;
  box.classList.remove('d-none');

  if (!locState.merchantInitialized) {
    box.innerHTML = `<span class="text-danger">✖ Missing Merchant (${DEFAULT_MERCHANT_ID}). Initialize merchant first.</span>`;
    return;
  }

  if (locState.locations.length === 0) {
    box.innerHTML = `<span class="text-warning">⚠ Merchant is active, but there are no business locations registered yet.</span>`;
    return;
  }

  const items = locState.locations.map((loc) => {
    const staffCount = locState.assignments.filter((a) => a.locationId === loc.id).length;
    const posCount = locState.posBindings.filter((p) => p.locationId === loc.id).length;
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

function populateLocationSelects() {
  const selects = ['assign-location-id', 'pos-location-id', 'cap-location-id'];
  const activeOrAll = locState.locations;
  selects.forEach((id) => {
    const el = document.getElementById(id);
    if (!el) return;
    const prev = el.value;
    if (activeOrAll.length === 0) {
      el.innerHTML = `<option value="">No locations available</option>`;
      return;
    }
    el.innerHTML = activeOrAll
      .map((l) => `<option value="${escapeHtml(l.id)}">${escapeHtml(l.name)} (${escapeHtml(l.status)})</option>`)
      .join('');
    if (prev && activeOrAll.some((l) => l.id === prev)) {
      el.value = prev;
    }
  });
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

  if (!locState.merchantInitialized && locState.locations.length === 0) {
    tbody.innerHTML = `<tr><td colspan="5" class="text-center text-danger py-3">No existe un comercio con el id ${DEFAULT_MERCHANT_ID}.</td></tr>`;
    return;
  }

  const filtered = locState.locations.filter((l) => {
    const matchText =
      !q ||
      l.name.toLowerCase().includes(q) ||
      l.code.toLowerCase().includes(q) ||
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
          : `<button type="button" class="btn btn-sm btn-outline-warning me-1" onclick="cycleLocationStatus('${l.id}')">Toggle Status</button>
             <button type="button" class="btn btn-sm btn-outline-danger" onclick="closeLocation('${l.id}')">Close</button>`;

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

window.cycleLocationStatus = function (id) {
  const loc = locState.locations.find((x) => x.id === id);
  if (!loc || loc.status === 'CLOSED') return;
  loc.status = loc.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
  saveLocState(locState);
  renderAllLocationViews();
};

window.closeLocation = function (id) {
  const loc = locState.locations.find((x) => x.id === id);
  if (!loc) return;
  loc.status = 'CLOSED';
  saveLocState(locState);
  renderAllLocationViews();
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
      const loc = locState.locations.find((l) => l.id === a.locationId);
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
      const loc = locState.locations.find((l) => l.id === p.locationId);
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
};

function renderSettlementCapPanel() {
  const panel = document.getElementById('settlement-cap-panel');
  const selectEl = document.getElementById('cap-location-id');
  const inputEl = document.getElementById('cap-amount-input');
  if (!panel || !selectEl) return;

  const locId = selectEl.value;
  const loc = locState.locations.find((l) => l.id === locId);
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
  renderLocationsTable();
  renderAssignments();
  renderPosBindings();
  renderSettlementCapPanel();
}

function initBusinessLocationsModule() {
  if (window.__bycapLocBound) {
    renderAllLocationViews();
    return;
  }
  window.__bycapLocBound = true;

  document.getElementById('btn-init-demo-merchant')?.addEventListener('click', initDemoMerchant);
  document.getElementById('btn-run-health-check')?.addEventListener('click', runLocationHealthCheck);

  document.getElementById('form-register-location')?.addEventListener('submit', (e) => {
    e.preventDefault();
    e.stopPropagation();

    if (!locState.merchantInitialized) {
      locState.merchantInitialized = true;
    }
    const name = document.getElementById('loc-name').value.trim();
    const code = document.getElementById('loc-code').value.trim().toUpperCase();
    const type = document.getElementById('loc-type').value;
    const address = document.getElementById('loc-address').value.trim();
    const city = document.getElementById('loc-city').value.trim();
    const department = document.getElementById('loc-department').value.trim();
    if (!name || !code) return;

    const id = `${code}-${Date.now().toString().slice(-4)}`;
    locState.locations.push({
      id,
      name,
      code,
      type,
      address,
      city,
      department,
      status: 'ACTIVE',
      processedToday: 0
    });
    locState.caps[id] = 5000000;
    saveLocState(locState);
    e.target.reset();
    document.getElementById('loc-city').value = 'Valledupar';
    document.getElementById('loc-department').value = 'Cesar';
    renderAllLocationViews();
    appendAuditLog(`Registered location ${name} (${code}).`);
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
    const loc = locState.locations.find((l) => l.id === locationId);
    if (!loc) return;
    if (loc.status === 'CLOSED') {
      alert('No se puede asignar personal a una sede en estado CLOSED.');
      return;
    }
    const exists = locState.assignments.some(
      (a) => a.locationId === locationId && a.staffName.toLowerCase() === staffName.toLowerCase()
    );
    if (exists) {
      alert('Ese empleado ya está asignado a esta sede.');
      return;
    }
    locState.assignments.push({ locationId, staffName, role });
    saveLocState(locState);
    document.getElementById('assign-staff-name').value = '';
    renderAssignments();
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
  });

  document.getElementById('cap-location-id')?.addEventListener('change', renderSettlementCapPanel);
  document.getElementById('btn-save-cap')?.addEventListener('click', () => {
    const locId = document.getElementById('cap-location-id').value;
    const val = Number(document.getElementById('cap-amount-input').value || 0);
    if (!locId || val <= 0) return;
    locState.caps[locId] = val;
    saveLocState(locState);
    renderSettlementCapPanel();
  });

  document.getElementById('btn-close-location-batch')?.addEventListener('click', () => {
    const locId = document.getElementById('cap-location-id').value;
    const loc = locState.locations.find((l) => l.id === locId);
    if (!loc) return;
    alert(`Corte de caja generado para ${loc.name}: ${formatCop(loc.processedToday || 0)}. Reiniciando acumulado diario a $0.`);
    loc.processedToday = 0;
    saveLocState(locState);
    renderSettlementCapPanel();
  });

  renderAllLocationViews();
}

document.addEventListener('DOMContentLoaded', initBusinessLocationsModule);