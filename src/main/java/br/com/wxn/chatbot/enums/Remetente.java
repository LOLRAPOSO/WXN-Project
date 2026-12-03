package br.com.wxn.chatbot.enums;

/** Quem escreveu uma mensagem da conversa. */
public enum Remetente {

    CLIENTE("Cliente"),
    BOT("Assistente virtual"),
    /** Avisos do sistema, como "Ana assumiu o atendimento". */
    SISTEMA("Sistema");

    private final String nome;

    Remetente(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }
}
