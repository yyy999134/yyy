package com.example.stock.controller;

import com.example.stock.dto.ApiResponse;
import com.example.stock.service.ChatMessageService;
import com.example.stock.service.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    
    private final ChatMessageService chatMessageService;
    private final JwtService jwtService;
    
    @GetMapping("/messages")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getMessages(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = extractUserId(authHeader);
            List<com.example.stock.entity.ChatMessage> messages;
            if (userId != null) {
                messages = chatMessageService.getUserMessages(userId);
            } else {
                messages = chatMessageService.getDefaultMessages();
            }
            
            List<Map<String, Object>> result = messages.stream().map(m -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", m.getId());
                map.put("type", m.getType());
                map.put("text", m.getText());
                map.put("time", m.getTime());
                return map;
            }).collect(Collectors.toList());
            
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            log.error("Failed to get messages", e);
            return ResponseEntity.ok(ApiResponse.error("获取消息失败"));
        }
    }
    
    @PostMapping("/messages")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveMessage(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, String> request) {
        try {
            Long userId = extractUserId(authHeader);
            String type = request.get("type");
            String text = request.get("text");
            
            com.example.stock.entity.ChatMessage message = chatMessageService.saveMessage(userId, type, text);
            
            Map<String, Object> result = new HashMap<>();
            result.put("id", message.getId());
            result.put("type", message.getType());
            result.put("text", message.getText());
            result.put("time", message.getTime());
            
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            log.error("Failed to save message", e);
            return ResponseEntity.badRequest().body(ApiResponse.error("保存消息失败"));
        }
    }
    
    @DeleteMapping("/messages")
    public ResponseEntity<ApiResponse<String>> clearMessages(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = extractUserId(authHeader);
            if (userId != null) {
                chatMessageService.clearMessages(userId);
            }
            return ResponseEntity.ok(ApiResponse.success("已清空对话"));
        } catch (Exception e) {
            log.error("Failed to clear messages", e);
            return ResponseEntity.badRequest().body(ApiResponse.error("清空对话失败"));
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
