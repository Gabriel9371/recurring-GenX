package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/** Contratos, renovacoes e historico pela API. */
class ContratoApiTest extends IntegracaoHttpTest {

    private long vendaFechada() {
        return vendaFechadaViaApi("100.00", 1).get("venda").get("id").asLong();
    }

    private Resposta criarContrato(long venda) {
        return post("/api/v1/contratos", """
                {"vendaId": %d, "dataInicio": "2026-01-01", "dataFim": "2026-12-31", "valorMensalidade": 100.00,
                 "diaVencimento": 10, "motivo": "assinatura"}
                """.formatted(venda));
    }

    @Test
    void criaConsultaEAtualizaContrato() {
        long venda = vendaFechada();

        Resposta criado = criarContrato(venda);
        assertThat(criado.status()).as(criado.corpo()).isEqualTo(201);
        long id = criado.id();
        assertThat(criado.location()).hasValueSatisfying(l -> assertThat(l).endsWith("/api/v1/contratos/" + id));
        JsonNode contrato = criado.json();
        assertThat(contrato.get("status").asString()).isEqualTo("PENDENTE");
        assertThat(contrato.get("vendaId").asLong()).isEqualTo(venda);
        assertThat(contrato.get("diaVencimento").asInt()).isEqualTo(10);

        assertThat(get("/api/v1/contratos/" + id).json()).isEqualTo(contrato);
        assertThat(get("/api/v1/vendas/" + venda + "/contrato").id()).isEqualTo(id);
        long cliente = contrato.get("clienteId").asLong();
        assertThat(get("/api/v1/contratos?clienteId=" + cliente + "&status=PENDENTE").json().get("conteudo")
                .findValues("id")).extracting(JsonNode::asLong).containsExactly(id);
        assertThat(get("/api/v1/contratos?clienteId=" + cliente + "&status=ATIVO").json().get("totalElementos")
                .asLong()).isZero();

        // vendaId no corpo da atualizacao nao existe no contrato da API: e ignorado e a venda nao muda.
        Resposta atualizado = put("/api/v1/contratos/" + id, """
                {"vendaId": %d, "dataInicio": "2026-01-01", "dataFim": "2027-06-30", "valorMensalidade": 120.50,
                 "diaVencimento": 5, "observacao": "reajuste", "motivo": "reajuste anual"}
                """.formatted(vendaFechada()));
        assertThat(atualizado.status()).as(atualizado.corpo()).isEqualTo(200);
        assertThat(atualizado.json().get("vendaId").asLong()).isEqualTo(venda);
        assertThat(atualizado.corpo()).contains("\"valorMensalidade\":120.50").contains("\"dataFim\":\"2027-06-30\"");

        criarContrato(venda).problema(409, "REGRA_NEGOCIO");
        criarContrato(999_999_999L).problema(404, "RECURSO_NAO_ENCONTRADO");
        get("/api/v1/contratos/999999999").problema(404, "RECURSO_NAO_ENCONTRADO");
    }

    @Test
    void validaContratoNaRequisicao() {
        Resposta invalido = post("/api/v1/contratos", """
                {"dataInicio": "2026-05-01", "dataFim": "2026-04-30", "valorMensalidade": -1, "diaVencimento": 32}
                """);
        invalido.problema(400, "DADOS_INVALIDOS");
        assertThat(invalido.camposComErro())
                .containsExactlyInAnyOrder("vendaId", "periodoValido", "valorMensalidade", "diaVencimento");
    }

    @Test
    void alteraStatusRespeitandoAsRegrasDoBanco() {
        long id = post("/api/v1/contratos", "{\"vendaId\": %d}".formatted(vendaFechada())).id();

        // ATIVO exige dia de vencimento (constraint do banco): 409 com mensagem amigavel.
        JsonNode problema = put("/api/v1/contratos/" + id + "/status", "{\"status\": \"ATIVO\"}")
                .problema(409, "VALIDACAO");
        assertThat(problema.get("detail").asString()).doesNotContain("ck_");

        put("/api/v1/contratos/" + id, "{\"diaVencimento\": 15}");
        Resposta ativo = put("/api/v1/contratos/" + id + "/status", "{\"status\": \"ATIVO\", \"motivo\": \"ativacao\"}");
        assertThat(ativo.status()).isEqualTo(200);
        assertThat(ativo.json().get("status").asString()).isEqualTo("ATIVO");

        put("/api/v1/contratos/" + id + "/status", "{\"status\": \"ENCERRADO\"}").problema(400, "REQUISICAO_INVALIDA");
        put("/api/v1/contratos/" + id + "/status", "{}").problema(400, "DADOS_INVALIDOS");
    }

