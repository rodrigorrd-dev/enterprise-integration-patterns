package com.enterprise.integration.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "messages")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String content;

    @Column(nullable = false, length = 50)
    private String messageType; // tipo da mensagem: ORDER, INVOICE, PAYMENT, etc.

    @Column(nullable = false, length = 50)
    private String priority; // prioridade: HIGH, MEDIUM, LOW

    @Column(nullable = false, length = 255)
    private String sourceSystem;

    @Column(length = 255)
    private String destinationSystem;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT false")
    private Boolean processed;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime processedAt;

    @Column(columnDefinition = "TEXT")
    private String metadata;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.processed = false;
    }
}
