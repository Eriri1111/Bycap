(() => {
  const API_BASE = '/api';

  const TYPE_INFO = {
    STORE: { label: 'Store', icon: 'ti-building-store' },
    RESTAURANT: { label: 'Restaurant', icon: 'ti-tools-kitchen-2' },
    GAS_STATION: { label: 'Gas Station', icon: 'ti-gas-station' },
    OTHER: { label: 'Other', icon: 'ti-building' }
  };

  const STATUS_BADGE = {
    ACTIVE: 'bg-green-lt',
    INACTIVE: 'bg-yellow-lt',
    CLOSED: 'bg-red-lt'
  };

  let merchantId = null;
  let locations = [];
  let editingId = null;

  const $ = (id) => document.getElementById(id);

  const escapeHtml = (value) => String(value ?? '').replace(/[&<>"']/g, (ch) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[ch]));

  const typeInfo = (code) => TYPE_INFO[code] || {
    label: code.charAt(0) + code.slice(1).toLowerCase().replace(/_/g, ' '),
    icon: 'ti-building'
  };

  const audit = (message) => {
    if (typeof appendAuditLog === 'function') appendAuditLog(message);
  };

  async function request(url, options = {}) {
    const res = await fetch(url, { headers: { 'Content-Type': 'application/json' }, ...options });
    const data = await res.json().catch(() => null);
    if (!res.ok) throw new Error((data && data.message) || `Request failed (HTTP ${res.status})`);
    return data;
  }

  async function ensureMerchant() {
    if (!merchantId) {
      const health = await request(`${API_BASE}/health`);
      merchantId = health.defaultMerchantId;
    }
    return merchantId;
  }

  async function loadTypes() {
    const types = await request(`${API_BASE}/locations/types`);
    const options = types
      .map((t) => `<option value="${escapeHtml(t)}">${escapeHtml(typeInfo(t).label)}</option>`)
      .join('');
    $('locType').innerHTML = options;
    $('locTypeFilter').innerHTML = '<option value="">All types</option>' + options;
  }

  async function loadLocations() {
    try {
      const id = await ensureMerchant();
      if (!$('locType').options.length) await loadTypes();
      locations = await request(`${API_BASE}/merchants/${id}/locations`);
      renderKpis();
      renderTable();
    } catch (err) {
      $('locTableBody').innerHTML =
        `<tr><td colspan="5" class="text-danger text-center py-4">${escapeHtml(err.message)}</td></tr>`;
    }
  }

  function renderKpis() {
    const count = (status) => locations.filter((l) => l.status === status).length;
    $('locKpiTotal').textContent = locations.length;
    $('locKpiActive').textContent = count('ACTIVE');
    $('locKpiInactive').textContent = count('INACTIVE');
    $('locKpiClosed').textContent = count('CLOSED');
  }

  function actionsFor(location) {
    if (location.status === 'CLOSED') {
      return '<span class="text-secondary small">Closed permanently</span>';
    }
    const toggle = location.status === 'ACTIVE'
      ? { status: 'INACTIVE', label: 'Deactivate' }
      : { status: 'ACTIVE', label: 'Activate' };
    return `
      <button class="btn btn-sm btn-outline-primary" data-action="edit" data-id="${location.id}">Edit</button>
      <button class="btn btn-sm btn-outline-secondary" data-action="status" data-status="${toggle.status}" data-id="${location.id}">${toggle.label}</button>
      <button class="btn btn-sm btn-outline-danger" data-action="status" data-status="CLOSED" data-id="${location.id}">Close</button>`;
  }

  function renderTable() {
    const query = $('locSearch').value.trim().toLowerCase();
    const type = $('locTypeFilter').value;
    const status = $('locStatusFilter').value;

    const rows = locations.filter((l) =>
      (!type || l.businessType === type) &&
      (!status || l.status === status) &&
      (!query || [l.name, l.code, l.city].some((v) => (v || '').toLowerCase().includes(query))));

    if (!rows.length) {
      $('locTableBody').innerHTML =
        '<tr><td colspan="5" class="text-secondary text-center py-4">No locations found.</td></tr>';
      return;
    }

    $('locTableBody').innerHTML = rows.map((l) => {
      const info = typeInfo(l.businessType);
      return `
        <tr>
          <td>
            <div class="fw-semibold">${escapeHtml(l.name)}</div>
            <div class="small text-secondary">${escapeHtml(l.code)}${l.address ? ' · ' + escapeHtml(l.address) : ''}</div>
          </td>
          <td><i class="ti ${info.icon} me-1"></i>${escapeHtml(info.label)}</td>
          <td class="text-secondary">${escapeHtml(l.city || '—')}</td>
          <td><span class="badge ${STATUS_BADGE[l.status] || 'bg-secondary-lt'}">${escapeHtml(l.status)}</span></td>
          <td class="text-nowrap">${actionsFor(l)}</td>
        </tr>`;
    }).join('');
  }

  function showError(message) {
    $('locFormError').textContent = message;
    $('locFormError').classList.remove('d-none');
  }

  function hideError() {
    $('locFormError').classList.add('d-none');
  }

  function resetForm() {
    editingId = null;
    $('locationForm').reset();
    $('locCode').disabled = false;
    $('locFormTitle').textContent = 'Register Business Location';
    $('locSubmitBtn').textContent = 'Save Location';
    $('locCancelBtn').classList.add('d-none');
    hideError();
  }

  function startEdit(id) {
    const location = locations.find((l) => l.id === id);
    if (!location) return;
    editingId = id;
    $('locName').value = location.name || '';
    $('locCode').value = location.code || '';
    $('locCode').disabled = true;
    $('locType').value = location.businessType;
    $('locAddress').value = location.address || '';
    $('locCity').value = location.city || '';
    $('locDepartment').value = location.department || '';
    $('locPhone').value = location.phone || '';
    $('locEmail').value = location.email || '';
    $('locFormTitle').textContent = `Edit ${location.code}`;
    $('locSubmitBtn').textContent = 'Update Location';
    $('locCancelBtn').classList.remove('d-none');
    hideError();
    $('locName').focus();
  }

  async function changeStatus(id, status) {
    const location = locations.find((l) => l.id === id);
    if (status === 'CLOSED' &&
        !confirm(`Close "${location ? location.name : 'this location'}" permanently? A closed location cannot be reopened or edited.`)) {
      return;
    }
    try {
      await request(`${API_BASE}/locations/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status })
      });
      audit(`Business location ${location ? location.code : id} changed to ${status}.`);
      if (editingId === id) resetForm();
      await loadLocations();
    } catch (err) {
      alert(err.message);
    }
  }

  $('locationForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    hideError();
    const payload = {
      name: $('locName').value.trim(),
      businessType: $('locType').value,
      address: $('locAddress').value.trim(),
      city: $('locCity').value.trim(),
      department: $('locDepartment').value.trim(),
      phone: $('locPhone').value.trim(),
      email: $('locEmail').value.trim()
    };
    try {
      if (editingId) {
        const updated = await request(`${API_BASE}/locations/${editingId}`, {
          method: 'PUT',
          body: JSON.stringify(payload)
        });
        audit(`Business location ${updated.code} updated.`);
      } else {
        payload.code = $('locCode').value.trim();
        const id = await ensureMerchant();
        const created = await request(`${API_BASE}/merchants/${id}/locations`, {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        audit(`Business location ${created.code} (${typeInfo(created.businessType).label}) registered.`);
      }
      resetForm();
      await loadLocations();
    } catch (err) {
      showError(err.message);
    }
  });

  $('locCancelBtn').addEventListener('click', resetForm);

  $('locTableBody').addEventListener('click', (e) => {
    const button = e.target.closest('button[data-action]');
    if (!button) return;
    if (button.dataset.action === 'edit') startEdit(button.dataset.id);
    if (button.dataset.action === 'status') changeStatus(button.dataset.id, button.dataset.status);
  });

  $('locSearch').addEventListener('input', renderTable);
  $('locTypeFilter').addEventListener('change', renderTable);
  $('locStatusFilter').addEventListener('change', renderTable);

  document.querySelector('[data-view="view-locations"]').addEventListener('click', loadLocations);
  $('btnSyncAll').addEventListener('click', loadLocations);
})();
