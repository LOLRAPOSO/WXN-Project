package br.com.wxn.chatbot.servico;

import br.com.wxn.chatbot.enums.Remetente;
import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.enums.StatusConversa;
import br.com.wxn.chatbot.modelo.Cliente;
import br.com.wxn.chatbot.modelo.Conversa;
import br.com.wxn.chatbot.modelo.RespostaChatbot;
import br.com.wxn.chatbot.modelo.RespostaChatbot.ItemMenu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Critérios de aceite da triagem (Épico 1) e da passagem para uma pessoa (p. 5).
 * Roda sem o Spring: a fila é uma lista em memória.
 */
class ChatbotTest {

    /** Fila falsa: guarda as conversas encaminhadas, na ordem. */
    static class FilaEmMemoria implements FilaDeAtendimento {
        final List<Conversa> conversas = new ArrayList<>();
        final List<Setor> setores = new ArrayList<>();
        String atendente;

        @Override
        public int encaminhar(Conversa conversa, Setor setor) {
            conversa.entrarNaFila(setor);
            conversas.add(conversa);
            setores.add(setor);
            return conversas.size();
        }

        @Override
        public int posicaoNaFila(Conversa conversa) {
            return conversas.indexOf(conversa) + 1;
        }

        @Override
        public Optional<String> atendenteResponsavel(Conversa conversa) {
            return Optional.ofNullable(atendente);
        }
    }

    private final Clock relogio = Clock.fixed(Instant.parse("2026-11-22T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    private FilaEmMemoria fila;
    private Chatbot chatbot;
    private Conversa conversa;

    @BeforeEach
    void preparar() {
        fila = new FilaEmMemoria();
        chatbot = new Chatbot(new MotorTriagem(), fila, relogio);
        conversa = novaConversa("2026112200001");
    }

    private Conversa novaConversa(String protocolo) {
        return new Conversa(protocolo, Cliente.anonimo(), LocalDateTime.now(relogio));
    }

    private static List<String> titulos(RespostaChatbot resposta) {
        return resposta.opcoes().stream().map(ItemMenu::titulo).toList();
    }

    // ---------- Abertura do chat (p. 2) ----------

    @Test
    void primeiraMensagemTrazOProtocoloEOMenuComOsNomesDoWireframe() {
        RespostaChatbot resposta = chatbot.iniciarConversa(conversa);

        assertEquals("2026112200001", resposta.protocolo());
        assertEquals(List.of("Suporte técnico", "Financeiro", "Falar com atendente"), titulos(resposta));
        assertFalse(resposta.naFila());
    }

    @Test
    void boasVindasEnsinamADigitarAtendente() {
        RespostaChatbot resposta = chatbot.iniciarConversa(conversa);

        assertTrue(resposta.mensagens().stream().anyMatch(m -> m.contains("digite atendente")));
    }

    @Test
    void opcoesSaoNumeradasEmSequenciaAPartirDeUm() {
        List<ItemMenu> opcoes = chatbot.iniciarConversa(conversa).opcoes();

        for (int i = 0; i < opcoes.size(); i++) {
            assertEquals(i + 1, opcoes.get(i).numero());
        }
    }

    @Test
    void aConversaFicaRegistrada() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, "2");

        assertTrue(conversa.getMensagens().stream()
                .anyMatch(m -> m.getRemetente() == Remetente.CLIENTE && m.getTexto().equals("2")));
        assertTrue(conversa.getMensagens().stream()
                .anyMatch(m -> m.getRemetente() == Remetente.BOT && m.getTexto().startsWith("Olá")));
    }

    // ---------- Escolher no menu leva para a fila ----------

    @Test
    void escolherFinanceiroCriaOCasoNaFilaDoFinanceiro() {
        chatbot.iniciarConversa(conversa);
        RespostaChatbot resposta = chatbot.responder(conversa, "2");

        assertEquals(List.of(Setor.FINANCEIRO), fila.setores);
        assertEquals(StatusConversa.NA_FILA, conversa.getStatus());
        assertTrue(resposta.naFila());
        assertTrue(resposta.opcoes().isEmpty());
    }

    @Test
    void clienteRecebeAPosicaoNaFilaEOAvisoDoResumo() {
        Conversa quemChegouAntes = novaConversa("2026112200002");
        chatbot.iniciarConversa(quemChegouAntes);
        chatbot.responder(quemChegouAntes, "1");

        chatbot.iniciarConversa(conversa);
        RespostaChatbot resposta = chatbot.responder(conversa, "1");

        assertTrue(resposta.mensagens().contains("Você é o 2º da fila. Seu protocolo é 2026112200001."));
        assertTrue(resposta.mensagens().contains(Chatbot.RESUMO_ENVIADO));
    }

