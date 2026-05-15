package com.example.stock.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentResponseDTO {
    private String agentName;
    private String agentType;
    private String result;
    private Double confidence;
    private String recommendation;
    private List<String> supportingFactors;
    private String symbol;
}