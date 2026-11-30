/**
 * SyncWave - WhatsApp-Inspired Chat Module
 */
const Chat = {
  currentActiveTarget: null, // { type: 'room' | 'user', id: number, name: string, avatar?: string }
  rooms: [],
  users: [],
  messages: [],
  activeTab: 'chats', // 'chats' | 'rooms' | 'users'
  typingTimeout: null,
  lastRenderedMessageId: null,

  init() {
    this.bindEvents();
    this.setupListeners();
  },

  bindEvents() {
    // Tabs switching
    document.querySelectorAll('.sidebar-tab-btn').forEach(btn => {
      btn.addEventListener('click', (e) => {
        const tab = btn.dataset.tab;
        this.switchSidebarTab(tab);
      });
    });

    // Chat search input
    const searchInput = document.getElementById('chat-search-input');
    if (searchInput) {
      searchInput.addEventListener('input', (e) => {
        this.filterSidebarList(e.target.value.trim().toLowerCase());
      });
    }

    // Message Input & Send
    const sendBtn = document.getElementById('chat-send-btn');
    const textarea = document.getElementById('chat-input-textarea');

    if (sendBtn) {
      sendBtn.addEventListener('click', () => this.handleSendMessage());
    }

    if (textarea) {
      textarea.addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && !e.shiftKey) {
          e.preventDefault();
          this.handleSendMessage();
        } else {
          this.handleTyping();
        }
      });
    }

    // In-chat search button
    const inChatSearchBtn = document.getElementById('chat-search-trigger');
    if (inChatSearchBtn) {
      inChatSearchBtn.addEventListener('click', () => this.promptInChatSearch());
    }

    // New Room button
    const newRoomBtn = document.getElementById('btn-new-room');
    if (newRoomBtn) {
      newRoomBtn.addEventListener('click', () => {
        document.getElementById('create-room-modal').classList.add('active');
      });
    }

    // Toggle drawer
    const toggleDrawerBtn = document.getElementById('chat-drawer-toggle');
    if (toggleDrawerBtn) {
      toggleDrawerBtn.addEventListener('click', () => {
        const drawer = document.getElementById('chat-drawer');
        drawer.classList.toggle('collapsed');
      });
    }
  },

  setupListeners() {
    // Listen for incoming WebSocket messages
    window.addEventListener('message:received', (e) => {
      const msg = e.detail;
      this.handleIncomingMessage(msg);
    });

    // Listen for typing events
    window.addEventListener('typing:received', (e) => {
      const data = e.detail;
      this.handleIncomingTyping(data);
    });

    // Listen for presence updates
    window.addEventListener('presence:update', (e) => {
      const user = e.detail;
      this.updateUserPresence(user);
    });

    // Presence counter
    window.addEventListener('presence:count', (e) => {
      const count = e.detail?.activeConnections || 1;
      const countEl = document.getElementById('active-online-counter');
      if (countEl) countEl.textContent = `${count} Online`;
    });
  },

  async loadInitialData() {
    const [roomsRes, usersRes] = await Promise.all([
      API.getAllRooms(),
      API.getAllUsers()
    ]);

    if (roomsRes.success) {
      this.rooms = roomsRes.data || [];
    }
    if (usersRes.success) {
      const current = API.getCurrentUser();
      // Filter out self from direct chat candidate list
      this.users = (usersRes.data || []).filter(u => !current || u.id !== current.id);
    }

    this.renderSidebarList();

    // Auto-select first room (e.g. #general) if none selected
    if (!this.currentActiveTarget && this.rooms.length > 0) {
      this.selectTarget('room', this.rooms[0].id, this.rooms[0].name, 'https://api.dicebear.com/7.x/identicon/svg?seed=' + this.rooms[0].roomUuid);
    }
  },

  switchSidebarTab(tab) {
    this.activeTab = tab;
    document.querySelectorAll('.sidebar-tab-btn').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.tab === tab);
    });
    this.renderSidebarList();
  },

  renderSidebarList() {
    const container = document.getElementById('chat-items-list');
    if (!container) return;

    container.innerHTML = '';
    const current = API.getCurrentUser();

    if (this.activeTab === 'chats' || this.activeTab === 'users') {
      if (this.users.length === 0) {
        container.innerHTML = `<div class="chat-empty-state" style="padding:1.5rem;"><p style="font-size:0.85rem;">No contacts found.</p></div>`;
        return;
      }

      this.users.forEach(user => {
        const isActive = this.currentActiveTarget?.type === 'user' && this.currentActiveTarget.id === user.id;
        const item = document.createElement('div');
        item.className = `chat-item ${isActive ? 'active' : ''}`;
        item.dataset.id = user.id;
        item.dataset.type = 'user';

        const statusClass = (user.status || 'OFFLINE').toLowerCase();
        item.innerHTML = `
          <div class="chat-item-avatar-box">
            <img src="${user.avatarUrl || 'https://api.dicebear.com/7.x/bottts/svg?seed=' + user.username}" class="chat-item-avatar" alt="${user.displayName}"/>
            <span class="online-indicator ${statusClass}"></span>
          </div>
          <div class="chat-item-info">
            <div class="chat-item-header">
              <span class="chat-item-name">${this.escapeHtml(user.displayName)}</span>
              <span class="chat-item-time">${user.status || 'Active'}</span>
            </div>
            <div class="chat-item-preview">
              <span class="chat-item-last-msg">${this.escapeHtml(user.bio || 'Direct 1-on-1 Chat')}</span>
            </div>
          </div>
        `;

        item.addEventListener('click', () => {
          this.selectTarget('user', user.id, user.displayName, user.avatarUrl);
        });
        container.appendChild(item);
      });
    } else if (this.activeTab === 'rooms') {
      if (this.rooms.length === 0) {
        container.innerHTML = `<div class="chat-empty-state" style="padding:1.5rem;"><p style="font-size:0.85rem;">No chat rooms available.</p></div>`;
        return;
      }

      this.rooms.forEach(room => {
        const isActive = this.currentActiveTarget?.type === 'room' && this.currentActiveTarget.id === room.id;
        const item = document.createElement('div');
        item.className = `chat-item ${isActive ? 'active' : ''}`;
        item.dataset.id = room.id;
        item.dataset.type = 'room';

        item.innerHTML = `
          <div class="chat-item-avatar-box">
            <div class="chat-item-avatar" style="display:flex;align-items:center;justify-content:center;background:linear-gradient(135deg,#3b82f6,#8b5cf6);color:white;font-weight:700;">#</div>
          </div>
          <div class="chat-item-info">
            <div class="chat-item-header">
              <span class="chat-item-name">${this.escapeHtml(room.name)}</span>
              <span class="chat-item-time">${room.memberCount || 3} members</span>
            </div>
            <div class="chat-item-preview">
              <span class="chat-item-last-msg">${this.escapeHtml(room.description || 'Public Channel')}</span>
            </div>
          </div>
        `;

        item.addEventListener('click', () => {
          this.selectTarget('room', room.id, room.name, null);
        });
        container.appendChild(item);
      });
    }
  },

  filterSidebarList(query) {
    const items = document.querySelectorAll('.chat-item');
    items.forEach(el => {
      const name = el.querySelector('.chat-item-name')?.textContent.toLowerCase() || '';
      const preview = el.querySelector('.chat-item-last-msg')?.textContent.toLowerCase() || '';
      const match = name.includes(query) || preview.includes(query);
      el.style.display = match ? 'flex' : 'none';
    });
  },

  async selectTarget(type, id, name, avatar) {
    this.currentActiveTarget = { type, id, name, avatar };

    // Update active class in sidebar
    document.querySelectorAll('.chat-item').forEach(el => {
      const match = el.dataset.type === type && parseInt(el.dataset.id) === id;
      el.classList.toggle('active', match);
    });

    // Update Header
    document.getElementById('chat-window-name').textContent = name;
    document.getElementById('chat-window-status').textContent = type === 'room' ? 'Room Channel' : 'Direct Channel';
    
    const headerAvatar = document.getElementById('chat-window-avatar');
    if (headerAvatar) {
      if (avatar) {
        headerAvatar.src = avatar;
        headerAvatar.style.display = 'block';
      } else {
        headerAvatar.src = 'https://api.dicebear.com/7.x/identicon/svg?seed=' + name;
      }
    }

    // Subscribe to Room STOMP topic if room
    if (type === 'room') {
      WSClient.subscribeToRoom(id, (msg) => this.handleIncomingMessage(msg), (t) => this.handleIncomingTyping(t));
    }

    // Update sequence counter display
    this.updateSequenceBadge();

    // Show Chat Panel, Hide Empty state
    document.getElementById('chat-empty-view').style.display = 'none';
    document.getElementById('chat-active-panel').style.display = 'flex';

    // On mobile, show chat area
    document.querySelector('.chat-sidebar')?.classList.add('chat-selected');
    document.querySelector('.chat-main-area')?.classList.add('chat-selected');

    // Load message history
    await this.reloadCurrentConversation();
  },

  async reloadCurrentConversation() {
    if (!this.currentActiveTarget) return;

    let res;
    if (this.currentActiveTarget.type === 'room') {
      res = await API.getRoomMessages(this.currentActiveTarget.id);
    } else {
      res = await API.getDirectMessages(this.currentActiveTarget.id);
    }

    if (res.success) {
      this.messages = res.data || [];
      this.renderMessages();
    }
  },

  renderMessages() {
    const container = document.getElementById('chat-messages-stream');
    if (!container) return;

    container.innerHTML = '';
    const current = API.getCurrentUser();

    if (this.messages.length === 0) {
      container.innerHTML = `
        <div class="chat-empty-state">
          <div class="chat-empty-icon">💬</div>
          <h4>No messages yet</h4>
          <p style="font-size:0.85rem;margin-top:0.35rem;">Say hello! Real-time messaging with conflict detection is live.</p>
        </div>
      `;
      return;
    }

    let lastDate = '';

    this.messages.forEach(msg => {
      this.lastRenderedMessageId = msg.id;
      const isOutgoing = current && msg.senderId === current.id;
      const timeStr = this.formatTime(msg.createdAt);
      const dateStr = this.formatDate(msg.createdAt);

      if (dateStr !== lastDate) {
        lastDate = dateStr;
        const div = document.createElement('div');
        div.className = 'date-separator';
        div.innerHTML = `<span>${dateStr}</span>`;
        container.appendChild(div);
      }

      const row = document.createElement('div');
      row.className = `message-bubble-row ${isOutgoing ? 'outgoing' : 'incoming'}`;
      row.dataset.id = msg.id;
      row.dataset.version = msg.version;

      const isDeleted = msg.deleted || msg.status === 'DELETED';
      const isEdited = msg.version > 1 && !isDeleted;
      const statusIcon = isOutgoing ? (msg.status === 'READ' ? '✓✓' : '✓') : '';

      row.innerHTML = `
        <div class="message-bubble">
          ${!isOutgoing && this.currentActiveTarget.type === 'room' ? `<span class="message-sender-name">${this.escapeHtml(msg.senderName || 'Member')}</span>` : ''}
          <div class="message-text ${isDeleted ? 'deleted-text' : ''}">${this.escapeHtml(msg.content)}</div>
          <div class="message-meta-footer">
            <span class="version-pill" title="Optimistic Version Number">v${msg.version}</span>
            ${isEdited ? `<span class="edited-badge">edited</span>` : ''}
            <span class="message-time">${timeStr}</span>
            ${isOutgoing ? `<span class="message-ticks">${statusIcon}</span>` : ''}
          </div>
        </div>
        ${isOutgoing && !isDeleted ? `
          <button class="message-actions-trigger" title="Message Options" onclick="Chat.openMessageMenu(${msg.id}, ${msg.version}, '${this.escapeJsString(msg.content)}')">⋮</button>
        ` : ''}
      `;

      container.appendChild(row);
    });

    // Scroll to bottom
    container.scrollTop = container.scrollHeight;
  },

  async handleSendMessage() {
    const textarea = document.getElementById('chat-input-textarea');
    if (!textarea || !this.currentActiveTarget) return;

    const content = textarea.value.trim();
    if (!content) return;

    const current = API.getCurrentUser();
    if (!current) {
      App.showToast('Authentication Required', 'Please login to send messages.', 'warning');
      return;
    }

    const targetKey = `${this.currentActiveTarget.type}:${this.currentActiveTarget.id}`;
    const clientSeq = ConflictEngine.getClientSequence(targetKey);

    const messageDto = {
      messageUuid: 'msg-' + Date.now() + '-' + Math.random().toString(36).substring(2, 8),
      senderId: current.id,
      senderName: current.displayName,
      senderAvatar: current.avatarUrl,
      recipientId: this.currentActiveTarget.type === 'user' ? this.currentActiveTarget.id : null,
      roomId: this.currentActiveTarget.type === 'room' ? this.currentActiveTarget.id : null,
      content: content,
      clientSeq: clientSeq,
      baseVersion: 1
    };

    textarea.value = '';
    this.updateSequenceBadge();

    try {
      // Send message via WebSocket (or REST fallback)
      WSClient.sendMessage(messageDto);
    } catch (err) {
      console.error('Send error:', err);
      App.showToast('Send Failed', err.message, 'warning');
    }
  },

  handleIncomingMessage(msg) {
    if (!this.currentActiveTarget) return;

    const isCurrentRoom = this.currentActiveTarget.type === 'room' && msg.roomId === this.currentActiveTarget.id;
    const isCurrentDirect = this.currentActiveTarget.type === 'user' && 
      (msg.senderId === this.currentActiveTarget.id || msg.recipientId === this.currentActiveTarget.id);

    if (isCurrentRoom || isCurrentDirect) {
      // Check if message is an update (edit/delete) of existing message in stream
      const existingIdx = this.messages.findIndex(m => m.id === msg.id);
      if (existingIdx !== -1) {
        this.messages[existingIdx] = msg;
      } else {
        this.messages.push(msg);
      }
      this.renderMessages();
    }
  },

  handleTyping() {
    if (!this.currentActiveTarget) return;
    const current = API.getCurrentUser();
    if (!current) return;

    WSClient.sendTyping({
      senderId: current.id,
      senderName: current.displayName,
      roomId: this.currentActiveTarget.type === 'room' ? this.currentActiveTarget.id : null,
      recipientId: this.currentActiveTarget.type === 'user' ? this.currentActiveTarget.id : null
    });
  },

  handleIncomingTyping(data) {
    const current = API.getCurrentUser();
    if (current && data.senderId === current.id) return; // Ignore own typing

    const textEl = document.getElementById('chat-typing-indicator');
    if (!textEl) return;

    textEl.textContent = `${data.senderName || 'Someone'} is typing...`;
    textEl.classList.add('active');

    clearTimeout(this.typingTimeout);
    this.typingTimeout = setTimeout(() => {
      textEl.classList.remove('active');
    }, 2000);
  },

  updateUserPresence(user) {
    // Update status dot in users list
    const item = document.querySelector(`.chat-item[data-id="${user.id}"][data-type="user"]`);
    if (item) {
      const dot = item.querySelector('.online-indicator');
      if (dot) {
        dot.className = `online-indicator ${(user.status || 'OFFLINE').toLowerCase()}`;
      }
    }
  },

  openMessageMenu(msgId, version, currentContent) {
    const choice = confirm(`Message Options for v${version}:\n\n- Click OK to EDIT this message\n- Click Cancel to DELETE this message`);
    if (choice) {
      this.promptEditMessage(msgId, version, currentContent);
    } else {
      this.confirmDeleteMessage(msgId);
    }
  },

  async promptEditMessage(msgId, baseVersion, currentContent) {
    const newContent = prompt('Edit your message:', currentContent);
    if (!newContent || newContent.trim() === currentContent) return;

    const targetKey = `${this.currentActiveTarget.type}:${this.currentActiveTarget.id}`;
    const clientSeq = ConflictEngine.getClientSequence(targetKey);

    const res = await API.editMessage(msgId, newContent.trim(), baseVersion, clientSeq);

    if (res.status === 409 || !res.success) {
      // CONFLICT DETECTED!
      if (res.data) {
        ConflictEngine.openResolutionModal(res.data);
      } else {
        App.showToast('Edit Conflict Detected', res.message, 'conflict');
      }
    } else {
      App.showToast('Message Edited', 'Message updated successfully.', 'success');
      this.reloadCurrentConversation();
    }
  },

  async confirmDeleteMessage(msgId) {
    if (!confirm('Are you sure you want to delete this message?')) return;
    const res = await API.deleteMessage(msgId);
    if (res.success) {
      App.showToast('Deleted', 'Message was deleted.', 'info');
      this.reloadCurrentConversation();
    } else {
      App.showToast('Delete Failed', res.message, 'warning');
    }
  },

  promptInChatSearch() {
    const query = prompt('Search messages in this conversation:');
    if (!query || !query.trim()) return;

    const roomId = this.currentActiveTarget?.type === 'room' ? this.currentActiveTarget.id : null;
    const userId = this.currentActiveTarget?.type === 'user' ? this.currentActiveTarget.id : null;

    API.searchMessages(query.trim(), roomId, userId).then(res => {
      if (res.success && res.data) {
        alert(`Found ${res.data.length} messages matching "${query}":\n\n` + 
              res.data.map(m => `[v${m.version}] ${m.senderName}: ${m.content}`).join('\n\n'));
      } else {
        App.showToast('Search', 'No matching messages found.', 'info');
      }
    });
  },

  updateSequenceBadge() {
    const badge = document.getElementById('client-seq-badge');
    if (!badge || !this.currentActiveTarget) return;
    const targetKey = `${this.currentActiveTarget.type}:${this.currentActiveTarget.id}`;
    const seq = ConflictEngine.getCurrentSequence(targetKey);
    badge.textContent = `Seq #${seq}`;
  },

  formatTime(isoStr) {
    if (!isoStr) return '';
    try {
      const d = new Date(isoStr);
      return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    } catch (e) {
      return '';
    }
  },

  formatDate(isoStr) {
    if (!isoStr) return 'Today';
    try {
      const d = new Date(isoStr);
      return d.toLocaleDateString([], { month: 'short', day: 'numeric', year: 'numeric' });
    } catch (e) {
      return 'Today';
    }
  },

  escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, '&amp;')
              .replace(/</g, '&lt;')
              .replace(/>/g, '&gt;')
              .replace(/"/g, '&quot;')
              .replace(/'/g, '&#039;');
  },

  escapeJsString(str) {
    if (!str) return '';
    return str.replace(/'/g, "\\'").replace(/"/g, '\\"').replace(/\n/g, ' ');
  }
};
