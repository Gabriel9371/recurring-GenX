package br.com.recurring_Genx.domain.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.recurring_Genx.domain.entity.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByDocumento(String documento);

    /** Busca parcial sem diferenciar maiusculas; '%' e '_' do termo sao escapados pelo Spring Data. */
    Page<Cliente> findByNomeContainingIgnoreCase(String nome, Pageable pageable);

    /** Como a busca por nome, aceitando tambem parte do documento (sem mascara). */
    Page<Cliente> findByNomeContainingIgnoreCaseOrDocumentoContaining(String nome, String documento,
            Pageable pageable);
}
