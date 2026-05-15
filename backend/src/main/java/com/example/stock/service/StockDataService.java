package com.example.stock.service;

import com.example.stock.dto.StockDataDTO;
import com.example.stock.entity.StockData;
import com.example.stock.repository.StockDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockDataService {
    
    private final StockDataRepository stockDataRepository;
    private final YfinanceService yfinanceService;
    
    public List<StockDataDTO> getStockData(String symbol) {
        List<StockData> data = stockDataRepository.findBySymbolOrderByDateDesc(symbol);
        
        if (data.isEmpty()) {
            log.warn("No data found for {}, fetching from Yahoo Finance", symbol);
            yfinanceService.fetchAndSaveStockData(symbol, 30);
            data = stockDataRepository.findBySymbolOrderByDateDesc(symbol);
        }
        
        return data.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }
    
    public List<StockDataDTO> getStockDataByDateRange(String symbol, LocalDate startDate, LocalDate endDate) {
        List<StockData> data = stockDataRepository.findBySymbolAndDateBetweenOrderByDateAsc(symbol, startDate, endDate);
        
        if (data.isEmpty()) {
            log.warn("No data found for {} in range {} to {}, fetching from Yahoo Finance", symbol, startDate, endDate);
            int days = (int) java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate);
            yfinanceService.fetchAndSaveStockData(symbol, days + 10);
            data = stockDataRepository.findBySymbolAndDateBetweenOrderByDateAsc(symbol, startDate, endDate);
        }
        
        return data.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }
    
    public void saveStockData(List<StockDataDTO> dataList) {
        List<StockData> entities = dataList.stream()
                .map(this::toEntity)
                .collect(Collectors.toList());
        stockDataRepository.saveAll(entities);
        log.info("Saved {} stock data records", entities.size());
    }
    
    private StockDataDTO toDTO(StockData entity) {
        return StockDataDTO.builder()
                .symbol(entity.getSymbol())
                .date(entity.getDate())
                .open(entity.getOpen())
                .high(entity.getHigh())
                .low(entity.getLow())
                .close(entity.getClose())
                .volume(entity.getVolume())
                .adjClose(entity.getAdjClose())
                .build();
    }
    
    private StockData toEntity(StockDataDTO dto) {
        return StockData.builder()
                .symbol(dto.getSymbol())
                .date(dto.getDate())
                .open(dto.getOpen())
                .high(dto.getHigh())
                .low(dto.getLow())
                .close(dto.getClose())
                .volume(dto.getVolume())
                .adjClose(dto.getAdjClose())
                .build();
    }
}
