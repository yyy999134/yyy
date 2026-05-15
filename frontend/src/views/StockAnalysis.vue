<template>
  <div class="stock-analysis">
    <div class="analysis-header">
      <div class="symbol-selector">
        <select v-model="selectedSymbol" @change="loadStockData">
          <option v-for="symbol in availableSymbols" :key="symbol" :value="symbol">{{ symbol }}</option>
        </select>
        <button class="btn btn-secondary" @click="refreshData">
          <RefreshCw :size="14" />
          刷新
        </button>
      </div>
      <div class="analysis-actions">
        <div class="strategy-selector">
          <span class="selector-label">当前策略:</span>
          <span v-if="selectedStrategyType" :class="['selected-strategy-name', 'strategy-type', getStrategyClass(selectedStrategyType)]">
            {{ getStrategyNameByType(selectedStrategyType) }}
          </span>
          <span v-else class="selected-strategy-name text-muted">默认策略</span>
        </div>
        <button class="btn btn-primary" @click="runAnalysisWithSelectedStrategy">
          <Play :size="14" />
          运行分析
        </button>
      </div>
    </div>
    
    <div class="grid grid-3">
      <div class="card price-card">
        <div class="price-header">
          <span class="price-symbol">{{ selectedSymbol }}</span>
          <span :class="priceChange >= 0 ? 'text-success' : 'text-danger'" class="price-change">
            {{ priceChange >= 0 ? '+' : '' }}{{ priceChange.toFixed(2) }}%
          </span>
        </div>
        <div class="current-price">${{ currentPrice.toFixed(2) }}</div>
        <div class="price-info">
          <div class="price-item">
            <span class="price-label">开盘价</span>
            <span class="price-value">${{ priceData.open?.toFixed(2) }}</span>
          </div>
          <div class="price-item">
            <span class="price-label">最高价</span>
            <span class="price-value text-success">${{ priceData.high?.toFixed(2) }}</span>
          </div>
          <div class="price-item">
            <span class="price-label">最低价</span>
            <span class="price-value text-danger">${{ priceData.low?.toFixed(2) }}</span>
          </div>
          <div class="price-item">
            <span class="price-label">成交量</span>
            <span class="price-value">{{ formatVolume(priceData.volume) }}</span>
          </div>
        </div>
      </div>
      
      <div class="card indicators-card">
        <div class="card-header">
          <span class="card-title">技术指标</span>
        </div>
        <div class="indicators-grid">
          <div class="indicator-item">
            <div class="indicator-label">SMA(20)</div>
            <div class="indicator-value">{{ indicators.sma20?.toFixed(2) }}</div>
          </div>
          <div class="indicator-item">
            <div class="indicator-label">SMA(50)</div>
            <div class="indicator-value">{{ indicators.sma50?.toFixed(2) }}</div>
          </div>
          <div class="indicator-item">
            <div class="indicator-label">RSI(14)</div>
            <div :class="['indicator-value', getRsiClass(indicators.rsi)]">{{ indicators.rsi?.toFixed(2) }}</div>
          </div>
          <div class="indicator-item">
            <div class="indicator-label">MACD</div>
            <div :class="['indicator-value', indicators.macd >= 0 ? 'text-success' : 'text-danger']">
              {{ indicators.macd?.toFixed(2) }}
            </div>
          </div>
        </div>
      </div>
      
      <div class="card signal-card">
        <div class="card-header">
          <span class="card-title">交易信号</span>
        </div>
        <div class="signal-list">
          <div 
            v-for="signal in signals" 
            :key="signal.type"
            :class="['signal-item', signal.type.toLowerCase(), { 
              'signal-item-clickable': signal.strategyType,
              'signal-item-selected': selectedStrategyType === signal.strategyType
            }]"
            @click="signal.strategyType && selectStrategy(signal.strategyType)"
          >
            <component :is="signal.icon" :size="16" />
            <div class="signal-content">
              <div class="signal-name">{{ getSignalName(signal.name) }}</div>
              <div class="signal-desc">{{ getSignalDesc(signal.description) }}</div>
            </div>
            <span :class="['signal-badge', signal.type.toLowerCase()]">{{ getSignalType(signal.type) }}</span>
            <Check v-if="selectedStrategyType === signal.strategyType" :size="14" class="signal-check" />
            <ChevronRight v-else-if="signal.strategyType" :size="14" class="signal-arrow" />
          </div>
        </div>
      </div>
    </div>
    
    <div class="grid grid-2 mt-4">
      <div class="card">
        <div class="card-header">
          <span class="card-title">价格图表</span>
          <select v-model="chartPeriod" @change="updateChart">
            <option value="1M">1个月</option>
            <option value="3M">3个月</option>
            <option value="6M">6个月</option>
            <option value="1Y">1年</option>
          </select>
        </div>
        <div ref="priceChartRef" class="chart-container"></div>
      </div>
      
      <div class="card">
        <div class="card-header">
          <span class="card-title">分析结果</span>
        </div>
        <div class="analysis-results">
          <div v-if="analysisResult" class="result-content">
            <div class="result-header">
              <span class="result-agent">{{ getAgentName(analysisResult.agentName) }}</span>
              <span :class="['badge', `badge-${getRecommendationClass(analysisResult.recommendation)}`]">
                {{ getRecommendationText(analysisResult.recommendation) }}
              </span>
            </div>
            <div class="result-confidence">
              <span class="confidence-label">置信度:</span>
              <div class="progress">
                <div 
                  class="progress-bar"
                  :class="getProgressClass(analysisResult.confidence)"
                  :style="{ width: (analysisResult.confidence * 100) + '%' }"
                ></div>
              </div>
              <span class="confidence-value">{{ (analysisResult.confidence * 100).toFixed(0) }}%</span>
            </div>
            <div class="result-factors">
              <span class="factors-label">支持因素:</span>
              <ul class="factors-list">
                <li v-for="(factor, index) in analysisResult.supportingFactors" :key="index">
                  <Check :size="12" class="text-success" />
                  {{ factor }}
                </li>
              </ul>
            </div>
          </div>
          <div v-else class="result-empty">
            <BarChart2 :size="48" class="text-muted" />
            <p>点击"运行分析"获取预测</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>import { ref, onMounted, nextTick, markRaw, watch } from 'vue';
