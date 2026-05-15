import axios from 'axios';

const apiClient = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
});

apiClient.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`;
    }
    return config;
  },
  error => {
    return Promise.reject(error);
  }
);

apiClient.interceptors.response.use(
  response => response,
  error => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('username');
      localStorage.removeItem('role');
      window.location.href = '/login';
    }
    console.error('API Error:', error);
    return Promise.reject(error);
  }
);

export { apiClient };

export const authApi = {
  register: (data) => apiClient.post('/auth/register', data),
  login: (data) => apiClient.post('/auth/login', data),
  getCaptcha: () => apiClient.get('/auth/captcha'),
  getUserInfo: () => apiClient.get('/auth/userinfo'),
  updateEmail: (email) => apiClient.put('/auth/update-email', { email }),
  changePassword: (oldPassword, newPassword) => apiClient.put('/auth/change-password', { oldPassword, newPassword })
};

export const stockApi = {
  getAllSymbols: () => apiClient.get('/stocks/symbols'),
  getStockData: (symbol) => apiClient.get(`/stocks/${symbol}`),
  getStockDataByRange: (symbol, startDate, endDate) => 
    apiClient.get(`/stocks/${symbol}/range`, { params: { startDate, endDate } }),
  fetchRealData: (symbol, days) => 
    apiClient.post(`/stocks/${symbol}/fetch`, null, { params: { days } }),
  saveStockData: (data) => apiClient.post('/stocks', data)
};

export const strategyApi = {
  getAllStrategies: () => apiClient.get('/strategies'),
  getStrategyById: (id) => apiClient.get(`/strategies/${id}`),
  createStrategy: (strategy) => apiClient.post('/strategies', strategy),
  updateStrategy: (id, strategy) => apiClient.put(`/strategies/${id}`, strategy),
  deleteStrategy: (id) => apiClient.delete(`/strategies/${id}`)
};

export const predictionApi = {
  analyzeStock: (symbols) => apiClient.post('/predictions/analyze', symbols),
  runPrediction: (request) => apiClient.post('/predictions', request),
  getAllResults: () => apiClient.get('/predictions'),
  getResultsBySymbol: (symbol) => apiClient.get(`/predictions/${symbol}`),
  deleteAllPredictions: () => apiClient.delete('/predictions')
};

export const watchlistApi = {
  getWatchlist: () => apiClient.get('/watchlist'),
  addToWatchlist: (symbol) => apiClient.post(`/watchlist/${symbol}`),
  removeFromWatchlist: (symbol) => apiClient.delete(`/watchlist/${symbol}`),
  checkWatchlist: (symbol) => apiClient.get(`/watchlist/check/${symbol}`)
};

export const chatApi = {
  getMessages: () => apiClient.get('/chat/messages'),
  saveMessage: (type, text) => apiClient.post('/chat/messages', { type, text }),
  clearMessages: () => apiClient.delete('/chat/messages')
};

export const notificationApi = {
  getNotifications: () => apiClient.get('/notifications'),
  getUnreadCount: () => apiClient.get('/notifications/unread-count'),
  markAsRead: (id) => apiClient.put(`/notifications/${id}/read`),
  markAllAsRead: () => apiClient.put('/notifications/read-all'),
  clearAll: () => apiClient.delete('/notifications'),
  createNotification: (title, text, type) => apiClient.post('/notifications', { title, text, type })
};