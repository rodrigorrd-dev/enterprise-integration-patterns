package com.enterprise.integration.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateMessageRequest {
    private String content;
    private String messageType;
    private String priority;
    private String sourceSystem;
    private String metadata;
}
