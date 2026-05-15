<template>
  <div class="app-container">
    <!-- 登录/注册页面 - 无系统边框 -->
    <router-view v-if="isAuthPage" />
    
    <!-- 其他页面 - 有系统边框 -->
    <template v-else>
      <header class="layout-header">
        <div class="header-left">
          <button class="menu-btn" @click="toggleSidebar">
            <Menu :size="16" />
          </button>
          <div class="logo">
            <TrendingUp :size="18" class="text-blue" />
            <span class="logo-text">股票策略系统</span>
          </div>
        </div>
        <div class="header-center">
          <div class="search-container">
            <div class="search-box" :class="{ 'search-box-focused': showResults }">
              <Search :size="14" />
              <input 
                type="text" 
                v-model="searchQuery" 
                placeholder="搜索股票、页面..."
                @input="handleSearch"
                @focus="handleSearch"
                @keydown.enter="goToFirstResult"
                @keydown.down.prevent="selectNext"
                @keydown.up.prevent="selectPrev"
                @keydown.escape="closeSearch"
              />
              <button v-if="searchQuery" class="search-clear" @click="clearSearch">
                <X :size="12" />
              </button>
            </div>
            <div v-if="showResults && searchResults.length > 0" class="search-dropdown">
              <div 
                v-for="(result, index) in searchResults" 
                :key="result.type + result.id"
                :class="['search-result-item', { 'search-result-selected': selectedIndex === index }]"
                @click="goToResult(result)"
                @mouseenter="selectedIndex = index"
              >
                <div class="result-icon">
                  <component :is="result.icon" :size="14" />
                </div>
                <div class="result-content">
                  <div class="result-title">{{ result.title }}</div>
                  <div class="result-subtitle">{{ result.subtitle }}</div>
                </div>
                <div class="result-type">{{ result.typeLabel }}</div>
              </div>
            </div>
            <div v-if="showResults && searchQuery && searchResults.length === 0" class="search-dropdown">
              <div class="search-no-results">未找到相关结果</div>
            </div>
          </div>
        </div>
        <div class="header-right">
          <div class="user-info" v-if="currentUser">
            <span class="user-name">{{ currentUser }}</span>
          </div>
          
          <!-- 消息提示 -->
          <div class="notification-wrapper">
            <button class="header-btn notification-btn" @click="showNotifications = !showNotifications" title="消息通知">
              <Bell :size="16" />
              <span v-if="unreadCount > 0" class="notification-badge">{{ unreadCount }}</span>
            </button>
            <div v-if="showNotifications" class="notification-dropdown">
              <div class="notification-header">
                <span>消息通知</span>
                <div class="notification-actions" v-if="notifications.length > 0">
                  <button class="notification-action-btn" @click="markAllAsRead" title="全部已读">全部已读</button>
                  <button class="notification-action-btn" @click="clearAllNotifications" title="清空">清空</button>
                </div>
              </div>
              <div v-if="notifications.length === 0" class="notification-empty">暂无消息</div>
              <div v-else class="notification-list">
                <div
                  v-for="(notif, index) in notifications"
                  :key="index"
                  class="notification-item"
                  :class="{ 'notification-unread': !notif.read }"
                  @mouseenter="markAsReadOnHover(index)"
                  @click="handleNotificationClick(index)"
                >
                  <div class="notification-icon">
                    <CheckCircle :size="16" v-if="notif.type === 'success'" />
                    <AlertCircle :size="16" v-else-if="notif.type === 'warning'" />
                    <Info :size="16" v-else />
                  </div>
                  <div class="notification-content">
                    <div class="notification-title">{{ notif.title }}</div>
                    <div class="notification-text">{{ notif.text }}</div>
                    <div class="notification-time">{{ notif.time }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 设置菜单 -->
          <div class="settings-wrapper">
            <button class="header-btn settings-btn" @click="showSettings = !showSettings" title="设置">
              <Settings :size="16" />
            </button>
            <div v-if="showSettings" class="settings-dropdown">
              <div class="settings-header">账号设置</div>
              
              <div class="settings-item" @click="openChangePasswordModal">
                <Key :size="16" />
                <span>修改密码</span>
              </div>
              
              <div class="settings-item" @click="openProfileModal">
                <User :size="16" />
                <span>账号信息</span>
              </div>
              
              <div class="settings-item" @click="openThemeModal">
                <Sun :size="16" />
                <span>主题设置</span>
              </div>
              
              <div class="settings-divider"></div>
              
              <div class="settings-item settings-danger" @click="handleLogout">
                <LogOut :size="16" />
                <span>退出登录</span>
              </div>
            </div>
          </div>
        </div>
      </header>
      
      <div class="layout-body">
        <aside :class="['layout-sidebar', { 'sidebar-hidden': !sidebarOpen }]">
          <nav class="sidebar-nav">
            <div class="nav-section">
              <div class="nav-section-title">股票分析</div>
              <router-link 
                v-for="item in navItems" 
                :key="item.name"
                :to="item.path"
                class="nav-item"
                :class="{ 'nav-item-active': $route.name === item.name }"
              >
                <component :is="item.icon" :size="16" />
                <span>{{ item.label }}</span>
              </router-link>
            </div>
            
            <div class="nav-section">
              <div class="nav-section-title">关注列表</div>
              <div class="watchlist-items">
                <div 
                  v-for="stock in watchlist" 
                  :key="stock.symbol" 
                  class="watchlist-item"
                  @click="selectStock(stock.symbol)"
                >
                  <span class="watchlist-symbol">{{ stock.symbol }}</span>
                  <span class="watchlist-price-value">${{ stock.price.toFixed(2) }}</span>
                  <span :class="['watchlist-change', stock.change > 0 ? 'text-success' : 'text-danger']">
                    {{ stock.change > 0 ? '+' : '' }}{{ stock.change.toFixed(2) }}%
                  </span>
                </div>
              </div>
            </div>
          </nav>
        </aside>
        
        <main class="layout-main">
          <div class="tabs-bar">
            <div
              v-for="tab in tabs"
              :key="tab.id"
              class="tab-item"
              :class="{ 'tab-active': activeTab === tab.id }"
              @click="switchTab(tab)"
            >
              <span>{{ tab.name }}</span>
              <button v-if="tab.id !== 'dashboard'" class="tab-close" @click.stop="closeTab(tab.id)">
                <X :size="12" />
              </button>
            </div>
          </div>
          <div class="layout-content">
            <router-view />
          </div>
        </main>
      </div>
      
      <!-- 浮动聊天窗口 -->
      <div class="floating-chat" v-if="!isAuthPage">
        <button class="floating-chat-toggle" @click="showFloatingChat = !showFloatingChat">
          <MessageCircle :size="20" />
        </button>
        
        <div v-if="showFloatingChat" class="floating-chat-window">
          <div class="floating-chat-header">
            <span>智能助手</span>
            <div class="floating-chat-actions">
              <button class="floating-chat-clear" @click="clearFloatingChat" title="清空对话">
                <Trash2 :size="14" />
              </button>
              <button class="floating-chat-close" @click="showFloatingChat = false">
                <X :size="16" />
              </button>
            </div>
          </div>
          <div class="floating-chat-body">
            <div ref="floatingChatMessages" class="floating-chat-messages">
              <div v-if="chatMessages.length === 0" class="welcome-message">
                <p>您好！我是您的股票分析助手。</p>
              </div>
              
              <div 
                v-for="(message, index) in chatMessages" 
                :key="index"
                :class="['message-item', message.type]"
              >
                <div class="message-avatar">
                  <User v-if="message.type === 'user'" :size="16" />
                  <Bot v-else :size="16" />
                </div>
                <div class="message-content">
                  <div class="message-text">{{ message.text }}</div>
                  <div v-if="message.data" class="message-data">
                    <div v-if="message.data.type === 'stock'" class="mini-stock-card">
                      <div class="mini-stock-header">
                        <span class="mini-stock-symbol">{{ message.data.symbol }}</span>
                        <span :class="['mini-stock-change', message.data.change >= 0 ? 'text-success' : 'text-danger']">
                          {{ message.data.change >= 0 ? '+' : '' }}{{ message.data.change.toFixed(2) }}%
                        </span>
                      </div>
                      <div class="mini-stock-price">${{ message.data.price.toFixed(2) }}</div>
                      <div class="mini-stock-info">
                        <span>开 ${{ message.data.open?.toFixed(2) }}</span>
                        <span>量 {{ formatVolumeShort(message.data.volume) }}</span>
                      </div>
                    </div>
                    <div v-else-if="message.data.type === 'analysis'" class="mini-analysis-card">
                      <span class="mini-analysis-symbol">{{ message.data.symbol }}</span>
                      <span :class="['badge', 'badge-' + getRecommendationClass(message.data.recommendation)]">
                        {{ getRecommendationText(message.data.recommendation) }}
                      </span>
                      <span class="mini-confidence">{{ (message.data.confidence * 100).toFixed(0) }}%</span>
                    </div>
                    <div v-else-if="message.data.type === 'recommendation'" class="mini-rec-card">
                      <div v-for="(rec, i) in message.data.stocks.slice(0, 5)" :key="i" class="mini-rec-item">
                        <span class="mini-rec-symbol">{{ rec.symbol }}</span>
                        <span :class="['mini-rec-action', rec.action.toLowerCase()]">{{ rec.action }}</span>
                      </div>
                    </div>
                    <div v-else-if="message.data.type === 'investmentStrategy'" class="mini-strategy-card">
                      <div class="mini-strategy-content">{{ message.data.content }}</div>
                    </div>
                  </div>
                  <div class="message-time">{{ message.time }}</div>
                </div>
              </div>
              
              <div v-if="isTyping" class="typing-indicator">
                <Bot :size="16" />
                <span>正在分析...</span>
              </div>
            </div>
            <div class="floating-chat-input">
              <input 
                v-model="floatingInputMessage" 
                type="text" 
                placeholder="输入问题..."
                @keyup.enter="sendFloatingMessage"
              />
              <button class="btn btn-primary btn-small" @click="sendFloatingMessage">
                <Send :size="12" />
              </button>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 修改密码模态框 -->
      <div v-if="showChangePasswordModal" class="modal-overlay" @click="closeChangePasswordModal">
        <div class="modal" @click.stop>
          <div class="modal-header">
            <h3>修改密码</h3>
            <button class="modal-close" @click="closeChangePasswordModal">
              <X :size="18" />
            </button>
          </div>
          <div class="modal-body">
            <div v-if="passwordError" class="error-message">{{ passwordError }}</div>
            <div class="form-group">
              <label>当前密码</label>
              <input type="password" v-model="changePasswordForm.oldPassword" placeholder="请输入当前密码" />
            </div>
            <div class="form-group">
              <label>新密码</label>
              <input type="password" v-model="changePasswordForm.newPassword" placeholder="请输入新密码" />
            </div>
            <div class="form-group">
              <label>确认新密码</label>
              <input type="password" v-model="changePasswordForm.confirmPassword" placeholder="请确认新密码" />
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-secondary" @click="closeChangePasswordModal">取消</button>
            <button class="btn btn-primary" @click="savePassword">保存</button>
          </div>
        </div>
      </div>
      
      <!-- 账号信息模态框 -->
      <div v-if="showProfileModal" class="modal-overlay" @click="closeProfileModal">
        <div class="modal" @click.stop>
          <div class="modal-header">
            <h3>账号信息</h3>
            <button class="modal-close" @click="closeProfileModal">
              <X :size="18" />
            </button>
          </div>
          <div class="modal-body">
            <div class="profile-info">
              <div class="profile-item">
                <span class="profile-label">用户名</span>
                <span class="profile-value">{{ userInfo.username || currentUser }}</span>
              </div>
              <div class="profile-item">
                <span class="profile-label">邮箱</span>
                <div v-if="!isEditingEmail" class="profile-email">
                  <span class="profile-value">{{ userInfo.email || '未设置' }}</span>
                  <button class="btn-link" @click="startEditingEmail">修改</button>
                </div>
                <div v-else class="profile-email-edit">
                  <input
                    v-model="newEmail"
                    type="email"
                    placeholder="输入新邮箱"
                    class="email-input"
                  />
                  <button class="btn btn-primary btn-small" @click="saveEmail">保存</button>
                  <button class="btn btn-secondary btn-small" @click="cancelEditingEmail">取消</button>
                </div>
              </div>
              <div class="profile-item">
                <span class="profile-label">角色</span>
                <span class="profile-value">{{ userInfo.role || 'USER' }}</span>
              </div>
              <div class="profile-item">
                <span class="profile-label">注册时间</span>
                <span class="profile-value">{{ userInfo.createdAt ? formatDate(userInfo.createdAt) : '未知' }}</span>
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-primary" @click="closeProfileModal">关闭</button>
          </div>
        </div>
      </div>
      
      <!-- 主题设置模态框 -->
      <div v-if="showThemeModal" class="modal-overlay" @click="closeThemeModal">
        <div class="modal" @click.stop>
          <div class="modal-header">
            <h3>主题设置</h3>
            <button class="modal-close" @click="closeThemeModal">
              <X :size="18" />
            </button>
          </div>
          <div class="modal-body">
            <div class="theme-options">
              <div 
                v-for="theme in themes" 
                :key="theme.id"
                class="theme-option"
                :class="{ 'theme-option-active': currentTheme === theme.id }"
                @click="selectTheme(theme.id)"
              >
                <div class="theme-preview" :style="{ background: theme.bg }"></div>
                <span>{{ theme.name }}</span>
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-primary" @click="closeThemeModal">关闭</button>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, markRaw, computed, onMounted, onUnmounted, nextTick, watch, provide } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { Menu, Search, Bell, Settings, TrendingUp, LayoutDashboard, BarChart2, BookOpen, FileText, MessageCircle, X, Star, LogOut, Key, User, Sun, CheckCircle, AlertCircle, Info, Bot, Send, Trash2 } from 'lucide-vue-next';
import { stockApi, apiClient, authApi, chatApi, notificationApi, watchlistApi } from './services/api';
import { useChat } from './composables/useChat';

const router = useRouter();
const route = useRoute();
const sidebarOpen = ref(true);
const activeTab = ref('dashboard');
const searchQuery = ref('');
const searchResults = ref([]);
const showResults = ref(false);
const selectedIndex = ref(0);
const currentUser = ref(localStorage.getItem('username') || '');

// 通知相关
const showNotifications = ref(false);
const notifications = ref([]);
const unreadCount = ref(0);

// 设置相关
const showSettings = ref(false);

// 浮动聊天相关
const showFloatingChat = ref(false);
const floatingInputMessage = ref('');
const floatingChatMessages = ref(null);

const {
  messages: chatMessages,
  isTyping,
  sendMessage: sendChatMessage,
  clearMessages,
  loadMessages: loadChatMessages,
  formatVolume,
  getRecommendationClass,
  getRecommendationText,
  loadAvailableSymbols
} = useChat();

const formatVolumeShort = (volume) => {
  if (!volume) return 'N/A';
  if (volume >= 1000000) return (volume / 1000000).toFixed(1) + 'M';
  if (volume >= 1000) return (volume / 1000).toFixed(1) + 'K';
  return volume.toString();
};

// 提供共享的消息状态给子组件
provide('chatMessages', chatMessages);

// 模态框相关
const showChangePasswordModal = ref(false);
const showProfileModal = ref(false);
const showThemeModal = ref(false);

// 用户信息
const userInfo = ref({
  username: '',
  email: '',
  role: '',
  createdAt: ''
});

// 邮箱编辑
const isEditingEmail = ref(false);
const newEmail = ref('');

// 修改密码表单
const changePasswordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
});

