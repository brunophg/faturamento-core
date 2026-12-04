package com.faturamento.faturamento_core.domain.repository;

import com.faturamento.faturamento_core.domain.enums.StatusNota;
import com.faturamento.faturamento_core.domain.model.NotaFiscal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotaFiscalRepository extends JpaRepository<NotaFiscal, Long> {

    // RN1 Evitar duplicidade.
    boolean existsByNumeroNotaAndEmpresaEmissoraId(Long numeroNota, Long empresaId);

    Page<NotaFiscal> findByEmpresaEmissoraId(Pageable pageable, Long empresaId);

    Page<NotaFiscal> findByStatus(StatusNota status, Pageable pageable);
}
