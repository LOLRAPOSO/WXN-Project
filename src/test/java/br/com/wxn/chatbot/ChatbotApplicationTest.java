package br.com.wxn.chatbot;

import br.com.wxn.chatbot.web.CasoController;
import br.com.wxn.chatbot.web.ChatController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Confere que a aplicação sobe e que o Spring liga as telas à camada de negócio. */
@SpringBootTest
class ChatbotApplicationTest {

    @Autowired
    private ChatController chatController;

    @Autowired
    private CasoController casoController;

    @Test
    void aplicacaoSobeComOsDoisControllers() {
        assertNotNull(chatController);
        assertNotNull(casoController);
    }

    @Test
    void atendentesDeExemploSaoCadastradosAoIniciar() {
        assertFalse(casoController.atendentes().isEmpty());
    }
}
