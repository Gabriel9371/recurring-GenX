package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

class ClienteCatalogoApiTest extends IntegracaoHttpTest {

    private static String documentoUnico() {
        // CNPJ ficticio com mascara: 14 digitos unicos por teste.
        String d = String.format("%014d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000_000_000L);
        return d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/" + d.substring(8, 12) + "-"
                + d.substring(12);
    }

    @Test
    void criaConsultaEAtualizaCliente() {
        String documento = documentoUnico();
        Resposta criado = post("/api/v1/clientes", """
                {"tipoPessoa": "JURIDICA", "nome": "  Acme Ltda  ", "documento": "%s",
                 "email": "contato@acme.example", "telefone": "11 99999-0000"}
                """.formatted(documento));

        assertThat(criado.status()).isEqualTo(201);
        assertThat(criado.contentType()).startsWith(JSON);
        long id = criado.id();
        assertThat(criado.location()).contains(uri("/api/v1/clientes/" + id).toString());
        JsonNode corpo = criado.json();
        assertThat(corpo.get("nome").asString()).isEqualTo("Acme Ltda");
        assertThat(corpo.get("documento").asString()).isEqualTo(documento.replaceAll("\\D", ""));
        assertThat(corpo.get("ativo").asBoolean()).isTrue();
        assertThat(corpo.get("criadoEm").asString()).matches("\\d{4}-\\d{2}-\\d{2}T.*(Z|[+-]\\d{2}:\\d{2})");

        assertThat(get(criado.location().orElseThrow().replaceFirst("^http://[^/]+", "")).json()).isEqualTo(corpo);
        assertThat(get("/api/v1/clientes/por-documento?documento=" + documento.replaceAll("\\D", "")).id())
                .isEqualTo(id);

        Resposta atualizado = put("/api/v1/clientes/" + id, """
                {"tipoPessoa": "JURIDICA", "nome": "Acme S.A.", "documento": "%s"}
                """.formatted(documento));
        assertThat(atualizado.status()).isEqualTo(200);
        assertThat(atualizado.json().get("nome").asString()).isEqualTo("Acme S.A.");
        assertThat(atualizado.json().get("email").isNull()).isTrue();

        assertThat(post("/api/v1/clientes/" + id + "/inativar", null).json().get("ativo").asBoolean()).isFalse();
        assertThat(post("/api/v1/clientes/" + id + "/ativar", null).json().get("ativo").asBoolean()).isTrue();
    }

    @Test
    void pesquisaPaginadaPorNome() {
        String marcador = "Pesq" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 1; i <= 3; i++) {
            criarClienteViaApi(marcador + " " + i);
        }

        JsonNode pagina = get("/api/v1/clientes?busca=" + marcador + "&pagina=0&tamanho=2").json();

        assertThat(pagina.get("totalElementos").asLong()).isEqualTo(3);
        assertThat(pagina.get("totalPaginas").asInt()).isEqualTo(2);
        assertThat(pagina.get("pagina").asInt()).isZero();
        assertThat(pagina.get("tamanho").asInt()).isEqualTo(2);
        assertThat(pagina.get("conteudo")).hasSize(2);
        assertThat(pagina.get("conteudo").get(0).get("nome").asString()).isEqualTo(marcador + " 1");
        assertThat(get("/api/v1/clientes?busca=" + marcador + "&pagina=1&tamanho=2").json().get("conteudo"))
                .hasSize(1);
    }

    @Test
    void validacaoDoCorpoResponde400ComOsCampos() {
        Resposta resposta = post("/api/v1/clientes", """
                {"nome": " ", "email": "nao-e-email", "telefone": "123456789012345678901"}
                """);

        JsonNode problema = resposta.problema(400, "DADOS_INVALIDOS");
        assertThat(resposta.camposComErro()).containsExactlyInAnyOrder("tipoPessoa", "nome", "email", "telefone");
        assertThat(problema.get("erros").get(0).get("mensagem").asString()).isNotBlank();
        assertThat(problema.get("instance").asString()).isEqualTo("/api/v1/clientes");
    }

    @Test
    void mensagensDeValidacaoEmPortugues() {
        Resposta resposta = post("/api/v1/clientes", "{\"tipoPessoa\": \"FISICA\"}");

        resposta.problema(400, "DADOS_INVALIDOS");
        assertThat(resposta.json().get("erros").get(0).get("mensagem").asString()).isEqualTo("não deve estar em branco");
    }

