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
public class FundamentalAnalysisAgent implements Agent {

    private final StockDataRepository stockDataRepository;
    private final YfinanceService yfinanceService;

    @Override
    public String getAgentName() {
        return "FundamentalAnalysisAgent";
    }

    @Override
    public String getAgentType() {
        return "FUNDAMENTAL_ANALYSIS";
    }

    @Override
    public AgentResponseDTO execute(String symbol, Object... params) {
        log.info("FundamentalAnalysisAgent executing for symbol: {}", symbol);

        Pageable pageable = PageRequest.of(0, 252, Sort.by(Sort.Direction.DESC, "date"));
        List<StockData> data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();

        if (data.size() < 30) {
            log.info("Insufficient data for {}, fetching REAL data from yfinance", symbol);
            boolean success = yfinanceService.fetchAndSaveStockData(symbol, 252);
            if (success) {
                data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();
            }
        }

        if (data.size() < 30) {
            return AgentResponseDTO.builder()
                    .agentName(getAgentName())
                    .agentType(getAgentType())
                    .result("基本面分析数据不足，无法获取真实数据")
                    .confidence(0.0)
                    .recommendation("NONE")
                    .supportingFactors(Arrays.asList("需要至少30个交易日数据", "请检查网络连接或稍后重试"))
                    .build();
        }

        List<String> factors = new ArrayList<>();
        StringBuilder result = new StringBuilder();
        result.append(symbol).append(" 基本面分析报告\n\n");

        double avgVolume = data.stream().mapToLong(StockData::getVolume).average().orElse(0);
        double volatility = calculateVolatility(data);
        double trend = calculateTrend(data);

        result.append("平均成交量: ").append(String.format("%,.0f", avgVolume)).append("\n");
        result.append("波动率: ").append(String.format("%.2f%%", volatility * 100)).append("\n");
        result.append("趋势强度: ").append(String.format("%.2f", trend)).append("\n\n");

        String recommendation = "HOLD";
        double confidence = 0.5;

        if (avgVolume > 1000000) {
            factors.add("高成交量表明流动性良好");
            confidence += 0.1;
        } else {
            factors.add("低成交量可能表明流动性不足");
            confidence -= 0.05;
        }

        if (volatility < 0.02) {
            factors.add("低波动率 - 价格走势稳定");
            recommendation = "BUY";
            confidence += 0.1;
        } else if (volatility > 0.05) {
            factors.add("高波动率 - 投资风险较高");
            recommendation = "SELL";
            confidence -= 0.1;
        }

        if (trend > 0.01) {
            factors.add("检测到上升趋势");
            recommendation = "BUY";
            confidence += 0.15;
        } else if (trend < -0.01) {
            factors.add("检测到下降趋势");
            recommendation = "SELL";
            confidence -= 0.15;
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

    private double calculateVolatility(List<StockData> data) {
        double mean = data.stream().mapToDouble(StockData::getClose).average().orElse(0);
        double variance = data.stream()
                .mapToDouble(d -> Math.pow(d.getClose() - mean, 2))
                .average()
                .orElse(0);
        return Math.sqrt(variance) / mean;
    }

    private double calculateTrend(List<StockData> data) {
        if (data.size() < 2) return 0;

        double first = data.get(data.size() - 1).getClose();
        double last = data.get(0).getClose();
        return (last - first) / first / data.size();
    }
}
