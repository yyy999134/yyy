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
public class StrategyDTO {
    private Long id;
    private String name;
    private String description;
    private String type;
    private String params;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}