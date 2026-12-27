package br.com.recurring_Genx.domain.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /** Parcelas de comissoes ATIVAS com o recebido liquido ({@code x.recebido}) e os filtros da pesquisa. */
    String PARCELAS_FILTRADAS = """
              FROM parcela_comissao p
              JOIN comissao c ON c.id = p.comissao_id AND c.status = 'ATIVA'
              JOIN venda v ON v.id = c.venda_id
              JOIN cliente cl ON cl.id = v.cliente_id
              JOIN produto pr ON pr.id = v.produto_id
             CROSS JOIN LATERAL (SELECT fn_valor_recebido_parcela(p.id) AS recebido) x
             WHERE (cast(:clienteId AS bigint) IS NULL OR v.cliente_id = cast(:clienteId AS bigint))
               AND (cast(:de AS date) IS NULL OR p.data_prevista_pagamento >= cast(:de AS date))
               AND (cast(:ate AS date) IS NULL OR p.data_prevista_pagamento <= cast(:ate AS date))
               AND CASE :situacao
                     WHEN 'A_RECEBER' THEN x.recebido < p.valor
                     WHEN 'ATRASADA'  THEN x.recebido < p.valor AND p.data_prevista_pagamento < :hoje
                     WHEN 'RECEBIDA'  THEN x.recebido >= p.valor
                     ELSE TRUE
                   END
            """;

    /**
     * Pagina de parcelas de todas as vendas. O que falta receber vem do mais antigo para o
     * mais novo; as outras situacoes, do mais novo para o mais antigo.
     */
    @Query(nativeQuery = true, value = """
            SELECT p.id AS "parcelaId", c.id AS "comissaoId", v.id AS "vendaId", cl.id AS "clienteId",
                   cl.nome AS "clienteNome", pr.nome AS "produtoNome", p.numero AS "numero",
                   c.regra_quantidade_parcelas AS "totalParcelas", (c.competencia IS NOT NULL) AS "mensal",
                   p.data_prevista_pagamento AS "dataPrevista", p.valor AS "valor", x.recebido AS "valorRecebido"
            """ + PARCELAS_FILTRADAS + """
             ORDER BY CASE WHEN :situacao NOT IN ('A_RECEBER', 'ATRASADA') THEN p.data_prevista_pagamento END DESC,
                      p.data_prevista_pagamento, p.id
            """, countQuery = "SELECT count(*)" + PARCELAS_FILTRADAS)
    Page<ParcelaDaCarteira> pesquisar(@Param("clienteId") Long clienteId, @Param("situacao") String situacao,
            @Param("de") LocalDate de, @Param("ate") LocalDate ate, @Param("hoje") LocalDate hoje, Pageable pageable);

    /** Totais da mesma pesquisa, somando todas as paginas. */
    @Query(nativeQuery = true, value = """
            SELECT COALESCE(SUM(p.valor), 0) AS "valor", COALESCE(SUM(x.recebido), 0) AS "valorRecebido"
            """ + PARCELAS_FILTRADAS)
    TotaisDaCarteira somar(@Param("clienteId") Long clienteId, @Param("situacao") String situacao,
            @Param("de") LocalDate de, @Param("ate") LocalDate ate, @Param("hoje") LocalDate hoje);

    /** Situacao de todas as comissoes ATIVAS na data. */
    @Query(nativeQuery = true, value = """
            WITH aberta AS MATERIALIZED (
                SELECT p.data_prevista_pagamento AS prevista, p.valor - x.recebido AS saldo
                  FROM parcela_comissao p
                  JOIN comissao c ON c.id = p.comissao_id AND c.status = 'ATIVA'
                 CROSS JOIN LATERAL (SELECT fn_valor_recebido_parcela(p.id) AS recebido) x
                 WHERE x.recebido < p.valor),
            proxima AS (SELECT min(prevista) AS data FROM aberta WHERE prevista >= :hoje)
            SELECT (SELECT COALESCE(SUM(saldo), 0) FROM aberta) AS "totalAReceber",
                   (SELECT COALESCE(SUM(saldo), 0) FROM aberta WHERE prevista < :hoje) AS "valorAtrasado",
                   (SELECT count(*) FROM aberta WHERE prevista < :hoje) AS "parcelasAtrasadas",
                   (SELECT data FROM proxima) AS "proximaData",
                   (SELECT COALESCE(SUM(saldo), 0) FROM aberta WHERE prevista = (SELECT data FROM proxima))
                       AS "valorProximaData"
            """)
    ResumoDaCarteira resumir(@Param("hoje") LocalDate hoje);

    interface ParcelaDaCarteira {
        Long getParcelaId();

        Long getComissaoId();

        Long getVendaId();

        Long getClienteId();

        String getClienteNome();

        String getProdutoNome();

        Integer getNumero();

        Integer getTotalParcelas();

        Boolean getMensal();

        LocalDate getDataPrevista();

        BigDecimal getValor();

        BigDecimal getValorRecebido();
    }

    interface TotaisDaCarteira {
        BigDecimal getValor();

        BigDecimal getValorRecebido();
    }

    interface ResumoDaCarteira {
        BigDecimal getTotalAReceber();

        BigDecimal getValorAtrasado();

        Long getParcelasAtrasadas();

        LocalDate getProximaData();

        BigDecimal getValorProximaData();
    }

    /** Status atual da comissao da parcela, lido do banco (nao do cache da sessao). */
    @Query("select p.comissao.status from ParcelaComissao p where p.id = :parcelaId")
    Optional<StatusComissao> findStatusComissao(@Param("parcelaId") Long parcelaId);
}
