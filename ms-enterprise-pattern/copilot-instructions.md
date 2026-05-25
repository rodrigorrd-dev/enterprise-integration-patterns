# Message Router Service - Copilot Instructions

## Visão Geral do Projeto
Este é um microserviço Spring Boot que implementa o padrão **Content-Based Router** do Enterprise Integration Patterns (EIP).

## Estrutura do Projeto
```
ms-enterprise-pattern/
├── pom.xml                                    # Configuração Maven
├── src/
│   ├── main/
│   │   ├── java/com/enterprise/integration/
│   │   │   ├── MessageRouterApplication.java  # Classe principal
│   │   │   ├── entity/                        # Entidades JPA
│   │   │   │   ├── Message.java
│   │   │   │   ├── Route.java
│   │   │   │   └── RouteLog.java
│   │   │   ├── repository/                    # Repositórios Spring Data
│   │   │   │   ├── MessageRepository.java
│   │   │   │   ├── RouteRepository.java
│   │   │   │   └── RouteLogRepository.java
│   │   │   ├── service/                       # Serviços
│   │   │   │   └── MessageRouterService.java
│   │   │   ├── controller/                    # Controllers REST
│   │   │   │   ├── MessageController.java
│   │   │   │   ├── RouteController.java
│   │   │   │   └── SystemController.java
│   │   │   └── dto/                           # Data Transfer Objects
│   │   │       ├── CreateMessageRequest.java
│   │   │       └── CreateRouteRequest.java
│   │   └── resources/
│   │       ├── application.yml                # Configuração
│   │       └── data.sql                       # Dados de inicialização
│   └── test/                                  # Testes
├── README.md                                  # Documentação
├── .gitignore
└── copilot-instructions.md
```

## Padrão Implementado
**Content-Based Router**: Analisa o conteúdo de mensagens e as encaminha para destinos diferentes baseado em regras configuráveis.

## Tecnologias Usadas
- **Java 17**
- **Spring Boot 3.2.0**
- **Spring Data JPA**
- **PostgreSQL 13+**
- **Maven**
- **Lombok**

## Banco de Dados
Configuração:
```yaml
Database: postgres
Host: localhost
Port: 5433
Schema: public
Username: postgres
Password: postgres
```

## Como Compilar e Executar

### Build
```bash
mvn clean package
```

### Executar
```bash
mvn spring-boot:run
```

### Testar
```bash
mvn test
```

## Endpoints Principais

| Método | Path | Descrição |
|--------|------|-----------|
| POST | `/api/messages` | Criar mensagem |
| POST | `/api/messages/{id}/route` | Rotear mensagem |
| GET | `/api/messages` | Listar mensagens |
| POST | `/api/routes` | Criar rota |
| GET | `/api/routes` | Listar rotas |
| GET | `/api/statistics` | Estatísticas |

## Modificações Comuns

### Adicionar Nova Condição de Roteamento
Editar `MessageRouterService.matchesCondition()` e adicionar novo case no switch.

### Adicionar Novo Destino
Editar `MessageRouterService.processRoute()` e adicionar novo case.

### Modificar Configuração de Banco
Editar `application.yml` na seção `spring.datasource`.

## Debug e Troubleshooting

### Logs
- Nível de log configurado em `application.yml`
- Package `com.enterprise.integration` com DEBUG

### Conexão com Banco
Verificar:
1. PostgreSQL está rodando na porta 5433
2. Credenciais estão corretas em `application.yml`
3. Banco "postgres" existe e está acessível

### Migração de Banco
- Hibernate usa `ddl-auto: update`
- Script `data.sql` roda automaticamente

## Melhorias Futuras
- [ ] Suporte a roteamento com múltiplas condições (AND/OR)
- [ ] Transformação de mensagens
- [ ] Dead Letter Queue
- [ ] Monitoramento (Prometheus/Grafana)
- [ ] API Docs (Swagger/OpenAPI)
- [ ] Testes de integração
