package br.com.recurring_Genx.domain.repository;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.HistoricoContrato;

/**
 * Somente leitura: estende {@link Repository} (e nao JpaRepository) para nao expor
 * save/delete. O historico e gravado apenas pelo trigger {@code tg_contrato_historico}.
 */
public interface HistoricoContratoRepository extends Repository<HistoricoContrato, Long> {

    Page<HistoricoContrato> findByContratoId(Long contratoId, Pageable pageable);

    /** Ultima volta em que o contrato voltou a ATIVO depois de suspenso ou cancelado. */
    @Query("""
            select max(h.ocorridoEm) from HistoricoContrato h
             where h.contrato.id = :contratoId
               and h.statusNovo = br.com.recurring_Genx.domain.enums.StatusContrato.ATIVO
               and h.statusAnterior in (br.com.recurring_Genx.domain.enums.StatusContrato.SUSPENSO,
                                        br.com.recurring_Genx.domain.enums.StatusContrato.CANCELADO)
            """)
    Optional<OffsetDateTime> findUltimaReativacao(@Param("contratoId") Long contratoId);
}
