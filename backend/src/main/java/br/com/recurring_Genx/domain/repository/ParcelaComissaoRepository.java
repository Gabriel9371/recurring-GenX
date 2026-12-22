package br.com.recurring_Genx.domain.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.ParcelaComissao;
import br.com.recurring_Genx.domain.enums.StatusComissao;

public interface ParcelaComissaoRepository extends JpaRepository<ParcelaComissao, Long> {

    List<ParcelaComissao> findByComissaoIdOrderByNumeroAsc(Long comissaoId);

    /**
     * Carrega a parcela com {@code SELECT ... FOR UPDATE}, o mesmo lock que
     * {@code tg_recebimento_validar} obtem antes de somar o recebido. Serializa
     * recebimentos (e o cancelamento da comissao) da mesma parcela; quando o trigger
     * pede o lock, a transacao ja o detem.
     *
     * <p>Consulta nativa de proposito: no PostgreSQL o {@code PESSIMISTIC_WRITE} do
     * Hibernate gera {@code FOR NO KEY UPDATE}, modo diferente do usado no banco.
     */
    @Query(value = "SELECT * FROM parcela_comissao WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<ParcelaComissao> findByIdParaRecebimento(@Param("id") Long id);

    /** Status atual da comissao da parcela, lido do banco (nao do cache da sessao). */
    @Query("select p.comissao.status from ParcelaComissao p where p.id = :parcelaId")
    Optional<StatusComissao> findStatusComissao(@Param("parcelaId") Long parcelaId);
}
