package com.enterprise.integration.controller;

import com.enterprise.integration.dto.CreateMessageRequest;
import com.enterprise.integration.entity.Message;
import com.enterprise.integration.repository.MessageRepository;
import com.enterprise.integration.service.MessageRouterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
@Slf4j
public class MessageController {

    private final MessageRepository messageRepository;
    private final MessageRouterService routerService;

    /**
     * Criar uma nova mensagem
     */
    @PostMapping
    public ResponseEntity<?> createMessage(@RequestBody CreateMessageRequest request) {
        log.info("Criando nova mensagem: {}", request.getMessageType());
        
        Message message = new Message();
        message.setContent(request.getContent());
        message.setMessageType(request.getMessageType());
        message.setPriority(request.getPriority());
        message.setSourceSystem(request.getSourceSystem());
        message.setMetadata(request.getMetadata());
        message.setProcessed(false);
        
        Message savedMessage = messageRepository.save(message);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(savedMessage);
    }

    /**
     * Rotear uma mensagem específica
     */
    @PostMapping("/{id}/route")
    public ResponseEntity<?> routeMessage(@PathVariable Long id) {
        log.info("Roteando mensagem ID: {}", id);
        
        Optional<Message> messageOpt = messageRepository.findById(id);
        
        if (messageOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Mensagem não encontrada");
        }
        
        try {
            String result = routerService.routeMessage(messageOpt.get());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Erro ao rotear mensagem: " + e.getMessage());
        }
    }

    /**
     * Obter todas as mensagens
     */
    @GetMapping
    public ResponseEntity<List<Message>> getAllMessages() {
        log.info("Obtendo todas as mensagens");
        List<Message> messages = messageRepository.findAll();
        return ResponseEntity.ok(messages);
    }

    /**
     * Obter mensagem por ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getMessageById(@PathVariable Long id) {
        log.info("Obtendo mensagem ID: {}", id);
        
        Optional<Message> message = messageRepository.findById(id);
        
        if (message.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Mensagem não encontrada");
        }
        
        return ResponseEntity.ok(message.get());
    }

    /**
     * Obter mensagens não processadas
     */
    @GetMapping("/unprocessed")
    public ResponseEntity<List<Message>> getUnprocessedMessages() {
        log.info("Obtendo mensagens não processadas");
        List<Message> messages = messageRepository.findByProcessedFalse();
        return ResponseEntity.ok(messages);
    }

    /**
     * Obter mensagens por tipo
     */
    @GetMapping("/by-type/{type}")
    public ResponseEntity<List<Message>> getMessagesByType(@PathVariable String type) {
        log.info("Obtendo mensagens do tipo: {}", type);
        List<Message> messages = messageRepository.findByMessageType(type);
        return ResponseEntity.ok(messages);
    }

    /**
     * Processar todas as mensagens não processadas
     */
    @PostMapping("/process-all")
    public ResponseEntity<?> processAllMessages() {
        log.info("Processando todas as mensagens não processadas");
        
        try {
            routerService.processUnprocessedMessages();
            return ResponseEntity.ok("Processamento iniciado");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Erro ao processar mensagens: " + e.getMessage());
        }
    }

    /**
     * Obter histórico de roteamento de uma mensagem
     */
    @GetMapping("/{id}/routing-history")
    public ResponseEntity<?> getRoutingHistory(@PathVariable Long id) {
        log.info("Obtendo histórico de roteamento para mensagem ID: {}", id);
        
        Optional<Message> messageOpt = messageRepository.findById(id);
        
        if (messageOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Mensagem não encontrada");
        }
        
        var history = routerService.getMessageRoutingHistory(id);
        return ResponseEntity.ok(history);
    }
}
