<template>
  <div class="dashboard">
    <div class="grid grid-4 mb-4">
      <div class="card stat-card">
        <div class="stat-icon text-blue">
          <TrendingUp :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ totalSymbols }}</div>
          <div class="stat-label">关注股票数</div>
        </div>
      </div>
      <div class="card stat-card">
        <div class="stat-icon text-green">
          <BarChart2 :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ totalStrategies }}</div>
          <div class="stat-label">活跃策略数</div>
        </div>
      </div>
      <div class="card stat-card">
        <div class="stat-icon text-purple">
          <Activity :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ todayPredictions }}</div>
          <div class="stat-label">今日预测数</div>
        </div>
      </div>
      <div class="card stat-card">
        <div class="stat-icon text-orange">
          <Zap :size="24" />
        </div>
        <div class="stat-content">
          <div class="stat-value">{{ accuracy }}%</div>
          <div class="stat-label">模型准确率</div>
        </div>
      </div>
    </div>
    
    <div class="grid grid-2">
      <div class="card">
        <div class="card-header">
          <span class="card-title">市场概览</span>
          <select v-model="selectedPeriod" @change="updateChart" class="period-select">
            <option value="1d">1日</option>
            <option value="1w">1周</option>
            <option value="1m">1月</option>
            <option value="3m">3月</option>
            <option value="1y">1年</option>
          </select>
        </div>
        <div ref="chartRef" class="chart-container"></div>
      </div>
      
      <div class="card">
        <div class="card-header">
          <span class="card-title">最新预测</span>
          <router-link to="/predictions" class="view-all">查看全部</router-link>
        </div>
        <div class="prediction-list">
          <div 
            v-for="prediction in latestPredictions" 
            :key="prediction.id"
            class="prediction-item"
          >
            <div class="prediction-main">
              <div class="prediction-symbol">{{ prediction.symbol }}</div>
              <span :class="['strategy-badge', 'strategy-type', getStrategyType(prediction.strategyId).toLowerCase()]">{{ getStrategyName(prediction.strategyId) }}</span>
              <span class="days-badge">{{ prediction.predictionDays }}天</span>
            </div>
            <div class="prediction-info">
              <div class="prediction-price">${{ prediction.predictedPrice?.toFixed(2) }}</div>
              <div :class="['badge', `badge-${getBadgeClass(prediction.recommendation)}`]">
                {{ getRecommendationText(prediction.recommendation) }}
              </div>
              <div class="prediction-confidence">
                <div class="progress">
                  <div 
                    class="progress-bar" 
                    :class="getProgressClass(prediction.confidence)"
                    :style="{ width: (prediction.confidence * 100) + '%' }"
                  ></div>
                </div>
                <span class="confidence-text">{{ (prediction.confidence * 100).toFixed(0) }}%</span>
              </div>
              <div class="prediction-date">{{ formatDate(prediction.predictionDate) }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <div class="grid grid-2 mt-4">
      <div class="card">
        <div class="card-header">
          <span class="card-title">智能体状态</span>
        </div>
        <div class="agent-status-list">
          <div 
            v-for="agent in agentStatus" 
            :key="agent.name"
            class="agent-status-item"
          >
            <div class="agent-info">
              <component :is="agent.icon" :size="16" :class="`text-${agent.color}`" />
              <span>{{ getAgentName(agent.name) }}</span>
            </div>
            <div :class="['agent-status', agent.status]">
              <span class="status-dot"></span>
              {{ agent.status === 'active' ? '运行中' : '空闲' }}
            </div>
          </div>
        </div>
      </div>
      
      <div class="card">
        <div class="card-header">
          <span class="card-title">策略表现</span>
          <div class="page-size-selector-small">
            <select v-model="strategyPageSize" @change="strategyCurrentPage = 1">
              <option :value="3">3条</option>
              <option :value="5">5条</option>
              <option :value="10">10条</option>
            </select>
          </div>
        </div>
        <div class="strategy-performance">
          <div 
            v-for="strategy in paginatedStrategyPerformance" 
            :key="strategy.name"
            class="strategy-item"
          >
            <div class="strategy-info">
              <span class="strategy-name">{{ getStrategyName(strategy.name) }}</span>
              <span class="strategy-profit" :class="strategy.profit > 0 ? 'text-success' : 'text-danger'">
                {{ strategy.profit > 0 ? '+' : '' }}{{ strategy.profit.toFixed(2) }}%
              </span>
            </div>
            <div class="strategy-bar-container">
              <div 
                class="strategy-bar"
                :class="strategy.profit > 0 ? 'strategy-bar-up' : 'strategy-bar-down'"
                :style="{ width: Math.abs(strategy.profit) + '%' }"
              ></div>
            </div>
          </div>
        </div>
        <div class="pagination-controls-small" v-if="strategyTotalPages > 1">
          <button :disabled="strategyCurrentPage === 1" @click="strategyCurrentPage--">上一页</button>
          <span>{{ strategyCurrentPage }} / {{ strategyTotalPages }}</span>
          <button :disabled="strategyCurrentPage === strategyTotalPages" @click="strategyCurrentPage++">下一页</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, markRaw, nextTick } from 'vue';