    @Test
    void jsonInvalidoOuEnumInexistenteResponde400SemDetalhesInternos() {
        Resposta enumInvalido = post("/api/v1/clientes", "{\"tipoPessoa\": \"ALIENIGENA\", \"nome\": \"X\"}");
        assertThat(enumInvalido.problema(400, "REQUISICAO_INVALIDA").get("detail").asString())
                .isEqualTo("Valor inválido para o campo 'tipoPessoa'");

        Resposta malformado = post("/api/v1/clientes", "{\"nome\": ");
        assertThat(malformado.problema(400, "REQUISICAO_INVALIDA").get("detail").asString())
                .isEqualTo("Corpo da requisição ausente ou com JSON inválido");
        assertThat(malformado.corpo()).doesNotContain("jackson");

        enviar("POST", "/api/v1/clientes", "text/plain", "x").problema(415, "REQUISICAO_INVALIDA");
    }

    @Test
    void parametrosDeConsultaInvalidosResponde400() {
        assertThat(get("/api/v1/clientes?tamanho=101").problema(400, "DADOS_INVALIDOS").get("erros").get(0)
                .get("campo").asString()).isEqualTo("tamanho");
        get("/api/v1/clientes?pagina=-1").problema(400, "DADOS_INVALIDOS");
        assertThat(get("/api/v1/clientes/abc").problema(400, "REQUISICAO_INVALIDA").get("detail").asString())
                .isEqualTo("Valor inválido para o parâmetro 'id'");
        get("/api/v1/clientes/por-documento").problema(400, "REQUISICAO_INVALIDA");
    }

    @Test
    void recursoInexistenteResponde404() {
        assertThat(get("/api/v1/clientes/999999999").problema(404, "RECURSO_NAO_ENCONTRADO").get("detail")
                .asString()).contains("Cliente").contains("999999999");
        get("/api/v1/rota-que-nao-existe").problema(404, "RECURSO_NAO_ENCONTRADO");
        get("/api/v1/clientes/por-documento?documento=00000000000000").problema(404, "RECURSO_NAO_ENCONTRADO");
    }

    @Test
    void documentoDuplicadoResponde409() {
        String documento = documentoUnico();
        String corpo = "{\"tipoPessoa\": \"JURIDICA\", \"nome\": \"Dup\", \"documento\": \"%s\"}".formatted(documento);
        assertThat(post("/api/v1/clientes", corpo).status()).isEqualTo(201);

        JsonNode problema = post("/api/v1/clientes", corpo).problema(409, "UNICIDADE");
        assertThat(problema.get("detail").asString()).doesNotContain("uk_").doesNotContain("duplicate");
    }

    @Test
    void metodoNaoSuportadoResponde405() {
        enviar("DELETE", "/api/v1/clientes/1", null, null).problema(405, "REQUISICAO_INVALIDA");
    }

    @Test
    void consultaCategoriasProdutosERegraVigente() {
        long produto = novoProduto("RECORRENTE");
        regraPercentualMensalidade(produto, "12.5", 3);
        String categoria = jdbc.queryForObject("SELECT c.nome FROM categoria c JOIN produto p ON p.categoria_id = c.id "
                + "WHERE p.id = ?", String.class, produto);

        assertThat(get("/api/v1/categorias").json().findValuesAsString("nome")).contains(categoria);
        assertThat(get("/api/v1/produtos").json().findValues("id")).extracting(JsonNode::asLong).contains(produto);

        JsonNode detalhe = get("/api/v1/produtos/" + produto).json();
        assertThat(detalhe.get("modeloCobranca").asString()).isEqualTo("RECORRENTE");
        assertThat(detalhe.get("categoriaNome").asString()).isEqualTo(categoria);

        JsonNode regra = get("/api/v1/produtos/" + produto + "/regra-comissao-vigente?data=2026-06-01").json();
        assertThat(regra.get("percentual").decimalValue()).isEqualByComparingTo("12.5");
        assertThat(regra.get("quantidadeParcelas").asInt()).isEqualTo(3);
        assertThat(regra.get("vigenciaInicio").asString()).isEqualTo("2026-01-01");

        get("/api/v1/produtos/" + produto + "/regra-comissao-vigente?data=2025-06-01")
                .problema(404, "RECURSO_NAO_ENCONTRADO");
        get("/api/v1/produtos/" + produto + "/regra-comissao-vigente?data=01/06/2026")
                .problema(400, "REQUISICAO_INVALIDA");
        get("/api/v1/produtos/999999999").problema(404, "RECURSO_NAO_ENCONTRADO");
    }

