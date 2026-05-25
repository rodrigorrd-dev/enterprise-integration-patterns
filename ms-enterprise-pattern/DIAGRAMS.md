# Diagramas Visual - Content-Based Router Pattern

## 1. Arquitetura Geral do Sistema

```
┌───────────────────────────────────────────────────────────────────────┐
│                         CLIENTE / SISTEMAS EXTERNOS                    │
│                   (Origem das Mensagens)                               │
└────────────────────────┬────────────────────────────────────────────────┘
                         │
                         ▼
                   ┌─────────────┐
                   │   HTTP API  │
                   │  Port 8080  │
                   └──────┬──────┘
                          │
                ┌─────────┴──────────┬─────────────┐
                │                    │             │
         ┌──────▼──────┐    ┌────────▼──────┐  ┌──▼────────┐
         │ Message     │    │ Route         │  │ System    │
         │ Controller  │    │ Controller    │  │ Controller│
         └──────┬──────┘    └────────┬──────┘  └──┬────────┘
                │                    │             │
                └────────────────────┼─────────────┘
                                     ▼
                       ┌─────────────────────────┐
                       │ MessageRouterService    │
                       │ (Core Logic)            │
                       │  - analyzeContent()     │
                       │  - determineRoute()     │
                       │  - matchesCondition()   │
                       │  - processRoute()       │
                       └───────────┬─────────────┘
                                   │
                   ┌───────────────┼───────────────┐
                   │               │               │
                   ▼               ▼               ▼
            ┌────────────┐  ┌────────────┐  ┌────────────┐
            │ PostgreSQL │  │ JPA        │  │ Repository │
            │ Database   │  │ Entities   │  │ Layer      │
            └─────┬──────┘  └────────────┘  └────┬───────┘
                  │                             │
                  └─────────────┬────────────────┘
                                ▼
                    ┌─────────────────────────┐
                    │  Messages Table         │
                    │  Routes Table           │
                    │  RouteLogs Table        │
                    └─────────────────────────┘
```

---

## 2. Fluxo do Content-Based Router

```
                    ┌─────────────────────────┐
                    │   MENSAGEM RECEBIDA     │
                    │  messageType: "ORDER"   │
                    │  priority: "HIGH"       │
                    │  source: "SALES"        │
                    └────────────┬────────────┘
                                 │
                                 ▼
                    ┌─────────────────────────┐
                    │  ANALISAR CONTEÚDO      │
                    │  (examinar campos)      │
                    └────────────┬────────────┘
                                 │
                                 ▼
                    ┌─────────────────────────┐
                    │  CONSULTAR ROTAS ATIVAS │
                    │  WHERE active = true    │
                    └────────────┬────────────┘
                                 │
                ┌────────────────┼────────────────┐
                │                │                │
          ┌─────▼────┐    ┌──────▼──────┐   ┌────▼──────┐
          │ Rota 1   │    │ Rota 2      │   │ Rota 3    │
          │priority= │    │messageType= │   │sourceSystem=
          │  HIGH    │    │   INVOICE   │   │  FINANCE  │
          └─────┬────┘    └──────┬──────┘   └────┬──────┘
                │                │              │
           ┌────▼────────────────▼──────────────▼────┐
           │  COMPARAR CONDIÇÕES                     │
           │  ✓ priority = HIGH  (MATCH!)            │
           │  ✗ messageType = INVOICE (não match)    │
           │  ✗ sourceSystem = FINANCE (não match)   │
           └─────┬──────────────────────────────┬────┘
                 │                              │
                 │ MATCH ENCONTRADO             │ SEM MATCH
                 ▼                              ▼
         ┌───────────────┐         ┌────────────────────┐
         │ DESTINO FOUND │         │ NO ROUTE FOUND     │
         │ SYSTEM_A      │         │ Log: FAILED        │
         └───────┬───────┘         └──────────┬─────────┘
                 │                            │
                 ▼                            ▼
         ┌────────────────────┐    ┌──────────────────────┐
         │ PROCESSAR ROTA     │    │ CRIAR LOG FALHA      │
         │ - Enviar destino   │    │ status: FAILED       │
         │ - Log SUCCESS      │    │ Criar resposta erro  │
         │ - Atualizar msg    │    └──────────────────────┘
         └────────┬───────────┘
                  │
         ┌────────▼─────────┐
         │ SUCESSO          │
         │ Msg processada   │
         │ Log criado       │
         │ Stats atualizada │
         └──────────────────┘
```

---

## 3. Estrutura de Dados - Diagrama ER

