<template>
  <div class="watchlist-view">
    <div class="watchlist-header">
      <h2>关注列表</h2>
      <button class="btn btn-primary" @click="goToAddStock">
        <Plus :size="14" />
        添加股票
      </button>
    </div>
    
    <div v-if="watchlist.length === 0" class="empty-state">
      <Star :size="48" class="text-muted" />
      <p>暂无关注的股票</p>
      <button class="btn btn-primary" @click="goToAddStock">添加第一只股票</button>
    </div>
    
    <div v-else class="watchlist-grid">
      <div 
        v-for="stock in paginatedWatchlist" 
        :key="stock.symbol" 
        class="watchlist-card"
        @click="goToAnalysis(stock.symbol)"
      >
        <div class="card-header">
          <span class="symbol">{{ stock.symbol }}</span>
          <button 
            class="remove-btn" 
            @click.stop="removeStock(stock.symbol)"
            title="取消关注"
          >
            <X :size="14" />
          </button>
        </div>
        <div class="card-price">
          <span class="price">${{ stock.price.toFixed(2) }}</span>
          <span :class="['change', stock.change >= 0 ? 'text-success' : 'text-danger']">
            {{ stock.change >= 0 ? '+' : '' }}{{ stock.change.toFixed(2) }}%
          </span>
        </div>
        <div class="card-info">
          <div class="info-item">
            <span class="label">开盘价</span>
            <span>${{ stock.open?.toFixed(2) || '--' }}</span>
          </div>
          <div class="info-item">
            <span class="label">成交量</span>
            <span>{{ formatVolume(stock.volume) }}</span>
          </div>
        </div>
      </div>
    </div>
    <div class="pagination-controls" v-if="totalPages > 1">
      <div class="page-size-selector">
        <span>每页显示:</span>
        <select v-model="pageSize" @change="currentPage = 1">
          <option :value="3">3条</option>
          <option :value="5">5条</option>
          <option :value="10">10条</option>
        </select>
      </div>
      <div class="page-nav">
        <button :disabled="currentPage === 1" @click="currentPage = 1">首页</button>
        <button :disabled="currentPage === 1" @click="currentPage--">上一页</button>
        <span>第 {{ currentPage }} / {{ totalPages }} 页</span>
        <button :disabled="currentPage === totalPages" @click="currentPage++">下一页</button>
        <button :disabled="currentPage === totalPages" @click="currentPage = totalPages">末页</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { Plus, X, Star } from 'lucide-vue-next';
import { watchlistApi, stockApi } from '../services/api';

const router = useRouter();
const watchlist = ref([]);
const searchQuery = ref('');
const currentPage = ref(1);
const pageSize = ref(5);

const filteredWatchlist = computed(() => {
  if (!searchQuery.value) return watchlist.value;
  const query = searchQuery.value.toUpperCase();
  return watchlist.value.filter(stock => stock.symbol.toUpperCase().includes(query));
});

const totalPages = computed(() => Math.ceil(filteredWatchlist.value.length / pageSize.value) || 1);

const paginatedWatchlist = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value;
  const end = start + pageSize.value;
  return filteredWatchlist.value.slice(start, end);
});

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

const goToAddStock = () => {
  router.push('/watchlist/add');
};

const goToAnalysis = (symbol) => {
  router.push({ path: '/analysis', query: { symbol } });
};

const removeStock = async (symbol) => {
  try {
    await watchlistApi.removeFromWatchlist(symbol);
    watchlist.value = watchlist.value.filter(stock => stock.symbol !== symbol);
    window.dispatchEvent(new Event('watchlistUpdated'));
  } catch (error) {
    console.error('Failed to remove stock:', error);
  }
};

const formatVolume = (volume) => {
  if (!volume) return 'N/A';
  if (volume >= 1000000) {
    return (volume / 1000000).toFixed(2) + 'M';
  } else if (volume >= 1000) {
    return (volume / 1000).toFixed(1) + 'K';
  }
  return volume.toString();
};

onMounted(() => {
  loadWatchlist();
});
</script>

<style scoped>
.watchlist-view {
  padding: 24px;
}

.watchlist-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.watchlist-header h2 {
  margin: 0;
  font-size: 24px;
  color: var(--text-primary);
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  text-align: center;
}

.empty-state p {
  margin: 16px 0 24px;
  color: var(--text-secondary);
  font-size: 16px;
}

.watchlist-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.watchlist-card {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 20px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.watchlist-card:hover {
  border-color: var(--accent-blue);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.card-header .symbol {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
}

.remove-btn {
  background: transparent;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 6px;
  border-radius: 6px;
  transition: all 0.2s ease;
}

.remove-btn:hover {
  background: var(--bg-hover);
  color: var(--accent-red);
}

.card-price {
  display: grid;
  grid-template-columns: 1fr 80px;
  align-items: baseline;
  margin-bottom: 12px;
}

.card-price .price {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary);
}

.card-price .change {
  font-size: 13px;
  font-weight: 500;
  text-align: right;
}

.card-info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.info-item .label {
  font-size: 11px;
  color: var(--text-muted);
}

.info-item span:last-child {
  font-size: 13px;
  text-align: right;
  color: var(--text-secondary);
  font-weight: 500;
}

.pagination-controls {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  margin-top: 16px;
}

.page-size-selector {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.page-size-selector select {
  background-color: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  padding: 4px 8px;
  font-size: 12px;
  color: var(--text-primary);
}

.page-nav {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-nav button {
  background-color: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  padding: 4px 8px;
  font-size: 12px;
  color: var(--text-primary);
  cursor: pointer;
  transition: background-color 0.2s;
}

.page-nav button:hover:not(:disabled) {
  background-color: var(--bg-hover);
}

.page-nav button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-nav span {
  font-size: 12px;
  color: var(--text-secondary);
}
</style>
