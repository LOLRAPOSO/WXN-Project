package br.com.wxn.chatbot.servico;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeradorProtocoloTest {

    private static final LocalDate DIA = LocalDate.of(2026, 10, 16);

    @Test
    void protocoloEADataMaisUmaSequenciaDeCincoDigitos() {
        // o exemplo da p. 2 do wireframe: 2026101600042
        assertEquals("2026101600042", GeradorProtocolo.gerar(DIA, 41));
    }

    @Test
    void primeiroProtocoloDoDiaTerminaEm00001() {
        assertEquals("2026101600001", GeradorProtocolo.gerar(DIA, 0));
    }

    @Test
    void sequenciaRecomecaACadaDia() {
        assertEquals("2026101700001", GeradorProtocolo.gerar(DIA.plusDays(1), 0));
    }

    @Test
    void naoPassaDoLimiteDoDia() {
        assertThrows(IllegalStateException.class, () -> GeradorProtocolo.gerar(DIA, 99_999));
    }
}
