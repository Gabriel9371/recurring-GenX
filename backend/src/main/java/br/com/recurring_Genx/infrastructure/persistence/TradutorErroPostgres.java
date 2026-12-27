package br.com.recurring_Genx.infrastructure.persistence;

import java.util.Map;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;

/**
 * Traduz erros de integridade do PostgreSQL em {@link ViolacaoIntegridadeException}.
 *
 * <p>A decisao usa o SQLSTATE e, quando ha uma mensagem especifica, o nome da
 * constraint informado pelo servidor ({@link ServerErrorMessage#getConstraint()}),
 * que nao depende do idioma do banco. Erros que nao sao violacoes de integridade
 * conhecidas (conexao, sintaxe, timeout...) sao devolvidos sem alteracao.
 */
@Component
public class TradutorErroPostgres {

    static final String UNIQUE_VIOLATION = "23505";
    static final String FOREIGN_KEY_VIOLATION = "23503";
    static final String CHECK_VIOLATION = "23514";
    static final String NOT_NULL_VIOLATION = "23502";
    static final String EXCLUSION_VIOLATION = "23P01";
    static final String RESTRICT_VIOLATION = "23001";

    /** Mensagens especificas por constraint; as demais usam a mensagem do tipo. */
    private static final Map<String, String> MENSAGENS_POR_RESTRICAO = Map.ofEntries(
            Map.entry("uk_cliente_documento", "Ja existe um cliente com este documento."),
            Map.entry("ck_cliente_documento", "Documento invalido para o tipo de pessoa informado."),
            Map.entry("ck_cliente_nome", "O nome do cliente e obrigatorio."),
            Map.entry("ck_cliente_tipo_pessoa", "Tipo de pessoa invalido."),
            Map.entry("ck_cliente_inativacao", "Situacao de ativacao do cliente inconsistente."),
            Map.entry("uk_categoria_nome", "Ja existe uma categoria com este nome."),
            Map.entry("ck_categoria_nome", "O nome da categoria e obrigatorio."),
            Map.entry("fk_produto_categoria", "Categoria do produto nao encontrada ou em uso."),
            Map.entry("fk_produto_produto_pai", "Produto pai nao encontrado ou em uso."),
            Map.entry("ck_produto_nome", "O nome do produto e obrigatorio."),
            Map.entry("ck_produto_precos_modelo", "Precos padrao incompativeis com o modelo de cobranca do produto."),
            Map.entry("ck_produto_precos_nao_negativos", "Precos padrao nao podem ser negativos."),
            Map.entry("fk_regra_comissao_produto", "Produto da regra de comissao nao encontrado ou em uso."),
            Map.entry("ck_regra_comissao_nome", "O nome da regra de comissao e obrigatorio."),
            Map.entry("ck_regra_comissao_parametros", "Parametros da regra incompativeis com o tipo de calculo."),
            Map.entry("ck_regra_comissao_recorrente",
                    "Regra mensal e sempre sobre a mensalidade e em uma parcela por mes."),
            Map.entry("ck_regra_comissao_vigencia", "O fim da vigencia nao pode ser anterior ao inicio."),
            Map.entry("ex_regra_comissao_vigencia",
                    "Ja existe regra de comissao ativa do mesmo tipo para este produto em parte do periodo informado."),
            Map.entry("fk_negociacao_cliente", "Cliente da negociacao nao encontrado ou em uso."),
            Map.entry("ck_negociacao_titulo", "O titulo da negociacao e obrigatorio."),
            Map.entry("fk_venda_cliente", "Cliente da venda nao encontrado ou em uso."),
            Map.entry("fk_venda_produto", "Produto da venda nao encontrado ou em uso."),
            Map.entry("fk_venda_negociacao", "A negociacao informada nao existe ou pertence a outro cliente."),
            Map.entry("ck_venda_valores_nao_negativos", "Valores da venda nao podem ser negativos."),
            Map.entry("ck_venda_fechada_com_data", "Venda fechada exige data de fechamento."),
            Map.entry("ck_venda_fechada_com_data_venda", "Venda fechada exige data da venda."),
            Map.entry("ck_venda_data_venda_fechamento",
                    "A data da venda nao pode ser posterior a data de fechamento."),
            Map.entry("ck_venda_cancelamento", "Cancelamento exige data e motivo."),
            Map.entry("ck_venda_datas", "A data de cancelamento nao pode ser anterior a data de fechamento."),
            Map.entry("uk_comissao_venda", "Esta venda ja possui comissao."),
            Map.entry("uk_comissao_venda_competencia", "Esta venda ja possui comissao deste mes."),
            Map.entry("fk_comissao_venda", "Venda da comissao nao encontrada ou em uso."),
            Map.entry("fk_comissao_regra_comissao", "Regra de comissao nao encontrada ou em uso."),
            Map.entry("ck_comissao_valores", "O valor total da comissao deve ser maior que zero."),
            Map.entry("ck_comissao_cancelamento", "Cancelamento da comissao exige data e motivo."),
            Map.entry("uk_parcela_comissao_numero", "Numero de parcela repetido na comissao."),
            Map.entry("ck_parcela_comissao_valor", "O valor da parcela deve ser maior que zero."),
            Map.entry("fk_recebimento_parcela_comissao", "Parcela do recebimento nao encontrada ou em uso."),
            Map.entry("ck_recebimento_valor", "O valor do recebimento deve ser maior que zero."),
            Map.entry("fk_estorno_recebimento_recebimento", "Recebimento do estorno nao encontrado ou em uso."),
            Map.entry("ck_estorno_recebimento_valor", "O valor do estorno deve ser maior que zero."),
            Map.entry("ck_estorno_recebimento_motivo", "O motivo do estorno e obrigatorio."),
            Map.entry("fk_contrato_venda", "Venda do contrato nao encontrada ou em uso."),
            Map.entry("uk_contrato_venda", "Esta venda ja possui contrato."),
            Map.entry("ck_contrato_periodo", "A data de fim do contrato nao pode ser anterior a data de inicio."),
            Map.entry("ck_contrato_valor_mensalidade", "A mensalidade do contrato nao pode ser negativa."),
            Map.entry("ck_contrato_dia_vencimento", "O dia de vencimento deve estar entre 1 e 31."),
            Map.entry("ck_contrato_dia_vencimento_obrigatorio",
                    "Contrato ativo ou suspenso exige dia de vencimento."),
            Map.entry("fk_renovacao_contrato", "Contrato da renovacao nao encontrado ou em uso."),
            Map.entry("uk_renovacao_numero", "Ja existe renovacao com este numero para o contrato."),
            Map.entry("ck_renovacao_numero", "O numero da renovacao deve ser maior ou igual a 1."),
            Map.entry("ck_renovacao_periodo", "O fim do periodo nao pode ser anterior ao inicio."),
            Map.entry("ck_renovacao_valores", "Valores da renovacao nao podem ser negativos."),
            Map.entry("fk_historico_contrato_renovacao", "A renovacao informada nao pertence a este contrato."));

