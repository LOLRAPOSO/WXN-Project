package br.com.wxn.chatbot.excecao;

/** Lançada quando a conversa, o caso ou o atendente pedido não existe. */
public class NaoEncontradoException extends RuntimeException {

    public NaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
