package br.com.recurring_Genx.domain.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Renovacao;

/** Renovacoes sao append-only: so ha consultas e insercao. O contrato e lido so pelo id. */
public interface RenovacaoRepository extends JpaRepository<Renovacao, Long> {

    List<Renovacao> findByContratoIdOrderByNumeroAsc(Long contratoId);

    /** Maior numero ja usado no contrato (0 se nenhum). Chame com o contrato travado. */
    @Query("select coalesce(max(r.numero), 0) from Renovacao r where r.contrato.id = :contratoId")
    int findUltimoNumero(@Param("contratoId") Long contratoId);
}
