package com.enterprise.integration.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRouteRequest {
    private String routeName;
    private String condition;
    private String expectedValue;
    private String destination;
    private Boolean active;
}
