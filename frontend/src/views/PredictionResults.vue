<template>
  <div class="prediction-results">
    <div v-if="showToast" class="toast">
      {{ toastMessage }}
    </div>
    <div class="results-header">
      <div class="header-title">
        <FileText :size="20" />
        <h2>预测结果</h2>
      </div>
      <div class="header-actions">
        <button class="btn btn-primary" @click="showRunModal = true">
          <Play :size="14" />
          运行预测
        </button>
      </div>
    </div>
    
    <div class="filter-bar">
      <div class="filter-group">
        <label>股票代码</label>
        <select v-model="filterSymbol">
          <option value="">全部股票</option>
          <option v-for="symbol in availableSymbols" :key="symbol" :value="symbol">{{ symbol }}</option>
        </select>
      </div>
      <div class="filter-group">
        <label>建议</label>
        <select v-model="filterRecommendation">
          <option value="">全部</option>
          <option value="BUY">买入</option>
          <option value="SELL">卖出</option>
          <option value="HOLD">持有</option>
        </select>
      </div>
      <div class="filter-group">
        <label>置信度</label>
        <select v-model="filterConfidence">
          <option value="">全部</option>
          <option value="high">高(&gt;70%)</option>
          <option value="medium">中(40-70%)</option>
          <option value="low">低(&lt;40%)</option>
        </select>
      </div>
    </div>
    
    <div class="results-stats">
      <div class="stat-item">
        <span class="stat-value">{{ getLatestPredictions().length }}</span>
        <span class="stat-label">预测总数</span>
      </div>
      <div class="stat-item">
        <span class="stat-value text-success">{{ buyCount }}</span>
        <span class="stat-label">买入信号</span>
      </div>
      <div class="stat-item">
        <span class="stat-value text-warning">{{ holdCount }}</span>
        <span class="stat-label">持有信号</span>
      </div>
      <div class="stat-item">
        <span class="stat-value text-danger">{{ sellCount }}</span>
        <span class="stat-label">卖出信号</span>
      </div>
    </div>
    
    <div class="card">
      <div class="card-header">
        <span class="card-title">预测历史</span>
        <button 
          v-if="predictions.length > 0" 
          class="btn btn-clear" 
          @click="showConfirmModal = true"
          title="清空历史"
        >
          <Trash2 :size="14" />
          清空
        </button>
      </div>
      <div class="results-table">
        <table>
          <thead>
            <tr>
              <th>股票代码</th>
              <th>策略</th>
              <th>预测天数</th>
              <th>预测价格</th>
              <th>建议</th>
              <th>置信度</th>
              <th>日期</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="prediction in paginatedPredictions" :key="prediction.id">
              <td class="symbol-cell">
                <span class="symbol-badge">{{ prediction.symbol }}</span>
              </td>
              <td class="strategy-cell">
                <span :class="['strategy-badge', 'strategy-type', getStrategyType(prediction.strategyId).toLowerCase()]">{{ getStrategyName(prediction.strategyId) }}</span>
              </td>
              <td class="days-cell">
                {{ prediction.predictionDays }}天
              </td>
              <td class="price-cell">
                ${{ prediction.predictedPrice?.toFixed(2) }}
              </td>
              <td>
                <span :class="['badge', `badge-${getBadgeClass(prediction.recommendation)}`]">
                  {{ getRecommendationText(prediction.recommendation) }}
                </span>
              </td>
              <td>
                <div class="confidence-cell">
                  <div class="progress">
                    <div 
                      class="progress-bar"
                      :class="getProgressClass(prediction.confidence)"
                      :style="{ width: (prediction.confidence * 100) + '%' }"
                    ></div>
                  </div>
                  <span>{{ (prediction.confidence * 100).toFixed(0) }}%</span>
                </div>
              </td>
              <td>{{ formatDate(prediction.predictionDate) }}</td>
              <td>
                <button class="action-btn" @click="viewDetail(prediction)">
                  <Eye :size="14" />
                </button>
              </td>
            </tr>
          </tbody>
        </table>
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
    </div>
    
    <div v-if="showConfirmModal" class="modal-overlay" @click.self="showConfirmModal = false">
      <div class="modal-content">
        <div class="modal-header">
          <span class="modal-title">确认清空</span>
          <button class="modal-close" @click="showConfirmModal = false">
            <X :size="16" />
          </button>
        </div>
        <div class="modal-body">
          <p>确定要清空所有预测历史吗？此操作不可撤销。</p>
        </div>
        <div class="modal-footer">
          <button class="btn btn-secondary" @click="showConfirmModal = false">取消</button>
          <button class="btn btn-danger" @click="clearHistory">确认清空</button>
        </div>
      </div>
    </div>
    
    <div v-if="showRunModal" class="modal-overlay" @click.self="closeRunModal">
      <div class="modal-content">
        <div class="modal-header">
          <span class="modal-title">运行预测</span>
          <button class="modal-close" @click="closeRunModal">
            <X :size="16" />
          </button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>选择股票</label>
            <div class="symbol-checkboxes">
              <label v-for="symbol in availableSymbols" :key="symbol" class="checkbox-label">
                <input 
                  type="checkbox" 
                  v-model="selectedSymbols" 
                  :value="symbol"
                />
                {{ symbol }}
              </label>
            </div>
          </div>
          <div class="form-group">
            <label>策略</label>
            <select v-model="selectedStrategy">
              <option v-for="strategy in strategies" :key="strategy.id" :value="strategy.id">
                {{ strategy.name }}
              </option>
            </select>
          </div>
          <div class="form-group">
            <label>预测天数</label>
            <input 
              v-model.number="predictionDays" 
              type="number" 
              min="1" 
              max="90"
              placeholder="预测天数"
            />
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-secondary" @click="closeRunModal">取消</button>
          <button class="btn btn-primary" @click="runPrediction">运行</button>
        </div>
      </div>
    </div>
    
    <div v-if="selectedPrediction" class="modal-overlay" @click.self="selectedPrediction = null">
      <div class="modal-content detail-modal">
        <div class="modal-header">
          <span class="modal-title">{{ selectedPrediction.symbol }} 分析详情</span>
          <button class="modal-close" @click="selectedPrediction = null">
            <X :size="16" />
          </button>
        </div>
        <div class="modal-body">
          <div class="detail-grid">
            <div class="detail-item">
              <span class="detail-label">预测价格</span>
              <span class="detail-value large">${{ selectedPrediction.predictedPrice?.toFixed(2) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">建议</span>
              <span :class="['detail-value badge', `badge-${getBadgeClass(selectedPrediction.recommendation)}`]">
                {{ getRecommendationText(selectedPrediction.recommendation) }}
              </span>
            </div>
            <div class="detail-item">
              <span class="detail-label">置信度</span>
              <div class="confidence-display">
                <div class="progress">
                  <div 
                    class="progress-bar"
                    :class="getProgressClass(selectedPrediction.confidence)"
                    :style="{ width: (selectedPrediction.confidence * 100) + '%' }"
                  ></div>
                </div>
                <span>{{ (selectedPrediction.confidence * 100).toFixed(0) }}%</span>
              </div>
            </div>
            <div class="detail-item">
              <span class="detail-label">分析日期</span>
              <span class="detail-value">{{ formatDate(selectedPrediction.predictionDate) }}</span>
            </div>
          </div>
          <div class="analysis-section">
            <span class="section-label">分析报告</span>
            <pre class="analysis-content">{{ selectedPrediction.analysis }}</pre>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue';
import { FileText, Play, RefreshCw, Eye, X, Trash2 } from 'lucide-vue-next';
import { predictionApi, stockApi, strategyApi } from '../services/api';

const availableSymbols = ref(['AAPL', 'GOOGL', 'MSFT', 'AMZN', 'TSLA']);

const strategies = ref([]);

const predictions = ref([]);
const showToast = ref(false);
const toastMessage = ref('');
const showConfirmModal = ref(false);

const loadPredictions = async () => {
  try {
    const response = await predictionApi.getAllResults();
    if (response.data && Array.isArray(response.data)) {
      predictions.value = response.data;
    } else {
      predictions.value = [];
    }
  } catch (error) {
    console.error('Failed to load predictions:', error);
    predictions.value = [];
  }
};

onMounted(async () => {
  loadPredictions();
  
  try {
    const response = await stockApi.getAllSymbols();
    if (response.data && response.data.length > 0) {
      availableSymbols.value = response.data;
    }
  } catch (error) {
    console.error('获取股票列表失败:', error);
  }

  try {
    const response = await strategyApi.getAllStrategies();
    if (response.data && Array.isArray(response.data)) {
      strategies.value = response.data;
      if (response.data.length > 0) {
        selectedStrategy.value = response.data[0].id;
      }
    }
  } catch (error) {
    console.error('获取策略列表失败:', error);
  }
});

const filterSymbol = ref('');
const filterRecommendation = ref('');
const filterConfidence = ref('');
const currentPage = ref(1);
const pageSize = ref(5);
const showRunModal = ref(false);
const selectedSymbols = ref(['AAPL']);
const selectedStrategy = ref(33);
const predictionDays = ref(7);
const selectedPrediction = ref(null);

const totalPages = computed(() => Math.ceil(filteredPredictions.value.length / pageSize.value) || 1);

const paginatedPredictions = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value;
  const end = start + pageSize.value;
  return filteredPredictions.value.slice(start, end);
});