const passwordError = ref('');

// 主题设置
const currentTheme = ref('dark');
const themes = [
  { id: 'dark', name: '深色主题', bg: 'linear-gradient(135deg, #0d0d0d 0%, #1a1a1a 100%)' },
  { id: 'light', name: '浅色主题', bg: 'linear-gradient(135deg, #f5f7fa 0%, #e4e8eb 100%)' }
];

const themeColors = {
  dark: {
    '--bg-primary': '#000000',
    '--bg-secondary': '#0d0d0d',
    '--bg-tertiary': '#1a1a1a',
    '--bg-hover': '#262626',
    '--bg-card': '#111111',
    '--text-primary': '#ffffff',
    '--text-secondary': '#b3b3b3',
    '--text-muted': '#666666',
    '--border-color': '#262626',
    '--border-subtle': '#333333',
    '--accent-gold': '#d4af37',
    '--accent-gold-light': '#f4cf67',
    '--accent-gold-dark': '#aa8c2c',
    '--accent-green': '#10b981',
    '--accent-green-light': '#34d399',
    '--accent-red': '#ef4444',
    '--accent-red-light': '#f87171',
    '--accent-cyan': '#06b6d4'
  },
  light: {
    '--bg-primary': '#f8fafc',
    '--bg-secondary': '#ffffff',
    '--bg-tertiary': '#f1f5f9',
    '--bg-hover': '#e2e8f0',
    '--bg-card': '#ffffff',
    '--text-primary': '#0f172a',
    '--text-secondary': '#334155',
    '--text-muted': '#64748b',
    '--border-color': '#e2e8f0',
    '--border-subtle': '#f1f5f9',
    '--accent-gold': '#60a5fa',
    '--accent-gold-light': '#93c5fd',
    '--accent-gold-dark': '#3b82f6',
    '--accent-green': '#10b981',
    '--accent-green-light': '#34d399',
    '--accent-red': '#ef4444',
    '--accent-red-light': '#f87171',
    '--accent-cyan': '#06b6d4'
  }
};

