package com.example.stock.service;

import com.example.stock.dto.AgentResponseDTO;
import com.example.stock.dto.PredictionRequestDTO;
import com.example.stock.dto.PredictionResultDTO;
import com.example.stock.dto.StrategyDTO;
import com.example.stock.entity.PredictionResult;
import com.example.stock.entity.StockData;
import com.example.stock.repository.PredictionResultRepository;
import com.example.stock.repository.StockDataRepository;
import com.example.stock.repository.StrategyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionService {
    
    private final PredictionResultRepository predictionResultRepository;
    private final StockDataRepository stockDataRepository;
    private final StrategyRepository strategyRepository;
    private final YfinanceService yfinanceService;
    
    private static class PredictionCache {
        AgentResponseDTO analysis;
        LocalDateTime cacheTime;
        long dataVersion;
    }
    
    private final Map<String, PredictionCache> analysisCache = new ConcurrentHashMap<>();
    
    private long getDataVersion(String symbol) {
        return stockDataRepository.countBySymbol(symbol);
    }
    
    public AgentResponseDTO runAnalysis(String symbol) {
        log.info("Running analysis for symbol: {}", symbol);
        ensureDataAvailable(symbol, 120);
        
        long currentVersion = getDataVersion(symbol);
        PredictionCache cache = analysisCache.get(symbol);
        
        if (cache != null && cache.dataVersion == currentVersion) {
            log.info("Cache hit for analysis: {}", symbol);
            return cache.analysis;
        }
        
        log.info("Cache miss for analysis: {}, running new analysis", symbol);
        
        StrategyDTO defaultStrategy = strategyRepository.findAll().stream()
                .findFirst()
                .map(s -> StrategyDTO.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .type(s.getType())
                        .description(s.getDescription())
                        .params(s.getParams())
                        .build())
                .orElse(StrategyDTO.builder().name("默认策略").type("ENSEMBLE").build());
        
        AgentResponseDTO analysis = generateAnalysis(symbol, defaultStrategy);
        
        cache = new PredictionCache();
        cache.analysis = analysis;
        cache.dataVersion = currentVersion;
        cache.cacheTime = LocalDateTime.now();
        analysisCache.put(symbol, cache);
        
        return analysis;
    }
    
    private AgentResponseDTO generateAnalysis(String symbol, StrategyDTO strategy) {
        List<StockData> allData = stockDataRepository.findBySymbolOrderByDateDesc(symbol);
        if (allData == null || allData.size() < 20) {
            return AgentResponseDTO.builder()
                    .agentName(strategy.getName())
                    .agentType(strategy.getType())
                    .result(symbol + " " + strategy.getName() + "\n\n数据不足（需要至少20个交易日数据），无法进行完整分析")
                    .confidence(0.3)
                    .recommendation("HOLD")
                    .symbol(symbol)
                    .build();
        }

        int analysisDays = Math.min(60, allData.size());
        List<StockData> recentData = new ArrayList<>(allData.subList(0, analysisDays));
        Collections.reverse(recentData);

        // --- 数据收集 ---
        double latestPrice = recentData.get(recentData.size() - 1).getClose();
        double priceMin = recentData.stream().mapToDouble(StockData::getLow).min().orElse(latestPrice);
        double priceMax = recentData.stream().mapToDouble(StockData::getHigh).max().orElse(latestPrice);

        // --- 技术分析 ---
        double sma20 = calculateSMA(recentData, 20);
        double sma50 = calculateSMA(recentData, Math.min(50, recentData.size()));
        double rsi = calculateRSI(recentData);
        double macd = calculateMACD(recentData);
        String techRecommendation = "持有";
        double techScore = 0.5;
        if (sma20 > sma50) { techRecommendation = "买入"; techScore = 0.7; }
        else if (sma20 < sma50) { techRecommendation = "卖出"; techScore = 0.3; }
        if (rsi < 30) { techRecommendation = "买入"; techScore = 0.8; }
        else if (rsi > 70) { techRecommendation = "卖出"; techScore = 0.2; }

        // --- 基本面分析 ---
        double avgVolume = recentData.stream().mapToDouble(StockData::getVolume).average().orElse(0);
        double volatility = calculateVolatility(recentData);
        double trend = calculateTrend(recentData);
        double trendStrength = Math.abs(trend);
        String fundRecommendation = "持有";
        double fundScore = 0.5;
        if (trend > 0.003) { fundRecommendation = "买入"; fundScore = 0.7; }
        else if (trend < -0.003) { fundRecommendation = "卖出"; fundScore = 0.3; }

        // --- 情绪分析 ---
        double priceMomentum = calculatePriceMomentum(recentData);
        double volumeSentiment = calculateVolumeSentiment(recentData);
        double volatilitySentiment = 1.0 - Math.min(volatility / 0.5, 1.0);
        double overallSentiment = (priceMomentum * 0.5 + volumeSentiment * 0.3 + volatilitySentiment * 0.2);
        String sentRecommendation = "持有";
        double sentScore = 0.5;
        if (overallSentiment > 0.5) { sentRecommendation = "买入"; sentScore = 0.7; }
        else if (overallSentiment < 0.3) { sentRecommendation = "卖出"; sentScore = 0.3; }

        // --- 策略优化 ---
        int optimalShortSMA = findOptimalShortSMA(recentData);
        int optimalLongSMA = findOptimalLongSMA(recentData, optimalShortSMA);
        double profitFactor = calculateProfitFactor(recentData, optimalShortSMA, optimalLongSMA);
        String stratRecommendation = "持有";
        double stratScore = 0.5;
        if (profitFactor > 1.5) { stratRecommendation = "买入"; stratScore = 0.8; }
        else if (profitFactor > 1.0) { stratRecommendation = "买入"; stratScore = 0.6; }
        else if (profitFactor < 0.5) { stratRecommendation = "卖出"; stratScore = 0.2; }

        // --- 根据策略类型调整权重 ---
        double techWeight = 0.30;
        double fundWeight = 0.25;
        double sentWeight = 0.20;
        double stratWeight = 0.25;
        
        String strategyType = strategy.getType();
        switch(strategyType) {
            case "MA_CROSS":
                // 均线交叉策略：主要依赖均线交叉信号
                techWeight = 0.55;
                fundWeight = 0.10;
                sentWeight = 0.10;
                stratWeight = 0.25;
                break;
            case "RSI_OS":
                // RSI超买超卖策略：主要依赖RSI指标
                techWeight = 0.15;
                fundWeight = 0.10;
                sentWeight = 0.10;
                stratWeight = 0.65;  // 策略优化部分包含RSI逻辑
                break;
            case "MACD":
                // MACD策略：主要依赖MACD指标
                techWeight = 0.60;
                fundWeight = 0.10;
                sentWeight = 0.10;
                stratWeight = 0.20;
                break;
            case "ENSEMBLE":
                // 多智能体集成策略：均衡权重
                techWeight = 0.25;
                fundWeight = 0.25;
                sentWeight = 0.25;
                stratWeight = 0.25;
                break;
            default:
                // 默认权重
                break;
        }

        double buyScore = 0, sellScore = 0, holdScore = 0;

        // Technical
        if ("买入".equals(techRecommendation)) buyScore += techScore * techWeight;
        else if ("卖出".equals(techRecommendation)) sellScore += (1 - techScore) * techWeight;
        else holdScore += techWeight;
        // Fundamental
        if ("买入".equals(fundRecommendation)) buyScore += fundScore * fundWeight;
        else if ("卖出".equals(fundRecommendation)) sellScore += (1 - fundScore) * fundWeight;
        else holdScore += fundWeight;
        // Sentiment
        if ("买入".equals(sentRecommendation)) buyScore += sentScore * sentWeight;
        else if ("卖出".equals(sentRecommendation)) sellScore += (1 - sentScore) * sentWeight;
        else holdScore += sentWeight;
        // Strategy
        if ("买入".equals(stratRecommendation)) buyScore += stratScore * stratWeight;
        else if ("卖出".equals(stratRecommendation)) sellScore += (1 - stratScore) * stratWeight;
        else holdScore += stratWeight;

        String finalRecommendation = "HOLD";
        double finalConfidence = 0.5;
        if (buyScore > sellScore && buyScore > holdScore) { finalRecommendation = "BUY"; finalConfidence = Math.min(0.95, buyScore); }
        else if (sellScore > buyScore && sellScore > holdScore) { finalRecommendation = "SELL"; finalConfidence = Math.min(0.95, sellScore); }
        else { finalRecommendation = "HOLD"; finalConfidence = Math.min(0.95, holdScore); }

        String finalRecText = "持有";
        if ("BUY".equals(finalRecommendation)) finalRecText = "买入";
        else if ("SELL".equals(finalRecommendation)) finalRecText = "卖出";

        // --- 构建报告 ---
        StringBuilder result = new StringBuilder();
        result.append(symbol).append(" ").append(strategy.getName()).append("\n\n");

        result.append("【数据收集】\n");
        result.append("已收集 ").append(symbol).append(" 共").append(analysisDays).append("天的真实数据\n");
        result.append("最新价格: ").append(String.format("%.2f", latestPrice)).append("\n");
        result.append("价格区间: ").append(String.format("%.2f", priceMin)).append(" - ").append(String.format("%.2f", priceMax)).append("\n\n");

        result.append("【技术分析】\n");
        result.append(symbol).append(" 技术分析\n\n");
        result.append("SMA(20): ").append(String.format("%.2f", sma20)).append("\n");
        result.append("SMA(50): ").append(String.format("%.2f", sma50)).append("\n");
        result.append("RSI(14): ").append(String.format("%.2f", rsi)).append("\n");
        result.append("MACD: ").append(String.format("%.2f", macd)).append("\n\n");
        result.append("建议: ").append(techRecommendation).append("\n\n");

        result.append("【基本面分析】\n");
        result.append(symbol).append(" 基本面分析\n\n");
        result.append("平均成交量: ").append(formatLargeNumber(avgVolume)).append("\n");
        result.append("波动率: ").append(String.format("%.2f", volatility * 100)).append("%\n");
        result.append("趋势强度: ").append(String.format("%.2f", trendStrength)).append("\n\n");
        result.append("建议: ").append(fundRecommendation).append("\n\n");

        result.append("【情绪分析】\n");
        result.append(symbol).append(" 情绪分析\n\n");
        result.append("价格动量情绪: ").append(String.format("%.2f", priceMomentum)).append("\n");
        result.append("成交量情绪: ").append(String.format("%.2f", volumeSentiment)).append("\n");
        result.append("波动率情绪: ").append(String.format("%.2f", volatilitySentiment)).append("\n\n");
        result.append("整体情绪: ").append(String.format("%.2f", overallSentiment)).append("\n");
        result.append("建议: ").append(sentRecommendation).append("\n\n");

        result.append("【策略优化】\n");
        result.append(symbol).append(" 策略优化\n\n");
        result.append("最优短期SMA: ").append(optimalShortSMA).append("\n");
        result.append("最优长期SMA: ").append(optimalLongSMA).append("\n");
        result.append("盈利因子: ").append(String.format("%.2f", profitFactor)).append("\n\n");
        result.append("建议: ").append(stratRecommendation).append("\n\n");

        result.append("【综合建议】\n");
        result.append("策略: ").append(strategy.getName()).append("\n");
        result.append("加权买入评分: ").append(String.format("%.4f", buyScore)).append("\n");
        result.append("加权卖出评分: ").append(String.format("%.4f", sellScore)).append("\n");
        result.append("加权持有评分: ").append(String.format("%.4f", holdScore)).append("\n");
        result.append("最终建议: ").append(finalRecText);

        return AgentResponseDTO.builder()
                .agentName(strategy.getName())
                .agentType(strategy.getType())
                .result(result.toString())
                .confidence(finalConfidence)
                .recommendation(finalRecommendation)
                .symbol(symbol)
                .build();
    }

    private double calculateVolatility(List<StockData> data) {
        if (data.size() < 2) return 0;
        double sum = 0;
        for (int i = 1; i < data.size(); i++) {
            double ret = (data.get(i).getClose() - data.get(i - 1).getClose()) / data.get(i - 1).getClose();
            sum += ret * ret;
        }
        return Math.sqrt(sum / (data.size() - 1));
    }

    private double calculatePriceMomentum(List<StockData> data) {
        if (data.size() < 10) return 0.5;
        double recent = 0;
        double older = 0;
        int half = data.size() / 2;
        for (int i = 0; i < half; i++) recent += data.get(data.size() - 1 - i).getClose();
        for (int i = half; i < Math.min(data.size(), half * 2); i++) older += data.get(data.size() - 1 - i).getClose();
        recent /= half;
        older /= half;
        double ratio = recent / older;
        return Math.min(1.0, Math.max(0.0, (ratio - 0.95) / 0.2));
    }

    private double calculateVolumeSentiment(List<StockData> data) {
        if (data.size() < 10) return 0.5;
        double recentVol = 0;
        double olderVol = 0;
        int half = data.size() / 2;
        for (int i = 0; i < half; i++) recentVol += data.get(data.size() - 1 - i).getVolume();
        for (int i = half; i < Math.min(data.size(), half * 2); i++) olderVol += data.get(data.size() - 1 - i).getVolume();
        double ratio = olderVol > 0 ? recentVol / olderVol : 1.0;
        return Math.min(1.0, Math.max(0.0, ratio / 2.0));
    }

    private int findOptimalShortSMA(List<StockData> data) {
        int best = 10;
        double bestReturn = -Double.MAX_VALUE;
        for (int s = 5; s <= 20; s++) {
            double r = testSMACrossover(data, s, 50);
            if (r > bestReturn) { bestReturn = r; best = s; }
        }
        return best;
    }

    private int findOptimalLongSMA(List<StockData> data, int shortPeriod) {
        int best = 50;
        double bestReturn = -Double.MAX_VALUE;
        for (int l = Math.max(shortPeriod + 5, 30); l <= 60; l += 5) {
            double r = testSMACrossover(data, shortPeriod, l);
            if (r > bestReturn) { bestReturn = r; best = l; }
        }
        return best;
    }

    private double testSMACrossover(List<StockData> data, int shortPeriod, int longPeriod) {
        if (data.size() < longPeriod + 2) return 0;
        double ret = 1.0;
        boolean inPosition = false;
        for (int i = longPeriod; i < data.size(); i++) {
            double smaS = 0, smaL = 0;
            for (int j = 0; j < shortPeriod; j++) smaS += data.get(i - j).getClose();
            for (int j = 0; j < longPeriod; j++) smaL += data.get(i - j).getClose();
            smaS /= shortPeriod;
            smaL /= longPeriod;
            if (smaS > smaL && !inPosition) {
                inPosition = true;
            } else if (smaS < smaL && inPosition) {
                double tradeRet = data.get(i).getClose() / data.get(i - 1).getClose();
                ret *= Math.max(0.9, tradeRet);
                inPosition = false;
            }
        }
        return ret;
    }

    private double calculateProfitFactor(List<StockData> data, int shortPeriod, int longPeriod) {
        if (data.size() < longPeriod + 2) return 1.0;
        double grossProfit = 0, grossLoss = 0;
        double entryPrice = 0;
        boolean inPosition = false;
        for (int i = longPeriod; i < data.size(); i++) {
            double smaS = 0, smaL = 0;
            for (int j = 0; j < shortPeriod; j++) smaS += data.get(i - j).getClose();
            for (int j = 0; j < longPeriod; j++) smaL += data.get(i - j).getClose();
            smaS /= shortPeriod;
            smaL /= longPeriod;
            if (smaS > smaL && !inPosition) {
                entryPrice = data.get(i).getClose();
                inPosition = true;
            } else if (smaS < smaL && inPosition) {
                double pl = (data.get(i).getClose() - entryPrice) / entryPrice;
                if (pl > 0) grossProfit += pl;
                else grossLoss += Math.abs(pl);
                inPosition = false;
            }
        }
        if (grossLoss == 0) return grossProfit > 0 ? 99.0 : 1.0;
        return Math.min(99.0, grossProfit / grossLoss);
    }

    private String formatLargeNumber(double num) {
        if (num >= 1000000000) return String.format("%.2fB", num / 1000000000);
        if (num >= 1000000) return String.format("%.2fM", num / 1000000);
        if (num >= 1000) return String.format("%.1fK", num / 1000);
        return String.format("%.0f", num);
    }
    
    @Transactional
    public List<PredictionResultDTO> runPrediction(PredictionRequestDTO request, Long userId) {
        log.info("Running prediction for symbols: {}, strategyId: {}, days: {}, userId: {}", 
                request.getSymbols(), request.getStrategyId(), request.getDays(), userId);
        
        if (request.getStrategyId() == null) {
            log.error("Strategy ID is null");
            throw new IllegalArgumentException("策略ID不能为空");
        }
        
        if (request.getDays() == null || request.getDays() < 1 || request.getDays() > 90) {
            log.error("Invalid prediction days: {}", request.getDays());
            throw new IllegalArgumentException("预测天数必须在1-90之间");
        }
        
        // 获取策略信息，用于调整预测逻辑
        StrategyDTO strategy = strategyRepository.findById(request.getStrategyId())
                .map(s -> StrategyDTO.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .type(s.getType())
                        .params(s.getParams())
                        .build())
                .orElse(null);
        
        if (strategy == null) {
            log.error("Strategy not found with id: {}", request.getStrategyId());
            throw new IllegalArgumentException("策略不存在");
        }
        
        List<PredictionResultDTO> results = new ArrayList<>();
        LocalDateTime oneMinuteAgo = LocalDateTime.now().minusMinutes(1);
        
        for (String symbol : request.getSymbols()) {
            log.info("Processing symbol: {} with strategy: {}", symbol, strategy.getName());
            ensureDataAvailable(symbol, 120);
            
            // 分析报告依赖symbol和策略
            AgentResponseDTO analysis = getOrGenerateAnalysis(symbol, strategy);
            
            // 预测价格依赖days和策略，每次重新计算
            double predictedPrice = predictPrice(symbol, request.getDays(), strategy);
            
            if (predictedPrice <= 0.01) {
                log.error("Predicted price is too low ({}) for {}, using fallback", predictedPrice, symbol);
                throw new RuntimeException("无法为 " + symbol + " 生成有效预测，请确认该股票有足够的历史数据");
            }
            
            // 精准去重：仅删除 相同userId+相同symbol+相同strategyId+相同days+1分钟内的旧记录
            List<PredictionResult> recentSame = predictionResultRepository
                    .findByUserIdAndSymbolAndStrategyIdAndPredictionDaysAndPredictionDateAfter(
                            userId, symbol, request.getStrategyId(), request.getDays(), oneMinuteAgo);
            if (!recentSame.isEmpty()) {
                log.info("Found {} recent duplicate(s) for user{} {}/strategy{}/{}days, replacing", 
                        recentSame.size(), userId, symbol, request.getStrategyId(), request.getDays());
                predictionResultRepository.deleteAll(recentSame);
            }
            
            PredictionResult result = PredictionResult.builder()
                    .userId(userId)
                    .strategyId(request.getStrategyId())
                    .symbol(symbol)
                    .predictionDate(LocalDateTime.now())
                    .predictedPrice(predictedPrice)
                    .confidence(analysis.getConfidence())
                    .recommendation(analysis.getRecommendation())
                    .analysis(analysis.getResult())
                    .agentType(strategy.getType())
                    .predictionDays(request.getDays())
                    .build();
            
            PredictionResult saved = predictionResultRepository.save(result);
            results.add(toDTO(saved));
        }
        
        return results;
    }

    private AgentResponseDTO getOrGenerateAnalysis(String symbol, StrategyDTO strategy) {
        // 使用 symbol + strategyId 作为缓存键
        String cacheKey = symbol + "_" + strategy.getId();
        long currentVersion = getDataVersion(symbol);
        PredictionCache cache = analysisCache.get(cacheKey);
        if (cache != null && cache.dataVersion == currentVersion) {
            log.info("Analysis cache hit for: {} with strategy {}", symbol, strategy.getName());
            return cache.analysis;
        }
        log.info("Analysis cache miss for: {} with strategy {}, generating", symbol, strategy.getName());
        AgentResponseDTO analysis = generateAnalysis(symbol, strategy);
        cache = new PredictionCache();
        cache.analysis = analysis;
        cache.dataVersion = currentVersion;
        cache.cacheTime = LocalDateTime.now();
        analysisCache.put(cacheKey, cache);
        return analysis;
    }
    
    private void ensureDataAvailable(String symbol, int days) {
        long count = stockDataRepository.countBySymbol(symbol);
        if (count < days) {
            log.info("Insufficient data for {}, fetching REAL data from yfinance", symbol);
            yfinanceService.fetchAndSaveStockData(symbol, days);
        }
    }
    
    private double predictPrice(String symbol, Integer days, StrategyDTO strategy) {
        List<StockData> historicalData = stockDataRepository.findBySymbolOrderByDateDesc(symbol);
        
        if (historicalData == null || historicalData.isEmpty()) {
            log.warn("No historical data found for {}, cannot predict", symbol);
            return 0;
        }
        
        double currentPrice = historicalData.get(0).getClose();
        if (currentPrice <= 0) {
            log.warn("Current price is 0 or negative for {}, cannot predict", symbol);
            return 0;
        }
        
        if (historicalData.size() < 30) {
            log.warn("Only {} data points available for {}, using current price", historicalData.size(), symbol);
            return currentPrice;
        }
        
        int analysisDays = Math.min(60, historicalData.size());
        List<StockData> recentData = historicalData.subList(0, analysisDays);
        List<StockData> sortedData = new ArrayList<>(recentData);
        Collections.reverse(sortedData);
        
        double sma20 = calculateSMA(sortedData, 20);
        double sma50 = calculateSMA(sortedData, Math.min(50, sortedData.size()));
        double rsi = calculateRSI(sortedData);
        double macd = calculateMACD(sortedData);
        double trend = calculateTrend(sortedData);
        
        double recentHigh = sortedData.stream().mapToDouble(StockData::getHigh).max().orElse(currentPrice);
        double recentLow = sortedData.stream().mapToDouble(StockData::getLow).min().orElse(currentPrice);
        double meanPrice = sortedData.stream().mapToDouble(StockData::getClose).average().orElse(currentPrice);
        
        log.info("Technical indicators for {} with strategy {}: SMA20={}, SMA50={}, RSI={}, MACD={}, trend={}", 
                symbol, strategy.getName(), sma20, sma50, rsi, macd, trend);
        
        double predictedPrice = calculateTechnicalPrediction(currentPrice, sma20, sma50, rsi, macd, trend, days, meanPrice, strategy);
        
        double lowerBound = recentLow * 0.95;
        double upperBound = recentHigh * 1.05;
        if (lowerBound <= 0) lowerBound = currentPrice * 0.8;
        if (upperBound <= 0) upperBound = currentPrice * 1.2;
        predictedPrice = Math.max(lowerBound, Math.min(upperBound, predictedPrice));
        
        double result = Math.max(predictedPrice, 0.01);
        if (result <= 0.01) {
            log.warn("Predicted price too low for {}, falling back to current price", symbol);
            result = currentPrice;
        }
        
        log.info("Predicted price for {} in {} days with strategy {}: {} (current: {})", 
                symbol, days, strategy.getName(), result, currentPrice);
        
        return result;
    }
    
    private double calculateTechnicalPrediction(double currentPrice, double sma20, double sma50, 
                                               double rsi, double macd, double trend, 
                                               int days, double meanPrice, StrategyDTO strategy) {
        String strategyType = strategy.getType();
        log.info("Using strategy type: {} for prediction", strategyType);
        
        // 根据不同策略类型使用不同的预测算法
        switch(strategyType) {
            case "MA_CROSS":
                return predictWithMACross(currentPrice, sma20, sma50, trend, days, meanPrice);
            case "RSI_OS":
                return predictWithRSI(currentPrice, rsi, trend, days, meanPrice);
            case "MACD":
                return predictWithMACD(currentPrice, macd, sma20, trend, days, meanPrice);
            case "ENSEMBLE":
                return predictWithEnsemble(currentPrice, sma20, sma50, rsi, macd, trend, days, meanPrice);
            default:
                return predictWithEnsemble(currentPrice, sma20, sma50, rsi, macd, trend, days, meanPrice);
        }
    }
    
    /**
     * 均线交叉策略预测算法
     * 基于SMA20和SMA50的交叉信号进行预测
     */
    private double predictWithMACross(double currentPrice, double sma20, double sma50, 
                                      double trend, int days, double meanPrice) {
        // 均线交叉信号强度
        double crossSignal = 0;
        if (sma20 > sma50) {
            // 金叉：短期均线上穿长期均线，看涨
            crossSignal = (sma20 - sma50) / sma50 * 10;
        } else if (sma20 < sma50) {
            // 死叉：短期均线下穿长期均线，看跌
            crossSignal = (sma20 - sma50) / sma50 * 10;
        }
        
        // 趋势延续因子
        double trendFactor = 1 + trend * days * 0.8;
        
        // 均线偏离修正（价格回归均线）
        double smaDeviation = (currentPrice - sma20) / sma20;
        double meanReversion = -smaDeviation * 0.3 * Math.min(days / 14.0, 1.0);
        
        // 最终预测
        double predictedPrice = currentPrice * trendFactor * (1 + crossSignal * 0.02) * (1 + meanReversion);
        
        log.info("MA Cross prediction: current={}, sma20={}, sma50={}, trend={}, days={}, predicted={}", 
                currentPrice, sma20, sma50, trend, days, predictedPrice);
        
        return predictedPrice;
    }
    
    /**
     * RSI超买超卖策略预测算法
     * 基于RSI指标的超买超卖状态进行预测
     */
    private double predictWithRSI(double currentPrice, double rsi, 
                                   double trend, int days, double meanPrice) {
        // RSI信号：超卖时预期反弹，超买时预期回落
        double rsiSignal = 0;
        if (rsi < 30) {
            // 超卖区域，预期反弹
            rsiSignal = (30 - rsi) / 30 * 0.05;
        } else if (rsi > 70) {
            // 超买区域，预期回落
            rsiSignal = (70 - rsi) / 30 * 0.05;
        }
        
        // RSI趋势确认
        double rsiTrendFactor = 1;
        if (rsi < 50 && trend < 0) {
            rsiTrendFactor = 0.95; // 双重看跌确认
        } else if (rsi > 50 && trend > 0) {
            rsiTrendFactor = 1.05; // 双重看涨确认
        }
        
        // 均值回归（RSI回归50）
        double rsiReversion = (50 - rsi) / 100 * 0.1;
        
        // 最终预测
        double predictedPrice = currentPrice * (1 + rsiSignal * days) * rsiTrendFactor * (1 + rsiReversion);
        
        log.info("RSI prediction: current={}, rsi={}, trend={}, days={}, predicted={}", 
                currentPrice, rsi, trend, days, predictedPrice);
        
        return predictedPrice;
    }
    
    /**
     * MACD策略预测算法
     * 基于MACD指标进行预测
     */
    private double predictWithMACD(double currentPrice, double macd, double sma20,
                                   double trend, int days, double meanPrice) {
        // MACD信号强度
        double macdSignal = macd / sma20 * 5; // 归一化MACD信号
        
        // MACD趋势确认
        double macdTrendFactor = 1;
        if (macd > 0 && trend > 0) {
            macdTrendFactor = 1.03; // MACD和趋势同向看涨
        } else if (macd < 0 && trend < 0) {
            macdTrendFactor = 0.97; // MACD和趋势同向看跌
        }
        
        // 基础趋势预测
        double trendPrediction = currentPrice * (1 + trend * days * 0.5);
        
        // MACD动量调整
        double momentumAdjustment = currentPrice * macdSignal * (days / 14.0);
        
        // 最终预测
        double predictedPrice = trendPrediction * macdTrendFactor + momentumAdjustment;
        
        log.info("MACD prediction: current={}, macd={}, trend={}, days={}, predicted={}", 
                currentPrice, macd, trend, days, predictedPrice);
        
        return predictedPrice;
    }
    
    /**
     * 多智能体集成策略预测算法
     * 综合所有指标进行稳健预测
     */
    private double predictWithEnsemble(double currentPrice, double sma20, double sma50,
                                       double rsi, double macd, double trend, 
                                       int days, double meanPrice) {
        // 计算各指标信号
        double smaSignal = sma20 > sma50 ? 0.02 : (sma20 < sma50 ? -0.02 : 0);
        double rsiSignal = rsi < 30 ? 0.03 : (rsi > 70 ? -0.03 : 0);
        double macdSignal = macd > 0 ? 0.015 : -0.015;
        
        // 基础趋势预测
        double trendPrediction = currentPrice * (1 + trend * days);
        
        // 综合信号调整（均衡权重）
        double combinedSignal = (smaSignal * 0.25 + rsiSignal * 0.25 + macdSignal * 0.25);
        double signalAdjustment = currentPrice * combinedSignal * (days / 7.0);
        
        // 均值回归调整
        double meanReversionAdjustment = (meanPrice - currentPrice) * 0.25 * Math.min(days / 30.0, 1.0);
        
        // 最终预测
        double predictedPrice = trendPrediction + signalAdjustment + meanReversionAdjustment;
        
        log.info("Ensemble prediction: current={}, trend={}, days={}, predicted={}", 
                currentPrice, trend, days, predictedPrice);
        
        return predictedPrice;
    }
    
    private double calculateSMA(List<StockData> data, int period) {
        int size = Math.min(period, data.size());
        return data.subList(data.size() - size, data.size()).stream()
                .mapToDouble(StockData::getClose)
                .average()
                .orElse(0.0);
    }
    
    private double calculateRSI(List<StockData> data) {
        int period = 14;
        if (data.size() < period + 1) return 50.0;
        
        double avgGain = 0, avgLoss = 0;
        
        for (int i = data.size() - period - 1; i < data.size() - 1; i++) {
            double change = data.get(i + 1).getClose() - data.get(i).getClose();
            if (change > 0) avgGain += change;
            else avgLoss += Math.abs(change);
        }
        
        avgGain /= period;
        avgLoss /= period;
        
        if (avgLoss == 0) return 100;
        double rs = avgGain / avgLoss;
        return 100 - (100 / (1 + rs));
    }
    
    private double calculateMACD(List<StockData> data) {
        if (data.size() < 26) return 0.0;
        
        double ema12 = calculateEMA(data, 12);
        double ema26 = calculateEMA(data, 26);
        return ema12 - ema26;
    }
    
    private double calculateEMA(List<StockData> data, int period) {
        double alpha = 2.0 / (period + 1);
        double ema = data.get(data.size() - period).getClose();
        
        for (int i = data.size() - period + 1; i < data.size(); i++) {
            ema = alpha * data.get(i).getClose() + (1 - alpha) * ema;
        }
        
        return ema;
    }
    
    private double calculateTrend(List<StockData> data) {
        if (data.size() < 2) return 0.0;
        
        // 使用线性回归计算趋势斜率
        int n = data.size();
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
        
        for (int i = 0; i < n; i++) {
            double x = i;
            double y = data.get(i).getClose();
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }
        
        double slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
        double avgY = sumY / n;
        
        // 返回标准化的趋势值（相对于平均价格的变化率）
        return avgY != 0 ? slope / avgY : 0;
    }
    
    public List<PredictionResultDTO> getResultsByUserId(Long userId) {
        return predictionResultRepository.findByUserIdOrderByPredictionDateDesc(userId)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }
    
    public List<PredictionResultDTO> getResultsByUserIdAndSymbol(Long userId, String symbol) {
        return predictionResultRepository.findByUserIdAndSymbolOrderByPredictionDateDesc(userId, symbol)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public void deleteByUserId(Long userId) {
        predictionResultRepository.deleteByUserId(userId);
    }
    
    private PredictionResultDTO toDTO(PredictionResult entity) {
        return PredictionResultDTO.builder()
                .id(entity.getId())
                .strategyId(entity.getStrategyId())
                .symbol(entity.getSymbol())
                .predictionDate(entity.getPredictionDate())
                .predictedPrice(entity.getPredictedPrice())
                .confidence(entity.getConfidence())
                .recommendation(entity.getRecommendation())
                .analysis(entity.getAnalysis())
                .agentType(entity.getAgentType())
                .predictionDays(entity.getPredictionDays())
                .build();
    }
}
