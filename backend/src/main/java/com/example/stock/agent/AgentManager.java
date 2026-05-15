package com.example.stock.agent;

import com.example.stock.dto.AgentResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class AgentManager {
    
    private final DataCollectorAgent dataCollectorAgent;
    private final TechnicalAnalysisAgent technicalAnalysisAgent;
    private final FundamentalAnalysisAgent fundamentalAnalysisAgent;
    private final SentimentAnalysisAgent sentimentAnalysisAgent;
    private final StrategyOptimizationAgent strategyOptimizationAgent;
    
    public enum AgentType {
        DATA_COLLECTOR,
        TECHNICAL_ANALYSIS,
        FUNDAMENTAL_ANALYSIS,
        SENTIMENT_ANALYSIS,
        STRATEGY_OPTIMIZATION
    }
    
    private final Map<AgentType, Agent> agentMap = new EnumMap<>(AgentType.class);
    
    @Autowired
    public AgentManager(
            DataCollectorAgent dataCollectorAgent,
            TechnicalAnalysisAgent technicalAnalysisAgent,
            FundamentalAnalysisAgent fundamentalAnalysisAgent,
            SentimentAnalysisAgent sentimentAnalysisAgent,
            StrategyOptimizationAgent strategyOptimizationAgent) {
        this.dataCollectorAgent = dataCollectorAgent;
        this.technicalAnalysisAgent = technicalAnalysisAgent;
        this.fundamentalAnalysisAgent = fundamentalAnalysisAgent;
        this.sentimentAnalysisAgent = sentimentAnalysisAgent;
        this.strategyOptimizationAgent = strategyOptimizationAgent;
    }
    
    @PostConstruct
    public void initialize() {
        // 暂时禁用agent初始化以避免内存问题
        log.info("AgentManager initialized - agents are disabled to prevent memory issues");
    }
    
    public AgentResponseDTO executeAgent(AgentType type, String symbol, Object... params) {
        Agent agent = agentMap.get(type);
        if (agent == null) {
            log.error("Agent not found for type: {}", type);
            throw new IllegalArgumentException("Unknown agent type: " + type);
        }
        return agent.execute(symbol, params);
    }
    
    public List<AgentResponseDTO> executeAllAgents(String symbol) {
        List<AgentResponseDTO> results = new ArrayList<>();
        for (AgentType type : AgentType.values()) {
            try {
                results.add(executeAgent(type, symbol));
            } catch (Exception e) {
                log.error("Error executing agent {}: {}", type, e.getMessage());
            }
        }
        return results;
    }
    
    public AgentResponseDTO aggregateResults(String symbol) {
        List<AgentResponseDTO> results = executeAllAgents(symbol);
        
        double totalWeightedConfidence = 0;
        double totalWeight = 0;
        double buyScore = 0, sellScore = 0, holdScore = 0;
        StringBuilder aggregatedResult = new StringBuilder();
        List<String> allFactors = new ArrayList<>();
        
        aggregatedResult.append(symbol).append(" 多智能体分析报告\n\n");
        
        for (AgentResponseDTO result : results) {
            String agentName = translateAgentName(result.getAgentName());
            aggregatedResult.append("【").append(agentName).append("】\n");
            aggregatedResult.append(result.getResult()).append("\n\n");
            
            double agentWeight = getAgentWeight(result.getAgentName());
            double agentConfidence = result.getConfidence();
            
            totalWeightedConfidence += agentConfidence * agentWeight;
            totalWeight += agentWeight;
            
            switch (result.getRecommendation()) {
                case "BUY": buyScore += agentConfidence * agentWeight; break;
                case "SELL": sellScore += agentConfidence * agentWeight; break;
                case "HOLD": holdScore += agentConfidence * agentWeight; break;
                case "NONE": holdScore += agentConfidence * agentWeight * 0.5; break;
            }
            
            if (result.getSupportingFactors() != null) {
                allFactors.addAll(result.getSupportingFactors());
            }
        }
        
        String finalRecommendation;
        double maxScore = Math.max(Math.max(buyScore, sellScore), holdScore);
        
        if (buyScore == sellScore && sellScore == holdScore) {
            finalRecommendation = "HOLD";
        } else if (buyScore == maxScore) {
            finalRecommendation = "BUY";
        } else if (sellScore == maxScore) {
            finalRecommendation = "SELL";
        } else {
            finalRecommendation = "HOLD";
        }
        
        double overallConfidence = totalWeight > 0 ? totalWeightedConfidence / totalWeight : 0.5;
        overallConfidence = Math.min(1.0, Math.max(0.3, overallConfidence));
        
        String recText = getRecommendationText(finalRecommendation);
        
        aggregatedResult.append("【综合建议】\n");
        aggregatedResult.append("加权买入评分: ").append(String.format("%.4f", buyScore)).append("\n");
        aggregatedResult.append("加权卖出评分: ").append(String.format("%.4f", sellScore)).append("\n");
        aggregatedResult.append("加权持有评分: ").append(String.format("%.4f", holdScore)).append("\n");
        aggregatedResult.append("最终建议: ").append(recText);
        
        return AgentResponseDTO.builder()
                .agentName("多智能体集成")
                .agentType("AGGREGATED")
                .result(aggregatedResult.toString())
                .confidence(overallConfidence)
                .recommendation(finalRecommendation)
                .supportingFactors(allFactors)
                .symbol(symbol)
                .build();
    }
    
    private double getAgentWeight(String agentName) {
        switch (agentName) {
            case "TechnicalAnalysisAgent": return 1.5;
            case "FundamentalAnalysisAgent": return 1.5;
            case "StrategyOptimizationAgent": return 1.2;
            case "SentimentAnalysisAgent": return 0.8;
            case "DataCollectorAgent": return 0.5;
            default: return 1.0;
        }
    }
    
    private String translateAgentName(String agentName) {
        switch (agentName) {
            case "DataCollectorAgent": return "数据收集智能体";
            case "TechnicalAnalysisAgent": return "技术分析智能体";
            case "FundamentalAnalysisAgent": return "基本面分析智能体";
            case "SentimentAnalysisAgent": return "情绪分析智能体";
            case "StrategyOptimizationAgent": return "策略优化智能体";
            default: return agentName;
        }
    }
    
    private String getRecommendationText(String recommendation) {
        switch (recommendation) {
            case "BUY": return "买入";
            case "SELL": return "卖出";
            default: return "持有";
        }
    }
    
    public List<Agent> getAgents() {
        return new ArrayList<>(agentMap.values());
    }
    
    public int getAgentCount() {
        return agentMap.size();
    }
}