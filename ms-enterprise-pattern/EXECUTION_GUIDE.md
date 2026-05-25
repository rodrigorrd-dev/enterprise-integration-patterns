# Guia de Execução - Message Router Service

## Pré-requisitos

### 1. Java 17 ou superior
```bash
java -version
# Esperado: java version "17.x.x" or higher
```

### 2. Maven 3.6.0 ou superior
```bash
mvn --version
# Esperado: Apache Maven 3.6.0 or higher
```

### 3. PostgreSQL 13 ou superior
```bash
# Verificar se PostgreSQL está rodando
pg_isready -h localhost -p 5433
# Esperado: accepting connections
```

---

## Instalação de Dependências

### Instalação de Java (JDK 17)
Se não tiver Java 17 instalado, instale usando:

**Windows (Chocolatey):**
```powershell
choco install openjdk17
```

**Windows (Manual):**
Baixar de: https://adoptium.net/temurin/releases/?version=17

**Linux (Ubuntu/Debian):**
```bash
sudo apt-get install openjdk-17-jdk
```

**Linux (Fedora/RHEL):**
```bash
sudo dnf install java-17-openjdk-devel
```

### Instalação de Maven
**Windows (Chocolatey):**
```powershell
choco install maven
```

**Linux (Ubuntu/Debian):**
```bash
sudo apt-get install maven
```

**Linux (Fedora/RHEL):**
```bash
sudo dnf install maven
```

### Instalação de PostgreSQL
**Windows:**
Baixar de: https://www.postgresql.org/download/windows/

**Linux (Ubuntu/Debian):**
```bash
sudo apt-get install postgresql postgresql-contrib
sudo service postgresql start
```

**Docker (Recomendado):**
```bash
docker run -d \
  --name postgres \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -e POSTGRES_DB=postgres \
  -p 5433:5432 \
  postgres:15
```

---

## Configuração do Banco de Dados

### 1. Verificar Conexão
```bash
psql -h localhost -p 5433 -U postgres -d postgres
# Digite a senha: postgres
```

### 2. Criar Banco de Dados (se necessário)
```sql
CREATE DATABASE message_router_db;
```

### 3. Criar Schema (opcional)
```sql
CREATE SCHEMA IF NOT EXISTS public;
```

### 4. Usuário PostgreSQL
Certifique-se que o usuário `postgres` tem permissões:
```sql
GRANT ALL PRIVILEGES ON DATABASE postgres TO postgres;
GRANT ALL PRIVILEGES ON SCHEMA public TO postgres;
```

---

## Compilação do Projeto

### 1. Navegar até o diretório do projeto
```bash
cd c:\workspace\ms-enterprise-pattern
```

### 2. Limpar construções anteriores
```bash
mvn clean
```

### 3. Compilar o projeto
```bash
mvn compile
```

### 4. Executar testes (opcional)
```bash
mvn test
```

### 5. Gerar pacote JAR
```bash
mvn package
# O arquivo será gerado em: target/message-router-service-1.0.0.jar
```

---

## Execução da Aplicação

### Opção 1: Usando Maven (Desenvolvimento)
```bash
cd c:\workspace\ms-enterprise-pattern
mvn spring-boot:run
```

### Opção 2: Usando JAR (Produção)
```bash
java -jar target/message-router-service-1.0.0.jar
```

### Opção 3: Com Variáveis de Ambiente
```bash
# Windows
set SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/postgres
set SPRING_DATASOURCE_USERNAME=postgres
set SPRING_DATASOURCE_PASSWORD=postgres
mvn spring-boot:run

# Linux/Mac
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/postgres
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=postgres
mvn spring-boot:run
```

### Opção 4: Com Arquivo de Propriedades Customizado
1. Criar arquivo `application-custom.yml`
2. Executar:
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=custom"
```

---

## Verificar Execução

### 1. Verificar Health Check
```bash
curl -X GET http://localhost:8080/api/health
```

Esperado:
```json
{
  "status": "UP",
  "timestamp": "2026-05-21T...",
  "service": "Message Router Service",
  "version": "1.0.0"
}
```

### 2. Verificar Informações da API
```bash
curl -X GET http://localhost:8080/api/info
```

### 3. Verificar Logs
A aplicação exibe logs no console. Procure por:
```
...
[INFO] ...Started MessageRouterApplication in X seconds...
[INFO] Tomcat started on port(s): 8080...
```

---

## Solução de Problemas

### Erro: "No compiler is provided in this environment"
**Causa:** Maven não encontra o JDK
**Solução:**
```bash
# Windows
set JAVA_HOME=C:\Program Files\Java\jdk-17.x.x
echo %JAVA_HOME%

