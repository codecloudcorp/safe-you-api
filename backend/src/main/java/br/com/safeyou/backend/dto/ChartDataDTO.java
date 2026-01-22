package br.com.safeyou.backend.dto;

import java.math.BigDecimal;

public record ChartDataDTO(
    String name, 
    BigDecimal value
) {}