const applyTheme = (themeId) => {
   const theme = themeColors[themeId] || themeColors.dark;
   const root = document.documentElement;
   Object.entries(theme).forEach(([key, value]) => {
     root.style.setProperty(key, value);
   });
   
   if (themeId === 'light') {
     document.body.classList.add('light-theme');
   } else {
     document.body.classList.remove('light-theme');
   }
 };

const isAuthPage = computed(() => {
  return route.name === 'Login' || route.name === 'Register';
});

// 添加通知
const addNotification = (title, text, type = 'info', path = null) => {
  const now = new Date();
  const time = now.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
  notifications.value.unshift({
    title,
    text,
    type,
    time,
    read: false,
    path
  });
  unreadCount.value++;
  notificationApi.createNotification(title, text, type).catch(e => console.error('Save notification failed:', e));
};

const loadNotifications = async () => {
  try {
    const response = await notificationApi.getNotifications();
    if (response.data && response.data.data) {
      notifications.value = response.data.data.map(n => ({
        title: n.title,
        text: n.text,
        type: n.type,
        time: n.createdAt ? new Date(n.createdAt).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : '',
        read: n.isRead || false,
        path: null,
        id: n.id
      }));
    }
  } catch (e) {
    console.error('Load notifications failed:', e);
  }
  try {
    const response = await notificationApi.getUnreadCount();
    if (response.data && response.data.data !== undefined) {
      unreadCount.value = response.data.data;
    }
  } catch (e) {
    console.error('Load unread count failed:', e);
  }
};

