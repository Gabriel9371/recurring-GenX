package br.com.recurring_Genx.domain.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.recurring_Genx.domain.entity.Comissao;
import br.com.recurring_Genx.domain.enums.StatusComissao;

/** Venda e regra da comissao sao lidas so pelo id (proxy LAZY, sem consulta extra). */
public interface ComissaoRepository extends JpaRepository<Comissao, Long> {

    Optional<Comissao> findByVendaId(Long vendaId);

    boolean existsByVendaId(Long vendaId);

    boolean existsByVendaIdAndStatus(Long vendaId, StatusComissao status);
}
