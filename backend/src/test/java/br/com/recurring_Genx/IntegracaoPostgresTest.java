package br.com.recurring_Genx;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Base dos testes de integracao: contexto completo sobre o PostgreSQL do
 * Testcontainers. Os testes nao rodam dentro de transacao (as escritas sao
 * confirmadas de verdade, como em producao); por isso as tabelas usadas sao
 * limpas antes de cada teste.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class IntegracaoPostgresTest {

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void limparTabelas() {
        jdbc.update("DELETE FROM regra_comissao");
        jdbc.update("DELETE FROM produto WHERE produto_pai_id IS NOT NULL");
        jdbc.update("DELETE FROM produto");
        jdbc.update("DELETE FROM categoria");
        jdbc.update("DELETE FROM cliente");
    }

    protected Long inserirCategoria(String nome, boolean ativo) {
        return jdbc.queryForObject(
                "INSERT INTO categoria (nome, ativo) VALUES (?, ?) RETURNING id", Long.class, nome, ativo);
    }

    protected Long inserirProduto(Long categoriaId, Long produtoPaiId, String nome, String modeloCobranca,
            boolean ativo) {
        return jdbc.queryForObject("""
                INSERT INTO produto (categoria_id, produto_pai_id, nome, modelo_cobranca, ativo)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, Long.class, categoriaId, produtoPaiId, nome, modeloCobranca, ativo);
    }

    /** Regra PERCENTUAL sobre mensalidade (compativel com produto RECORRENTE). */
    protected Long inserirRegraMensalidade(Long produtoId, String nome, String inicio, String fim, boolean ativo) {
        return jdbc.queryForObject("""
                INSERT INTO regra_comissao (produto_id, nome, base_calculo, tipo_calculo, percentual,
                                            quantidade_parcelas, vigencia_inicio, vigencia_fim, ativo)
                VALUES (?, ?, 'MENSALIDADE', 'PERCENTUAL', 10, 1, ?::date, ?::date, ?) RETURNING id
                """, Long.class, produtoId, nome, inicio, fim, ativo);
    }
}
