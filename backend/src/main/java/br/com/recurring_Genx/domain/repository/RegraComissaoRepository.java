package br.com.recurring_Genx.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.RegraComissao;

public interface RegraComissaoRepository extends JpaRepository<RegraComissao, Long> {

    /**
     * Regra ativa do fechamento ({@code recorrente = false}) ou mensal do produto, vigente na
     * data (limites inclusivos, fim nulo = sem fim).
     * Ha no maximo uma, garantida por {@code ex_regra_comissao_vigencia}.
     */
    @Query("""
            select r from RegraComissao r
             where r.produto.id = :produtoId
               and r.recorrente = :recorrente
               and r.ativo = true
               and r.vigenciaInicio <= :data
               and (r.vigenciaFim is null or r.vigenciaFim >= :data)
            """)
    Optional<RegraComissao> findVigente(@Param("produtoId") Long produtoId, @Param("data") LocalDate data,
            @Param("recorrente") boolean recorrente);

    /** Todas as regras do produto, da vigencia mais recente para a mais antiga. */
    List<RegraComissao> findByProdutoIdOrderByVigenciaInicioDescIdDesc(Long produtoId);
}
