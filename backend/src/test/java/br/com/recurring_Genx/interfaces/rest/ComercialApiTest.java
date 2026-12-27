package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/** Negociacao, venda e comissao pela API. */
class ComercialApiTest extends IntegracaoHttpTest {

    @Test
    void criaConsultaPesquisaEAtualizaNegociacao() {
        long cliente = criarClienteViaApi("Cliente Negociacao");
        Resposta criada = post("/api/v1/negociacoes", """
                {"clienteId": %d, "titulo": "Plano anual", "dataInicio": "2026-02-01"}
                """.formatted(cliente));

        assertThat(criada.status()).isEqualTo(201);
        long id = criada.id();
        assertThat(criada.location()).hasValueSatisfying(l -> assertThat(l).endsWith("/api/v1/negociacoes/" + id));
        assertThat(criada.json().get("clienteNome").asString()).isEqualTo("Cliente Negociacao");
        assertThat(criada.json().get("dataInicio").asString()).isEqualTo("2026-02-01");

        assertThat(get("/api/v1/negociacoes/" + id).json().get("titulo").asString()).isEqualTo("Plano anual");
        assertThat(get("/api/v1/negociacoes?clienteId=" + cliente + "&titulo=anual").json().get("totalElementos")
                .asLong()).isEqualTo(1);

        Resposta atualizada = put("/api/v1/negociacoes/" + id, """
                {"titulo": "Plano bienal", "descricao": "renegociado", "dataInicio": "2026-02-15"}
                """);
        assertThat(atualizada.status()).isEqualTo(200);
        assertThat(atualizada.json().get("titulo").asString()).isEqualTo("Plano bienal");

        long produto = novoProduto("RECORRENTE");
        long venda = criarVendaViaApi(cliente, produto, "50.00");
        Resposta vinculada = put("/api/v1/negociacoes/" + id + "/vendas/" + venda, null);
        assertThat(vinculada.json().get("negociacaoId").asLong()).isEqualTo(id);
        assertThat(get("/api/v1/negociacoes/" + id + "/vendas").json().findValues("id"))
                .extracting(JsonNode::asLong).containsExactly(venda);

        post("/api/v1/negociacoes", "{\"clienteId\": 999999999, \"titulo\": \"x\", \"dataInicio\": \"2026-01-01\"}")
                .problema(404, "RECURSO_NAO_ENCONTRADO");
        post("/api/v1/negociacoes", "{\"clienteId\": 0, \"titulo\": \"\"}").problema(400, "DADOS_INVALIDOS");
    }

    @Test
    void criaEFechaVendaGerandoComissao() {
        long cliente = criarClienteViaApi("Cliente Venda");
        long produto = novoProduto("RECORRENTE");
        regraPercentualMensalidade(produto, "10", 3);

        Resposta criada = post("/api/v1/vendas", """
                {"clienteId": %d, "produtoId": %d, "valorMensalidade": 1000.00, "observacao": "nova"}
                """.formatted(cliente, produto));
        assertThat(criada.status()).isEqualTo(201);
        long venda = criada.id();
        assertThat(criada.json().get("status").asString()).isEqualTo("EM_NEGOCIACAO");

        get("/api/v1/vendas/" + venda + "/comissao").problema(404, "RECURSO_NAO_ENCONTRADO");

        Resposta fechada = post("/api/v1/vendas/" + venda + "/fechar", """
                {"dataVenda": "2026-03-10", "dataFechamento": "2026-03-11"}
                """);
        assertThat(fechada.status()).as(fechada.corpo()).isEqualTo(200);
        JsonNode corpo = fechada.json();
        assertThat(corpo.get("venda").get("status").asString()).isEqualTo("FECHADA");
        assertThat(corpo.get("venda").get("dataFechamento").asString()).isEqualTo("2026-03-11");
        JsonNode comissao = corpo.get("comissao");
        assertThat(comissao.get("valorTotal").decimalValue()).isEqualByComparingTo("100.00");
        assertThat(comissao.get("parcelas")).hasSize(3);
        assertThat(comissao.get("parcelas").findValues("valor")).extracting(JsonNode::decimalValue)
                .extracting(Object::toString).containsExactly("33.33", "33.33", "33.34");
        assertThat(comissao.get("regraAplicada").get("percentual").decimalValue()).isEqualByComparingTo("10");

        long comissaoId = comissao.get("id").asLong();
        assertThat(get("/api/v1/vendas/" + venda + "/comissao").json().get("id").asLong()).isEqualTo(comissaoId);
        assertThat(get("/api/v1/comissoes/" + comissaoId).json().get("status").asString()).isEqualTo("ATIVA");
        assertThat(get("/api/v1/comissoes/" + comissaoId + "/parcelas").json()).hasSize(3);

        // Regras de negocio do service viram 409.
        post("/api/v1/vendas/" + venda + "/fechar", "{\"dataVenda\": \"2026-03-10\", \"dataFechamento\": \"2026-03-10\"}")
                .problema(409, "REGRA_NEGOCIO");
        put("/api/v1/vendas/" + venda, """
                {"clienteId": %d, "produtoId": %d, "valorMensalidade": 1.00}
                """.formatted(cliente, produto)).problema(409, "REGRA_NEGOCIO");
        post("/api/v1/vendas/" + venda + "/cancelar", "{\"dataCancelamento\": \"2026-04-01\", \"motivo\": \"x\"}")
                .problema(409, "REGRA_NEGOCIO");

        Resposta observacao = put("/api/v1/vendas/" + venda + "/observacao", "{\"observacao\": \"ajuste\"}");
        assertThat(observacao.json().get("observacao").asString()).isEqualTo("ajuste");
    }

