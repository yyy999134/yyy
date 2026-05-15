package com.example.stock.service;

import com.example.stock.entity.StockData;
import com.example.stock.repository.StockDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvestmentStrategyService {

    private final StockDataRepository stockDataRepository;

    private static final List<String> LOW_RISK_STOCKS = Arrays.asList("JNJ", "PG", "WMT", "KO", "PEP", "MCD", "V", "MA", "JPM", "DIS");
    private static final List<String> MEDIUM_RISK_STOCKS = Arrays.asList("AAPL", "MSFT", "GOOGL", "AMZN", "META", "NVDA", "AMD", "INTC", "CSCO", "ORCL");
    private static final List<String> HIGH_RISK_STOCKS = Arrays.asList("TSLA", "NFLX", "BABA", "TCEHY", "PDD", "JD", "BIDU", "AMD", "NVDA", "SPCE");

    public String generateStrategy(String riskLevel, double principal, String marketCondition) {
        log.info("Generating investment strategy - Risk: {}, Principal: ${}, Market: {}", riskLevel, principal, marketCondition);

        StringBuilder strategy = new StringBuilder();
        strategy.append("📊 投资策略分析报告\n\n");
        strategy.append("【基本信息】\n");
        strategy.append(String.format("• 初始本金: $%.2f\n", principal));
        strategy.append(String.format("• 风险偏好: %s\n", getRiskLabel(riskLevel)));
        strategy.append(String.format("• 市场环境: %s\n\n", marketCondition));

        List<String> selectedStocks = selectStocksByRisk(riskLevel);
        Map<String, Double> allocation = calculateAllocation(selectedStocks, riskLevel, principal);

        strategy.append("【资产配置建议】\n");
        strategy.append(String.format("• 股票配置: %d%%\n", getStockAllocationPercent(riskLevel)));
        strategy.append(String.format("• 现金/债券: %d%%\n", 100 - getStockAllocationPercent(riskLevel)));
        strategy.append("\n");

        strategy.append("【推荐股票组合】\n");
        for (Map.Entry<String, Double> entry : allocation.entrySet()) {
            String symbol = entry.getKey();
            Double amount = entry.getValue();
            Double price = getLatestPrice(symbol);
            int shares = price > 0 ? (int) (amount / price) : 0;

            strategy.append(String.format("• %s: $%.2f (约 %d 股)\n", symbol, amount, shares));
        }
        strategy.append("\n");

        strategy.append("【策略说明】\n");
        strategy.append(getStrategyExplanation(riskLevel, marketCondition));
        strategy.append("\n");

        strategy.append("【风险提示】\n");
        strategy.append(getRiskWarning(riskLevel));

        return strategy.toString();
    }

    private List<String> selectStocksByRisk(String riskLevel) {
        List<String> candidates;
        switch (riskLevel.toLowerCase()) {
            case "low":
                candidates = LOW_RISK_STOCKS;
                break;
            case "high":
                candidates = HIGH_RISK_STOCKS;
                break;
            default:
                candidates = MEDIUM_RISK_STOCKS;
                break;
        }

        Collections.shuffle(candidates);
        return candidates.subList(0, Math.min(5, candidates.size()));
    }

    private Map<String, Double> calculateAllocation(List<String> stocks, String riskLevel, double principal) {
        Map<String, Double> allocation = new LinkedHashMap<>();
        
        int stockPercent = getStockAllocationPercent(riskLevel);
        double stockAmount = principal * stockPercent / 100;
        
        double[] weights = getAllocationWeights(riskLevel);
        double totalWeight = Arrays.stream(weights).sum();

        for (int i = 0; i < stocks.size(); i++) {
            double weight = i < weights.length ? weights[i] : weights[weights.length - 1];
            allocation.put(stocks.get(i), stockAmount * weight / totalWeight);
        }

        return allocation;
    }

    private int getStockAllocationPercent(String riskLevel) {
        switch (riskLevel.toLowerCase()) {
            case "low":
                return 40;
            case "high":
                return 80;
            default:
                return 60;
        }
    }

    private double[] getAllocationWeights(String riskLevel) {
        switch (riskLevel.toLowerCase()) {
            case "low":
                return new double[]{30, 25, 20, 15, 10};
            case "high":
                return new double[]{40, 25, 20, 10, 5};
            default:
                return new double[]{35, 25, 20, 12, 8};
        }
    }

    private Double getLatestPrice(String symbol) {
        try {
            StockData latest = stockDataRepository.findTopBySymbolOrderByDateDesc(symbol);
            return latest != null ? latest.getClose() : 100.0;
        } catch (Exception e) {
            return 100.0;
        }
    }

    private String getRiskLabel(String riskLevel) {
        switch (riskLevel.toLowerCase()) {
            case "low":
                return "保守型 (低风险)";
            case "high":
                return "进取型 (高风险)";
            default:
                return "稳健型 (中等风险)";
        }
    }

    private String getStrategyExplanation(String riskLevel, String marketCondition) {
        StringBuilder explanation = new StringBuilder();

        switch (riskLevel.toLowerCase()) {
            case "low":
                explanation.append("• 采用保守投资策略，重点配置蓝筹股和防御性行业\n");
                explanation.append("• 注重资产保值，追求稳定收益\n");
                explanation.append("• 建议定期再平衡，保持配置比例\n");
                break;
            case "high":
                explanation.append("• 采用积极投资策略，重点配置成长型股票\n");
                explanation.append("• 追求资本增值，承受较高波动\n");
                explanation.append("• 建议密切关注市场动态，及时调整仓位\n");
                break;
            default:
                explanation.append("• 采用稳健投资策略，平衡成长与价值\n");
                explanation.append("• 兼顾收益与风险，分散投资\n");
                explanation.append("• 建议定期评估投资组合表现\n");
                break;
        }

        if (marketCondition != null && !marketCondition.isEmpty()) {
            explanation.append(String.format("• 当前市场环境: %s，建议%s\n", 
                    marketCondition, 
                    marketCondition.contains("牛市") || marketCondition.contains("上涨") ? "适度增加仓位" : "保持谨慎态度"));
        }

        return explanation.toString();
    }

    private String getRiskWarning(String riskLevel) {
        StringBuilder warning = new StringBuilder();
        
        switch (riskLevel.toLowerCase()) {
            case "low":
                warning.append("⚠️ 虽然风险较低，但仍存在市场风险，建议分散投资。\n");
                warning.append("⚠️ 低风险投资可能面临通胀风险。\n");
                break;
            case "high":
                warning.append("⚠️ 高风险投资可能面临较大波动，请确保您有足够的风险承受能力。\n");
                warning.append("⚠️ 建议使用闲钱投资，不要借贷炒股。\n");
                break;
            default:
                warning.append("⚠️ 投资有风险，入市需谨慎。\n");
                warning.append("⚠️ 过往业绩不代表未来表现。\n");
                break;
        }
        
        warning.append("⚠️ 本策略仅供参考，不构成投资建议。\n");
        warning.append("⚠️ 建议咨询专业投资顾问后再做决策。");
        
        return warning.toString();
    }
}
