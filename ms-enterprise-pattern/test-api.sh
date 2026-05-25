#!/bin/bash

# Script de Teste Automatizado - Message Router Service
# Este script testa todos os endpoints da aplicação

# Cores para output
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Variáveis
BASE_URL="http://localhost:8080/api"
TOTAL_TESTS=0
PASSED_TESTS=0
FAILED_TESTS=0

# Função para fazer requisições
test_endpoint() {
    local method=$1
    local endpoint=$2
    local data=$3
    local expected_code=$4
    local description=$5

    TOTAL_TESTS=$((TOTAL_TESTS + 1))

    printf "Test %d: %s ... " "$TOTAL_TESTS" "$description"

    if [ -z "$data" ]; then
        response=$(curl -s -w "\n%{http_code}" -X "$method" "$BASE_URL$endpoint")
    else
        response=$(curl -s -w "\n%{http_code}" -X "$method" "$BASE_URL$endpoint" \
            -H "Content-Type: application/json" \
            -d "$data")
    fi

    http_code=$(echo "$response" | tail -n 1)
    body=$(echo "$response" | head -n -1)

    if [ "$http_code" = "$expected_code" ]; then
        printf "${GREEN}PASS${NC} (HTTP $http_code)\n"
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        printf "${RED}FAIL${NC} (Expected $expected_code, got $http_code)\n"
        FAILED_TESTS=$((FAILED_TESTS + 1))
        echo "Response: $body"
    fi
}

# Função para extrair ID da resposta JSON
extract_id() {
    echo "$1" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*'
}

echo -e "${YELLOW}========================================${NC}"
echo -e "${YELLOW}Message Router Service - Test Suite${NC}"
echo -e "${YELLOW}========================================${NC}\n"

# ===== Testes de Sistema =====
echo -e "${YELLOW}=== SYSTEM TESTS ===${NC}"
test_endpoint "GET" "/health" "" "200" "Health Check"
test_endpoint "GET" "/info" "" "200" "API Info"
test_endpoint "GET" "/statistics" "" "200" "Statistics"
echo ""

# ===== Testes de Rotas =====
echo -e "${YELLOW}=== ROUTE TESTS ===${NC}"

# Criar rotas
route_data1='{"routeName":"High Priority Orders","condition":"priority","expectedValue":"HIGH","destination":"SYSTEM_A","active":true}'
route_data2='{"routeName":"Invoices to DB","condition":"messageType","expectedValue":"INVOICE","destination":"DATABASE","active":true}'
route_data3='{"routeName":"Payments Handler","condition":"messageType","expectedValue":"PAYMENT","destination":"SYSTEM_B","active":true}'

test_endpoint "POST" "/routes" "$route_data1" "201" "Create Route 1"
test_endpoint "POST" "/routes" "$route_data2" "201" "Create Route 2"
test_endpoint "POST" "/routes" "$route_data3" "201" "Create Route 3"

# Listar rotas
test_endpoint "GET" "/routes" "" "200" "List All Routes"
test_endpoint "GET" "/routes/active" "" "200" "List Active Routes"

# Obter rota específica
test_endpoint "GET" "/routes/1" "" "200" "Get Route by ID"

# Listar por condição e destino
test_endpoint "GET" "/routes/by-condition/priority" "" "200" "List by Condition"
test_endpoint "GET" "/routes/by-destination/SYSTEM_A" "" "200" "List by Destination"

echo ""

# ===== Testes de Mensagens =====
echo -e "${YELLOW}=== MESSAGE TESTS ===${NC}"

# Criar mensagens
msg_data1='{"content":"VIP Order","messageType":"ORDER","priority":"HIGH","sourceSystem":"SALES_SYSTEM"}'
msg_data2='{"content":"Invoice #12345","messageType":"INVOICE","priority":"MEDIUM","sourceSystem":"FINANCE_SYSTEM"}'
msg_data3='{"content":"Payment Received","messageType":"PAYMENT","priority":"LOW","sourceSystem":"PAYMENT_GATEWAY"}'

test_endpoint "POST" "/messages" "$msg_data1" "201" "Create Message 1"
test_endpoint "POST" "/messages" "$msg_data2" "201" "Create Message 2"
test_endpoint "POST" "/messages" "$msg_data3" "201" "Create Message 3"

# Listar mensagens
test_endpoint "GET" "/messages" "" "200" "List All Messages"
test_endpoint "GET" "/messages/1" "" "200" "Get Message by ID"
test_endpoint "GET" "/messages/unprocessed" "" "200" "List Unprocessed Messages"
test_endpoint "GET" "/messages/by-type/ORDER" "" "200" "List by Type"

echo ""

# ===== Testes de Roteamento =====
echo -e "${YELLOW}=== ROUTING TESTS ===${NC}"

test_endpoint "POST" "/messages/1/route" "" "200" "Route Message 1"
test_endpoint "POST" "/messages/2/route" "" "200" "Route Message 2"
test_endpoint "POST" "/messages/3/route" "" "200" "Route Message 3"

test_endpoint "GET" "/messages/1/routing-history" "" "200" "Get Routing History"

echo ""

# ===== Testes de Batch =====
echo -e "${YELLOW}=== BATCH TESTS ===${NC}"

# Criar mais mensagens para teste de batch
msg_batch1='{"content":"Batch Order 1","messageType":"ORDER","priority":"MEDIUM","sourceSystem":"SALES_SYSTEM"}'
msg_batch2='{"content":"Batch Invoice 1","messageType":"INVOICE","priority":"HIGH","sourceSystem":"FINANCE_SYSTEM"}'

test_endpoint "POST" "/messages" "$msg_batch1" "201" "Create Batch Message 1"
test_endpoint "POST" "/messages" "$msg_batch2" "201" "Create Batch Message 2"

test_endpoint "POST" "/messages/process-all" "" "200" "Process All Messages"

echo ""

# ===== Testes de Atualização =====
echo -e "${YELLOW}=== UPDATE TESTS ===${NC}"

update_route='{"routeName":"Updated Route","condition":"priority","expectedValue":"MEDIUM","destination":"QUEUE","active":true}'
test_endpoint "PUT" "/routes/1" "$update_route" "200" "Update Route"

test_endpoint "PATCH" "/routes/1/toggle" "" "200" "Toggle Route Status"

echo ""

# ===== Testes de Erro =====
echo -e "${YELLOW}=== ERROR HANDLING TESTS ===${NC}"

test_endpoint "GET" "/routes/9999" "" "404" "Get Non-existent Route"
test_endpoint "GET" "/messages/9999" "" "404" "Get Non-existent Message"
test_endpoint "DELETE" "/routes/9999" "" "404" "Delete Non-existent Route"

echo ""

# ===== Testes de Deleção =====
echo -e "${YELLOW}=== DELETION TESTS ===${NC}"

test_endpoint "DELETE" "/routes/3" "" "200" "Delete Route 3"
test_endpoint "DELETE" "/routes/2" "" "200" "Delete Route 2"

echo ""

# ===== Relatório Final =====
echo -e "${YELLOW}========================================${NC}"
echo -e "${YELLOW}Test Summary${NC}"
echo -e "${YELLOW}========================================${NC}"
echo "Total Tests: $TOTAL_TESTS"
echo -e "Passed: ${GREEN}$PASSED_TESTS${NC}"
echo -e "Failed: ${RED}$FAILED_TESTS${NC}"

if [ $FAILED_TESTS -eq 0 ]; then
    echo -e "\n${GREEN}✓ All tests passed!${NC}"
    exit 0
else
    echo -e "\n${RED}✗ Some tests failed!${NC}"
    exit 1
fi
