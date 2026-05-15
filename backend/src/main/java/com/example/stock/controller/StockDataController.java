package com.example.stock.controller;

import com.example.stock.dto.StockDataDTO;
import com.example.stock.service.StockDataService;
import com.example.stock.service.YfinanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/stocks")
@RequiredArgsConstructor
public class StockDataController {
    
    private final StockDataService stockDataService;
    private final YfinanceService yfinanceService;
    
    private static final List<String> ALL_SYMBOLS = Arrays.asList(
            "AAPL", "GOOGL", "MSFT", "AMZN", "TSLA",
            "META", "NVDA", "JPM", "V", "JNJ",
            "WMT", "PG", "MA", "DIS", "NFLX",
            "BABA", "TCEHY", "PDD", "JD", "BIDU",
            "AMD", "INTC", "CSCO", "ORCL", "IBM",
            "KO", "PEP", "MCD", "SBUX", "CMG"
    );
    
    @GetMapping("/symbols")
    public ResponseEntity<List<String>> getAllSymbols() {
        log.info("Fetching all available stock symbols");
        return ResponseEntity.ok(ALL_SYMBOLS);
    }
    
    @GetMapping("/{symbol}")
    public ResponseEntity<List<StockDataDTO>> getStockData(@PathVariable String symbol) {
        log.info("Fetching stock data for symbol: {}", symbol);
        List<StockDataDTO> data = stockDataService.getStockData(symbol);
        if (data.isEmpty() && ALL_SYMBOLS.contains(symbol.toUpperCase())) {
            log.info("No data found for {}, fetching from Python yfinance service", symbol);
            yfinanceService.fetchAndSaveStockData(symbol, 100);
            data = stockDataService.getStockData(symbol);
        }
        return ResponseEntity.ok(data);
    }
    
    @GetMapping("/{symbol}/range")
    public ResponseEntity<List<StockDataDTO>> getStockDataByRange(
            @PathVariable String symbol,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        log.info("Fetching stock data for {} from {} to {}", symbol, startDate, endDate);
        List<StockDataDTO> data = stockDataService.getStockDataByDateRange(symbol, startDate, endDate);
        return ResponseEntity.ok(data);
    }
    
    @PostMapping("/{symbol}/fetch")
    public ResponseEntity<Void> fetchRealData(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "100") int days) {
        log.info("Fetching {} days of data for {} from Python yfinance service", days, symbol);
        yfinanceService.fetchAndSaveStockData(symbol, days);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping
    public ResponseEntity<Void> saveStockData(@RequestBody List<StockDataDTO> data) {
        log.info("Saving {} stock data records", data.size());
        stockDataService.saveStockData(data);
        return ResponseEntity.ok().build();
    }
}