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
 * Mapeamento da tabela {@code recebimento} (migration V7).
 *
 * <p>Registro imutavel: sem setters, {@code @Immutable} (o Hibernate nunca gera
 * UPDATE) e exclusao bloqueada. No banco, {@code tg_recebimento_imutavel} impede
 * UPDATE e DELETE.
 *
 * <p>Regras que continuam so no banco ({@code tg_recebimento_validar}): soma liquida
 * dos recebimentos dentro do valor da parcela, com lock na parcela contra
 * recebimentos concorrentes, e nenhum recebimento em comissao cancelada.
 */
@Entity
@Immutable
@Table(name = "recebimento")
public class Recebimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parcela_comissao_id", nullable = false, updatable = false)
    private ParcelaComissao parcelaComissao;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal valor;

    @Column(name = "data_recebimento", nullable = false, updatable = false)
    private LocalDate dataRecebimento;

    @Column(name = "observacao", columnDefinition = "text", updatable = false)
    private String observacao;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    /** Exigido pelo JPA. */
    protected Recebimento() {
    }

    public Recebimento(ParcelaComissao parcelaComissao, BigDecimal valor, LocalDate dataRecebimento, String observacao) {
        if (parcelaComissao == null) {
            throw new IllegalArgumentException("Parcela de comissao e obrigatoria");
        }
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("Valor do recebimento deve ser maior que zero");
        }
        if (dataRecebimento == null) {
            throw new IllegalArgumentException("Data do recebimento e obrigatoria");
        }
        this.parcelaComissao = parcelaComissao;
        this.valor = valor;
        this.dataRecebimento = dataRecebimento;
        this.observacao = observacao;
    }

    @PreRemove
    private void impedirExclusao() {
        throw new IllegalStateException("Recebimento nao pode ser excluido: registre um estorno");
    }

    public Long getId() {
        return id;
    }

    public ParcelaComissao getParcelaComissao() {
        return parcelaComissao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getDataRecebimento() {
        return dataRecebimento;
    }

    public String getObservacao() {
        return observacao;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }
}
