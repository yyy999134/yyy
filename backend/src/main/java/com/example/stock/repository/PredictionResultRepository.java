package com.example.stock.repository;

import com.example.stock.entity.PredictionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PredictionResultRepository extends JpaRepository<PredictionResult, Long> {
    List<PredictionResult> findBySymbolOrderByPredictionDateDesc(String symbol);
    List<PredictionResult> findByStrategyId(Long strategyId);
    List<PredictionResult> findByPredictionDateBetween(LocalDateTime start, LocalDateTime end);
    @Modifying
    void deleteBySymbol(String symbol);

    List<PredictionResult> findBySymbolAndStrategyIdAndPredictionDaysAndPredictionDateAfter(
            String symbol, Long strategyId, Integer days, LocalDateTime after);

    @Modifying
    void deleteBySymbolAndStrategyIdAndPredictionDays(
            String symbol, Long strategyId, Integer days);
    
    // 用户隔离相关方法
    List<PredictionResult> findByUserIdOrderByPredictionDateDesc(Long userId);
    List<PredictionResult> findByUserIdAndSymbolOrderByPredictionDateDesc(Long userId, String symbol);
    @Modifying
    void deleteByUserId(Long userId);
    
    List<PredictionResult> findByUserIdAndSymbolAndStrategyIdAndPredictionDaysAndPredictionDateAfter(
            Long userId, String symbol, Long strategyId, Integer days, LocalDateTime after);
}