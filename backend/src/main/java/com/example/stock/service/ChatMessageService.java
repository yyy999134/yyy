package com.example.stock.service;

import com.example.stock.entity.ChatMessage;
import com.example.stock.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMessageService {
    
    private final ChatMessageRepository chatMessageRepository;
    
    public List<ChatMessage> getUserMessages(Long userId) {
        return chatMessageRepository.findByUserIdOrderByCreatedAtAsc(userId);
    }
    
    public List<ChatMessage> getDefaultMessages() {
        return chatMessageRepository.findByUserIdIsNullOrderByCreatedAtAsc();
    }
    
    @Transactional
    public ChatMessage saveMessage(Long userId, String type, String text) {
        ChatMessage message = ChatMessage.builder()
                .userId(userId)
                .type(type)
                .text(text)
                .time(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")))
                .build();
        return chatMessageRepository.save(message);
    }
    
    @Transactional
    public void clearMessages(Long userId) {
        chatMessageRepository.deleteByUserId(userId);
        log.info("Cleared chat messages for user {}", userId);
    }
}
