package com.example.stock.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class YfinanceResponseDTO {
    private boolean success;
    private String symbol;
    private List<YfinanceDataDTO> data;
    private String error;
}
