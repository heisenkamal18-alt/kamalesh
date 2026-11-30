/**
 * SyncWave - Dashboard & Conflict Telemetry Analytics Module
 */
const Dashboard = {
  stats: null,
  autoRefreshInterval: null,

  init() {
    this.bindEvents();
    this.loadStats();
    this.loadConflictLogs();
  },

  bindEvents() {
    // Conflict type filter dropdown
    const filterSelect = document.getElementById('conflict-filter-type');
    if (filterSelect) {
      filterSelect.addEventListener('change', (e) => {
        this.filterConflictTable(e.target.value);
      });
    }

    // Refresh button
    const refreshBtn = document.getElementById('btn-refresh-dashboard');
    if (refreshBtn) {
      refreshBtn.addEventListener('click', () => {
        this.loadStats();
        this.loadConflictLogs();
        App.showToast('Updated', 'Telemetry and metrics synchronized.', 'info', 1500);
      });
    }
  },

  async loadStats() {
    const res = await API.getDashboardStats();
    if (res.success && res.data) {
      this.stats = res.data;
      this.renderKPIs(this.stats);
      this.renderConflictChart(this.stats.conflictsByType || {});
      this.renderRecentActivity(this.stats.recentActivity || []);
    }
  },

  async loadConflictLogs() {
    const res = await API.getConflicts(100);
    if (res.success && res.data) {
      this.renderConflictTable(res.data);
    }
  },

  renderKPIs(stats) {
    this.setText('kpi-total-users', stats.totalUsers || 0);
    this.setText('kpi-active-users', stats.activeUsers || 0);
    this.setText('kpi-total-messages', stats.totalMessages || 0);
    this.setText('kpi-total-conflicts', stats.totalConflicts || 0);
    this.setText('kpi-resolved-conflicts', stats.conflictsResolved || 0);

    // Calculate resolution rate
    const total = stats.totalConflicts || 0;
    const resolved = stats.conflictsResolved || 0;
    const rate = total > 0 ? Math.round((resolved / total) * 100) : 100;
    this.setText('kpi-resolution-rate', `${rate}%`);
  },

  renderConflictChart(conflictsByType) {
    const canvas = document.getElementById('conflict-donut-chart');
    if (!canvas) return;

    const ctx = canvas.getContext('2d');
    const width = canvas.width;
    const height = canvas.height;
    ctx.clearRect(0, 0, width, height);

    const colors = {
      'SIMULTANEOUS_EDIT': '#ef4444',
      'DUPLICATE_MESSAGE': '#f59e0b',
      'OUT_OF_ORDER_PACKET': '#3b82f6',
      'DUPLICATE_LOGIN_SESSION': '#8b5cf6',
      'SIMULTANEOUS_DELETE': '#ec4899'
    };

    const labels = {
      'SIMULTANEOUS_EDIT': 'Simultaneous Edit',
      'DUPLICATE_MESSAGE': 'Duplicate Message',
      'OUT_OF_ORDER_PACKET': 'Out-of-Order Packet',
      'DUPLICATE_LOGIN_SESSION': 'Concurrent Session',
      'SIMULTANEOUS_DELETE': 'Simultaneous Delete'
    };

    let total = 0;
    const entries = [];
    for (const [type, count] of Object.entries(conflictsByType)) {
      if (count > 0) {
        total += count;
        entries.push({ type, count, color: colors[type] || '#64748b', label: labels[type] || type });
      }
    }

    const legendContainer = document.getElementById('chart-legend-items');
    if (legendContainer) legendContainer.innerHTML = '';

    if (total === 0) {
      // Draw empty placeholder circle
      ctx.beginPath();
      ctx.arc(width / 2, height / 2, 70, 0, 2 * Math.PI);
      ctx.lineWidth = 20;
      ctx.strokeStyle = '#334155';
      ctx.stroke();

      ctx.fillStyle = '#94a3b8';
      ctx.font = '14px sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('No Conflicts', width / 2, height / 2);
      return;
    }

    let startAngle = -0.5 * Math.PI;
    const centerX = width / 2;
    const centerY = height / 2;
    const radius = 68;

    entries.forEach(entry => {
      const sliceAngle = (entry.count / total) * 2 * Math.PI;
      ctx.beginPath();
      ctx.arc(centerX, centerY, radius, startAngle, startAngle + sliceAngle);
      ctx.lineWidth = 26;
      ctx.strokeStyle = entry.color;
      ctx.stroke();

      startAngle += sliceAngle;

      // Add to legend
      if (legendContainer) {
        const item = document.createElement('div');
        item.className = 'legend-item';
        const pct = Math.round((entry.count / total) * 100);
        item.innerHTML = `
          <span class="legend-dot" style="background:${entry.color};"></span>
          <span style="font-weight:600;">${entry.label}:</span>
          <span style="color:var(--text-muted);">${entry.count} (${pct}%)</span>
        `;
        legendContainer.appendChild(item);
      }
    });

    // Draw center total count
    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 22px sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(`${total}`, centerX, centerY - 8);

    ctx.fillStyle = '#94a3b8';
    ctx.font = '11px sans-serif';
    ctx.fillText('Total', centerX, centerY + 14);
  },

  renderConflictTable(logs) {
    const tbody = document.getElementById('conflict-table-body');
    if (!tbody) return;

    tbody.innerHTML = '';

    if (!logs || logs.length === 0) {
      tbody.innerHTML = `<tr><td colspan="6" style="text-align:center;padding:2rem;color:var(--text-muted);">No conflict events recorded yet.</td></tr>`;
      return;
    }

    logs.forEach(log => {
      const tr = document.createElement('tr');
      tr.dataset.type = log.conflictType;

      const badgeClass = this.getBadgeClass(log.conflictType);
      const resBadgeClass = this.getResolutionBadgeClass(log.resolutionStatus);
      const timeStr = new Date(log.createdAt).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit' });

      tr.innerHTML = `
        <td style="font-family:monospace;font-size:0.8rem;color:#38bdf8;">${log.conflictUuid}</td>
        <td><span class="badge ${badgeClass}">${this.formatType(log.conflictType)}</span></td>
        <td style="font-weight:600;">${log.username || 'User #' + log.userId}</td>
        <td style="font-size:0.82rem;color:var(--text-muted);max-width:280px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;" title="${this.escapeHtml(log.details || '')}">
          ${this.escapeHtml(log.details || 'Conflict detected')}
        </td>
        <td><span class="badge ${resBadgeClass}">${log.resolutionStatus || 'DETECTED'}</span></td>
        <td style="font-size:0.78rem;color:var(--text-dim);white-space:nowrap;">${timeStr}</td>
      `;

      tr.addEventListener('click', () => {
        alert(`Conflict Event Details:\n\nUUID: ${log.conflictUuid}\nType: ${log.conflictType}\nUser: ${log.username || log.userId}\nStatus: ${log.resolutionStatus}\nExpected: ${log.expectedValue || 'N/A'}\nReceived: ${log.receivedValue || 'N/A'}\n\nDetails:\n${log.details || 'None'}`);
      });

      tbody.appendChild(tr);
    });
  },

  filterConflictTable(type) {
    const rows = document.querySelectorAll('#conflict-table-body tr');
    rows.forEach(r => {
      if (!type || type === 'ALL' || r.dataset.type === type) {
        r.style.display = '';
      } else {
        r.style.display = 'none';
      }
    });
  },

  renderRecentActivity(activity) {
    const container = document.getElementById('recent-activity-list');
    if (!container) return;

    container.innerHTML = '';
    if (!activity || activity.length === 0) {
      container.innerHTML = `<p style="color:var(--text-muted);font-size:0.85rem;">No recent messages.</p>`;
      return;
    }

    activity.forEach(msg => {
      const item = document.createElement('div');
      item.style.cssText = 'display:flex;align-items:center;justify-content:space-between;padding:0.6rem 0;border-bottom:1px solid var(--border-color);font-size:0.85rem;';
      const targetName = msg.roomName ? `#${msg.roomName}` : (msg.recipientName ? `@${msg.recipientName}` : 'Global');
      const timeStr = new Date(msg.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

      item.innerHTML = `
        <div style="display:flex;align-items:center;gap:0.6rem;min-width:0;">
          <span style="font-weight:700;color:var(--primary);">${this.escapeHtml(msg.senderName || 'User')}:</span>
          <span style="color:var(--text-muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:260px;">${this.escapeHtml(msg.content)}</span>
        </div>
        <div style="display:flex;align-items:center;gap:0.5rem;flex-shrink:0;">
          <span class="badge badge-primary" style="font-size:0.65rem;">${targetName}</span>
          <span style="font-size:0.72rem;color:var(--text-dim);">${timeStr}</span>
        </div>
      `;
      container.appendChild(item);
    });
  },

  getBadgeClass(type) {
    switch (type) {
      case 'SIMULTANEOUS_EDIT': return 'badge-danger';
      case 'DUPLICATE_MESSAGE': return 'badge-warning';
      case 'OUT_OF_ORDER_PACKET': return 'badge-primary';
      case 'DUPLICATE_LOGIN_SESSION': return 'badge-warning';
      case 'SIMULTANEOUS_DELETE': return 'badge-danger';
      default: return 'badge-primary';
    }
  },

  getResolutionBadgeClass(status) {
    if (!status) return 'badge-warning';
    if (status.startsWith('RESOLVED') || status === 'SUPPRESSED') return 'badge-success';
    if (status === 'REJECTED') return 'badge-danger';
    return 'badge-warning';
  },

  formatType(type) {
    switch (type) {
      case 'SIMULTANEOUS_EDIT': return 'Simultaneous Edit';
      case 'DUPLICATE_MESSAGE': return 'Duplicate Packet';
      case 'OUT_OF_ORDER_PACKET': return 'Out-Of-Order';
      case 'DUPLICATE_LOGIN_SESSION': return 'Session Collision';
      case 'SIMULTANEOUS_DELETE': return 'Simultaneous Delete';
      default: return type;
    }
  },

  setText(id, val) {
    const el = document.getElementById(id);
    if (el) el.textContent = val;
  },

  escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  }
};
