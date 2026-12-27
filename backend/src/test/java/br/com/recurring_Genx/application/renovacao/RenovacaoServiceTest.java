package br.com.recurring_Genx.application.renovacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.contrato.AlterarStatusContratoCommand;
import br.com.recurring_Genx.application.contrato.ContratoResult;
import br.com.recurring_Genx.application.contrato.ContratoService;
import br.com.recurring_Genx.application.contrato.CriarContratoCommand;
import br.com.recurring_Genx.application.contrato.HistoricoContratoResult;
import br.com.recurring_Genx.application.contrato.HistoricoContratoService;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.domain.enums.StatusContrato;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

class RenovacaoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate INICIO = LocalDate.parse("2026-01-01");
    private static final LocalDate FIM = LocalDate.parse("2026-12-31");

    @Autowired
    private RenovacaoService service;

    @Autowired
    private ContratoService contratoService;

    @Autowired
    private HistoricoContratoService historicoService;

    @Autowired
    private TradutorErroPostgres tradutor;

    @Autowired
    private TransactionTemplate transacao;

    /** Contrato de 2026, mensalidade 100.00. */
    private Long novoContrato() {
        Long venda = vendaFechadaSemComissao(novoCliente(), novoProduto("RECORRENTE"), null, null, "100.00",
                LocalDate.parse("2025-12-15"));
        return contratoService.criar(new CriarContratoCommand(venda, INICIO, FIM, new BigDecimal("100.00"), 10,
                null, null)).id();
    }

    private RenovacaoResult renovarPorUmAno(Long contrato, int ano, String novaMensalidade) {
        return service.registrar(new RegistrarRenovacaoCommand(contrato, LocalDate.of(ano - 1, 12, 20),
                LocalDate.of(ano, 1, 1), LocalDate.of(ano, 12, 31),
                novaMensalidade == null ? null : new BigDecimal(novaMensalidade), null, null));
    }

    private List<HistoricoContratoResult> historico(Long contrato) {
        return historicoService.listarPorContrato(contrato, PageRequest.of(0, 100)).getContent();
    }

    private ViolacaoIntegridadeException traduzir(Runnable operacaoNoBanco) {
        DataAccessException erro = catchThrowableOfType(DataAccessException.class, operacaoNoBanco::run);
        assertThat(erro).as("o banco deveria recusar").isNotNull();
        RuntimeException traduzida = tradutor.traduzir(erro);
        assertThat(traduzida).isInstanceOf(ViolacaoIntegridadeException.class);
        return (ViolacaoIntegridadeException) traduzida;
    }

    @Test
    void registraRenovacaoAtualizandoOContratoEGerandoHistoricoVinculado() {
        Long contrato = novoContrato();

        RenovacaoResult renovacao = service.registrar(new RegistrarRenovacaoCommand(contrato,
                LocalDate.parse("2026-12-20"), LocalDate.parse("2027-01-01"), LocalDate.parse("2027-12-31"),
                new BigDecimal("110.00"), "  reajuste IPCA  ", null));

        assertThat(renovacao.id()).isNotNull();
        assertThat(renovacao.contratoId()).isEqualTo(contrato);
        assertThat(renovacao.numero()).isEqualTo(1);
        assertThat(renovacao.valorMensalidadeAnterior()).isEqualByComparingTo("100.00");
        assertThat(renovacao.valorMensalidadeNovo()).isEqualByComparingTo("110.00");
        assertThat(renovacao.observacao()).isEqualTo("reajuste IPCA");
        assertThat(service.buscarPorId(renovacao.id())).isEqualTo(renovacao);

        ContratoResult atualizado = contratoService.buscarPorId(contrato);
        assertThat(atualizado.dataFim()).isEqualTo(LocalDate.parse("2027-12-31"));
        assertThat(atualizado.valorMensalidade()).isEqualByComparingTo("110.00");
        assertThat(atualizado.dataInicio()).isEqualTo(INICIO);

        HistoricoContratoResult evento = historico(contrato).getLast();
        assertThat(evento.renovacaoId()).isEqualTo(renovacao.id());
        assertThat(evento.motivo()).isEqualTo("Renovação 1");
        assertThat(evento.descricao()).isEqualTo("Alterado: valor_mensalidade, data_fim");
        assertThat(evento.dataFimAnterior()).isEqualTo(FIM);
        assertThat(evento.dataFimNovo()).isEqualTo(LocalDate.parse("2027-12-31"));
    }

    @Test
    void renovacaoSemNovaMensalidadeMantemOValorEUsaOMotivoInformado() {
        Long contrato = novoContrato();

        RenovacaoResult renovacao = service.registrar(new RegistrarRenovacaoCommand(contrato,
                LocalDate.parse("2026-12-20"), LocalDate.parse("2027-01-01"), null, null, null, "  renovacao tacita "));

        assertThat(renovacao.valorMensalidadeAnterior()).isEqualByComparingTo("100.00");
        assertThat(renovacao.valorMensalidadeNovo()).isNull();
        ContratoResult atualizado = contratoService.buscarPorId(contrato);
        assertThat(atualizado.valorMensalidade()).isEqualByComparingTo("100.00");
        assertThat(atualizado.dataFim()).isNull();
        assertThat(historico(contrato).getLast().motivo()).isEqualTo("renovacao tacita");
    }

    @Test
    void recusaRenovacaoDeContratoCancelado() {
        Long contrato = novoContrato();
        contratoService.alterarStatus(new AlterarStatusContratoCommand(contrato, StatusContrato.CANCELADO, null));

        assertThatThrownBy(() -> renovarPorUmAno(contrato, 2027, "110.00"))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("cancelado");

        assertThat(service.listarPorContrato(contrato)).isEmpty();
        assertThat(contratoService.buscarPorId(contrato).dataFim()).isEqualTo(FIM);
    }

    @Test
    void numeraEmSequenciaPorContratoEListaEmOrdem() {
        Long contrato = novoContrato();
        Long outro = novoContrato();

        RenovacaoResult r1 = renovarPorUmAno(contrato, 2027, "110.00");
        RenovacaoResult r2 = renovarPorUmAno(contrato, 2028, "120.00");
        RenovacaoResult r3 = renovarPorUmAno(contrato, 2029, null);
        RenovacaoResult doOutro = renovarPorUmAno(outro, 2027, null);

        assertThat(service.listarPorContrato(contrato)).extracting(RenovacaoResult::numero).containsExactly(1, 2, 3);
        assertThat(service.listarPorContrato(contrato)).extracting(RenovacaoResult::id)
                .containsExactly(r1.id(), r2.id(), r3.id());
        assertThat(r2.valorMensalidadeAnterior()).isEqualByComparingTo("110.00");
        assertThat(r3.valorMensalidadeAnterior()).isEqualByComparingTo("120.00");
        assertThat(doOutro.numero()).isEqualTo(1);
        assertThat(historico(contrato)).filteredOn(h -> h.renovacaoId() != null)
                .extracting(HistoricoContratoResult::renovacaoId).containsExactly(r1.id(), r2.id(), r3.id());
    }

    @Test
    void falhaAoAtualizarOContratoDesfazTudo() {
        Long contrato = novoContrato();
        int historicoAntes = historico(contrato).size();

        // Periodo valido para a renovacao, mas o fim fica antes do inicio do contrato:
        // a renovacao e inserida e o UPDATE do contrato e recusado (ck_contrato_periodo).
        assertThatThrownBy(() -> service.registrar(new RegistrarRenovacaoCommand(contrato,
                LocalDate.parse("2025-01-01"), LocalDate.parse("2025-01-01"), LocalDate.parse("2025-06-30"),
                new BigDecimal("999.00"), null, null)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_contrato_periodo"));

        assertThat(service.listarPorContrato(contrato)).isEmpty();
        ContratoResult intacto = contratoService.buscarPorId(contrato);
        assertThat(intacto.dataFim()).isEqualTo(FIM);
        assertThat(intacto.valorMensalidade()).isEqualByComparingTo("100.00");
        assertThat(historico(contrato)).hasSize(historicoAntes);
        // Sem lacuna na numeracao.
        assertThat(renovarPorUmAno(contrato, 2027, null).numero()).isEqualTo(1);
    }

    @Test
    void validaDadosDaRenovacao() {
        Long contrato = novoContrato();

        assertThatThrownBy(() -> service.registrar(new RegistrarRenovacaoCommand(contrato, null,
                LocalDate.parse("2027-01-01"), null, null, null, null))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrar(new RegistrarRenovacaoCommand(contrato,
                LocalDate.parse("2026-12-20"), LocalDate.parse("2027-12-31"), LocalDate.parse("2027-01-01"), null,
                null, null))).isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_renovacao_periodo"));
        assertThatThrownBy(() -> service.registrar(new RegistrarRenovacaoCommand(contrato,
                LocalDate.parse("2026-12-20"), LocalDate.parse("2027-01-01"), null, new BigDecimal("-1.00"), null,
                null))).isInstanceOf(ViolacaoIntegridadeException.class);
        assertThatThrownBy(() -> service.registrar(new RegistrarRenovacaoCommand(contrato,
                LocalDate.parse("2026-12-20"), LocalDate.parse("2027-01-01"), null, new BigDecimal("1.001"), null,
                null))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> renovarPorUmAno(999_999L, 2027, null))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarPorId(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.listarPorContrato(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThat(service.listarPorContrato(contrato)).isEmpty();
    }

    @Test
    void historicoNaoPodeApontarParaRenovacaoDeOutroContrato() {
        Long contratoA = novoContrato();
        Long contratoB = novoContrato();
        Long renovacaoDeA = renovarPorUmAno(contratoA, 2027, null).id();

        // Sem o service: contexto com a renovacao de A numa alteracao de B (FK composta).
        ViolacaoIntegridadeException erro = transacao.execute(status -> {
            status.setRollbackOnly();
            return traduzir(() -> {
                jdbc.queryForObject("SELECT set_config('app.renovacao_id', ?, true)", String.class,
                        renovacaoDeA.toString());
                jdbc.update("UPDATE contrato SET data_fim = ? WHERE id = ?", LocalDate.parse("2027-12-31"), contratoB);
            });
        });

        assertThat(erro.getTipo()).isEqualTo(TipoViolacaoIntegridade.REFERENCIA);
        assertThat(erro.getRestricao()).isEqualTo("fk_historico_contrato_renovacao");
        assertThat(contratoService.buscarPorId(contratoB).dataFim()).isEqualTo(FIM);
    }

    @Test
    void renovacaoNaoPodeSerEditadaNemExcluida() {
        Long contrato = novoContrato();
        Long renovacao = renovarPorUmAno(contrato, 2027, "110.00").id();

        assertThat(traduzir(() -> jdbc.update("UPDATE renovacao SET numero = 9 WHERE id = ?", renovacao)).getTipo())
                .isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(traduzir(() -> jdbc.update("DELETE FROM renovacao WHERE id = ?", renovacao)).getTipo())
                .isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        // Numero repetido e recusado pelo banco (uk_renovacao_numero).
        assertThat(traduzir(() -> jdbc.update("""
                INSERT INTO renovacao (contrato_id, numero, data_renovacao, periodo_inicio) VALUES (?, 1, ?, ?)
                """, contrato, INICIO, INICIO)).getRestricao()).isEqualTo("uk_renovacao_numero");
        assertThat(service.buscarPorId(renovacao).numero()).isEqualTo(1);
    }
}
