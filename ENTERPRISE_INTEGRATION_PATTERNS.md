# Enterprise Integration Patterns (EIP)
## Guia Completo com Java e Spring Boot

---

## 📋 Índice
1. [Content-Based Router](#content-based-router)
2. [Message Router](#message-router)
3. [Dynamic Router](#dynamic-router)
4. [Recipient List](#recipient-list)
5. [Splitter](#splitter)
6. [Aggregator](#aggregator)
7. [Message Filter](#message-filter)
8. [Dead Letter Channel](#dead-letter-channel)
9. [Idempotent Consumer](#idempotent-consumer)
10. [Channel Adapter](#channel-adapter)
11. [Message Translator](#message-translator)
12. [Exemplo Integrado: Processamento de Tickets](#exemplo-integrado)

---

## Content-Based Router

### O que é?
Roteia mensagens para diferentes destinos baseado no **conteúdo** da mensagem, não no endereço. Avalia atributos específicos e determina o caminho.

### Como funciona?
```
Mensagem de entrada
    ↓
Extrai conteúdo (headers, payload)
    ↓
Avalia condições (if/else, switch)
    ↓
Roteia para canal apropriado
```

### Exemplo em Grande Empresa
**Telefônica (Vivo)** - Processamento de Créditos:
- **Critério**: Tipo de operação (`PAGAMENTO`, `ESTORNO`, `BLOQUEIO`)
- **Rotas**: 
  - Pagamentos → `payment-service`
  - Estornos → `refund-service`
  - Bloqueios → `block-service`

### Implementação Java/Spring Boot

```java
@Component
public class CreditOperationRouter {
    
    @Autowired
    private PaymentService paymentService;
    
    @Autowired
    private RefundService refundService;
    
    @Autowired
    private BlockService blockService;
    
    public void routeOperation(CreditOperation operation) {
        switch(operation.getType()) {
            case PAYMENT:
                paymentService.process(operation);
                break;
            case REFUND:
                refundService.process(operation);
                break;
            case BLOCK:
                blockService.process(operation);
                break;
            default:
                throw new UnknownOperationException(operation.getType());
        }
    }
}
```

### Com Spring Integration (Mais Robusto)

```java
@Configuration
@EnableIntegration
public class CreditOperationConfig {
    
    @Bean
    public IntegrationFlow creditOperationFlow() {
        return IntegrationFlows
            .from("creditChannel")
            .route(message -> {
                CreditOperation op = message.getPayload();
                return op.getType().toString().toLowerCase();
            })
            .subFlowMapping("payment", sf -> sf.handle(paymentHandler()))
            .subFlowMapping("refund", sf -> sf.handle(refundHandler()))
            .subFlowMapping("block", sf -> sf.handle(blockHandler()))
            .get();
    }
    
    @Bean
    public MessageHandler paymentHandler() {
        return message -> {
            CreditOperation op = (CreditOperation) message.getPayload();
            // Processa pagamento
        };
    }
}
```

---

## Message Router

### O que é?
O padrão **base** de roteamento. Define como mensagens são direcionadas para diferentes canais baseado em lógica de negócio simples ou complexa.

### Diferença com Content-Based Router
- **Message Router**: Decisão genérica, pode considerar múltiplos fatores
- **Content-Based Router**: Especificamente baseado em conteúdo

### Exemplo em Grande Empresa
**Amazon AWS** - Sistema de Notificações:
- Roteia eventos SNS para SQS, Lambda ou HTTP endpoints baseado em tipo de evento

### Implementação

```java
@Service
public class EventMessageRouter {
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private AuditService auditService;
    
    @Autowired
    private AnalyticsService analyticsService;
    
    public void route(Event event) {
        // Todas as mensagens vão para auditoria
        auditService.log(event);
        
        // Lógica de roteamento múltiplo
        if (event.getPriority() == Priority.CRITICAL) {
            notificationService.sendUrgent(event);
        }
        
        if (event.requiresAnalysis()) {
            analyticsService.enqueue(event);
        }
    }
}
```

### Com Spring Cloud Stream

```java
@SpringBootApplication
public class EventRouterApplication {
    
    @Bean
    public Consumer<Event> route(
            NotificationService notificationService,
            AuditService auditService) {
        return event -> {
            auditService.log(event);
            if (event.getPriority() == Priority.CRITICAL) {
                notificationService.sendUrgent(event);
            }
        };
    }
}
```

---

## Dynamic Router

### O que é?
Determina as **rotas dinamicamente em tempo de execução**, não hardcoded. Muito útil para sistemas que precisam ser reconfigurados sem redeploy.

### Como funciona?
```
Mensagem
    ↓
Consulta regra de roteamento (BD, Cache, Config Server)
    ↓
Determina destino dinamicamente
    ↓
Roteia
```

### Exemplo em Grande Empresa
**Nubank** - Roteamento de Transações:
- Baseado em regras de risco que mudam em tempo real
- Se escore de risco > 80 → análise manual
- Se escore < 80 → aprovação automática
- Regras são atualizadas em BD sem redeploy

### Implementação

```java
@Service
public class DynamicTransactionRouter {
    
    @Autowired
    private RoutingRuleRepository ruleRepository;
    
    @Autowired
    private RedisCacheManager cache;
    
    public void routeTransaction(Transaction tx) {
        // Busca regra dinâmica (com cache)
        RoutingRule rule = getRuleFromCache(tx.getType());
        
        if (rule.shouldApproveAuto(tx)) {
            approveTransaction(tx);
        } else {
            sendToManualReview(tx);
        }
    }
    
    private RoutingRule getRuleFromCache(String transactionType) {
        String cacheKey = "routing_rule:" + transactionType;
        
        return cache.getIfPresent(cacheKey)
            .orElseGet(() -> {
                RoutingRule rule = ruleRepository.findByType(transactionType);
                cache.put(cacheKey, rule, Duration.ofMinutes(30));
                return rule;
            });
    }
}
```

### Com Spring Cloud Config Server

```yaml
# application.yml
spring:
  cloud:
    config:
      server:
        git:
          uri: https://github.com/company/config-repo

# routing-rules.yml (no config server)
routing:
  rules:
    payment:
      riskThreshold: 80
      requiresApproval: true
      destination: "manual-review"
    refund:
      riskThreshold: 50
      requiresApproval: false
      destination: "auto-process"
```

```java
@Service
@RefreshScope  // Recarrega quando config mudar
public class ConfigDrivenRouter {
    
    @Value("${routing.rules.payment.riskThreshold}")
    private Integer paymentRiskThreshold;
    
    public void route(Transaction tx) {
        if (tx.getRiskScore() > paymentRiskThreshold) {
            sendToManualReview(tx);
        } else {
            processAutomatically(tx);
        }
    }
}
```

---

## Recipient List

### O que é?
Envia a **mesma mensagem para múltiplos destinatários**, determinados dinamicamente ou estaticamente.

### Casos de uso:
- Notificar múltiplos sistemas de um evento
- Fan-out de processamento paralelo
- Replicação de dados

### Exemplo em Grande Empresa
**Uber** - Evento de Corrida Iniciada:
- **Destinatários**: 
  - Sistema de GPS
  - Sistema de Faturamento
  - Sistema de Analytics
  - App do passageiro
  - App do motorista

```
Corrida Iniciada
    ↓
Envia para:
  ├→ GPS Service
  ├→ Billing Service
  ├→ Analytics Service
  ├→ Passenger App (WebSocket)
  └→ Driver App (Push Notification)
```

### Implementação

```java
@Service
public class RideStartedPublisher {
    
    @Autowired
    private GpsService gpsService;
    
    @Autowired
    private BillingService billingService;
    
    @Autowired
    private AnalyticsService analyticsService;
    
    @Autowired
    private WebSocketService webSocketService;
    
    @Autowired
    private PushNotificationService pushService;
    
    public void publishRideStarted(Ride ride) {
        // Envia para todos os destinatários
        gpsService.trackRide(ride);
        billingService.startBilling(ride);
        analyticsService.recordRideStart(ride);
        webSocketService.notifyPassenger(ride);
        pushService.notifyDriver(ride);
    }
}
```

### Com Spring Integration (Paralelo)

```java
@Configuration
@EnableIntegration
public class RideEventConfig {
    
    @Bean
    public IntegrationFlow rideStartedFlow() {
        return IntegrationFlows
            .from("rideStartedChannel")
            .publishSubscribeChannel(ps -> ps
                .subscribe(sf -> sf.handle(gpsHandler()))
                .subscribe(sf -> sf.handle(billingHandler()))
                .subscribe(sf -> sf.handle(analyticsHandler()))
            )
            .get();
    }
}
```

### Com RabbitMQ (Fanout Exchange)

```java
@Configuration
public class RabbitMQRideConfig {
    
    // Exchange fanout envia para todas as filas conectadas
    @Bean
    public FanoutExchange rideStartedExchange() {
        return new FanoutExchange("ride-started-exchange", true, false);
    }
    
    @Bean
    public Queue gpsQueue() {
        return new Queue("gps.ride-started", true);
    }
    
    @Bean
    public Queue billingQueue() {
        return new Queue("billing.ride-started", true);
    }
    
    @Bean
    public Binding bindingGps(Queue gpsQueue, FanoutExchange exchange) {
        return BindingBuilder.bind(gpsQueue).to(exchange);
    }
    
    @Bean
    public Binding bindingBilling(Queue billingQueue, FanoutExchange exchange) {
        return BindingBuilder.bind(billingQueue).to(exchange);
    }
}

@Service
public class RideStartedListener {
    
    @RabbitListener(queues = "gps.ride-started")
    public void handleGpsUpdate(Ride ride) {
        // GPS processing
    }
    
    @RabbitListener(queues = "billing.ride-started")
    public void handleBilling(Ride ride) {
        // Billing processing
    }
}
```

---

## Splitter

### O que é?
Divide uma **mensagem em múltiplas mensagens menores** para processamento paralelo ou sequencial.

### Quando usar:
- Processar em lote (batch)
- Paralelizar processamento
- Decomposição de payload grande

### Exemplo em Grande Empresa
**Spotify** - Processamento de Playlist:
- Recebe playlist com 1000 músicas
- Divide em chunks de 100
- Processa em paralelo (validação, indexação)

### Implementação

```java
@Service
public class PlaylistProcessor {
    
    @Autowired
    private MusicIndexService indexService;
    
    public void processPlaylist(Playlist playlist) {
        List<Music> musics = playlist.getMusics();
        
        // Divide em chunks de 100
        List<List<Music>> chunks = Lists.partition(musics, 100);
        
        // Processa em paralelo
        chunks.parallelStream()
            .forEach(chunk -> indexService.index(chunk));
    }
}
```

### Com Spring Integration

```java
@Configuration
@EnableIntegration
public class PlaylistSplitterConfig {
    
    @Bean
    public IntegrationFlow playlistFlow() {
        return IntegrationFlows
            .from("playlistChannel")
            // Splitter: divide em mensagens individuais
            .split(pl -> ((Playlist) pl).getMusics())
            // Processa cada música
            .handle(musicHandler())
            // Agregador: reagrupa resultados
            .aggregate(agg -> agg.correlationStrategy(new Header("playlist_id")))
            .get();
    }
}
```

### Com Apache Spark (Big Data)

```java
@Service
public class LargePlaylistProcessor {
    
    @Autowired
    private SparkSession sparkSession;
    
    public void processLargePlaylist(Playlist playlist) {
        Dataset<Music> musics = sparkSession
            .createDataset(playlist.getMusics(), Encoders.bean(Music.class));
        
        // Spark automaticamente paraleliza
        musics
            .repartition(10)  // 10 partições
            .foreachPartition(iterator -> {
                while (iterator.hasNext()) {
                    Music music = iterator.next();
                    indexService.index(music);
                }
            });
    }
}
```

---

## Aggregator

### O que é?
Combina **múltiplas mensagens em uma única** baseado em critério de correlação.

### Oposto do Splitter
- **Splitter**: 1 → N
- **Aggregator**: N → 1

### Exemplo em Grande Empresa
**Netflix** - Recomendações:
- Busca dados de 10 serviços paralelos
- Agrega resultados
- Calcula score final

```
Usuário solicita recomendações
    ↓
Splitter dispara 10 requests paralelos:
├→ Histórico de visualização
├→ Ratings do usuário
├→ Tendências globais
├→ Redes sociais
...etc
    ↓
Agregador aguarda todos
    ↓
Combina e calcula score
    ↓
Retorna top 10
```

### Implementação

```java
@Service
public class RecommendationAggregator {
    
    @Autowired
    private ViewHistoryService viewHistory;
    
    @Autowired
    private RatingService ratings;
    
    @Autowired
    private TrendService trends;
    
    public List<Content> getRecommendations(User user) {
        // Dispara requests paralelos
        CompletableFuture<List<Content>> historyFuture = 
            CompletableFuture.supplyAsync(() -> viewHistory.getFromHistory(user));
        
        CompletableFuture<List<Content>> ratingsFuture = 
            CompletableFuture.supplyAsync(() -> ratings.getSimilarRated(user));
        
        CompletableFuture<List<Content>> trendsFuture = 
            CompletableFuture.supplyAsync(() -> trends.getTrending(user.getRegion()));
        
        // Aguarda todos
        CompletableFuture.allOf(historyFuture, ratingsFuture, trendsFuture).join();
        
        // Agrega resultados
        return aggregateAndRank(
            historyFuture.join(),
            ratingsFuture.join(),
            trendsFuture.join(),
            user
        );
    }
    
    private List<Content> aggregateAndRank(
            List<Content> fromHistory,
            List<Content> fromRatings,
            List<Content> fromTrends,
            User user) {
        
        Map<String, Integer> scoreMap = new HashMap<>();
        
        fromHistory.forEach(c -> scoreMap.merge(c.getId(), 3, Integer::sum));
        fromRatings.forEach(c -> scoreMap.merge(c.getId(), 2, Integer::sum));
        fromTrends.forEach(c -> scoreMap.merge(c.getId(), 1, Integer::sum));
        
        return scoreMap.entrySet().stream()
            .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
            .limit(10)
            .map(e -> getContentById(e.getKey()))
            .collect(Collectors.toList());
    }
}
```

### Com Spring Integration

```java
@Configuration
@EnableIntegration
public class RecommendationAggregatorConfig {
    
    @Bean
    public IntegrationFlow recommendationFlow() {
        return IntegrationFlows
            .from("recommendationChannel")
            // Dispara 3 sub-flows paralelos
            .publishSubscribeChannel(psc -> psc
                .subscribe(sf -> sf.handle(getHistoryHandler()))
                .subscribe(sf -> sf.handle(getRatingsHandler()))
                .subscribe(sf -> sf.handle(getTrendsHandler()))
            )
            // Agregador combina resultados
            .aggregate(a -> a
                .correlationStrategy(m -> m.getHeaders().get("userId"))
                .releaseStrategy(group -> group.size() == 3)
                .messageGroupStore(messageGroupStore())
            )
            // Processa resultados agregados
            .handle(rankAndReturnHandler())
            .get();
    }
}
```

---

## Message Filter

### O que é?
Filtra mensagens com base em **condições específicas**, bloqueando as que não atendem aos critérios.

### Diferença com Router:
- **Router**: Roteia para destinos diferentes
- **Filter**: Descarta (bloqueia) mensagens que não passam

### Exemplo em Grande Empresa
**Stripe** - Processamento de Pagamentos:
- Filtra transações suspeitas antes de processar
- Bloqueia valores acima de limite
- Descarta duplicatas

```
Transação
    ↓
Passa no filtro de fraude? SIM → Processa
                          NÃO → Bloqueia
    ↓
Passa no filtro de limite? SIM → Processa
                          NÃO → Bloqueia
    ↓
É duplicata? SIM → Bloqueia
             NÃO → Processa
```

### Implementação

```java
@Service
public class TransactionFilter {
    
    @Autowired
    private FraudDetectionService fraudService;
    
    @Autowired
    private BlacklistService blacklist;
    
    public boolean isValidTransaction(Transaction tx) {
        // Filtro 1: Verificar fraude
        if (fraudService.isSuspicious(tx)) {
            log.warn("Transação suspeita bloqueada: {}", tx.getId());
            return false;
        }
        
        // Filtro 2: Verificar lista negra
        if (blacklist.contains(tx.getCardNumber())) {
            log.warn("Cartão na lista negra: {}", tx.getCardNumber());
            return false;
        }
        
        // Filtro 3: Verificar limite
        if (tx.getAmount() > 10000) {
            log.warn("Valor acima do limite: {}", tx.getAmount());
            return false;
        }
        
        return true;
    }
}
```

### Com Spring Integration

```java
@Configuration
@EnableIntegration
public class TransactionFilterConfig {
    
    @Bean
    public IntegrationFlow transactionFlow() {
        return IntegrationFlows
            .from("transactionChannel")
            // Filter: passa apenas transações válidas
            .filter(message -> {
                Transaction tx = (Transaction) message.getPayload();
                return isValidTransaction(tx);
            },
            consumer -> consumer.discardChannel("blockedTransactions"))
            // Se passou no filtro, processa
            .handle(processPaymentHandler())
            .get();
    }
    
    @Bean
    public IntegrationFlow blockedTransactionFlow() {
        return IntegrationFlows
            .from("blockedTransactions")
            .handle(logBlockedHandler())
            .get();
    }
}
```

### Com Predicates (Functional)

```java
@Service
public class TransactionFilterService {
    
    private final Predicate<Transaction> isNotFraudulent = 
        tx -> !fraudService.isSuspicious(tx);
    
    private final Predicate<Transaction> isNotBlacklisted = 
        tx -> !blacklist.contains(tx.getCardNumber());
    
    private final Predicate<Transaction> isWithinLimit = 
        tx -> tx.getAmount() <= 10000;
    
    private final Predicate<Transaction> isValid = 
        isNotFraudulent.and(isNotBlacklisted).and(isWithinLimit);
    
    public void process(List<Transaction> transactions) {
        transactions.stream()
            .filter(isValid)
            .forEach(this::processPayment);
    }
}
```

---

## Dead Letter Channel

### O que é?
Um canal separado para **mensagens que falharam no processamento**. Evita perda de dados.

### Importância:
- Não perde mensagens
- Permite retry
- Auditoria de erros
- Observabilidade

### Exemplo em Grande Empresa
**PayPal** - Processamento de Transferências:
- Se falha na primeira tentativa → envia para fila de retry
- Após 3 retentativas → envia para DLQ (Dead Letter Queue)
- Equipe de ops investiga depois

```
Transação
    ↓
Processa
    ├→ SUCESSO: Confirma
    └→ FALHA: Retry até 3x
                ├→ SUCESSO: Confirma
                └→ FALHA: → Dead Letter Queue
                          → Alerta equipe
                          → Possível reprocessamento manual
```

### Implementação

```java
@Service
public class PaymentProcessor {
    
    @Autowired
    private PaymentRepository paymentRepo;
    
    @Autowired
    private DeadLetterService deadLetterService;
    
    @Autowired
    private RetryTemplate retryTemplate;
    
    public void processPayment(Payment payment) {
        try {
            retryTemplate.execute(context -> {
                // 3 retentativas com backoff exponencial
                processPaymentWithExternalGateway(payment);
                return null;
            });
            
            paymentRepo.markAsSuccess(payment.getId());
            
        } catch (Exception e) {
            // Após falhas, envia para DLQ
            deadLetterService.sendToDeadLetter(payment, e);
            paymentRepo.markAsFailedFinal(payment.getId());
        }
    }
}
```

### Com Spring Integration e RabbitMQ

```java
@Configuration
public class DeadLetterQueueConfig {
    
    // Fila principal
    @Bean
    public Queue paymentQueue() {
        return QueueBuilder.durable("payment-queue")
            .deadLetterExchange("payment-dlx")
            .deadLetterRoutingKey("payment.dlq")
            .ttl(60000) // 1 minuto antes de expirar
            .build();
    }
    
    // Dead Letter Exchange
    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange("payment-dlx", true, false);
    }
    
    // Dead Letter Queue
    @Bean
    public Queue deadLetterQueue() {
        return new Queue("payment.dlq", true);
    }
    
    @Bean
    public Binding dlBinding(Queue deadLetterQueue, DirectExchange dlExchange) {
        return BindingBuilder.bind(deadLetterQueue)
            .to(dlExchange)
            .with("payment.dlq");
    }
}

@Service
public class DeadLetterQueueListener {
    
    @RabbitListener(queues = "payment.dlq")
    public void handleDeadLetter(Message message, Channel channel) throws IOException {
        Payment payment = deserialize(message);
        
        // Log com contexto completo
        log.error("Mensagem na DLQ - Payment: {}", payment.getId());
        
        // Notifica operações
        notificationService.alertOps("Payment processing failed: " + payment.getId());
        
        // Persiste para análise
        deadLetterRepository.save(new DeadLetterRecord(payment, message));
        
        // Confirma para remover da fila
        channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
    }
}
```

### Com Circuit Breaker + DLQ

```java
@Service
public class ResilientPaymentProcessor {
    
    @CircuitBreaker(name = "paymentGateway", 
                    fallbackMethod = "fallbackToDeadLetter")
    public void processPayment(Payment payment) {
        externalGateway.charge(payment);
    }
    
    private void fallbackToDeadLetter(Payment payment, Exception e) {
        log.error("Circuit breaker aberto, enviando para DLQ", e);
        deadLetterService.sendToDeadLetter(payment, e);
    }
}
```

---

## Idempotent Consumer

### O que é?
Garante que processar a **mesma mensagem múltiplas vezes** produz o mesmo resultado que processar uma única vez.

### Por que é crítico:
- Duplicações de rede
- Retentativas automáticas
- Reprocessamento de falhas

### Exemplo em Grande Empresa
**Mercado Livre** - Confirmação de Venda:
- Se confirmação chegar 2x (por bug/retry) → não duplica venda
- Usa ID único para detectar duplicatas

```
Venda confirmada (ID: 12345)
    ├→ Primeira vez: ✓ Processa
    └→ Vem novamente (mesma ID): Detecta duplicata, ignora
```

### Implementação

```java
@Service
public class OrderConfirmationService {
    
    @Autowired
    private OrderRepository orderRepo;
    
    @Autowired
    private IdempotencyRepository idempotencyRepo;
    
    @Transactional
    public void confirmOrder(OrderConfirmation confirmation) {
        String idempotencyKey = confirmation.getOrderId() + ":" + 
                               confirmation.getTimestamp();
        
        // Verifica se já foi processado
        if (idempotencyRepo.exists(idempotencyKey)) {
            log.info("Confirmação duplicada, ignorando: {}", idempotencyKey);
            return;
        }
        
        // Processa pela primeira vez
        Order order = orderRepo.findById(confirmation.getOrderId())
            .orElseThrow();
        
        order.setStatus(OrderStatus.CONFIRMED);
        order.setConfirmedAt(LocalDateTime.now());
        orderRepo.save(order);
        
        // Registra como processado
        idempotencyRepo.save(new IdempotencyRecord(idempotencyKey));
    }
}
```

### Com Redis (Mais eficiente)

```java
@Service
public class IdempotentOrderProcessor {
    
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    
    @Autowired
    private OrderRepository orderRepo;
    
    public void confirmOrder(OrderConfirmation confirmation) {
        String idempotencyKey = "order:confirm:" + confirmation.getOrderId();
        
        // Tenta set com NX (só se não existir) e EX (expira em 1h)
        Boolean isNewKey = redisTemplate.opsForValue()
            .setIfAbsent(idempotencyKey, "processed", Duration.ofHours(1));
        
        if (!isNewKey) {
            log.info("Ordem já confirmada anteriormente");
            return;
        }
        
        // Processa pela primeira vez
        Order order = orderRepo.findById(confirmation.getOrderId())
            .orElseThrow();
        
        order.confirm();
        orderRepo.save(order);
    }
}
```

### Com Spring Integration Deduplicator

```java
@Configuration
@EnableIntegration
public class IdempotentConsumerConfig {
    
    @Bean
    public IntegrationFlow orderConfirmationFlow() {
        return IntegrationFlows
            .from("orderConfirmationChannel")
            // Message Deduplicator: remove duplicatas
            .transform(Message.class, m -> {
                m.getHeaders().put("dedup-key", 
                    ((OrderConfirmation) m.getPayload()).getOrderId());
                return m;
            })
            .bridge(e -> e
                .poller(Pollers.fixedDelay(1000))
            )
            // Deduplica baseado em header
            .claim(messageStore())
            // Processa apenas se não é duplicata
            .handle(processOrderHandler())
            .get();
    }
    
    @Bean
    public MessageGroupStore messageStore() {
        return new SimpleMessageStore();
    }
}
```

---

## Channel Adapter

### O que é?
Conecta o sistema de **integração com aplicações externas** (sistemas legados, APIs, protocolos diferentes).

### Tipos:
- **Inbound**: Recebe dados de fora (listening)
- **Outbound**: Envia dados para fora

### Exemplo em Grande Empresa
**Banco do Brasil** - Integração com Sistema Legado COBOL:
- Adapter converte REST API → Mensagem legacy
- Adapter converte resposta legacy → JSON

```
Novo Microserviço (REST/JSON)
    ↓
Channel Adapter Outbound
    ├→ Converte JSON para formato legacy
    └→ Envia via socket TCP
    ↓
Sistema COBOL antigo
    ├→ Processa
    └→ Retorna resposta legacy
    ↓
Channel Adapter Inbound
    ├→ Recebe resposta legacy
    └→ Converte para JSON
    ↓
Novo Microserviço recebe JSON
```

### Implementação Outbound

```java
@Component
public class LegacySystemAdapter {
    
    @Autowired
    private RestTemplate restTemplate;
    
    // Adapter que converte DTO moderno para legacy
    public LegacyResponse callLegacySystem(ModernRequest request) {
        // Converte
        LegacyRequest legacyReq = convertToLegacy(request);
        
        // Chama sistema legado via HTTP
        ResponseEntity<String> response = restTemplate.postForEntity(
            "http://legacy-system:8080/api/process",
            legacyReq,
            String.class
        );
        
        // Converte resposta
        return parseFromLegacy(response.getBody());
    }
    
    private LegacyRequest convertToLegacy(ModernRequest req) {
        LegacyRequest legacy = new LegacyRequest();
        legacy.setCode(req.getId());
        legacy.setAmount(req.getAmount().toString());
        legacy.setDate(req.getDate().format(DateTimeFormatter.ofPattern("ddMMyyyy")));
        return legacy;
    }
    
    private LegacyResponse parseFromLegacy(String response) {
        // Parse formato legado (pode ser fixed-width, XML, etc)
        return new LegacyResponse(
            response.substring(0, 10),  // ID
            response.substring(10, 20)  // Status
        );
    }
}
```

### Com Spring Integration (Mais Robusto)

```java
@Configuration
@EnableIntegration
public class LegacySystemAdapterConfig {
    
    // Inbound: recebe de sistema legado
    @Bean
    public IntegrationFlow inboundAdapterFlow() {
        return IntegrationFlows
            .from(Tcp.inboundAdapter(Tcp.nioServer("localhost", 9999)
                .deserializer(new ByteArrayRawSerializer()))
            )
            // Converte legacy para moderno
            .transform(payload -> convertFromLegacy((byte[]) payload))
            .channel("legacyResponseChannel")
            .get();
    }
    
    // Outbound: envia para sistema legado
    @Bean
    public IntegrationFlow outboundAdapterFlow() {
        return IntegrationFlows
            .from("modernRequestChannel")
            // Converte moderno para legacy
            .transform(payload -> convertToLegacy((ModernRequest) payload))
            .handle(Tcp.outboundAdapter(Tcp.nioClient("legacy-system", 9999)
                .serializer(new ByteArrayCrLfSerializer()))
            )
            .get();
    }
    
    private byte[] convertToLegacy(ModernRequest req) {
        // Converte para formato legacy (ex: fixed-width)
        return String.format("%010d%010d%08d",
            req.getId(),
            req.getAmount().intValue(),
            req.getDate().toEpochDay()
        ).getBytes();
    }
    
    private ModernRequest convertFromLegacy(byte[] data) {
        String str = new String(data);
        return ModernRequest.builder()
            .id(Long.parseLong(str.substring(0, 10)))
            .amount(new BigDecimal(str.substring(10, 20)))
            .date(LocalDate.ofEpochDay(Long.parseLong(str.substring(20, 28))))
            .build();
    }
}
```

### File Adapter (Inbound)

```java
@Configuration
@EnableIntegration
public class FileAdapterConfig {
    
    @Bean
    public IntegrationFlow fileProcessingFlow() {
        return IntegrationFlows
            // Lê arquivos de diretório
            .from(Files.inboundAdapter(new File("orders/inbox"))
                .filter(new AcceptOnceFileListFilter<>())
                .preventDuplicates(true)
                .autoCreateDirectory(true)
            )
            // Processa cada arquivo
            .handle(fileHandler())
            // Move para archive
            .handle((payload, headers) -> {
                File file = (File) payload;
                File archived = new File("orders/archive/" + file.getName());
                file.renameTo(archived);
                return null;
            })
            .get();
    }
    
    private MessageHandler fileHandler() {
        return message -> {
            File file = (File) message.getPayload();
            log.info("Processando arquivo: {}", file.getName());
            // Processa conteúdo
        };
    }
}
```

---

## Message Translator

### O que é?
Transforma formato de **uma mensagem para outro** (ex: XML → JSON, CSV → DTO).

### Diferença com Channel Adapter:
- **Adapter**: Conecta com sistema externo
- **Translator**: Muda formato

### Exemplo em Grande Empresa
**SAP** - Integração com múltiplos clientes:
- Recebe pedidos em XML/JSON/CSV
- Traduz tudo para formato SAP interno
- Processa no ERP

```
Pedido em XML (cliente A)
    ↓
Message Translator
    └→ Converte para formato SAP
    ↓
Pedido em JSON (cliente B)
    ↓
Message Translator
    └→ Converte para formato SAP
    ↓
ERP SAP recebe formato padrão
```

### Implementação

```java
@Service
public class OrderMessageTranslator {
    
    @Autowired
    private ObjectMapper objectMapper;
    
    // Traduz XML para DTO
    public Order translateFromXml(String xmlContent) throws Exception {
        XmlMapper xmlMapper = new XmlMapper();
        return xmlMapper.readValue(xmlContent, Order.class);
    }
    
    // Traduz JSON para DTO
    public Order translateFromJson(String jsonContent) throws Exception {
        return objectMapper.readValue(jsonContent, Order.class);
    }
    
    // Traduz CSV para DTO
    public Order translateFromCsv(String csvLine) {
        String[] parts = csvLine.split(",");
        return Order.builder()
            .id(Long.parseLong(parts[0]))
            .customerId(Long.parseLong(parts[1]))
            .amount(new BigDecimal(parts[2]))
            .date(LocalDate.parse(parts[3]))
            .build();
    }
    
    // Traduz DTO para formato SAP
    public String translateToSap(Order order) {
        return String.format(
            "HD|%d|%s|%d|%.2f\nLD|1|%s|%d|%.2f",
            order.getId(),
            order.getDate().format(DateTimeFormatter.ofPattern("ddMMyyyy")),
            order.getCustomerId(),
            order.getAmount(),
            order.getLineItems().get(0).getProductCode(),
            order.getLineItems().get(0).getQuantity(),
            order.getLineItems().get(0).getPrice()
        );
    }
}
```

### Com Spring Integration

```java
@Configuration
@EnableIntegration
public class OrderTranslatorConfig {
    
    @Bean
    public IntegrationFlow xmlOrderFlow() {
        return IntegrationFlows
            .from("xmlOrderChannel")
            // Translator: XML → DTO
            .transform(String.class, xmlTranslator::translateFromXml)
            .channel("normalizedOrderChannel")
            .get();
    }
    
    @Bean
    public IntegrationFlow jsonOrderFlow() {
        return IntegrationFlows
            .from("jsonOrderChannel")
            // Translator: JSON → DTO
            .transform(String.class, jsonTranslator::translateFromJson)
            .channel("normalizedOrderChannel")
            .get();
    }
    
    @Bean
    public IntegrationFlow csvOrderFlow() {
        return IntegrationFlows
            .from("csvOrderChannel")
            // Translator: CSV → DTO
            .transform(String.class, csvTranslator::translateFromCsv)
            .channel("normalizedOrderChannel")
            .get();
    }
    
    @Bean
    public IntegrationFlow sapProcessingFlow() {
        return IntegrationFlows
            .from("normalizedOrderChannel")
            // Todos os formatos normalizados convertem para SAP
            .transform(Order.class, sapTranslator::translateToSap)
            // Envia para ERP SAP
            .handle(sapGateway())
            .get();
    }
}
```

### Com Apache Camel (Alternativa)

```java
@Configuration
public class OrderTranslationRoute extends RouteBuilder {
    
    @Override
    public void configure() throws Exception {
        // Route XML
        from("file:orders/xml?noop=true")
            .routeId("xml-order-route")
            .transform().xpath("//order")
            .unmarshal().jaxb()
            .to("direct:processOrder");
        
        // Route JSON
        from("file:orders/json?noop=true")
            .routeId("json-order-route")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .to("direct:processOrder");
        
        // Processamento comum
        from("direct:processOrder")
            .to("bean:orderValidator")
            .to("bean:sapTranslator")
            .to("sap://system");
    }
}
```

---

## 🎯 Exemplo Integrado: Processamento de Tickets (Vivo)

Simulando o sistema real da Vivo/Compasso UOL com múltiplos padrões.

### Cenário
- Ticket de crédito chega em diferentes formatos (API REST, arquivo, RabbitMQ)
- Valida e filtra
- Roteia para fila correta baseado no tipo
- Processa em paralelo
- Trata falhas com DLQ

### Fluxo Completo

```
┌─────────────────────────────────────────────────────────┐
│ Ticket de Crédito (Vivo)                                │
└────────┬────────────────────────────────────────────────┘
         │
         ├─→ Via API REST
         ├─→ Via Arquivo (arquivo.csv)
         └─→ Via RabbitMQ
         
         ↓
┌─────────────────────────────────────────────────────────┐
│ Channel Adapters (Normalizam entrada)                   │
└────────┬────────────────────────────────────────────────┘
         │
         ↓
┌─────────────────────────────────────────────────────────┐
│ Message Translator (Converte para DTO)                  │
└────────┬────────────────────────────────────────────────┘
         │
         ↓
┌─────────────────────────────────────────────────────────┐
│ Message Filter (Valida regras)                          │
└────────┬────────┬────────┬────────────────────────────────┘
         │ VÁLIDO │ INVÁLIDO
         │        └─→ Bloqueado
         │
         ↓
┌─────────────────────────────────────────────────────────┐
│ Content-Based Router (Roteia por tipo)                  │
└─┬──────────────┬──────────────┬──────────────────────────┘
  │              │              │
  ▼              ▼              ▼
 CRÉDITO      DÉBITO       ESTORNO
  │              │              │
  └──────────────┼──────────────┘
                 │
                 ↓
        ┌───────────────────┐
        │ Recipient List    │ (Notifica múltiplos sistemas)
        │ ├→ Payment Svc    │
        │ ├→ Audit Svc      │
        │ ├→ Analytics Svc  │
        │ └→ WebSocket      │
        └───────────────────┘
                 │
                 ↓
        ┌───────────────────┐
        │ Aggregator        │ (Aguarda confirmações)
        │ Aguarda 3 resps   │
        └───────────────────┘
                 │
        ┌────────┴────────┐
        │ SUCESSO │ FALHA │
        ▼                 ▼
     Confirma        Dead Letter Queue
     Ticket          │
                     ↓
                  Retry 3x
                  │
        ┌─────────┴─────────┐
        │ SUCESSO │ FALHA   │
        ▼                   ▼
     Confirma        Final DLQ
     Ticket          Alerta Ops
```

### Implementação Completa

```java
// ============================================
// 1. DTOs
// ============================================

@Data
@Builder
public class CreditTicket {
    private String id;
    private String type; // CREDIT, DEBIT, REFUND
    private BigDecimal amount;
    private String customerId;
    private LocalDateTime createdAt;
    private String source; // API, FILE, RABBITMQ
}

@Data
public class TicketValidation {
    private boolean valid;
    private String reason;
}

// ============================================
// 2. Channel Adapters (Normalização)
// ============================================

@RestController
@RequestMapping("/api/tickets")
public class ApiChannelAdapter {
    
    @Autowired
    private MessageChannel creditTicketChannel;
    
    @PostMapping
    public ResponseEntity<String> receiveViaAPI(@RequestBody CreditTicket ticket) {
        ticket.setSource("API");
        ticket.setCreatedAt(LocalDateTime.now());
        
        creditTicketChannel.send(MessageBuilder.withPayload(ticket)
            .setHeader("source", "API")
            .build());
        
        return ResponseEntity.accepted().body("Ticket recebido");
    }
}

@Configuration
public class FileChannelAdapterConfig {
    
    @Bean
    public IntegrationFlow fileChannelAdapter() {
        return IntegrationFlows
            .from(Files.inboundAdapter(new File("tickets/inbox")))
            .transform(f -> parseCsvFile((File) f))
            .channel("creditTicketChannel")
            .get();
    }
    
    private CreditTicket parseCsvFile(File file) {
        // Implementar parsing CSV
        return CreditTicket.builder()
            .source("FILE")
            .createdAt(LocalDateTime.now())
            .build();
    }
}

// ============================================
// 3. Message Translator
// ============================================

@Component
public class TicketMessageTranslator {
    
    public CreditTicket translateFromRabbit(String rabbitMessage) {
        // Traduz JSON RabbitMQ para DTO
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(rabbitMessage, CreditTicket.class);
    }
}

// ============================================
// 4. Message Filter
// ============================================

@Service
public class TicketValidator {
    
    public TicketValidation validate(CreditTicket ticket) {
        // Filtro 1: Validação básica
        if (ticket.getAmount() == null || ticket.getAmount().signum() <= 0) {
            return new TicketValidation(false, "Valor inválido");
        }
        
        // Filtro 2: Limite máximo
        if (ticket.getAmount().compareTo(new BigDecimal("50000")) > 0) {
            return new TicketValidation(false, "Valor acima do limite");
        }
        
        // Filtro 3: Tipo válido
        if (!Arrays.asList("CREDIT", "DEBIT", "REFUND")
                .contains(ticket.getType())) {
            return new TicketValidation(false, "Tipo de ticket inválido");
        }
        
        return new TicketValidation(true, "");
    }
}

// ============================================
// 5. Content-Based Router
// ============================================

@Service
public class TicketRouter {
    
    @Autowired
    private MessageChannel creditChannel;
    
    @Autowired
    private MessageChannel debitChannel;
    
    @Autowired
    private MessageChannel refundChannel;
    
    public void route(CreditTicket ticket) {
        switch(ticket.getType()) {
            case "CREDIT":
                creditChannel.send(MessageBuilder.withPayload(ticket).build());
                break;
            case "DEBIT":
                debitChannel.send(MessageBuilder.withPayload(ticket).build());
                break;
            case "REFUND":
                refundChannel.send(MessageBuilder.withPayload(ticket).build());
                break;
        }
    }
}

// ============================================
// 6. Recipient List (Notifica múltiplos)
// ============================================

@Service
public class TicketNotificationPublisher {
    
    @Autowired
    private PaymentService paymentService;
    
    @Autowired
    private AuditService auditService;
    
    @Autowired
    private AnalyticsService analyticsService;
    
    @Autowired
    private WebSocketNotificationService webSocketService;
    
    public void publishTicketProcessed(CreditTicket ticket) {
        // Notifica múltiplos sistemas (Recipient List)
        paymentService.processPayment(ticket);
        auditService.logTicketProcessing(ticket);
        analyticsService.recordTicketEvent(ticket);
        webSocketService.notifyUser(ticket);
    }
}

// ============================================
// 7. Aggregator (Aguarda confirmações)
// ============================================

@Service
public class TicketAggregator {
    
    @Autowired
    private TicketRepository ticketRepo;
    
    public void aggregateResponses(String ticketId) {
        // Aguarda 3 confirmações
        CompletableFuture<Boolean> paymentFuture = 
            CompletableFuture.supplyAsync(() -> checkPaymentConfirmed(ticketId));
        
        CompletableFuture<Boolean> auditFuture = 
            CompletableFuture.supplyAsync(() -> checkAuditConfirmed(ticketId));
        
        CompletableFuture<Boolean> analyticsFuture = 
            CompletableFuture.supplyAsync(() -> checkAnalyticsConfirmed(ticketId));
        
        // Aguarda todas
        CompletableFuture.allOf(paymentFuture, auditFuture, analyticsFuture)
            .thenAccept(v -> {
                boolean allConfirmed = paymentFuture.join() && 
                                      auditFuture.join() && 
                                      analyticsFuture.join();
                
                if (allConfirmed) {
                    CreditTicket ticket = ticketRepo.findById(ticketId).orElseThrow();
                    ticket.setStatus("COMPLETED");
                    ticketRepo.save(ticket);
                } else {
                    // Vai para DLQ se falhou
                }
            })
            .exceptionally(ex -> {
                sendToDeadLetterQueue(ticketId, ex);
                return null;
            });
    }
}

// ============================================
// 8. Dead Letter Channel (Tratamento de erro)
// ============================================

@Service
public class DeadLetterChannelService {
    
    @Autowired
    private DeadLetterRepository deadLetterRepo;
    
    @Autowired
    private NotificationService notificationService;
    
    public void sendToDeadLetter(CreditTicket ticket, Exception exception) {
        // Persiste para análise
        DeadLetterRecord record = DeadLetterRecord.builder()
            .ticketId(ticket.getId())
            .originalPayload(serializeTicket(ticket))
            .errorMessage(exception.getMessage())
            .stackTrace(getStackTrace(exception))
            .createdAt(LocalDateTime.now())
            .build();
        
        deadLetterRepo.save(record);
        
        // Alerta operações
        notificationService.alertOps(
            "Ticket " + ticket.getId() + " falhou permanentemente"
        );
    }
}

// ============================================
// 9. Configuração Spring Integration
// ============================================

@Configuration
@EnableIntegration
public class TicketProcessingConfig {
    
    @Bean
    public IntegrationFlow completeTicketFlow(
            TicketValidator validator,
            TicketRouter router,
            TicketNotificationPublisher publisher,
            DeadLetterChannelService dlService) {
        
        return IntegrationFlows
            .from("creditTicketChannel")
            
            // Tradução (se necessário)
            .transform(Message.class, m -> m)
            
            // Filtro: valida antes de processar
            .filter(message -> {
                CreditTicket ticket = (CreditTicket) message.getPayload();
                TicketValidation validation = validator.validate(ticket);
                
                if (!validation.isValid()) {
                    // Log e descarta
                    return false;
                }
                return true;
            },
            consumer -> consumer.discardChannel("invalidTicketsChannel"))
            
            // Router: roteia por tipo
            .handle(message -> {
                CreditTicket ticket = (CreditTicket) message.getPayload();
                router.route(ticket);
            })
            
            // Recipient List: notifica múltiplos
            .publishSubscribeChannel(psc -> psc
                .subscribe(sf -> sf.handle(m -> paymentHandler(m)))
                .subscribe(sf -> sf.handle(m -> auditHandler(m)))
                .subscribe(sf -> sf.handle(m -> analyticsHandler(m)))
            )
            
            // Aggregador: aguarda confirmações
            .aggregate(a -> a
                .correlationStrategy(m -> 
                    ((CreditTicket) m.getPayload()).getId())
                .releaseStrategy(group -> group.size() == 3)
            )
            
            // Persistir resultado
            .handle((payload, headers) -> {
                // Processar agregação
                return null;
            })
            
            .get();
    }
    
    @Bean
    public IntegrationFlow invalidTicketsFlow() {
        return IntegrationFlows
            .from("invalidTicketsChannel")
            .handle((payload, headers) -> {
                log.warn("Ticket inválido descartado: {}", payload);
                return null;
            })
            .get();
    }
}

// ============================================
// 10. Serviços de Negócio
// ============================================

@Service
public class PaymentService {
    
    @CircuitBreaker(name = "paymentGateway", 
                    fallbackMethod = "fallback")
    public void processPayment(CreditTicket ticket) {
        // Processa pagamento
        log.info("Processando pagamento: {}", ticket.getId());
    }
    
    private void fallback(CreditTicket ticket, Exception e) {
        throw new RuntimeException("Payment service falhou", e);
    }
}

@Service
public class AuditService {
    
    @Autowired
    private AuditRepository auditRepo;
    
    public void logTicketProcessing(CreditTicket ticket) {
        AuditLog log = AuditLog.builder()
            .ticketId(ticket.getId())
            .action("TICKET_PROCESSED")
            .timestamp(LocalDateTime.now())
            .build();
        
        auditRepo.save(log);
    }
}

@Service
public class AnalyticsService {
    
    @Autowired
    private KafkaTemplate<String, CreditTicket> kafkaTemplate;
    
    public void recordTicketEvent(CreditTicket ticket) {
        // Envia para Kafka para análise
        kafkaTemplate.send("ticket-events", ticket.getId(), ticket);
    }
}
```

---

## 📊 Resumo Comparativo

| Padrão | Função | Entrada | Saída | Caso de Uso |
|--------|--------|---------|-------|------------|
| **Content-Based Router** | Roteia por conteúdo | 1 msg | N canais | Classificação de tipos |
| **Message Router** | Roteia genérico | 1 msg | N destinos | Lógica flexível |
| **Dynamic Router** | Roteia com regras dinâmicas | 1 msg | N destinos | Regras em BD |
| **Recipient List** | Fan-out para múltiplos | 1 msg | N processadores | Notificações |
| **Splitter** | Divide em partes | 1 msg | N msgs menores | Batch processing |
| **Aggregator** | Agrupa respostas | N msgs | 1 msg | Correlação |
| **Message Filter** | Filtra/descarta | 1 msg | 0 ou 1 msg | Validação |
| **Dead Letter** | Trata falhas | msgs falhadas | DLQ | Resiliência |
| **Idempotent Consumer** | Previne duplicatas | N msgs = 1 dup | 1 processamento | Deduplicação |
| **Channel Adapter** | Conecta sistemas | externo | interno | Integração legacy |
| **Message Translator** | Muda formato | formato A | formato B | Normalização |

---

## 🏢 Referências em Grandes Empresas

| Empresa | Padrão | Aplicação |
|---------|--------|-----------|
| **Telefônica (Vivo)** | Content-Based Router | Roteamento de créditos |
| **Uber** | Recipient List + Splitter | Eventos de corrida |
| **Netflix** | Aggregator | Recomendações |
| **PayPal** | Dead Letter + Retry | Pagamentos resilientes |
| **Stripe** | Message Filter | Detecção de fraude |
| **Banco do Brasil** | Channel Adapter | Integração COBOL |
| **Mercado Livre** | Idempotent Consumer | Confirmações |
| **Amazon** | Message Router | SNS/SQS events |
| **SAP** | Message Translator | ERP integration |
| **Nubank** | Dynamic Router | Regras de risco |

---

## 📚 Leitura Recomendada

- **Enterprise Integration Patterns** - Gregor Hohpe & Bobby Woolf
- **Spring Integration Documentation** - docs.spring.io
- **Apache Camel Guide** - Apache Camel Project
- **RabbitMQ Best Practices** - RabbitMQ Documentation

---

## 🔗 Links Úteis

- [Spring Integration Docs](https://spring.io/projects/spring-integration)
- [Apache Camel](https://camel.apache.org)
- [Message Queue Patterns](https://www.rabbitmq.com/getstarted.html)
- [EIP Catalog](https://www.enterpriseintegrationpatterns.com)

---

**Autor**: Rodrigo (Compasso UOL - Vivo)  
**Data**: 2026  
**Tecnologias**: Java 17+, Spring Boot 3.x, Spring Integration, RabbitMQ, Kafka
