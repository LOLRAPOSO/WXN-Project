package br.com.wxn.chatbot.servico;

import br.com.wxn.chatbot.excecao.NaoEncontradoException;
import br.com.wxn.chatbot.modelo.Cliente;
import br.com.wxn.chatbot.modelo.Conversa;
import br.com.wxn.chatbot.modelo.RespostaChatbot;
import br.com.wxn.chatbot.repositorio.ConversaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Registra a conversa da triagem (Épico 1).
 *
 * Cria a conversa com o protocolo, carrega a conversa a cada mensagem, passa
 * para o {@link Chatbot} decidir a resposta e grava tudo no banco. É isso que
 * faz o histórico existir quando o caso chega ao atendente.
 */
@Service
@Transactional
public class ServicoConversa {

    private final ConversaRepository conversas;
    private final Chatbot chatbot;
    private final Clock relogio;

    public ServicoConversa(ConversaRepository conversas, Chatbot chatbot, Clock relogio) {
        this.conversas = conversas;
        this.chatbot = chatbot;
        this.relogio = relogio;
    }

    /** O cliente abriu o chat: nasce a conversa, com protocolo e cliente anônimo. */
    public RespostaChatbot iniciar() {
        LocalDateTime agora = LocalDateTime.now(relogio);
        long emitidosHoje = conversas.countByProtocoloStartingWith(
                GeradorProtocolo.prefixoDoDia(agora.toLocalDate()));
        String protocolo = GeradorProtocolo.gerar(agora.toLocalDate(), emitidosHoje);

        Conversa conversa = conversas.save(new Conversa(protocolo, Cliente.anonimo(), agora));
        RespostaChatbot resposta = chatbot.iniciarConversa(conversa);
        conversas.save(conversa);
        return resposta;
    }

    public RespostaChatbot responder(String protocolo, String texto) {
        Conversa conversa = buscar(protocolo);
        RespostaChatbot resposta = chatbot.responder(conversa, texto);
        conversas.save(conversa);
        return resposta;
    }

    public RespostaChatbot mostrarMenu(String protocolo) {
        Conversa conversa = buscar(protocolo);
        RespostaChatbot resposta = chatbot.mostrarMenu(conversa);
        conversas.save(conversa);
        return resposta;
    }

    @Transactional(readOnly = true)
    public Conversa buscar(String protocolo) {
        if (protocolo == null || protocolo.isBlank()) {
            throw new NaoEncontradoException("Informe o protocolo da conversa.");
        }
        return conversas.findByProtocolo(protocolo.trim())
                .orElseThrow(() -> new NaoEncontradoException("Não existe conversa com o protocolo " + protocolo + "."));
    }
}
