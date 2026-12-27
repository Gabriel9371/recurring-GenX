package br.com.recurring_Genx.application.comissao;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.recurring_Genx.domain.repository.ContratoRepository;

/**
 * Gera as comissoes mensais dos contratos ativos ao iniciar e a cada hora. Como a
 * geracao e idempotente e recupera meses atrasados, a aplicacao nao precisa estar
 * ligada em nenhum dia especifico.
 */
@Component
@EnableScheduling
public class GeracaoComissaoMensal {

    private static final Logger LOG = LoggerFactory.getLogger(GeracaoComissaoMensal.class);

    private final ContratoRepository contratoRepository;
    private final ComissaoMensalService service;

    public GeracaoComissaoMensal(ContratoRepository contratoRepository, ComissaoMensalService service) {
        this.contratoRepository = contratoRepository;
        this.service = service;
    }

    /** Cada contrato na propria transacao: a falha de um nao impede os outros. */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    public void gerar() {
        for (Long contratoId : contratoRepository.findIdsAtivos()) {
            try {
                service.gerarPendentes(contratoId);
            } catch (RuntimeException e) {
                LOG.error("Falha ao gerar a comissao mensal do contrato {}", contratoId, e);
            }
        }
    }
}
