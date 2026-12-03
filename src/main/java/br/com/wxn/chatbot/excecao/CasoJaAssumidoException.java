package br.com.wxn.chatbot.excecao;

/** Lançada quando alguém tenta assumir um caso que outro atendente já assumiu. */
public class CasoJaAssumidoException extends RuntimeException {

    public CasoJaAssumidoException(String protocolo, String atendente) {
        super("O caso " + protocolo + " já foi assumido por " + atendente + ".");
    }
}