// 处理通知点击
const handleNotificationClick = (index) => {
  const notif = notifications.value[index];

  if (!notif.read) {
    notif.read = true;
    unreadCount.value = Math.max(0, unreadCount.value - 1);
  }

  if (notif.path) {
    router.push(notif.path);
  }

  showNotifications.value = false;
};

// 标记为已读
const markAsRead = (index) => {
  if (!notifications.value[index].read) {
    notifications.value[index].read = true;
    unreadCount.value = Math.max(0, unreadCount.value - 1);
    const id = notifications.value[index].id;
    if (id) {
      notificationApi.markAsRead(id).catch(e => console.error('Mark read failed:', e));
    }
  }
};

// 悬停标记为已读
const markAsReadOnHover = (index) => {
  if (!notifications.value[index].read) {
    notifications.value[index].read = true;
    unreadCount.value = Math.max(0, unreadCount.value - 1);
  }
};

// 全部标记为已读
const markAllAsRead = () => {
  notifications.value.forEach(notif => {
    notif.read = true;
  });
  unreadCount.value = 0;
  notificationApi.markAllAsRead().catch(e => console.error('Mark all read failed:', e));
};

// 清空所有通知
const clearAllNotifications = () => {
  notifications.value = [];
  unreadCount.value = 0;
  notificationApi.clearAll().catch(e => console.error('Clear notifications failed:', e));
};

// 处理退出登录
const handleLogout = () => {
  localStorage.removeItem('token');
  localStorage.removeItem('username');
  localStorage.removeItem('role');
  currentUser.value = '';
  router.push('/login');
};

// 修改密码相关
const openChangePasswordModal = () => {
  showSettings.value = false;
  showChangePasswordModal.value = true;
};

const closeChangePasswordModal = () => {
  showChangePasswordModal.value = false;
  changePasswordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' };
  passwordError.value = '';
};

const savePassword = async () => {
  passwordError.value = '';
  if (!changePasswordForm.value.oldPassword || !changePasswordForm.value.newPassword || !changePasswordForm.value.confirmPassword) {
    passwordError.value = '请填写完整信息';
    return;
  }
  if (changePasswordForm.value.newPassword !== changePasswordForm.value.confirmPassword) {
    passwordError.value = '两次密码不一致';
    return;
  }
  if (changePasswordForm.value.oldPassword === changePasswordForm.value.newPassword) {
    passwordError.value = '新旧密码不能一致';
    return;
  }
  
  try {
    await authApi.changePassword(changePasswordForm.value.oldPassword, changePasswordForm.value.newPassword);
    closeChangePasswordModal();
    addNotification('成功', '密码修改成功，即将退出重新登录', 'success');
    setTimeout(() => {
      handleLogout();
    }, 1500);
  } catch (error) {
    const msg = error.response?.data?.message || '密码修改失败';
    passwordError.value = msg;
    addNotification('错误', msg, 'warning');
  }
};

// 账号信息相关
const openProfileModal = async () => {
  showSettings.value = false;
  showProfileModal.value = true;

  try {
    const response = await authApi.getUserInfo();
    if (response.data && response.data.data) {
      userInfo.value = response.data.data;
    }
  } catch (error) {
    console.error('获取用户信息失败:', error);
    addNotification('错误', '获取用户信息失败', 'warning');
  }
};

const closeProfileModal = () => {
  showProfileModal.value = false;
  isEditingEmail.value = false;
  newEmail.value = '';
};

const startEditingEmail = () => {
  newEmail.value = userInfo.value.email || '';
  isEditingEmail.value = true;
};

const cancelEditingEmail = () => {
  isEditingEmail.value = false;
  newEmail.value = '';
};

const saveEmail = async () => {
  if (!newEmail.value.trim()) {
    addNotification('错误', '请输入邮箱地址', 'warning');
    return;
  }

  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  if (!emailRegex.test(newEmail.value)) {
    addNotification('错误', '请输入有效的邮箱地址', 'warning');
    return;
  }

  try {
    const response = await authApi.updateEmail(newEmail.value);
    if (response.data && response.data.success) {
      userInfo.value.email = newEmail.value;
      isEditingEmail.value = false;
      addNotification('成功', '邮箱更新成功', 'success');
    } else {
      addNotification('错误', response.data?.message || '邮箱更新失败', 'warning');
    }
  } catch (error) {
    console.error('更新邮箱失败:', error);
    addNotification('错误', error.response?.data?.message || '邮箱更新失败', 'warning');
  }
};

const formatDate = (dateString) => {
  if (!dateString) return '未知';
  const date = new Date(dateString);
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  });
};

// 主题设置相关
const openThemeModal = () => {
  showSettings.value = false;
  showThemeModal.value = true;
};

const closeThemeModal = () => {
  showThemeModal.value = false;
};

const selectTheme = (themeId) => {
  currentTheme.value = themeId;
  localStorage.setItem('theme', themeId);
  applyTheme(themeId);
  addNotification('成功', '主题已切换', 'success');
};