const getLatestPredictions = () => {
  const sorted = [...predictions.value].sort((a, b) => 
    new Date(b.predictionDate) - new Date(a.predictionDate)
  );
  // 使用 symbol + strategyId + predictionDays 作为唯一键进行去重
  const latestMap = new Map();
  sorted.forEach(p => {
    const key = `${p.symbol}_${p.strategyId}_${p.predictionDays}`;
    if (!latestMap.has(key)) {
      latestMap.set(key, p);
    }
  });
  return Array.from(latestMap.values());
};

const buyCount = computed(() => getLatestPredictions().filter(p => p.recommendation === 'BUY').length);
const holdCount = computed(() => getLatestPredictions().filter(p => p.recommendation === 'HOLD').length);
const sellCount = computed(() => getLatestPredictions().filter(p => p.recommendation === 'SELL').length);

const filteredPredictions = computed(() => {
  // 首先按日期排序，最新的在前面
  const sorted = [...predictions.value].sort((a, b) => 
    new Date(b.predictionDate) - new Date(a.predictionDate)
  );
  
  // 使用 symbol + strategyId + predictionDays 作为唯一键进行去重
  // 只有三个条件都相同时才去重，保留最新的记录
  const latestMap = new Map();
  sorted.forEach(p => {
    const key = `${p.symbol}_${p.strategyId}_${p.predictionDays}`;
    if (!latestMap.has(key)) {
      latestMap.set(key, p);
    }
  });
  
  const latestPredictions = Array.from(latestMap.values());
  
  // 然后应用筛选条件
  return latestPredictions.filter(p => {
    if (filterSymbol.value && p.symbol !== filterSymbol.value) return false;
    if (filterRecommendation.value && p.recommendation !== filterRecommendation.value) return false;
    if (filterConfidence.value) {
      const confidence = p.confidence * 100;
      switch(filterConfidence.value) {
        case 'high': return confidence > 70;
        case 'medium': return confidence >= 40 && confidence <= 70;
        case 'low': return confidence < 40;
      }
    }
    return true;
  });
});

