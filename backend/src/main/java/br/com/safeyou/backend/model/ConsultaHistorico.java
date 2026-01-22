package br.com.safeyou.backend.model;

import br.com.safeyou.backend.enums.NivelRisco;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "consulta_historico")
public class ConsultaHistorico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    private String termoPesquisado;
    private String tipoBusca; // CPF, NOME, ETC

    @Enumerated(EnumType.STRING)
    private NivelRisco riscoIdentificado;

    @Column(columnDefinition = "TEXT")
    private String resumoResultado;

    @Column(columnDefinition = "TEXT") // Vamos salvar a lista de detalhes como uma string única separada por pipes | ou JSON
    private String detalhesJson; 

    private LocalDateTime dataConsulta = LocalDateTime.now();
}