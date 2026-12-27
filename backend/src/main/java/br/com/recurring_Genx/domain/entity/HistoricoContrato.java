package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Immutable;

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
 * Mapeamento da tabela {@code historico_contrato} (migrations V8, V13 e V18).
 *
 * <p>Somente leitura. As linhas sao geradas pelo trigger {@code tg_contrato_historico}
 * a cada INSERT e UPDATE de contrato; a aplicacao nao cria, altera nem exclui
 * historico. Sem construtor publico, sem setters, {@code @Immutable} e exclusao
 * bloqueada. No banco, {@code tg_historico_contrato_imutavel} impede UPDATE e DELETE.
 *
 * <p>A FK de renovacao e composta no banco, (renovacao_id, contrato_id), garantindo
 * renovacao do mesmo contrato. Aqui so renovacao_id e mapeado, porque contrato_id
 * ja pertence a {@link #contrato}.
 */
@Entity
@Immutable
@Table(name = "historico_contrato")
public class HistoricoContrato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrato_id", nullable = false)
    private Contrato contrato;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "renovacao_id")
    private Renovacao renovacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_anterior", length = 20)
    private StatusContrato statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_novo", length = 20)
    private StatusContrato statusNovo;

    @Column(name = "descricao", nullable = false, columnDefinition = "text")
    private String descricao;

    /** Preenchido pelo DEFAULT now() do banco. */
    @Column(name = "ocorrido_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime ocorridoEm;

    @Column(name = "motivo", columnDefinition = "text")
    private String motivo;

    @Column(name = "valor_mensalidade_anterior", precision = 12, scale = 2)
    private BigDecimal valorMensalidadeAnterior;

    @Column(name = "valor_mensalidade_novo", precision = 12, scale = 2)
    private BigDecimal valorMensalidadeNovo;

    @Column(name = "dia_vencimento_anterior")
    private Short diaVencimentoAnterior;

    @Column(name = "dia_vencimento_novo")
    private Short diaVencimentoNovo;

    @Column(name = "data_inicio_anterior")
    private LocalDate dataInicioAnterior;

    @Column(name = "data_inicio_novo")
    private LocalDate dataInicioNovo;

    @Column(name = "data_fim_anterior")
    private LocalDate dataFimAnterior;

    @Column(name = "data_fim_novo")
    private LocalDate dataFimNovo;

    /** Exigido pelo JPA. Historico nao e criado pela aplicacao. */
    protected HistoricoContrato() {
    }

    @PreRemove
    private void impedirExclusao() {
        throw new IllegalStateException("Historico de contrato nao pode ser excluido");
    }

    public Long getId() {
        return id;
    }

    public Contrato getContrato() {
        return contrato;
    }

    public Renovacao getRenovacao() {
        return renovacao;
    }

    public StatusContrato getStatusAnterior() {
        return statusAnterior;
    }

    public StatusContrato getStatusNovo() {
        return statusNovo;
    }

    public String getDescricao() {
        return descricao;
    }

    public OffsetDateTime getOcorridoEm() {
        return ocorridoEm;
    }

    public String getMotivo() {
        return motivo;
    }

    public BigDecimal getValorMensalidadeAnterior() {
        return valorMensalidadeAnterior;
    }

    public BigDecimal getValorMensalidadeNovo() {
        return valorMensalidadeNovo;
    }

    public Short getDiaVencimentoAnterior() {
        return diaVencimentoAnterior;
    }

    public Short getDiaVencimentoNovo() {
        return diaVencimentoNovo;
    }

    public LocalDate getDataInicioAnterior() {
        return dataInicioAnterior;
    }

    public LocalDate getDataInicioNovo() {
        return dataInicioNovo;
    }

    public LocalDate getDataFimAnterior() {
        return dataFimAnterior;
    }

    public LocalDate getDataFimNovo() {
        return dataFimNovo;
    }
}
