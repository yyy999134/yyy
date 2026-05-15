package com.example.stock.agent;

import com.example.stock.dto.AgentResponseDTO;
import com.example.stock.entity.StockData;
import com.example.stock.repository.StockDataRepository;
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
public class SentimentAnalysisAgent implements Agent {
    
    private final StockDataRepository stockDataRepository;
    
    @Override
    public String getAgentName() {
        return "SentimentAnalysisAgent";
    }
    
    @Override
    public String getAgentType() {
        return "SENTIMENT_ANALYSIS";
    }
    
    @Override
    public AgentResponseDTO execute(String symbol, Object... params) {
        log.info("SentimentAnalysisAgent executing for symbol: {}", symbol);
        
        Pageable pageable = PageRequest.of(0, 30, Sort.by(Sort.Direction.DESC, "date"));
        List<StockData> data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();
        
        List<String> factors = new ArrayList<>();
        StringBuilder result = new StringBuilder();
        result.append(symbol).append(" 情绪分析报告\n\n");
        
        if (data.size() < 10) {
            return AgentResponseDTO.builder()
                    .agentName(getAgentName())
                    .agentType(getAgentType())
                    .result("情绪分析数据不足")
                    .confidence(0.3)
                    .recommendation("HOLD")
                    .supportingFactors(Arrays.asList("数据不足，无法进行情绪分析"))
                    .build();
        }
        
        double priceMomentum = calculatePriceMomentum(data);
        double volumeMomentum = calculateVolumeMomentum(data);
        double volatility = calculateVolatility(data);
        
        double newsSentiment = Math.min(1.0, Math.max(0.0, 0.5 + priceMomentum * 2));
        double socialSentiment = Math.min(1.0, Math.max(0.0, 0.5 + volumeMomentum * 1.5));
        double analystSentiment = Math.min(1.0, Math.max(0.0, 0.5 - volatility * 5));
        
        result.append("价格动量情绪: ").append(String.format("%.2f", newsSentiment)).append("\n");
        result.append("成交量情绪: ").append(String.format("%.2f", socialSentiment)).append("\n");
        result.append("波动率情绪: ").append(String.format("%.2f", analystSentiment)).append("\n\n");
        
        double avgSentiment = (newsSentiment + socialSentiment + analystSentiment) / 3;
        
        if (priceMomentum > 0.02) {
            factors.add("价格呈上升趋势，市场情绪正面");
        } else if (priceMomentum < -0.02) {
            factors.add("价格呈下降趋势，市场情绪负面");
        }
        
        if (volumeMomentum > 0.1) {
            factors.add("成交量增加，市场关注度上升");
        } else if (volumeMomentum < -0.1) {
            factors.add("成交量减少，市场关注度下降");
        }
        
        if (volatility < 0.02) {
            factors.add("波动率低，市场情绪稳定");
        } else if (volatility > 0.05) {
            factors.add("波动率高，市场情绪波动较大");
        }
        
        String recommendation;
        if (avgSentiment > 0.55) {
            recommendation = "BUY";
        } else if (avgSentiment < 0.4) {
            recommendation = "SELL";
        } else {
            recommendation = "HOLD";
        }
        
        String recText = "持有";
        if ("BUY".equals(recommendation)) recText = "买入";
        else if ("SELL".equals(recommendation)) recText = "卖出";
        
        result.append("整体情绪: ").append(String.format("%.2f", avgSentiment)).append("\n");
        result.append("建议: ").append(recText);
        
        return AgentResponseDTO.builder()
                .agentName(getAgentName())
                .agentType(getAgentType())
                .result(result.toString())
                .confidence(Math.min(1.0, Math.max(0.3, avgSentiment)))
                .recommendation(recommendation)
                .supportingFactors(factors)
                .build();
    }
    
    private double calculatePriceMomentum(List<StockData> data) {
        if (data.size() < 10) return 0;
        double recentAvg = data.subList(0, 5).stream().mapToDouble(StockData::getClose).average().orElse(0);
        double previousAvg = data.subList(5, 10).stream().mapToDouble(StockData::getClose).average().orElse(0);
        return previousAvg == 0 ? 0 : (recentAvg - previousAvg) / previousAvg;
    }
    
    private double calculateVolumeMomentum(List<StockData> data) {
        if (data.size() < 10) return 0;
        double recentAvg = data.subList(0, 5).stream().mapToLong(StockData::getVolume).average().orElse(0);
        double previousAvg = data.subList(5, 10).stream().mapToLong(StockData::getVolume).average().orElse(0);
        return previousAvg == 0 ? 0 : (recentAvg - previousAvg) / previousAvg;
    }
    
    private double calculateVolatility(List<StockData> data) {
        double mean = data.stream().mapToDouble(StockData::getClose).average().orElse(0);
        double variance = data.stream()
                .mapToDouble(d -> Math.pow(d.getClose() - mean, 2))
                .average()
                .orElse(0);
        return mean == 0 ? 0 : Math.sqrt(variance) / mean;
    }
}