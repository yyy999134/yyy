package com.example.stock.controller;

import com.example.stock.dto.ApiResponse;
import com.example.stock.entity.WatchlistItem;
import com.example.stock.service.JwtService;
import com.example.stock.service.WatchlistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/watchlist")
@RequiredArgsConstructor
public class WatchlistController {
    
    private final WatchlistService watchlistService;
    private final JwtService jwtService;
    
    @GetMapping
    public ResponseEntity<ApiResponse<List<WatchlistItem>>> getWatchlist(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId == null) {
                return ResponseEntity.ok(ApiResponse.success(new ArrayList<>()));
            }
            List<WatchlistItem> watchlist = watchlistService.getUserWatchlist(userId);
            return ResponseEntity.ok(ApiResponse.success(watchlist));
        } catch (Exception e) {
            log.error("Failed to get watchlist", e);
            return ResponseEntity.ok(ApiResponse.error("获取关注列表失败"));
        }
    }
    
    @PostMapping("/{symbol}")
    public ResponseEntity<ApiResponse<WatchlistItem>> addToWatchlist(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String symbol) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId == null) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "请先登录", null));
            }
            WatchlistItem item = watchlistService.addToWatchlist(userId, symbol);
            return ResponseEntity.ok(new ApiResponse<>(true, "已添加关注", item));
        } catch (Exception e) {
            log.error("Failed to add to watchlist", e);
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false, "添加关注失败", null));
        }
    }
    
    @DeleteMapping("/{symbol}")
    public ResponseEntity<ApiResponse<String>> removeFromWatchlist(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String symbol) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId == null) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("请先登录"));
            }
            watchlistService.removeFromWatchlist(userId, symbol);
            return ResponseEntity.ok(ApiResponse.success("已取消关注"));
        } catch (Exception e) {
            log.error("Failed to remove from watchlist", e);
            return ResponseEntity.badRequest().body(ApiResponse.error("取消关注失败"));
        }
    }
    
    @GetMapping("/check/{symbol}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> checkWatchlist(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String symbol) {
        try {
            Long userId = extractUserId(authHeader);
            boolean inWatchlist = userId != null && watchlistService.isInWatchlist(userId, symbol);
            Map<String, Boolean> result = new HashMap<>();
            result.put("inWatchlist", inWatchlist);
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            Map<String, Boolean> result = new HashMap<>();
            result.put("inWatchlist", false);
            return ResponseEntity.ok(ApiResponse.success(result));
        }
    }
    
    private Long extractUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.replace("Bearer ", "");
        if (!jwtService.validateToken(token)) {
            return null;
        }
        return jwtService.getUserIdFromToken(token);
    }
}
