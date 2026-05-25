package com.enterprise.integration.repository;

import com.enterprise.integration.entity.RouteLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RouteLogRepository extends JpaRepository<RouteLog, Long> {
    List<RouteLog> findByMessageId(Long messageId);
    List<RouteLog> findByRouteId(Long routeId);
    List<RouteLog> findByStatus(String status);
}
