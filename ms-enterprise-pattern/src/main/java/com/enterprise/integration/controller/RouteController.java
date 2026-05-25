package com.enterprise.integration.controller;

import com.enterprise.integration.dto.CreateRouteRequest;
import com.enterprise.integration.entity.Route;
import com.enterprise.integration.repository.RouteRepository;
import com.enterprise.integration.service.MessageRouterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/routes")
@RequiredArgsConstructor
@Slf4j
public class RouteController {

    private final RouteRepository routeRepository;
    private final MessageRouterService routerService;

    /**
     * Criar uma nova rota
     */
    @PostMapping
    public ResponseEntity<?> createRoute(@RequestBody CreateRouteRequest request) {
        log.info("Criando nova rota: {}", request.getRouteName());
        
        Route route = new Route();
        route.setRouteName(request.getRouteName());
        route.setCondition(request.getCondition());
        route.setExpectedValue(request.getExpectedValue());
        route.setDestination(request.getDestination());
        route.setActive(request.getActive() != null ? request.getActive() : true);
        route.setProcessedCount(0L);
        
        Route savedRoute = routeRepository.save(route);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(savedRoute);
    }

    /**
     * Obter todas as rotas
     */
    @GetMapping
    public ResponseEntity<List<Route>> getAllRoutes() {
        log.info("Obtendo todas as rotas");
        List<Route> routes = routeRepository.findAll();
        return ResponseEntity.ok(routes);
    }

    /**
     * Obter rotas ativas
     */
    @GetMapping("/active")
    public ResponseEntity<List<Route>> getActiveRoutes() {
        log.info("Obtendo rotas ativas");
        List<Route> routes = routeRepository.findByActiveTrue();
        return ResponseEntity.ok(routes);
    }

    /**
     * Obter rota por ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getRouteById(@PathVariable Long id) {
        log.info("Obtendo rota ID: {}", id);
        
        Optional<Route> route = routeRepository.findById(id);
        
        if (route.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Rota não encontrada");
        }
        
        return ResponseEntity.ok(route.get());
    }

    /**
     * Atualizar uma rota
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateRoute(@PathVariable Long id, @RequestBody CreateRouteRequest request) {
        log.info("Atualizando rota ID: {}", id);
        
        Optional<Route> routeOpt = routeRepository.findById(id);
        
        if (routeOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Rota não encontrada");
        }
        
        Route route = routeOpt.get();
        route.setRouteName(request.getRouteName());
        route.setCondition(request.getCondition());
        route.setExpectedValue(request.getExpectedValue());
        route.setDestination(request.getDestination());
        route.setActive(request.getActive() != null ? request.getActive() : route.getActive());
        
        Route updatedRoute = routeRepository.save(route);
        
        return ResponseEntity.ok(updatedRoute);
    }

    /**
     * Ativar/Desativar uma rota
     */
    @PatchMapping("/{id}/toggle")
    public ResponseEntity<?> toggleRoute(@PathVariable Long id) {
        log.info("Alternando status da rota ID: {}", id);
        
        Optional<Route> routeOpt = routeRepository.findById(id);
        
        if (routeOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Rota não encontrada");
        }
        
        Route route = routeOpt.get();
        route.setActive(!route.getActive());
        
        Route updatedRoute = routeRepository.save(route);
        
        return ResponseEntity.ok(updatedRoute);
    }

    /**
     * Deletar uma rota
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRoute(@PathVariable Long id) {
        log.info("Deletando rota ID: {}", id);
        
        Optional<Route> routeOpt = routeRepository.findById(id);
        
        if (routeOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Rota não encontrada");
        }
        
        routeRepository.deleteById(id);
        
        return ResponseEntity.ok("Rota deletada com sucesso");
    }

    /**
     * Obter rotas por condição
     */
    @GetMapping("/by-condition/{condition}")
    public ResponseEntity<List<Route>> getRoutesByCondition(@PathVariable String condition) {
        log.info("Obtendo rotas com condição: {}", condition);
        List<Route> routes = routeRepository.findByCondition(condition);
        return ResponseEntity.ok(routes);
    }

    /**
     * Obter rotas por destino
     */
    @GetMapping("/by-destination/{destination}")
    public ResponseEntity<List<Route>> getRoutesByDestination(@PathVariable String destination) {
        log.info("Obtendo rotas para destino: {}", destination);
        List<Route> routes = routeRepository.findByDestination(destination);
        return ResponseEntity.ok(routes);
    }
}
