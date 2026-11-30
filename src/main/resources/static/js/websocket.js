/**
 * SyncWave - WebSocket & STOMP Real-Time Communication Client
 */
const WSClient = {
  stompClient: null,
  connected: false,
  activeSubscriptions: new Map(),
  reconnectAttempts: 0,
  maxReconnectAttempts: 10,
  reconnectTimeout: null,

  connect(currentUser) {
    if (this.connected || !currentUser) return;

    try {
      console.log('[WS] Initializing WebSocket STOMP connection to /ws-chat...');
      // Initialize SockJS fallback
      const socket = new SockJS('/ws-chat');
      this.stompClient = Stomp.over(socket);
      
      // Turn off verbose debug logging in console
      this.stompClient.debug = () => {};

      this.stompClient.connect({}, (frame) => {
        this.connected = true;
        this.reconnectAttempts = 0;
        console.log('[WS] STOMP Connection established:', frame);

        // 1. Subscribe to Global Conflict Alerts Channel
        this.subscribe('/topic/conflicts', (alertData) => {
          window.dispatchEvent(new CustomEvent('conflict:alert', { detail: alertData }));
        });

        // 2. Subscribe to Presence Updates Channel
        this.subscribe('/topic/presence', (userData) => {
          window.dispatchEvent(new CustomEvent('presence:update', { detail: userData }));
        });

        // 3. Subscribe to Presence Counter
        this.subscribe('/topic/presence.count', (data) => {
          window.dispatchEvent(new CustomEvent('presence:count', { detail: data }));
        });

        // 4. Subscribe to Direct Messages for Current User
        this.subscribe(`/topic/direct.${currentUser.id}`, (message) => {
          window.dispatchEvent(new CustomEvent('message:received', { detail: message }));
        });

        // 5. Subscribe to Direct Typing events
        this.subscribe(`/topic/direct.${currentUser.id}.typing`, (data) => {
          window.dispatchEvent(new CustomEvent('typing:received', { detail: data }));
        });

        window.dispatchEvent(new CustomEvent('ws:connected'));
      }, (error) => {
        this.connected = false;
        console.warn('[WS] STOMP Connection error:', error);
        this.scheduleReconnect(currentUser);
      });
    } catch (e) {
      console.error('[WS] Failed to connect WebSocket:', e);
      this.scheduleReconnect(currentUser);
    }
  },

  scheduleReconnect(currentUser) {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      console.warn('[WS] Max reconnection attempts reached.');
      return;
    }
    this.reconnectAttempts++;
    const delay = Math.min(1000 * Math.pow(1.5, this.reconnectAttempts), 10000);
    clearTimeout(this.reconnectTimeout);
    this.reconnectTimeout = setTimeout(() => {
      console.log(`[WS] Reconnecting attempt ${this.reconnectAttempts}...`);
      this.connect(currentUser);
    }, delay);
  },

  subscribe(topic, callback) {
    if (!this.stompClient || !this.connected) {
      console.warn(`[WS] Cannot subscribe to ${topic} (Not connected)`);
      return null;
    }

    if (this.activeSubscriptions.has(topic)) {
      this.activeSubscriptions.get(topic).unsubscribe();
    }

    const sub = this.stompClient.subscribe(topic, (response) => {
      try {
        const payload = JSON.parse(response.body);
        callback(payload);
      } catch (err) {
        console.error(`[WS] Error parsing payload from ${topic}:`, err);
      }
    });

    this.activeSubscriptions.set(topic, sub);
    return sub;
  },

  unsubscribe(topic) {
    if (this.activeSubscriptions.has(topic)) {
      this.activeSubscriptions.get(topic).unsubscribe();
      this.activeSubscriptions.delete(topic);
    }
  },

  subscribeToRoom(roomId, onMessage, onTyping) {
    const roomTopic = `/topic/room.${roomId}`;
    const typingTopic = `/topic/room.${roomId}.typing`;

    this.subscribe(roomTopic, onMessage);
    if (onTyping) {
      this.subscribe(typingTopic, onTyping);
    }
  },

  sendMessage(messageDto) {
    if (!this.stompClient || !this.connected) {
      // Fallback to REST API if STOMP is momentarily reconnecting
      return API.sendMessage(messageDto);
    }
    this.stompClient.send('/app/chat.sendMessage', {}, JSON.stringify(messageDto));
  },

  sendTyping(typingDto) {
    if (!this.stompClient || !this.connected) return;
    this.stompClient.send('/app/chat.typing', {}, JSON.stringify(typingDto));
  },

  disconnect() {
    if (this.stompClient && this.connected) {
      this.activeSubscriptions.forEach(sub => sub.unsubscribe());
      this.activeSubscriptions.clear();
      this.stompClient.disconnect(() => {
        this.connected = false;
        console.log('[WS] Disconnected.');
      });
    }
  }
};
