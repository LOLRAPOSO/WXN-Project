package br.com.wxn.chatbot.modelo;

import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.enums.StatusCaso;
import br.com.wxn.chatbot.enums.StatusConversa;
import br.com.wxn.chatbot.excecao.CasoJaAssumidoException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Critério de aceite do Épico 3:
 * Dado que um caso foi escalado, quando ele entra na fila, então o atendente vê
 * protocolo, assunto, o que o bot já tentou, dados do cliente e o histórico.
 */
class CasoEscaladoTest {

    private static final LocalDateTime CHEGADA = LocalDateTime.of(2026, 11, 22, 10, 0);

    private CasoEscalado novoCaso() {
        Conversa conversa = new Conversa("2026112200007", Cliente.anonimo(), CHEGADA.minusMinutes(2));
        conversa.registrarPasso("Mostrou o menu inicial.");
        conversa.registrarPasso("Cliente escolheu “Financeiro”.");
        return new CasoEscalado(conversa, Setor.FINANCEIRO, CHEGADA);
    }

    @Test
    void casoNasceNaFilaComOProtocoloDaConversa() {
        CasoEscalado caso = novoCaso();

        assertTrue(caso.estaNaFila());
        assertEquals(StatusCaso.AGUARDANDO, caso.getStatus());
        assertEquals("2026112200007", caso.getProtocolo());
        assertEquals(StatusConversa.NA_FILA, caso.getConversa().getStatus());
    }

    @Test
    void atendenteVeAssuntoEOQueOBotJaTentou() {
        CasoEscalado caso = novoCaso();

        assertEquals("Financeiro", caso.getAssunto());
        assertEquals(List.of("Mostrou o menu inicial.", "Cliente escolheu “Financeiro”."), caso.oQueOBotJaTentou());
    }

    @Test
    void clienteQueNaoSeIdentificouApareceComoNaoIdentificado() {
        assertEquals("Cliente não identificado", novoCaso().getConversa().getCliente().descricao());
    }

    @Test
    void tempoDeEsperaECalculadoAPartirDaChegada() {
        assertEquals(12, novoCaso().tempoDeEsperaEmMinutos(CHEGADA.plusMinutes(12)));
    }

    @Test
    void assumirTiraOCasoDaFilaEParaOTempoDeEspera() {
        CasoEscalado caso = novoCaso();
        caso.assumir(new Atendente("Ana Souza"), CHEGADA.plusMinutes(5));

        assertFalse(caso.estaNaFila());
        assertEquals("Ana Souza", caso.getAtendente().getNome());
        assertEquals(StatusConversa.EM_ATENDIMENTO, caso.getConversa().getStatus());
        assertEquals(5, caso.tempoDeEsperaEmMinutos(CHEGADA.plusMinutes(30)));
    }

    @Test
    void casoJaAssumidoRecusaOutroAtendente() {
        CasoEscalado caso = novoCaso();
        caso.assumir(new Atendente("Ana Souza"), CHEGADA.plusMinutes(1));

        CasoJaAssumidoException erro = assertThrows(CasoJaAssumidoException.class,
                () -> caso.assumir(new Atendente("Bruno Lima"), CHEGADA.plusMinutes(2)));
        assertTrue(erro.getMessage().contains("Ana Souza"));
        assertEquals("Ana Souza", caso.getAtendente().getNome());
    }

    @Test
    void omesmoAtendenteClicarDuasVezesNaoEErro() {
        CasoEscalado caso = novoCaso();
        Atendente ana = new Atendente("Ana Souza");
        caso.assumir(ana, CHEGADA.plusMinutes(1));

        assertDoesNotThrow(() -> caso.assumir(ana, CHEGADA.plusMinutes(2)));
    }

    @Test
    void naoExisteCasoSemSetor() {
        Conversa conversa = new Conversa("2026112200008", Cliente.anonimo(), CHEGADA);

        assertThrows(IllegalArgumentException.class, () -> new CasoEscalado(conversa, null, CHEGADA));
    }
}
