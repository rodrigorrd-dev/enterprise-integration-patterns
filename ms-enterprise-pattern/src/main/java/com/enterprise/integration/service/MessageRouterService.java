package com.enterprise.integration.service;

import com.enterprise.integration.entity.Message;
import com.enterprise.integration.entity.Route;
import com.enterprise.integration.entity.RouteLog;
import com.enterprise.integration.repository.MessageRepository;
import com.enterprise.integration.repository.RouteRepository;
import com.enterprise.integration.repository.RouteLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageRouterService {

    private final MessageRepository messageRepository;
    private final RouteRepository routeRepository;
    private final RouteLogRepository routeLogRepository;

    /**
     * Processa uma mensagem através do Content-Based Router
     * Analisa o conteúdo da mensagem e a encaminha para o destino apropriado
     */
    @Transactional
    public String routeMessage(Message message) {
        log.info("Iniciando roteamento da mensagem ID: {}", message.getId());
        
        try {
            // Determinar a rota com base no tipo de mensagem
            Route route = determineRoute(message);
            
            if (route != null) {
                log.debug("Rota determinada: {} -> {}", route.getRouteName(), route.getDestination());
                
                // Processar o roteamento
                String result = processRoute(message, route);
                
                // Registrar o log do roteamento
                createRouteLog(message, route, "SUCCESS", result);
                
                // Atualizar a mensagem como processada
                message.setProcessed(true);
                message.setProcessedAt(LocalDateTime.now());
                message.setDestinationSystem(route.getDestination());
                messageRepository.save(message);
                
                // Incrementar contador de processadas
                route.setProcessedCount(route.getProcessedCount() + 1);
                routeRepository.save(route);
                
                log.info("Mensagem {} roteada com sucesso para: {}", message.getId(), route.getDestination());
                return "Mensagem roteada para: " + route.getDestination();
            } else {
                log.warn("Nenhuma rota encontrada para a mensagem ID: {}", message.getId());
                createRouteLog(message, null, "FAILED", "Nenhuma rota disponível");
                return "Nenhuma rota disponível para esta mensagem";
            }
        } catch (Exception e) {
            log.error("Erro ao rotear mensagem ID: {}", message.getId(), e);
            createRouteLog(message, null, "FAILED", "Erro: " + e.getMessage());
            throw new RuntimeException("Erro ao rotear mensagem: " + e.getMessage());
        }
    }

    /**
     * Determina a rota adequada para uma mensagem analisando seu conteúdo
     * Implementa a lógica do Content-Based Router
     */
    private Route determineRoute(Message message) {
        // Buscar rotas ativas
        List<Route> activeRoutes = routeRepository.findByActiveTrue();
        
        for (Route route : activeRoutes) {
            if (matchesCondition(message, route)) {
                return route;
            }
        }
        
        return null;
    }

    /**
     * Verifica se uma mensagem atende aos critérios da rota
     */
    private boolean matchesCondition(Message message, Route route) {
        String condition = route.getCondition();
        String expectedValue = route.getExpectedValue();
        
        switch (condition.toLowerCase()) {
            case "messagetype":
                return message.getMessageType().equalsIgnoreCase(expectedValue);
            case "priority":
                return message.getPriority().equalsIgnoreCase(expectedValue);
            case "sourcesystem":
                return message.getSourceSystem().equalsIgnoreCase(expectedValue);
            default:
                log.warn("Condição desconhecida: {}", condition);
                return false;
        }
    }

    /**
     * Processa o roteamento da mensagem
     * Simula o envio para o destino configurado
     */
    private String processRoute(Message message, Route route) {
        String destination = route.getDestination().toLowerCase();
        
        log.info("Processando roteamento para destino: {}", destination);
        
        switch (destination) {
            case "system_a":
                return simulateSendToSystemA(message, route);
            case "system_b":
                return simulateSendToSystemB(message, route);
            case "database":
                return simulateSaveToDatabase(message, route);
            case "queue":
                return simulateSendToQueue(message, route);
            case "notification_service":
                return simulateSendNotification(message, route);
            default:
                return "Enviado para: " + destination;
        }
    }

    private String simulateSendToSystemA(Message message, Route route) {
        log.debug("Simulando envio para System A - ID: {}", message.getId());
        // Simular envio para System A
        return "Enviado para System A via API REST";
    }

    private String simulateSendToSystemB(Message message, Route route) {
        log.debug("Simulando envio para System B - ID: {}", message.getId());
        // Simular envio para System B
        return "Enviado para System B via Message Queue";
    }

    private String simulateSaveToDatabase(Message message, Route route) {
        log.debug("Simulando salvamento em Database - ID: {}", message.getId());
        // Simular salvamento em banco
        return "Salvo em banco de dados";
    }

    private String simulateSendToQueue(Message message, Route route) {
        log.debug("Simulando envio para Queue - ID: {}", message.getId());
        // Simular envio para fila
        return "Enviado para fila de processamento";
    }

    private String simulateSendNotification(Message message, Route route) {
        log.debug("Simulando envio de notificação - ID: {}", message.getId());
        // Simular envio de notificação
        return "Notificação enviada";
    }

    /**
     * Cria um log do roteamento realizado
     */
    private void createRouteLog(Message message, Route route, String status, String details) {
        RouteLog log = new RouteLog();
        log.setMessage(message);
        log.setRoute(route);
        log.setStatus(status);
        log.setDetails(details);
        log.setDestinationReached(route != null ? route.getDestination() : "UNKNOWN");
        
        routeLogRepository.save(log);
    }

    /**
     * Processa todas as mensagens não processadas
     */
    @Transactional
    public void processUnprocessedMessages() {
        List<Message> unprocessedMessages = messageRepository.findByProcessedFalse();
        
        log.info("Processando {} mensagens não processadas", unprocessedMessages.size());
        
        for (Message message : unprocessedMessages) {
            try {
                routeMessage(message);
            } catch (Exception e) {
                log.error("Erro ao processar mensagem: {}", message.getId(), e);
            }
        }
    }

    /**
     * Obtém o histórico de roteamento de uma mensagem
     */
    public List<RouteLog> getMessageRoutingHistory(Long messageId) {
        return routeLogRepository.findByMessageId(messageId);
    }

    /**
     * Obtém estatísticas de roteamento
     */
    public RouteStatistics getRoutingStatistics() {
        long totalMessages = messageRepository.count();
        long processedMessages = messageRepository.findByProcessedFalse().isEmpty() ? 
                                  totalMessages : totalMessages - messageRepository.findByProcessedFalse().size();
        long totalRoutes = routeRepository.count();
        
        return new RouteStatistics(totalMessages, processedMessages, totalRoutes);
    }

    /**
     * DTO para estatísticas
     */
    public static class RouteStatistics {
        public long totalMessages;
        public long processedMessages;
        public long totalRoutes;
        
        public RouteStatistics(long totalMessages, long processedMessages, long totalRoutes) {
            this.totalMessages = totalMessages;
            this.processedMessages = processedMessages;
            this.totalRoutes = totalRoutes;
        }
    }
}
