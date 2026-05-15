package com.example.stock.controller;

import com.example.stock.dto.AgentResponseDTO;
import com.example.stock.dto.PredictionRequestDTO;
import com.example.stock.dto.PredictionResultDTO;
import com.example.stock.service.JwtService;
import com.example.stock.service.PredictionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/predictions")
@RequiredArgsConstructor
public class PredictionController {
    
    private final PredictionService predictionService;
    private final JwtService jwtService;
    
    @PostMapping("/analyze")
    public ResponseEntity<AgentResponseDTO> analyzeStock(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody List<String> symbols) {
        log.info("Analyzing stocks: {}", symbols);
        if (symbols.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        AgentResponseDTO result = predictionService.runAnalysis(symbols.get(0));
        return ResponseEntity.ok(result);
    }
    
    @PostMapping
    public ResponseEntity<List<PredictionResultDTO>> runPrediction(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody PredictionRequestDTO request) {
        log.info("Running prediction with request: {}", request);
        Long userId = extractUserId(authHeader);
        List<PredictionResultDTO> results = predictionService.runPrediction(request, userId);
        return ResponseEntity.ok(results);
    }
    
    @GetMapping
    public ResponseEntity<List<PredictionResultDTO>> getAllResults(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        log.info("Fetching prediction results");
        Long userId = extractUserId(authHeader);
        return ResponseEntity.ok(predictionService.getResultsByUserId(userId));
    }
    
    @GetMapping("/{symbol}")
    public ResponseEntity<List<PredictionResultDTO>> getResultsBySymbol(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String symbol) {
        log.info("Fetching prediction results for symbol: {}", symbol);
        Long userId = extractUserId(authHeader);
        return ResponseEntity.ok(predictionService.getResultsByUserIdAndSymbol(userId, symbol));
    }
    
    @DeleteMapping
    public ResponseEntity<Void> deleteAllPredictions(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        log.info("Deleting prediction results");
        Long userId = extractUserId(authHeader);
        predictionService.deleteByUserId(userId);
        return ResponseEntity.ok().build();
    }
    
    private Long extractUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Authorization header is null or does not start with Bearer");
            return null;
        }
        String token = authHeader.replace("Bearer ", "");
        if (!jwtService.validateToken(token)) {
            log.warn("JWT token validation failed");
            return null;
        }
        Long userId = jwtService.getUserIdFromToken(token);
        log.info("Extracted userId from token: {}", userId);
        return userId;
    }
}