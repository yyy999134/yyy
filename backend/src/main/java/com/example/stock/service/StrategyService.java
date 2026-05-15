package com.example.stock.service;

import com.example.stock.dto.StrategyDTO;
import com.example.stock.entity.Strategy;
import com.example.stock.repository.StrategyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StrategyService {
    
    private final StrategyRepository strategyRepository;
    
    public List<StrategyDTO> getAllStrategies() {
        return strategyRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }
    
    public StrategyDTO getStrategyById(Long id) {
        return strategyRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }
    
    public StrategyDTO createStrategy(StrategyDTO dto) {
        Strategy strategy = Strategy.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .type(dto.getType())
                .params(dto.getParams())
                .build();
        
        Strategy saved = strategyRepository.save(strategy);
        log.info("Created strategy: {}", saved.getName());
        return toDTO(saved);
    }
    
    public StrategyDTO updateStrategy(Long id, StrategyDTO dto) {
        return strategyRepository.findById(id)
                .map(existing -> {
                    existing.setName(dto.getName());
                    existing.setDescription(dto.getDescription());
                    existing.setType(dto.getType());
                    existing.setParams(dto.getParams());
                    Strategy saved = strategyRepository.save(existing);
                    log.info("Updated strategy: {}", saved.getName());
                    return toDTO(saved);
                })
                .orElse(null);
    }
    
    public void deleteStrategy(Long id) {
        strategyRepository.deleteById(id);
        log.info("Deleted strategy with id: {}", id);
    }
    
    public void deleteAllStrategies() {
        strategyRepository.deleteAll();
        log.info("Deleted all strategies");
    }
    
    private StrategyDTO toDTO(Strategy entity) {
        return StrategyDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .type(entity.getType())
                .params(entity.getParams())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}