package com.enterprise.integration.config;

import com.enterprise.integration.entity.Route;
import com.enterprise.integration.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RouteRepository routeRepository;

    @Override
    public void run(String... args) throws Exception {
        log.info("Iniciando carregamento de dados iniciais...");

        // Verificar se as rotas já existem
        if (routeRepository.count() > 0) {
            log.info("Dados iniciais já existem. Pulando inicialização.");
            return;
        }

        // Criar rotas padrão
        createDefaultRoutes();

        log.info("Carregamento de dados iniciais concluído com sucesso!");
    }

    private void createDefaultRoutes() {
        // Rota 1: High Priority Orders
        Route route1 = new Route();
        route1.setRouteName("High Priority Orders");
        route1.setCondition("priority");
        route1.setExpectedValue("HIGH");
        route1.setDestination("SYSTEM_A");
        route1.setActive(true);
        route1.setProcessedCount(0L);
        routeRepository.save(route1);
        log.debug("Rota criada: High Priority Orders");

        // Rota 2: Medium Priority Orders
        Route route2 = new Route();
        route2.setRouteName("Medium Priority Orders");
        route2.setCondition("priority");
        route2.setExpectedValue("MEDIUM");
        route2.setDestination("DATABASE");
        route2.setActive(true);
        route2.setProcessedCount(0L);
        routeRepository.save(route2);
        log.debug("Rota criada: Medium Priority Orders");

        // Rota 3: Low Priority Orders
        Route route3 = new Route();
        route3.setRouteName("Low Priority Orders");
        route3.setCondition("priority");
        route3.setExpectedValue("LOW");
        route3.setDestination("QUEUE");
        route3.setActive(true);
        route3.setProcessedCount(0L);
        routeRepository.save(route3);
        log.debug("Rota criada: Low Priority Orders");

        // Rota 4: Invoice Messages
        Route route4 = new Route();
        route4.setRouteName("Invoice Messages");
        route4.setCondition("messageType");
        route4.setExpectedValue("INVOICE");
        route4.setDestination("DATABASE");
        route4.setActive(true);
        route4.setProcessedCount(0L);
        routeRepository.save(route4);
        log.debug("Rota criada: Invoice Messages");

        // Rota 5: Payment Messages
        Route route5 = new Route();
        route5.setRouteName("Payment Messages");
        route5.setCondition("messageType");
        route5.setExpectedValue("PAYMENT");
        route5.setDestination("SYSTEM_B");
        route5.setActive(true);
        route5.setProcessedCount(0L);
        routeRepository.save(route5);
        log.debug("Rota criada: Payment Messages");

        // Rota 6: Order Messages
        Route route6 = new Route();
        route6.setRouteName("Order Messages");
        route6.setCondition("messageType");
        route6.setExpectedValue("ORDER");
        route6.setDestination("SYSTEM_A");
        route6.setActive(true);
        route6.setProcessedCount(0L);
        routeRepository.save(route6);
        log.debug("Rota criada: Order Messages");

        // Rota 7: Sales System Messages
        Route route7 = new Route();
        route7.setRouteName("Sales System Messages");
        route7.setCondition("sourceSystem");
        route7.setExpectedValue("SALES_SYSTEM");
        route7.setDestination("SYSTEM_A");
        route7.setActive(true);
        route7.setProcessedCount(0L);
        routeRepository.save(route7);
        log.debug("Rota criada: Sales System Messages");

        // Rota 8: Finance System Messages
        Route route8 = new Route();
        route8.setRouteName("Finance System Messages");
        route8.setCondition("sourceSystem");
        route8.setExpectedValue("FINANCE_SYSTEM");
        route8.setDestination("SYSTEM_B");
        route8.setActive(true);
        route8.setProcessedCount(0L);
        routeRepository.save(route8);
        log.debug("Rota criada: Finance System Messages");

        log.info("8 rotas padrão carregadas com sucesso!");
    }
}
