package br.com.recurring_Genx.infrastructure.persistence;

import org.springframework.dao.DataAccessException;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;

/**
 * Executa escritas em contrato com o contexto que {@code tg_contrato_historico} le
 * para preencher o historico: {@code app.motivo} e {@code app.renovacao_id}.
 *
 * <p>Ordem: (1) flush das pendencias anteriores, que nao devem herdar o contexto;
 * (2) {@code set_config(..., true)}, local a transacao; (3) as alteracoes; (4) flush,
 * para o UPDATE/INSERT rodar com o contexto definido; (5) limpeza, para que nenhuma
 * escrita posterior da mesma transacao herde motivo ou renovacao. Em caso de falha a
 * limpeza tambem e tentada; se a transacao ja estiver abortada pelo banco ela nao e
 * possivel, mas o rollback descarta as configuracoes locais.
 *
 * <p>As alteracoes na entidade devem ser feitas DENTRO do {@code Runnable}: consultas
 * nativas disparam auto-flush no Hibernate, e uma alteracao feita antes seria gravada
 * sem o contexto. Os triggers tratam string vazia como ausencia de valor.
 *
 * <p>E um {@code @Component}, e nao um {@code @Repository}: a traducao automatica do
 * {@code @Repository} converteria tambem as excecoes de negocio lancadas pelas
 * alteracoes. Aqui so as falhas do JPA do proprio componente (flush e set_config) sao
 * traduzidas para {@link DataAccessException}; o resto passa intacto.
 */
@Component
public class ContextoHistoricoContrato {

    private static final HibernateJpaDialect TRADUTOR_JPA = new HibernateJpaDialect();

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(propagation = Propagation.MANDATORY)
    public void executar(String motivo, Long renovacaoId, Runnable alteracoes) {
        persistir(entityManager::flush);
        definir(motivo, renovacaoId);
        try {
            alteracoes.run();
            persistir(entityManager::flush);
        } catch (RuntimeException falha) {
            try {
                limpar();
            } catch (RuntimeException falhaAoLimpar) {
                falha.addSuppressed(falhaAoLimpar);
            }
            throw falha;
        }
        limpar();
    }

    private void limpar() {
        definir(null, null);
    }

    private void definir(String motivo, Long renovacaoId) {
        configurar("app.motivo", motivo == null ? "" : motivo);
        configurar("app.renovacao_id", renovacaoId == null ? "" : renovacaoId.toString());
    }

    private void configurar(String nome, String valor) {
        persistir(() -> entityManager.createNativeQuery("SELECT set_config(:nome, :valor, true)")
                .setParameter("nome", nome)
                .setParameter("valor", valor)
                .getSingleResult());
    }

    private static void persistir(Runnable operacaoJpa) {
        try {
            operacaoJpa.run();
        } catch (PersistenceException e) {
            DataAccessException traduzida = TRADUTOR_JPA.translateExceptionIfPossible(e);
            throw traduzida != null ? traduzida : e;
        }
    }
}
