package br.com.wxn.chatbot;

import br.com.wxn.chatbot.excecao.CasoJaAssumidoException;
import br.com.wxn.chatbot.excecao.NaoEncontradoException;
import br.com.wxn.chatbot.modelo.RespostaChatbot;
import br.com.wxn.chatbot.web.CasoController;
import br.com.wxn.chatbot.web.CasoController.PedidoAssumir;
import br.com.wxn.chatbot.web.CasoDtos.AtendenteDto;
import br.com.wxn.chatbot.web.CasoDtos.CasoDetalhe;
import br.com.wxn.chatbot.web.CasoDtos.CasoNaLista;
import br.com.wxn.chatbot.web.CasoDtos.MensagemDto;
import br.com.wxn.chatbot.web.CasoDtos.SituacaoDoCliente;
import br.com.wxn.chatbot.web.ChatController;
import br.com.wxn.chatbot.web.ChatController.MensagemCliente;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As duas histórias juntas, no mesmo sistema, com o banco H2 de verdade:
 * o cliente faz a triagem, pede uma pessoa e recebe a posição na fila;
 * o atendente abre "Casos escalados", vê o caso com o setor e o que o bot
 * já tentou, assume e lê a conversa.
 *
 * Cada teste roda numa transação desfeita no fim, então um não vê os casos do outro.
 */
@SpringBootTest
@Transactional
class JornadaCompletaTest {

    @Autowired
    private ChatController chat;

    @Autowired
    private CasoController casos;

    private String abrirChat() {
        return chat.iniciar().protocolo();
    }

    @Test
    void cadaConversaGanhaUmProtocoloDiferente() {
        String primeiro = abrirChat();
        String segundo = abrirChat();

        assertEquals(13, primeiro.length());
        assertNotEquals(primeiro, segundo);
    }

    @Test
    void clientePedeAtendenteEOCasoApareceNaFilaComOSetorEscolhido() {
        String protocolo = abrirChat();
        chat.responder(new MensagemCliente(protocolo, "atendente"));
        RespostaChatbot resposta = chat.responder(new MensagemCliente(protocolo, "2"));

        assertTrue(resposta.naFila());
        assertTrue(resposta.mensagens().contains("Você é o 1º da fila. Seu protocolo é " + protocolo + "."));

        List<CasoNaLista> fila = casos.painel().fila();
        assertEquals(1, fila.size());
        assertEquals(protocolo, fila.get(0).protocolo());
        assertEquals("Financeiro", fila.get(0).setor());
    }

    @Test
    void filaRespeitaAOrdemDeChegada() {
        String primeiro = abrirChat();
        chat.responder(new MensagemCliente(primeiro, "1"));
        String segundo = abrirChat();
        RespostaChatbot resposta = chat.responder(new MensagemCliente(segundo, "2"));

        assertTrue(resposta.mensagens().stream().anyMatch(m -> m.startsWith("Você é o 2º da fila")));
        List<String> ordem = casos.painel().fila().stream().map(CasoNaLista::protocolo).toList();
        assertEquals(List.of(primeiro, segundo), ordem);
    }

    @Test
    void atendenteVeResumoTentativasEConversaCompleta() {
        String protocolo = abrirChat();
        chat.responder(new MensagemCliente(protocolo, "não sei"));
        chat.responder(new MensagemCliente(protocolo, "1"));
        Long id = casos.painel().fila().get(0).id();

        CasoDetalhe detalhe = casos.detalhe(id);

        assertEquals(protocolo, detalhe.protocolo());
        assertEquals("Cliente não identificado", detalhe.cliente());
        assertEquals("Suporte técnico", detalhe.setor());
        assertEquals("Suporte técnico", detalhe.assunto());
        assertTrue(detalhe.naFila());
        assertEquals(3, detalhe.oQueOBotJaTentou().size());
        assertTrue(detalhe.conversa().stream()
                .anyMatch(m -> m.remetente().equals("CLIENTE") && m.texto().equals("não sei")));
    }

    @Test
    void atendenteAssumeOCasoQueSaiDaFilaEOClienteFicaSabendo() {
        String protocolo = abrirChat();
        chat.responder(new MensagemCliente(protocolo, "2"));
        Long id = casos.painel().fila().get(0).id();
        AtendenteDto ana = casos.atendentes().get(0);

        CasoDetalhe assumido = casos.assumir(id, new PedidoAssumir(ana.id()));

        assertFalse(assumido.naFila());
        assertEquals(ana.nome(), assumido.atendente());
        assertTrue(casos.painel().fila().isEmpty());
        assertEquals(1, casos.painel().emAtendimento().size());

        MensagemDto ultima = assumido.conversa().get(assumido.conversa().size() - 1);
        assertEquals("SISTEMA", ultima.remetente());
        assertTrue(ultima.texto().contains("assumiu o atendimento"));

        SituacaoDoCliente situacao = casos.situacao(protocolo);
        assertEquals(ana.nome(), situacao.atendente());
        assertEquals(0, situacao.posicaoNaFila());
    }

    @Test
    void segundoAtendenteNaoAssumeCasoJaAssumido() {
        String protocolo = abrirChat();
        chat.responder(new MensagemCliente(protocolo, "2"));
        Long id = casos.painel().fila().get(0).id();
        List<AtendenteDto> atendentes = casos.atendentes();

        casos.assumir(id, new PedidoAssumir(atendentes.get(0).id()));

        assertThrows(CasoJaAssumidoException.class,
                () -> casos.assumir(id, new PedidoAssumir(atendentes.get(1).id())));
    }

    @Test
    void enquantoEsperaOClienteVeAPosicao() {
        String protocolo = abrirChat();
        chat.responder(new MensagemCliente(protocolo, "1"));

        SituacaoDoCliente situacao = casos.situacao(protocolo);

        assertEquals(1, situacao.posicaoNaFila());
        assertNull(situacao.atendente());
    }

    @Test
    void protocoloInexistenteDaErroClaro() {
        assertThrows(NaoEncontradoException.class,
                () -> chat.responder(new MensagemCliente("0000", "1")));
    }
}
