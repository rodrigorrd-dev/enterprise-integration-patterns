# Message Router Service - Enterprise Integration Pattern

## Visão Geral

Este é um microserviço Spring Boot em Java que implementa o padrão **Content-Based Router** (EIP - Enterprise Integration Patterns).

### O Padrão Content-Based Router

O **Content-Based Router** é um padrão de integração empresarial que resolve o problema de determinar o destino de uma mensagem analisando seu conteúdo. 

**Problema:** Como o sistema sabe para onde enviar uma mensagem?

**Solução:** Analisar campos específicos da mensagem (tipo, prioridade, origem) e encaminhar para destinos diferentes com base nessas análises.

## Arquitetura

```
┌─────────────────────────────────────────────────────┐
│                 Cliente/API                          │
└────────────────┬────────────────────────────────────┘
                 │
         POST /api/messages
         GET  /api/messages
         POST /messages/{id}/route
                 │
┌────────────────▼────────────────────────────────────┐
│          Message Router Controller                   │
└────────────────┬────────────────────────────────────┘
                 │
┌────────────────▼────────────────────────────────────┐
│       MessageRouterService (Core Logic)             │
│  - Analisa conteúdo da mensagem                     │
│  - Determina rota baseado em regras                 │
│  - Simula envio para destino                        │
└────────────────┬────────────────────────────────────┘
                 │
        ┌────────┴────────┐
        │                 │
┌───────▼────┐     ┌──────▼─────┐
│ PostgreSQL │     │ Route Rules │
│  Database  │     │  (Active)   │
└────────────┘     └─────────────┘
```

## Entidades

### Message
Representa uma mensagem a ser roteada.

Campos:
- `id`: Identificador único
- `content`: Conteúdo da mensagem
- `messageType`: Tipo (ORDER, INVOICE, PAYMENT, etc.)
- `priority`: Prioridade (HIGH, MEDIUM, LOW)
- `sourceSystem`: Sistema de origem
- `destinationSystem`: Sistema de destino (preenchido após roteamento)
- `processed`: Flag de processamento
- `createdAt`: Data de criação
- `processedAt`: Data de processamento

### Route
Define uma regra de roteamento.

Campos:
- `id`: Identificador único
- `routeName`: Nome descritivo da rota
- `condition`: Campo a verificar (messageType, priority, sourceSystem)
- `expectedValue`: Valor esperado para ativar a rota
- `destination`: Destino final (SYSTEM_A, SYSTEM_B, DATABASE, QUEUE, etc.)
- `active`: Flag de ativação
- `processedCount`: Contador de mensagens processadas

### RouteLog
Histórico de roteamentos realizados.

Campos:
- `id`: Identificador único
- `messageId`: Referência à mensagem
- `routeId`: Referência à rota utilizada
- `destinationReached`: Destino alcançado
- `status`: Status (SUCCESS, FAILED, PENDING)
- `details`: Detalhes adicionais
- `processedAt`: Data do processamento

## Endpoints da API

### Mensagens

#### POST `/api/messages`
Criar uma nova mensagem.

**Request:**
```json
{
  "content": "Pedido de compra para cliente X",
  "messageType": "ORDER",
  "priority": "HIGH",
  "sourceSystem": "SALES_SYSTEM",
  "metadata": "{\"customerId\": 123, \"amount\": 1500}"
}
```

**Response:**
```json
{
  "id": 1,
  "content": "Pedido de compra para cliente X",
  "messageType": "ORDER",
  "priority": "HIGH",
  "sourceSystem": "SALES_SYSTEM",
  "processed": false,
  "createdAt": "2026-05-21T10:30:00"
}
```

#### POST `/api/messages/{id}/route`
Rotear uma mensagem específica.

**Response:**
```json
"Mensagem roteada para: SYSTEM_A"
```

#### GET `/api/messages`
Listar todas as mensagens.

#### GET `/api/messages/{id}`
Obter detalhes de uma mensagem.

#### GET `/api/messages/unprocessed`
Listar mensagens não processadas.

#### GET `/api/messages/by-type/{type}`
Listar mensagens por tipo.

#### POST `/api/messages/process-all`
Processar todas as mensagens não processadas.

#### GET `/api/messages/{id}/routing-history`
Obter histórico de roteamento de uma mensagem.

### Rotas

#### POST `/api/routes`
Criar uma nova rota de roteamento.

**Request:**
```json
{
  "routeName": "Rota para Pedidos de Alto Valor",
  "condition": "messageType",
  "expectedValue": "ORDER",
  "destination": "SYSTEM_A",
  "active": true
}
```

#### GET `/api/routes`
Listar todas as rotas.

#### GET `/api/routes/active`
Listar apenas rotas ativas.

#### GET `/api/routes/{id}`
Obter detalhes de uma rota.

#### PUT `/api/routes/{id}`
Atualizar uma rota.

#### PATCH `/api/routes/{id}/toggle`
Ativar ou desativar uma rota.

#### DELETE `/api/routes/{id}`
Deletar uma rota.

#### GET `/api/routes/by-condition/{condition}`
Listar rotas por condição.

#### GET `/api/routes/by-destination/{destination}`
Listar rotas por destino.

### Sistema

#### GET `/api/health`
Verificar saúde da aplicação.

#### GET `/api/statistics`
Obter estatísticas de roteamento.

#### GET `/api/info`
Obter informações da API.

## Configuração do Banco de Dados

O banco de dados está configurado no arquivo `application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/postgres
    username: postgres
    password: postgres
```

