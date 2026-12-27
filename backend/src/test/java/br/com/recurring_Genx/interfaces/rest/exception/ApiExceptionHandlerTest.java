package br.com.recurring_Genx.interfaces.rest.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/** Falhas inesperadas: 500 generico, sem repassar a mensagem original. */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void erroInesperadoResponde500SemDetalhesInternos() {
        ResponseEntity<ProblemDetail> resposta = handler.inesperado(
                new IllegalStateException("NullPointer em br.com.recurring_Genx.Segredo linha 42"), null);

        assertThat(resposta.getStatusCode().value()).isEqualTo(500);
        ProblemDetail problema = resposta.getBody();
        assertThat(problema.getTitle()).isEqualTo("Erro interno");
        assertThat(problema.getDetail()).doesNotContain("Segredo").doesNotContain("NullPointer");
        assertThat(problema.getProperties()).containsEntry("codigo", CodigoErro.ERRO_INTERNO);
    }

    @Test
    void erroDeBancoNaoTraduzidoResponde500SemSql() {
        ResponseEntity<ProblemDetail> resposta = handler.acessoADados(
                new DataIntegrityViolationException("ERROR: syntax error at or near \"SELEC\" in SELECT * FROM venda"), null);

        assertThat(resposta.getStatusCode().value()).isEqualTo(500);
        assertThat(resposta.getBody().getDetail()).doesNotContain("SELECT").doesNotContain("venda");
    }
}
