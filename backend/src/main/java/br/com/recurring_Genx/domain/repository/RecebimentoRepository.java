package br.com.recurring_Genx.domain.repository;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Recebimento;

/**
 * Recebimentos sao append-only: so ha consultas e insercao. As consultas trazem a
 * parcela (LAZY) para o resultado; a comissao e lida so pelo id.
 */
public interface RecebimentoRepository extends JpaRepository<Recebimento, Long> {

    @Query("select r from Recebimento r join fetch r.parcelaComissao where r.id = :id")
    Optional<Recebimento> findComParcelaById(@Param("id") Long id);

    @Query("""
            select r from Recebimento r join fetch r.parcelaComissao p
             where p.id = :parcelaId
             order by r.dataRecebimento, r.id
            """)
    List<Recebimento> findByParcela(@Param("parcelaId") Long parcelaId);

    @Query("""
            select r from Recebimento r join fetch r.parcelaComissao p
             where p.comissao.id = :comissaoId
             order by p.numero, r.dataRecebimento, r.id
            """)
    List<Recebimento> findByComissao(@Param("comissaoId") Long comissaoId);

    /**
     * Carrega o recebimento com {@code SELECT ... FOR UPDATE}, o mesmo lock que
     * {@code tg_estorno_recebimento_validar} obtem antes de somar os estornos.
     * Serializa estornos do mesmo recebimento. (Ver {@code ParcelaComissaoRepository}
     * sobre o uso de consulta nativa.)
     */
    @Query(value = "SELECT * FROM recebimento WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Recebimento> findByIdParaEstorno(@Param("id") Long id);

    @Query("select coalesce(sum(r.valor), 0) from Recebimento r where r.parcelaComissao.id = :parcelaId")
    BigDecimal somarPorParcela(@Param("parcelaId") Long parcelaId);

    /** Recebido no periodo (limites inclusivos), descontados os estornos desses recebimentos. */
    @Query(value = """
            SELECT COALESCE(SUM(r.valor - COALESCE(
                       (SELECT SUM(e.valor) FROM estorno_recebimento e WHERE e.recebimento_id = r.id), 0)), 0)
              FROM recebimento r
             WHERE r.data_recebimento BETWEEN :de AND :ate
            """, nativeQuery = true)
    BigDecimal somarLiquidoNoPeriodo(@Param("de") LocalDate de, @Param("ate") LocalDate ate);
}
