package com.example.stock.service;

import com.example.stock.entity.WatchlistItem;
import com.example.stock.repository.WatchlistItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class WatchlistService {
    
    private final WatchlistItemRepository watchlistItemRepository;
    
    public List<WatchlistItem> getUserWatchlist(Long userId) {
        return watchlistItemRepository.findByUserId(userId);
    }
    
    @Transactional
    public WatchlistItem addToWatchlist(Long userId, String symbol) {
        if (watchlistItemRepository.existsByUserIdAndSymbol(userId, symbol)) {
            return watchlistItemRepository.findByUserIdAndSymbol(userId, symbol).orElse(null);
        }
        WatchlistItem item = WatchlistItem.builder()
                .userId(userId)
                .symbol(symbol.toUpperCase())
                .build();
        return watchlistItemRepository.save(item);
    }
    
    @Transactional
    public void removeFromWatchlist(Long userId, String symbol) {
        watchlistItemRepository.deleteByUserIdAndSymbol(userId, symbol);
        log.info("Removed {} from user {} watchlist", symbol, userId);
    }
    
    public boolean isInWatchlist(Long userId, String symbol) {
        return watchlistItemRepository.existsByUserIdAndSymbol(userId, symbol);
    }
}
