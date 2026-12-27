package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import br.com.recurring_Genx.domain.enums.StatusVenda;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Mapeamento da tabela {@code venda} (migrations V5, V12 e V17).
 *
 * <p>Estado e cancelamento so mudam por {@link #fechar}, {@link #perder} e
 * {@link #cancelar}, que seguem as transicoes aceitas pelo banco. Dados comerciais
 * (cliente, produto, negociacao, valores e datas) so podem ser alterados em
 * EM_NEGOCIACAO.
 *
 * <p>Regras que continuam so no banco: valores compativeis com o modelo de cobranca
 * do produto ({@code fn_valores_venda_compativeis}), ordem das datas
 * ({@code ck_venda_data_venda_fechamento}, {@code ck_venda_datas}), negociacao do
 * mesmo cliente ({@code fk_venda_negociacao}) e comissao/contrato cancelados antes
 * de cancelar a venda ({@code tg_venda_validar}).
 */
@Entity
@Table(name = "venda")
public class Venda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    /**
     * No banco a FK e composta, (negociacao_id, cliente_id). Aqui so negociacao_id
     * e mapeado, porque cliente_id ja pertence a {@link #cliente}.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "negociacao_id")
    private Negociacao negociacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusVenda status = StatusVenda.EM_NEGOCIACAO;

    @Column(name = "valor_unico", precision = 12, scale = 2)
    private BigDecimal valorUnico;

    @Column(name = "valor_adesao", precision = 12, scale = 2)
    private BigDecimal valorAdesao;

    @Column(name = "valor_mensalidade", precision = 12, scale = 2)
    private BigDecimal valorMensalidade;

    /** Dia do aceite do cliente. */
    @Column(name = "data_venda")
    private LocalDate dataVenda;

    /** Dia em que a venda foi registrada como fechada. */
    @Column(name = "data_fechamento")
    private LocalDate dataFechamento;

    @Column(name = "data_cancelamento")
    private LocalDate dataCancelamento;

    @Column(name = "motivo_cancelamento", columnDefinition = "text")
    private String motivoCancelamento;

    @Column(name = "observacao", columnDefinition = "text")
    private String observacao;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Generated(event = { EventType.INSERT, EventType.UPDATE })
    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    /** Exigido pelo JPA. */
    protected Venda() {
    }

    /** Cria a venda em EM_NEGOCIACAO. */
    public Venda(Cliente cliente, Produto produto) {
        this.cliente = cliente;
        this.produto = produto;
    }

    /**
     * EM_NEGOCIACAO para FECHADA.
     *
     * @param dataVenda      dia do aceite do cliente
     * @param dataFechamento dia do registro do fechamento
     */
    public void fechar(LocalDate dataVenda, LocalDate dataFechamento) {
        exigirEmNegociacao("fechar");
        if (dataVenda == null || dataFechamento == null) {
            throw new IllegalArgumentException("Data da venda e data de fechamento sao obrigatorias para fechar a venda");
        }
        this.dataVenda = dataVenda;
        this.dataFechamento = dataFechamento;
        this.status = StatusVenda.FECHADA;
    }

    /** EM_NEGOCIACAO para PERDIDA. */
    public void perder() {
        exigirEmNegociacao("perder");
        this.status = StatusVenda.PERDIDA;
    }

    /** EM_NEGOCIACAO ou FECHADA para CANCELADA. */
    public void cancelar(LocalDate dataCancelamento, String motivoCancelamento) {
        if (status != StatusVenda.EM_NEGOCIACAO && status != StatusVenda.FECHADA) {
            throw new IllegalStateException("Venda " + id + " em " + status + " nao pode ser cancelada");
        }
        if (dataCancelamento == null || motivoCancelamento == null || motivoCancelamento.isBlank()) {
            throw new IllegalArgumentException("Data e motivo sao obrigatorios para cancelar a venda");
        }
        this.dataCancelamento = dataCancelamento;
        this.motivoCancelamento = motivoCancelamento;
        this.status = StatusVenda.CANCELADA;
    }

    private void exigirEmNegociacao(String operacao) {
        if (status != StatusVenda.EM_NEGOCIACAO) {
            throw new IllegalStateException(
                    "Venda " + id + " em " + status + ": operacao '" + operacao + "' so e permitida em EM_NEGOCIACAO");
        }
    }

    public Long getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        exigirEmNegociacao("alterar cliente");
        this.cliente = cliente;
    }

    public Produto getProduto() {
        return produto;
    }

    public void setProduto(Produto produto) {
        exigirEmNegociacao("alterar produto");
        this.produto = produto;
    }

    public Negociacao getNegociacao() {
        return negociacao;
    }

    public void setNegociacao(Negociacao negociacao) {
        exigirEmNegociacao("alterar negociacao");
        this.negociacao = negociacao;
    }

    public StatusVenda getStatus() {
        return status;
    }

    public BigDecimal getValorUnico() {
        return valorUnico;
    }

    public void setValorUnico(BigDecimal valorUnico) {
        exigirEmNegociacao("alterar valor unico");
        this.valorUnico = valorUnico;
    }

    public BigDecimal getValorAdesao() {
        return valorAdesao;
    }

    public void setValorAdesao(BigDecimal valorAdesao) {
        exigirEmNegociacao("alterar valor de adesao");
        this.valorAdesao = valorAdesao;
    }

    public BigDecimal getValorMensalidade() {
        return valorMensalidade;
    }

    public void setValorMensalidade(BigDecimal valorMensalidade) {
        exigirEmNegociacao("alterar valor de mensalidade");
        this.valorMensalidade = valorMensalidade;
    }

    public LocalDate getDataVenda() {
        return dataVenda;
    }

    public LocalDate getDataFechamento() {
        return dataFechamento;
    }

    public LocalDate getDataCancelamento() {
        return dataCancelamento;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    public String getObservacao() {
        return observacao;
    }

    /** Livre em qualquer estado: o banco nao congela a observacao. */
    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
