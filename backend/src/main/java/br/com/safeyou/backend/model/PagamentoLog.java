package br.com.safeyou.backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "pagamento_log")
public class PagamentoLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "embaixador_id")
    private EmbaixadorProfile embaixador;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    private LocalDateTime dataTentativa;
    private String status; // PROCESSANDO, CONCLUIDO, ERRO_ASAAS
    private String idTransacaoExterna; // ID do Pix no Asaas
    @Column(columnDefinition = "TEXT")
    private String observacao;
}