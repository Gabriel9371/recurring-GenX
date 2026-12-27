package br.com.recurring_Genx.domain.repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Comissao;
import br.com.recurring_Genx.domain.enums.StatusComissao;

/** Venda e regra da comissao sao lidas so pelo id (proxy LAZY, sem consulta extra). */
public interface ComissaoRepository extends JpaRepository<Comissao, Long> {

    /** Comissao do fechamento da venda (as mensais tem competencia). */
    Optional<Comissao> findByVendaIdAndCompetenciaIsNull(Long vendaId);

    boolean existsByVendaIdAndCompetenciaIsNull(Long vendaId);

    /** Competencias ja geradas, inclusive canceladas: um mes cancelado nao e gerado de novo. */
    @Query("select c.competencia from Comissao c where c.venda.id = :vendaId and c.competencia is not null")
    Set<LocalDate> findCompetencias(@Param("vendaId") Long vendaId);

    boolean existsByVendaIdAndStatus(Long vendaId, StatusComissao status);

    boolean existsByRegraComissaoId(Long regraComissaoId);

    /** Ids das regras do produto que ja geraram alguma comissao (mesmo cancelada). */
    @Query("select distinct c.regraComissao.id from Comissao c where c.regraComissao.produto.id = :produtoId")
    Set<Long> findRegrasUsadasDoProduto(@Param("produtoId") Long produtoId);

    /** Data da venda mais recente entre as comissoes geradas pela regra. */
    @Query("select max(c.venda.dataVenda) from Comissao c where c.regraComissao.id = :regraId")
    Optional<LocalDate> findUltimaDataVendaPorRegra(@Param("regraId") Long regraId);
}
