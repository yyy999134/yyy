<template>
  <div class="add-stock-view">
    <div class="add-stock-header">
      <button class="btn btn-secondary" @click="goBack">
        <ArrowLeft :size="16" />
        返回
      </button>
      <h2>添加股票</h2>
    </div>
    
    <div class="search-section">
      <div class="search-box-large">
        <Search :size="20" />
        <input 
          v-model="searchQuery" 
          placeholder="输入股票代码或名称搜索..."
          @input="handleSearch"
          autofocus
        />
        <button v-if="searchQuery" class="clear-btn" @click="clearSearch">
          <X :size="16" />
        </button>
      </div>
    </div>
    
    <div v-if="searchQuery" class="search-results">
      <div v-if="searchResults.length > 0" class="results-list">
        <div 
          v-for="stock in searchResults" 
          :key="stock" 
          class="result-item"
          :class="{ 'result-added': isInWatchlist(stock) }"
          @click="isInWatchlist(stock) ? null : addStock(stock)"
        >
          <div class="result-info">
            <span class="result-symbol">{{ stock }}</span>
            <span v-if="isInWatchlist(stock)" class="result-status added">已关注</span>
            <span v-else class="result-status not-added">未关注</span>
          </div>
          <div v-if="!isInWatchlist(stock)" class="result-action">
            <Plus :size="16" />
            添加
          </div>
        </div>
      </div>
      <div v-else class="no-results">
        <AlertCircle :size="48" class="text-muted" />
        <p>未找到匹配的股票</p>
      </div>
    </div>
    
    <div v-else class="default-content">
      <div class="hot-stocks-section">
        <h3>热门股票</h3>
        <div class="hot-stocks-grid">
          <div 
            v-for="stock in hotStocks" 
            :key="stock.symbol" 
            class="hot-stock-card"
            :class="{ 'hot-stock-added': isInWatchlist(stock.symbol) }"
            @click="isInWatchlist(stock.symbol) ? null : addStock(stock.symbol)"
          >
            <div class="hot-stock-symbol">{{ stock.symbol }}</div>
            <div class="hot-stock-name">{{ stock.name }}</div>
            <div v-if="isInWatchlist(stock.symbol)" class="hot-stock-badge">已关注</div>
            <div v-else class="hot-stock-add">
              <Plus :size="14" />
            </div>
          </div>
        </div>
      </div>
      
      <div class="all-stocks-section">
        <h3>已关注股票</h3>
        <div v-if="watchlist.length > 0" class="all-stocks-list">
          <div 
            v-for="stock in watchlist" 
            :key="stock.symbol" 
            class="stock-row"
            @click="goToAnalysis(stock.symbol)"
          >
            <span class="stock-symbol">{{ stock.symbol }}</span>
            <span class="text-muted">${{ stock.price?.toFixed(2) }}</span>
            <span :class="['text-sm', stock.change >= 0 ? 'text-success' : 'text-danger']">
              {{ stock.change >= 0 ? '+' : '' }}{{ stock.change?.toFixed(2) }}%
            </span>
          </div>
        </div>
        <div v-else class="no-results">
          <p class="text-muted">暂无已关注的股票</p>
        </div>
      </div>
    </div>
    
    <div v-if="showSuccessToast" class="toast toast-success">
      <Check :size="16" />
      股票添加成功
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { Search, Plus, X, ArrowLeft, AlertCircle, Check } from 'lucide-vue-next';
import { stockApi, watchlistApi } from '../services/api';

const router = useRouter();
const searchQuery = ref('');
const searchResults = ref([]);
const allStocks = ref([]);
const watchlist = ref([]);
const hotStocks = [
  { symbol: 'AAPL', name: 'Apple Inc.' },
  { symbol: 'GOOGL', name: 'Alphabet Inc.' },
  { symbol: 'MSFT', name: 'Microsoft Corp.' },
  { symbol: 'AMZN', name: 'Amazon.com Inc.' },
  { symbol: 'TSLA', name: 'Tesla Inc.' },
  { symbol: 'NVDA', name: 'NVIDIA Corp.' },
  { symbol: 'META', name: 'Meta Platforms' },
  { symbol: 'JPM', name: 'JPMorgan Chase' },
  { symbol: 'V', name: 'Visa Inc.' },
  { symbol: 'JNJ', name: 'Johnson & Johnson' },
  { symbol: 'WMT', name: 'Walmart Inc.' },
  { symbol: 'PG', name: 'Procter & Gamble' }
];
const showSuccessToast = ref(false);

const loadWatchlist = async () => {
  try {
    const response = await watchlistApi.getWatchlist();
    if (response.data && response.data.data) {
      const items = response.data.data;
      watchlist.value = items.map(item => ({
        symbol: item.symbol,
        price: 0,
        change: 0,
        open: 0,
        volume: 0
      }));
      await refreshWatchlistData();
    }
  } catch (e) {
    console.error('Failed to load watchlist:', e);
  }
};

const refreshWatchlistData = async () => {
  for (const stock of watchlist.value) {
    try {
      const response = await stockApi.getStockData(stock.symbol);
      if (response.data && response.data.length > 0) {
        const latest = response.data[0];
        let change = 0;
        if (response.data.length > 1) {
          change = ((latest.close - response.data[1].close) / response.data[1].close) * 100;
        }
        stock.price = Math.round(latest.close * 100) / 100;
        stock.change = Math.round(change * 100) / 100;
        stock.open = latest.open;
        stock.volume = latest.volume;
      }
    } catch (error) {
      console.error(`Failed to refresh data for ${stock.symbol}:`, error);
    }
  }
};


