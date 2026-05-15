package com.example.stock.config;

import com.example.stock.agent.AgentManager;
import com.example.stock.dto.StrategyDTO;
import com.example.stock.entity.User;
import com.example.stock.repository.UserRepository;
import com.example.stock.service.StrategyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer {
    
    private final StrategyService strategyService;
    private final AgentManager agentManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    
    @PostConstruct
    public void initialize() {
        log.info("Initializing application data...");
        
        agentManager.initialize();
        initializeAdminUser();
        initializeDefaultStrategies();
        
        log.info("Application data initialization complete (stock data will be updated by StockDataUpdateService)");
    }
    
    private void initializeAdminUser() {
        if (!userRepository.existsByUsername("admin")) {
            User admin = User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("Admin123"))
                    .email("admin@example.com")
                    .role("ADMIN")
                    .isActive(true)
                    .build();
            userRepository.save(admin);
            log.info("Default admin user created: admin/Admin123");
        } else {
            User existingAdmin = userRepository.findByUsername("admin").orElse(null);
            if (existingAdmin != null) {
                existingAdmin.setPassword(passwordEncoder.encode("Admin123"));
                existingAdmin.setRole("ADMIN");
                existingAdmin.setIsActive(true);
                userRepository.save(existingAdmin);
                log.info("Admin user password updated to: Admin123");
            }
        }
    }
    
    private void initializeDefaultStrategies() {
        List<StrategyDTO> existingStrategies = strategyService.getAllStrategies();
        
        boolean hasEnglishNames = existingStrategies.stream().anyMatch(s -> 
            s.getName().startsWith("Simple") || 
            s.getName().startsWith("RSI Over") || 
            s.getName().startsWith("MACD Strategy") ||
            s.getName().startsWith("Multi-Agent")
        );
        
        boolean hasDuplicates = existingStrategies.size() > 4;
        
        // 检查策略类型是否正确（新类型：MA_CROSS, RSI_OS, MACD, ENSEMBLE）
        boolean hasCorrectTypes = existingStrategies.stream().anyMatch(s -> 
            "MA_CROSS".equals(s.getType()) || 
            "RSI_OS".equals(s.getType()) ||
            "MACD".equals(s.getType())
        );
        
        if (hasEnglishNames || hasDuplicates || !hasCorrectTypes) {
            log.info("Cleaning up existing strategies (English names: {}, duplicates: {}, correct types: {})", 
                    hasEnglishNames, hasDuplicates, hasCorrectTypes);
            // 删除所有策略以重新初始化
            strategyService.deleteAllStrategies();
            log.info("Deleted {} strategies", existingStrategies.size());
            // 重新初始化中文策略
            initializeStrategiesWithChineseNames();
        } else if (existingStrategies.isEmpty()) {
            initializeStrategiesWithChineseNames();
        } else {
            log.info("Strategies already exist with correct types, skipping initialization");
        }
    }
    
    private void initializeStrategiesWithChineseNames() {
        List<StrategyDTO> strategies = Arrays.asList(
                StrategyDTO.builder()
                        .name("均线交叉策略")
                        .description("使用SMA短期和长期均线交叉信号进行交易决策，金叉买入，死叉卖出")
                        .type("MA_CROSS")
                        .params("{\"shortPeriod\": 20, \"longPeriod\": 50}")
                        .build(),
                StrategyDTO.builder()
                        .name("RSI超买超卖策略")
                        .description("使用RSI指标检测超买超卖状态，超卖买入，超买卖出")
                        .type("RSI_OS")
                        .params("{\"period\": 14, \"overbought\": 70, \"oversold\": 30}")
                        .build(),
                StrategyDTO.builder()
                        .name("MACD策略")
                        .description("使用MACD线和信号线交叉进行交易决策，零轴上金叉买入，死叉卖出")
                        .type("MACD")
                        .params("{\"fastPeriod\": 12, \"slowPeriod\": 26, \"signalPeriod\": 9}")
                        .build(),
                StrategyDTO.builder()
                        .name("多智能体集成策略")
                        .description("结合技术分析、基本面分析和情绪分析多个智能体进行稳健预测")
                        .type("ENSEMBLE")
                        .params("{\"agents\": [\"TECHNICAL\", \"FUNDAMENTAL\", \"SENTIMENT\"]}")
                        .build()
        );

        strategies.forEach(strategyService::createStrategy);
        log.info("Default strategies initialized with Chinese names");
    }
}