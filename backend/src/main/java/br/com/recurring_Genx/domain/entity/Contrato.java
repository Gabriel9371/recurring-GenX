package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import br.com.recurring_Genx.domain.enums.StatusContrato;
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
import jakarta.persistence.PreRemove;
import jakarta.persistence.Table;

/**
 * Mapeamento da tabela {@code contrato} (migrations V8, V13 e V18).
 *
 * <p>A venda de origem e fixa e o contrato nao pode ser excluido. Todo INSERT e
 * UPDATE gera historico automaticamente no banco ({@code tg_contrato_historico});
 * o motivo e a renovacao do historico vem do contexto da transacao:
 * {@code set_config('app.motivo', ..., true)} e
 * {@code set_config('app.renovacao_id', ..., true)}, chamados antes do UPDATE.
 *
 * <p>Regras que continuam so no banco: venda FECHADA e produto recorrente
 * ({@code tg_contrato_validar}), um contrato por venda ({@code uk_contrato_venda}),
 * dia de vencimento entre 1 e 31 e obrigatorio em ATIVO/SUSPENSO, periodo e valor validos.
 */
@Entity
@Table(name = "contrato")
public class Contrato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venda_id", nullable = false, updatable = false)
    private Venda venda;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusContrato status = StatusContrato.PENDENTE;

    @Column(name = "data_inicio")
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(name = "valor_mensalidade", precision = 12, scale = 2)
    private BigDecimal valorMensalidade;

    @Column(name = "observacao", columnDefinition = "text")
    private String observacao;

    @Column(name = "dia_vencimento")
    private Short diaVencimento;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Generated(event = { EventType.INSERT, EventType.UPDATE })
    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    /** Exigido pelo JPA. */
    protected Contrato() {
    }

    /**
     * Cria o contrato PENDENTE. Os demais dados sao opcionais nesse estado e podem
     * ser preenchidos antes de gravar, entrando no historico de criacao.
     */
    public Contrato(Venda venda) {
        if (venda == null) {
            throw new IllegalArgumentException("Venda de origem e obrigatoria");
        }
        this.venda = venda;
    }

    @PreRemove
    private void impedirExclusao() {
        throw new IllegalStateException("Contrato nao pode ser excluido: use o status CANCELADO");
    }

    public Long getId() {
        return id;
    }

    public Venda getVenda() {
        return venda;
    }

    public StatusContrato getStatus() {
        return status;
    }

    public void setStatus(StatusContrato status) {
        this.status = status;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }

    public BigDecimal getValorMensalidade() {
        return valorMensalidade;
    }

    public void setValorMensalidade(BigDecimal valorMensalidade) {
        this.valorMensalidade = valorMensalidade;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public Short getDiaVencimento() {
        return diaVencimento;
    }

    public void setDiaVencimento(Short diaVencimento) {
        this.diaVencimento = diaVencimento;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
