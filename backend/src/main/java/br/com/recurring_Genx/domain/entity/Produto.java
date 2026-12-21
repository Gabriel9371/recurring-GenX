package br.com.recurring_Genx.domain.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import br.com.recurring_Genx.domain.enums.ModeloCobranca;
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
 * Mapeamento da tabela {@code produto} (migration V3).
 *
 * <p>Regras que continuam no banco: precos compativeis com o modelo de cobranca
 * ({@code ck_produto_precos_modelo}), hierarquia sem ciclos
 * ({@code tg_produto_validar_hierarquia}) e modelo de cobranca imutavel quando ha
 * vendas ou regras incompativeis ({@code tg_produto_validar_modelo}).
 */
@Entity
@Table(name = "produto")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "produto_pai_id")
    private Produto produtoPai;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "descricao", columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "modelo_cobranca", nullable = false, length = 20)
    private ModeloCobranca modeloCobranca;

    @Column(name = "preco_padrao_unico", precision = 12, scale = 2)
    private BigDecimal precoPadraoUnico;

    @Column(name = "preco_padrao_adesao", precision = 12, scale = 2)
    private BigDecimal precoPadraoAdesao;

    @Column(name = "preco_padrao_mensalidade", precision = 12, scale = 2)
    private BigDecimal precoPadraoMensalidade;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Generated(event = { EventType.INSERT, EventType.UPDATE })
    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    /** Exigido pelo JPA. */
    protected Produto() {
    }

    public Produto(Categoria categoria, String nome, ModeloCobranca modeloCobranca) {
        this.categoria = categoria;
        this.nome = nome;
        this.modeloCobranca = modeloCobranca;
    }

    public Long getId() {
        return id;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Produto getProdutoPai() {
        return produtoPai;
    }

    public void setProdutoPai(Produto produtoPai) {
        this.produtoPai = produtoPai;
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

    public ModeloCobranca getModeloCobranca() {
        return modeloCobranca;
    }

    public void setModeloCobranca(ModeloCobranca modeloCobranca) {
        this.modeloCobranca = modeloCobranca;
    }

    public BigDecimal getPrecoPadraoUnico() {
        return precoPadraoUnico;
    }

    public void setPrecoPadraoUnico(BigDecimal precoPadraoUnico) {
        this.precoPadraoUnico = precoPadraoUnico;
    }

    public BigDecimal getPrecoPadraoAdesao() {
        return precoPadraoAdesao;
    }

    public void setPrecoPadraoAdesao(BigDecimal precoPadraoAdesao) {
        this.precoPadraoAdesao = precoPadraoAdesao;
    }

    public BigDecimal getPrecoPadraoMensalidade() {
        return precoPadraoMensalidade;
    }

    public void setPrecoPadraoMensalidade(BigDecimal precoPadraoMensalidade) {
        this.precoPadraoMensalidade = precoPadraoMensalidade;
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