import { TrendingUp, BarChart2, Activity, Zap, Database, BarChart, Building2, MessageSquare, Settings2 } from 'lucide-vue-next';
import * as echarts from 'echarts';
import { apiClient, watchlistApi, predictionApi, strategyApi } from '../services/api';

const chartRef = ref(null);
let chartInstance = null;
const selectedPeriod = ref('1m');

const totalSymbols = ref(0);
const totalStrategies = ref(0);
const todayPredictions = ref(0);
const accuracy = ref(0);

const latestPredictions = ref([]);
const strategies = ref([]);

const strategyCurrentPage = ref(1);
const strategyPageSize = ref(5);

const agentStatus = ref([
  { name: 'DataCollector', icon: markRaw(Database), status: 'active', color: 'blue' },
  { name: 'TechnicalAnalysis', icon: markRaw(BarChart), status: 'active', color: 'green' },
  { name: 'FundamentalAnalysis', icon: markRaw(Building2), status: 'active', color: 'purple' },
  { name: 'SentimentAnalysis', icon: markRaw(MessageSquare), status: 'active', color: 'orange' },
  { name: 'StrategyOptimization', icon: markRaw(Settings2), status: 'idle', color: 'yellow' }
]);

const loadWatchlistCount = async () => {
  try {
    const response = await watchlistApi.getWatchlist();
    if (response.data && response.data.data) {
      totalSymbols.value = response.data.data.length;
    } else {
      totalSymbols.value = 0;
    }
  } catch (e) {
    totalSymbols.value = 0;
  }
};

const loadStrategyCount = async () => {
  try {
    const response = await strategyApi.getAllStrategies();
    if (response.data && Array.isArray(response.data)) {
      totalStrategies.value = response.data.length;
    } else {
      totalStrategies.value = 0;
    }
  } catch (e) {
    totalStrategies.value = 0;
  }
};

const loadPredictions = async () => {
  try {
    const response = await predictionApi.getAllResults();
    if (response.data && Array.isArray(response.data)) {
      let allPredictions = response.data;

      if (allPredictions.length > 0) {
        allPredictions.sort((a, b) => new Date(b.predictionDate) - new Date(a.predictionDate));

        // 使用 symbol + strategyId + predictionDays 作为唯一键进行去重
        const latestMap = new Map();
        allPredictions.forEach(p => {
          const key = `${p.symbol}_${p.strategyId}_${p.predictionDays}`;
          if (!latestMap.has(key)) {
            latestMap.set(key, p);
          }
        });

        const uniquePredictions = Array.from(latestMap.values());
        latestPredictions.value = uniquePredictions.slice(0, 5);

        const today = new Date().toDateString();
        todayPredictions.value = uniquePredictions.filter(p =>
          new Date(p.predictionDate).toDateString() === today
        ).length;

        const avgConfidence = uniquePredictions.reduce((sum, p) => sum + (p.confidence || 0), 0) / uniquePredictions.length;
        accuracy.value = Math.round(avgConfidence * 100);
      } else {
        latestPredictions.value = [];
        todayPredictions.value = 0;
        accuracy.value = 0;
      }
    } else {
      latestPredictions.value = [];
      todayPredictions.value = 0;
      accuracy.value = 0;
    }
  } catch (error) {
    console.error('Failed to load predictions:', error);
  }
};

