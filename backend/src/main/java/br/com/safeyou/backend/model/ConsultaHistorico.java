package br.com.safeyou.backend.model;

import jakarta.persistence.*;
import lombok.*;
import br.com.safeyou.backend.enums.NivelRisco;
import java.time.LocalDateTime;

@Entity
@Table(name = "consulta_historico")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsultaHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String termoPesquisado;
    private String tipoBusca; // CPF ou NOME

    @Enumerated(EnumType.STRING)
    private NivelRisco riscoIdentificado;

    @Column(columnDefinition = "TEXT")
    private String resumoResultado;

    @Column(columnDefinition = "TEXT") // Postgres TEXT para guardar o JSON stringificado
    private String detalhesJson;

    private LocalDateTime dataConsulta = LocalDateTime.now();

    @PrePersist
    public void prePersist() {
        if(this.dataConsulta == null) this.dataConsulta = LocalDateTime.now();
    }
}