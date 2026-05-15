package com.example.stock.controller;

import com.example.stock.dto.ApiResponse;
import com.example.stock.entity.Notification;
import com.example.stock.service.JwtService;
import com.example.stock.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    
    private final NotificationService notificationService;
    private final JwtService jwtService;
    
    @GetMapping
    public ResponseEntity<ApiResponse<List<Notification>>> getNotifications(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId == null) {
                return ResponseEntity.ok(ApiResponse.success(new ArrayList<>()));
            }
            List<Notification> notifications = notificationService.getUserNotifications(userId);
            return ResponseEntity.ok(ApiResponse.success(notifications));
        } catch (Exception e) {
            log.error("Failed to get notifications", e);
            return ResponseEntity.ok(ApiResponse.error("获取通知失败"));
        }
    }
    
    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Long>> getUnreadCount(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId == null) {
                return ResponseEntity.ok(ApiResponse.success(0L));
            }
            long count = notificationService.getUnreadCount(userId);
            return ResponseEntity.ok(ApiResponse.success(count));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.success(0L));
        }
    }
    
    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<String>> markAsRead(@PathVariable Long id) {
        try {
            notificationService.markAsRead(id);
            return ResponseEntity.ok(ApiResponse.success("已标记已读"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("操作失败"));
        }
    }
    
    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<String>> markAllAsRead(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId != null) {
                notificationService.markAllAsRead(userId);
            }
            return ResponseEntity.ok(ApiResponse.success("全部已读"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("操作失败"));
        }
    }
    
    @DeleteMapping
    public ResponseEntity<ApiResponse<String>> clearAll(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId != null) {
                notificationService.clearAll(userId);
            }
            return ResponseEntity.ok(ApiResponse.success("已清空通知"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("清空失败"));
        }
    }
    
    @PostMapping
    public ResponseEntity<ApiResponse<Notification>> createNotification(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, String> request) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId == null) {
                return ResponseEntity.ok(ApiResponse.error("未登录"));
            }
            String title = request.get("title");
            String text = request.get("text");
            String type = request.getOrDefault("type", "info");
            Notification notification = notificationService.createNotification(userId, title, text, type);
            return ResponseEntity.ok(ApiResponse.success(notification));
        } catch (Exception e) {
            log.error("Failed to create notification", e);
            return ResponseEntity.badRequest().body(ApiResponse.error("创建通知失败"));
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
