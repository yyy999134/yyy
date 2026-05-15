package com.example.stock.agent;

import com.example.stock.dto.AgentResponseDTO;
import com.example.stock.entity.StockData;
import com.example.stock.repository.StockDataRepository;
import com.example.stock.service.YfinanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataCollectorAgent implements Agent {

    private final StockDataRepository stockDataRepository;
    private final YfinanceService yfinanceService;

    @Override
    public String getAgentName() {
        return "DataCollectorAgent";
    }

    @Override
    public String getAgentType() {
        return "DATA_COLLECTION";
    }

    @Override
    public AgentResponseDTO execute(String symbol, Object... params) {
        log.info("DataCollectorAgent executing for symbol: {}", symbol);

        Pageable pageable = PageRequest.of(0, 60, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "date"));
        List<StockData> data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();

        if (data.isEmpty()) {
            log.info("No data found for {}, fetching REAL data from yfinance", symbol);

            boolean success = yfinanceService.fetchAndSaveStockData(symbol, 120);

            if (!success) {
                log.error("Failed to fetch real data from yfinance for {}", symbol);
                return AgentResponseDTO.builder()
                        .agentName(getAgentName())
                        .agentType(getAgentType())
                        .result("无法获取 " + symbol + " 的真实数据，请检查网络连接或稍后重试")
                        .confidence(0.0)
                        .recommendation("NONE")
                        .supportingFactors(Arrays.asList("数据获取失败", "请确认股票代码正确", "请检查网络连接"))
                        .build();
            }

            data = stockDataRepository.findBySymbolOrderByDateDesc(symbol, pageable).getContent();
        }

        if (data.isEmpty()) {
            return AgentResponseDTO.builder()
                    .agentName(getAgentName())
                    .agentType(getAgentType())
                    .result("未找到 " + symbol + " 的数据")
                    .confidence(0.0)
                    .recommendation("NONE")
                    .supportingFactors(Arrays.asList("没有可用的历史数据", "请确认股票代码正确"))
                    .build();
        }

        StringBuilder result = new StringBuilder();
        result.append("已收集 ").append(symbol).append(" 共").append(data.size()).append("天的真实数据\n");
        result.append("最新价格: ").append(String.format("%.2f", data.get(0).getClose())).append("\n");
        result.append("价格区间: ").append(String.format("%.2f", getMinClose(data))).append(" - ").append(String.format("%.2f", getMaxClose(data)));

        return AgentResponseDTO.builder()
                .agentName(getAgentName())
                .agentType(getAgentType())
                .result(result.toString())
                .confidence(0.95)
                .recommendation("DATA_READY")
                .supportingFactors(Arrays.asList("真实历史数据可用", "数据点充足", "数据来源: yfinance"))
                .build();
    }

    private Double getMinClose(List<StockData> data) {
        return data.stream().mapToDouble(StockData::getClose).min().orElse(0.0);
    }

    private Double getMaxClose(List<StockData> data) {
        return data.stream().mapToDouble(StockData::getClose).max().orElse(0.0);
    }
}
