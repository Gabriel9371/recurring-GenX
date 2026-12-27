package br.com.recurring_Genx.domain.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Contrato;
import br.com.recurring_Genx.domain.entity.RegraComissao;
import br.com.recurring_Genx.domain.enums.StatusContrato;

/** Consultas trazem venda, cliente e produto (LAZY) para montar o resultado sem N+1. */
public interface ContratoRepository extends JpaRepository<Contrato, Long> {

    @Query("""
            select c from Contrato c
              join fetch c.venda v join fetch v.cliente join fetch v.produto
             where c.id = :id
            """)
    Optional<Contrato> findComRelacionamentosById(@Param("id") Long id);

    @Query("""
            select c from Contrato c
              join fetch c.venda v join fetch v.cliente join fetch v.produto
             where v.id = :vendaId
            """)
    Optional<Contrato> findByVendaComRelacionamentos(@Param("vendaId") Long vendaId);

    boolean existsByVendaId(Long vendaId);

    /** Mensalidade dos contratos ATIVOS com a regra mensal que vale para cada um (nula se nao ha). */
    @Query("""
            select c.valorMensalidade as mensalidade, c.dataInicio as dataInicio, r as regra
              from Contrato c join c.venda v
              left join RegraComissao r on r.produto = v.produto and r.recorrente = true and r.ativo = true
                   and r.vigenciaInicio <= v.dataVenda and (r.vigenciaFim is null or r.vigenciaFim >= v.dataVenda)
             where c.status = br.com.recurring_Genx.domain.enums.StatusContrato.ATIVO
            """)
    List<MensalidadeAtiva> findMensalidadesAtivas();

    interface MensalidadeAtiva {
        BigDecimal getMensalidade();

        LocalDate getDataInicio();

        RegraComissao getRegra();
    }

    @Query("select c.id from Contrato c where c.status = br.com.recurring_Genx.domain.enums.StatusContrato.ATIVO")
    List<Long> findIdsAtivos();

    /**
     * Carrega o contrato com {@code SELECT ... FOR UPDATE}. Toda escrita da aplicacao
     * em contrato passa por aqui: serializa a numeracao das renovacoes e evita que duas
     * alteracoes concorrentes sobrescrevam uma a outra (a entidade nao tem versao e o
     * Hibernate grava todas as colunas). Consulta nativa: no PostgreSQL o
     * {@code PESSIMISTIC_WRITE} do Hibernate gera {@code FOR NO KEY UPDATE}.
     */
    @Query(value = "SELECT * FROM contrato WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Contrato> findByIdParaAtualizacao(@Param("id") Long id);

    /** Filtros opcionais (nulo = sem filtro). */
    @EntityGraph(attributePaths = { "venda", "venda.cliente", "venda.produto" })
    @Query("""
            select c from Contrato c
             where (:clienteId is null or c.venda.cliente.id = :clienteId)
               and (:status is null or c.status = :status)
               and (cast(:dataFimAte as LocalDate) is null or c.dataFim <= :dataFimAte)
            """)
    Page<Contrato> pesquisar(@Param("clienteId") Long clienteId, @Param("status") StatusContrato status,
            @Param("dataFimAte") LocalDate dataFimAte, Pageable pageable);
}
