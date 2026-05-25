# Apresentação - Content-Based Router (EIP)

## Título
**Enterprise Integration Pattern: Content-Based Router**

---

## 1. Contextualização do Padrão

### O que é Enterprise Integration Patterns (EIP)?
Enterprise Integration Patterns (EIP) é um catálogo de padrões de design reutilizáveis para integração de sistemas. Definido por Gregor Hohpe e Bobby Woolf no livro "Enterprise Integration Patterns".

### Os 7 Pilares da Integração de Sistemas
Quando dois sistemas precisam se comunicar, é necessário responder:

1. **Por onde a mensagem passa?** → Canal (Channel)
2. **O que está sendo enviado?** → Mensagem (Message)
3. **Para onde vai?** → Roteamento (Routing)
4. **Precisa transformar?** → Transformação (Transformation)
5. **Quem envia/recebe?** → Endpoint
6. **Como garantir que funciona?** → Gerenciamento
7. **Como montar a mensagem?** → Construção

---

## 2. O Padrão: Content-Based Router

### Definição
O **Content-Based Router** é um padrão que analisa o conteúdo de uma mensagem e a encaminha para diferentes destinos baseado em regras específicas.

### Problema Abordado
**Cenário:** Um sistema recebe múltiplos tipos de mensagens de diferentes origens:
- Pedidos de clientes
- Faturas de fornecedores
- Confirmações de pagamento
- Notificações do sistema

**Pergunta:** Como rotear cada mensagem para o sistema apropriado?

### Solução
Implementar um roteador que:
1. Examina campos específicos da mensagem (tipo, prioridade, origem)
2. Compara com regras de roteamento configuradas
3. Encaminha para o destino apropriado

---

## 3. Arquitetura da Solução Implementada

```
┌─────────────────────────────────┐
│      Cliente / Sistema Externo   │
└────────────┬────────────────────┘
             │
      POST /api/messages
             │
    ┌────────▼──────────┐
    │  MessageController │
    └────────┬──────────┘
             │
    ┌────────▼────────────────────┐
    │  MessageRouterService        │
    │  (Content-Based Router)      │
    │  - Analisa conteúdo          │
    │  - Aplica regras             │
    │  - Determina destino         │
    └────────┬────────────────────┘
             │
    ┌────────┴──────────┬─────────┐
    │                   │         │
 ┌──▼───┐      ┌───────▼──┐   ┌──▼───┐
 │ SYSTEM_A │  │ DATABASE │   │QUEUE  │
 └─────────┘  └──────────┘   └───────┘
```

### Entidades de Banco de Dados

#### Message (Mensagem)
```java
- id: Long
- content: String
- messageType: String (ORDER, INVOICE, PAYMENT)
- priority: String (HIGH, MEDIUM, LOW)
- sourceSystem: String (origem da mensagem)
- destinationSystem: String (preenchido após roteamento)
- processed: Boolean (flag de conclusão)
- createdAt: LocalDateTime
```

#### Route (Rota de Roteamento)
```java
- id: Long
- routeName: String (nome descritivo)
- condition: String (campo a verificar)
- expectedValue: String (valor esperado)
- destination: String (destino final)
- active: Boolean (ativa/inativa)
- processedCount: Long (contador)
```

#### RouteLog (Histórico)
```java
- id: Long
- messageId: Long
- routeId: Long
- destinationReached: String
- status: String (SUCCESS, FAILED)
- processedAt: LocalDateTime
```

### Fluxo de Processamento

```
1. RECEBER MENSAGEM
   └─> POST /api/messages/{id}/route

2. ANALISAR CONTEÚDO
   └─> Ler messageType, priority, sourceSystem

3. CONSULTAR ROTAS ATIVAS
   └─> SELECT * FROM routes WHERE active = true

4. COMPARAR CONDIÇÕES
   └─> IF message.messageType = route.expectedValue THEN

5. DETERMINAR DESTINO
   └─> destination = route.destination

6. PROCESSAR ROTEAMENTO
   └─> Simular envio para destino

7. REGISTRAR RESULTADO
   └─> INSERT INTO route_logs

8. MARCAR PROCESSADA
   └─> UPDATE messages SET processed = true
```

