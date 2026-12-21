package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.Immutable;
import org.hibernate.generator.EventType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreRemove;
import jakarta.persistence.Table;

/**
 * Mapeamento da tabela {@code renovacao} (migrations V8 e V18).
 *
 * <p>Append-only: sem setters, {@code @Immutable} (o Hibernate nunca gera UPDATE) e
 * exclusao bloqueada. No banco, {@code tg_renovacao_imutavel} impede UPDATE e DELETE.
 *
 * <p>O numero e informado por quem cria a renovacao; a unicidade por contrato
 * ({@code uk_renovacao_numero}), o numero minimo, o periodo e os valores sao
 * validados pelo banco.
 */
@Entity
@Immutable
@Table(name = "renovacao")
public class Renovacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrato_id", nullable = false, updatable = false)
    private Contrato contrato;

    @Column(name = "numero", nullable = false, updatable = false)
    private Integer numero;

    @Column(name = "data_renovacao", nullable = false, updatable = false)
    private LocalDate dataRenovacao;

    @Column(name = "periodo_inicio", nullable = false, updatable = false)
    private LocalDate periodoInicio;

    @Column(name = "periodo_fim", updatable = false)
    private LocalDate periodoFim;

    @Column(name = "valor_mensalidade_anterior", precision = 12, scale = 2, updatable = false)
    private BigDecimal valorMensalidadeAnterior;

    @Column(name = "valor_mensalidade_novo", precision = 12, scale = 2, updatable = false)
    private BigDecimal valorMensalidadeNovo;

    @Column(name = "observacao", columnDefinition = "text", updatable = false)
    private String observacao;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    /** Exigido pelo JPA. */
    protected Renovacao() {
    }

    /**
     * @param periodoFim               opcional (periodo em aberto)
     * @param valorMensalidadeAnterior opcional
     * @param valorMensalidadeNovo     opcional
     * @param observacao               opcional
     */
    public Renovacao(Contrato contrato, Integer numero, LocalDate dataRenovacao, LocalDate periodoInicio,
            LocalDate periodoFim, BigDecimal valorMensalidadeAnterior, BigDecimal valorMensalidadeNovo,
            String observacao) {
        if (contrato == null) {
            throw new IllegalArgumentException("Contrato e obrigatorio");
        }
        if (numero == null) {
            throw new IllegalArgumentException("Numero da renovacao e obrigatorio");
        }
        if (dataRenovacao == null) {
            throw new IllegalArgumentException("Data da renovacao e obrigatoria");
        }
        if (periodoInicio == null) {
            throw new IllegalArgumentException("Inicio do periodo e obrigatorio");
        }
        this.contrato = contrato;
        this.numero = numero;
        this.dataRenovacao = dataRenovacao;
        this.periodoInicio = periodoInicio;
        this.periodoFim = periodoFim;
        this.valorMensalidadeAnterior = valorMensalidadeAnterior;
        this.valorMensalidadeNovo = valorMensalidadeNovo;
        this.observacao = observacao;
    }

    @PreRemove
    private void impedirExclusao() {
        throw new IllegalStateException("Renovacao nao pode ser excluida");
    }

    public Long getId() {
        return id;
    }

    public Contrato getContrato() {
        return contrato;
    }

    public Integer getNumero() {
        return numero;
    }

    public LocalDate getDataRenovacao() {
        return dataRenovacao;
    }

    public LocalDate getPeriodoInicio() {
        return periodoInicio;
    }

    public LocalDate getPeriodoFim() {
        return periodoFim;
    }

    public BigDecimal getValorMensalidadeAnterior() {
        return valorMensalidadeAnterior;
    }

    public BigDecimal getValorMensalidadeNovo() {
        return valorMensalidadeNovo;
    }

    public String getObservacao() {
        return observacao;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }
}
