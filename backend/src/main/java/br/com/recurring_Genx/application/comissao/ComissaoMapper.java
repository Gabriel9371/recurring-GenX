package br.com.recurring_Genx.application.comissao;

import java.util.List;

import br.com.recurring_Genx.domain.entity.Comissao;
import br.com.recurring_Genx.domain.entity.ParcelaComissao;

/**
 * Conversao explicita de comissao e parcelas em Results. Venda e regra sao lidas
 * so pelo id (proxy LAZY, sem consulta); o snapshot vem das colunas da propria comissao.
 */
final class ComissaoMapper {

    private ComissaoMapper() {
    }

    static ComissaoResult paraResult(Comissao comissao, List<ParcelaComissao> parcelas) {
        return new ComissaoResult(
                comissao.getId(),
                comissao.getVenda().getId(),
                new RegraAplicadaResult(
                        comissao.getRegraComissao().getId(),
                        comissao.getRegraNome(),
                        comissao.getRegraBaseCalculo(),
                        comissao.getRegraTipoCalculo(),
                        comissao.getRegraPercentual(),
                        comissao.getRegraValorFixo(),
                        comissao.getRegraQuantidadeParcelas()),
                comissao.getValorBase(),
                comissao.getValorTotal(),
                comissao.getStatus(),
                comissao.getDataCancelamento(),
                comissao.getMotivoCancelamento(),
                parcelas.stream().map(ComissaoMapper::paraResult).toList(),
                comissao.getCriadoEm(),
                comissao.getAtualizadoEm());
    }

    static ParcelaComissaoResult paraResult(ParcelaComissao parcela) {
        return new ParcelaComissaoResult(
                parcela.getId(),
                parcela.getNumero(),
                parcela.getValor(),
                parcela.getDataPrevistaPagamento());
    }
}
