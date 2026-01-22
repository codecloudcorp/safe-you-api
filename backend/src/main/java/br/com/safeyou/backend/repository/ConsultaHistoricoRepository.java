package br.com.safeyou.backend.repository;

import br.com.safeyou.backend.model.ConsultaHistorico;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConsultaHistoricoRepository extends JpaRepository<ConsultaHistorico, Long> {
    // Busca o histórico do usuário logado, do mais recente para o mais antigo
    List<ConsultaHistorico> findAllByUserIdOrderByDataConsultaDesc(String userId);
}