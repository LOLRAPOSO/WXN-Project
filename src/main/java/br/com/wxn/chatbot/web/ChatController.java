package br.com.wxn.chatbot.web;

import br.com.wxn.chatbot.modelo.RespostaChatbot;
import br.com.wxn.chatbot.servico.ServicoConversa;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API que a tela do chat (static/index.html) consome.
 * Não tem regra de negócio aqui: só repassa para o {@link ServicoConversa}.
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ServicoConversa servicoConversa;

    public ChatController(ServicoConversa servicoConversa) {
        this.servicoConversa = servicoConversa;
    }

    /** O cliente abriu o chat: cria a conversa e devolve o protocolo, as boas-vindas e o menu. */
    @PostMapping("/inicio")
    public RespostaChatbot iniciar() {
        return servicoConversa.iniciar();
    }

    /** Mostra o menu inicial de novo. */
    @GetMapping("/menu")
    public RespostaChatbot menu(@RequestParam String protocolo) {
        return servicoConversa.mostrarMenu(protocolo);
    }

    /** Recebe o que o cliente digitou ou a opção em que ele clicou. */
    @PostMapping("/mensagem")
    public RespostaChatbot responder(@RequestBody MensagemCliente mensagem) {
        if (mensagem == null) {
            return servicoConversa.responder(null, null);
        }
        return servicoConversa.responder(mensagem.protocolo(), mensagem.texto());
    }

    /** Corpo do POST: {"protocolo": "2026112200001", "texto": "1"} */
    public record MensagemCliente(String protocolo, String texto) {
    }
}
