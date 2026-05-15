package com.example.stock.repository;

import com.example.stock.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    List<ChatMessage> findByUserIdOrderByCreatedAtAsc(Long userId);
    
    List<ChatMessage> findByUserIdIsNullOrderByCreatedAtAsc();
    
    void deleteByUserId(Long userId);
}
