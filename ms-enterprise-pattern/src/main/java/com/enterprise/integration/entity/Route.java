package com.enterprise.integration.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "routes")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String routeName;

    @Column(nullable = false, length = 50)
    private String condition; // campo a verificar: messageType, priority, sourceSystem

    @Column(nullable = false, length = 100)
    private String expectedValue; // valor esperado

    @Column(nullable = false, length = 255)
    private String destination; // destino: SYSTEM_A, SYSTEM_B, DATABASE, QUEUE, etc.

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT true")
    private Boolean active;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @Column
    private Long processedCount; // quantidade de mensagens processadas com esta rota

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.processedCount = 0L;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
