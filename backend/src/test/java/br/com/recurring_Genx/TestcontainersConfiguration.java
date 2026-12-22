package br.com.recurring_Genx;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * PostgreSQL descartavel para os testes, na mesma imagem do {@code compose.yaml}.
 *
 * <p>{@link ServiceConnection} substitui a conexao configurada em
 * {@code application.properties} (e no {@code .env}) pela do container, e o Flyway
 * roda as migrations do zero nele ao subir o contexto. O contexto do Spring e
 * reaproveitado entre as classes de teste, entao o container sobe uma vez por execucao.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    public static final String IMAGEM_POSTGRES = "postgres:18-alpine";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse(IMAGEM_POSTGRES));
    }
}
