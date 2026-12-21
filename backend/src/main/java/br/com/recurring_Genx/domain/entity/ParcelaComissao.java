package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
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
 * Mapeamento da tabela {@code parcela_comissao} (migration V6).
 *
 * <p>A comissao e fixa e a parcela nao pode ser excluida. Valor e data prevista so
 * mudam enquanto a comissao estiver ATIVA.
 *
 * <p>Regras que continuam so no banco: numero unico por comissao
 * ({@code uk_parcela_comissao_numero}), valor nao inferior ao ja recebido
 * ({@code tg_parcela_comissao_validar_valor}) e quantidade, numeracao 1..N e soma
 * iguais as da comissao, conferidas no COMMIT ({@code tg_parcela_comissao_verificar_parcelas}).
 */
@Entity
@Table(name = "parcela_comissao")
public class ParcelaComissao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comissao_id", nullable = false, updatable = false)
    private Comissao comissao;

    @Column(name = "numero", nullable = false, updatable = false)
    private Integer numero;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    /** Opcional: a data prevista de pagamento nem sempre e conhecida. */
    @Column(name = "data_prevista_pagamento")
    private LocalDate dataPrevistaPagamento;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Generated(event = { EventType.INSERT, EventType.UPDATE })
    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    /** Exigido pelo JPA. */
    protected ParcelaComissao() {
    }

    public ParcelaComissao(Comissao comissao, Integer numero, BigDecimal valor) {
        comissao.exigirAtiva("criar parcela");
        if (numero == null || numero < 1) {
            throw new IllegalArgumentException("Numero da parcela deve ser maior ou igual a 1");
        }
        exigirValorPositivo(valor);
        this.comissao = comissao;
        this.numero = numero;
        this.valor = valor;
    }

    private static void exigirValorPositivo(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("Valor da parcela deve ser maior que zero");
        }
    }

    @PreRemove
    private void impedirExclusao() {
        throw new IllegalStateException("Parcela de comissao nao pode ser excluida");
    }

    public Long getId() {
        return id;
    }

    public Comissao getComissao() {
        return comissao;
    }

    public Integer getNumero() {
        return numero;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        comissao.exigirAtiva("alterar valor da parcela");
        exigirValorPositivo(valor);
        this.valor = valor;
    }

    public LocalDate getDataPrevistaPagamento() {
        return dataPrevistaPagamento;
    }

    public void setDataPrevistaPagamento(LocalDate dataPrevistaPagamento) {
        comissao.exigirAtiva("alterar data prevista da parcela");
        this.dataPrevistaPagamento = dataPrevistaPagamento;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
