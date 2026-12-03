package br.com.wxn.chatbot.modelo;

import java.util.List;

/**
 * O que o bot devolve a cada interação.
 *
 * @param protocolo  o protocolo da conversa, mostrado no topo do chat
 * @param mensagens  as mensagens de texto do bot, em ordem
 * @param opcoes     as opções numeradas que o cliente pode escolher (vazia quando não há menu)
 * @param naFila     verdadeiro quando a conversa já foi escalada; a tela passa a
 *                   acompanhar a posição na fila
 */
public record RespostaChatbot(String protocolo, List<String> mensagens, List<ItemMenu> opcoes, boolean naFila) {

    public RespostaChatbot {
        mensagens = List.copyOf(mensagens);
        opcoes = List.copyOf(opcoes);
    }

    /** Uma opção do menu como aparece para o cliente: "1 - Suporte técnico". */
    public record ItemMenu(int numero, String titulo) {
    }
}
