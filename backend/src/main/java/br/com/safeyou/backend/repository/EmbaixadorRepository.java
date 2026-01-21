package br.com.safeyou.backend.repository;

import br.com.safeyou.backend.model.EmbaixadorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.math.BigDecimal;
import java.util.List;

public interface EmbaixadorRepository extends JpaRepository<EmbaixadorProfile, Long> {
    List<EmbaixadorProfile> findAllBySaldoDisponivelSaqueGreaterThan(BigDecimal valor);
}