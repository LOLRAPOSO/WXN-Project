package br.com.wxn.chatbot.servico;

import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.modelo.Conversa;

import java.util.Optional;

/**
 * O que o {@link Chatbot} precisa da fila, sem saber como ela é guardada.
 *
 * Quem implementa é o {@link ServicoEscalonamento}, que usa o banco. Nos testes
 * do Chatbot entra uma fila em memória, e por isso eles rodam sem subir o Spring.
 */
public interface FilaDeAtendimento {

    /**
     * Escala a conversa para a fila do setor.
     *
     * @return a posição do novo caso na fila, começando em 1
     */
    int encaminhar(Conversa conversa, Setor setor);

    /** Posição atual da conversa na fila, ou 0 se ela não está esperando. */
    int posicaoNaFila(Conversa conversa);

    /** Nome do atendente que assumiu o caso desta conversa, se alguém assumiu. */
    Optional<String> atendenteResponsavel(Conversa conversa);
}
