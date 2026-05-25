# Exemplos de Requisições HTTP - Message Router Service

## Base URL
```
http://localhost:8080/api
```

## 1. HEALTH CHECK

### Verificar Saúde da Aplicação
```bash
curl -X GET http://localhost:8080/api/health
```

**Response:**
```json
{
  "status": "UP",
  "timestamp": "2026-05-21T18:45:00",
  "service": "Message Router Service",
  "version": "1.0.0"
}
```

---

## 2. ROTAS (Routes)

### Criar Rota - Pedidos de Alto Valor
```bash
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "High Priority Orders",
    "condition": "priority",
    "expectedValue": "HIGH",
    "destination": "SYSTEM_A",
    "active": true
  }'
```

### Criar Rota - Faturas
```bash
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "Invoices to Database",
    "condition": "messageType",
    "expectedValue": "INVOICE",
    "destination": "DATABASE",
    "active": true
  }'
```

### Criar Rota - Pagamentos
```bash
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "Payments to System B",
    "condition": "messageType",
    "expectedValue": "PAYMENT",
    "destination": "SYSTEM_B",
    "active": true
  }'
```

### Criar Rota - Pedidos Padrão
```bash
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "Standard Orders",
    "condition": "messageType",
    "expectedValue": "ORDER",
    "destination": "QUEUE",
    "active": true
  }'
```

### Listar Todas as Rotas
```bash
curl -X GET http://localhost:8080/api/routes
```

### Listar Rotas Ativas
```bash
curl -X GET http://localhost:8080/api/routes/active
```

### Obter Rota por ID
```bash
curl -X GET http://localhost:8080/api/routes/1
```

### Listar Rotas por Condição
```bash
curl -X GET http://localhost:8080/api/routes/by-condition/messageType
```

### Listar Rotas por Destino
```bash
curl -X GET http://localhost:8080/api/routes/by-destination/SYSTEM_A
```

### Atualizar Rota
```bash
curl -X PUT http://localhost:8080/api/routes/1 \
  -H "Content-Type: application/json" \
  -d '{
    "routeName": "Updated Route Name",
    "condition": "priority",
    "expectedValue": "MEDIUM",
    "destination": "SYSTEM_B",
    "active": true
  }'
```

### Ativar/Desativar Rota
```bash
curl -X PATCH http://localhost:8080/api/routes/1/toggle
```

### Deletar Rota
```bash
curl -X DELETE http://localhost:8080/api/routes/1
```

---

## 3. MENSAGENS (Messages)

### Criar Mensagem - Pedido de Alta Prioridade
```bash
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Order from VIP Customer",
    "messageType": "ORDER",
    "priority": "HIGH",
    "sourceSystem": "SALES_SYSTEM",
    "metadata": "{\"customerId\": 1001, \"amount\": 50000}"
  }'
```

### Criar Mensagem - Fatura
```bash
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Invoice #12345 - Total: $15,000",
    "messageType": "INVOICE",
    "priority": "MEDIUM",
    "sourceSystem": "FINANCE_SYSTEM",
    "metadata": "{\"invoiceAmount\": 15000, \"dueDate\": \"2026-06-21\"}"
  }'
```

### Criar Mensagem - Pagamento
```bash
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Payment Received - $15,000",
    "messageType": "PAYMENT",
    "priority": "LOW",
    "sourceSystem": "PAYMENT_GATEWAY",
    "metadata": "{\"transactionId\": \"TXN-2026-001\", \"status\": \"confirmed\"}"
  }'
```

### Criar Mensagem - Notificação
```bash
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{
    "content": "New order created in the system",
    "messageType": "NOTIFICATION",
    "priority": "LOW",
    "sourceSystem": "SALES_SYSTEM",
    "metadata": "{\"eventType\": \"order_created\", \"orderId\": 1005}"
  }'
```

### Listar Todas as Mensagens
```bash
curl -X GET http://localhost:8080/api/messages
```

### Obter Mensagem por ID
```bash
curl -X GET http://localhost:8080/api/messages/1
```

### Listar Mensagens Não Processadas
```bash
curl -X GET http://localhost:8080/api/messages/unprocessed
```

### Listar Mensagens por Tipo
```bash
curl -X GET http://localhost:8080/api/messages/by-type/ORDER
```

---

## 4. ROTEAMENTO (Routing)

### Rotear Uma Mensagem Específica
```bash
curl -X POST http://localhost:8080/api/messages/1/route
```

**Response Example:**
```json
"Mensagem roteada para: SYSTEM_A"
```

### Processar Todas as Mensagens Não Processadas
```bash
curl -X POST http://localhost:8080/api/messages/process-all
```

