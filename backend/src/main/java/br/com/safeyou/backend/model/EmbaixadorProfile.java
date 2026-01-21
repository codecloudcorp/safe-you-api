package br.com.safeyou.backend.model;

import br.com.safeyou.backend.enums.NivelEmbaixador;
import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Entity
@Table(name = "embaixador_profile")
public class EmbaixadorProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id")
    private User user;

    private String codigoAfiliado; // Ex: NOME123
    private int totalVendas = 0;

    @Enumerated(EnumType.STRING)
    private NivelEmbaixador nivel = NivelEmbaixador.INICIANTE;

    @Column(precision = 19, scale = 2)
    private BigDecimal saldoTotalLucro = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal saldoDisponivelSaque = BigDecimal.ZERO;
    
    private String chavePix;

    // Método para recalcular nível baseado nas vendas
    public void atualizarNivel() {
        if (totalVendas > 50) {
            this.nivel = NivelEmbaixador.PREMIUM; // 30%
        } else if (totalVendas > 10) {
            this.nivel = NivelEmbaixador.GOLD; // 25%
        } else {
            this.nivel = NivelEmbaixador.INICIANTE; // 20%
        }
    }
}