const isInWatchlist = (symbol) => {
  return watchlist.value.some(stock => stock.symbol === symbol);
};

const goBack = () => {
  router.push('/watchlist');
};

const goToAnalysis = (symbol) => {
  router.push(`/analysis?symbol=${symbol}`);
};

const handleSearch = async () => {
  if (!searchQuery.value.trim()) {
    searchResults.value = [];
    return;
  }
  
  const query = searchQuery.value.toUpperCase();
  
  if (!allStocks.value.length) {
    try {
      const response = await stockApi.getAllSymbols();
      allStocks.value = response.data || [];
    } catch (error) {
      console.error('Failed to fetch symbols:', error);
    }
  }
  
  searchResults.value = allStocks.value.filter(symbol => symbol.includes(query));
};

const clearSearch = () => {
  searchQuery.value = '';
  searchResults.value = [];
};

const addStock = async (symbol) => {
  if (isInWatchlist(symbol)) return;
  
  try {
    await watchlistApi.addToWatchlist(symbol);
    
    const response = await stockApi.getStockData(symbol);
    if (response.data && response.data.length > 0) {
      const latest = response.data[0];
      let change = 0;
      if (response.data.length > 1) {
        change = ((latest.close - response.data[1].close) / response.data[1].close) * 100;
      }
      
      watchlist.value.push({
        symbol,
        price: Math.round(latest.close * 100) / 100,
        change: Math.round(change * 100) / 100,
        open: Math.round(latest.open * 100) / 100,
        volume: latest.volume
      });
    
      showToast();
      window.dispatchEvent(new Event('watchlistUpdated'));
    }
  } catch (error) {
    console.error('Failed to add stock:', error);
  }
};

const showToast = () => {
  showSuccessToast.value = true;
  setTimeout(() => {
    showSuccessToast.value = false;
  }, 2000);
};

onMounted(async () => {
  loadWatchlist();
  try {
    const response = await stockApi.getAllSymbols();
    allStocks.value = response.data || [];
  } catch (error) {
    console.error('Failed to fetch symbols:', error);
  }
});
</script>

<style scoped>
.add-stock-view {
  padding: 24px;
  max-width: 800px;
  margin: 0 auto;
}

.add-stock-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}

.add-stock-header h2 {
  margin: 0;
  font-size: 24px;
  color: var(--text-primary);
}

.search-section {
  margin-bottom: 24px;
}

.search-box-large {
  display: flex;
  align-items: center;
  background: var(--bg-secondary);
  border: 2px solid var(--border-color);
  border-radius: 12px;
  padding: 14px 18px;
  gap: 12px;
  transition: all 0.2s ease;
}

.search-box-large:focus-within {
  border-color: var(--accent-blue);
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.search-box-large input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  color: var(--text-primary);
  font-size: 16px;
}

.search-box-large input::placeholder {
  color: var(--text-muted);
}

.clear-btn {
  background: transparent;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s ease;
}

.clear-btn:hover {
  background: var(--bg-hover);
  color: var(--text-secondary);
}

.search-results {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  overflow: hidden;
}

.results-list {
  max-height: 400px;
  overflow-y: auto;
}

.result-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
  cursor: pointer;
  transition: background 0.2s ease;
}

.result-item:last-child {
  border-bottom: none;
}

.result-item:hover:not(.result-added) {
  background: var(--bg-hover);
}

.result-added {
  opacity: 0.6;
  cursor: not-allowed;
}

.result-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.result-symbol {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.result-status.added {
  font-size: 12px;
  color: var(--text-muted);
}

.result-action {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--accent-blue);
  font-size: 14px;
}

.no-results {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 20px;
  text-align: center;
}

.no-results p {
  margin-top: 16px;
  color: var(--text-secondary);
}

.default-content {
  display: flex;
  flex-direction: column;
  gap: 32px;
}

.hot-stocks-section h3,
.all-stocks-section h3 {
  margin: 0 0 16px;
  font-size: 18px;
  color: var(--text-primary);
}

.hot-stocks-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 12px;
}

.hot-stock-card {
  position: relative;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.hot-stock-card:hover:not(.hot-stock-added) {
  border-color: var(--accent-blue);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.hot-stock-added {
  opacity: 0.6;
  cursor: not-allowed;
}

.hot-stock-symbol {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.hot-stock-name {
  font-size: 12px;
  color: var(--text-muted);
}

.hot-stock-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  font-size: 10px;
  color: var(--text-muted);
}

.hot-stock-add {
  position: absolute;
  top: 12px;
  right: 12px;
  color: var(--accent-blue);
}

.all-stocks-list {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  overflow: hidden;
  max-height: 300px;
  overflow-y: auto;
}

.stock-row {
  display: grid;
  grid-template-columns: 60px 1fr 80px;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid var(--border-color);
  cursor: pointer;
  transition: background 0.2s ease;
}

.stock-row:last-child {
  border-bottom: none;
}

.stock-row:hover:not(.stock-row-added) {
  background: var(--bg-hover);
}

.stock-row-added {
  opacity: 0.6;
  cursor: not-allowed;
}

.stock-row .stock-symbol {
  font-weight: 500;
  color: var(--text-primary);
}

.stock-row .text-muted {
  text-align: right;
  font-size: 13px;
}

.stock-row .text-sm {
  text-align: right;
  font-size: 13px;
}

.toast {
  position: fixed;
  bottom: 24px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  border-radius: 8px;
  font-size: 14px;
  animation: slideUp 0.3s ease;
  z-index: 1000;
}

.toast-success {
  background: var(--accent-green);
  color: white;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateX(-50%) translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateX(-50%) translateY(0);
  }
}
</style>