// 浮动聊天相关
const sendFloatingMessage = async () => {
  if (!floatingInputMessage.value.trim()) return;

  const message = floatingInputMessage.value.trim();
  floatingInputMessage.value = '';
  await sendChatMessage(message);
  scrollFloatingChat();
  addNotification('智能助手', '问题已成功回复', 'success', '/chat');
};

const scrollFloatingChat = () => {
  nextTick(() => {
    if (floatingChatMessages.value) {
      floatingChatMessages.value.scrollTop = floatingChatMessages.value.scrollHeight;
    }
  });
};

const clearFloatingChat = () => {
  clearMessages();
};

const navItems = [
  { name: 'Dashboard', path: '/', label: '仪表盘', icon: markRaw(LayoutDashboard) },
  { name: 'StockAnalysis', path: '/analysis', label: '股票分析', icon: markRaw(BarChart2) },
  { name: 'Watchlist', path: '/watchlist', label: '关注列表', icon: markRaw(Star) },
  { name: 'StrategyManagement', path: '/strategies', label: '策略管理', icon: markRaw(BookOpen) },
  { name: 'PredictionResults', path: '/predictions', label: '预测结果', icon: markRaw(FileText) },
  { name: 'ChatView', path: '/chat', label: '智能助手', icon: markRaw(MessageCircle) }
];

const watchlist = ref([]);

const loadWatchlist = async () => {
  try {
    const response = await watchlistApi.getWatchlist();
    if (response.data && response.data.data && response.data.data.length > 0) {
      const items = response.data.data;
      const enriched = [];
      for (const item of items) {
        try {
          const stockResp = await stockApi.getStockData(item.symbol);
          if (stockResp.data && stockResp.data.length > 0) {
            const latest = stockResp.data[0];
            let change = 0;
            if (stockResp.data.length > 1) {
              change = ((latest.close - stockResp.data[1].close) / stockResp.data[1].close) * 100;
            }
            enriched.push({
              symbol: item.symbol,
              price: Math.round(latest.close * 100) / 100,
              change: Math.round(change * 100) / 100
            });
          } else {
            enriched.push({ symbol: item.symbol, price: 0, change: 0 });
          }
        } catch (e) {
          enriched.push({ symbol: item.symbol, price: 0, change: 0 });
        }
      }
      watchlist.value = enriched;
    } else {
      watchlist.value = [];
    }
  } catch (e) {
    console.error('Failed to load watchlist:', e);
    watchlist.value = [];
  }
};

const tabs = ref([
  { id: 'dashboard', name: '仪表盘', path: '/' }
]);

const tabPaths = {
  'dashboard': '/',
  'watchlist': '/watchlist',
  'analysis': '/analysis',
  'strategies': '/strategies',
  'predictions': '/predictions',
  'chat': '/chat'
};

const stockSymbols = ref(['AAPL', 'GOOGL', 'MSFT', 'AMZN', 'TSLA', 'META', 'NVDA', 'JPM', 'V', 'JNJ', 'WMT', 'PG', 'MA', 'DIS', 'NFLX', 'BABA', 'TCEHY', 'PDD', 'JD', 'BIDU', 'AMD', 'INTC', 'CSCO', 'ORCL', 'IBM', 'KO', 'PEP', 'MCD', 'SBUX', 'CMG']);

const searchIndex = computed(() => {
  const items = [];
  navItems.forEach(item => {
    items.push({
      type: 'page',
      id: item.name,
      title: item.label,
      subtitle: item.path,
      path: item.path,
      icon: item.icon,
      typeLabel: '页面'
    });
  });
  stockSymbols.value.forEach(symbol => {
    items.push({
      type: 'stock',
      id: symbol,
      title: symbol,
      subtitle: '股票数据',
      path: '/analysis',
      query: symbol,
      icon: markRaw(TrendingUp),
      typeLabel: '股票'
    });
  });
  return items;
});

const fuzzyMatch = (text, query) => {
  if (!text || !query) return false;
  text = text.toLowerCase();
  query = query.toLowerCase();
  if (text.includes(query)) return true;
  for (let i = 0; i < query.length; i++) {
    let charIndex = text.indexOf(query[i]);
    if (charIndex === -1) {
      let similarChars = {
        'a': ['@', '4'],
        'i': ['1', 'l', '!'],
        'o': ['0'],
        's': ['5', '$'],
        'e': ['3'],
        'l': ['1', 'i'],
        'g': ['9', 'q'],
        'b': ['8'],
        't': ['7', '+'],
        'z': ['2']
      };
      let matches = similarChars[query[i]] || [];
      let found = false;
      for (const match of matches) {
        if (text.includes(match)) {
          found = true;
          break;
        }
      }
      if (!found) return false;
    }
  }
  return true;
};

const handleSearch = () => {
  if (!searchQuery.value.trim()) {
    searchResults.value = [];
    showResults.value = false;
    return;
  }
  const query = searchQuery.value.trim().toUpperCase();
  const results = searchIndex.value.filter(item => {
    if (item.type === 'stock') {
      return item.id.toUpperCase().includes(query);
    }
    return fuzzyMatch(item.title, query) || fuzzyMatch(item.subtitle, query);
  });
  searchResults.value = results.slice(0, 10);
  selectedIndex.value = 0;
  showResults.value = true;
};

const goToResult = (result) => {
  if (result.type === 'stock') {
    router.push({ path: result.path, query: { symbol: result.query || result.id } });
  } else {
    router.push(result.path);
  }
  closeSearch();
};

const goToFirstResult = () => {
  if (searchResults.value.length > 0) {
    goToResult(searchResults.value[selectedIndex.value]);
  }
};

const selectNext = () => {
  if (selectedIndex.value < searchResults.value.length - 1) {
    selectedIndex.value++;
  }
};

const selectPrev = () => {
  if (selectedIndex.value > 0) {
    selectedIndex.value--;
  }
};

const clearSearch = () => {
  searchQuery.value = '';
  searchResults.value = [];
  showResults.value = false;
};