```
┌──────────────────────┐
│     MESSAGES         │
├──────────────────────┤
│ PK: id               │
│ content              │
│ messageType          │
│ priority             │
│ sourceSystem         │
│ destinationSystem    │
│ processed            │
│ createdAt            │
│ processedAt          │
│ metadata             │
└──────────────────────┘
          │
          │ 1:N (FK: messageId)
          │
          ▼
┌──────────────────────┐
│    ROUTE_LOGS        │
├──────────────────────┤
│ PK: id               │
│ FK: messageId        │
│ FK: routeId          │
│ destinationReached   │
│ status               │
│ details              │
│ processedAt          │
└──────────────────────┘
          ▲
          │
          │ 1:N (FK: routeId)
          │
┌──────────────────────┐
│     ROUTES           │
├──────────────────────┤
│ PK: id               │
│ routeName            │
│ condition            │
│ expectedValue        │
│ destination          │
│ active               │
│ createdAt            │
│ updatedAt            │
│ processedCount       │
└──────────────────────┘
```

---

## 4. Ciclo de Vida da Mensagem

```
┌─────────────────────────────────────────────────────────────────┐
│                                                                 │
│  FASE 1: CRIAÇÃO                                                │
│  ├─ POST /messages                                              │
│  ├─ Validar entrada                                             │
│  ├─ Criar registro                                              │
│  └─ processed = false                                           │
│                                                                 │
│                    │                                            │
│                    ▼                                            │
│  FASE 2: ROTEAMENTO                                             │
│  ├─ POST /messages/{id}/route                                  │
│  ├─ Ler mensagem                                               │
│  ├─ Analisar conteúdo                                          │
│  ├─ Selecionar rota                                            │
│  └─ Simular envio                                              │
│                                                                 │
│                    │                                            │
│                    ▼                                            │
│  FASE 3: LOGGING                                                │
│  ├─ Criar RouteLog                                             │
│  ├─ Registrar status                                           │
│  └─ Salvar timestamp                                           │
│                                                                 │
│                    │                                            │
│                    ▼                                            │
│  FASE 4: FINALIZAÇÃO                                            │
│  ├─ Atualizar Message                                          │
│  ├─ processed = true                                           │
│  ├─ destinationSystem = resultado                              │
│  └─ Incrementar contador rota                                  │
│                                                                 │
│                    │                                            │
│                    ▼                                            │
│  FASE 5: CONCLUSÃO                                              │
│  └─ Mensagem pronta para consumo                               │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 5. Árvore de Decisão do Roteamento

```
                    Mensagem Recebida
                           │
                           ▼
                    ┌──────────────┐
                    │ Routes Ativas?│
                    └──────┬───────┘
                    ┌──────▼───────┐
                    │              │
                  NÃO              SIM
                    │              │
            ┌───────▼──┐    ┌──────▼──────┐
            │ ERRO:    │    │ Looped cada │
            │ NO ROUTE │    │ rota ativa  │
            │          │    └──────┬──────┘
            │ Log:     │           │
            │ FAILED   │    ┌──────▼──────────────┐
            └──────────┘    │ condition =        │
                            │ expectedValue?     │
                            └──────┬────────────┘
                                   │
                        ┌──────────┴─────────┐
                        │                   │
                      SIM                  NÃO
                        │                   │
                    ┌───▼──┐            ┌───▼──────┐
                    │ MATCH│            │Continue  │
                    │      │            │com próx. │
                    └───┬──┘            │rota      │
                        │              └───┬──────┘
                        │                  │
                        │              ┌───▼──────────┐
                        │              │ Fim das      │
                        │              │ rotas?       │
                        │              └───┬──────┘
                        │                  │
                        │        ┌─────────┴────────┐
                        │        │                 │
                        │       SIM               NÃO
                        │        │                 │
                        │   ┌────▼──┐        ┌─────▼──┐
                        │   │ ERRO  │        │ Loop  │
                        │   │ FAILED│        │ cont. │
                        │   └───────┘        └───┬───┘
                        │                        │
                    ┌───▼────────────────────────▼────┐
                    │ Processar Destino               │
                    │ - SYSTEM_A                      │
                    │ - SYSTEM_B                      │
                    │ - DATABASE                      │
                    │ - QUEUE                         │
                    │ - Outro                         │
                    └───┬────────────────────────────┘
                        │
                        ▼
                    ┌──────────────┐
                    │ Log SUCCESS  │
                    │ Marcar done  │
                    │ Stats update │
                    └──────────────┘
```

---

## 6. Estados da Mensagem

```
    CRIADO              ROTADO              PROCESSADO
┌──────────┐        ┌──────────┐        ┌──────────┐
│          │        │          │        │          │
│ processed│        │ processed│        │ processed│
│ = false  │──────▶│ = false  │───────▶│ = true   │
│          │        │          │        │          │
│ createdAt│        │          │        │          │
│ = now    │        │          │        │processedAt
│          │        │          │        │ = now    │
│          │        │          │        │          │
└──────────┘        └──────────┘        └──────────┘
     │                   │                   │
     │                   │                   │
  Novo              Aguardando          Pronto para
  Registro          Roteamento          Consumo
