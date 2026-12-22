package br.com.recurring_Genx.infrastructure.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Antecipa a conferencia de parcelas x comissao, que as migrations deixam para o
 * COMMIT ({@code tg_comissao_verificar_parcelas} e
 * {@code tg_parcela_comissao_verificar_parcelas}, DEFERRABLE INITIALLY DEFERRED).
 *
 * <p>{@code SET CONSTRAINTS ... IMMEDIATE} executa na hora as verificacoes pendentes
 * da transacao; em seguida o modo volta a DEFERRED, preservando o comportamento das
 * migrations para o restante da transacao. Assim a violacao surge dentro do service,
 * onde pode ser traduzida, e nao no commit. {@code @Repository} habilita a traducao
 * para {@code DataAccessException}.
 */
@Repository
public class VerificacaoParcelasComissao {

    private static final String RESTRICOES = "tg_comissao_verificar_parcelas, tg_parcela_comissao_verificar_parcelas";

    @PersistenceContext
    private EntityManager entityManager;

    /** Exige transacao em andamento: fora dela nao ha nada pendente para verificar. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void verificarAgora() {
        entityManager.flush();
        entityManager.createNativeQuery("SET CONSTRAINTS " + RESTRICOES + " IMMEDIATE").executeUpdate();
        entityManager.createNativeQuery("SET CONSTRAINTS " + RESTRICOES + " DEFERRED").executeUpdate();
    }
}
