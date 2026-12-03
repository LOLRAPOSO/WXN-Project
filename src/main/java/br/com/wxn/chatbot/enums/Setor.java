package br.com.wxn.chatbot.enums;

/**
 * Setores da WXN que recebem casos na fila de atendimento.
 *
 * "Falar com atendente" não está aqui de propósito: é uma ação do menu,
 * e não um setor. Quem escolhe essa ação diz o assunto e cai num destes setores.
 */
public enum Setor {

    SUPORTE_TECNICO("Suporte técnico"),
    FINANCEIRO("Financeiro"),
    OUTRO("Outro assunto");

    private final String nome;

    Setor(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }
}
