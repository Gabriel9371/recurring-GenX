package br.com.recurring_Genx.domain.repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Estorno;

/** Estornos sao append-only: so ha consultas e insercao. O recebimento e lido so pelo id. */
public interface EstornoRepository extends JpaRepository<Estorno, Long> {

    List<Estorno> findByRecebimentoIdOrderByIdAsc(Long recebimentoId);

    @Query("select coalesce(sum(e.valor), 0) from Estorno e where e.recebimento.id = :recebimentoId")
    BigDecimal somarPorRecebimento(@Param("recebimentoId") Long recebimentoId);

    @Query("select coalesce(sum(e.valor), 0) from Estorno e where e.recebimento.parcelaComissao.id = :parcelaId")
    BigDecimal somarPorParcela(@Param("parcelaId") Long parcelaId);

    /** Total estornado de cada recebimento informado, numa unica consulta (evita N+1 nas listas). */
    @Query("""
            select e.recebimento.id as recebimentoId, sum(e.valor) as total
              from Estorno e
             where e.recebimento.id in :recebimentoIds
             group by e.recebimento.id
            """)
    List<TotalEstornado> somarPorRecebimentos(@Param("recebimentoIds") Collection<Long> recebimentoIds);

    interface TotalEstornado {
        Long getRecebimentoId();

        BigDecimal getTotal();
    }
}