const closeSearch = () => {
  showResults.value = false;
};

const handleClickOutside = (e) => {
  if (!e.target.closest('.search-container')) {
    closeSearch();
  }
  if (!e.target.closest('.notification-wrapper')) {
    showNotifications.value = false;
  }
  if (!e.target.closest('.settings-wrapper')) {
    showSettings.value = false;
  }
};

const toggleSidebar = () => {
  sidebarOpen.value = !sidebarOpen.value;
};

const selectStock = (symbol) => {
  const currentPath = route.path;
  if (currentPath === '/analysis') {
    if (route.query.symbol === symbol) {
      router.replace({ path: '/', query: {} });
      setTimeout(() => {
        router.push({ path: '/analysis', query: { symbol, refresh: Date.now() } });
      }, 100);
    } else {
      router.push({ path: '/analysis', query: { symbol, refresh: Date.now() } });
    }
  } else {
    router.push({ path: '/analysis', query: { symbol, refresh: Date.now() } });
  }
};

const switchTab = (tab) => {
  activeTab.value = tab.id;
  if (tabPaths[tab.id]) {
    router.push(tabPaths[tab.id]);
  }
};

const closeTab = (tabId) => {
  const index = tabs.value.findIndex(t => t.id === tabId);
  if (index > 0) {
    tabs.value.splice(index, 1);
    if (activeTab.value === tabId) {
      const newActiveTab = tabs.value[tabs.value.length - 1] || tabs.value[0];
      if (newActiveTab) {
        activeTab.value = newActiveTab.id;
        router.push(newActiveTab.path);
      }
    }
  }
};

onMounted(async () => {
  const savedTheme = localStorage.getItem('theme') || 'dark';
  currentTheme.value = savedTheme;
  applyTheme(savedTheme);

  loadChatMessages();
  loadWatchlist();
  loadNotifications();

  document.addEventListener('click', handleClickOutside);
  try {
    const response = await stockApi.getAllSymbols();
    if (response.data && response.data.length > 0) {
      stockSymbols.value = response.data;
    }
  } catch (error) {
    console.error('获取股票列表失败:', error);
  }
  
  // 添加消息同步监听
    window.addEventListener('chatMessagesUpdated', () => {
      loadChatMessages();
    });
    
    // 添加关注列表同步监听
    window.addEventListener('watchlistUpdated', () => {
      loadWatchlist();
    });
    
    // 监听localStorage变化（用于跨窗口同步）
    window.addEventListener('storage', (e) => {
      if (e.key === 'chatMessages') {
        loadChatMessages();
      }
    });
});

watch(() => route.name, (newRouteName, prevRouteName) => {
  const routeToTab = {
    'Dashboard': { id: 'dashboard', name: '仪表盘', path: '/' },
    'StockAnalysis': { id: 'analysis', name: '股票分析', path: '/analysis' },
    'Watchlist': { id: 'watchlist', name: '关注列表', path: '/watchlist' },
    'StrategyManagement': { id: 'strategies', name: '策略管理', path: '/strategies' },
    'PredictionResults': { id: 'predictions', name: '预测结果', path: '/predictions' },
    'ChatView': { id: 'chat', name: '智能助手', path: '/chat' }
  };

  const tabInfo = routeToTab[newRouteName];
  if (tabInfo && !tabs.value.find(t => t.id === tabInfo.id)) {
    tabs.value.push(tabInfo);
  }

  if (tabInfo) {
    activeTab.value = tabInfo.id;
  }
  
  if (newRouteName === 'Watchlist') {
    loadWatchlist();
  }
  
  if (prevRouteName === 'Watchlist') {
    loadWatchlist();
  }
}, { immediate: true });

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside);
});
</script>

<style scoped>
.app-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: var(--bg-primary);
  position: relative;
}

.app-container:has(> :first-child:not(.layout-header)) {
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 100%);
}

.layout-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 12px;
  border-bottom: 1px solid var(--border-color);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.menu-btn {
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.menu-btn:hover {
  background-color: var(--bg-hover);
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
}

.logo-text {
  font-size: 13px;
  font-weight: 600;
}

.header-center {
  flex: 1;
  display: flex;
  justify-content: center;
}

.search-box {
  display: flex;
  align-items: center;
  background-color: var(--bg-tertiary);
  border-radius: 4px;
  padding: 4px 10px;
  width: 300px;
  gap: 8px;
}

.search-box input {
  flex: 1;
  background: none;
  border: none;
  outline: none;
  padding: 0;
}

.header-right {
  display: flex;
  gap: 4px;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 12px;
  background-color: var(--bg-tertiary);
  border-radius: 6px;
}

.user-name {
  font-size: 13px;
  color: var(--text-primary);
}

.header-btn {
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  padding: 6px;
  border-radius: 4px;
  transition: background-color 0.2s;
  position: relative;
}

.header-btn:hover {
  background-color: var(--bg-hover);
}

.notification-badge {
  position: absolute;
  top: 0;
  right: 0;
  background-color: var(--accent-red);
  color: white;
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 10px;
  min-width: 16px;
  text-align: center;
}

.notification-wrapper,
.settings-wrapper {
  position: relative;
}

.notification-dropdown,
.settings-dropdown {
  position: absolute;
  top: 100%;
  right: 0;
  margin-top: 4px;
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.3);
  width: 280px;
  max-height: 400px;
  overflow: hidden;
  z-index: 1000;
}