---

## 4. Tecnologias Utilizadas

| Componente | Tecnologia | Versão |
|-----------|-----------|--------|
| **Linguagem** | Java | 17 LTS |
| **Framework** | Spring Boot | 3.2.0 |
| **ORM** | Spring Data JPA | Hibernate 6.x |
| **Banco de Dados** | PostgreSQL | 13+ |
| **Build Tool** | Maven | 3.9+ |
| **Utilidades** | Lombok | 1.18.30 |

---

## 5. Principais Endpoints

### Gerenciar Rotas
```bash
POST   /api/routes              # Criar rota
GET    /api/routes              # Listar rotas
GET    /api/routes/active       # Rotas ativas
GET    /api/routes/{id}         # Detalhes
PUT    /api/routes/{id}         # Atualizar
PATCH  /api/routes/{id}/toggle  # Ativar/Desativar
DELETE /api/routes/{id}         # Deletar
```

### Gerenciar Mensagens
```bash
POST   /api/messages             # Criar mensagem
GET    /api/messages             # Listar
GET    /api/messages/{id}        # Detalhes
GET    /api/messages/unprocessed # Pendentes
POST   /api/messages/{id}/route  # ROTEAR
POST   /api/messages/process-all # Processar tudo
GET    /api/messages/{id}/routing-history  # Histórico
```

### Sistema
```bash
GET /api/health       # Verificar saúde
GET /api/statistics   # Estatísticas
GET /api/info         # Informações
```

---

## 6. Demonstração Prática

### Exemplo 1: Pedido de Alta Prioridade

**1. Criar Rota**
```bash
POST /api/routes
{
  "routeName": "High Priority Orders",
  "condition": "priority",
  "expectedValue": "HIGH",
  "destination": "SYSTEM_A",
  "active": true
}
```

**2. Criar Mensagem**
```bash
POST /api/messages
{
  "content": "Pedido VIP Cliente Premium",
  "messageType": "ORDER",
  "priority": "HIGH",
  "sourceSystem": "SALES_SYSTEM"
}
```

**3. Rotear**
```bash
POST /api/messages/1/route
Response: "Mensagem roteada para: SYSTEM_A"
```

### Exemplo 2: Fatura para Banco de Dados

**1. Criar Rota**
```bash
POST /api/routes
{
  "routeName": "Invoices to DB",
  "condition": "messageType",
  "expectedValue": "INVOICE",
  "destination": "DATABASE",
  "active": true
}
```

**2. Criar Mensagem**
```bash
POST /api/messages
{
  "content": "Fatura #12345",
  "messageType": "INVOICE",
  "priority": "MEDIUM",
  "sourceSystem": "FINANCE_SYSTEM"
}
```

**3. Rotear**
```bash
POST /api/messages/2/route
Response: "Mensagem roteada para: DATABASE"
```

---

## 7. Vantagens do Padrão

✅ **Flexibilidade**
- Rotas configuráveis sem alterar código
- Fácil adicionar novos destinos

✅ **Escalabilidade**
- Suporta múltiplas condições
- Pode processar em lote

✅ **Rastreabilidade**
- Histórico completo de roteamentos
- Auditoria de processamento

✅ **Manutenibilidade**
- Lógica centralizada
- Fácil adicionar/remover rotas

✅ **Reusabilidade**
- Mesmo padrão para diferentes tipos de mensagens
- Aplicável em vários domínios

---

## 8. Limitações

⚠️ **Sem Transformação**
- Não altera conteúdo das mensagens
- Apenas roteia como está

⚠️ **Processamento Sequencial**
- Processa uma por vez
- Para grandes volumes, considere filas

⚠️ **Sem Retry Automático**
- Se falhar, não tenta novamente
- Implementar manualmente se necessário

⚠️ **Sem Agregação**
- Não combina múltiplas mensagens
- Para isso, usar padrão Aggregator

---

## 9. Cenários de Uso Real

### 1. Sistema de E-commerce
```
Pedidos de cliente
    ├─ HIGH Priority → Processamento Imediato (SYSTEM_A)
    ├─ MEDIUM → Fila de Espera (QUEUE)
    └─ LOW → Processamento em Batch (DATABASE)
```

