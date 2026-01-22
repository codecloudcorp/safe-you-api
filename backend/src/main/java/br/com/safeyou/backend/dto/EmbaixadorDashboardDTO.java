package br.com.safeyou.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record EmbaixadorDashboardDTO(
    String nivel,
    int vendasRealizadas,
    int metaProximoNivel,
    BigDecimal comissaoPendente,
    BigDecimal disponivelSaque,
    BigDecimal totalGanho,
    String chavePix,
    String codigoAfiliado,
    String linkIndicacao,
    List<ChartDataDTO> grafico // Lista para o gráfico real
) {}