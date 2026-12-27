package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpRequest;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/** CORS, documentacao OpenAPI e interface de rede. */
class ConfiguracaoApiTest extends IntegracaoHttpTest {

    private Resposta preflight(String origem) {
        return enviar(requisicao("/api/v1/clientes")
                .header("Origin", origem)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()));
    }

    @Test
    void corsPermiteOFrontendDeDesenvolvimentoERecusaOutrasOrigens() throws Exception {
        var permitido = enviarComCabecalhos(requisicao("/api/v1/clientes")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()));
        assertThat(permitido.statusCode()).isEqualTo(200);
        assertThat(permitido.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:5173");

        assertThat(preflight("http://site-malicioso.example").status()).isEqualTo(403);

        var criacao = enviarComCabecalhos(requisicao("/api/v1/clientes")
                .header("Origin", "http://localhost:5173")
                .header("Content-Type", JSON)
                .POST(HttpRequest.BodyPublishers.ofString("{\"tipoPessoa\": \"FISICA\", \"nome\": \"Cors\"}")));
        assertThat(criacao.statusCode()).isEqualTo(201);
        assertThat(criacao.headers().firstValue("Access-Control-Expose-Headers").orElse("")).contains("Location");
    }

    @Test
    void documentacaoOpenApiDisponivel() {
        Resposta docs = get("/v3/api-docs");
        assertThat(docs.status()).isEqualTo(200);
        JsonNode openapi = docs.json();
        assertThat(openapi.get("openapi").asString()).startsWith("3.");
        assertThat(openapi.get("info").get("title").asString()).isEqualTo("recurring_Genx API");
        assertThat(openapi.get("paths").propertyNames()).contains("/api/v1/clientes", "/api/v1/vendas/{id}/fechar",
                "/api/v1/contratos/{id}/historico", "/api/v1/recebimentos", "/api/v1/estornos", "/api/v1/renovacoes");
        // Recebimentos, estornos e renovacoes nao tem edicao nem exclusao documentadas.
        assertThat(openapi.get("paths").get("/api/v1/recebimentos/{id}").propertyNames()).containsExactly("get");
        assertThat(openapi.get("paths").get("/api/v1/renovacoes/{id}").propertyNames()).containsExactly("get");
        assertThat(docs.corpo()).doesNotContain("periodoValido");

        Resposta ui = enviar(requisicao("/swagger-ui/index.html").header("Accept", "text/html").GET());
        assertThat(ui.status()).isEqualTo(200);
        assertThat(ui.corpo()).containsIgnoringCase("swagger");
    }

    @Test
    void servidorEscutaSoNaInterfaceLocalPorPadrao(
            @org.springframework.beans.factory.annotation.Value("${server.address}") String endereco) {
        assertThat(endereco).isEqualTo("127.0.0.1");
    }

    private java.net.http.HttpResponse<String> enviarComCabecalhos(HttpRequest.Builder builder) throws Exception {
        return java.net.http.HttpClient.newHttpClient().send(builder.build(),
                java.net.http.HttpResponse.BodyHandlers.ofString());
    }
}
