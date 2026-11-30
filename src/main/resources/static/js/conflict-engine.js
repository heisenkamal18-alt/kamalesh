/**
 * SyncWave - Client-Side Conflict Detection & Resolution Engine
 */
const ConflictEngine = {
  sequenceCounters: new Map(), // key -> clientSeq counter
  activeConflictModal: null,

  getClientSequence(targetKey) {
    if (!this.sequenceCounters.has(targetKey)) {
      this.sequenceCounters.set(targetKey, 1);
    }
    const current = this.sequenceCounters.get(targetKey);
    this.sequenceCounters.set(targetKey, current + 1);
    return current;
  },

  getCurrentSequence(targetKey) {
    return this.sequenceCounters.get(targetKey) || 1;
  },

  setSequence(targetKey, val) {
    this.sequenceCounters.set(targetKey, val);
  },

  init() {
    // Listen for WebSocket conflict broadcast events
    window.addEventListener('conflict:alert', (e) => {
      const alert = e.detail;
      this.handleIncomingConflictAlert(alert);
    });
  },

  handleIncomingConflictAlert(alert) {
    console.warn('[Conflict Engine] Incoming Conflict Alert:', alert);

    // Play subtle alert tone or show toast
    App.showToast(
      `⚠️ Conflict: ${this.formatConflictType(alert.conflictType)}`,
      alert.message,
      'conflict',
      6000
    );

    // If it is a simultaneous edit conflict and involves current user's edit, prompt resolution modal
    if (alert.conflictType === 'SIMULTANEOUS_EDIT' && alert.clientContent) {
      this.openResolutionModal(alert);
    }
  },

  formatConflictType(type) {
    switch (type) {
      case 'SIMULTANEOUS_EDIT': return 'Simultaneous Edit Collision';
      case 'DUPLICATE_MESSAGE': return 'Duplicate Packet Suppressed';
      case 'OUT_OF_ORDER_PACKET': return 'Out-Of-Order Sequence Anomaly';
      case 'DUPLICATE_LOGIN_SESSION': return 'Concurrent Session Collision';
      case 'SIMULTANEOUS_DELETE': return 'Simultaneous Deletion Collision';
      default: return type || 'Message Conflict';
    }
  },

  openResolutionModal(alert) {
    const modal = document.getElementById('conflict-resolution-modal');
    if (!modal) return;

    this.activeConflictModal = alert;

    document.getElementById('modal-conflict-type').textContent = this.formatConflictType(alert.conflictType);
    document.getElementById('modal-conflict-desc').textContent = alert.message;
    document.getElementById('modal-client-version').textContent = `v${alert.expectedVersion || 1}`;
    document.getElementById('modal-server-version').textContent = `v${alert.currentVersion || 2}`;
    document.getElementById('modal-client-text').textContent = alert.clientContent || '';
    document.getElementById('modal-server-text').textContent = alert.serverContent || '';

    modal.classList.add('active');
  },

  closeResolutionModal() {
    const modal = document.getElementById('conflict-resolution-modal');
    if (modal) modal.classList.remove('active');
    this.activeConflictModal = null;
  },

  async resolveAction(action) {
    if (!this.activeConflictModal) return;

    const alert = this.activeConflictModal;
    const resolvedContent = action === 'OVERWRITE' ? alert.clientContent : alert.serverContent;

    const resolveDto = {
      conflictUuid: alert.conflictId,
      messageId: alert.messageId,
      action: action, // 'OVERWRITE' or 'ACCEPT_SERVER'
      resolvedContent: resolvedContent,
      newBaseVersion: alert.currentVersion
    };

    const res = await API.resolveConflict(resolveDto);
    if (res.success) {
      App.showToast('Conflict Resolved', `Successfully resolved with ${action === 'OVERWRITE' ? 'your changes' : 'server version'}.`, 'success');
      this.closeResolutionModal();
      // Reload current chat conversation
      Chat.reloadCurrentConversation();
      // Refresh dashboard if visible
      if (document.getElementById('view-conflict').classList.contains('active')) {
        Dashboard.loadConflictLogs();
      }
    } else {
      App.showToast('Resolution Failed', res.message, 'warning');
    }
  },

  // =========================================================================
  // SIMULATION CONTROLS FOR PROJECT DEMONSTRATION & VIVA EVALUATION
  // =========================================================================

  async runSimulation(type) {
    App.showToast('Simulation Triggered', `Executing conflict test scenario: ${type.toUpperCase()}...`, 'info', 2000);

    const activeRoomId = Chat.currentActiveTarget?.type === 'room' ? Chat.currentActiveTarget.id : 1;
    const activeMsgId = Chat.lastRenderedMessageId || 1;

    try {
      const res = await API.simulateConflict(type, activeMsgId, activeRoomId);
      if (res.success && res.data) {
        // Trigger alert presentation
        this.handleIncomingConflictAlert(res.data);
      } else {
        App.showToast('Notice', res.message || 'Simulation executed.', 'info');
      }
      // Refresh telemetry
      Dashboard.loadStats();
    } catch (err) {
      console.error('Simulation error:', err);
      App.showToast('Error', 'Failed to run simulation test.', 'warning');
    }
  }
};
