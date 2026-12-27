package br.com.recurring_Genx.domain.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.recurring_Genx.domain.entity.Produto;

/**
 * Consultas de produto ja trazem categoria e produto pai (JOIN FETCH), que sao
 * LAZY na entidade, para que a conversao em resultado nao dispare consultas extras.
 */
public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    @Query("""
            select p from Produto p
              join fetch p.categoria
              left join fetch p.produtoPai
             where p.ativo = true
             order by lower(p.nome), p.id
            """)
    List<Produto> findAtivosComRelacionamentos();

    @Query("""
            select p from Produto p
              join fetch p.categoria
              left join fetch p.produtoPai
             order by lower(p.nome), p.id
            """)
    List<Produto> findTodosComRelacionamentos();

    @Query("""
            select p from Produto p
              join fetch p.categoria
              left join fetch p.produtoPai
             where p.id = :id
            """)
    Optional<Produto> findComRelacionamentosById(@Param("id") Long id);
}