    @Test
    void registraRenovacoesEConsultaOHistorico() {
        long contrato = criarContrato(vendaFechada()).id();

        Resposta primeira = post("/api/v1/renovacoes", """
                {"contratoId": %d, "dataRenovacao": "2026-12-20", "periodoInicio": "2027-01-01",
                 "periodoFim": "2027-12-31", "valorMensalidadeNovo": 110.00, "observacao": "IPCA"}
                """.formatted(contrato));
        assertThat(primeira.status()).as(primeira.corpo()).isEqualTo(201);
        long renovacao = primeira.id();
        assertThat(primeira.location()).hasValueSatisfying(l -> assertThat(l).endsWith("/api/v1/renovacoes/" + renovacao));
        assertThat(primeira.json().get("numero").asInt()).isEqualTo(1);
        assertThat(primeira.corpo()).contains("\"valorMensalidadeAnterior\":100.00")
                .contains("\"valorMensalidadeNovo\":110.00");

        Resposta segunda = post("/api/v1/renovacoes", """
                {"contratoId": %d, "dataRenovacao": "2027-12-20", "periodoInicio": "2028-01-01",
                 "periodoFim": "2028-12-31", "motivo": "renovacao tacita"}
                """.formatted(contrato));
        assertThat(segunda.json().get("numero").asInt()).isEqualTo(2);

        assertThat(get("/api/v1/renovacoes/" + renovacao).json()).isEqualTo(primeira.json());
        assertThat(get("/api/v1/contratos/" + contrato + "/renovacoes").json().findValues("numero"))
                .extracting(JsonNode::asInt).containsExactly(1, 2);
        JsonNode contratoAtual = get("/api/v1/contratos/" + contrato).json();
        assertThat(contratoAtual.get("dataFim").asString()).isEqualTo("2028-12-31");
        assertThat(contratoAtual.get("valorMensalidade").decimalValue()).isEqualByComparingTo("110.00");

        JsonNode historico = get("/api/v1/contratos/" + contrato + "/historico?pagina=0&tamanho=2").json();
        assertThat(historico.get("totalElementos").asLong()).isEqualTo(3);
        List<String> descricoes = new ArrayList<>();
        historico.get("conteudo").forEach(h -> descricoes.add(h.get("descricao").asString()));
        assertThat(descricoes).containsExactly("Contrato criado", "Alterado: valor_mensalidade, data_fim");
        JsonNode evento = historico.get("conteudo").get(1);
        assertThat(evento.get("renovacaoId").asLong()).isEqualTo(renovacao);
        assertThat(evento.get("motivo").asString()).isEqualTo("Renovação 1");
        assertThat(evento.get("dataFimAnterior").asString()).isEqualTo("2026-12-31");
        JsonNode ultima = get("/api/v1/contratos/" + contrato + "/historico?pagina=1&tamanho=2").json()
                .get("conteudo").get(0);
        assertThat(ultima.get("motivo").asString()).isEqualTo("renovacao tacita");
        assertThat(ultima.get("ocorridoEm").asString()).matches("\\d{4}-\\d{2}-\\d{2}T.*");
    }

    @Test
    void renovacaoInvalidaResponde400Ou409() {
        long contrato = criarContrato(vendaFechada()).id();

        Resposta periodo = post("/api/v1/renovacoes", """
                {"contratoId": %d, "dataRenovacao": "2026-12-20", "periodoInicio": "2027-12-31",
                 "periodoFim": "2027-01-01"}
                """.formatted(contrato));
        periodo.problema(400, "DADOS_INVALIDOS");
        assertThat(periodo.camposComErro()).containsExactly("periodoValido");

        // Periodo valido, mas o fim fica antes do inicio do contrato: o banco recusa e nada e gravado.
        post("/api/v1/renovacoes", """
                {"contratoId": %d, "dataRenovacao": "2025-01-01", "periodoInicio": "2025-01-01",
                 "periodoFim": "2025-06-30"}
                """.formatted(contrato)).problema(409, "VALIDACAO");
        assertThat(get("/api/v1/contratos/" + contrato + "/renovacoes").json()).isEmpty();

        post("/api/v1/renovacoes", """
                {"contratoId": 999999999, "dataRenovacao": "2026-12-20", "periodoInicio": "2027-01-01"}
                """).problema(404, "RECURSO_NAO_ENCONTRADO");
    }

    @Test
    void renovacaoEHistoricoNaoTemEscritaNemExclusao() {
        long contrato = criarContrato(vendaFechada()).id();
        long renovacao = post("/api/v1/renovacoes", """
                {"contratoId": %d, "dataRenovacao": "2026-12-20", "periodoInicio": "2027-01-01"}
                """.formatted(contrato)).id();

        for (String metodo : new String[] {"PUT", "PATCH", "DELETE"}) {
            enviar(metodo, "/api/v1/renovacoes/" + renovacao, JSON, "{}").problema(405, "REQUISICAO_INVALIDA");
            enviar(metodo, "/api/v1/contratos/" + contrato + "/historico", JSON, "{}")
                    .problema(405, "REQUISICAO_INVALIDA");
        }
        enviar("POST", "/api/v1/contratos/" + contrato + "/historico", JSON, "{}").problema(405, "REQUISICAO_INVALIDA");
        enviar("DELETE", "/api/v1/contratos/" + contrato, null, null).problema(405, "REQUISICAO_INVALIDA");
        get("/api/v1/contratos/999999999/historico").problema(404, "RECURSO_NAO_ENCONTRADO");
    }

    @Test
    void resumoDaRecorrenciaNaoSeConfundeComOContratoPorId() {
        Resposta resumo = get("/api/v1/contratos/recorrencia");
        assertThat(resumo.status()).as(resumo.corpo()).isEqualTo(200);
        assertThat(resumo.json().propertyNames()).contains("contratosAtivos", "mensalidades", "comissaoMensal");
        assertThat(get("/api/v1/contratos?dataFimAte=2020-01-01").json().get("totalElementos").asInt()).isZero();
    }
}
