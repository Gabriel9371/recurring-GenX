package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.StatusComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;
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
 * Mapeamento da tabela {@code comissao} (migrations V6, V13, V17 e V26).
 *
 * <p>Guarda um snapshot dos parametros da regra aplicada, que nao muda. O cancelamento
 * e definitivo. Cada venda tem no maximo uma comissao do fechamento (sem competencia) e
 * uma mensal por competencia; so a mensal pode ser recalculada, antes de receber.
 *
 * <p>Regras que continuam so no banco ({@code tg_comissao_validar}): venda FECHADA,
 * regra ativa, vigente e do mesmo produto da venda, snapshot igual aos parametros da
 * regra, unicidade por venda e competencia e cancelamento
 * somente com recebido liquido zero. A quantidade, a numeracao e a soma das parcelas
 * sao conferidas no COMMIT ({@code tg_comissao_verificar_parcelas}): comissao e
 * parcelas devem ser gravadas na mesma transacao.
 */
@Entity
@Table(name = "comissao")
public class Comissao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venda_id", nullable = false, updatable = false)
    private Venda venda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "regra_comissao_id", nullable = false, updatable = false)
    private RegraComissao regraComissao;

    @Column(name = "regra_nome", nullable = false, length = 150, updatable = false)
    private String regraNome;

    @Enumerated(EnumType.STRING)
    @Column(name = "regra_base_calculo", nullable = false, length = 20, updatable = false)
    private BaseCalculoComissao regraBaseCalculo;

    @Enumerated(EnumType.STRING)
    @Column(name = "regra_tipo_calculo", nullable = false, length = 20, updatable = false)
    private TipoCalculoComissao regraTipoCalculo;

    @Column(name = "regra_percentual", precision = 7, scale = 4, updatable = false)
    private BigDecimal regraPercentual;

    @Column(name = "regra_valor_fixo", precision = 12, scale = 2, updatable = false)
    private BigDecimal regraValorFixo;

    @Column(name = "regra_quantidade_parcelas", nullable = false, updatable = false)
    private Integer regraQuantidadeParcelas;

    /** Primeiro dia do mes de recebimento da comissao mensal; nulo na comissao do fechamento. */
    @Column(name = "competencia", updatable = false)
    private LocalDate competencia;

    @Column(name = "valor_base", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorBase;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusComissao status = StatusComissao.ATIVA;

    @Column(name = "data_cancelamento")
    private LocalDate dataCancelamento;

    @Column(name = "motivo_cancelamento", columnDefinition = "text")
    private String motivoCancelamento;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Generated(event = { EventType.INSERT, EventType.UPDATE })
    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    /** Exigido pelo JPA. */
    protected Comissao() {
    }

    /**
     * Cria a comissao ATIVA copiando os parametros atuais da regra para o snapshot.
     * O calculo de valorBase e valorTotal fica fora da entidade.
     */
    public Comissao(Venda venda, RegraComissao regraComissao, BigDecimal valorBase, BigDecimal valorTotal) {
        this.venda = venda;
        this.regraComissao = regraComissao;
        this.regraNome = regraComissao.getNome();
        this.regraBaseCalculo = regraComissao.getBaseCalculo();
        this.regraTipoCalculo = regraComissao.getTipoCalculo();
        this.regraPercentual = regraComissao.getPercentual();
        this.regraValorFixo = regraComissao.getValorFixo();
        this.regraQuantidadeParcelas = regraComissao.getQuantidadeParcelas();
        this.valorBase = valorBase;
        this.valorTotal = valorTotal;
    }

    /** Comissao mensal, de uma regra recorrente, a receber no mes de {@code previsao}. */
    public static Comissao mensal(Venda venda, RegraComissao regra, LocalDate previsao, BigDecimal valorBase,
            BigDecimal valorTotal) {
        Comissao comissao = new Comissao(venda, regra, valorBase, valorTotal);
        comissao.competencia = previsao.withDayOfMonth(1);
        return comissao;
    }

    /** Ajusta uma comissao mensal a nova mensalidade; o banco recusa se algo ja foi recebido. */
    public void recalcular(BigDecimal valorBase, BigDecimal valorTotal) {
        exigirAtiva("recalcular");
        if (competencia == null) {
            throw new IllegalStateException("Comissão " + id + " do fechamento não pode ser recalculada");
        }
        this.valorBase = valorBase;
        this.valorTotal = valorTotal;
    }

    /** ATIVA para CANCELADA. Definitivo: depois disso a comissao nao muda mais. */
    public void cancelar(LocalDate data, String motivo) {
        exigirAtiva("cancelar");
        if (data == null) {
            throw new IllegalArgumentException("Data de cancelamento é obrigatória");
        }
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new IllegalArgumentException("Motivo de cancelamento é obrigatório");
        }
        this.dataCancelamento = data;
        this.motivoCancelamento = motivo;
        this.status = StatusComissao.CANCELADA;
    }

    /**
     * Lanca IllegalStateException se a comissao estiver cancelada. Usa os getters
     * porque pode ser chamado sobre o proxy LAZY (a partir de ParcelaComissao).
     */
    void exigirAtiva(String operacao) {
        if (getStatus() != StatusComissao.ATIVA) {
            throw new IllegalStateException(
                    "Comissão " + getId() + " cancelada: operação '" + operacao + "' não permitida");
        }
    }

    public Long getId() {
        return id;
    }

    public Venda getVenda() {
        return venda;
    }

    public RegraComissao getRegraComissao() {
        return regraComissao;
    }

    public String getRegraNome() {
        return regraNome;
    }

    public BaseCalculoComissao getRegraBaseCalculo() {
        return regraBaseCalculo;
    }

    public TipoCalculoComissao getRegraTipoCalculo() {
        return regraTipoCalculo;
    }

    public BigDecimal getRegraPercentual() {
        return regraPercentual;
    }

    public BigDecimal getRegraValorFixo() {
        return regraValorFixo;
    }

    public Integer getRegraQuantidadeParcelas() {
        return regraQuantidadeParcelas;
    }

    public LocalDate getCompetencia() {
        return competencia;
    }

    public BigDecimal getValorBase() {
        return valorBase;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public StatusComissao getStatus() {
        return status;
    }

    public LocalDate getDataCancelamento() {
        return dataCancelamento;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
