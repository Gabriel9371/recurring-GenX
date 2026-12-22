package br.com.recurring_Genx.application.contrato;

import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.domain.repository.ContratoRepository;
import br.com.recurring_Genx.domain.repository.HistoricoContratoRepository;

/**
 * Consulta do historico de contrato. Somente leitura: o historico e gerado pelo banco
 * ({@code tg_contrato_historico}) e nao ha caso de uso de escrita.
 */
@Service
@Transactional(readOnly = true)
public class HistoricoContratoService {

    /**
     * Cronologica. {@code ocorrido_em} e o {@code now()} da transacao (linhas da mesma
     * transacao empatam), por isso o id desempata na ordem de insercao.
     */
    private static final Sort ORDEM_CRONOLOGICA = Sort.by("ocorridoEm").ascending().and(Sort.by("id").ascending());

    private final HistoricoContratoRepository historicoRepository;
    private final ContratoRepository contratoRepository;

    public HistoricoContratoService(HistoricoContratoRepository historicoRepository,
            ContratoRepository contratoRepository) {
        this.historicoRepository = historicoRepository;
        this.contratoRepository = contratoRepository;
    }

    /** Historico do contrato, paginado; sem ordenacao informada, em ordem cronologica. */
    public Page<HistoricoContratoResult> listarPorContrato(Long contratoId, Pageable pageable) {
        Objects.requireNonNull(contratoId, "contratoId");
        Objects.requireNonNull(pageable, "pageable");
        if (!contratoRepository.existsById(contratoId)) {
            throw new RecursoNaoEncontradoException("Contrato", contratoId);
        }
        Pageable pagina = pageable.isPaged() && pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDEM_CRONOLOGICA)
                : pageable;
        return historicoRepository.findByContratoId(contratoId, pagina).map(ContratoMapper::paraResult);
    }
}