```

---

## 7. Estados da Rota

```
ROTA ATIVA              ROTA INATIVA
┌──────────────┐        ┌──────────────┐
│              │        │              │
│ active=true  │◀──────▶│ active=false │
│              │        │              │
│ Disponível   │        │ Desativada   │
│ p/ roteamento│        │              │
│              │        │              │
│ Processa msg │        │ Ignorada     │
│              │        │              │
└──────────────┘        └──────────────┘
     │                       │
     ▼                       ▼
Incluída na          Não consultada
seleção de            durante seleção
rotas
```

---

## 8. Múltiplas Mensagens em Paralelo

```
                    ┌─────────────────────────┐
                    │  N MENSAGENS            │
                    │  [1, 2, 3, ..., N]      │
                    └────────────┬────────────┘
                                 │
                    ┌────────────┴────────────┐
                    │                        │
          ┌─────────▼────┐        ┌────────┬─────────┐
          │ Msg 1        │        │ Msg 2  │ Msg ... │
          │ ORDER/HIGH   │        │INVOICE │         │
          └─────────┬────┘        │MEDIUM  │         │
                    │             └───┬────┴─────────┘
                    ▼                 ▼
          ┌──────────────────────────────────┐
          │ MessageRouterService             │
          │ routeMessage()                   │
          │ (Sequencial - por padrão)        │
          └───────┬────────────┬─────────────┘
                  │            │
          ┌───────▼──┐  ┌──────▼────────┐
          │ SYSTEM_A │  │ DATABASE      │
          │ (rota 1) │  │ (rota 2)      │
          └──────────┘  └───────────────┘

Nota: Para paralelização, considerar:
- ExecutorService
- @Async com Spring
- Message queues (Kafka, RabbitMQ)
```

---

## 9. Exemplo Prático Visual

```
Cliente SALES_SYSTEM envia 3 pedidos:

    ┌─────────────────────────────────────┐
    │ Pedido 1: ORDER + HIGH Priority     │
    └────────────────┬────────────────────┘
                     │
                     ▼
    ┌─────────────────────────────────────┐
    │ Analisar: priority = HIGH?          │
    │ ✓ MATCH com Rota "High Priority"    │
    └────────────────┬────────────────────┘
                     │
                     ▼
    ┌─────────────────────────────────────┐
    │ Destino: SYSTEM_A                   │
    │ Status: SUCCESS ✓                   │
    └─────────────────────────────────────┘


    ┌─────────────────────────────────────┐
    │ Pedido 2: INVOICE + MEDIUM Priority │
    └────────────────┬────────────────────┘
                     │
                     ▼
    ┌─────────────────────────────────────┐
    │ Analisar: messageType = INVOICE?    │
    │ ✓ MATCH com Rota "Invoices to DB"   │
    └────────────────┬────────────────────┘
                     │
                     ▼
    ┌─────────────────────────────────────┐
    │ Destino: DATABASE                   │
    │ Status: SUCCESS ✓                   │
    └─────────────────────────────────────┘


    ┌─────────────────────────────────────┐
    │ Pedido 3: PAYMENT + LOW Priority    │
    └────────────────┬────────────────────┘
                     │
                     ▼
    ┌─────────────────────────────────────┐
    │ Analisar: messageType = PAYMENT?    │
    │ ✓ MATCH com Rota "Payment Handler"  │
    └────────────────┬────────────────────┘
                     │
                     ▼
    ┌─────────────────────────────────────┐
    │ Destino: SYSTEM_B                   │
    │ Status: SUCCESS ✓                   │
    └─────────────────────────────────────┘
```

---

## 10. Integração com Sistemas Externos

```
┌──────────────────┐
│  Seu Sistema     │
│  (Este projeto)  │
└────────┬─────────┘
         │
    ┌────┴────┐
    │          │
┌───▼──┐  ┌───▼──┐  ┌───────┐  ┌───────┐
│SYSTEM│  │DATABASE  │QUEUE  │  │EMAIL  │
│  A   │  │ │        │SERVICE │  │
└──────┘  └────────┘  └───────┘  └───────┘
    │          │          │          │
    │          │          │          │
    ▼          ▼          ▼          ▼
┌──────┐  ┌─────────┐ ┌──────┐  ┌────────┐
│CRM   │  │Finance  │ │Worker│  │SMTP   │
│System│  │System   │ │Service│ │Server  │
└──────┘  └─────────┘ └──────┘  └────────┘
```

---

## Legenda de Símbolos

```
┌─ Limite / Componente
│- Fluxo vertical
├─ Fluxo ou divisão
└─ Fim / Conexão inferior
▼- Fluxo para baixo
◀─ Fluxo para esquerda
─▶ Fluxo para direita
●- Estado
✓- Sucesso
✗- Falha
```

---

**Estes diagramas ajudam na visualização da arquitetura e fluxo do Content-Based Router.**
