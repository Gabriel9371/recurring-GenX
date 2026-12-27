package br.com.recurring_Genx.domain.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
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

    /** Parcelas de comissoes mensais ATIVAS da venda, previstas a partir da data e sem valor recebido. */
    @Query(value = """
            SELECT p.* FROM parcela_comissao p JOIN comissao c ON c.id = p.comissao_id
             WHERE c.venda_id = :vendaId AND c.competencia IS NOT NULL AND c.status = 'ATIVA'
               AND p.data_prevista_pagamento >= :aPartirDe AND fn_valor_recebido_parcela(p.id) = 0
            """, nativeQuery = true)
    List<ParcelaComissao> findMensaisNaoRecebidas(@Param("vendaId") Long vendaId,
            @Param("aPartirDe") LocalDate aPartirDe);

    /** Comissoes mensais da venda, da mais recente para a mais antiga, com o valor recebido. */
    @Query(value = """
            SELECT c.id AS "comissaoId", p.id AS "parcelaId", p.data_prevista_pagamento AS "dataPrevista",
                   c.valor_base AS "valorBase", p.valor AS "valor",
                   fn_valor_recebido_parcela(p.id) AS "valorRecebido", c.status AS "status"
              FROM comissao c JOIN parcela_comissao p ON p.comissao_id = c.id
             WHERE c.venda_id = :vendaId AND c.competencia IS NOT NULL
             ORDER BY c.competencia DESC
            """, nativeQuery = true)
    List<ComissaoMensal> findMensais(@Param("vendaId") Long vendaId);

    interface ComissaoMensal {
        Long getComissaoId();

        Long getParcelaId();

        LocalDate getDataPrevista();

        BigDecimal getValorBase();

        BigDecimal getValor();

        BigDecimal getValorRecebido();

        String getStatus();
    }

    /** Status atual da comissao da parcela, lido do banco (nao do cache da sessao). */
    @Query("select p.comissao.status from ParcelaComissao p where p.id = :parcelaId")
    Optional<StatusComissao> findStatusComissao(@Param("parcelaId") Long parcelaId);
}