**Credenciais fornecidas:**
- Host: `localhost`
- Port: `5433`
- Database: `postgres`
- Schema: `public`
- Username: `postgres`
- Password: `postgres`

## Como Executar

### Pré-requisitos
- Java 17+
- Maven 3.6+
- PostgreSQL 13+ rodando na porta 5433

### Passos

1. **Clonar o repositório**
```bash
git clone <repository-url>
cd ms-enterprise-pattern
```

2. **Compilar o projeto**
```bash
mvn clean compile
```

3. **Executar os testes**
```bash
mvn test
```

4. **Iniciar a aplicação**
```bash
mvn spring-boot:run
```

Ou:
```bash
mvn package
java -jar target/message-router-service-1.0.0.jar
```

A aplicação estará disponível em `http://localhost:8080/api`

## Exemplo de Uso Completo

### 1. Criar rotas de roteamento

```bash
# Rota 1: Pedidos de alta prioridade para System A
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "High Priority Orders",
    "condition": "priority",
    "expectedValue": "HIGH",
    "destination": "SYSTEM_A",
    "active": true
  }'

# Rota 2: Faturas para Database
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "Invoices to DB",
    "condition": "messageType",
    "expectedValue": "INVOICE",
    "destination": "DATABASE",
    "active": true
  }'

# Rota 3: Pagamentos para System B
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "Payments Handler",
    "condition": "messageType",
    "expectedValue": "PAYMENT",
    "destination": "SYSTEM_B",
    "active": true
  }'
```

### 2. Criar mensagens

```bash
# Mensagem 1: Pedido de alta prioridade
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Order from customer XYZ",
    "messageType": "ORDER",
    "priority": "HIGH",
    "sourceSystem": "SALES_SYSTEM"
  }'

# Mensagem 2: Fatura
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Invoice #12345",
    "messageType": "INVOICE",
    "priority": "MEDIUM",
    "sourceSystem": "FINANCE_SYSTEM"
  }'

# Mensagem 3: Pagamento
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Payment received",
    "messageType": "PAYMENT",
    "priority": "LOW",
    "sourceSystem": "PAYMENT_GATEWAY"
  }'
```

### 3. Rotear as mensagens

```bash
# Rotear mensagem 1 (será para SYSTEM_A por ser HIGH priority)
curl -X POST http://localhost:8080/api/messages/1/route

# Rotear mensagem 2 (será para DATABASE por ser INVOICE)
curl -X POST http://localhost:8080/api/messages/2/route

# Rotear mensagem 3 (será para SYSTEM_B por ser PAYMENT)
curl -X POST http://localhost:8080/api/messages/3/route
```

### 4. Verificar resultados

```bash
# Ver todas as mensagens
curl http://localhost:8080/api/messages

# Ver estatísticas
curl http://localhost:8080/api/statistics

# Ver histórico de roteamento
curl http://localhost:8080/api/messages/1/routing-history
```

## Lógica do Content-Based Router

A lógica de roteamento funciona assim:

1. **Receber mensagem** → POST `/api/messages/{id}/route`
2. **Analisar conteúdo** → Ler campos `messageType`, `priority`, `sourceSystem`
3. **Consultar rotas ativas** → Buscar todas as rotas ativas no banco
4. **Comparar condições** → Verificar se alguma rota se aplica
5. **Determinar destino** → Se houver correspondência, usar a rota
6. **Processar roteamento** → Simular envio para o destino
7. **Registrar resultado** → Salvar log do roteamento
8. **Marcar processada** → Atualizar flag da mensagem

## Diagrama de Fluxo

```
Receber Mensagem
       │
       ▼
┌─────────────────────┐
│ Analisar Conteúdo:  │
│ - messageType       │
│ - priority          │
│ - sourceSystem      │
└─────────┬───────────┘
          │
          ▼
┌─────────────────────┐
│ Consultar Rotas     │
│ Ativas              │
└─────────┬───────────┘
          │
          ▼
┌─────────────────────┐     Não
│ Rota Encontrada?    │────────────┐
└─────────┬───────────┘            │
          │ Sim                     │
          ▼                         ▼
┌──────────────────────────┐  ┌─────────────────┐
│ Processar Roteamento:    │  │ Log: FAILED     │
│ - Enviar para destino    │  │ Nenhuma rota    │
│ - Log: SUCCESS           │  └─────────────────┘
│ - Marcar processada      │
└──────────────────────────┘
```

## Padrões Implementados

### Content-Based Router
- **Problema**: Como encaminhar mensagens para destinos diferentes baseado no conteúdo?
- **Solução**: Analyza campos específicos e aplica regras de roteamento
- **Benefícios**: 
  - Flexibilidade de roteamento
  - Fácil manutenção e extensão
  - Centralização de regras
  - Rastreamento auditável

## Extensões Futuras

- [ ] Suporte a roteamento por múltiplas condições (AND, OR)
- [ ] Priorização de mensagens em fila
- [ ] Retry automático para falhas
- [ ] Transformação de mensagens
- [ ] Aggregation de mensagens
- [ ] Dead Letter Queue para mensagens não roteáveis
- [ ] Métricas e monitoramento (Prometheus)
- [ ] Circuit Breaker para destinos

## Documentação do EIP

Para mais informações sobre Enterprise Integration Patterns, consulte:
- **Livro**: Enterprise Integration Patterns - Hohpe & Woolf
- **Website**: https://www.enterpriseintegrationpatterns.com/

## Licença

MIT
