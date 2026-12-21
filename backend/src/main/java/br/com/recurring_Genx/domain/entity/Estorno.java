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
 * Mapeamento da tabela {@code estorno_recebimento} (migrations V7 e V23).
 *
 * <p>Operacao inversa de um recebimento, que e mantido intacto. Um recebimento pode
 * ter varios estornos parciais. Registro imutavel: sem setters, {@code @Immutable} e
 * exclusao bloqueada. No banco, {@code tg_estorno_recebimento_imutavel} impede UPDATE
 * e DELETE.
 *
 * <p>Regras que continuam so no banco ({@code tg_estorno_recebimento_validar}): soma
 * dos estornos ate o valor do recebimento, com lock no recebimento contra estornos
 * concorrentes, e data do estorno nao anterior a do recebimento.
 */
@Entity
@Immutable
@Table(name = "estorno_recebimento")
public class Estorno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recebimento_id", nullable = false, updatable = false)
    private Recebimento recebimento;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal valor;

    @Column(name = "data_estorno", nullable = false, updatable = false)
    private LocalDate dataEstorno;

    @Column(name = "motivo", nullable = false, columnDefinition = "text", updatable = false)
    private String motivo;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    /** Exigido pelo JPA. */
    protected Estorno() {
    }

    public Estorno(Recebimento recebimento, BigDecimal valor, LocalDate dataEstorno, String motivo) {
        if (recebimento == null) {
            throw new IllegalArgumentException("Recebimento e obrigatorio");
        }
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("Valor do estorno deve ser maior que zero");
        }
        if (dataEstorno == null) {
            throw new IllegalArgumentException("Data do estorno e obrigatoria");
        }
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new IllegalArgumentException("Motivo do estorno e obrigatorio");
        }
        this.recebimento = recebimento;
        this.valor = valor;
        this.dataEstorno = dataEstorno;
        this.motivo = motivo;
    }

    @PreRemove
    private void impedirExclusao() {
        throw new IllegalStateException("Estorno nao pode ser excluido");
    }

    public Long getId() {
        return id;
    }

    public Recebimento getRecebimento() {
        return recebimento;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getDataEstorno() {
        return dataEstorno;
    }

    public String getMotivo() {
        return motivo;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }
}