    @Test
    void aceitaNumeroComPontoParentesesOuEspacos() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, " 1. ");

        assertEquals(List.of(Setor.SUPORTE_TECNICO), fila.setores);
    }

    // ---------- Pedir uma pessoa (p. 5) ----------

    @Test
    void digitarAtendentePerguntaOAssuntoEmVezDeDarErro() {
        chatbot.iniciarConversa(conversa);
        RespostaChatbot resposta = chatbot.responder(conversa, "Quero falar com um ATENDENTE");

        assertEquals(StatusConversa.ESCOLHENDO_ASSUNTO, conversa.getStatus());
        assertEquals(List.of("Suporte técnico", "Financeiro", "Outro assunto"), titulos(resposta));
        assertFalse(resposta.mensagens().get(0).startsWith("Não encontrei"));
    }

    @Test
    void escolherFalarComAtendenteTambemPerguntaOAssunto() {
        chatbot.iniciarConversa(conversa);
        RespostaChatbot resposta = chatbot.responder(conversa, "3");

        assertEquals(StatusConversa.ESCOLHENDO_ASSUNTO, conversa.getStatus());
        assertEquals(3, resposta.opcoes().size());
    }

    @Test
    void oAssuntoEscolhidoViraOSetorDoCaso() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, "atendente");
        RespostaChatbot resposta = chatbot.responder(conversa, "1");

        assertEquals(List.of(Setor.SUPORTE_TECNICO), fila.setores);
        assertTrue(resposta.naFila());
    }

    @Test
    void assuntoInvalidoPerguntaDeNovoSemEscalar() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, "atendente");
        RespostaChatbot resposta = chatbot.responder(conversa, "7");

        assertTrue(fila.conversas.isEmpty());
        assertTrue(resposta.mensagens().get(0).startsWith("Não encontrei esse assunto"));
        assertEquals(3, resposta.opcoes().size());
    }

    @Test
    void verOMenuDeNovoCancelaOPedidoDeAssunto() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, "atendente");
        RespostaChatbot resposta = chatbot.mostrarMenu(conversa);

        assertEquals(StatusConversa.EM_TRIAGEM, conversa.getStatus());
        assertEquals(List.of("Suporte técnico", "Financeiro", "Falar com atendente"), titulos(resposta));
    }

    @Test
    void reconheceAtendenteSemAcentoEHumano() {
        assertTrue(Chatbot.pedeUmaPessoa("quero um ATENDENTE"));
        assertTrue(Chatbot.pedeUmaPessoa("falar com humano"));
        assertFalse(Chatbot.pedeUmaPessoa("atendimento"));
    }

    // ---------- "O que o bot já tentou" ----------

    @Test
    void passosDaTriagemFicamGuardadosParaOAtendente() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, "quero ajuda");
        chatbot.responder(conversa, "atendente");
        chatbot.responder(conversa, "2");

        List<String> passos = conversa.getPassosDaTriagem();
        assertEquals(4, passos.size());
        assertTrue(passos.get(0).startsWith("Mostrou o menu inicial"));
        assertTrue(passos.get(1).contains("quero ajuda"));
        assertTrue(passos.get(2).contains("perguntou o assunto"));
        assertTrue(passos.get(3).contains("fila do setor Financeiro"));
    }

    // ---------- Depois de escalar ----------

    @Test
    void mensagemNaFilaVaiParaOHistoricoEInformaAPosicao() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, "2");
        RespostaChatbot resposta = chatbot.responder(conversa, "ainda estou aqui");

        assertTrue(resposta.mensagens().contains("Você é o 1º da fila."));
        assertEquals(1, fila.conversas.size());
        assertTrue(conversa.getMensagens().stream().anyMatch(m -> m.getTexto().equals("ainda estou aqui")));
    }

    @Test
    void depoisQueAlguemAssumeOClienteSabeQuem() {
        chatbot.iniciarConversa(conversa);
        chatbot.responder(conversa, "2");
        fila.atendente = "Ana Souza";

        RespostaChatbot resposta = chatbot.responder(conversa, "oi?");

        assertTrue(resposta.mensagens().stream().anyMatch(m -> m.startsWith("Ana Souza está com o seu caso")));
    }

    // ---------- Entradas inválidas ----------

    @Test
    void opcaoInexistenteAvisaEMostraOMenuDeNovo() {
        chatbot.iniciarConversa(conversa);
        RespostaChatbot resposta = chatbot.responder(conversa, "9");

        assertTrue(resposta.mensagens().get(0).startsWith("Não encontrei essa opção"));
        assertEquals(3, resposta.opcoes().size());
        assertTrue(fila.conversas.isEmpty());
    }

    @Test
    void mensagemVaziaPedeUmaOpcao() {
        chatbot.iniciarConversa(conversa);
        RespostaChatbot resposta = chatbot.responder(conversa, "   ");

        assertEquals(Chatbot.MENSAGEM_VAZIA, resposta.mensagens().get(0));
        assertEquals(3, resposta.opcoes().size());
    }

    @Test
    void mostrarMenuNaoRepeteAsBoasVindas() {
        chatbot.iniciarConversa(conversa);
        RespostaChatbot resposta = chatbot.mostrarMenu(conversa);

        assertEquals(List.of(Chatbot.PEDIDO_ESCOLHA), resposta.mensagens());
    }

    @Test
    void textoDaPosicaoUsaOrdinal() {
        assertEquals("Você é o 3º da fila.", Chatbot.textoDaPosicao(3));
    }
}
