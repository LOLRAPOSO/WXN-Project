package br.com.wxn.chatbot.servico;

import br.com.wxn.chatbot.conhecimento.OpcaoMenu;
import br.com.wxn.chatbot.enums.Setor;

import java.util.List;
import java.util.Optional;

/**
 * Guarda a árvore de decisão e resolve a escolha do cliente.
 *
 * O menu fica em memória. Quando as dúvidas frequentes (p. 3) entrarem,
 * basta passar no construtor um menu carregado do banco.
 */
public class MotorTriagem {

    static final String SUPORTE_TECNICO = "Suporte técnico";
    static final String FINANCEIRO = "Financeiro";
    static final String FALAR_COM_ATENDENTE = "Falar com atendente";

    private final List<OpcaoMenu> menuInicial;

    /** Cria o motor com o menu padrão da WXN. */
    public MotorTriagem() {
        this(menuPadrao());
    }

    public MotorTriagem(List<OpcaoMenu> menuInicial) {
        if (menuInicial == null || menuInicial.isEmpty()) {
            throw new IllegalArgumentException("O menu inicial precisa ter pelo menos uma opção.");
        }
        this.menuInicial = List.copyOf(menuInicial);
    }

    /** Opções do primeiro nível, na ordem em que são numeradas (1, 2, 3...). */
    public List<OpcaoMenu> getMenuInicial() {
        return menuInicial;
    }

    /**
     * Devolve a opção do menu inicial com o número escolhido pelo cliente.
     *
     * @param numero número mostrado no menu, começando em 1
     * @return a opção, ou vazio se o número não existir no menu
     */
    public Optional<OpcaoMenu> escolher(int numero) {
        return escolherEm(menuInicial, numero);
    }

    /**
     * A opção que abre o pedido de atendente. É para ela que o bot vai quando o
     * cliente digita "atendente" em vez de escolher um número.
     */
    public OpcaoMenu opcaoFalarComAtendente() {
        return menuInicial.stream()
                .filter(OpcaoMenu::temSubopcoes)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("O menu não tem a opção de falar com atendente."));
    }

    /** Resolve o número escolhido na pergunta "Qual é o assunto?". */
    public Optional<OpcaoMenu> escolherAssunto(int numero) {
        return escolherEm(opcaoFalarComAtendente().getSubopcoes(), numero);
    }

    private static Optional<OpcaoMenu> escolherEm(List<OpcaoMenu> opcoes, int numero) {
        if (numero < 1 || numero > opcoes.size()) {
            return Optional.empty();
        }
        return Optional.of(opcoes.get(numero - 1));
    }

    /**
     * Menu da p. 2 do wireframe, só com as três opções desta entrega.
     * "Consultar status" e "Dúvidas frequentes" ficam para depois.
     */
    static List<OpcaoMenu> menuPadrao() {
        OpcaoMenu falarComAtendente = new OpcaoMenu(FALAR_COM_ATENDENTE, null,
                "Claro, vou chamar uma pessoa. Qual é o assunto?")
                .adicionarSubopcao(new OpcaoMenu(SUPORTE_TECNICO, Setor.SUPORTE_TECNICO,
                        "Certo, seu assunto é Suporte técnico."))
                .adicionarSubopcao(new OpcaoMenu(FINANCEIRO, Setor.FINANCEIRO,
                        "Certo, seu assunto é Financeiro."))
                .adicionarSubopcao(new OpcaoMenu("Outro assunto", Setor.OUTRO,
                        "Certo, vou passar seu caso para a equipe de atendimento."));

        return List.of(
                new OpcaoMenu(SUPORTE_TECNICO, Setor.SUPORTE_TECNICO,
                        "Certo, seu assunto é Suporte técnico."),
                new OpcaoMenu(FINANCEIRO, Setor.FINANCEIRO,
                        "Certo, seu assunto é Financeiro."),
                falarComAtendente);
    }
}
