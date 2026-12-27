package br.com.recurring_Genx.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Venda;
import br.com.recurring_Genx.domain.enums.StatusVenda;

/**
 * Consultas trazem cliente e produto (LAZY na entidade). A negociacao nao e
 * carregada: o resultado usa so o id, que o proxy fornece sem consultar o banco.
 */
public interface VendaRepository extends JpaRepository<Venda, Long> {

    @Query("select v from Venda v join fetch v.cliente join fetch v.produto where v.id = :id")
    Optional<Venda> findComRelacionamentosById(@Param("id") Long id);

    @Query("""
            select v from Venda v join fetch v.cliente join fetch v.produto
             where v.negociacao.id = :negociacaoId
             order by v.id
            """)
    List<Venda> findByNegociacaoComRelacionamentos(@Param("negociacaoId") Long negociacaoId);

    /**
     * Filtros opcionais (nulo = sem filtro); periodo sobre a data da venda, limites inclusivos.
     * O cast nas datas e necessario: o driver envia data nula sem tipo, e o PostgreSQL
     * nao consegue inferi-lo em {@code ? is null}.
     */
    @EntityGraph(attributePaths = { "cliente", "produto" })
    @Query("""
            select v from Venda v
             where (:clienteId is null or v.cliente.id = :clienteId)
               and (:produtoId is null or v.produto.id = :produtoId)
               and (:negociacaoId is null or v.negociacao.id = :negociacaoId)
               and (:status is null or v.status = :status)
               and (cast(:dataVendaDe as LocalDate) is null or v.dataVenda >= :dataVendaDe)
               and (cast(:dataVendaAte as LocalDate) is null or v.dataVenda <= :dataVendaAte)
            """)
    Page<Venda> pesquisar(@Param("clienteId") Long clienteId, @Param("produtoId") Long produtoId,
            @Param("negociacaoId") Long negociacaoId, @Param("status") StatusVenda status,
            @Param("dataVendaDe") LocalDate dataVendaDe, @Param("dataVendaAte") LocalDate dataVendaAte,
            Pageable pageable);

    boolean existsByProdutoId(Long produtoId);
}
