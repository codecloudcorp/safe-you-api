package br.com.safeyou.backend.repository;

import br.com.safeyou.backend.model.PagamentoLog; 
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;

@Repository
public interface PagamentoLogRepository extends JpaRepository<PagamentoLog, Long> {
    
    @Query("SELECT COALESCE(SUM(p.valor), 0) FROM PagamentoLog p WHERE p.status = 'CONCLUIDO' AND p.dataTentativa >= :startDate")
    Double sumRevenueSince(@Param("startDate") LocalDateTime startDate);
}