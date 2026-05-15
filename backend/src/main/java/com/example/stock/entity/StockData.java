package com.example.stock.entity;

import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "stock_data")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockData {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "symbol", nullable = false)
    private String symbol;
    
    @Column(name = "date", nullable = false)
    private LocalDate date;
    
    @Column(name = "open")
    private Double open;
    
    @Column(name = "high")
    private Double high;
    
    @Column(name = "low")
    private Double low;
    
    @Column(name = "close")
    private Double close;
    
    @Column(name = "volume")
    private Long volume;
    
    @Column(name = "adj_close")
    private Double adjClose;
}