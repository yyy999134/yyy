package com.example.stock.service;

import com.example.stock.dto.YfinanceDataDTO;
import com.example.stock.dto.YfinanceResponseDTO;
import com.example.stock.entity.StockData;
import com.example.stock.repository.StockDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class YfinanceService {

    private final RestTemplate restTemplate;
    private final StockDataRepository stockDataRepository;

    @Value("${yfinance.service.url:http://localhost:5000}")
    private String yfinanceServiceUrl;

    @Value("${yfinance.service.max-retries:3}")
    private int maxRetries;

    @Value("${yfinance.service.retry-delay-ms:2000}")
    private long retryDelayMs;

    public boolean fetchAndSaveStockData(String symbol, int days) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                if (tryFetchFromPythonService(symbol, days)) {
                    return true;
                }
            } catch (Exception e) {
                log.warn("Python yfinance service attempt {}/{} failed for {}: {}",
                        attempt, maxRetries, symbol, e.getMessage());
            }

            if (attempt < maxRetries) {
                log.info("Retrying {} in {}ms (attempt {}/{})", symbol, retryDelayMs, attempt + 1, maxRetries);
                try {
                    Thread.sleep(retryDelayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        log.error("All {} attempts failed to fetch data from Python yfinance service for {}", maxRetries, symbol);
        log.error("Please ensure the Python yfinance service is running: cd python-service && python app.py");
        return false;
    }

    private boolean tryFetchFromPythonService(String symbol, int days) {
        String url = String.format("%s/api/stock/%s?days=%d", yfinanceServiceUrl, symbol, days);
        log.info("Fetching data from Python yfinance service for {} ({} days): {}", symbol, days, url);

        ResponseEntity<YfinanceResponseDTO> response = restTemplate.getForEntity(url, YfinanceResponseDTO.class);

        if (response.getBody() != null && response.getBody().getData() != null) {
            List<YfinanceDataDTO> dataList = response.getBody().getData();
            if (dataList.isEmpty()) {
                log.warn("Python yfinance service returned empty data for {}", symbol);
                return false;
            }
            saveStockData(symbol, dataList);
            log.info("Successfully fetched {} data points for {} from Python yfinance service",
                    dataList.size(), symbol);
            return true;
        } else {
            log.warn("Python yfinance service returned null data for {}", symbol);
            return false;
        }
    }

    private void saveStockData(String symbol, List<YfinanceDataDTO> dataList) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (YfinanceDataDTO data : dataList) {
            LocalDate date = LocalDate.parse(data.getDate(), formatter);
            saveOrUpdateStockData(symbol, date, data.getOpen(), data.getHigh(),
                    data.getLow(), data.getClose(), data.getVolume(), data.getAdjClose());
        }
    }

    private void saveOrUpdateStockData(String symbol, LocalDate date, Double open, Double high,
                                        Double low, Double close, Long volume, Double adjClose) {
        List<StockData> existingList = stockDataRepository.findBySymbolAndDateBetweenOrderByDateAsc(symbol, date, date);

        if (!existingList.isEmpty()) {
            StockData existing = existingList.get(0);
            if (open != null) existing.setOpen(open);
            if (high != null) existing.setHigh(high);
            if (low != null) existing.setLow(low);
            if (close != null) existing.setClose(close);
            if (volume != null) existing.setVolume(volume);
            if (adjClose != null) existing.setAdjClose(adjClose);
            stockDataRepository.save(existing);
        } else {
            StockData newData = StockData.builder()
                    .symbol(symbol)
                    .date(date)
                    .open(open != null ? open : close)
                    .high(high != null ? high : close)
                    .low(low != null ? low : close)
                    .close(close)
                    .volume(volume != null ? volume : 0L)
                    .adjClose(adjClose != null ? adjClose : close)
                    .build();
            stockDataRepository.save(newData);
        }
    }
}