# Linux/Mac
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
echo $JAVA_HOME
```

### Erro: "Connection refused" no banco de dados
**Verificar:**
1. PostgreSQL está rodando
```bash
# Windows
netstat -an | findstr 5433

# Linux
netstat -an | grep 5433
```

2. Credenciais estão corretas em `application.yml`
3. Porta 5433 não está bloqueada por firewall

### Erro: "Dependency not found"
**Solução:**
```bash
mvn clean install
# Força download de todas as dependências
```

### Porta 8080 já está em uso
**Solução 1:** Matar processo na porta
```bash
# Windows
netstat -ano | findstr 8080
taskkill /PID <PID> /F

# Linux
lsof -i :8080
kill -9 <PID>
```

**Solução 2:** Usar porta diferente
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

### Erro: "Dialect org.hibernate.dialect.PostgreSQLDialect not found"
**Solução:** Garantir que PostgreSQL JDBC driver está no classpath
```bash
mvn dependency:tree | grep postgresql
```

---

## Scripts Úteis

### Build Script (Windows - PowerShell)
```powershell
# build.ps1
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17.x.x"
$env:M2_HOME = "C:\apache-maven-3.9.x"
$env:PATH = "$env:JAVA_HOME\bin;$env:M2_HOME\bin;$env:PATH"

cd "c:\workspace\ms-enterprise-pattern"
mvn clean package -DskipTests

Write-Host "Build completed successfully!"
Write-Host "JAR file: target\message-router-service-1.0.0.jar"
```

### Run Script (Windows - PowerShell)
```powershell
# run.ps1
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17.x.x"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

cd "c:\workspace\ms-enterprise-pattern"
Write-Host "Starting Message Router Service..."
Write-Host "API will be available at http://localhost:8080/api"
Write-Host ""

java -jar target/message-router-service-1.0.0.jar
```

### Run Script (Linux/Mac - Bash)
```bash
#!/bin/bash
# run.sh

export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH=$JAVA_HOME/bin:$PATH

cd ~/workspace/ms-enterprise-pattern
echo "Starting Message Router Service..."
echo "API will be available at http://localhost:8080/api"
echo ""

java -jar target/message-router-service-1.0.0.jar
```

---

## Docker (Opcional)

### Dockerfile
```dockerfile
FROM eclipse-temurin:17-jdk-focal as builder
WORKDIR /app
COPY . .
RUN apt-get update && apt-get install -y maven
RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre-focal
WORKDIR /app
COPY --from=builder /app/target/message-router-service-1.0.0.jar .
EXPOSE 8080
CMD ["java", "-jar", "message-router-service-1.0.0.jar"]
```

### Build Docker Image
```bash
docker build -t message-router-service:1.0.0 .
```

### Run Docker Container
```bash
docker run -d \
  --name message-router \
  -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/postgres \
  -e SPRING_DATASOURCE_USERNAME=postgres \
  -e SPRING_DATASOURCE_PASSWORD=postgres \
  --link postgres \
  message-router-service:1.0.0
```

### Docker Compose
```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15
    environment:
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
      POSTGRES_DB: postgres
    ports:
      - "5433:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data

  message-router:
    build: .
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/postgres
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: postgres
    depends_on:
      - postgres

volumes:
  postgres_data:
```

Start with Docker Compose:
```bash
docker-compose up -d
```

---

## Próximas Etapas

1. **Testar API:** Consulte `API_EXAMPLES.md` para exemplos de requisições
2. **Visualizar Documentação:** Abra `README.md` para entender o padrão
3. **Explorar Código:** Navegue pelos arquivos em `src/main/java`
4. **Customizar:** Modifique rotas, condições e destinos conforme necessário

---

## Contato e Suporte

Para dúvidas ou problemas:
1. Verifique os logs da aplicação
2. Consulte a documentação do Spring Boot: https://spring.io/projects/spring-boot
3. Verifique a documentação do Enterprise Integration Patterns: https://www.enterpriseintegrationpatterns.com/

