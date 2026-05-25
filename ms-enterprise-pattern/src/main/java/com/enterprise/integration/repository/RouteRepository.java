package com.enterprise.integration.repository;

import com.enterprise.integration.entity.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {
    List<Route> findByActiveTrue();
    Optional<Route> findByConditionAndExpectedValue(String condition, String expectedValue);
    List<Route> findByCondition(String condition);
    List<Route> findByDestination(String destination);
}
