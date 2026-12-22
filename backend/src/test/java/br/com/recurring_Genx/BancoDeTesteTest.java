package br.com.recurring_Genx;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Garante que os testes rodam num PostgreSQL descartavel, migrado do zero pelo Flyway. */
class BancoDeTesteTest extends IntegracaoPostgresTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Flyway flyway;

    @Autowired
    private PostgreSQLContainer container;

    @Test
    void executaTodasAsMigrationsDoZero() throws IOException {
        int arquivos = new PathMatchingResourcePatternResolver()
                .getResources("classpath:db/migration/V*__*.sql").length;
        MigrationInfo[] aplicadas = flyway.info().applied();

        assertThat(aplicadas).hasSize(arquivos);
        assertThat(aplicadas).allMatch(m -> m.getState() == MigrationState.SUCCESS);
        assertThat(aplicadas[0].getVersion().getVersion()).isEqualTo("1");
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(Arrays.stream(aplicadas).map(m -> m.getVersion().getVersion()))
                .contains(String.valueOf(arquivos));
    }

    @Test
    void usaOContainerENaoOBancoDeDesenvolvimento() throws SQLException {
        assertThat(container.isRunning()).isTrue();
        try (Connection conexao = dataSource.getConnection()) {
            String url = conexao.getMetaData().getURL();
            assertThat(url).startsWith(container.getJdbcUrl());
            assertThat(url).contains(":" + container.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/");
        }
        assertThat(jdbc.queryForObject("SELECT current_database()", String.class))
                .isEqualTo(container.getDatabaseName());
        assertThat(jdbc.queryForObject("SELECT current_user", String.class))
                .isEqualTo(container.getUsername());
        // O schema e criado pelo Flyway neste banco: o historico comeca na V1 deste processo.
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE installed_on < now() - interval '1 hour'",
                Integer.class)).isZero();
    }

    @Test
    void usaAMesmaVersaoPrincipalDoPostgresDoProjeto() {
        String versaoServidor = jdbc.queryForObject("SHOW server_version", String.class);
        String versaoImagem = TestcontainersConfiguration.IMAGEM_POSTGRES.split(":")[1].split("-")[0];
        assertThat(versaoServidor).startsWith(versaoImagem + ".");
    }
}