    @Test
    void fechamentoSemRegraVigenteDesfazTudo() {
        long venda = criarVendaViaApi(criarClienteViaApi("Sem regra"), novoProduto("RECORRENTE"), "10.00");

        post("/api/v1/vendas/" + venda + "/fechar", "{\"dataVenda\": \"2026-03-10\", \"dataFechamento\": \"2026-03-10\"}")
                .problema(409, "REGRA_NEGOCIO");
        assertThat(get("/api/v1/vendas/" + venda).json().get("status").asString()).isEqualTo("EM_NEGOCIACAO");
    }

    @Test
    void cancelaComissaoEVendaEmSequencia() {
        JsonNode fechada = vendaFechadaViaApi("200.00", 1);
        long venda = fechada.get("venda").get("id").asLong();
        long comissao = fechada.get("comissao").get("id").asLong();

        Resposta cancelada = post("/api/v1/comissoes/" + comissao + "/cancelar",
                "{\"dataCancelamento\": \"2026-04-01\", \"motivo\": \"desistencia\"}");
        assertThat(cancelada.json().get("status").asString()).isEqualTo("CANCELADA");
        assertThat(cancelada.json().get("dataCancelamento").asString()).isEqualTo("2026-04-01");

        Resposta vendaCancelada = post("/api/v1/vendas/" + venda + "/cancelar",
                "{\"dataCancelamento\": \"2026-04-01\", \"motivo\": \"desistencia\"}");
        assertThat(vendaCancelada.json().get("status").asString()).isEqualTo("CANCELADA");

        post("/api/v1/comissoes/" + comissao + "/cancelar", "{\"dataCancelamento\": \"2026-04-01\"}")
                .problema(400, "DADOS_INVALIDOS");
    }

    @Test
    void perdeVenda() {
        long venda = criarVendaViaApi(criarClienteViaApi("Perdida"), novoProduto("RECORRENTE"), "10.00");

        assertThat(post("/api/v1/vendas/" + venda + "/perder", null).json().get("status").asString())
                .isEqualTo("PERDIDA");
        post("/api/v1/vendas/" + venda + "/perder", null).problema(409, "REGRA_NEGOCIO");
    }

    @Test
    void pesquisaVendasComFiltros() {
        long cliente = criarClienteViaApi("Filtro Vendas");
        long produto = novoProduto("RECORRENTE");
        long primeira = criarVendaViaApi(cliente, produto, "10.00");
        long segunda = criarVendaViaApi(cliente, produto, "20.00");
        post("/api/v1/vendas/" + primeira + "/perder", null);

        JsonNode todas = get("/api/v1/vendas?clienteId=" + cliente).json();
        assertThat(todas.get("conteudo").findValues("id")).extracting(JsonNode::asLong)
                .containsExactly(segunda, primeira);
        assertThat(get("/api/v1/vendas?clienteId=" + cliente + "&status=PERDIDA").json().get("conteudo")
                .findValues("id")).extracting(JsonNode::asLong).containsExactly(primeira);

        Resposta intervalo = get("/api/v1/vendas?dataVendaDe=2026-05-01&dataVendaAte=2026-04-01");
        intervalo.problema(400, "DADOS_INVALIDOS");
        assertThat(intervalo.camposComErro()).containsExactly("intervaloValido");
        assertThat(get("/api/v1/vendas?status=INEXISTENTE").camposComErro()).containsExactly("status");
    }

    @Test
    void valoresMonetariosInvalidosResponde400() {
        long cliente = criarClienteViaApi("Valores");
        long produto = novoProduto("RECORRENTE");

        Resposta resposta = post("/api/v1/vendas", """
                {"clienteId": %d, "produtoId": %d, "valorMensalidade": 10.123, "valorAdesao": -1}
                """.formatted(cliente, produto));
        resposta.problema(400, "DADOS_INVALIDOS");
        assertThat(resposta.camposComErro()).containsExactlyInAnyOrder("valorMensalidade", "valorAdesao");
    }
}