    @Test
    void cadastraCategoriaProdutoERegraEFechaVendaComEles() {
        String nome = "Cat " + UUID.randomUUID();
        Resposta categoria = post("/api/v1/categorias", "{\"nome\": \"  %s \"}".formatted(nome));
        assertThat(categoria.status()).as(categoria.corpo()).isEqualTo(201);
        assertThat(categoria.json().get("nome").asString()).isEqualTo(nome);
        post("/api/v1/categorias", "{\"nome\": \"%s\"}".formatted(nome.toUpperCase())).problema(409, "UNICIDADE");

        Resposta produto = post("/api/v1/produtos", """
                {"categoriaId": %d, "nome": "Hospedagem", "modeloCobranca": "RECORRENTE", "precoPadraoMensalidade": 50}
                """.formatted(categoria.id()));
        assertThat(produto.status()).as(produto.corpo()).isEqualTo(201);
        assertThat(produto.location()).contains(uri("/api/v1/produtos/" + produto.id()).toString());

        Resposta regra = post("/api/v1/produtos/" + produto.id() + "/regras-comissao", """
                {"nome": "Padrao", "baseCalculo": "MENSALIDADE", "tipoCalculo": "PERCENTUAL", "percentual": 12.5,
                 "quantidadeParcelas": 2, "vigenciaInicio": "2026-01-01"}
                """);
        assertThat(regra.status()).as(regra.corpo()).isEqualTo(201);
        assertThat(regra.json().get("usada").asBoolean()).isFalse();

        long venda = criarVendaViaApi(criarClienteViaApi("Cliente do catalogo"), produto.id(), "200.00");
        Resposta fechada = post("/api/v1/vendas/" + venda + "/fechar", """
                {"dataVenda": "2026-03-10", "dataFechamento": "2026-03-10"}
                """);
        assertThat(fechada.status()).as(fechada.corpo()).isEqualTo(200);
        assertThat(get("/api/v1/produtos/" + produto.id() + "/regras-comissao").json().get(0).get("usada")
                .asBoolean()).isTrue();
    }

    @Test
    void inativosSaemDaListaPadrao() {
        long produto = novoProduto("UNICA");
        long categoria = get("/api/v1/produtos/" + produto).json().get("categoriaId").asLong();

        assertThat(post("/api/v1/produtos/" + produto + "/inativar", null).json().get("ativo").asBoolean()).isFalse();
        assertThat(post("/api/v1/categorias/" + categoria + "/inativar", null).json().get("ativo").asBoolean())
                .isFalse();

        assertThat(ids("/api/v1/produtos")).doesNotContain(produto);
        assertThat(ids("/api/v1/produtos?incluirInativos=true")).contains(produto);
        assertThat(ids("/api/v1/categorias")).doesNotContain(categoria);
        assertThat(ids("/api/v1/categorias?incluirInativas=true")).contains(categoria);
        assertThat(post("/api/v1/produtos/" + produto + "/ativar", null).json().get("ativo").asBoolean()).isTrue();
    }

    @Test
    void cadastroDoCatalogoValidaOsCampos() {
        Resposta produto = post("/api/v1/produtos", "{\"precoPadraoUnico\": -1}");
        produto.problema(400, "DADOS_INVALIDOS");
        assertThat(produto.camposComErro()).containsExactlyInAnyOrder("categoriaId", "nome", "modeloCobranca",
                "precoPadraoUnico");

        Resposta regra = post("/api/v1/produtos/" + novoProduto("UNICA") + "/regras-comissao", """
                {"nome": "X", "baseCalculo": "VALOR_UNICO", "tipoCalculo": "PERCENTUAL", "percentual": 100.5,
                 "quantidadeParcelas": 0}
                """);
        regra.problema(400, "DADOS_INVALIDOS");
        assertThat(regra.camposComErro()).containsExactlyInAnyOrder("percentual", "quantidadeParcelas",
                "vigenciaInicio");
        post("/api/v1/categorias", "{}").problema(400, "DADOS_INVALIDOS");
        put("/api/v1/categorias/999999999", "{\"nome\": \"X\"}").problema(404, "RECURSO_NAO_ENCONTRADO");
    }

    private java.util.List<Long> ids(String caminho) {
        return get(caminho).json().findValues("id").stream().map(JsonNode::asLong).toList();
    }
}
