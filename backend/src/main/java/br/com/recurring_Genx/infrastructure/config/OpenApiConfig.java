package br.com.recurring_Genx.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/** Documentacao OpenAPI (springdoc). Swagger UI em {@code /swagger-ui.html}. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    OpenAPI recurringGenxOpenApi() {
        return new OpenAPI().info(new Info()
                .title("recurring_Genx API")
                .version("v1")
                .description("""
                        API REST do recurring_Genx (Sales Manager).

                        **Sem autenticacao nesta versao**: uso apenas local. Nao exponha a aplicacao \
                        publicamente antes de definir o modelo de usuarios e acesso.

                        Erros seguem Problem Details (RFC 9457, `application/problem+json`), com as \
                        propriedades extras `codigo` e, em erros de validacao, `erros` (campo e mensagem).
                        Datas em ISO-8601 (`2026-03-10`); valores monetarios como numeros decimais \
                        com ate 2 casas."""));
    }
}
