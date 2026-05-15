import { createRouter, createWebHistory } from 'vue-router'
import Dashboard from '../views/Dashboard.vue'
import StockAnalysis from '../views/StockAnalysis.vue'
import StrategyManagement from '../views/StrategyManagement.vue'
import PredictionResults from '../views/PredictionResults.vue'
import ChatView from '../views/ChatView.vue'
import WatchlistView from '../views/WatchlistView.vue'
import AddStockView from '../views/AddStockView.vue'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'

const routes = [
  {
    path: '/',
    name: 'Dashboard',
    component: Dashboard,
    meta: { requiresAuth: true }
  },
  {
    path: '/analysis',
    name: 'StockAnalysis',
    component: StockAnalysis,
    meta: { requiresAuth: true }
  },
  {
    path: '/watchlist',
    name: 'Watchlist',
    component: WatchlistView,
    meta: { requiresAuth: true }
  },
  {
    path: '/watchlist/add',
    name: 'AddStock',
    component: AddStockView,
    meta: { requiresAuth: true }
  },
  {
    path: '/strategies',
    name: 'StrategyManagement',
    component: StrategyManagement,
    meta: { requiresAuth: true }
  },
  {
    path: '/predictions',
    name: 'PredictionResults',
    component: PredictionResults,
    meta: { requiresAuth: true }
  },
  {
    path: '/chat',
    name: 'ChatView',
    component: ChatView,
    meta: { requiresAuth: true }
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { guest: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: Register,
    meta: { guest: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token');
  const isAuthenticated = !!token;

  if (to.meta.requiresAuth && !isAuthenticated) {
    next({ name: 'Login' });
  } else if (to.meta.guest && isAuthenticated) {
    next({ name: 'Dashboard' });
  } else {
    next();
  }
});

export default router