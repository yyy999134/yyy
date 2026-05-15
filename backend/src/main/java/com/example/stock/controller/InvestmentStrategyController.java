package com.example.stock.controller;

import com.example.stock.dto.ApiResponse;
import com.example.stock.service.InvestmentStrategyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/strategy")
@RequiredArgsConstructor
public class InvestmentStrategyController {

    private final InvestmentStrategyService investmentStrategyService;

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<String>> generateStrategy(@RequestBody Map<String, Object> request) {
        try {
            String riskLevel = (String) request.getOrDefault("riskLevel", "medium");
            double principal = request.get("principal") != null ? ((Number) request.get("principal")).doubleValue() : 10000;
            String marketCondition = (String) request.getOrDefault("marketCondition", "中性");

            log.info("Generating strategy with risk={}, principal={}, market={}", riskLevel, principal, marketCondition);

            String strategy = investmentStrategyService.generateStrategy(riskLevel, principal, marketCondition);

            return ResponseEntity.ok(ApiResponse.success(strategy));

        } catch (Exception e) {
            log.error("Failed to generate investment strategy: {}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error("策略生成失败: " + e.getMessage()));
        }
    }
}
