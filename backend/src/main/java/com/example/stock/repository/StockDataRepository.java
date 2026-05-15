package com.example.stock.repository;

import com.example.stock.entity.StockData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface StockDataRepository extends JpaRepository<StockData, Long> {
    List<StockData> findBySymbolOrderByDateDesc(String symbol);
    List<StockData> findBySymbolAndDateBetweenOrderByDateAsc(String symbol, LocalDate startDate, LocalDate endDate);

    List<StockData> findFirst10BySymbolOrderByDateDesc(String symbol);

    Page<StockData> findBySymbolOrderByDateDesc(String symbol, Pageable pageable);

    StockData findTopBySymbolOrderByDateDesc(String symbol);

    // 检查是否存在某股票某日期的数据
    boolean existsBySymbolAndDate(String symbol, LocalDate date);

    // 统计某股票的数据点数
    long countBySymbol(String symbol);
}
