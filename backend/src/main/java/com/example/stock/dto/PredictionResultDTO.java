package com.example.stock.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResultDTO {
    private Long id;
    private Long strategyId;
    private String symbol;
    private LocalDateTime predictionDate;
    private Double predictedPrice;
    private Double confidence;
    private String recommendation;
    private String analysis;
    private String agentType;
    private Integer predictionDays;
}