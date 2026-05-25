package com.enterprise.integration.controller;

import com.enterprise.integration.service.MessageRouterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping
@RequiredArgsConstructor
@Slf4j
public class SystemController {

    private final MessageRouterService routerService;

    /**
     * Health check
     */
    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        log.info("Health check");
        
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("timestamp", LocalDateTime.now());
        health.put("service", "Message Router Service");
        health.put("version", "1.0.0");
        
        return ResponseEntity.ok(health);
    }

    /**
     * Obter estatísticas de roteamento
     */
    @GetMapping("/statistics")
    public ResponseEntity<?> getStatistics() {
        log.info("Obtendo estatísticas de roteamento");
        
        var stats = routerService.getRoutingStatistics();
        
        Map<String, Object> response = new HashMap<>();
        response.put("totalMessages", stats.totalMessages);
        response.put("processedMessages", stats.processedMessages);
        response.put("pendingMessages", stats.totalMessages - stats.processedMessages);
        response.put("totalRoutes", stats.totalRoutes);
        response.put("timestamp", LocalDateTime.now());
        
        return ResponseEntity.ok(response);
    }

    /**
     * Informações da API
     */
    @GetMapping("/info")
    public ResponseEntity<?> getInfo() {
        log.info("Obtendo informações da API");
        
        Map<String, Object> info = new HashMap<>();
        info.put("name", "Enterprise Integration Pattern - Content-Based Router");
        info.put("version", "1.0.0");
        info.put("pattern", "Content-Based Router (EIP)");
        info.put("description", "Serviço de roteamento de mensagens baseado em conteúdo");
        info.put("endpoints", new String[]{
            "POST /api/messages - Criar mensagem",
            "POST /api/messages/{id}/route - Rotear mensagem",
            "GET /api/messages - Listar mensagens",
            "GET /api/messages/{id} - Obter mensagem",
            "POST /api/messages/process-all - Processar pendentes",
            "POST /api/routes - Criar rota",
            "GET /api/routes - Listar rotas",
            "GET /api/statistics - Estatísticas"
        });
        
        return ResponseEntity.ok(info);
    }
}