    /**
     * Devolve a excecao de negocio correspondente ao erro ou, se ele nao for uma
     * violacao de integridade reconhecida, a propria excecao recebida.
     */
    public RuntimeException traduzir(DataAccessException erro) {
        PSQLException psql = encontrarPsqlException(erro);
        if (psql == null) {
            return erro;
        }
        ServerErrorMessage detalhe = psql.getServerErrorMessage();
        String restricao = detalhe != null ? detalhe.getConstraint() : null;
        TipoViolacaoIntegridade tipo = tipoPorSqlState(psql.getSQLState(), restricao);
        if (tipo == null) {
            return erro;
        }
        return new ViolacaoIntegridadeException(tipo, restricao, mensagem(tipo, restricao), erro);
    }

    /**
     * O 23001 tem duas origens: FK {@code ON DELETE RESTRICT} (traz o nome da
     * constraint) e os triggers de preservacao {@code fn_impedir_*} (sem constraint).
     */
    private static TipoViolacaoIntegridade tipoPorSqlState(String sqlState, String restricao) {
        if (sqlState == null) {
            return null;
        }
        return switch (sqlState) {
            case UNIQUE_VIOLATION -> TipoViolacaoIntegridade.UNICIDADE;
            case FOREIGN_KEY_VIOLATION -> TipoViolacaoIntegridade.REFERENCIA;
            case CHECK_VIOLATION -> TipoViolacaoIntegridade.VALIDACAO;
            case NOT_NULL_VIOLATION -> TipoViolacaoIntegridade.OBRIGATORIO;
            case EXCLUSION_VIOLATION -> TipoViolacaoIntegridade.CONFLITO;
            case RESTRICT_VIOLATION -> restricao != null
                    ? TipoViolacaoIntegridade.REFERENCIA
                    : TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA;
            default -> null;
        };
    }

    private static String mensagem(TipoViolacaoIntegridade tipo, String restricao) {
        if (restricao != null) {
            String especifica = MENSAGENS_POR_RESTRICAO.get(restricao);
            if (especifica != null) {
                return especifica;
            }
        }
        return switch (tipo) {
            case UNICIDADE -> "Ja existe um registro com estes dados.";
            case REFERENCIA -> "Registro relacionado nao encontrado ou ainda em uso.";
            case VALIDACAO -> "Os dados informados violam uma regra de integridade.";
            case OBRIGATORIO -> "Campo obrigatorio nao informado.";
            case CONFLITO -> "Os dados informados conflitam com um registro existente.";
            case OPERACAO_NAO_PERMITIDA -> "Operacao nao permitida para este registro.";
        };
    }

    private static PSQLException encontrarPsqlException(Throwable erro) {
        Throwable atual = erro;
        while (atual != null) {
            if (atual instanceof PSQLException psql) {
                return psql;
            }
            if (atual.getCause() == atual) {
                return null;
            }
            atual = atual.getCause();
        }
        return null;
    }
}
