package br.com.recurring_Genx.domain.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import br.com.recurring_Genx.domain.entity.HistoricoContrato;

/**
 * Somente leitura: estende {@link Repository} (e nao JpaRepository) para nao expor
 * save/delete. O historico e gravado apenas pelo trigger {@code tg_contrato_historico}.
 */
public interface HistoricoContratoRepository extends Repository<HistoricoContrato, Long> {

    Page<HistoricoContrato> findByContratoId(Long contratoId, Pageable pageable);
}
