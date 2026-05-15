package com.example.stock.entity;

import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "prediction_results")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResult {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id")
    private Long userId;
    
    @Column(name = "strategy_id")
    private Long strategyId;
    
    @Column(name = "symbol", nullable = false)
    private String symbol;
    
    @Column(name = "prediction_date")
    private LocalDateTime predictionDate;
    
    @Column(name = "predicted_price")
    private Double predictedPrice;
    
    @Column(name = "confidence")
    private Double confidence;
    
    @Column(name = "recommendation")
    private String recommendation;
    
    @Column(name = "analysis", columnDefinition = "TEXT")
    private String analysis;
    
    @Column(name = "agent_type")
    private String agentType;

    @Column(name = "prediction_days")
    private Integer predictionDays;
}