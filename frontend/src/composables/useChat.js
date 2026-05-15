import { ref } from 'vue';
import { apiClient, stockApi, chatApi } from '../services/api';

const availableSymbols = ref(['AAPL', 'GOOGL', 'MSFT', 'AMZN', 'TSLA']);
const stockDataCache = ref({});
const messages = ref([]);
const isTyping = ref(false);

export function useChat() {

  const loadAvailableSymbols = async () => {
    try {
      const response = await stockApi.getAllSymbols();
      if (response.data && response.data.length > 0) {
        availableSymbols.value = response.data;
      }
    } catch (error) {
      console.error('获取股票列表失败:', error);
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

  const getRecommendationClass = (recommendation) => {
    switch (recommendation) {
      case 'BUY': return 'success';
      case 'SELL': return 'danger';
      default: return 'warning';
    }
  };

  const getRecommendationText = (recommendation) => {
    switch (recommendation) {
      case 'BUY': return '买入';
      case 'SELL': return '卖出';
      default: return '持有';
    }
  };

  const getProgressClass = (confidence) => {
    if (confidence >= 0.7) return 'progress-bar-success';
    if (confidence >= 0.4) return 'progress-bar-warning';
    return 'progress-bar-danger';
  };

  const parseQuery = (query) => {
    const lowerQuery = query.toLowerCase().trim();
    let symbol = null;
    let action = 'unknown';
    let riskLevel = 'medium';
    let principal = 10000;
    let marketCondition = '中性';

    for (const sym of availableSymbols.value) {
      if (lowerQuery.includes(sym.toLowerCase())) {
        symbol = sym;
        break;
      }
    }

    const strategyKeywords = [
      '策略', '投资策略', '方案', '组合', '配置', '怎么投资', '如何配置',
      '仓位', '分散', '分配', '资产', '本金', '投入', '投资规划', '理财',
      '怎么分配', '怎么投', '资金配置', '怎么买', '买卖策略', '投资建议',
      '如何分配', '如何投资', '资金管理', '资产配置', '怎么操作', '怎么安排'
    ];
    const analyzeKeywords = ['分析', '评估', '投资价值', '怎么样', '如何', '好不好', '研究', '评测', '诊断'];
    const recommendKeywords = ['推荐', '建议', '买什么', '有什么好', '可以买', '推荐一只', '值得买', '哪些值得'];
    const indicatorKeywords = ['指标', '技术', 'k线', '均线', 'macd', 'rsi', '布林带', '技术面'];
    const predictKeywords = ['预测', '未来', '会涨', '会跌', '预期', '走势', '能涨', '会跌到'];
    const viewKeywords = ['查看', '价格', '多少', '现在', '显示', '告诉', '多少一股', '行情', '数据', '股价'];

    // 本金+风险相关词 = 强策略信号
    const moneyTerms = ['本金', '万金', '资产', '资金', '投入', '分配', '配置'];
    const riskTerms = ['保守', '稳健', '进取', '激进', '低风险', '高风险', '中等风险', '安全', '冒险'];
    const hasMoneyIntent = moneyTerms.some(p => lowerQuery.includes(p));
    const hasRiskIntent = riskTerms.some(p => lowerQuery.includes(p));
    const hasStrategyKeyword = strategyKeywords.some(p => lowerQuery.includes(p));
    const hasAnalyzeKeyword = analyzeKeywords.some(p => lowerQuery.includes(p));
    const hasRecommendKeyword = recommendKeywords.some(p => lowerQuery.includes(p));
    const hasIndicatorKeyword = indicatorKeywords.some(p => lowerQuery.includes(p));
    const hasPredictKeyword = predictKeywords.some(p => lowerQuery.includes(p));
    const hasViewKeyword = viewKeywords.some(p => lowerQuery.includes(p));

    // 强策略信号：金钱+风险 或 明确策略关键词（优先级最高）
    if ((hasMoneyIntent && hasRiskIntent) || hasStrategyKeyword) {
      action = 'strategy';
    } else if (hasAnalyzeKeyword || (hasRecommendKeyword && symbol)) {
      action = 'analyze';
    } else if (hasRecommendKeyword) {
      action = 'recommend';
    } else if (hasIndicatorKeyword) {
      action = 'indicators';
    } else if (hasPredictKeyword) {
      action = 'predict';
    } else if (hasViewKeyword || (symbol && action === 'unknown')) {
      action = 'view';
    }

    if (lowerQuery.includes('保守') || lowerQuery.includes('低风险') || lowerQuery.includes('稳健') || lowerQuery.includes('安全')) {
      riskLevel = 'low';
    } else if (lowerQuery.includes('进取') || lowerQuery.includes('高风险') || lowerQuery.includes('激进') || lowerQuery.includes('冒险')) {
      riskLevel = 'high';
    } else if (lowerQuery.includes('中等') || lowerQuery.includes('平衡')) {
      riskLevel = 'medium';
    }

    const principalMatch = lowerQuery.match(/(\d+(?:\.\d+)?)\s*(万|万元|元|亿)/);
    if (principalMatch) {
      let num = parseFloat(principalMatch[1]);
      if (principalMatch[2] === '万' || principalMatch[2] === '万元') {
        principal = num * 10000;
      } else if (principalMatch[2] === '亿') {
        principal = num * 100000000;
      } else {
        principal = num;
      }
    }

    if (lowerQuery.includes('牛市') || lowerQuery.includes('上涨') || lowerQuery.includes('看涨') || lowerQuery.includes('好行情')) {
      marketCondition = '牛市';
    } else if (lowerQuery.includes('熊市') || lowerQuery.includes('下跌') || lowerQuery.includes('看跌') || lowerQuery.includes('坏行情')) {
      marketCondition = '熊市';
    }

    return { symbol, action, riskLevel, principal, marketCondition, rawQuery: query };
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

  const generateResponse = async (parsed) => {
    const { symbol, action, riskLevel, principal, marketCondition } = parsed;

    if (action === 'strategy') {
      try {
        const response = await apiClient.post('/strategy/generate', {
          riskLevel,
          principal,
          marketCondition
        });
        if (response.data && response.data.data) {
          return {
            text: '已为您生成投资策略：',
            data: { type: 'investmentStrategy', content: response.data.data }
          };
        }
      } catch (error) {
        console.error('生成策略失败:', error);
      }
      // 后端无响应时，生成股票推荐的默认策略建议
      const amountWan = (principal / 10000).toFixed(0);
      const riskText = riskLevel === 'low' ? '保守型' : riskLevel === 'high' ? '进取型' : '平衡型';
      const suggestions = generateStrategySuggestion(riskLevel, principal, marketCondition);
      return {
        text: `根据当前市场行情，为您生成${riskText}投资建议（本金${amountWan}万）：`,
        data: { type: 'investmentStrategy', content: suggestions }
      };
    }

    if (action === 'unknown' && !symbol) {
      return {
        text: '您好！我是您的股票分析助手，可以帮您：\n• 查看股票行情（如"查看 AAPL"）\n• 分析投资价值（如"分析 MSFT"）\n• 推荐股票（如"推荐一只股票"）\n• 技术指标（如"GOOGL 的技术指标"）\n• 生成投资策略（如"10万本金，保守型投资策略"）',
        data: null
      };
    }

    if (action === 'recommend') {
      return {
        text: '根据当前市场分析，为您推荐以下股票：',
        data: {
          type: 'recommendation',
          stocks: [
            { symbol: 'AAPL', action: '买入', reason: 'SMA金叉信号，基本面稳健' },
            { symbol: 'MSFT', action: '买入', reason: '云业务增长强劲，上升趋势' },
            { symbol: 'NVDA', action: '买入', reason: 'AI芯片需求旺盛，持续增长' },
            { symbol: 'GOOGL', action: '持有', reason: 'AI前景看好，短期有调整压力' },
            { symbol: 'AMZN', action: '持有', reason: '电商稳健，云计算增长稳定' }
          ]
        }
      };
    }

    if (!symbol) {
      return {
        text: '请指定要查询的股票代码。例如：\n• 查看 AAPL\n• 分析 MSFT\n• GOOGL 的技术指标\n\n目前支持的股票：' + availableSymbols.value.slice(0, 10).join('、') + '等',
        data: null
      };
    }

    if (action === 'view' || action === 'indicators' || action === 'predict' || action === 'analyze') {
      let stockData = stockDataCache.value[symbol];
      if (!stockData) {
        try {
          const response = await apiClient.get(`/stocks/${symbol}`);
          if (response.data && response.data.length > 0) {
            const latest = response.data[0];
            let change = 0;
            if (response.data.length > 1) {
              change = ((latest.close - response.data[1].close) / response.data[1].close) * 100;
            }
            stockData = {
              symbol: symbol,
              price: latest.close,
              open: latest.open,
              high: latest.high,
              low: latest.low,
              volume: latest.volume,
              change: change
            };
          }
        } catch (error) {
          console.error('获取股票数据失败:', error);
        }
      }
      if (!stockData) {
        return {
          text: `抱歉，无法获取 ${symbol} 的股票数据，请稍后重试。`,
          data: null
        };
      }
      stockDataCache.value[symbol] = stockData;

      if (action === 'analyze' || action === 'predict') {
        let analysis = null;
        try {
          const response = await apiClient.post('/predictions/analyze', [symbol]);
          if (response.data) {
            analysis = {
              symbol: response.data.symbol || symbol,
              recommendation: response.data.recommendation || 'HOLD',
              confidence: response.data.confidence || 0.75,
              factors: response.data.supportingFactors || getDefaultFactors(symbol)
            };
          }
        } catch (error) {
          console.error('分析失败:', error);
        }
        if (analysis) {
          return {
            text: `对 ${analysis.symbol} 的投资分析结果：`,
            data: { type: 'analysis', ...analysis }
          };
        }
      }

      return {
        text: `以下是 ${symbol} 的最新股票数据：`,
        data: { type: 'stock', ...stockData }
      };
    }

    return {
      text: `已为您查询 ${symbol} 的信息。`,
      data: null
    };
  };

  const generateStrategySuggestion = (riskLevel, principal, marketCondition) => {
    const amountWan = (principal / 10000).toFixed(0);
    const lines = [];

    lines.push(`💰 投入资金：${amountWan}万元`);
    lines.push('');

    if (riskLevel === 'low') {
      const bondPct = 60, stockPct = 30, cashPct = 10;
      lines.push(`📊 资产配置建议（保守型）：`);
      lines.push(`• 债券/固收类：${bondPct}%（约${(principal*bondPct/100/10000).toFixed(1)}万）`);
      lines.push(`• 大盘蓝筹股：${stockPct}%（约${(principal*stockPct/100/10000).toFixed(1)}万）`);
      lines.push(`• 现金储备：${cashPct}%（约${(principal*cashPct/100/10000).toFixed(1)}万）`);
      lines.push('');
      lines.push('📈 推荐个股（低风险）：');
      lines.push('• AAPL - 基本面稳健，现金流强劲');
      lines.push('• MSFT - 云业务稳定增长');
      lines.push('• JNJ - 医疗健康，防御性强');
      lines.push('• KO - 消费必需品，分红稳定');
    } else if (riskLevel === 'high') {
      const stockPct = 70, cryptoPct = 15, cashPct = 15;
      lines.push(`📊 资产配置建议（进取型）：`);
      lines.push(`• 成长型股票：${stockPct}%（约${(principal*stockPct/100/10000).toFixed(1)}万）`);
      lines.push(`• 加密/另类资产：${cryptoPct}%（约${(principal*cryptoPct/100/10000).toFixed(1)}万）`);
      lines.push(`• 现金储备：${cashPct}%（约${(principal*cashPct/100/10000).toFixed(1)}万）`);
      lines.push('');
      lines.push('📈 推荐个股（高风险高回报）：');
      lines.push('• NVDA - AI芯片龙头，高增长');
      lines.push('• TSLA - 新能源+AI驱动');
      lines.push('• AMD - 芯片赛道，波动较大');
      lines.push('• META - 元宇宙布局领先');
    } else {
      const stockPct = 50, bondPct = 35, cashPct = 15;
      lines.push(`📊 资产配置建议（平衡型）：`);
      lines.push(`• 股票类：${stockPct}%（约${(principal*stockPct/100/10000).toFixed(1)}万）`);
      lines.push(`• 债券/固收类：${bondPct}%（约${(principal*bondPct/100/10000).toFixed(1)}万）`);
      lines.push(`• 现金储备：${cashPct}%（约${(principal*cashPct/100/10000).toFixed(1)}万）`);
      lines.push('');
      lines.push('📈 推荐个股（平衡配置）：');
      lines.push('• AAPL - 核心持仓');
      lines.push('• GOOGL - AI成长标的');
      lines.push('• AMZN - 电商+云计算');
      lines.push('• JPM - 金融蓝筹');
    }

    lines.push('');
    lines.push('⚠️ 风险提示：');
    lines.push('• 以上仅为参考建议，不构成投资指导');
    lines.push('• 投资有风险，入市需谨慎');
    lines.push('• 建议定期审视和调整投资组合');

    return lines.join('\n');
  };

  const sendMessage = async (inputText) => {
    const message = inputText.trim();
    if (!message) return;

    messages.value.push({
      type: 'user',
      text: message,
      time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
      data: null
    });
    chatApi.saveMessage('user', message).catch(e => console.error('Save msg failed:', e));

    isTyping.value = true;

    try {
      const parsed = parseQuery(message);
      await new Promise(resolve => setTimeout(resolve, 800));
      const response = await generateResponse(parsed);

      messages.value.push({
        type: 'bot',
        text: response.text,
        time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
        data: response.data
      });
      chatApi.saveMessage('bot', response.text).catch(e => console.error('Save msg failed:', e));
    } catch (error) {
      console.error('AI响应失败:', error);
      messages.value.push({
        type: 'bot',
        text: '抱歉，服务暂时不可用。请稍后再试。',
        time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
        data: null
      });
    }

    isTyping.value = false;
  };

  const clearMessages = () => {
    messages.value = [];
    chatApi.clearMessages().catch(e => console.error('Clear msg failed:', e));
  };

  const loadMessages = () => {
    chatApi.getMessages().then(response => {
      if (response.data && response.data.data) {
        messages.value = response.data.data;
      }
    }).catch(e => console.error('Load chat failed:', e));
  };

  return {
    availableSymbols,
    stockDataCache,
    messages,
    isTyping,
    loadAvailableSymbols,
    formatVolume,
    getRecommendationClass,
    getRecommendationText,
    getProgressClass,
    parseQuery,
    generateResponse,
    sendMessage,
    clearMessages,
    loadMessages
  };
}
