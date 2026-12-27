package br.com.recurring_Genx.domain.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.recurring_Genx.domain.entity.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findByAtivoTrueOrderByNomeAsc();

    List<Categoria> findAllByOrderByNomeAsc();
}
