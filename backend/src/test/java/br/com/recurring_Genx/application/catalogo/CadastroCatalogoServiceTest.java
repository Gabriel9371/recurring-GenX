package br.com.recurring_Genx.application.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.venda.CriarVendaCommand;
import br.com.recurring_Genx.application.venda.FecharVendaCommand;
import br.com.recurring_Genx.application.venda.VendaService;
import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.ModeloCobranca;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

class CadastroCatalogoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-03-10");

    @Autowired
    private CadastroCatalogoService service;

    @Autowired
    private CatalogoService consulta;

    @Autowired
    private VendaService vendas;

    private Long novaCategoria() {
        return service.criarCategoria(new CategoriaCommand("Categoria " + UUID.randomUUID(), null)).id();
    }

    private static ProdutoCommand produto(Long categoria, Long pai, ModeloCobranca modelo, String unico,
            String mensalidade) {
        return new ProdutoCommand(categoria, pai, "  Produto  ", " ", modelo, decimal(unico), null,
                decimal(mensalidade));
    }

    private static RegraComissaoCommand percentual(String percentual, int parcelas, String inicio, String fim) {
        return new RegraComissaoCommand("Padrao", null, BaseCalculoComissao.MENSALIDADE,
                TipoCalculoComissao.PERCENTUAL, decimal(percentual), null, parcelas, LocalDate.parse(inicio),
                fim == null ? null : LocalDate.parse(fim), false);
    }

    private static BigDecimal decimal(String valor) {
        return valor == null ? null : new BigDecimal(valor);
    }

    private static void recusa(ThrowingCallable operacao, String trecho) {
        assertThatThrownBy(operacao).isInstanceOf(RegraNegocioException.class).hasMessageContaining(trecho);
    }

    private void fecharVenda(Long produto) {
        Long venda = vendas.criar(new CriarVendaCommand(novoCliente(), produto, null, null, null,
                new BigDecimal("100.00"), null)).id();
        vendas.fechar(new FecharVendaCommand(venda, DIA, DIA));
    }

    @Test
    void cadastraEEditaProdutoNormalizandoTextos() {
        Long categoria = novaCategoria();
        ProdutoResult criado = service.criarProduto(produto(categoria, null, ModeloCobranca.UNICA, "1000.00", null));

        assertThat(criado.nome()).isEqualTo("Produto");
        assertThat(criado.descricao()).isNull();
        assertThat(criado.ativo()).isTrue();
        assertThat(consulta.buscarProduto(criado.id())).isEqualTo(criado);

        ProdutoResult editado = service.atualizarProduto(criado.id(),
                produto(categoria, null, ModeloCobranca.RECORRENTE, null, "50.00"));
        assertThat(editado.modeloCobranca()).isEqualTo(ModeloCobranca.RECORRENTE);
        assertThat(editado.precoPadraoUnico()).isNull();
        assertThat(editado.precoPadraoMensalidade()).isEqualByComparingTo("50.00");
    }

    @Test
    void precoForaDoModeloERecusadoPeloBanco() {
        Long categoria = novaCategoria();
        assertThatThrownBy(() -> service.criarProduto(
                produto(categoria, null, ModeloCobranca.UNICA, null, "50.00")))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_produto_precos_modelo"));
    }

    @Test
    void categoriaInativaPodeSerMantidaMasNaoEscolhida() {
        Long categoria = novaCategoria();
        Long produto = service.criarProduto(produto(categoria, null, ModeloCobranca.UNICA, null, null)).id();
        service.definirCategoriaAtiva(categoria, false);

        assertThat(service.atualizarProduto(produto, produto(categoria, null, ModeloCobranca.UNICA, "10.00", null))
                .precoPadraoUnico()).isEqualByComparingTo("10.00");
        recusa(() -> service.criarProduto(produto(categoria, null, ModeloCobranca.UNICA, null, null)), "inativa");
    }

    @Test
    void recusaCicloNaHierarquia() {
        Long categoria = novaCategoria();
        Long avo = service.criarProduto(produto(categoria, null, ModeloCobranca.UNICA, null, null)).id();
        Long pai = service.criarProduto(produto(categoria, avo, ModeloCobranca.UNICA, null, null)).id();
        Long filho = service.criarProduto(produto(categoria, pai, ModeloCobranca.UNICA, null, null)).id();

        recusa(() -> service.atualizarProduto(avo, produto(categoria, filho, ModeloCobranca.UNICA, null, null)),
                "fazer parte");
        recusa(() -> service.atualizarProduto(avo, produto(categoria, avo, ModeloCobranca.UNICA, null, null)),
                "fazer parte");
    }

    @Test
    void modeloNaoMudaComVendasOuRegraIncompativel() {
        Long categoria = novaCategoria();
        ProdutoCommand recorrente = produto(categoria, null, ModeloCobranca.RECORRENTE, null, null);
        ProdutoCommand unica = produto(categoria, null, ModeloCobranca.UNICA, null, null);

        Long comRegra = service.criarProduto(recorrente).id();
        service.criarRegra(comRegra, percentual("10", 1, "2026-01-01", null));
        recusa(() -> service.atualizarProduto(comRegra, unica), "regras de comissao");
        // MENSALIDADE continua valendo em INICIAL_RECORRENTE.
        assertThat(service.atualizarProduto(comRegra,
                produto(categoria, null, ModeloCobranca.INICIAL_RECORRENTE, null, null)).modeloCobranca())
                .isEqualTo(ModeloCobranca.INICIAL_RECORRENTE);

        Long comVenda = service.criarProduto(recorrente).id();
        vendaEmNegociacao(novoCliente(), comVenda, null, null, "10.00");
        recusa(() -> service.atualizarProduto(comVenda, unica), "vendas");
    }

    @Test
    void regraNaoUsadaPodeMudarEAsVigenciasNaoSeSobrepoem() {
        Long produto = novoProduto("RECORRENTE");
        RegraComissaoResult regra = service.criarRegra(produto, percentual("10", 1, "2026-01-01", null));
        assertThat(regra.usada()).isFalse();
        assertThatThrownBy(() -> service.criarRegra(produto, percentual("20", 1, "2026-07-01", null)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ex_regra_comissao_vigencia"));

        assertThat(service.atualizarRegra(regra.id(), percentual("15", 3, "2026-01-01", "2026-06-30"))
                .quantidadeParcelas()).isEqualTo(3);
        RegraComissaoResult nova = service.criarRegra(produto, percentual("20", 1, "2026-07-01", null));
        assertThat(consulta.listarRegras(produto)).extracting(RegraComissaoResult::id)
                .containsExactly(nova.id(), regra.id());

        service.definirRegraAtiva(nova.id(), false);
        service.atualizarRegra(regra.id(), percentual("15", 3, "2026-01-01", null));
        assertThatThrownBy(() -> service.definirRegraAtiva(nova.id(), true))
                .isInstanceOf(ViolacaoIntegridadeException.class);
    }

    @Test
    void regraUsadaSoAceitaNomeDescricaoEFimDaVigencia() {
        Long produto = novoProduto("RECORRENTE");
        Long regra = service.criarRegra(produto, percentual("10", 1, "2026-01-01", null)).id();
        fecharVenda(produto);

        assertThat(consulta.listarRegras(produto)).singleElement()
                .satisfies(r -> assertThat(r.usada()).isTrue());
        recusa(() -> service.atualizarRegra(regra, percentual("11", 1, "2026-01-01", null)), "ja gerou comissao");
        recusa(() -> service.atualizarRegra(regra, percentual("10", 2, "2026-01-01", null)), "ja gerou comissao");
        recusa(() -> service.atualizarRegra(regra, percentual("10", 1, "2026-01-01", "2026-03-09")), "10/03/2026");

        RegraComissaoResult encerrada = service.atualizarRegra(regra,
                percentual("10.00", 1, "2026-01-01", "2026-03-10"));
        assertThat(encerrada.vigenciaFim()).isEqualTo(DIA);
        assertThat(encerrada.usada()).isTrue();
        service.criarRegra(produto, percentual("12", 1, "2026-03-11", null));
    }

    @Test
    void baseEParametrosDaRegraPrecisamSerCoerentes() {
        Long produto = novoProduto("UNICA");
        recusa(() -> service.criarRegra(produto, percentual("10", 1, "2026-01-01", null)), "base de calculo");
        assertThatThrownBy(() -> service.criarRegra(produto, new RegraComissaoCommand("Fixa", null,
                BaseCalculoComissao.VALOR_UNICO, TipoCalculoComissao.VALOR_FIXO, BigDecimal.TEN, null, 1,
                INICIO_2026, null, false)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_regra_comissao_parametros"));
    }
}
