package br.com.recurring_Genx.application.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import br.com.recurring_Genx.IntegracaoPostgresTest;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.ModeloCobranca;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/**
 * Os testes rodam fora de transacao: se o service devolvesse algo dependente de
 * proxy LAZY, a leitura dos Results aqui falharia.
 */
class CatalogoServiceTest extends IntegracaoPostgresTest {

    @Autowired
    private CatalogoService service;

    private Long software;
    private Long erp;
    private Long moduloFiscal;
    private Long legado;

    @BeforeEach
    void popularCatalogo() {
        software = inserirCategoria("Software", true);
        inserirCategoria("Hardware", true);
        Long antiga = inserirCategoria("Antiga", false);

        erp = inserirProduto(software, null, "ERP", "RECORRENTE", true);
        moduloFiscal = inserirProduto(software, erp, "Modulo Fiscal", "RECORRENTE", true);
        legado = inserirProduto(antiga, null, "Legado", "UNICA", false);
    }

    @Test
    void listaApenasCategoriasAtivasPorNome() {
        assertThat(service.listarCategoriasAtivas())
                .extracting(CategoriaResult::nome)
                .containsExactly("Hardware", "Software");
    }

    @Test
    void listaApenasProdutosAtivosComCategoriaEPaiResolvidos() {
        var produtos = service.listarProdutosAtivos();

        assertThat(produtos).extracting(ProdutoResult::nome).containsExactly("ERP", "Modulo Fiscal");
        ProdutoResult modulo = produtos.get(1);
        assertThat(modulo.categoriaId()).isEqualTo(software);
        assertThat(modulo.categoriaNome()).isEqualTo("Software");
        assertThat(modulo.produtoPaiId()).isEqualTo(erp);
        assertThat(modulo.produtoPaiNome()).isEqualTo("ERP");
        assertThat(modulo.modeloCobranca()).isEqualTo(ModeloCobranca.RECORRENTE);
        assertThat(produtos.get(0).produtoPaiId()).isNull();
    }

    @Test
    void consultaProdutoPorIdIncluindoInativo() {
        ProdutoResult produto = service.buscarProduto(legado);

        assertThat(produto.nome()).isEqualTo("Legado");
        assertThat(produto.ativo()).isFalse();
        assertThat(produto.categoriaNome()).isEqualTo("Antiga");

        assertThatThrownBy(() -> service.buscarProduto(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void consultaRegraVigentePorProdutoEData() {
        Long primeiroSemestre = inserirRegraMensalidade(erp, "Padrao", "2026-01-01", "2026-06-30", true);
        Long apartirDeJulho = inserirRegraMensalidade(erp, "Padrao", "2026-07-01", null, true);
        inserirRegraMensalidade(erp, "Rascunho", "2025-01-01", null, false);
        inserirRegraMensalidade(moduloFiscal, "Modulo", "2020-01-01", null, true);

        assertThat(service.buscarRegraVigente(erp, LocalDate.parse("2025-12-31"))).isEmpty();
        assertThat(service.buscarRegraVigente(erp, LocalDate.parse("2026-01-01")))
                .get().extracting(RegraComissaoResult::id).isEqualTo(primeiroSemestre);
        assertThat(service.buscarRegraVigente(erp, LocalDate.parse("2026-06-30")))
                .get().extracting(RegraComissaoResult::id).isEqualTo(primeiroSemestre);
        assertThat(service.buscarRegraVigente(erp, LocalDate.parse("2026-07-01")))
                .get().extracting(RegraComissaoResult::id).isEqualTo(apartirDeJulho);
        assertThat(service.buscarRegraVigente(erp, LocalDate.parse("2099-01-01")))
                .get().extracting(RegraComissaoResult::id).isEqualTo(apartirDeJulho);

        RegraComissaoResult regra = service.buscarRegraVigente(erp, LocalDate.parse("2026-03-15")).orElseThrow();
        assertThat(regra.produtoId()).isEqualTo(erp);
        assertThat(regra.baseCalculo()).isEqualTo(BaseCalculoComissao.MENSALIDADE);
        assertThat(regra.tipoCalculo()).isEqualTo(TipoCalculoComissao.PERCENTUAL);
        assertThat(regra.percentual()).isEqualByComparingTo("10");
        assertThat(regra.vigenciaFim()).isEqualTo(LocalDate.parse("2026-06-30"));
    }

    @Test
    void produtoSemRegraDevolveVazioEProdutoInexistenteLancaErro() {
        assertThat(service.buscarRegraVigente(legado, LocalDate.parse("2026-01-01"))).isEmpty();
        assertThatThrownBy(() -> service.buscarRegraVigente(999_999L, LocalDate.parse("2026-01-01")))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
