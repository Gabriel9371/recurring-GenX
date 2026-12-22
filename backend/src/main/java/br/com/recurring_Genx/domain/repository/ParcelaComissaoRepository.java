package br.com.recurring_Genx.domain.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.recurring_Genx.domain.entity.ParcelaComissao;

public interface ParcelaComissaoRepository extends JpaRepository<ParcelaComissao, Long> {

    List<ParcelaComissao> findByComissaoIdOrderByNumeroAsc(Long comissaoId);
}
