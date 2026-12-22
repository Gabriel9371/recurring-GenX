package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/** Recebimentos e estornos pela API. */
class FinanceiroApiTest extends IntegracaoHttpTest {

    /** Parcela unica de 100.00 (10% de 1000.00). */
    private long parcelaDeCem() {
        return vendaFechadaViaApi("1000.00", 1).get("comissao").get("parcelas").get(0).get("id").asLong();
    }

    private Resposta receber(long parcela, String valor) {
        return post("/api/v1/recebimentos", """
                {"parcelaComissaoId": %d, "valor": %s, "dataRecebimento": "2026-04-05", "observacao": "pix"}
                """.formatted(parcela, valor));
    }

    @Test
    void registraRecebimentosEConsultaASituacaoDaParcela() {
        long parcela = parcelaDeCem();

        Resposta recebido = receber(parcela, "60.00");
        assertThat(recebido.status()).isEqualTo(201);
        long recebimento = recebido.id();
        assertThat(recebido.location()).hasValueSatisfying(l -> assertThat(l).endsWith("/api/v1/recebimentos/" + recebimento));
        assertThat(recebido.corpo()).contains("\"valor\":60.00").contains("\"valorLiquido\":60.00")
                .contains("\"totalEstornado\":0");
        assertThat(recebido.json().get("dataRecebimento").asString()).isEqualTo("2026-04-05");

        JsonNode situacao = get("/api/v1/parcelas-comissao/" + parcela + "/situacao").json();
        assertThat(situacao.get("situacao").asString()).isEqualTo("PARCIALMENTE_RECEBIDA");
        assertThat(situacao.get("saldoRestante").decimalValue()).isEqualByComparingTo("40.00");

        // Acima do saldo: recusado pelo service (409), nada gravado.
        receber(parcela, "40.01").problema(409, "REGRA_NEGOCIO");
        assertThat(receber(parcela, "40.00").status()).isEqualTo(201);
        assertThat(get("/api/v1/parcelas-comissao/" + parcela + "/situacao").json().get("situacao").asString())
                .isEqualTo("QUITADA");

        long comissao = recebido.json().get("comissaoId").asLong();
        assertThat(get("/api/v1/parcelas-comissao/" + parcela + "/recebimentos").json()).hasSize(2);
        assertThat(get("/api/v1/comissoes/" + comissao + "/recebimentos").json()).hasSize(2);
        assertThat(get("/api/v1/recebimentos/" + recebimento).json().get("parcelaNumero").asInt()).isEqualTo(1);
    }

    @Test
    void registraEstornosLimitadosAoRecebimento() {
        long recebimento = receber(parcelaDeCem(), "100.00").id();

        Resposta estorno = post("/api/v1/estornos", """
                {"recebimentoId": %d, "valor": 30.00, "dataEstorno": "2026-04-06", "motivo": "duplicidade"}
                """.formatted(recebimento));
        assertThat(estorno.status()).isEqualTo(201);
        long id = estorno.id();
        assertThat(estorno.location()).hasValueSatisfying(l -> assertThat(l).endsWith("/api/v1/estornos/" + id));
        assertThat(get("/api/v1/estornos/" + id).json().get("motivo").asString()).isEqualTo("duplicidade");
        assertThat(get("/api/v1/recebimentos/" + recebimento + "/estornos").json()).hasSize(1);
        assertThat(get("/api/v1/recebimentos/" + recebimento).corpo()).contains("\"totalEstornado\":30.00")
                .contains("\"valorLiquido\":70.00");

        post("/api/v1/estornos", """
                {"recebimentoId": %d, "valor": 70.01, "dataEstorno": "2026-04-06", "motivo": "x"}
                """.formatted(recebimento)).problema(409, "REGRA_NEGOCIO");
        Resposta semMotivo = post("/api/v1/estornos", """
                {"recebimentoId": %d, "valor": 1.00, "dataEstorno": "2026-04-06"}
                """.formatted(recebimento));
        semMotivo.problema(400, "DADOS_INVALIDOS");
        assertThat(semMotivo.camposComErro()).containsExactly("motivo");
    }

    @Test
    void validaValoresFinanceiros() {
        long parcela = parcelaDeCem();

        assertThat(receber(parcela, "0").camposComErro()).containsExactly("valor");
        assertThat(receber(parcela, "-5.00").camposComErro()).containsExactly("valor");
        assertThat(receber(parcela, "1.005").camposComErro()).containsExactly("valor");
        Resposta semCampos = post("/api/v1/recebimentos", "{}");
        semCampos.problema(400, "DADOS_INVALIDOS");
        assertThat(semCampos.camposComErro()).containsExactlyInAnyOrder("parcelaComissaoId", "valor", "dataRecebimento");
        receber(999_999_999L, "1.00").problema(404, "RECURSO_NAO_ENCONTRADO");
    }

    @Test
    void recebimentosEEstornosNaoTemEdicaoNemExclusao() {
        long recebimento = receber(parcelaDeCem(), "10.00").id();
        long estorno = post("/api/v1/estornos", """
                {"recebimentoId": %d, "valor": 1.00, "dataEstorno": "2026-04-06", "motivo": "x"}
                """.formatted(recebimento)).id();

        for (String metodo : new String[] {"PUT", "PATCH", "DELETE"}) {
            enviar(metodo, "/api/v1/recebimentos/" + recebimento, JSON, "{}").problema(405, "REQUISICAO_INVALIDA");
            enviar(metodo, "/api/v1/estornos/" + estorno, JSON, "{}").problema(405, "REQUISICAO_INVALIDA");
        }
        assertThat(get("/api/v1/recebimentos/" + recebimento).json().get("valor").decimalValue())
                .isEqualByComparingTo("10.00");
    }
}
