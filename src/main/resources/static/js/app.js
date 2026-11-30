/**
 * SyncWave - Core Application Orchestrator & Router
 */
const App = {
  currentView: 'home',

  init() {
    this.initTheme();
    this.bindGlobalEvents();
    this.checkAuthStatus();
    ConflictEngine.init();
    Chat.init();
    Dashboard.init();

    // Handle hash change or default to home
    const hash = window.location.hash.replace('#', '') || 'home';
    this.showView(hash);
  },

  initTheme() {
    const savedTheme = localStorage.getItem('syncwave_theme') || 'dark';
    document.documentElement.setAttribute('data-theme', savedTheme);
    this.updateThemeToggleIcon(savedTheme);

    const themeToggleBtn = document.getElementById('theme-toggle-btn');
    if (themeToggleBtn) {
      themeToggleBtn.addEventListener('click', () => {
        const current = document.documentElement.getAttribute('data-theme') || 'dark';
        const next = current === 'dark' ? 'light' : 'dark';
        document.documentElement.setAttribute('data-theme', next);
        localStorage.setItem('syncwave_theme', next);
        this.updateThemeToggleIcon(next);
      });
    }
  },

  updateThemeToggleIcon(theme) {
    const icon = document.getElementById('theme-icon');
    if (icon) {
      icon.textContent = theme === 'dark' ? '☀️' : '🌙';
    }
  },

  bindGlobalEvents() {
    // Navigation Links
    document.querySelectorAll('[data-view-target]').forEach(el => {
      el.addEventListener('click', (e) => {
        e.preventDefault();
        const target = el.dataset.viewTarget;
        this.showView(target);
      });
    });

    // Auth forms
    const loginForm = document.getElementById('login-form');
    if (loginForm) {
      loginForm.addEventListener('submit', (e) => this.handleLogin(e));
    }

    const registerForm = document.getElementById('register-form');
    if (registerForm) {
      registerForm.addEventListener('submit', (e) => this.handleRegister(e));
    }

    // Auth tab toggles
    document.querySelectorAll('.auth-tab').forEach(tab => {
      tab.addEventListener('click', () => {
        const mode = tab.dataset.mode;
        document.querySelectorAll('.auth-tab').forEach(t => t.classList.toggle('active', t === tab));
        document.getElementById('login-form-container').style.display = mode === 'login' ? 'block' : 'none';
        document.getElementById('register-form-container').style.display = mode === 'register' ? 'block' : 'none';
      });
    });

    // Demo Account Buttons (1-click autofill & login for viva demonstration)
    document.querySelectorAll('.demo-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const username = btn.dataset.user;
        const pass = 'password123';
        const userField = document.getElementById('login-username');
        const passField = document.getElementById('login-password');
        if (userField && passField) {
          userField.value = username;
          passField.value = pass;
          // Auto submit
          loginForm.dispatchEvent(new Event('submit'));
        }
      });
    });

    // Logout
    const logoutBtn = document.getElementById('btn-logout');
    if (logoutBtn) {
      logoutBtn.addEventListener('click', () => this.handleLogout());
    }

    // User Profile Modal trigger
    const profilePill = document.getElementById('nav-user-pill');
    if (profilePill) {
      profilePill.addEventListener('click', () => this.openProfileModal());
    }

    // Profile form submit
    const profileForm = document.getElementById('profile-form');
    if (profileForm) {
      profileForm.addEventListener('submit', (e) => this.handleProfileUpdate(e));
    }

    // Create Room form submit
    const roomForm = document.getElementById('create-room-form');
    if (roomForm) {
      roomForm.addEventListener('submit', (e) => this.handleCreateRoom(e));
    }

    // Modal close buttons
    document.querySelectorAll('.modal-close-trigger').forEach(btn => {
      btn.addEventListener('click', () => {
        document.querySelectorAll('.modal-overlay').forEach(m => m.classList.remove('active'));
      });
    });

    // Session expired event
    window.addEventListener('auth:expired', () => {
      this.showToast('Session Expired', 'Please login to continue.', 'warning');
      this.updateAuthUI(null);
      this.showView('auth');
    });

    // Conflict resolution modal buttons
    const btnOverwrite = document.getElementById('btn-resolve-overwrite');
    if (btnOverwrite) {
      btnOverwrite.addEventListener('click', () => ConflictEngine.resolveAction('OVERWRITE'));
    }

    const btnAccept = document.getElementById('btn-resolve-accept');
    if (btnAccept) {
      btnAccept.addEventListener('click', () => ConflictEngine.resolveAction('ACCEPT_SERVER'));
    }

    const btnCancel = document.getElementById('btn-resolve-cancel');
    if (btnCancel) {
      btnCancel.addEventListener('click', () => ConflictEngine.closeResolutionModal());
    }

    // Conflict Simulation Buttons
    document.querySelectorAll('[data-sim-type]').forEach(btn => {
      btn.addEventListener('click', () => {
        const type = btn.dataset.simType;
        ConflictEngine.runSimulation(type);
      });
    });
  },

  showView(viewName) {
    this.currentView = viewName;
    window.location.hash = viewName;

    // Hide all views
    document.querySelectorAll('.app-view').forEach(view => {
      view.classList.remove('active');
    });

    // Deactivate nav links
    document.querySelectorAll('.nav-link').forEach(link => {
      link.classList.toggle('active', link.dataset.viewTarget === viewName);
    });

    // Show target view
    const targetEl = document.getElementById(`view-${viewName}`);
    if (targetEl) {
      targetEl.classList.add('active');
    } else {
      document.getElementById('view-home')?.classList.add('active');
    }

    // View specific activations
    if (viewName === 'chat') {
      const user = API.getCurrentUser();
      if (!user) {
        this.showToast('Authentication Required', 'Please login to access real-time chat.', 'info');
        this.showView('auth');
        return;
      }
      Chat.loadInitialData();
    } else if (viewName === 'dashboard' || viewName === 'conflict') {
      Dashboard.loadStats();
      Dashboard.loadConflictLogs();
    }
  },

  async checkAuthStatus() {
    const token = API.getToken();
    if (!token) {
      this.updateAuthUI(null);
      return;
    }

    const res = await API.getMe();
    if (res.success && res.data) {
      API.setCurrentUser(res.data);
      this.updateAuthUI(res.data);
      WSClient.connect(res.data);
    } else {
      this.updateAuthUI(null);
    }
  },

  updateAuthUI(user) {
    const userPill = document.getElementById('nav-user-pill');
    const authLink = document.getElementById('nav-auth-link');
    const logoutBtn = document.getElementById('btn-logout');

    if (user) {
      if (userPill) {
        userPill.style.display = 'flex';
        document.getElementById('nav-user-name').textContent = user.displayName;
        document.getElementById('nav-user-avatar').src = user.avatarUrl || 'https://api.dicebear.com/7.x/bottts/svg?seed=' + user.username;
      }
      if (authLink) authLink.style.display = 'none';
      if (logoutBtn) logoutBtn.style.display = 'inline-flex';
    } else {
      if (userPill) userPill.style.display = 'none';
      if (authLink) authLink.style.display = 'inline-flex';
      if (logoutBtn) logoutBtn.style.display = 'none';
    }
  },

  async handleLogin(e) {
    e.preventDefault();
    const userField = document.getElementById('login-username');
    const passField = document.getElementById('login-password');

    const username = userField.value.trim();
    const password = passField.value;

    if (!username || !password) {
      this.showToast('Validation Error', 'Please enter username and password.', 'warning');
      return;
    }

    const res = await API.login(username, password, navigator.userAgent);
    if (res.success && res.data) {
      API.setToken(res.data.token);
      API.setCurrentUser(res.data.user);
      this.updateAuthUI(res.data.user);
      WSClient.connect(res.data.user);

      this.showToast('Login Successful', res.message || `Welcome back, ${res.data.user.displayName}!`, 'success');

      if (res.data.activeSessionWarning) {
        this.showToast('Session Notice', 'Previous active session from another device was invalidated.', 'warning', 5000);
      }

      this.showView('chat');
    } else {
      this.showToast('Login Failed', res.message || 'Invalid credentials', 'warning');
    }
  },

  async handleRegister(e) {
    e.preventDefault();
    const username = document.getElementById('reg-username').value.trim();
    const email = document.getElementById('reg-email').value.trim();
    const displayName = document.getElementById('reg-display-name').value.trim();
    const password = document.getElementById('reg-password').value;

    if (!username || !email || !displayName || !password) {
      this.showToast('Validation Error', 'All fields are required.', 'warning');
      return;
    }

    const res = await API.register({ username, email, displayName, password });
    if (res.success) {
      this.showToast('Registered!', 'Account created. Logging you in...', 'success');
      // Auto login
      const loginRes = await API.login(username, password, navigator.userAgent);
      if (loginRes.success && loginRes.data) {
        API.setToken(loginRes.data.token);
        API.setCurrentUser(loginRes.data.user);
        this.updateAuthUI(loginRes.data.user);
        WSClient.connect(loginRes.data.user);
        this.showView('chat');
      }
    } else {
      this.showToast('Registration Error', res.message, 'warning');
    }
  },

  async handleLogout() {
    await API.logout();
    WSClient.disconnect();
    API.setToken('');
    API.setCurrentUser(null);
    this.updateAuthUI(null);
    this.showToast('Logged Out', 'You have been securely signed out.', 'info');
    this.showView('home');
  },

  openProfileModal() {
    const user = API.getCurrentUser();
    if (!user) return;

    document.getElementById('profile-display-name').value = user.displayName || '';
    document.getElementById('profile-bio').value = user.bio || '';
    document.getElementById('profile-status').value = user.status || 'ONLINE';
    document.getElementById('profile-avatar-preview').src = user.avatarUrl || 'https://api.dicebear.com/7.x/bottts/svg?seed=' + user.username;

    document.getElementById('user-profile-modal').classList.add('active');
  },

  async handleProfileUpdate(e) {
    e.preventDefault();
    const displayName = document.getElementById('profile-display-name').value.trim();
    const bio = document.getElementById('profile-bio').value.trim();
    const status = document.getElementById('profile-status').value;
    const avatarUrl = document.getElementById('profile-avatar-preview').src;

    const res = await API.updateProfile({ displayName, bio, status, avatarUrl });
    if (res.success && res.data) {
      API.setCurrentUser(res.data);
      this.updateAuthUI(res.data);
      this.showToast('Profile Updated', 'Your profile details have been saved.', 'success');
      document.getElementById('user-profile-modal').classList.remove('active');
    } else {
      this.showToast('Update Failed', res.message, 'warning');
    }
  },

  async handleCreateRoom(e) {
    e.preventDefault();
    const name = document.getElementById('room-name').value.trim();
    const description = document.getElementById('room-description').value.trim();
    const isPrivate = document.getElementById('room-is-private').checked;

    if (!name) {
      this.showToast('Validation Error', 'Room name is required.', 'warning');
      return;
    }

    const res = await API.createRoom(name, description, isPrivate);
    if (res.success && res.data) {
      this.showToast('Room Created', `Room #${name} created successfully!`, 'success');
      document.getElementById('create-room-modal').classList.remove('active');
      document.getElementById('room-name').value = '';
      document.getElementById('room-description').value = '';
      // Reload rooms and select new room
      await Chat.loadInitialData();
      Chat.selectTarget('room', res.data.id, res.data.name, null);
    } else {
      this.showToast('Failed to Create Room', res.message, 'warning');
    }
  },

  showToast(title, message, type = 'info', duration = 4000) {
    const container = document.getElementById('toast-container');
    if (!container) return;

    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;

    let icon = 'ℹ️';
    if (type === 'success') icon = '✅';
    if (type === 'warning') icon = '⚠️';
    if (type === 'conflict') icon = '⚡';

    toast.innerHTML = `
      <div class="toast-icon">${icon}</div>
      <div class="toast-content">
        <div class="toast-title">${title}</div>
        <div class="toast-msg">${message}</div>
      </div>
    `;

    container.appendChild(toast);

    setTimeout(() => {
      toast.style.opacity = '0';
      toast.style.transform = 'translateX(40px)';
      setTimeout(() => toast.remove(), 300);
    }, duration);
  }
};

// Initialize App when DOM is loaded
document.addEventListener('DOMContentLoaded', () => {
  App.init();
});