### Obter Histórico de Roteamento
```bash
curl -X GET http://localhost:8080/api/messages/1/routing-history
```

**Response Example:**
```json
[
  {
    "id": 1,
    "message": {
      "id": 1,
      "content": "Order from VIP Customer",
      "messageType": "ORDER",
      "priority": "HIGH",
      ...
    },
    "route": {
      "id": 1,
      "routeName": "High Priority Orders",
      "destination": "SYSTEM_A",
      ...
    },
    "destinationReached": "SYSTEM_A",
    "status": "SUCCESS",
    "details": "Enviado para System A via API REST",
    "processedAt": "2026-05-21T18:50:00"
  }
]
```

---

## 5. ESTATÍSTICAS E INFORMAÇÕES

### Obter Estatísticas de Roteamento
```bash
curl -X GET http://localhost:8080/api/statistics
```

**Response:**
```json
{
  "totalMessages": 10,
  "processedMessages": 5,
  "pendingMessages": 5,
  "totalRoutes": 4,
  "timestamp": "2026-05-21T18:55:00"
}
```

### Obter Informações da API
```bash
curl -X GET http://localhost:8080/api/info
```

**Response:**
```json
{
  "name": "Enterprise Integration Pattern - Content-Based Router",
  "version": "1.0.0",
  "pattern": "Content-Based Router (EIP)",
  "description": "Serviço de roteamento de mensagens baseado em conteúdo",
  "endpoints": [
    "POST /api/messages - Criar mensagem",
    "POST /api/messages/{id}/route - Rotear mensagem",
    "GET /api/messages - Listar mensagens",
    "GET /api/messages/{id} - Obter mensagem",
    "POST /api/messages/process-all - Processar pendentes",
    "POST /api/routes - Criar rota",
    "GET /api/routes - Listar rotas",
    "GET /api/statistics - Estatísticas"
  ]
}
```

---

## 6. FLUXO COMPLETO DE TESTE

### Passo 1: Verificar Saúde
```bash
curl -X GET http://localhost:8080/api/health
```

### Passo 2: Criar Rotas
```bash
# Rota 1: HIGH Priority → SYSTEM_A
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{"routeName": "High Priority", "condition": "priority", "expectedValue": "HIGH", "destination": "SYSTEM_A", "active": true}'

# Rota 2: ORDER → QUEUE
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{"routeName": "Standard Order", "condition": "messageType", "expectedValue": "ORDER", "destination": "QUEUE", "active": true}'

# Rota 3: INVOICE → DATABASE
curl -X POST http://localhost:8080/api/routes \
  -H "Content-Type: application/json" \
  -d '{"routeName": "Invoice Handler", "condition": "messageType", "expectedValue": "INVOICE", "destination": "DATABASE", "active": true}'
```

### Passo 3: Criar Mensagens
```bash
# Mensagem 1: Pedido HIGH
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{"content": "VIP Order", "messageType": "ORDER", "priority": "HIGH", "sourceSystem": "SALES"}'

# Mensagem 2: Fatura
curl -X POST http://localhost:8080/api/messages \
  -H "Content-Type: application/json" \
  -d '{"content": "Invoice", "messageType": "INVOICE", "priority": "MEDIUM", "sourceSystem": "FINANCE"}'
```

### Passo 4: Rotear Mensagens
```bash
curl -X POST http://localhost:8080/api/messages/1/route
curl -X POST http://localhost:8080/api/messages/2/route
```

### Passo 5: Verificar Resultados
```bash
# Ver mensagens
curl -X GET http://localhost:8080/api/messages

# Ver estatísticas
curl -X GET http://localhost:8080/api/statistics

# Ver histórico
curl -X GET http://localhost:8080/api/messages/1/routing-history
```

---

## Dicas de Uso

### Com PowerShell
```powershell
$body = @{
    routeName = "Test Route"
    condition = "priority"
    expectedValue = "HIGH"
    destination = "SYSTEM_A"
    active = $true
} | ConvertTo-Json

Invoke-WebRequest -Uri "http://localhost:8080/api/routes" `
  -Method POST `
  -Body $body `
  -Headers @{"Content-Type"="application/json"}
```

### Com Postman
1. Importar coleção de requisições
2. Configurar variável `{{base_url}}` = `http://localhost:8080/api`
3. Executar requisições em ordem

### Com jq (JSON Processing)
```bash
curl -X GET http://localhost:8080/api/messages | jq '.[] | {id, messageType, priority, processed}'
```

---

## Status Codes

- **200 OK** - Requisição bem-sucedida
- **201 Created** - Recurso criado com sucesso
- **400 Bad Request** - Dados inválidos
- **404 Not Found** - Recurso não encontrado
- **500 Internal Server Error** - Erro no servidor
