package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * Formato do JSON: datas ISO-8601, valores monetarios decimais com a escala do banco,
 * campos exatamente os dos Response DTOs (nenhuma entidade JPA, proxy ou relacao).
 */
class ContratoJsonApiTest extends IntegracaoHttpTest {

    private static List<String> campos(JsonNode no) {
        List<String> nomes = new ArrayList<>();
        no.propertyNames().forEach(nomes::add);
        return nomes;
    }

    @Test
    void serializaDatasEValoresMonetarios() {
        JsonNode fechada = vendaFechadaViaApi("1234.50", 1);
        String corpoVenda = get("/api/v1/vendas/" + fechada.get("venda").get("id").asLong()).corpo();

        assertThat(corpoVenda).contains("\"valorMensalidade\":1234.50")
                .contains("\"dataVenda\":\"2026-03-10\"")
                .contains("\"valorUnico\":null")
                .doesNotContain("E+");
        JsonNode venda = LEITOR.readTree(corpoVenda);
        assertThat(venda.get("valorMensalidade").isNumber()).isTrue();
        assertThat(venda.get("valorMensalidade").decimalValue().scale()).isEqualTo(2);
        assertThat(venda.get("criadoEm").asString()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*(Z|[+-]\\d{2}:\\d{2})");

        String comissao = get("/api/v1/comissoes/" + fechada.get("comissao").get("id").asLong()).corpo();
        assertThat(comissao).contains("\"valorTotal\":123.45").contains("\"valorBase\":1234.50")
                .contains("\"percentual\":10.0000");
    }

    @Test
    void respostasExpoemSoOsCamposDosDtos() {
        JsonNode fechada = vendaFechadaViaApi("100.00", 1);
        long venda = fechada.get("venda").get("id").asLong();
        long contrato = post("/api/v1/contratos", "{\"vendaId\": %d}".formatted(venda)).id();

        assertThat(campos(get("/api/v1/contratos/" + contrato).json())).containsExactly(
                "id", "vendaId", "clienteId", "clienteNome", "produtoId", "produtoNome", "status", "dataInicio",
                "dataFim", "valorMensalidade", "diaVencimento", "observacao", "criadoEm", "atualizadoEm");
        assertThat(campos(get("/api/v1/vendas/" + venda).json())).containsExactly(
                "id", "clienteId", "clienteNome", "produtoId", "produtoNome", "negociacaoId", "status", "valorUnico",
                "valorAdesao", "valorMensalidade", "dataVenda", "dataFechamento", "dataCancelamento",
                "motivoCancelamento", "observacao", "criadoEm", "atualizadoEm");
        assertThat(campos(fechada.get("comissao"))).containsExactly(
                "id", "vendaId", "regraAplicada", "valorBase", "valorTotal", "status", "dataCancelamento",
                "motivoCancelamento", "parcelas", "criadoEm", "atualizadoEm");
        assertThat(campos(get("/api/v1/contratos/" + contrato + "/historico").json()))
                .containsExactly("conteudo", "pagina", "tamanho", "totalElementos", "totalPaginas");

        for (String caminho : List.of("/api/v1/contratos/" + contrato, "/api/v1/vendas/" + venda,
                "/api/v1/contratos/" + contrato + "/historico", "/api/v1/comissoes/" + fechada.get("comissao").get("id"))) {
            String corpo = get(caminho).corpo();
            assertThat(corpo).as(caminho).doesNotContain("hibernateLazyInitializer").doesNotContain("\"handler\"")
                    .doesNotContain("\"venda\":{").doesNotContain("\"cliente\":{").doesNotContain("\"produto\":{")
                    .doesNotContain("\"contrato\":{").doesNotContain("\"pageable\"");
        }
    }
}
