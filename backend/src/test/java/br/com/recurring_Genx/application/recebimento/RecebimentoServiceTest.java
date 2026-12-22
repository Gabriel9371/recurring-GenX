package br.com.recurring_Genx.application.recebimento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.comissao.CancelarComissaoCommand;
import br.com.recurring_Genx.application.comissao.ComissaoResult;
import br.com.recurring_Genx.application.comissao.ComissaoService;
import br.com.recurring_Genx.application.estorno.EstornoService;
import br.com.recurring_Genx.application.estorno.RegistrarEstornoCommand;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

class RecebimentoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-04-05");

    @Autowired
    private RecebimentoService service;

    @Autowired
    private EstornoService estornoService;

    @Autowired
    private ComissaoService comissaoService;

    @Autowired
    private TradutorErroPostgres tradutor;

    /** Comissao de 100.00 em parcela unica (mensalidade 1000 x 10%). */
    private Long parcelaDeCem() {
        return comissaoFechada("1000.00", "10", 1).parcelas().get(0).id();
    }

    private RecebimentoResult receber(Long parcela, String valor) {
        return service.registrar(new RegistrarRecebimentoCommand(parcela, new BigDecimal(valor), DIA, null));
    }

    private ViolacaoIntegridadeException traduzir(Runnable operacaoNoBanco) {
        DataAccessException erro = catchThrowableOfType(DataAccessException.class, operacaoNoBanco::run);
        assertThat(erro).as("o banco deveria recusar").isNotNull();
        RuntimeException traduzida = tradutor.traduzir(erro);
        assertThat(traduzida).isInstanceOf(ViolacaoIntegridadeException.class);
        return (ViolacaoIntegridadeException) traduzida;
    }

    @Test
    void registraRecebimentoIntegral() {
        Long parcela = parcelaDeCem();

        RecebimentoResult recebimento = service.registrar(new RegistrarRecebimentoCommand(parcela,
                new BigDecimal("100.00"), DIA, "  PIX  "));

        assertThat(recebimento.id()).isNotNull();
        assertThat(recebimento.parcelaComissaoId()).isEqualTo(parcela);
        assertThat(recebimento.parcelaNumero()).isEqualTo(1);
        assertThat(recebimento.valor()).isEqualByComparingTo("100.00");
        assertThat(recebimento.observacao()).isEqualTo("PIX");
        assertThat(recebimento.totalEstornado()).isEqualByComparingTo("0");
        assertThat(recebimento.criadoEm()).isNotNull();
        assertThat(service.buscarPorId(recebimento.id())).isEqualTo(recebimento);

        SituacaoParcelaResult situacao = service.consultarSituacaoParcela(parcela);
        assertThat(situacao.valorParcela()).isEqualByComparingTo("100.00");
        assertThat(situacao.valorRecebidoLiquido()).isEqualByComparingTo("100.00");
        assertThat(situacao.saldoRestante()).isEqualByComparingTo("0");
        assertThat(situacao.situacao()).isEqualTo(SituacaoRecebimentoParcela.QUITADA);
    }

    @Test
    void registraVariosRecebimentosParciaisAteQuitar() {
        Long parcela = parcelaDeCem();
        assertThat(service.consultarSituacaoParcela(parcela).situacao())
                .isEqualTo(SituacaoRecebimentoParcela.EM_ABERTO);

        RecebimentoResult primeiro = receber(parcela, "30.00");
        RecebimentoResult segundo = receber(parcela, "30.50");

        SituacaoParcelaResult parcial = service.consultarSituacaoParcela(parcela);
        assertThat(parcial.totalRecebido()).isEqualByComparingTo("60.50");
        assertThat(parcial.saldoRestante()).isEqualByComparingTo("39.50");
        assertThat(parcial.situacao()).isEqualTo(SituacaoRecebimentoParcela.PARCIALMENTE_RECEBIDA);

        RecebimentoResult terceiro = receber(parcela, "39.50");
        assertThat(service.consultarSituacaoParcela(parcela).situacao())
                .isEqualTo(SituacaoRecebimentoParcela.QUITADA);
        assertThat(service.listarPorParcela(parcela)).extracting(RecebimentoResult::id)
                .containsExactly(primeiro.id(), segundo.id(), terceiro.id());
    }

    @Test
    void recusaRecebimentoAcimaDoSaldoNoServiceENoBanco() {
        Long parcela = parcelaDeCem();
        receber(parcela, "60.00");

        assertThatThrownBy(() -> receber(parcela, "40.01"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("saldo restante");

        // Garantia final: tg_recebimento_validar, sem passar pelo service.
        ViolacaoIntegridadeException erro = traduzir(() -> jdbc.update("""
                INSERT INTO recebimento (parcela_comissao_id, valor, data_recebimento) VALUES (?, 40.01, ?)
                """, parcela, DIA));
        assertThat(erro.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(service.consultarSituacaoParcela(parcela).saldoRestante()).isEqualByComparingTo("40.00");
    }

    @Test
    void estornoDevolveSaldoAParcela() {
        Long parcela = parcelaDeCem();
        RecebimentoResult recebimento = receber(parcela, "100.00");

        estornoService.registrar(new RegistrarEstornoCommand(recebimento.id(), new BigDecimal("40.00"), DIA,
                "valor errado"));

        SituacaoParcelaResult situacao = service.consultarSituacaoParcela(parcela);
        assertThat(situacao.totalRecebido()).isEqualByComparingTo("100.00");
        assertThat(situacao.totalEstornado()).isEqualByComparingTo("40.00");
        assertThat(situacao.valorRecebidoLiquido()).isEqualByComparingTo("60.00");
        assertThat(situacao.saldoRestante()).isEqualByComparingTo("40.00");
        assertThat(situacao.situacao()).isEqualTo(SituacaoRecebimentoParcela.PARCIALMENTE_RECEBIDA);

        RecebimentoResult relido = service.buscarPorId(recebimento.id());
        assertThat(relido.valor()).isEqualByComparingTo("100.00");
        assertThat(relido.totalEstornado()).isEqualByComparingTo("40.00");
        assertThat(relido.valorLiquido()).isEqualByComparingTo("60.00");

        receber(parcela, "40.00");
        assertThat(service.consultarSituacaoParcela(parcela).situacao())
                .isEqualTo(SituacaoRecebimentoParcela.QUITADA);
    }

    @Test
    void listaRecebimentosDaComissaoComTotaisEstornados() {
        ComissaoResult comissao = comissaoFechada("1000.00", "30", 3);
        Long p1 = comissao.parcelas().get(0).id();
        Long p3 = comissao.parcelas().get(2).id();
        RecebimentoResult r3 = receber(p3, "100.00");
        RecebimentoResult r1 = receber(p1, "50.00");
        RecebimentoResult r1b = receber(p1, "50.00");
        estornoService.registrar(new RegistrarEstornoCommand(r1b.id(), new BigDecimal("20.00"), DIA, "erro"));

        var recebimentos = service.listarPorComissao(comissao.id());

        assertThat(recebimentos).extracting(RecebimentoResult::id).containsExactly(r1.id(), r1b.id(), r3.id());
        assertThat(recebimentos).allMatch(r -> r.comissaoId().equals(comissao.id()));
        assertThat(recebimentos.get(1).totalEstornado()).isEqualByComparingTo("20.00");
        assertThat(recebimentos.get(1).valorLiquido()).isEqualByComparingTo("30.00");
        assertThat(recebimentos.get(0).totalEstornado()).isEqualByComparingTo("0");
        assertThat(service.listarPorParcela(comissao.parcelas().get(1).id())).isEmpty();
    }

    @Test
    void recusaRecebimentoEmComissaoCancelada() {
        ComissaoResult comissao = comissaoFechada("1000.00", "10", 1);
        Long parcela = comissao.parcelas().get(0).id();
        comissaoService.cancelar(new CancelarComissaoCommand(comissao.id(), DIA, "venda desfeita"));

        assertThatThrownBy(() -> receber(parcela, "10.00"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("cancelada");

        ViolacaoIntegridadeException erro = traduzir(() -> jdbc.update("""
                INSERT INTO recebimento (parcela_comissao_id, valor, data_recebimento) VALUES (?, 10, ?)
                """, parcela, DIA));
        assertThat(erro.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(service.listarPorParcela(parcela)).isEmpty();
    }

    @Test
    void comissaoComValorRecebidoSoPodeSerCanceladaAposEstornoTotal() {
        ComissaoResult comissao = comissaoFechada("1000.00", "10", 1);
        RecebimentoResult recebimento = receber(comissao.parcelas().get(0).id(), "30.00");
        CancelarComissaoCommand cancelar = new CancelarComissaoCommand(comissao.id(), DIA, "venda desfeita");

        assertThatThrownBy(() -> comissaoService.cancelar(cancelar))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO));

        estornoService.registrar(new RegistrarEstornoCommand(recebimento.id(), new BigDecimal("30.00"), DIA,
                "devolvido"));
        assertThat(comissaoService.cancelar(cancelar).motivoCancelamento()).isEqualTo("venda desfeita");
    }

    @Test
    void validaPrecisaoEValorDoRecebimento() {
        Long parcela = parcelaDeCem();

        assertThatThrownBy(() -> receber(parcela, "10.001")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> receber(parcela, "0.00")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> receber(parcela, "-5.00")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrar(new RegistrarRecebimentoCommand(parcela, BigDecimal.ONE, null,
                null))).isInstanceOf(RegraNegocioException.class);

        // Zeros a direita nao sao casas significativas.
        assertThat(receber(parcela, "10.1000").valor()).isEqualByComparingTo("10.10");
        assertThat(jdbc.queryForObject("SELECT valor FROM recebimento WHERE parcela_comissao_id = ?",
                BigDecimal.class, parcela)).isEqualByComparingTo("10.10");
    }

    @Test
    void recebimentoEhImutavelNoBanco() {
        Long id = receber(parcelaDeCem(), "50.00").id();

        assertThat(traduzir(() -> jdbc.update("UPDATE recebimento SET valor = 1 WHERE id = ?", id)).getTipo())
                .isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(traduzir(() -> jdbc.update("DELETE FROM recebimento WHERE id = ?", id)).getTipo())
                .isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(traduzir(() -> jdbc.execute("TRUNCATE recebimento CASCADE")).getTipo())
                .isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(service.buscarPorId(id).valor()).isEqualByComparingTo("50.00");
    }

    @Test
    void referenciasInexistentes() {
        assertThatThrownBy(() -> receber(999_999L, "1.00")).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarPorId(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.listarPorParcela(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.listarPorComissao(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.consultarSituacaoParcela(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
