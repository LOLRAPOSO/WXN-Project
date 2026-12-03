package br.com.wxn.chatbot.ia;

import java.util.Optional;

/**
 * O que o Chatbot precisa de uma IA: uma pergunta entra, uma resposta sai.
 *
 * Optional vazio significa "a IA não sabe, está desligada ou falhou". Nesse caso
 * o Chatbot segue o comportamento de antes (mostra o menu), então a IA nunca
 * derruba o atendimento.
 */
public interface AssistenteIa {

    Optional<String> responder(String pergunta);

    /** IA desligada: usada nos testes e quando LLM_ATIVO=false. */
    static AssistenteIa desligado() {
        return pergunta -> Optional.empty();
    }
}
