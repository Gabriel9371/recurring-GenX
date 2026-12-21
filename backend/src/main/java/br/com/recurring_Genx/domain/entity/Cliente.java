package br.com.recurring_Genx.domain.entity;

import java.time.OffsetDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import br.com.recurring_Genx.domain.enums.TipoPessoa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Mapeamento da tabela {@code cliente} (migration V2).
 *
 * <p>{@code criado_em} e {@code atualizado_em} pertencem ao banco: o DEFAULT now()
 * e o trigger {@code tg_cliente_atualizado_em} os preenchem, e o Hibernate apenas
 * le os valores gerados.
 */
@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pessoa", nullable = false, length = 10)
    private TipoPessoa tipoPessoa;

    @Column(name = "nome", nullable = false, length = 200)
    private String nome;

    /** CPF (11 digitos) ou CNPJ (14 posicoes), sem mascara. */
    @Column(name = "documento", length = 14)
    private String documento;

    @Column(name = "email", length = 254)
    private String email;

    @Column(name = "telefone", length = 20)
    private String telefone;

    @Column(name = "observacao", columnDefinition = "text")
    private String observacao;

    /** Deve andar junto com {@link #inativadoEm} ({@code ck_cliente_inativacao}). */
    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Column(name = "inativado_em")
    private OffsetDateTime inativadoEm;

    @Generated(event = EventType.INSERT)
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Generated(event = { EventType.INSERT, EventType.UPDATE })
    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    /** Exigido pelo JPA. */
    protected Cliente() {
    }

    public Cliente(TipoPessoa tipoPessoa, String nome) {
        this.tipoPessoa = tipoPessoa;
        this.nome = nome;
    }

    /** Inativa o cliente, mantendo ativo e inativado_em coerentes. */
    public void inativar() {
        if (ativo) {
            this.ativo = false;
            this.inativadoEm = OffsetDateTime.now();
        }
    }

    /** Reativa o cliente, limpando inativado_em. */
    public void reativar() {
        this.ativo = true;
        this.inativadoEm = null;
    }

    public Long getId() {
        return id;
    }

    public TipoPessoa getTipoPessoa() {
        return tipoPessoa;
    }

    public void setTipoPessoa(TipoPessoa tipoPessoa) {
        this.tipoPessoa = tipoPessoa;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public OffsetDateTime getInativadoEm() {
        return inativadoEm;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
