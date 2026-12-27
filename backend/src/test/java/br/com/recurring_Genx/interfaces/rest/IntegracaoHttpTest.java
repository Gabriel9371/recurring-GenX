package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.TestcontainersConfiguration;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base dos testes da API: sobe a aplicacao inteira numa porta aleatoria (servidor
 * real, sem mocks) e faz requisicoes HTTP de verdade. O banco e um PostgreSQL proprio
 * via Testcontainers; como em {@link IntegracaoComercialTest} (de onde vem os helpers
 * de dados), nada e apagado e cada teste cria os proprios dados.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "recurring-genx.teste.banco=http")
@Import(TestcontainersConfiguration.class)
public abstract class IntegracaoHttpTest extends IntegracaoComercialTest {

    protected static final String JSON = "application/json";
    protected static final String PROBLEM_JSON = "application/problem+json";

    /** Leitor independente do da aplicacao; decimais como BigDecimal para conferir a escala. */
    protected static final JsonMapper LEITOR = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .build();

    private static final HttpClient CLIENTE_HTTP = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int porta;

    /** Resposta HTTP: status, cabecalhos uteis e corpo (texto e JSON). */
    protected record Resposta(int status, String contentType, Optional<String> location, String corpo) {

        public JsonNode json() {
            return LEITOR.readTree(corpo);
        }

        public long id() {
            return json().get("id").asLong();
        }

        /**
         * Confere status e que o corpo e um Problem Details com o codigo esperado. O
         * {@code type} padrao ({@code about:blank}) e omitido pelo Spring, como o RFC permite.
         */
        public JsonNode problema(int statusEsperado, String codigo) {
            assertThat(status).as(corpo).isEqualTo(statusEsperado);
            assertThat(contentType).startsWith(PROBLEM_JSON);
            JsonNode problema = json();
            assertThat(problema.propertyNames()).as(corpo).contains("title", "status", "detail", "instance",
                    "codigo");
            assertThat(problema.get("status").asInt()).isEqualTo(statusEsperado);
            assertThat(problema.get("title").asString()).isNotBlank();
            assertThat(problema.get("detail").asString()).isNotBlank();
            assertThat(problema.get("codigo").asString()).isEqualTo(codigo);
            assertThat(problema.get("instance").asString()).startsWith("/");
            assertThat(corpo).doesNotContainIgnoringCase("exception").doesNotContainIgnoringCase("sql")
                    .doesNotContain("trace").doesNotContain("at br.com");
            return problema;
        }

        /** Campos com erro de validacao. */
        public List<String> camposComErro() {
            List<String> campos = new ArrayList<>();
            json().get("erros").forEach(erro -> campos.add(erro.get("campo").asString()));
            return campos;
        }
    }

    protected Resposta get(String caminho) {
        return enviar(requisicao(caminho).GET());
    }

    protected Resposta post(String caminho, String json) {
        return enviar(requisicao(caminho).header("Content-Type", JSON)
                .POST(HttpRequest.BodyPublishers.ofString(json == null ? "" : json)));
    }

    protected Resposta put(String caminho, String json) {
        return enviar(requisicao(caminho).header("Content-Type", JSON)
                .PUT(HttpRequest.BodyPublishers.ofString(json == null ? "" : json)));
    }

    protected Resposta enviar(String metodo, String caminho, String contentType, String corpo) {
        HttpRequest.Builder builder = requisicao(caminho);
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        return enviar(builder.method(metodo, corpo == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corpo)));
    }

    protected HttpRequest.Builder requisicao(String caminho) {
        return HttpRequest.newBuilder(uri(caminho)).header("Accept", JSON + ", " + PROBLEM_JSON);
    }

    protected URI uri(String caminho) {
        return URI.create("http://127.0.0.1:" + porta + caminho);
    }

    protected Resposta enviar(HttpRequest.Builder builder) {
        try {
            HttpResponse<String> resposta = CLIENTE_HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Resposta(resposta.statusCode(),
                    resposta.headers().firstValue("Content-Type").orElse(""),
                    resposta.headers().firstValue("Location"), resposta.body());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    // ---------------------------------------------------------------- dados via API

    protected long criarClienteViaApi(String nome) {
        Resposta resposta = post("/api/v1/clientes", """
                {"tipoPessoa": "FISICA", "nome": "%s"}
                """.formatted(nome));
        assertThat(resposta.status()).as(resposta.corpo()).isEqualTo(201);
        return resposta.id();
    }

    protected long criarVendaViaApi(long cliente, long produto, String mensalidade) {
        Resposta resposta = post("/api/v1/vendas", """
                {"clienteId": %d, "produtoId": %d, "valorMensalidade": %s}
                """.formatted(cliente, produto, mensalidade));
        assertThat(resposta.status()).as(resposta.corpo()).isEqualTo(201);
        return resposta.id();
    }

    /** Venda fechada pela API (produto RECORRENTE, regra de 10% da mensalidade em 1 parcela). Retorna o corpo. */
    protected JsonNode vendaFechadaViaApi(String mensalidade, int parcelas) {
        long cliente = criarClienteViaApi("Cliente API");
        long produto = novoProduto("RECORRENTE");
        regraPercentualMensalidade(produto, "10", parcelas);
        long venda = criarVendaViaApi(cliente, produto, mensalidade);
        Resposta fechada = post("/api/v1/vendas/" + venda + "/fechar", """
                {"dataVenda": "2026-03-10", "dataFechamento": "2026-03-10"}
                """);
        assertThat(fechada.status()).as(fechada.corpo()).isEqualTo(200);
        return fechada.json();
    }
}
