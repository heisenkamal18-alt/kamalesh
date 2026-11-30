/**
 * SyncWave - REST API Client Module
 */
const API = {
  getToken() {
    return localStorage.getItem('syncwave_token') || '';
  },

  setToken(token) {
    if (token) localStorage.setItem('syncwave_token', token);
    else localStorage.removeItem('syncwave_token');
  },

  getCurrentUser() {
    try {
      const data = localStorage.getItem('syncwave_user');
      return data ? JSON.parse(data) : null;
    } catch (e) {
      return null;
    }
  },

  setCurrentUser(user) {
    if (user) localStorage.setItem('syncwave_user', JSON.stringify(user));
    else localStorage.removeItem('syncwave_user');
  },

  async request(endpoint, options = {}) {
    const token = this.getToken();
    const headers = {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      ...(token ? { 'X-Auth-Token': token } : {}),
      ...(options.headers || {})
    };

    try {
      const res = await fetch(endpoint, { ...options, headers });
      const data = await res.json().catch(() => ({ success: false, message: 'Invalid server response' }));

      // Attach HTTP status code to response object
      data.status = res.status;

      if (!res.ok && res.status === 401) {
        // Invalidate stale session
        this.setToken('');
        this.setCurrentUser(null);
        window.dispatchEvent(new CustomEvent('auth:expired'));
      }

      return data;
    } catch (err) {
      console.error('API Network Error:', err);
      return { success: false, message: 'Network connection error. Ensure backend is running.', status: 0 };
    }
  },

  // Auth endpoints
  login(username, password, deviceInfo) {
    return this.request('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password, deviceInfo })
    });
  },

  register(payload) {
    return this.request('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload)
    });
  },

  logout() {
    return this.request('/api/auth/logout', { method: 'POST' });
  },

  getMe() {
    return this.request('/api/auth/me');
  },

  // Chat & Message endpoints
  sendMessage(messageDto) {
    return this.request('/api/messages/send', {
      method: 'POST',
      body: JSON.stringify(messageDto)
    });
  },

  editMessage(messageId, newContent, baseVersion, clientSeq) {
    return this.request('/api/messages/edit', {
      method: 'PUT',
      body: JSON.stringify({ messageId, newContent, baseVersion, clientSeq })
    });
  },

  deleteMessage(messageId) {
    return this.request(`/api/messages/delete/${messageId}`, {
      method: 'DELETE'
    });
  },

  getRoomMessages(roomId, limit = 100) {
    return this.request(`/api/messages/room/${roomId}?limit=${limit}`);
  },

  getDirectMessages(targetUserId, limit = 100) {
    return this.request(`/api/messages/direct/${targetUserId}?limit=${limit}`);
  },

  searchMessages(query, roomId = null, userId = null) {
    const params = new URLSearchParams({ query });
    if (roomId) params.append('roomId', roomId);
    if (userId) params.append('userId', userId);
    return this.request(`/api/messages/search?${params.toString()}`);
  },

  // Rooms endpoints
  getAllRooms() {
    return this.request('/api/rooms');
  },

  createRoom(name, description, isPrivate = false) {
    return this.request('/api/rooms/create', {
      method: 'POST',
      body: JSON.stringify({ name, description, isPrivate })
    });
  },

  joinRoom(roomId) {
    return this.request(`/api/rooms/${roomId}/join`, { method: 'POST' });
  },

  // Users endpoints
  getAllUsers() {
    return this.request('/api/users');
  },

  updateProfile(profileDto) {
    return this.request('/api/users/profile', {
      method: 'PUT',
      body: JSON.stringify(profileDto)
    });
  },

  updateStatus(status) {
    return this.request('/api/users/status', {
      method: 'PUT',
      body: JSON.stringify({ status })
    });
  },

  // Conflict Engine & Telemetry endpoints
  getConflicts(limit = 100) {
    return this.request(`/api/conflicts?limit=${limit}`);
  },

  getConflictByUuid(uuid) {
    return this.request(`/api/conflicts/${uuid}`);
  },

  resolveConflict(resolveDto) {
    return this.request('/api/conflicts/resolve', {
      method: 'POST',
      body: JSON.stringify(resolveDto)
    });
  },

  simulateConflict(type, messageId = null, roomId = null) {
    const params = new URLSearchParams();
    if (messageId) params.append('messageId', messageId);
    if (roomId) params.append('roomId', roomId);
    return this.request(`/api/conflicts/simulate/${type}?${params.toString()}`, {
      method: 'POST'
    });
  },

  // Dashboard Statistics
  getDashboardStats() {
    return this.request('/api/dashboard/stats');
  }
};
