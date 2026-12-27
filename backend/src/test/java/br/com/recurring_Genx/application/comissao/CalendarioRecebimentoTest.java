package br.com.recurring_Genx.application.comissao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalendarioRecebimentoTest {

    @ParameterizedTest
    @CsvSource({ "2026-03-10,2026-03-20", "2026-03-20,2026-03-20", "2026-03-21,2026-04-20",
            "2026-12-25,2027-01-20", "2026-01-31,2026-02-20" })
    void proximoDiaDeRecebimento(LocalDate data, LocalDate esperado) {
        assertThat(new CalendarioRecebimento(20).proximo(data)).isEqualTo(esperado);
    }

    @Test
    void recusaDiaQueNaoExisteEmTodosOsMeses() {
        assertThatThrownBy(() -> new CalendarioRecebimento(29)).isInstanceOf(IllegalArgumentException.class);
    }
}