const fetchAgentStatus = async () => {
  try {
    const response = await apiClient.get('/agents/status');
    if (response.data) {
      response.data.forEach(agent => {
        const index = agentStatus.value.findIndex(a => a.name === agent.name);
        if (index !== -1) {
          agentStatus.value[index].status = agent.status.toLowerCase();
        }
      });
    }
  } catch (error) {
    console.error('Failed to fetch agent status:', error);
  }
};

const updateData = () => {
  loadWatchlistCount();
  loadStrategyCount();
  loadPredictions();
  fetchAgentStatus();
};

const strategyPerformance = ref([]);

const strategyTotalPages = computed(() => Math.ceil(strategyPerformance.value.length / strategyPageSize.value) || 1);

const paginatedStrategyPerformance = computed(() => {
  const start = (strategyCurrentPage.value - 1) * strategyPageSize.value;
  const end = start + strategyPageSize.value;
  return strategyPerformance.value.slice(start, end);
});

const loadStrategyPerformance = async () => {
  try {
    const [strategiesRes, predictionsRes] = await Promise.all([
      strategyApi.getAllStrategies(),
      predictionApi.getAllResults()
    ]);
    
    const strategies = (strategiesRes.data && Array.isArray(strategiesRes.data)) ? strategiesRes.data : [];
    const predictions = (predictionsRes.data && Array.isArray(predictionsRes.data)) ? predictionsRes.data : [];
    
    if (strategies.length === 0) {
      strategyPerformance.value = [];
      return;
    }
    
    const strategyMap = new Map();
    strategies.forEach(s => {
      strategyMap.set(s.id, { name: s.name, totalConfidence: 0, count: 0 });
    });
    
    predictions.forEach(p => {
      const entry = strategyMap.get(p.strategyId);
      if (entry) {
        entry.totalConfidence += (p.confidence || 0);
        entry.count += 1;
      }
    });
    
    strategyPerformance.value = strategies
      .filter(s => {
        const entry = strategyMap.get(s.id);
        return entry && entry.count > 0;
      })
      .map(s => {
        const entry = strategyMap.get(s.id);
        const avgConfidence = entry.count > 0 ? entry.totalConfidence / entry.count : 0;
        return {
          name: s.name,
          profit: Math.round(avgConfidence * 100 * 10) / 10
        };
      });
    
    if (strategyPerformance.value.length === 0 && strategies.length > 0) {
      strategyPerformance.value = strategies.map(s => ({
        name: s.name,
        profit: 0
      }));
    }
  } catch (e) {
    console.error('Failed to load strategy performance:', e);
  }
};

const getBadgeClass = (recommendation) => {
  switch(recommendation) {
    case 'BUY': return 'success';
    case 'SELL': return 'danger';
    default: return 'warning';
  }
};

const getRecommendationText = (recommendation) => {
  switch(recommendation) {
    case 'BUY': return '买入';
    case 'SELL': return '卖出';
    default: return '持有';
  }
};

const getAgentName = (name) => {
  switch(name) {
    case 'DataCollector': return '数据收集';
    case 'TechnicalAnalysis': return '技术分析';
    case 'FundamentalAnalysis': return '基本面分析';
    case 'SentimentAnalysis': return '情绪分析';
    case 'StrategyOptimization': return '策略优化';
    default: return name;
  }
};

