package br.com.wxn.chatbot.enums;

/** Em que ponto da jornada a conversa do cliente está. */
public enum StatusConversa {

    /** O cliente está no menu inicial. */
    EM_TRIAGEM,

    /** O cliente pediu um atendente e o bot perguntou o assunto (p. 5 do wireframe). */
    ESCOLHENDO_ASSUNTO,

    /** A conversa virou um caso escalado e espera na fila. */
    NA_FILA,

    /** Um atendente assumiu o caso. */
    EM_ATENDIMENTO
}
