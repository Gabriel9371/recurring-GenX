package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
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
 * Mapeamento da tabela {@code regra_comissao} (migrations V4, V12, V16 e V26).
 *
 * <p>Regras que continuam no banco: parametros coerentes com o tipo de calculo
 * ({@code ck_regra_comissao_parametros}), uma regra ativa de cada tipo
 * (do fechamento e mensal) por produto em cada data
 * ({@code ex_regra_comissao_vigencia}), base compativel com o modelo do produto e
 * parametros congelados depois que a regra gera comissao
 * ({@code tg_regra_comissao_validar}).
 */
@Entity
@Table(name = "regra_comissao")
public class RegraComissao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * Coluna anulavel por compatibilidade com dados antigos, mas o banco exige
     * o produto em toda linha nova ou alterada ({@code ck_regra_comissao_produto_obrigatorio}).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "produto_id")
    private Produto produto;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "descricao", columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "base_calculo", nullable = false, length = 20)
    private BaseCalculoComissao baseCalculo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_calculo", nullable = false, length = 20)
    private TipoCalculoComissao tipoCalculo;

    /** Escala 0-100 (12,5% = 12.5000). */
    @Column(name = "percentual", precision = 7, scale = 4)
    private BigDecimal percentual;

    @Column(name = "valor_fixo", precision = 12, scale = 2)
    private BigDecimal valorFixo;

    @Column(name = "quantidade_parcelas", nullable = false)
    private int quantidadeParcelas;

    @Column(name = "vigencia_inicio", nullable = false)
    private LocalDate vigenciaInicio;

    @Column(name = "vigencia_fim")
    private LocalDate vigenciaFim;

    /** Mensal: gera uma comissao por mes enquanto o contrato da venda estiver ATIVO. */
    @Column(name = "recorrente", nullable = false)
    private boolean recorrente;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Generated(event = { EventType.INSERT, EventType.UPDATE })
    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    /** Exigido pelo JPA. */
    protected RegraComissao() {
    }

    /**
     * Cria uma regra com todos os dados que o banco exige. {@code percentual} e
     * {@code valorFixo} devem corresponder ao {@code tipoCalculo}: so o percentual
     * para PERCENTUAL, so o valor fixo para VALOR_FIXO e nenhum para VALOR_INTEGRAL.
     */
    public RegraComissao(Produto produto, String nome, BaseCalculoComissao baseCalculo,
            TipoCalculoComissao tipoCalculo, BigDecimal percentual, BigDecimal valorFixo,
            int quantidadeParcelas, LocalDate vigenciaInicio) {
        this.produto = produto;
        this.nome = nome;
        this.baseCalculo = baseCalculo;
        this.quantidadeParcelas = quantidadeParcelas;
        this.vigenciaInicio = vigenciaInicio;
        definirCalculo(tipoCalculo, percentual, valorFixo);
    }

    /**
     * Troca o tipo de calculo junto com seus parametros, que o banco exige
     * coerentes entre si ({@code ck_regra_comissao_parametros}).
     */
    public void definirCalculo(TipoCalculoComissao tipoCalculo, BigDecimal percentual, BigDecimal valorFixo) {
        this.tipoCalculo = tipoCalculo;
        this.percentual = percentual;
        this.valorFixo = valorFixo;
    }

    public Long getId() {
        return id;
    }

    public Produto getProduto() {
        return produto;
    }

    public void setProduto(Produto produto) {
        this.produto = produto;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public BaseCalculoComissao getBaseCalculo() {
        return baseCalculo;
    }

    public void setBaseCalculo(BaseCalculoComissao baseCalculo) {
        this.baseCalculo = baseCalculo;
    }

    public TipoCalculoComissao getTipoCalculo() {
        return tipoCalculo;
    }

    public BigDecimal getPercentual() {
        return percentual;
    }

    public BigDecimal getValorFixo() {
        return valorFixo;
    }

    public int getQuantidadeParcelas() {
        return quantidadeParcelas;
    }

    public void setQuantidadeParcelas(int quantidadeParcelas) {
        this.quantidadeParcelas = quantidadeParcelas;
    }

    public LocalDate getVigenciaInicio() {
        return vigenciaInicio;
    }

    public void setVigenciaInicio(LocalDate vigenciaInicio) {
        this.vigenciaInicio = vigenciaInicio;
    }

    public LocalDate getVigenciaFim() {
        return vigenciaFim;
    }

    public void setVigenciaFim(LocalDate vigenciaFim) {
        this.vigenciaFim = vigenciaFim;
    }

    public boolean isRecorrente() {
        return recorrente;
    }

    public void setRecorrente(boolean recorrente) {
        this.recorrente = recorrente;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
