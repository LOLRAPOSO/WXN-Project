package br.com.wxn.chatbot.modelo;

import br.com.wxn.chatbot.enums.Remetente;
import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.enums.StatusConversa;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversaTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 22, 10, 0);

    private Conversa novaConversa() {
        return new Conversa("2026112200001", Cliente.anonimo(), AGORA);
    }

    @Test
    void conversaNasceNaTriagemComProtocolo() {
        Conversa conversa = novaConversa();

        assertEquals("2026112200001", conversa.getProtocolo());
        assertEquals(StatusConversa.EM_TRIAGEM, conversa.getStatus());
    }

    @Test
    void mensagensFicamRegistradasNaOrdem() {
        Conversa conversa = novaConversa();
        conversa.registrarMensagem(Remetente.BOT, "Olá", AGORA);
        conversa.registrarMensagem(Remetente.CLIENTE, "2", AGORA.plusSeconds(5));

        assertEquals(2, conversa.getMensagens().size());
        assertEquals(Remetente.CLIENTE, conversa.getMensagens().get(1).getRemetente());
    }

    @Test
    void historicoNaoPodeSerAlteradoDeFora() {
        Conversa conversa = novaConversa();

        assertThrows(UnsupportedOperationException.class,
                () -> conversa.getMensagens().add(new Mensagem(Remetente.BOT, "x", AGORA)));
    }

    @Test
    void entrarNaFilaGuardaOSetor() {
        Conversa conversa = novaConversa();
        conversa.entrarNaFila(Setor.FINANCEIRO);

        assertEquals(StatusConversa.NA_FILA, conversa.getStatus());
        assertEquals(Setor.FINANCEIRO, conversa.getSetor());
        assertTrue(conversa.foiEscalada());
    }

    @Test
    void conversaNaFilaNaoEntraNaFilaDeNovo() {
        Conversa conversa = novaConversa();
        conversa.entrarNaFila(Setor.FINANCEIRO);

        assertThrows(IllegalStateException.class, () -> conversa.entrarNaFila(Setor.SUPORTE_TECNICO));
    }

    @Test
    void soConversaNaFilaPodeIrParaAtendimento() {
        assertThrows(IllegalStateException.class, () -> novaConversa().iniciarAtendimento());
    }
}
