package com.example.stock.controller;

import com.example.stock.dto.ApiResponse;
import com.example.stock.service.StockDataUpdateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/data")
@RequiredArgsConstructor
public class DataUpdateController {

    private final StockDataUpdateService updateService;

    @PostMapping("/update/all")
    public ResponseEntity<ApiResponse<String>> updateAllStocks() {
        try {
            log.info("Manual trigger: Updating all stock data");
            updateService.updateAllStockData();
            return ResponseEntity.ok(ApiResponse.success("所有股票数据更新完成"));
        } catch (Exception e) {
            log.error("Failed to update all stock data: {}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error("更新失败: " + e.getMessage()));
        }
    }

    @PostMapping("/update/{symbol}")
    public ResponseEntity<ApiResponse<String>> updateSingleStock(@PathVariable String symbol) {
        try {
            log.info("Manual trigger: Updating single stock: {}", symbol);
            updateService.updateSingleStock(symbol.toUpperCase());
            return ResponseEntity.ok(ApiResponse.success(symbol + " 数据更新完成"));
        } catch (Exception e) {
            log.error("Failed to update {}: {}", symbol, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error("更新失败: " + e.getMessage()));
        }
    }

    @PostMapping("/refresh/all")
    public ResponseEntity<ApiResponse<String>> refreshAllData() {
        try {
            log.info("Manual trigger: Refreshing all stock data (clear and re-fetch)");
            updateService.clearAllDataAndRefresh();
            return ResponseEntity.ok(ApiResponse.success("所有股票数据已刷新为最新真实数据"));
        } catch (Exception e) {
            log.error("Failed to refresh all stock data: {}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error("刷新失败: " + e.getMessage()));
        }
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatus() {
        try {
            Map<String, Object> status = new HashMap<>();
            status.put("supportedSymbols", updateService.getSupportedSymbols());
            status.put("totalDataPoints", updateService.getStockDataCount());
            status.put("message", "数据更新服务运行正常");
            return ResponseEntity.ok(ApiResponse.success(status));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error("获取状态失败: " + e.getMessage()));
        }
    }
}