.notification-header,
.settings-header {
  padding: 12px 16px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  border-bottom: 1px solid var(--border-color);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notification-actions {
  display: flex;
  gap: 8px;
}

.notification-action-btn {
  background: rgba(212, 175, 55, 0.12);
  border: 1px solid rgba(212, 175, 55, 0.35);
  color: var(--accent-gold);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  padding: 5px 12px;
  border-radius: 5px;
  transition: all 0.2s ease;
}

.notification-action-btn:hover {
  background-color: rgba(212, 175, 55, 0.25);
  border-color: rgba(212, 175, 55, 0.55);
  color: var(--accent-gold-light);
  box-shadow: 0 0 10px rgba(212, 175, 55, 0.2);
}

.light-theme .notification-action-btn {
  background: rgba(59, 130, 246, 0.12);
  border-color: rgba(59, 130, 246, 0.35);
  color: var(--accent-gold);
}

.light-theme .notification-action-btn:hover {
  background-color: rgba(59, 130, 246, 0.25);
  border-color: rgba(59, 130, 246, 0.55);
  color: var(--accent-gold-light);
  box-shadow: 0 0 10px rgba(59, 130, 246, 0.2);
}

.notification-empty {
  padding: 24px;
  text-align: center;
  color: var(--text-muted);
  font-size: 13px;
}

.notification-list {
  max-height: 340px;
  overflow-y: auto;
}

.notification-item {
  display: flex;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background-color 0.15s;
  border-bottom: 1px solid var(--border-color);
}

.notification-item:hover {
  background-color: var(--bg-hover);
}

.notification-unread {
  background-color: rgba(59, 130, 246, 0.05);
}

.notification-icon {
  flex-shrink: 0;
  margin-top: 2px;
}

.notification-icon svg {
  color: var(--text-secondary);
}

.notification-item.notification-unread .notification-icon svg {
  color: var(--accent-blue);
}

.notification-item .notification-icon svg {
  color: var(--text-muted);
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.notification-text {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.notification-time {
  font-size: 11px;
  color: var(--text-muted);
}

.settings-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background-color 0.15s;
  font-size: 13px;
  color: var(--text-primary);
}

.settings-item:hover {
  background-color: var(--bg-hover);
}

.settings-danger {
  color: var(--accent-red);
}

.settings-divider {
  height: 1px;
  background-color: var(--border-color);
  margin: 4px 0;
}

.layout-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.layout-sidebar {
  width: var(--sidebar-width);
  transition: width 0.3s;
  border-right: 1px solid var(--border-color);
}

.sidebar-hidden {
  width: 48px;
}

.sidebar-hidden .nav-section-title,
.sidebar-hidden .nav-item span,
.sidebar-hidden .watchlist-items {
  display: none;
}

.sidebar-nav {
  padding: 12px 0;
}

.nav-section {
  padding: 8px 0;
}

.nav-section-title {
  font-size: 11px;
  color: var(--text-muted);
  padding: 4px 16px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  color: var(--text-secondary);
  text-decoration: none;
  transition: background-color 0.2s;
}

.nav-item:hover {
  background-color: var(--bg-hover);
}

.nav-item-active {
  background-color: var(--bg-active);
  color: var(--text-primary);
}

.watchlist-items {
  padding: 0 8px;
  max-height: 200px;
  overflow-y: auto;
}

.watchlist-items::-webkit-scrollbar {
  width: 4px;
}

.watchlist-items::-webkit-scrollbar-track {
  background: var(--bg-tertiary);
  border-radius: 2px;
}

.watchlist-items::-webkit-scrollbar-thumb {
  background: var(--border-color);
  border-radius: 2px;
}

.watchlist-items::-webkit-scrollbar-thumb:hover {
  background: var(--text-muted);
}

.watchlist-item {
  display: grid;
  grid-template-columns: 60px 70px 60px;
  align-items: center;
  padding: 6px 8px;
  border-radius: 4px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.watchlist-item:hover {
  background-color: var(--bg-hover);
}

.watchlist-symbol {
  font-size: 12px;
  font-weight: 500;
}

.watchlist-price-value {
  font-size: 11px;
  text-align: right;
}

.watchlist-change {
  font-size: 11px;
  text-align: right;
}

.layout-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tabs-bar {
  display: flex;
  gap: 4px;
  padding: 4px 8px;
  background-color: var(--bg-secondary);
  border-bottom: 1px solid var(--border-color);
  overflow-x: auto;
}

.tab-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border-radius: 4px 4px 0 0;
  cursor: pointer;
  font-size: 12px;
  color: var(--text-secondary);
  background-color: transparent;
  transition: background-color 0.2s;
  white-space: nowrap;
}

.tab-item:hover {
  background-color: var(--bg-hover);
}

.tab-active {
  background-color: var(--bg-primary);
  color: var(--text-primary);
}

.tab-close {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 2px;
  border-radius: 2px;
  transition: color 0.2s;
}

.tab-close:hover {
  color: var(--text-primary);
}

.layout-content {
  flex: 1;
  overflow: auto;
}

.search-container {
  position: relative;
  width: 320px;
}

.search-box {
  display: flex;
  align-items: center;
  background-color: var(--bg-tertiary);
  border-radius: 4px;
  padding: 4px 10px;
  gap: 8px;
  transition: box-shadow 0.2s;
}

.search-box-focus, .search-box-focused {
  box-shadow: 0 0 0 1px var(--accent-blue);
}

.search-box input {
  flex: 1;
  background: none;
  border: none;
  outline: none;
  padding: 0;
}

.search-clear {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 2px;
  border-radius: 2px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.search-clear:hover {
  color: var(--text-primary);
}

.search-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  margin-top: 4px;
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
  max-height: 400px;
  overflow-y: auto;
  z-index: 1000;
}

.search-result-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  cursor: pointer;
  gap: 10px;
  transition: background-color 0.15s;
}

.search-result-item:hover,
.search-result-selected {
  background-color: var(--bg-hover);
}

.result-icon {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background-color: var(--bg-tertiary);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-secondary);
  flex-shrink: 0;
}

.result-content {
  flex: 1;
  min-width: 0;
}

.result-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
}

.result-subtitle {
  font-size: 11px;
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.result-type {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  background-color: var(--bg-tertiary);
  color: var(--text-muted);
  flex-shrink: 0;
}

.search-no-results {
  padding: 20px;
  text-align: center;
  color: var(--text-muted);
  font-size: 13px;
}

/* 浮动聊天窗口 */
.floating-chat {
  position: fixed;
  bottom: 24px;
  right: 24px;
  z-index: 999;
}

.floating-chat-toggle {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%);
  border: none;
  color: white;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 20px rgba(59, 130, 246, 0.5), 0 2px 8px rgba(0, 0, 0, 0.15);
  transition: transform 0.2s, box-shadow 0.2s;
}

