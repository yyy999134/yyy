package com.example.stock.controller;

import com.example.stock.agent.Agent;
import com.example.stock.agent.AgentManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentManager agentManager;

    public AgentController(AgentManager agentManager) {
        this.agentManager = agentManager;
    }

    @GetMapping("/status")
    public ResponseEntity<List<Map<String, String>>> getAgentStatus() {
        List<Map<String, String>> statusList = new ArrayList<>();
        for (Agent agent : agentManager.getAgents()) {
            Map<String, String> status = new HashMap<>();
            status.put("name", agent.getAgentName());
            status.put("type", agent.getAgentType());
            status.put("status", "active");
            statusList.add(status);
        }
        return ResponseEntity.ok(statusList);
    }

    @GetMapping("/list")
    public ResponseEntity<List<Map<String, String>>> getAgentList() {
        List<Map<String, String>> agentList = new ArrayList<>();
        for (Agent agent : agentManager.getAgents()) {
            Map<String, String> agentInfo = new HashMap<>();
            agentInfo.put("name", agent.getAgentName());
            agentInfo.put("type", agent.getAgentType());
            agentList.add(agentInfo);
        }
        return ResponseEntity.ok(agentList);
    }
}
