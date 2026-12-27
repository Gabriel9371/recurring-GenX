package br.com.recurring_Genx.application.estorno;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.recebimento.RecebimentoResult;
import br.com.recurring_Genx.application.recebimento.RecebimentoService;
import br.com.recurring_Genx.application.recebimento.RegistrarRecebimentoCommand;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

class EstornoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-04-05");

    @Autowired
    private EstornoService service;

    @Autowired
    private RecebimentoService recebimentoService;

    @Autowired
    private TradutorErroPostgres tradutor;

    /** Recebimento de 100.00 (parcela unica de 100.00). */
    private Long recebimento;

    @BeforeEach
    void dados() {
        Long parcela = comissaoFechada("1000.00", "10", 1).parcelas().get(0).id();
        recebimento = recebimentoService.registrar(new RegistrarRecebimentoCommand(parcela,
                new BigDecimal("100.00"), DIA, null)).id();
    }

    private EstornoResult estornar(String valor) {
        return service.registrar(new RegistrarEstornoCommand(recebimento, new BigDecimal(valor), DIA, "motivo"));
    }

    private ViolacaoIntegridadeException traduzir(Runnable operacaoNoBanco) {
        DataAccessException erro = catchThrowableOfType(DataAccessException.class, operacaoNoBanco::run);
        assertThat(erro).as("o banco deveria recusar").isNotNull();
        RuntimeException traduzida = tradutor.traduzir(erro);
        assertThat(traduzida).isInstanceOf(ViolacaoIntegridadeException.class);
        return (ViolacaoIntegridadeException) traduzida;
    }

    @Test
    void registraEstornoParcialSemAlterarORecebimento() {
        EstornoResult estorno = service.registrar(new RegistrarEstornoCommand(recebimento,
                new BigDecimal("25.00"), DIA.plusDays(1), "  cobrado a mais  "));

        assertThat(estorno.id()).isNotNull();
        assertThat(estorno.recebimentoId()).isEqualTo(recebimento);
        assertThat(estorno.valor()).isEqualByComparingTo("25.00");
        assertThat(estorno.dataEstorno()).isEqualTo(DIA.plusDays(1));
        assertThat(estorno.motivo()).isEqualTo("cobrado a mais");
        assertThat(service.buscarPorId(estorno.id())).isEqualTo(estorno);

        RecebimentoResult original = recebimentoService.buscarPorId(recebimento);
        assertThat(original.valor()).isEqualByComparingTo("100.00");
        assertThat(original.totalEstornado()).isEqualByComparingTo("25.00");
        assertThat(original.valorLiquido()).isEqualByComparingTo("75.00");
    }

    @Test
    void registraEstornoTotal() {
        estornar("100.00");

        assertThat(recebimentoService.buscarPorId(recebimento).valorLiquido()).isEqualByComparingTo("0");
        assertThatThrownBy(() -> estornar("0.01")).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void registraVariosEstornosParciaisEListaPorOrdem() {
        EstornoResult a = estornar("10.00");
        EstornoResult b = estornar("20.00");
        EstornoResult c = estornar("70.00");

        assertThat(service.listarPorRecebimento(recebimento)).extracting(EstornoResult::id)
                .containsExactly(a.id(), b.id(), c.id());
        assertThat(recebimentoService.buscarPorId(recebimento).totalEstornado()).isEqualByComparingTo("100.00");
    }

    @Test
    void recusaEstornoAcimaDoValorOriginal() {
        assertThatThrownBy(() -> estornar("100.01"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("saldo estornavel");
        assertThat(service.listarPorRecebimento(recebimento)).isEmpty();
    }

    @Test
    void recusaSomaDeEstornosAcimaDoRecebimentoNoServiceENoBanco() {
        estornar("60.00");

        assertThatThrownBy(() -> estornar("40.01")).isInstanceOf(RegraNegocioException.class);

        // Garantia final: tg_estorno_recebimento_validar, sem passar pelo service.
        ViolacaoIntegridadeException erro = traduzir(() -> jdbc.update("""
                INSERT INTO estorno_recebimento (recebimento_id, valor, data_estorno, motivo)
                VALUES (?, 40.01, ?, 'x')
                """, recebimento, DIA));
        assertThat(erro.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(estornar("40.00").valor()).isEqualByComparingTo("40.00");
    }

    @Test
    void validaDataMotivoEValor() {
        assertThatThrownBy(() -> service.registrar(new RegistrarEstornoCommand(recebimento, BigDecimal.ONE,
                DIA.minusDays(1), "x"))).isInstanceOf(RegraNegocioException.class).hasMessageContaining("anterior");
        assertThatThrownBy(() -> service.registrar(new RegistrarEstornoCommand(recebimento, BigDecimal.ONE,
                DIA, "   "))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> estornar("0")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> estornar("1.005")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrar(new RegistrarEstornoCommand(recebimento, null, DIA, "x")))
                .isInstanceOf(RegraNegocioException.class);

        // A data tambem e conferida pelo banco.
        assertThat(traduzir(() -> jdbc.update("""
                INSERT INTO estorno_recebimento (recebimento_id, valor, data_estorno, motivo) VALUES (?, 1, ?, 'x')
                """, recebimento, DIA.minusDays(1))).getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(service.listarPorRecebimento(recebimento)).isEmpty();
    }

    @Test
    void estornoEhImutavelNoBanco() {
        Long id = estornar("10.00").id();

        assertThat(traduzir(() -> jdbc.update("UPDATE estorno_recebimento SET valor = 1 WHERE id = ?", id))
                .getTipo()).isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(traduzir(() -> jdbc.update("DELETE FROM estorno_recebimento WHERE id = ?", id)).getTipo())
                .isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(service.buscarPorId(id).valor()).isEqualByComparingTo("10.00");
    }

    @Test
    void referenciasInexistentes() {
        assertThatThrownBy(() -> service.registrar(new RegistrarEstornoCommand(999_999L, BigDecimal.ONE, DIA,
                "x"))).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarPorId(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.listarPorRecebimento(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
