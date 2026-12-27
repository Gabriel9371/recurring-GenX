package br.com.recurring_Genx.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/** Parcelas a receber de todas as vendas. Cada teste filtra pelo proprio cliente. */
class CarteiraApiTest extends IntegracaoHttpTest {

    private static final String BASE = "/api/v1/parcelas-comissao";

    private final LocalDate hoje = LocalDate.now();

    /** Tres parcelas de 100.00 previstas para ontem, hoje e amanha. */
    private JsonNode vendaComTresParcelas() {
        JsonNode fechada = vendaFechadaViaApi("3000.00", 3);
        for (int i = 0; i < 3; i++) {
            jdbc.update("UPDATE parcela_comissao SET data_prevista_pagamento = ? WHERE id = ?", hoje.plusDays(i - 1),
                    parcela(fechada, i));
        }
        return fechada;
    }

    private static long parcela(JsonNode fechada, int indice) {
        return fechada.get("comissao").get("parcelas").get(indice).get("id").asLong();
    }

    private static String cliente(JsonNode fechada) {
        return "?clienteId=" + fechada.get("venda").get("clienteId").asLong();
    }

    private long receber(long parcela, String valor) {
        Resposta r = post("/api/v1/recebimentos", """
                {"parcelaComissaoId": %d, "valor": %s, "dataRecebimento": "%s"}
                """.formatted(parcela, valor, hoje));
        assertThat(r.status()).as(r.corpo()).isEqualTo(201);
        return r.id();
    }

    private List<Integer> numeros(String filtros) {
        Resposta r = get(BASE + filtros);
        assertThat(r.status()).as(r.corpo()).isEqualTo(200);
        return r.json().get("conteudo").valueStream().map(p -> p.get("numero").asInt()).toList();
    }

    @Test
    void filtraPorSituacaoEPeriodoNaOrdemUtil() {
        JsonNode venda = vendaComTresParcelas();
        String cliente = cliente(venda);
        receber(parcela(venda, 0), "40.00");
        receber(parcela(venda, 1), "100.00");

        assertThat(numeros(cliente)).containsExactly(3, 2, 1);
        assertThat(numeros(cliente + "&situacao=A_RECEBER")).containsExactly(1, 3);
        assertThat(numeros(cliente + "&situacao=ATRASADA")).containsExactly(1);
        assertThat(numeros(cliente + "&situacao=RECEBIDA")).containsExactly(2);
        assertThat(numeros(cliente + "&dataPrevistaDe=" + hoje + "&dataPrevistaAte=" + hoje)).containsExactly(2);
        assertThat(numeros(cliente + "&dataPrevistaDe=" + hoje)).containsExactly(3, 2);

        JsonNode pagina = get(BASE + cliente + "&situacao=A_RECEBER&tamanho=1").json();
        assertThat(pagina.get("totalElementos").asInt()).isEqualTo(2);
        JsonNode primeira = pagina.get("conteudo").get(0);
        assertThat(primeira.get("vendaId").asLong()).isEqualTo(venda.get("venda").get("id").asLong());
        assertThat(primeira.get("clienteNome").asString()).isEqualTo("Cliente API");
        assertThat(primeira.get("totalParcelas").asInt()).isEqualTo(3);
        assertThat(primeira.get("mensal").asBoolean()).isFalse();
        assertThat(primeira.get("atrasada").asBoolean()).isTrue();
        assertThat(primeira.get("situacao").asString()).isEqualTo("PARCIALMENTE_RECEBIDA");
        assertThat(primeira.get("saldo").decimalValue()).isEqualByComparingTo("60.00");

        JsonNode totais = get(BASE + "/totais" + cliente + "&situacao=A_RECEBER").json();
        assertThat(totais.get("valor").decimalValue()).isEqualByComparingTo("200.00");
        assertThat(totais.get("valorRecebido").decimalValue()).isEqualByComparingTo("40.00");
        assertThat(totais.get("saldo").decimalValue()).isEqualByComparingTo("160.00");
    }

    @Test
    void comissaoCanceladaNaoEntra() {
        JsonNode venda = vendaComTresParcelas();
        assertThat(post("/api/v1/comissoes/" + venda.get("comissao").get("id").asLong() + "/cancelar", """
                {"dataCancelamento": "%s", "motivo": "x"}
                """.formatted(hoje)).status()).isEqualTo(200);

        assertThat(numeros(cliente(venda))).isEmpty();
        assertThat(get(BASE + "/totais" + cliente(venda)).json().get("saldo").decimalValue()).isZero();
    }

    /** O resumo e global: confere quanto cada valor muda com a venda deste teste. */
    @Test
    void resumoSomaAtrasadoProximaDataERecebidoNoMes() {
        JsonNode antes = get(BASE + "/resumo").json();
        JsonNode venda = vendaComTresParcelas();
        receber(parcela(venda, 0), "40.00");
        long recebimento = receber(parcela(venda, 2), "30.00");
        assertThat(post("/api/v1/estornos", """
                {"recebimentoId": %d, "valor": 10.00, "dataEstorno": "%s", "motivo": "x"}
                """.formatted(recebimento, hoje)).status()).isEqualTo(201);
        JsonNode depois = get(BASE + "/resumo").json();

        assertThat(diferenca(antes, depois, "totalAReceber")).isEqualByComparingTo("240.00");
        assertThat(diferenca(antes, depois, "valorAtrasado")).isEqualByComparingTo("60.00");
        assertThat(diferenca(antes, depois, "parcelasAtrasadas")).isEqualByComparingTo("1");
        assertThat(diferenca(antes, depois, "recebidoNoMes")).isEqualByComparingTo("60.00");
        assertThat(depois.get("proximaData").asString()).isEqualTo(hoje.toString());
        assertThat(depois.get("valorProximaData").decimalValue()).isGreaterThanOrEqualTo(new BigDecimal("100.00"));
    }

    private static BigDecimal diferenca(JsonNode antes, JsonNode depois, String campo) {
        return depois.get(campo).decimalValue().subtract(antes.get(campo).decimalValue());
    }

    @Test
    void recusaFiltrosInvalidos() {
        get(BASE + "?situacao=OUTRA").problema(400, "DADOS_INVALIDOS");
        get(BASE + "?dataPrevistaDe=2026-02-01&dataPrevistaAte=2026-01-01").problema(400, "DADOS_INVALIDOS");
    }
}
