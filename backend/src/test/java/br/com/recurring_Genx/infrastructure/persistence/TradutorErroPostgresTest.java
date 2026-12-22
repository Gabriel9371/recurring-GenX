package br.com.recurring_Genx.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import br.com.recurring_Genx.IntegracaoPostgresTest;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;

/** Provoca cada tipo de violacao no PostgreSQL real e confere a traducao. */
class TradutorErroPostgresTest extends IntegracaoPostgresTest {

    @Autowired
    private TradutorErroPostgres tradutor;

    private RuntimeException traduzir(Runnable operacao) {
        DataAccessException erro = catchThrowableOfType(DataAccessException.class, operacao::run);
        assertThat(erro).as("a operacao deveria falhar no banco").isNotNull();
        return tradutor.traduzir(erro);
    }

    private ViolacaoIntegridadeException violacao(Runnable operacao) {
        RuntimeException traduzida = traduzir(operacao);
        assertThat(traduzida).isInstanceOf(ViolacaoIntegridadeException.class);
        ViolacaoIntegridadeException v = (ViolacaoIntegridadeException) traduzida;
        assertThat(v.getCause()).as("causa original preservada").isInstanceOf(DataAccessException.class);
        assertThat(v.getMessage()).doesNotContain("INSERT", "UPDATE", "DELETE", "violates", "constraint", "relation", "ERROR");
        return v;
    }

    @Test
    void unicidadeEmIndiceUnicoInformaONomeDoIndice() {
        inserirCategoria("Software", true);

        var v = violacao(() -> inserirCategoria("SOFTWARE", true));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.UNICIDADE);
        assertThat(v.getRestricao()).isEqualTo("uk_categoria_nome");
        assertThat(v.getMessage()).isEqualTo("Ja existe uma categoria com este nome.");
    }

    @Test
    void chaveEstrangeiraInexistente() {
        var v = violacao(() -> inserirProduto(999_999L, null, "Orfao", "UNICA", true));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.REFERENCIA);
        assertThat(v.getRestricao()).isEqualTo("fk_produto_categoria");
    }

    @Test
    void exclusaoDeRegistroReferenciado() {
        Long categoria = inserirCategoria("Software", true);
        inserirProduto(categoria, null, "ERP", "UNICA", true);

        var v = violacao(() -> jdbc.update("DELETE FROM categoria WHERE id = ?", categoria));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.REFERENCIA);
        assertThat(v.getRestricao()).isEqualTo("fk_produto_categoria");
    }

    @Test
    void checkConstraint() {
        Long categoria = inserirCategoria("Software", true);

        var v = violacao(() -> jdbc.update("""
                INSERT INTO produto (categoria_id, nome, modelo_cobranca, preco_padrao_mensalidade)
                VALUES (?, 'ERP', 'UNICA', 100)
                """, categoria));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(v.getRestricao()).isEqualTo("ck_produto_precos_modelo");
    }

    @Test
    void campoObrigatorio() {
        var v = violacao(() -> jdbc.update("INSERT INTO categoria (nome) VALUES (NULL)"));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.OBRIGATORIO);
        assertThat(v.getRestricao()).isNull();
        assertThat(v.getMessage()).isEqualTo("Campo obrigatorio nao informado.");
    }

    @Test
    void vigenciasSobrepostasNaExclusionConstraint() {
        Long categoria = inserirCategoria("Software", true);
        Long produto = inserirProduto(categoria, null, "ERP", "RECORRENTE", true);
        inserirRegraMensalidade(produto, "Padrao", "2026-01-01", null, true);

        var v = violacao(() -> inserirRegraMensalidade(produto, "Nova", "2026-06-01", "2026-12-31", true));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.CONFLITO);
        assertThat(v.getRestricao()).isEqualTo("ex_regra_comissao_vigencia");
    }

    @Test
    void validacaoDeTriggerSemConstraintUsaMensagemGenerica() {
        Long categoria = inserirCategoria("Software", true);
        Long a = inserirProduto(categoria, null, "A", "UNICA", true);
        Long b = inserirProduto(categoria, a, "B", "UNICA", true);

        var v = violacao(() -> jdbc.update("UPDATE produto SET produto_pai_id = ? WHERE id = ?", b, a));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(v.getRestricao()).isNull();
        assertThat(v.getMessage()).isEqualTo("Os dados informados violam uma regra de integridade.")
                .doesNotContain(String.valueOf(a));
    }

    @Test
    void operacaoBloqueadaPorTriggerDePreservacao() {
        var v = violacao(() -> jdbc.execute("TRUNCATE venda CASCADE"));

        assertThat(v.getTipo()).isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(v.getRestricao()).isNull();
    }

    @Test
    void erroQueNaoEhDeIntegridadeEhDevolvidoSemTraducao() {
        DataAccessException erro = catchThrowableOfType(DataAccessException.class,
                () -> jdbc.queryForObject("SELECT * FROM tabela_inexistente", Integer.class));

        assertThat(tradutor.traduzir(erro)).isSameAs(erro);
    }
}
