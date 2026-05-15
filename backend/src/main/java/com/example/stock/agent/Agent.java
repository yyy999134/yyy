package com.example.stock.agent;

import com.example.stock.dto.AgentResponseDTO;

public interface Agent {
    String getAgentName();
    String getAgentType();
    AgentResponseDTO execute(String symbol, Object... params);
}