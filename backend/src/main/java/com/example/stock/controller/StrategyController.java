package com.example.stock.controller;

import com.example.stock.dto.StrategyDTO;
import com.example.stock.service.JwtService;
import com.example.stock.service.StrategyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/strategies")
@RequiredArgsConstructor
public class StrategyController {
    
    private final StrategyService strategyService;
    private final JwtService jwtService;
    
    @GetMapping
    public ResponseEntity<List<StrategyDTO>> getAllStrategies() {
        log.info("Fetching all strategies");
        return ResponseEntity.ok(strategyService.getAllStrategies());
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<StrategyDTO> getStrategyById(@PathVariable Long id) {
        log.info("Fetching strategy with id: {}", id);
        StrategyDTO strategy = strategyService.getStrategyById(id);
        if (strategy == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(strategy);
    }
    
    @PostMapping
    public ResponseEntity<?> createStrategy(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody StrategyDTO strategy) {
        log.info("Creating strategy: {}", strategy.getName());
        if (!isAdmin(authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("只有管理员可以创建策略");
        }
        return ResponseEntity.ok(strategyService.createStrategy(strategy));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<?> updateStrategy(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id,
            @RequestBody StrategyDTO strategy) {
        log.info("Updating strategy with id: {}", id);
        if (!isAdmin(authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("只有管理员可以修改策略");
        }
        StrategyDTO updated = strategyService.updateStrategy(id, strategy);
        if (updated == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updated);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteStrategy(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id) {
        log.info("Deleting strategy with id: {}", id);
        if (!isAdmin(authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("只有管理员可以删除策略");
        }
        strategyService.deleteStrategy(id);
        return ResponseEntity.ok().build();
    }
    
    private boolean isAdmin(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return false;
        }
        String token = authHeader.replace("Bearer ", "");
        if (!jwtService.validateToken(token)) {
            return false;
        }
        String role = jwtService.getRoleFromToken(token);
        return "ADMIN".equals(role);
    }
}