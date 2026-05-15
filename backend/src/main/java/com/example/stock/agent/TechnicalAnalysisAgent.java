package com.example.stock.agent;

import com.example.stock.dto.AgentResponseDTO;
import com.example.stock.entity.StockData;
import com.example.stock.repository.StockDataRepository;
import com.example.stock.service.YfinanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TechnicalAnalysisAgent implements Agent {
    
    private final StockDataRepository stockDataRepository;
    private final YfinanceService yfinanceService;
    
    @Override
    public String getAgentName() {
        return "TechnicalAnalysisAgent";
    }
    
    @Override
    public String getAgentType() {
        return "TECHNICAL_ANALYSIS";
    }
    
    @Override
    public AgentResponseDTO execute(String symbol, Object... params) {
        log.info("TechnicalAnalysisAgent executing for symbol: {}", symbol);
        
        Pageable pageable = PageRequest.of(0, 60, Sort.by(Sort.Direction.DESC, "date"));
        List<StockData> data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();
        
        if (data.size() < 20) {
            log.info("Insufficient data for {}, fetching REAL data from yfinance", symbol);
            boolean success = yfinanceService.fetchAndSaveStockData(symbol, 60);
            if (success) {
                data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();
            }
        }
        
        if (data.size() < 20) {
            return AgentResponseDTO.builder()
                    .agentName(getAgentName())
                    .agentType(getAgentType())
                    .result("技术分析数据不足，无法获取真实数据")
                    .confidence(0.0)
                    .recommendation("NONE")
                    .supportingFactors(Arrays.asList("需要至少20个数据点", "请检查网络连接或稍后重试"))
                    .build();
        }
        
        List<String> factors = new ArrayList<>();
        StringBuilder result = new StringBuilder();
        result.append(symbol).append(" 技术分析报告\n\n");
        
        double sma20 = calculateSMA(data, 20);
        double sma50 = calculateSMA(data, 50);
        double rsi = calculateRSI(data);
        double macd = calculateMACD(data);
        
        result.append("SMA(20): ").append(String.format("%.2f", sma20)).append("\n");
        result.append("SMA(50): ").append(String.format("%.2f", sma50)).append("\n");
        result.append("RSI(14): ").append(String.format("%.2f", rsi)).append("\n");
        result.append("MACD: ").append(String.format("%.2f", macd)).append("\n\n");
        
        String recommendation = "HOLD";
        double confidence = 0.5;
        
        if (sma20 > sma50) {
            factors.add("SMA(20)高于SMA(50) - 看涨信号");
            recommendation = "BUY";
            confidence += 0.15;
        } else if (sma20 < sma50) {
            factors.add("SMA(20)低于SMA(50) - 看跌信号");
            recommendation = "SELL";
            confidence -= 0.1;
        }
        
        if (rsi < 30) {
            factors.add("RSI低于30 - 超卖状态");
            recommendation = "BUY";
            confidence += 0.1;
        } else if (rsi > 70) {
            factors.add("RSI高于70 - 超买状态");
            recommendation = "SELL";
            confidence -= 0.1;
        }
        
        if (macd > 0) {
            factors.add("MACD为正 - 看涨动能");
            confidence += 0.05;
        } else {
            factors.add("MACD为负 - 看跌动能");
            confidence -= 0.05;
        }
        
        String recText = "持有";
        if ("BUY".equals(recommendation)) recText = "买入";
        else if ("SELL".equals(recommendation)) recText = "卖出";
        result.append("建议: ").append(recText);
        
        return AgentResponseDTO.builder()
                .agentName(getAgentName())
                .agentType(getAgentType())
                .result(result.toString())
                .confidence(Math.min(1.0, Math.max(0.0, confidence)))
                .recommendation(recommendation)
                .supportingFactors(factors)
                .build();
    }
    
    private double calculateSMA(List<StockData> data, int period) {
        int size = Math.min(period, data.size());
        return data.subList(0, size).stream()
                .mapToDouble(StockData::getClose)
                .average()
                .orElse(0.0);
    }
    
    private double calculateRSI(List<StockData> data) {
        int period = 14;
        double avgGain = 0, avgLoss = 0;
        
        for (int i = 1; i < Math.min(period + 1, data.size()); i++) {
            double change = data.get(i - 1).getClose() - data.get(i).getClose();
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
        double ema12 = calculateEMA(data, 12);
        double ema26 = calculateEMA(data, 26);
        return ema12 - ema26;
    }
    
    private double calculateEMA(List<StockData> data, int period) {
        double alpha = 2.0 / (period + 1);
        double ema = data.get(0).getClose();
        
        for (int i = 1; i < Math.min(period, data.size()); i++) {
            ema = alpha * data.get(i).getClose() + (1 - alpha) * ema;
        }
        
        return ema;
    }
}