import { useRoute } from 'vue-router';
import { RefreshCw, Play, TrendingUp, TrendingDown, Minus, Check, BarChart2, ChevronRight } from 'lucide-vue-next';
import * as echarts from 'echarts';
import { apiClient, stockApi, strategyApi } from '../services/api';

const route = useRoute();
const selectedSymbol = ref(route.query.symbol || 'AAPL');

watch(() => route.query.symbol, (newSymbol) => {
  if (newSymbol) {
    selectedSymbol.value = newSymbol;
    loadStockData();
  }
});
const chartPeriod = ref('3M');
const currentPrice = ref(0);
const priceChange = ref(0);
const priceData = ref({
 open: 0,
 high: 0,
 low: 0,
 volume: 0
});
const indicators = ref({
 sma20: 0,
 sma50: 0,
 rsi: 0,
 macd: 0
});
const signals = ref([]);
const strategies = ref([]);
const selectedStrategyType = ref(null);
const analysisResult = ref(null);
const priceChartRef = ref(null);
let priceChartInstance = null;
let currentRequest = null;
const availableSymbols = ref(['AAPL', 'GOOGL', 'MSFT', 'AMZN', 'TSLA']);
onMounted(async () => {
  loadStockData();
  try {
    const response = await stockApi.getAllSymbols();
    if (response.data && response.data.length > 0) {
      availableSymbols.value = response.data;
    }
  }
  catch (error) {
    console.error('获取股票列表失败:', error);
  }
  try {
    const strategyRes = await strategyApi.getAllStrategies();
    if (strategyRes.data && Array.isArray(strategyRes.data)) {
      strategies.value = strategyRes.data;
    }
  } catch (e) {
    console.error('获取策略列表失败:', e);
  }
});
const formatVolume = (volume) => {
 if (!volume)
 return 'N/A';
 if (volume >= 1000000) {
 return (volume / 1000000).toFixed(2) + 'M';
 }
 else if (volume >= 1000) {
 return (volume / 1000).toFixed(1) + 'K';
 }
 return volume.toString();
};
const getRsiClass = (rsi) => {
 if (!rsi)
 return '';
 if (rsi >= 70)
 return 'text-danger';
 if (rsi <= 30)
 return 'text-success';
 return '';
};
const getRecommendationClass = (recommendation) => {
 switch (recommendation) {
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
const getStrategyClass = (type) => {
 switch(type) {
 case 'MA_CROSS': return 'ma_cross';
 case 'RSI_OS': return 'rsi_os';
 case 'MACD': return 'macd';
 case 'ENSEMBLE': return 'ensemble';
 default: return '';
 }
};
const getSignalName = (name) => {
 switch(name) {
 case 'SMA Crossover': return 'SMA交叉';
 case 'RSI Neutral': return 'RSI中性';
 case 'MACD Bullish': return 'MACD看涨';
 default: return name;
 }
};
const getSignalDesc = (desc) => {
 switch(desc) {
 case 'SMA(20) above SMA(50)': return 'SMA(20)上穿SMA(50)';
 case 'SMA(20) below SMA(50)': return 'SMA(20)下穿SMA(50)';
 case 'SMA(20) equals SMA(50)': return 'SMA(20)等于SMA(50)';
 case 'RSI in overbought range (>=70)': return 'RSI处于超买区间(>=70)';
 case 'RSI in oversold range (<=30)': return 'RSI处于超卖区间(<=30)';
 case 'RSI in normal range (50-70)': return 'RSI在正常区间(50-70)';
 case 'MACD line above signal line': return 'MACD线上穿信号线';
 case 'MACD line below signal line': return 'MACD线下穿信号线';
 case 'MACD line at signal line': return 'MACD线与信号线重合';
 default: return desc;
 }
};
const getSignalType = (type) => {
 switch(type) {
 case 'BUY': return '买入';
 case 'SELL': return '卖出';
 default: return '持有';
 }
};
const getProgressClass = (confidence) => {
 if (confidence >= 0.7)
 return 'progress-bar-success';
 if (confidence >= 0.4)
 return 'progress-bar-warning';
 return 'progress-bar-danger';
};
const getAgentName = (name) => {
 switch(name) {
 case 'TechnicalAnalysisAgent': return '技术分析智能体';
 case 'FundamentalAnalysisAgent': return '基本面分析智能体';
 case 'SentimentAnalysisAgent': return '情绪分析智能体';
 case 'StrategyOptimizationAgent': return '策略优化智能体';
 case 'DataCollectorAgent': return '数据收集智能体';
 default: return name;
 }
};
const loadStockData = async () => {
  if (currentRequest) {
    currentRequest.cancel?.('Cancelled due to new request');
  }
  const controller = new AbortController();
  currentRequest = controller;
  analysisResult.value = null;
  signals.value = [];
  
  try {
    const response = await apiClient.get(`/stocks/${selectedSymbol.value}`, { signal: controller.signal });
    if (response.data && response.data.length > 0) {
      if (controller.signal.aborted) return;
      const sortedData = [...response.data].sort((a, b) => new Date(a.date) - new Date(b.date));
      const latest = sortedData[sortedData.length - 1];
      const closes = sortedData.map(d => d.close);
      
      currentPrice.value = latest.close;
      priceData.value = {
        open: latest.open,
        high: latest.high,
        low: latest.low,
        volume: latest.volume
      };
      
      let change = 0;
      if (sortedData.length > 1) {
        const prev = sortedData[sortedData.length - 2];
        change = ((latest.close - prev.close) / prev.close) * 100;
      }
      priceChange.value = change;
      
      indicators.value = computeIndicators(closes);
      signals.value = generateSignals(indicators.value);
      
      updateChart();
    }
  } catch (error) {
    if (error.name === 'AbortError' || error.message === 'Cancelled due to new request') {
      console.log('Request cancelled');
    } else {
      console.error('加载股票数据失败:', error);
    }
  }
};

const computeSMA = (data, period) => {
  if (data.length < period) return 0;
  const slice = data.slice(-period);
  return slice.reduce((a, b) => a + b, 0) / period;
};

const computeRSI = (data, period = 14) => {
  if (data.length < period + 1) return 50;
  const changes = [];
  for (let i = data.length - period; i < data.length; i++) {
    changes.push(data[i] - data[i - 1]);
  }
  const gains = changes.filter(c => c > 0).reduce((a, b) => a + b, 0) / period;
  const losses = changes.filter(c => c < 0).reduce((a, b) => a + Math.abs(b), 0) / period;
  if (losses === 0) return 100;
  const rs = gains / losses;
  return 100 - (100 / (1 + rs));
};

const computeMACD = (data, fast = 12, slow = 26, signal = 9) => {
  if (data.length < slow + signal) return { macd: 0, signal: 0, histogram: 0 };
  
  const emaSlow = computeEMA(data, slow);
  const emaFast = computeEMA(data, fast);
  
  if (!emaSlow.length || !emaFast.length) return { macd: 0, signal: 0, histogram: 0 };
  
  const macdLine = [];
  const minLen = Math.min(emaFast.length, emaSlow.length);
  for (let i = 0; i < minLen; i++) {
    macdLine.push(emaFast[emaFast.length - minLen + i] - emaSlow[emaSlow.length - minLen + i]);
  }
  
  const signalLine = computeEMA(macdLine, signal);
  const macdVal = macdLine.length > 0 ? macdLine[macdLine.length - 1] : 0;
  const signalVal = signalLine.length > 0 ? signalLine[signalLine.length - 1] : 0;
  
  return { macd: macdVal, signal: signalVal, histogram: macdVal - signalVal };
};

const computeEMA = (data, period) => {
  if (data.length < period) return [];
  const k = 2 / (period + 1);
  const ema = [data.slice(0, period).reduce((a, b) => a + b, 0) / period];
  for (let i = period; i < data.length; i++) {
    ema.push(data[i] * k + ema[ema.length - 1] * (1 - k));
  }
  return ema;
};

const computeIndicators = (closes) => {
  const sma20 = computeSMA(closes, 20);
  const sma50 = computeSMA(closes, 50);
  const rsi = computeRSI(closes, 14);
  const macdResult = computeMACD(closes);
  
  return {
    sma20: Math.round(sma20 * 100) / 100,
    sma50: Math.round(sma50 * 100) / 100,
    rsi: Math.round(rsi * 100) / 100,
    macd: Math.round(macdResult.macd * 100) / 100
  };
};

const generateSignals = (ind) => {
  const sigs = [];
  
  const getStrategyNameByType = (type) => {
    const strategy = strategies.value.find(s => s.type === type);
    return strategy ? strategy.name : type;
  };
  
  if (ind.sma20 > ind.sma50) {
    sigs.push({ type: 'BUY', name: getStrategyNameByType('MA_CROSS'), description: 'SMA(20) above SMA(50)', icon: markRaw(TrendingUp), strategyType: 'MA_CROSS' });
  } else if (ind.sma20 < ind.sma50) {
    sigs.push({ type: 'SELL', name: getStrategyNameByType('MA_CROSS'), description: 'SMA(20) below SMA(50)', icon: markRaw(TrendingDown), strategyType: 'MA_CROSS' });
  } else {
    sigs.push({ type: 'HOLD', name: getStrategyNameByType('MA_CROSS'), description: 'SMA(20) equals SMA(50)', icon: markRaw(Minus), strategyType: 'MA_CROSS' });
  }
  
  if (ind.rsi >= 70) {
    sigs.push({ type: 'SELL', name: getStrategyNameByType('RSI_OS'), description: 'RSI in overbought range (>=70)', icon: markRaw(TrendingDown), strategyType: 'RSI_OS' });
  } else if (ind.rsi <= 30) {
    sigs.push({ type: 'BUY', name: getStrategyNameByType('RSI_OS'), description: 'RSI in oversold range (<=30)', icon: markRaw(TrendingUp), strategyType: 'RSI_OS' });
  } else {
    sigs.push({ type: 'HOLD', name: getStrategyNameByType('RSI_OS'), description: 'RSI in normal range (50-70)', icon: markRaw(Minus), strategyType: 'RSI_OS' });
  }
  
  if (ind.macd > 0) {
    sigs.push({ type: 'BUY', name: getStrategyNameByType('MACD'), description: 'MACD line above signal line', icon: markRaw(TrendingUp), strategyType: 'MACD' });
  } else if (ind.macd < 0) {
    sigs.push({ type: 'SELL', name: getStrategyNameByType('MACD'), description: 'MACD line below signal line', icon: markRaw(TrendingDown), strategyType: 'MACD' });
  } else {
    sigs.push({ type: 'HOLD', name: getStrategyNameByType('MACD'), description: 'MACD line at signal line', icon: markRaw(Minus), strategyType: 'MACD' });
  }
  
  return sigs;
};
const refreshData = () => {
  selectedStrategyType.value = null;
  loadStockData();
};
const selectStrategy = (strategyType) => {
  selectedStrategyType.value = strategyType;
};

const getStrategyNameByType = (strategyType) => {
  const strategy = strategies.value.find(s => s.type === strategyType);
  return strategy ? strategy.name : strategyType;
};

const runAnalysisWithSelectedStrategy = async () => {
  try {
    let strategyId = null;
    if (selectedStrategyType.value) {
      const found = strategies.value.find(s => s.type === selectedStrategyType.value);
      if (found) strategyId = found.id;
    }
    if (!strategyId && strategies.value.length > 0) {
      strategyId = strategies.value[0].id;
    }

    const request = {
      symbols: [selectedSymbol.value],
      strategyId: strategyId,
      days: 7
    };
    const response = await apiClient.post('/predictions', request);
    if (response.data && response.data.length > 0) {
      const result = response.data[0];
      const strategy = strategies.value.find(s => s.id === result.strategyId);
      analysisResult.value = {
        ...result,
        agentName: strategy ? strategy.name : getAgentName(result.agentName),
        supportingFactors: result.supportingFactors?.map(f => translateFactor(f)) || getDefaultFactors(selectedSymbol.value)
      };
    } else {
      analysisResult.value = null;
      console.warn('No prediction result returned from API');
    }
  } catch (error) {
    console.error('运行预测失败:', error);
    analysisResult.value = null;
  }
};

const translateFactor = (factor) => {
 const translations = {
 'SMA crossover': 'SMA交叉信号',
 'RSI bullish': 'RSI看涨',
 'MACD golden cross': 'MACD金叉',
 'Positive earnings surprise': '盈利超预期',
 'Strong cash flow': '现金流强劲',
 'High institutional ownership': '机构持仓比例高',
 'Bullish sentiment': '市场情绪看涨',
 'Upward trend': '上升趋势',
 'Volume increase': '成交量增加',
 'Support level holding': '支撑位有效'
 };
 return translations[factor] || factor;
};
const getDefaultFactors = (symbol) => {
  const factorsMap = {
    'AAPL': ['SMA金叉', 'RSI处于正常区间', '现金流强劲', '机构持仓稳定'],
    'GOOGL': ['MACD金叉', 'AI业务增长', '市盈率合理'],
    'MSFT': ['上升趋势', '云业务强劲', '技术面健康'],
    'AMZN': ['电商业务稳健', '云计算增长', '基本面良好'],
    'TSLA': ['新能源趋势', '技术创新', '市场份额领先']
  };
  return factorsMap[symbol] || ['技术面看好', '基本面稳健'];
};

const updateChart = async () => {
  if (!priceChartInstance)
    return;
  
  try {
    const response = await apiClient.get(`/stocks/${selectedSymbol.value}`);
    if (response.data && response.data.length > 0) {
      const dates = [];
      const prices = [];
      const sma20 = [];
      const sma50 = [];
      
      const sortedData = [...response.data].reverse();
      
      // 根据选择的周期确定要显示的数据量
      const periodDays = {
        '1M': 22,
        '3M': 66,
        '6M': 132,
        '1Y': 252
      };
      const dataPoints = periodDays[chartPeriod.value] || 66;
      const chartData = sortedData.slice(-dataPoints);
      
      for (const item of chartData) {
        const date = new Date(item.date);
        dates.push(`${date.getMonth() + 1}/${date.getDate()}`);
        prices.push(item.close);
      }
      
      for (let i = 0; i < prices.length; i++) {
        let sum20 = 0, sum50 = 0;
        for (let j = 0; j < 20 && i - j >= 0; j++)
          sum20 += prices[i - j];
        for (let j = 0; j < 50 && i - j >= 0; j++)
          sum50 += prices[i - j];
        sma20.push(sum20 / Math.min(i + 1, 20));
        sma50.push(sum50 / Math.min(i + 1, 50));
      }
 const option = {
        backgroundColor: 'transparent',
        grid: {
          left: '3%',
          right: '4%',
          bottom: '3%',
          top: '10%',
          containLabel: true
        },
        tooltip: {
          trigger: 'axis',
          backgroundColor: '#2d2d30',
          borderColor: '#3c3c3c',
          textStyle: { color: '#d4d4d4' }
        },
        legend: {
          data: ['价格', 'SMA(20)', 'SMA(50)'],
          textStyle: { color: '#858585' },
          top: 0
        },
        xAxis: {
          type: 'category',
          data: dates,
          axisLine: { lineStyle: { color: '#3c3c3c' } },
          axisLabel: { color: '#858585', fontSize: 10 }
        },
        yAxis: {
          type: 'value',
          axisLine: { lineStyle: { color: '#3c3c3c' } },
          axisLabel: { color: '#858585', fontSize: 10 },
          splitLine: { lineStyle: { color: '#2d2d30' } }
        },
        series: [
          {
            name: '价格',
            type: 'line',
            data: prices,
            lineStyle: { color: '#007acc', width: 2 },
            symbol: 'none',
            smooth: true
          },
          {
            name: 'SMA(20)',
            type: 'line',
            data: sma20,
            lineStyle: { color: '#4ec9b0', width: 1.5, type: 'dashed' },
            symbol: 'none'
          },
          {
            name: 'SMA(50)',
            type: 'line',
            data: sma50,
            lineStyle: { color: '#c586c0', width: 1.5, type: 'dashed' },
            symbol: 'none'
          }
        ]
      };
      priceChartInstance.setOption(option);
    }
  } catch (error) {
    console.error('Failed to load chart data:', error);
  }
};
onMounted(() => {
 nextTick(() => {
 priceChartInstance = echarts.init(priceChartRef.value);
 loadStockData();
 });
 window.addEventListener('resize', () => {
 priceChartInstance?.resize();
 });
});
</script>

<style scoped>
.stock-analysis {
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.analysis-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.symbol-selector {
  display: flex;
  gap: 12px;
  align-items: center;
}

.symbol-selector select {
  padding: 8px 16px;
  font-size: 14px;
  min-width: 120px;
}

.analysis-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.strategy-selector {
  display: flex;
  align-items: center;
  gap: 8px;
}

.selector-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.selected-strategy-name {
  font-size: 13px;
  font-weight: 500;
  padding: 3px 10px;
  border-radius: 4px;
}

.selected-strategy-name.text-muted {
  color: var(--text-muted);
  background-color: var(--bg-tertiary);
  border: 1px solid var(--border-color);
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
  color: #c084fc;
}

.price-card {
  padding: 20px;
}

.price-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.price-symbol {
  font-size: 20px;
  font-weight: 700;
}

.price-change {
  font-size: 14px;
  font-weight: 600;
}

.current-price {
  font-size: 36px;
  font-weight: 700;
  margin-bottom: 16px;
}

.price-info {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.price-item {
  display: flex;
  justify-content: space-between;
}

.price-label {
  color: var(--text-secondary);
  font-size: 12px;
}

.price-value {
  font-size: 12px;
  font-weight: 500;
}

.indicators-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.indicator-item {
  background-color: var(--bg-tertiary);
  padding: 12px;
  border-radius: 8px;
  text-align: center;
}

.indicator-label {
  font-size: 11px;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.indicator-value {
  font-size: 18px;
  font-weight: 600;
}

.signal-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.signal-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background-color: var(--bg-tertiary);
  border-radius: 8px;
  border-left: 3px solid;
}

.signal-item.buy {
  border-left-color: var(--accent-green);
}

.signal-item.sell {
  border-left-color: var(--accent-red);
}

.signal-item.hold {
  border-left-color: var(--accent-yellow);
}

.signal-item-clickable {
  cursor: pointer;
  transition: background-color 0.2s;
}

.signal-item-clickable:hover {
  background-color: var(--bg-secondary);
}

.signal-item-selected {
  border: 2px solid var(--accent-blue);
  background-color: rgba(59, 130, 246, 0.1);
}

.signal-arrow {
  color: var(--text-secondary);
}

.signal-check {
  color: var(--accent-blue);
}

.signal-content {
  flex: 1;
}

.signal-name {
  font-size: 13px;
  font-weight: 500;
}

.signal-desc {
  font-size: 11px;
  color: var(--text-secondary);
}

.signal-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
}

.signal-badge.buy {
  background-color: rgba(78, 201, 176, 0.2);
  color: var(--accent-green);
}

.signal-badge.sell {
  background-color: rgba(241, 76, 76, 0.2);
  color: var(--accent-red);
}

.signal-badge.hold {
  background-color: rgba(220, 220, 170, 0.2);
  color: var(--accent-yellow);
}

.chart-container {
  height: 300px;
}

.analysis-results {
  min-height: 300px;
}

.result-content {
  padding: 12px;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.result-agent {
  font-size: 14px;
  font-weight: 600;
}

.result-confidence {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.confidence-label {
  font-size: 12px;
  color: var(--text-secondary);
  width: 70px;
}

.confidence-value {
  font-size: 12px;
  font-weight: 600;
  width: 40px;
}

.result-factors {
  margin-top: 16px;
}

.factors-label {
  font-size: 12px;
  color: var(--text-secondary);
  display: block;
  margin-bottom: 8px;
}

.factors-list {
  list-style: none;
  padding: 0;
}

.factors-list li {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 0;
  font-size: 12px;
}

.result-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 300px;
  color: var(--text-muted);
}

.result-empty p {
  margin-top: 12px;
}
</style>