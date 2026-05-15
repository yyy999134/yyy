package com.example.stock.service;

import com.example.stock.entity.StockData;
import com.example.stock.repository.StockDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockDataUpdateService {

    private final YfinanceService yfinanceService;
    private final StockDataRepository stockDataRepository;

    private static final List<String> SUPPORTED_SYMBOLS = Arrays.asList(
            "AAPL", "GOOGL", "MSFT", "AMZN", "TSLA", "META", "NVDA",
            "JPM", "V", "JNJ", "WMT", "PG", "MA", "DIS", "NFLX",
            "BABA", "TCEHY", "PDD", "JD", "BIDU", "AMD", "INTC",
            "CSCO", "ORCL", "IBM", "KO", "PEP", "MCD", "SBUX", "CMG"
    );

    private static final int HISTORY_DAYS = 365;

    @PostConstruct
    public void init() {
        log.info("========================================");
        log.info("StockDataUpdateService initialized");
        log.info("========================================");
        log.info("Data source: Python yfinance service (http://localhost:5000)");
        log.info("Symbols available: {}", SUPPORTED_SYMBOLS.size());
        log.info("History days per symbol: {}", HISTORY_DAYS);
        log.info("========================================");
        log.info("Automatic data update is disabled. Use /api/stocks/update endpoint to trigger.");
        log.info("========================================");
    }

    public void updateAllStockData() {
        int successCount = 0;
        int failCount = 0;
        int totalSymbols = SUPPORTED_SYMBOLS.size();

        log.info("Starting batch update for {} symbols...", totalSymbols);
        log.info("Using yfinance Python service - no rate limiting required");

        for (int i = 0; i < totalSymbols; i++) {
            String symbol = SUPPORTED_SYMBOLS.get(i);

            try {
                log.info("[{}/{}] Fetching data for: {}", i + 1, totalSymbols, symbol);

                boolean success = yfinanceService.fetchAndSaveStockData(symbol, HISTORY_DAYS);

                if (success) {
                    successCount++;
                    log.info("[{}/{}] ✅ Successfully fetched {} days of REAL data from yfinance", i + 1, totalSymbols, symbol);
                } else {
                    failCount++;
                    log.warn("[{}/{}] ⚠️ Using mock data for {} (yfinance temporarily unavailable)", i + 1, totalSymbols, symbol);
                }

            } catch (Exception e) {
                failCount++;
                log.error("[{}/{}] Error updating {}: {}", i + 1, totalSymbols, symbol, e.getMessage());
            }
        }

        log.info("========================================");
        log.info("Update Summary");
        log.info("========================================");
        log.info("Total symbols: {}", totalSymbols);
        log.info("✅ Real data fetched: {}", successCount);
        log.info("❌ Failed: {}", failCount);
        log.info("========================================");
    }

    public void updateSingleStock(String symbol) {
        String upperSymbol = symbol.toUpperCase();
        log.info("Manually updating data for: {}", upperSymbol);

        try {
            boolean success = yfinanceService.fetchAndSaveStockData(upperSymbol, HISTORY_DAYS);

            if (success) {
                log.info("✅ Successfully fetched data for {} from yfinance", upperSymbol);
            } else {
                log.warn("⚠️ Using mock data for {} (yfinance temporarily unavailable)", upperSymbol);
            }
        } catch (Exception e) {
            log.error("Error updating {}: {}", upperSymbol, e.getMessage());
        }
    }

    public void clearAllDataAndRefresh() {
        log.info("========================================");
        log.info("Clearing all existing stock data...");
        log.info("========================================");

        long totalCount = stockDataRepository.count();
        stockDataRepository.deleteAll();

        log.info("Deleted {} existing data points", totalCount);

        log.info("========================================");
        log.info("Starting fresh data fetch from Yahoo Finance via Python yfinance");
        log.info("========================================");

        updateAllStockData();
    }

    public Double getLatestPrice(String symbol) {
        StockData latest = stockDataRepository.findTopBySymbolOrderByDateDesc(symbol);
        return latest != null ? latest.getClose() : null;
    }

    public boolean isValidSymbol(String symbol) {
        return SUPPORTED_SYMBOLS.contains(symbol.toUpperCase());
    }

    public List<String> getSupportedSymbols() {
        return SUPPORTED_SYMBOLS;
    }

    public long getStockDataCount() {
        return stockDataRepository.count();
    }

    public long getStockDataCount(String symbol) {
        return stockDataRepository.countBySymbol(symbol);
    }
}
