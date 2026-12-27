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
            Map.entry("uk_cliente_documento", "Já existe um cliente com este documento."),
            Map.entry("ck_cliente_documento", "Documento inválido para o tipo de pessoa informado."),
            Map.entry("ck_cliente_nome", "O nome do cliente é obrigatório."),
            Map.entry("ck_cliente_tipo_pessoa", "Tipo de pessoa inválido."),
            Map.entry("ck_cliente_inativacao", "Situação de ativação do cliente inconsistente."),
            Map.entry("uk_categoria_nome", "Já existe uma categoria com este nome."),
            Map.entry("ck_categoria_nome", "O nome da categoria é obrigatório."),
            Map.entry("fk_produto_categoria", "Categoria do produto não encontrada ou em uso."),
            Map.entry("fk_produto_produto_pai", "Produto pai não encontrado ou em uso."),
            Map.entry("ck_produto_nome", "O nome do produto é obrigatório."),
            Map.entry("ck_produto_precos_modelo", "Preços padrão incompatíveis com o modelo de cobrança do produto."),
            Map.entry("ck_produto_precos_nao_negativos", "Preços padrão não podem ser negativos."),
            Map.entry("fk_regra_comissao_produto", "Produto da regra de comissão não encontrado ou em uso."),
            Map.entry("ck_regra_comissao_nome", "O nome da regra de comissão é obrigatório."),
            Map.entry("ck_regra_comissao_parametros", "Parâmetros da regra incompatíveis com o tipo de cálculo."),
            Map.entry("ck_regra_comissao_recorrente",
                    "Regra mensal é sempre sobre a mensalidade e em uma parcela por mês."),
            Map.entry("ck_regra_comissao_vigencia", "O fim da vigência não pode ser anterior ao início."),
            Map.entry("ex_regra_comissao_vigencia",
                    "Já existe regra de comissão ativa do mesmo tipo para este produto em parte do período informado."),
            Map.entry("fk_negociacao_cliente", "Cliente da negociação não encontrado ou em uso."),
            Map.entry("ck_negociacao_titulo", "O título da negociação é obrigatório."),
            Map.entry("fk_venda_cliente", "Cliente da venda não encontrado ou em uso."),
            Map.entry("fk_venda_produto", "Produto da venda não encontrado ou em uso."),
            Map.entry("fk_venda_negociacao", "A negociação informada não existe ou pertence a outro cliente."),
            Map.entry("ck_venda_valores_nao_negativos", "Valores da venda não podem ser negativos."),
            Map.entry("ck_venda_fechada_com_data", "Venda fechada exige data de fechamento."),
            Map.entry("ck_venda_fechada_com_data_venda", "Venda fechada exige data da venda."),
            Map.entry("ck_venda_data_venda_fechamento",
                    "A data da venda não pode ser posterior à data de fechamento."),
            Map.entry("ck_venda_cancelamento", "Cancelamento exige data e motivo."),
            Map.entry("ck_venda_datas", "A data de cancelamento não pode ser anterior à data de fechamento."),
            Map.entry("uk_comissao_venda", "Esta venda já possui comissão."),
            Map.entry("uk_comissao_venda_competencia", "Esta venda já possui comissão deste mês."),
            Map.entry("fk_comissao_venda", "Venda da comissão não encontrada ou em uso."),
            Map.entry("fk_comissao_regra_comissao", "Regra de comissão não encontrada ou em uso."),
            Map.entry("ck_comissao_valores", "O valor total da comissão deve ser maior que zero."),
            Map.entry("ck_comissao_cancelamento", "Cancelamento da comissão exige data e motivo."),
            Map.entry("uk_parcela_comissao_numero", "Número de parcela repetido na comissão."),
            Map.entry("ck_parcela_comissao_valor", "O valor da parcela deve ser maior que zero."),
            Map.entry("fk_recebimento_parcela_comissao", "Parcela do recebimento não encontrada ou em uso."),
            Map.entry("ck_recebimento_valor", "O valor do recebimento deve ser maior que zero."),
            Map.entry("fk_estorno_recebimento_recebimento", "Recebimento do estorno não encontrado ou em uso."),
            Map.entry("ck_estorno_recebimento_valor", "O valor do estorno deve ser maior que zero."),
            Map.entry("ck_estorno_recebimento_motivo", "O motivo do estorno é obrigatório."),
            Map.entry("fk_contrato_venda", "Venda do contrato não encontrada ou em uso."),
            Map.entry("uk_contrato_venda", "Esta venda já possui contrato."),
            Map.entry("ck_contrato_periodo", "A data de fim do contrato não pode ser anterior à data de início."),
            Map.entry("ck_contrato_valor_mensalidade", "A mensalidade do contrato não pode ser negativa."),
            Map.entry("ck_contrato_dia_vencimento", "O dia de vencimento deve estar entre 1 e 31."),
            Map.entry("ck_contrato_dia_vencimento_obrigatorio",
                    "Contrato ativo ou suspenso exige dia de vencimento."),
            Map.entry("fk_renovacao_contrato", "Contrato da renovação não encontrado ou em uso."),
            Map.entry("uk_renovacao_numero", "Já existe renovação com este número para o contrato."),
            Map.entry("ck_renovacao_numero", "O número da renovação deve ser maior ou igual a 1."),
            Map.entry("ck_renovacao_periodo", "O fim do período não pode ser anterior ao início."),
            Map.entry("ck_renovacao_valores", "Valores da renovação não podem ser negativos."),
            Map.entry("fk_historico_contrato_renovacao", "A renovação informada não pertence a este contrato."));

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
            case UNICIDADE -> "Já existe um registro com estes dados.";
            case REFERENCIA -> "Registro relacionado não encontrado ou ainda em uso.";
            case VALIDACAO -> "Os dados informados violam uma regra de integridade.";
            case OBRIGATORIO -> "Campo obrigatório não informado.";
            case CONFLITO -> "Os dados informados conflitam com um registro existente.";
            case OPERACAO_NAO_PERMITIDA -> "Operação não permitida para este registro.";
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