const getStrategyName = (strategyId) => {
  const strategy = strategies.value.find(s => s.id === strategyId);
  return strategy ? strategy.name : `策略${strategyId}`;
};

const getStrategyType = (strategyId) => {
  const strategy = strategies.value.find(s => s.id === strategyId);
  return strategy ? strategy.type : 'ENSEMBLE';
};

const getProgressClass = (confidence) => {
  if (confidence >= 0.7) return 'progress-bar-success';
  if (confidence >= 0.4) return 'progress-bar-warning';
  return 'progress-bar-danger';
};

const formatDate = (dateString) => {
  if (!dateString) return '';
  const date = new Date(dateString);
  return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
};

const initChart = () => {
  if (chartRef.value) {
    chartInstance = echarts.init(chartRef.value);

    const option = {
      backgroundColor: 'transparent',
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'var(--bg-secondary)',
        borderColor: 'var(--border-color)',
        textStyle: { color: 'var(--text-primary)' },
        axisPointer: {
          type: 'cross',
          label: { backgroundColor: 'var(--bg-secondary)' }
        }
      },
      grid: {
        left: '3%',
        right: '4%',
        bottom: '3%',
        top: '10%',
        containLabel: true
      },
      xAxis: {
        type: 'category',
        data: ['一月', '二月', '三月', '四月', '五月', '六月', '七月', '八月', '九月', '十月', '十一月', '十二月'],
        axisLine: { lineStyle: { color: 'var(--border-color)' } },
        axisLabel: { color: 'var(--text-muted)' }
      },
      yAxis: {
        type: 'value',
        axisLine: { lineStyle: { color: 'var(--border-color)' } },
        axisLabel: { color: 'var(--text-muted)' },
        splitLine: { lineStyle: { color: 'var(--border-color)' } }
      },
      series: [
        {
          name: '市场指数',
          type: 'line',
          smooth: true,
          data: [100, 105, 102, 110, 108, 115, 112, 120, 118, 125, 122, 130],
          lineStyle: { color: '#007acc', width: 2 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(0, 122, 204, 0.3)' },
              { offset: 1, color: 'rgba(0, 122, 204, 0.05)' }
            ])
          },
          symbol: 'circle',
          itemStyle: { color: '#007acc' }
        }
      ]
    };

    chartInstance.setOption(option);
  }
};

const updateChart = () => {
  if (!chartInstance) return;
  
  const periodData = {
    '1d': {
      labels: ['9:00', '10:00', '11:00', '12:00', '13:00', '14:00', '15:00', '16:00'],
      data: [100, 101.5, 100.8, 102.3, 101.5, 103.2, 102.8, 104.5]
    },
    '1w': {
      labels: ['周一', '周二', '周三', '周四', '周五'],
      data: [100, 102, 101.5, 103.5, 105]
    },
    '1m': {
      labels: ['1日', '5日', '10日', '15日', '20日', '25日', '30日'],
      data: [100, 102, 101, 104, 103, 106, 105]
    },
    '3m': {
      labels: ['1月', '2月', '3月'],
      data: [100, 105, 110]
    },
    '1y': {
      labels: ['一月', '二月', '三月', '四月', '五月', '六月', '七月', '八月', '九月', '十月', '十一月', '十二月'],
      data: [100, 105, 102, 110, 108, 115, 112, 120, 118, 125, 122, 130]
    }
  };
  
  const currentData = periodData[selectedPeriod.value];

  chartInstance.setOption({
    xAxis: {
      type: 'category',
      data: currentData.labels,
      axisLine: { lineStyle: { color: 'var(--border-color)' } },
      axisLabel: { color: 'var(--text-muted)' }
    },
    series: [
      {
        name: '市场指数',
        type: 'line',
        smooth: true,
        data: currentData.data,
        lineStyle: { color: '#007acc', width: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(0, 122, 204, 0.3)' },
            { offset: 1, color: 'rgba(0, 122, 204, 0.05)' }
          ])
        },
        symbol: 'circle',
        itemStyle: { color: '#007acc' }
      }
    ]
  });
};

