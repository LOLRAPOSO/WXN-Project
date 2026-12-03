package br.com.wxn.chatbot.conhecimento;

import br.com.wxn.chatbot.enums.Setor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Um nó da árvore de decisão da triagem.
 *
 * Uma opção faz uma de duas coisas:
 * - encaminha o cliente para a fila de um setor (tem setor); ou
 * - abre um submenu (tem subopções), como "Falar com atendente",
 *   que pergunta o assunto antes de pôr o cliente na fila.
 */
public class OpcaoMenu {

    private final String titulo;
    private final Setor setor;
    private final String resposta;
    private final List<OpcaoMenu> subopcoes = new ArrayList<>();

    /**
     * @param titulo   texto mostrado no menu (ex.: "Financeiro")
     * @param setor    setor de destino desta opção, ou null se ela só abre um submenu
     * @param resposta mensagem que o bot envia quando o cliente escolhe esta opção
     */
    public OpcaoMenu(String titulo, Setor setor, String resposta) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("O título da opção é obrigatório.");
        }
        if (resposta == null || resposta.isBlank()) {
            throw new IllegalArgumentException("A resposta da opção é obrigatória.");
        }
        this.titulo = titulo;
        this.setor = setor;
        this.resposta = resposta;
    }

    public OpcaoMenu adicionarSubopcao(OpcaoMenu subopcao) {
        if (subopcao == null) {
            throw new IllegalArgumentException("A subopção não pode ser nula.");
        }
        subopcoes.add(subopcao);
        return this;
    }

    /** Verdadeiro quando escolher esta opção põe o cliente direto na fila. */
    public boolean encaminhaParaFila() {
        return setor != null && subopcoes.isEmpty();
    }

    public String getTitulo() {
        return titulo;
    }

    public Setor getSetor() {
        return setor;
    }

    public String getResposta() {
        return resposta;
    }

    public List<OpcaoMenu> getSubopcoes() {
        return Collections.unmodifiableList(subopcoes);
    }

    public boolean temSubopcoes() {
        return !subopcoes.isEmpty();
    }
}
