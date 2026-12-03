package br.com.wxn.chatbot.enums;

/** Situação de um caso escalado na fila. */
public enum StatusCaso {

    AGUARDANDO("Aguardando atendente"),
    EM_ATENDIMENTO("Em atendimento");

    private final String nome;

    StatusCaso(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }
}
