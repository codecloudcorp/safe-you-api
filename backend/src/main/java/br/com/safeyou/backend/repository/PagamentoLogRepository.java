package br.com.safeyou.backend.repository;

import br.com.safeyou.backend.model.PagamentoLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagamentoLogRepository extends JpaRepository<PagamentoLog, Long> {}