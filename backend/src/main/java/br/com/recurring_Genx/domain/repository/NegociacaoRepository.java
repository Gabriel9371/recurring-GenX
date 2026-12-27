package br.com.recurring_Genx.domain.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Negociacao;

/** Consultas trazem o cliente (LAZY na entidade) para montar o resultado sem N+1. */
public interface NegociacaoRepository extends JpaRepository<Negociacao, Long> {

    @Query("select n from Negociacao n join fetch n.cliente where n.id = :id")
    Optional<Negociacao> findComClienteById(@Param("id") Long id);

    /**
     * Filtros opcionais (nulo = sem filtro). {@code padraoTitulo} ja vem em minusculas,
     * com '%' nas pontas e curingas do usuario escapados com '!'.
     */
    @EntityGraph(attributePaths = "cliente")
    @Query("""
            select n from Negociacao n
             where (:clienteId is null or n.cliente.id = :clienteId)
               and (:padraoTitulo is null or lower(n.titulo) like :padraoTitulo escape '!')
            """)
    Page<Negociacao> pesquisar(@Param("clienteId") Long clienteId, @Param("padraoTitulo") String padraoTitulo,
            Pageable pageable);
}
