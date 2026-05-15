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
public class StrategyOptimizationAgent implements Agent {

    private final StockDataRepository stockDataRepository;
    private final YfinanceService yfinanceService;

    @Override
    public String getAgentName() {
        return "StrategyOptimizationAgent";
    }

    @Override
    public String getAgentType() {
        return "STRATEGY_OPTIMIZATION";
    }

    @Override
    public AgentResponseDTO execute(String symbol, Object... params) {
        log.info("StrategyOptimizationAgent executing for symbol: {}", symbol);

        Pageable pageable = PageRequest.of(0, 126, Sort.by(Sort.Direction.DESC, "date"));
        List<StockData> data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();

        if (data.size() < 60) {
            log.info("Insufficient data for {}, fetching REAL data from yfinance", symbol);
            boolean success = yfinanceService.fetchAndSaveStockData(symbol, 126);
            if (success) {
                data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();
            }
        }

        if (data.size() < 60) {
            return AgentResponseDTO.builder()
                    .agentName(getAgentName())
                    .agentType(getAgentType())
                    .result("策略优化数据不足，无法获取真实数据")
                    .confidence(0.0)
                    .recommendation("NONE")
                    .supportingFactors(Arrays.asList("需要至少60个交易日数据", "请检查网络连接或稍后重试"))
                    .build();
        }

        List<String> factors = new ArrayList<>();
        StringBuilder result = new StringBuilder();
        result.append(symbol).append(" 策略优化报告\n\n");

        double optimalSmaShort = optimizeSMA(data, 10, 30);
        double optimalSmaLong = optimizeSMA(data, 50, 100);
        double profitFactor = calculateProfitFactor(data, (int) optimalSmaShort, (int) optimalSmaLong);

        result.append("最优短期SMA: ").append((int) optimalSmaShort).append("\n");
        result.append("最优长期SMA: ").append((int) optimalSmaLong).append("\n");
        result.append("盈利因子: ").append(String.format("%.2f", profitFactor)).append("\n\n");

        factors.add("优化后的SMA交叉策略");

        String recommendation = "HOLD";
        double confidence = 0.5;

        if (profitFactor > 1.5) {
            factors.add("高盈利因子表明策略表现良好");
            recommendation = "BUY";
            confidence += 0.2;
        } else if (profitFactor < 1.0) {
            factors.add("低盈利因子表明策略表现不佳");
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

    private double optimizeSMA(List<StockData> data, int minPeriod, int maxPeriod) {
        double bestScore = Double.MIN_VALUE;
        int bestPeriod = minPeriod;

        for (int period = minPeriod; period <= maxPeriod; period++) {
            double score = evaluateSMA(data, period);
            if (score > bestScore) {
                bestScore = score;
                bestPeriod = period;
            }
        }

        return bestPeriod;
    }

    private double evaluateSMA(List<StockData> data, int period) {
        double sum = data.stream().limit(period).mapToDouble(StockData::getClose).sum();
        return sum / period;
    }

    private double calculateProfitFactor(List<StockData> data, int shortSma, int longSma) {
        double profits = 0, losses = 0;
        int position = 0;

        for (int i = longSma; i < data.size(); i++) {
            double smaShort = data.subList(i - shortSma, i).stream()
                    .mapToDouble(StockData::getClose).average().orElse(0);
            double smaLong = data.subList(i - longSma, i).stream()
                    .mapToDouble(StockData::getClose).average().orElse(0);

            if (smaShort > smaLong && position == 0) {
                position = 1;
            } else if (smaShort < smaLong && position == 1) {
                double change = data.get(i).getClose() - data.get(i - 1).getClose();
                if (change > 0) profits += change;
                else losses += Math.abs(change);
                position = 0;
            }
        }

        return losses == 0 ? Double.MAX_VALUE : profits / losses;
    }
}