.floating-chat-toggle:hover {
  transform: scale(1.1);
  box-shadow: 0 6px 20px rgba(59, 130, 246, 0.5);
}

.floating-chat-window {
  position: absolute;
  bottom: 72px;
  right: 0;
  width: 360px;
  background-color: var(--bg-secondary);
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.4);
  overflow: hidden;
  border: 1px solid var(--border-color);
}

.floating-chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background-color: var(--bg-tertiary);
  border-bottom: 1px solid var(--border-color);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.floating-chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid var(--border-color);
}

.floating-chat-header span:first-child {
  font-weight: 600;
  font-size: 14px;
}

.floating-chat-actions {
  display: flex;
  gap: 4px;
}

.floating-chat-close {
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.floating-chat-close:hover {
  background-color: var(--bg-hover);
}

.floating-chat-clear {
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.floating-chat-clear:hover {
  background-color: var(--bg-hover);
  color: #ef4444;
}

.floating-chat-body {
  display: flex;
  flex-direction: column;
  height: 400px;
}

.floating-chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

.welcome-message {
  text-align: center;
  padding: 24px 0;
  color: var(--text-secondary);
  font-size: 13px;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background-color: var(--bg-tertiary);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--text-secondary);
}

.message-item.user .message-avatar {
  background: linear-gradient(135deg, var(--accent-blue) 0%, var(--accent-purple) 100%);
  color: white;
}

.message-content {
  flex: 1;
  max-width: 75%;
}

.message-text {
  background-color: var(--bg-tertiary);
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 13px;
  color: var(--text-primary);
  word-wrap: break-word;
}

.message-item.user .message-text {
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%);
  color: #ffffff;
  font-weight: 500;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.2);
}

.message-time {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 4px;
}

.message-item.user .message-time {
  text-align: right;
}

.typing-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  font-size: 13px;
  color: var(--text-secondary);
}

.message-data {
  margin-top: 6px;
}

.mini-stock-card {
  background: var(--bg-primary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 8px 10px;
}

.mini-stock-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.mini-stock-symbol {
  font-weight: 600;
  font-size: 13px;
  color: var(--text-primary);
}

.mini-stock-change {
  font-size: 12px;
  font-weight: 500;
}

.mini-stock-price {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 4px 0;
}

.mini-stock-info {
  display: flex;
  gap: 12px;
  font-size: 11px;
  color: var(--text-muted);
}

.mini-analysis-card {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--bg-primary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 6px 10px;
}

.mini-analysis-symbol {
  font-weight: 600;
  font-size: 13px;
}

.mini-confidence {
  font-size: 12px;
  color: var(--text-muted);
  margin-left: auto;
}

.mini-rec-card {
  background: var(--bg-primary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 6px 10px;
}

.mini-rec-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 3px 0;
  font-size: 12px;
}

.mini-rec-symbol {
  font-weight: 600;
  min-width: 50px;
}

.mini-rec-action {
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
}

.mini-rec-action.buy { background: rgba(34,197,94,0.15); color: #22c55e; }
.mini-rec-action.sell { background: rgba(239,68,68,0.15); color: #ef4444; }
.mini-rec-action.hold { background: rgba(234,179,8,0.15); color: #eab308; }
.mini-rec-action.观望 { background: rgba(148,163,184,0.15); color: #94a3b8; }

.mini-strategy-card {
  background: var(--bg-primary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 8px 10px;
}

.mini-strategy-content {
  font-size: 12px;
  color: var(--text-secondary);
  white-space: pre-wrap;
  max-height: 120px;
  overflow-y: auto;
}

.floating-chat-input {
  display: flex;
  gap: 8px;
  padding: 12px 16px;
  border-top: 1px solid var(--border-color);
}

.floating-chat-input input {
  flex: 1;
  padding: 10px 14px;
  border: 1px solid var(--border-color);
  border-radius: 8px;
  background-color: var(--bg-primary);
  color: var(--text-primary);
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.floating-chat-input input::placeholder {
  color: var(--text-muted);
}

.floating-chat-input input:focus {
  border-color: var(--accent-blue);
}

.btn-small {
  padding: 10px 16px;
  font-size: 13px;
}

/* 模态框样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1001;
}

.modal {
  background-color: var(--bg-secondary);
  border-radius: 12px;
  width: 100%;
  max-width: 440px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.4);
  border: 1px solid var(--border-color);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border-color);
}

.modal-header h3 {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0;
}

.modal-close {
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.modal-close:hover {
  background-color: var(--bg-hover);
}

.modal-body {
  padding: 20px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 20px;
  border-top: 1px solid var(--border-color);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 16px;
}

.error-message {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid var(--accent-red);
  color: var(--accent-red);
  padding: 12px 16px;
  border-radius: 8px;
  margin-bottom: 16px;
  font-size: 14px;
  text-align: center;
}

.form-group label {
  font-size: 13px;
  color: var(--text-secondary);
}

.form-group input {
  padding: 10px 12px;
  border: 1px solid var(--border-color);
  border-radius: 6px;
  background-color: var(--bg-primary);
  color: var(--text-primary);
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.form-group input:focus {
  border-color: var(--accent-blue);
}

.profile-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.profile-item {
  display: flex;
  justify-content: space-between;
  padding: 12px;
  background-color: var(--bg-tertiary);
  border-radius: 6px;
}

.profile-label {
  font-size: 13px;
  color: var(--text-secondary);
}

.profile-value {
  font-size: 13px;
  color: var(--text-primary);
  font-weight: 500;
}

.theme-options {
  display: flex;
  gap: 12px;
}

.theme-option {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
  padding: 12px;
  border: 2px solid var(--border-color);
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s;
}

.theme-option:hover {
  border-color: var(--accent-blue);
}

.theme-option-active {
  border-color: var(--accent-blue);
  background-color: rgba(59, 130, 246, 0.1);
}

.theme-preview {
  width: 100%;
  height: 60px;
  border-radius: 4px;
}

.theme-option span {
  font-size: 12px;
  color: var(--text-primary);
}
</style>
