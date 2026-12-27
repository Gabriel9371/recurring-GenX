package br.com.recurring_Genx.application.comissao;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Datas previstas de recebimento da comissao: sempre no mesmo dia do mes. */
@Component
public class CalendarioRecebimento {

    private final int dia;

    public CalendarioRecebimento(@Value("${recurring-genx.comissao.dia-recebimento}") int dia) {
        if (dia < 1 || dia > 28) {
            throw new IllegalArgumentException(
                    "recurring-genx.comissao.dia-recebimento deve estar entre 1 e 28, para existir em todos os meses");
        }
        this.dia = dia;
    }

    /** Proximo dia de recebimento a partir da data; se ela cai no proprio dia, e nela mesma. */
    public LocalDate proximo(LocalDate data) {
        LocalDate noMes = data.withDayOfMonth(dia);
        return data.isAfter(noMes) ? noMes.plusMonths(1) : noMes;
    }
}