### 2. Sistema Financeiro
```
Transações Financeiras
    ├─ PAYMENT → Sistema de Pagamento (SYSTEM_B)
    ├─ INVOICE → Contabilidade (DATABASE)
    └─ NOTIFICATION → Email Service (QUEUE)
```

### 3. Sistema de Gestão Hospitalar
```
Registros Médicos
    ├─ URGENT → Emergência (SYSTEM_A)
    ├─ ROUTINE → Arquivo (DATABASE)
    └─ APPOINTMENT → Agendamento (QUEUE)
```

---

## 10. Padrões Relacionados (EIP)

| Padrão | Propósito |
|--------|----------|
| **Message Router** | Rotear baseado em conteúdo |
| **Message Filter** | Filtrar mensagens indesejadas |
| **Message Transformer** | Transformar formato de mensagem |
| **Aggregator** | Combinar múltiplas mensagens |
| **Splitter** | Dividir mensagem em partes |
| **Enricher** | Adicionar dados à mensagem |
| **Dead Letter Channel** | Tratar mensagens não roteáveis |

---

## 11. Ferramentas que Implementam EIPs

| Ferramenta | Tipo | Suporte EIP |
|-----------|------|-----------|
| **Apache Camel** | Framework | Completo |
| **Spring Integration** | Framework Spring | Completo |
| **MuleSoft** | ESB/iPaaS | Completo |
| **Apache Kafka** | Message Broker | Parcial |
| **RabbitMQ** | Message Broker | Parcial |
| **AWS SQS** | Cloud Service | Básico |
| **Azure Service Bus** | Cloud Service | Básico |

---

## 12. Considerações de Implementação

### Performance
- Criar índices em `messageType`, `priority`, `sourceSystem`
- Cache de rotas ativas
- Processamento assíncrono para grandes volumes

### Segurança
- Validar entrada de mensagens
- Auditoria de roteamentos
- Criptografia de dados sensíveis

### Resiliência
- Tratamento de exceções
- Retry logic
- Circuit breaker para destinos

### Monitoramento
- Métricas de roteamento
- Alertas de falhas
- Dashboard de estatísticas

---

## 13. Conclusão

### Resumo
O padrão **Content-Based Router** é fundamental para integração de sistemas empresariais, permitindo:
- ✅ Roteamento flexível e configurável
- ✅ Desacoplamento entre sistemas
- ✅ Escalabilidade e manutenibilidade
- ✅ Rastreabilidade completa

### Impacto
Reduz significativamente a complexidade de integração em arquiteturas de microsserviços e sistemas distribuídos.

### Evolução
Pode ser combinado com outros padrões EIP para soluções mais sofisticadas:
- Content-Based Router + Message Transformer = Transformação inteligente
- Content-Based Router + Aggregator = Processamento em lote
- Content-Based Router + Dead Letter Channel = Tratamento de erros

---

## 14. Referências

### Documentação
- **Enterprise Integration Patterns** - Hohpe & Woolf
  - https://www.enterpriseintegrationpatterns.com/
  - Capítulo: Content-Based Router

### Implementações
- **Spring Integration**
  - https://spring.io/projects/spring-integration
  
- **Apache Camel**
  - https://camel.apache.org/

### Recursos Adicionais
- **MessageRouter in Spring Integration**
  - https://docs.spring.io/spring-integration/docs/current/reference/html/

---

## 15. Equipe do Projeto

**Desenvolvido para:** Disciplina de Integração de Aplicações

**Membros do Grupo:**
- Rodrigo Rodrigus Ribeiro Dutra

**Data de Entrega:** [Data Prevista]

**Repositório:** [Link do GitHub/GitLab]

---

## Apêndice A: Setup Rápido

```bash
# 1. Clonar repositório
git clone <repo-url>
cd ms-enterprise-pattern

# 2. Compilar
mvn clean package

# 3. Executar
java -jar target/message-router-service-1.0.0.jar

# 4. Testar
curl http://localhost:8080/api/health

# 5. Acessar API
http://localhost:8080/api
```

---

**Fim da Apresentação**

*Para questões e demonstrações, consulte API_EXAMPLES.md e README.md*