const getStrategyName = (strategyId) => {
  const strategy = strategies.value.find(s => s.id === strategyId);
  return strategy ? strategy.name : `策略${strategyId}`;
};

const getStrategyType = (strategyId) => {
  const strategy = strategies.value.find(s => s.id === strategyId);
  return strategy ? strategy.type : 'ENSEMBLE';
};

const getRecommendationText = (recommendation) => {
  switch(recommendation) {
    case 'BUY': return '买入';
    case 'SELL': return '卖出';
    case 'HOLD': return '持有';
    default: return recommendation;
  }
};

const getBadgeClass = (recommendation) => {
  switch(recommendation) {
    case 'BUY': return 'success';
    case 'SELL': return 'danger';
    default: return 'warning';
  }
};

const getProgressClass = (confidence) => {
  if (confidence >= 0.7) return 'progress-bar-success';
  if (confidence >= 0.4) return 'progress-bar-warning';
  return 'progress-bar-danger';
};

const formatDate = (dateStr) => {
  if (!dateStr) return 'N/A';
  const date = new Date(dateStr);
  return date.toLocaleString('zh-CN', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
};

const viewDetail = (prediction) => {
  selectedPrediction.value = prediction;
};

const closeRunModal = () => {
  showRunModal.value = false;
  selectedSymbols.value = ['AAPL'];
  predictionDays.value = 7;
};

const runPrediction = async () => {
  if (selectedSymbols.value.length === 0) {
    alert('请至少选择一个股票');
    return;
  }
  
  const days = predictionDays.value;
  
  // 检查是否为有效数字
  if (isNaN(days) || !isFinite(days)) {
    alert('请输入有效的预测天数（1-90天）');
    return;
  }
  
  // 检查是否为整数
  if (!Number.isInteger(days)) {
    alert('请输入有效的预测天数（1-90天）');
    return;
  }
  
  // 检查范围
  if (days < 1 || days > 90) {
    alert('请输入有效的预测天数（1-90天）');
    return;
  }
  
  try {
    const request = {
      symbols: selectedSymbols.value,
      strategyId: selectedStrategy.value,
      days: days
    };
    
    const response = await predictionApi.runPrediction(request);
    if (response.data && Array.isArray(response.data)) {
      // 将新结果添加到列表前面
      const combined = [...response.data, ...predictions.value];
      
      // 使用 symbol + strategyId + predictionDays 作为唯一键进行去重，保留最新的记录
      const latestMap = new Map();
      combined.forEach(p => {
        const key = `${p.symbol}_${p.strategyId}_${p.predictionDays}`;
        if (!latestMap.has(key)) {
          latestMap.set(key, p);
        }
      });
      
      predictions.value = Array.from(latestMap.values()).sort((a, b) => 
        new Date(b.predictionDate) - new Date(a.predictionDate)
      );
    }
    closeRunModal();
  } catch (error) {
    const msg = error.response?.data?.message || error.response?.data?.error || error.message || '预测失败';
    alert('预测失败: ' + msg);
    console.error('Failed to run prediction:', error);
  }
};

const clearHistory = async () => {
  try {
    await predictionApi.deleteAllPredictions();
    predictions.value = [];
    showConfirmModal.value = false;
  } catch (error) {
    console.error('Failed to clear predictions:', error);
  }
};
</script>

<style scoped>
.prediction-results {
  animation: fadeIn 0.3s ease;
  position: relative;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.toast {
  position: fixed;
  top: 20px;
  right: 20px;
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 12px 20px;
  display: flex;
  align-items: center;
  gap: 10px;
  z-index: 9999;
  animation: slideIn 0.3s ease;
}

@keyframes slideIn {
  from { opacity: 0; transform: translateX(100%); }
  to { opacity: 1; transform: translateX(0); }
}

.results-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-title h2 {
  font-size: 18px;
  font-weight: 600;
}

.header-actions {
  display: flex;
  gap: 8px;
}

.btn-clear {
  background-color: rgba(239, 68, 68, 0.15);
  color: var(--accent-red);
  border: none;
  padding: 6px 12px;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: background-color 0.2s;
}

.btn-clear:hover {
  background-color: rgba(239, 68, 68, 0.25);
}

.btn-danger {
  background-color: var(--accent-red);
  color: white;
  border: none;
  padding: 8px 16px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
}

.btn-danger:hover {
  background-color: rgba(239, 68, 68, 0.85);
}

.btn-secondary {
  background-color: var(--bg-tertiary);
  color: var(--text-primary);
  border: 1px solid var(--border-color);
  padding: 8px 16px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
}

.btn-secondary:hover {
  background-color: var(--bg-hover);
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px;
  border-top: 1px solid var(--border-color);
}

.filter-bar {
  display: flex;
  gap: 20px;
  margin-bottom: 16px;
}

.filter-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.filter-group label {
  font-size: 11px;
  color: var(--text-secondary);
}

.filter-group select {
  padding: 6px 10px;
  font-size: 12px;
  min-width: 140px;
}

.results-stats {
  display: flex;
  gap: 20px;
  margin-bottom: 16px;
}

.stat-item {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 12px 20px;
  text-align: center;
  min-width: 100px;
}

.stat-value {
  font-size: 20px;
  font-weight: 700;
  display: block;
}

.stat-label {
  font-size: 11px;
  color: var(--text-secondary);
}

.results-table {
  overflow-x: auto;
}

.results-table table {
  width: 100%;
}

.symbol-cell {
  padding: 0 !important;
}

.symbol-badge {
  background-color: var(--bg-tertiary);
  padding: 4px 10px;
  border-radius: 4px;
  font-weight: 600;
}

.strategy-cell {
  padding: 0 !important;
}

.strategy-badge {
  color: white;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
}

.strategy-type {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 500;
}

.strategy-type.ma_cross {
  background-color: rgba(59, 130, 246, 0.3);
  color: #60a5fa;
}

.strategy-type.rsi_os {
  background-color: rgba(16, 185, 129, 0.3);
  color: #34d399;
}

.strategy-type.macd {
  background-color: rgba(249, 115, 22, 0.3);
  color: #fb923c;
}

.strategy-type.ensemble {
  background-color: rgba(168, 85, 247, 0.3);
  color: #a78bfa;
}

.days-cell {
  text-align: center;
  font-weight: 500;
  color: var(--text-secondary);
}

.price-cell {
  font-weight: 600;
}

.confidence-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.confidence-cell .progress {
  flex: 1;
  max-width: 100px;
}

.confidence-cell span {
  font-size: 11px;
  font-weight: 500;
  width: 35px;
}

.action-btn {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 6px;
  border-radius: 4px;
  transition: color 0.2s, background-color 0.2s;
}

.action-btn:hover {
  color: var(--text-primary);
  background-color: var(--bg-hover);
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  width: 480px;
  max-width: 90%;
}

.detail-modal {
  width: 600px;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
}

.modal-title {
  font-size: 14px;
  font-weight: 600;
}

.modal-close {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: color 0.2s;
}

.modal-close:hover {
  color: var(--text-primary);
}

.modal-body {
  padding: 16px;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  font-size: 12px;
  color: var(--text-secondary);
  display: block;
  margin-bottom: 6px;
}

.form-group input,
.form-group select {
  width: 100%;
}

.symbol-checkboxes {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  font-size: 12px;
}

.checkbox-label input {
  width: auto;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 16px;
  border-top: 1px solid var(--border-color);
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.detail-item {
  background-color: var(--bg-tertiary);
  padding: 12px;
  border-radius: 8px;
}

.detail-label {
  font-size: 11px;
  color: var(--text-secondary);
  display: block;
  margin-bottom: 4px;
}

.detail-value {
  font-size: 13px;
}

.detail-value.large {
  font-size: 24px;
  font-weight: 700;
}

.confidence-display {
  display: flex;
  align-items: center;
  gap: 8px;
}

.confidence-display .progress {
  flex: 1;
}

.analysis-section {
  margin-top: 16px;
}

.section-label {
  font-size: 12px;
  color: var(--text-secondary);
  display: block;
  margin-bottom: 8px;
}

.analysis-content {
  background-color: var(--bg-primary);
  padding: 12px;
  border-radius: 4px;
  font-family: 'Consolas', monospace;
  font-size: 11px;
  max-height: 200px;
  overflow-y: auto;
  white-space: pre-wrap;
}

.pagination-controls {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  border-top: 1px solid var(--border-color);
  margin-top: 8px;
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