onMounted(async () => {
  await loadStrategies();
  updateData();
  loadStrategyPerformance();
  
  nextTick(() => {
    initChart();
  });
  
  window.addEventListener('resize', () => {
    chartInstance?.resize();
  });
});

const loadStrategies = async () => {
  try {
    const response = await strategyApi.getAllStrategies();
    if (response.data && Array.isArray(response.data)) {
      strategies.value = response.data;
    }
  } catch (e) {
    console.error('Failed to load strategies:', e);
  }
};
</script>

<style scoped>
.dashboard {
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.strategy-badge {
  color: white;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 10px;
  font-weight: 500;
  margin-left: 4px;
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

.days-badge {
  background-color: var(--bg-tertiary);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 10px;
  color: var(--text-secondary);
  margin-left: 4px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--bg-tertiary);
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
}

.stat-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.period-select {
  font-size: 12px;
  padding: 4px 8px;
}

.chart-container {
  height: 280px;
}

.view-all {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  text-decoration: none;
  background-color: var(--bg-tertiary);
  padding: 4px 10px;
  border-radius: 4px;
}

.view-all:hover {
  background-color: var(--bg-hover);
  text-decoration: none;
}

.prediction-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.prediction-item {
  display: grid;
  grid-template-columns: 50px 90px 40px 70px 50px 110px 70px;
  align-items: center;
  gap: 6px;
  padding: 10px 12px;
  background-color: var(--bg-tertiary);
  border-radius: 8px;
  font-size: 12px;
}

.prediction-symbol {
  font-weight: 600;
}

.prediction-main {
  display: contents;
}

.prediction-info {
  display: contents;
}

.prediction-price {
  font-weight: 600;
  text-align: right;
}

.prediction-date {
  font-size: 11px;
  color: var(--text-secondary);
  text-align: right;
}

.prediction-confidence {
  display: flex;
  align-items: center;
  gap: 6px;
}

.confidence-text {
  font-size: 11px;
  color: var(--text-secondary);
  width: 30px;
  text-align: right;
}

.agent-status-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.agent-status-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px;
  background-color: var(--bg-tertiary);
  border-radius: 4px;
}

.agent-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.agent-status {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
}

.agent-status.active {
  background-color: rgba(78, 201, 176, 0.2);
  color: var(--accent-green);
}

.agent-status.idle {
  background-color: rgba(220, 220, 170, 0.2);
  color: var(--accent-yellow);
}

.status-dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  margin-right: 4px;
  background-color: currentColor;
}

.strategy-performance {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.strategy-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.strategy-info {
  display: flex;
  justify-content: space-between;
}

.strategy-name {
  font-size: 12px;
}

.strategy-profit {
  font-size: 12px;
  font-weight: 600;
}

.strategy-bar-container {
  height: 6px;
  background-color: var(--bg-tertiary);
  border-radius: 3px;
  overflow: hidden;
}

.strategy-bar {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s;
}

.strategy-bar-up {
  background-color: var(--accent-green);
}

.strategy-bar-down {
  background-color: var(--accent-red);
}

.page-size-selector-small {
  font-size: 11px;
}

.page-size-selector-small select {
  background-color: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  padding: 2px 6px;
  font-size: 11px;
  color: var(--text-primary);
}

.pagination-controls-small {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  padding: 8px;
  border-top: 1px solid var(--border-color);
  margin-top: 8px;
}

.pagination-controls-small button {
  background-color: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  padding: 2px 8px;
  font-size: 11px;
  color: var(--text-primary);
  cursor: pointer;
}

.pagination-controls-small button:hover:not(:disabled) {
  background-color: var(--bg-hover);
}

.pagination-controls-small button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.pagination-controls-small span {
  font-size: 11px;
  color: var(--text-secondary);
}
</style>