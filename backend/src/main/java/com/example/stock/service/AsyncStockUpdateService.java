package com.example.stock.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncStockUpdateService {

    private final YfinanceService yfinanceService;
    private final StockDataUpdateService stockDataUpdateService;

    // 记录上次更新时间，避免频繁更新
    private final ConcurrentHashMap<String, LocalDateTime> lastUpdateTimes = new ConcurrentHashMap<>();
    
    // 更新间隔（分钟）
    private static final int UPDATE_INTERVAL_MINUTES = 30;

    /**
     * 用户登录后异步更新股票数据（增量更新）
     */
    @Async
    public void updateStockDataAfterLogin(String username) {
        log.info("========== Starting stock data update after login for user: {} ==========", username);
        
        try {
            List<String> symbols = stockDataUpdateService.getSupportedSymbols();
            int successCount = 0;
            int skipCount = 0;
            
            for (String symbol : symbols) {
                // 检查是否需要更新（基于时间间隔）
                if (!shouldUpdate(symbol)) {
                    skipCount++;
                    continue;
                }
                
                try {
                    // 尝试获取最新的实时数据
                    boolean success = yfinanceService.fetchAndSaveStockData(symbol, 7);
                    if (success) {
                        successCount++;
                        log.info("✅ Updated {}: Got real data from yfinance", symbol);
                    } else {
                        log.info("⚠️ {}: Using mock data (yfinance temporarily unavailable)", symbol);
                    }
                    
                    // 更新时间记录
                    lastUpdateTimes.put(symbol, LocalDateTime.now());
                    
                    // 轻微延迟，避免请求过于频繁
                    Thread.sleep(200);
                    
                } catch (Exception e) {
                    log.warn("❌ Error updating {}: {}", symbol, e.getMessage());
                }
            }
            
            log.info("========== Login update complete ==========");
            log.info("Updated: {}, Skipped: {}, Total: {}", successCount, skipCount, symbols.size());
            log.info("=============================================");
            
        } catch (Exception e) {
            log.error("Error during login stock data update: {}", e.getMessage());
        }
    }

    /**
     * 检查指定股票是否需要更新
     */
    private boolean shouldUpdate(String symbol) {
        LocalDateTime lastUpdate = lastUpdateTimes.get(symbol);
        
        if (lastUpdate == null) {
            return true; // 从未更新过
        }
        
        LocalDateTime threshold = lastUpdate.plusMinutes(UPDATE_INTERVAL_MINUTES);
        return LocalDateTime.now().isAfter(threshold);
    }

    /**
     * 强制更新所有股票数据（用于手动触发）
     */
    @Async
    public void forceUpdateAllStockData() {
        log.info("========== Starting FORCE stock data update ==========");
        stockDataUpdateService.updateAllStockData();
        log.info("========== Force update complete ==========");
    }

    /**
     * 获取上次更新时间
     */
    public LocalDateTime getLastUpdateTime(String symbol) {
        return lastUpdateTimes.get(symbol);
    }

    /**
     * 清除更新时间记录（强制下次更新）
     */
    public void clearUpdateTimes() {
        lastUpdateTimes.clear();
        log.info("Cleared all update time records");
    }
}
