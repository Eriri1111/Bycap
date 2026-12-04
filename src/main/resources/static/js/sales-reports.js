(() => {
  const API_BASE = '/api';
  const MERCHANT_ID = '11111111-1111-1111-1111-111111111111';
  const SVG_NS = 'http://www.w3.org/2000/svg';
  const CHART_HEIGHT = 240;
  const MARGIN = { top: 22, right: 16, bottom: 28, left: 60 };
  const MAX_BAR_WIDTH = 24;
  const STATUS_STYLE = {
    APPROVED: { badge: 'bg-green-lt', icon: 'ti-circle-check', label: 'Approved' },
    DECLINED: { badge: 'bg-red-lt', icon: 'ti-circle-x', label: 'Declined' },
    PENDING: { badge: 'bg-yellow-lt', icon: 'ti-clock', label: 'Pending' },
    ERROR: { badge: 'bg-orange-lt', icon: 'ti-alert-triangle', label: 'Error' }
  };

  const section = document.getElementById('view-reports');
  if (!section) return;

  const cop = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
  const compact = new Intl.NumberFormat('en-US', { notation: 'compact', maximumFractionDigits: 1 });
  const shortDay = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' });
  const longDay = new Intl.DateTimeFormat('en-US', { weekday: 'short', month: 'short', day: 'numeric', year: 'numeric' });

  let lastReport = null;
  let resizeTimer = null;

  section.innerHTML = `
    <div class="sr-root">
      <div class="card mb-3">
        <div class="card-body d-flex flex-wrap gap-2 align-items-end">
          <div>
            <label class="form-label small mb-1" for="sr-preset">Period</label>
            <select id="sr-preset" class="form-select form-select-sm">
              <option value="7">Last 7 days</option>
              <option value="30" selected>Last 30 days</option>
              <option value="90">Last 90 days</option>
              <option value="month">This month</option>
              <option value="custom">Custom range</option>
            </select>
          </div>
          <div>
            <label class="form-label small mb-1" for="sr-from">From</label>
            <input type="date" id="sr-from" class="form-control form-control-sm">
          </div>
          <div>
            <label class="form-label small mb-1" for="sr-to">To</label>
            <input type="date" id="sr-to" class="form-control form-control-sm">
          </div>
          <button type="button" id="sr-apply" class="btn btn-primary btn-sm">
            <i class="ti ti-refresh me-1"></i>Update
          </button>
          <a id="sr-export" class="btn btn-outline-secondary btn-sm ms-auto" href="#" download>
            <i class="ti ti-file-spreadsheet me-1"></i>Export CSV
          </a>
        </div>
      </div>

      <div id="sr-error" class="alert alert-danger d-none" role="alert"></div>

      <div class="row row-deck row-cards mb-3" id="sr-kpis"></div>

      <div class="row row-cards mb-3">
        <div class="col-lg-8">
          <div class="card">
            <div class="card-header">
              <div>
                <h3 class="card-title">Approved sales per day</h3>
                <div class="card-subtitle" id="sr-range-label"></div>
              </div>
            </div>
            <div class="card-body">
              <div class="sr-chart" id="sr-daily-chart"></div>
              <details class="mt-2">
                <summary class="small text-secondary">View as table</summary>
                <div class="table-responsive sr-scroll mt-2">
                  <table class="table table-sm card-table">
                    <thead><tr><th>Day</th><th class="sr-num">Sales</th><th class="sr-num">Amount (COP)</th></tr></thead>
                    <tbody id="sr-daily-table"></tbody>
                  </table>
                </div>
              </details>
            </div>
          </div>
        </div>
        <div class="col-lg-4">
          <div class="card">
            <div class="card-header"><h3 class="card-title">Sales by payment method</h3></div>
            <div class="card-body">
              <div class="sr-methods" id="sr-methods"></div>
              <details class="mt-2">
                <summary class="small text-secondary">View as table</summary>
                <div class="table-responsive mt-2">
                  <table class="table table-sm card-table">
                    <thead><tr><th>Method</th><th class="sr-num">Sales</th><th class="sr-num">Amount</th><th class="sr-num">Share</th></tr></thead>
                    <tbody id="sr-methods-table"></tbody>
                  </table>
                </div>
              </details>
            </div>
          </div>
        </div>
      </div>

      <div class="row row-cards">
        <div class="col-lg-5">
          <div class="card">
            <div class="card-header"><h3 class="card-title">Transactions by status</h3></div>
            <div class="table-responsive">
              <table class="table table-vcenter card-table">
                <thead><tr><th>Status</th><th class="sr-num">Transactions</th><th class="sr-num">Amount (COP)</th></tr></thead>
                <tbody id="sr-status"></tbody>
              </table>
            </div>
          </div>
        </div>
        <div class="col-lg-7">
          <div class="card">
            <div class="card-header"><h3 class="card-title">Top customers</h3></div>
            <div class="table-responsive">
              <table class="table table-vcenter card-table">
                <thead><tr><th>#</th><th>Customer</th><th class="sr-num">Purchases</th><th class="sr-num">Total (COP)</th></tr></thead>
                <tbody id="sr-customers"></tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </div>`;

  const presetSelect = document.getElementById('sr-preset');
  const fromInput = document.getElementById('sr-from');
  const toInput = document.getElementById('sr-to');
  const applyButton = document.getElementById('sr-apply');
  const exportLink = document.getElementById('sr-export');
  const errorBox = document.getElementById('sr-error');

  function esc(value = '') {
    return String(value)
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;');
  }

  const money = (cents) => cop.format((cents || 0) / 100);
  const shortMoney = (cents) => '$' + compact.format((cents || 0) / 100);
  const plural = (count, word) => `${count} ${word}${count === 1 ? '' : 's'}`;
  const pad = (n) => String(n).padStart(2, '0');
  const isoDay = (date) => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;

  function parseDay(value) {
    const [year, month, day] = value.split('-').map(Number);
    return new Date(year, month - 1, day);
  }

  function applyPreset(value) {
    if (value === 'custom') return;
    const today = new Date();
    const from = value === 'month'
      ? new Date(today.getFullYear(), today.getMonth(), 1)
      : new Date(today.getFullYear(), today.getMonth(), today.getDate() - (Number(value) - 1));
    fromInput.value = isoDay(from);
    toInput.value = isoDay(today);
  }

  function rangeQuery() {
    const params = new URLSearchParams();
    if (fromInput.value) params.set('from', fromInput.value);
    if (toInput.value) params.set('to', toInput.value);
    return params.toString();
  }

  function svgEl(name, attrs = {}) {
    const node = document.createElementNS(SVG_NS, name);
    Object.entries(attrs).forEach(([key, value]) => node.setAttribute(key, value));
    return node;
  }

  function svgText(x, y, content, attrs = {}) {
    const node = svgEl('text', { x, y, ...attrs });
    node.textContent = content;
    return node;
  }

  function barPath(x, y, width, height) {
    const r = Math.min(4, width / 2, height);
    return `M${x},${y + height} V${y + r} A${r},${r} 0 0 1 ${x + r},${y} `
      + `H${x + width - r} A${r},${r} 0 0 1 ${x + width},${y + r} V${y + height} Z`;
  }

  function niceScale(maxCents) {
    if (maxCents <= 0) return { max: 10_000_000, step: 2_500_000 };
    const rough = maxCents / 4;
    const power = 10 ** Math.floor(Math.log10(rough));
    const step = [1, 2, 2.5, 5, 10].map(m => m * power).find(s => s >= rough);
    return { max: Math.ceil(maxCents / step) * step, step };
  }

  function makeTooltip(container) {
    const tip = document.createElement('div');
    tip.className = 'sr-tooltip';
    tip.setAttribute('role', 'tooltip');
    container.append(tip);
    return {
      show(html, x, y) {
        const width = container.clientWidth;
        tip.innerHTML = html;
        tip.style.left = `${Math.min(Math.max(x, 90), Math.max(width - 90, 90))}px`;
        tip.style.top = `${y}px`;
        tip.classList.add('show');
      },
      hide() {
        tip.classList.remove('show');
      }
    };
  }

  function renderKpis(summary) {
    const tiles = [
      { label: 'Approved revenue', value: money(summary.approvedAmountInCents), note: 'Only approved payments' },
      { label: 'Approved sales', value: summary.approvedTransactions, note: `of ${plural(summary.totalTransactions, 'transaction')}` },
      { label: 'Approval rate', value: `${summary.approvalRate.toFixed(1)}%`, note: 'Approved / all transactions' },
      { label: 'Avg. ticket', value: money(summary.averageTicketInCents), note: 'Per approved sale' },
      { label: 'Unique customers', value: summary.uniqueCustomers, note: 'With an approved purchase' }
    ];
    document.getElementById('sr-kpis').innerHTML = tiles.map(tile => `
      <div class="col-sm-6 col-xl">
        <div class="card">
          <div class="card-body">
            <div class="subheader">${esc(tile.label)}</div>
            <div class="h1 mt-2 mb-1">${esc(tile.value)}</div>
            <div class="sr-kpi-note">${esc(tile.note)}</div>
          </div>
        </div>
      </div>`).join('');
  }

  function renderDailyChart(daily) {
    const box = document.getElementById('sr-daily-chart');
    box.replaceChildren();

    const maxValue = Math.max(0, ...daily.map(d => d.amountInCents));
    if (maxValue === 0) {
      box.innerHTML = '<div class="sr-empty">No approved sales in this period.</div>';
      return;
    }

    const width = Math.max(box.clientWidth, 320);
    const plotWidth = width - MARGIN.left - MARGIN.right;
    const plotHeight = CHART_HEIGHT - MARGIN.top - MARGIN.bottom;
    const { max, step } = niceScale(maxValue);
    const yOf = (value) => MARGIN.top + plotHeight - (value / max) * plotHeight;
    const band = plotWidth / daily.length;
    const barWidth = Math.max(2, Math.min(MAX_BAR_WIDTH, band * 0.68));
    const labelEvery = Math.max(1, Math.ceil(56 / band));
    const peakIndex = daily.findIndex(d => d.amountInCents === maxValue);
    const peak = daily[peakIndex];

    const svg = svgEl('svg', {
      viewBox: `0 0 ${width} ${CHART_HEIGHT}`,
      height: CHART_HEIGHT,
      role: 'img',
      'aria-label': `Approved sales per day. Best day: ${longDay.format(parseDay(peak.date))}, ${money(peak.amountInCents)}.`
    });

    for (let value = 0; value <= max; value += step) {
      const y = yOf(value);
      svg.append(svgEl('line', {
        x1: MARGIN.left, x2: width - MARGIN.right, y1: y, y2: y,
        class: value === 0 ? 'sr-axis' : 'sr-grid'
      }));
      svg.append(svgText(MARGIN.left - 8, y + 4, shortMoney(value), { 'text-anchor': 'end' }));
    }

    const tooltip = makeTooltip(box);

    daily.forEach((day, index) => {
      const center = MARGIN.left + band * index + band / 2;
      const top = yOf(day.amountInCents);

      if (day.amountInCents > 0) {
        svg.append(svgEl('path', {
          d: barPath(center - barWidth / 2, top, barWidth, yOf(0) - top),
          class: 'sr-bar'
        }));
      }
      if (index === peakIndex) {
        svg.append(svgText(center, top - 7, shortMoney(day.amountInCents), { 'text-anchor': 'middle', class: 'sr-peak' }));
      }
      if ((daily.length - 1 - index) % labelEvery === 0) {
        svg.append(svgText(center, CHART_HEIGHT - 8, shortDay.format(parseDay(day.date)), { 'text-anchor': 'middle' }));
      }

      const hit = svgEl('rect', {
        x: MARGIN.left + band * index, y: MARGIN.top,
        width: band, height: plotHeight, class: 'sr-band'
      });
      hit.addEventListener('mouseenter', () => tooltip.show(
        `<strong>${esc(longDay.format(parseDay(day.date)))}</strong><br>`
          + `${esc(money(day.amountInCents))} <span class="sr-tip-muted">· ${esc(plural(day.transactions, 'sale'))}</span>`,
        center, Math.min(top, yOf(0) - 4)));
      hit.addEventListener('mouseleave', () => tooltip.hide());
      svg.append(hit);
    });

    box.prepend(svg);
  }

  function renderDailyTable(daily) {
    document.getElementById('sr-daily-table').innerHTML = [...daily].reverse().map(day => `
      <tr>
        <td>${esc(longDay.format(parseDay(day.date)))}</td>
        <td class="sr-num">${day.transactions}</td>
        <td class="sr-num">${esc(money(day.amountInCents))}</td>
      </tr>`).join('');
  }

  function renderMethods(methods) {
    const box = document.getElementById('sr-methods');
    const table = document.getElementById('sr-methods-table');
    if (!methods.length) {
      box.innerHTML = '<p class="text-secondary mb-0">No approved sales in this period.</p>';
      table.innerHTML = '';
      return;
    }

    const max = Math.max(...methods.map(m => m.amountInCents));
    box.innerHTML = methods.map((m, index) => `
      <div class="sr-hbar-row" tabindex="0" data-index="${index}"
           aria-label="${esc(`${m.paymentMethod}: ${money(m.amountInCents)}, ${plural(m.transactions, 'sale')}, ${m.share}% of revenue`)}">
        <div class="sr-hbar-label">${esc(m.paymentMethod)}</div>
        <div class="sr-hbar-track">
          <div class="sr-hbar" style="width: calc((100% - 64px) * ${(m.amountInCents / max).toFixed(4)})"></div>
          <span class="sr-hbar-value">${esc(shortMoney(m.amountInCents))}</span>
        </div>
      </div>`).join('');

    const tooltip = makeTooltip(box);
    box.querySelectorAll('.sr-hbar-row').forEach(row => {
      const m = methods[Number(row.dataset.index)];
      const show = () => tooltip.show(
        `<strong>${esc(m.paymentMethod)}</strong><br>${esc(money(m.amountInCents))} `
          + `<span class="sr-tip-muted">· ${esc(plural(m.transactions, 'sale'))} · ${m.share}% of revenue</span>`,
        box.clientWidth / 2, row.offsetTop);
      row.addEventListener('mouseenter', show);
      row.addEventListener('focus', show);
      row.addEventListener('mouseleave', () => tooltip.hide());
      row.addEventListener('blur', () => tooltip.hide());
    });

    table.innerHTML = methods.map(m => `
      <tr>
        <td>${esc(m.paymentMethod)}</td>
        <td class="sr-num">${m.transactions}</td>
        <td class="sr-num">${esc(money(m.amountInCents))}</td>
        <td class="sr-num">${m.share}%</td>
      </tr>`).join('');
  }

  function renderStatus(byStatus) {
    document.getElementById('sr-status').innerHTML = byStatus.map(row => {
      const style = STATUS_STYLE[row.status] || { badge: 'bg-secondary-lt', icon: 'ti-point', label: row.status };
      return `
        <tr>
          <td><span class="badge ${style.badge}"><i class="ti ${style.icon} me-1"></i>${esc(style.label)}</span></td>
          <td class="sr-num">${row.transactions}</td>
          <td class="sr-num">${esc(money(row.amountInCents))}</td>
        </tr>`;
    }).join('');
  }

  function renderCustomers(customers) {
    const body = document.getElementById('sr-customers');
    if (!customers.length) {
      body.innerHTML = '<tr><td colspan="4" class="text-secondary">No approved purchases in this period.</td></tr>';
      return;
    }
    body.innerHTML = customers.map((c, index) => `
      <tr>
        <td class="text-secondary">${index + 1}</td>
        <td>
          <div>${esc(c.customerName || 'Customer')}</div>
          <div class="text-secondary small">${esc(c.customerEmail || '')}</div>
        </td>
        <td class="sr-num">${c.transactions}</td>
        <td class="sr-num">${esc(money(c.amountInCents))}</td>
      </tr>`).join('');
  }

  function renderReport(report) {
    document.getElementById('sr-range-label').textContent =
      `${longDay.format(parseDay(report.from))} – ${longDay.format(parseDay(report.to))}`;
    renderKpis(report.summary);
    renderDailyChart(report.daily);
    renderDailyTable(report.daily);
    renderMethods(report.byPaymentMethod);
    renderStatus(report.byStatus);
    renderCustomers(report.topCustomers);
  }

  function showError(message) {
    errorBox.textContent = message;
    errorBox.classList.toggle('d-none', !message);
  }

  async function loadReport() {
    const query = rangeQuery();
    exportLink.href = `${API_BASE}/merchants/${MERCHANT_ID}/reports/sales/export?${query}`;
    applyButton.disabled = true;
    try {
      const res = await fetch(`${API_BASE}/merchants/${MERCHANT_ID}/reports/sales?${query}`);
      const body = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(body.message || `The report could not be loaded (HTTP ${res.status}).`);
      showError('');
      lastReport = body;
      fromInput.value = body.from;
      toInput.value = body.to;
      renderReport(body);
    } catch (err) {
      showError(err.message || 'The report could not be loaded.');
    } finally {
      applyButton.disabled = false;
    }
  }

  presetSelect.addEventListener('change', () => {
    applyPreset(presetSelect.value);
    if (presetSelect.value !== 'custom') loadReport();
  });
  [fromInput, toInput].forEach(input => input.addEventListener('change', () => {
    presetSelect.value = 'custom';
  }));
  applyButton.addEventListener('click', loadReport);

  let wasActive = section.classList.contains('active');
  new MutationObserver(() => {
    const isActive = section.classList.contains('active');
    if (isActive && !wasActive) loadReport();
    wasActive = isActive;
  }).observe(section, { attributes: true, attributeFilter: ['class'] });

  window.addEventListener('resize', () => {
    clearTimeout(resizeTimer);
    resizeTimer = setTimeout(() => {
      if (lastReport && section.classList.contains('active')) renderDailyChart(lastReport.daily);
    }, 150);
  });

  applyPreset(presetSelect.value);
  if (wasActive) loadReport();
})();
