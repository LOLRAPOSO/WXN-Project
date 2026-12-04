package br.com.wxn.chatbot.servico;

import br.com.wxn.chatbot.conhecimento.OpcaoMenu;
import br.com.wxn.chatbot.enums.Remetente;
import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.enums.StatusConversa;
import br.com.wxn.chatbot.ia.AssistenteIa;
import br.com.wxn.chatbot.modelo.Conversa;
import br.com.wxn.chatbot.modelo.RespostaChatbot;
import br.com.wxn.chatbot.modelo.RespostaChatbot.ItemMenu;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Regras da conversa com o cliente: a triagem por menu (Épico 1) e a passagem
 * para uma pessoa (Épico 3).
 *
 * O Chatbot não sabe que existe banco nem HTTP. Ele recebe a {@link Conversa},
 * registra nela o que foi dito e, quando o cliente pede uma pessoa, entrega a
 * conversa à {@link FilaDeAtendimento}. Por isso pode ser testado sem o Spring.
 */
public class Chatbot {

    static final String BOAS_VINDAS = "Olá! Eu sou o assistente virtual da WXN.";
    static final String AVISO_ATENDENTE =
            "A qualquer momento, digite atendente para falar com uma pessoa.";
    static final String PEDIDO_ESCOLHA = "Sobre o que você quer falar? Escolha uma opção:";
    static final String MENSAGEM_VAZIA = "Digite sua dúvida ou o número de uma das opções.";
    static final String RESUMO_ENVIADO =
            "O atendente já recebeu o resumo da sua conversa, então você não vai precisar repetir nada.";

    /** Aceita "2", " 2 ", "2." ou "2)". */
    private static final Pattern NUMERO = Pattern.compile("^\\s*(\\d{1,3})\\s*[.)]?\\s*$");

    /** "atendente" ou "humano" em qualquer lugar da frase, sem diferenciar maiúsculas e acentos. */
    private static final Pattern PEDIDO_DE_PESSOA = Pattern.compile("\\b(atendente|humano)\\b");

    private final MotorTriagem motorTriagem;
    private final FilaDeAtendimento fila;
    private final Clock relogio;
    private final AssistenteIa assistente;

    /** Sem IA: usado nos testes. */
    public Chatbot(MotorTriagem motorTriagem, FilaDeAtendimento fila, Clock relogio) {
        this(motorTriagem, fila, relogio, AssistenteIa.desligado());
    }

    public Chatbot(MotorTriagem motorTriagem, FilaDeAtendimento fila, Clock relogio,
                   AssistenteIa assistente) {
        this.motorTriagem = motorTriagem;
        this.fila = fila;
        this.relogio = relogio;
        this.assistente = assistente;
    }

    /** Primeira mensagem do bot quando o cliente abre o chat (p. 2). */
    public RespostaChatbot iniciarConversa(Conversa conversa) {
        List<ItemMenu> menu = itens(motorTriagem.getMenuInicial());
        conversa.registrarPasso("Mostrou o menu inicial: " + titulos(menu) + ".");
        return responderCom(conversa, List.of(BOAS_VINDAS, AVISO_ATENDENTE, PEDIDO_ESCOLHA), menu);
    }

    /** Mostra o menu inicial de novo, sem repetir as boas-vindas. */
    public RespostaChatbot mostrarMenu(Conversa conversa) {
        if (conversa.foiEscalada()) {
            return situacaoNaFila(conversa, List.of());
        }
        if (conversa.getStatus() == StatusConversa.ESCOLHENDO_ASSUNTO) {
            conversa.voltarParaTriagem();
        }
        return responderCom(conversa, List.of(PEDIDO_ESCOLHA), itens(motorTriagem.getMenuInicial()));
    }

    /** Trata o que o cliente digitou ou a opção em que ele clicou. */
    public RespostaChatbot responder(Conversa conversa, String texto) {
        if (texto == null || texto.isBlank()) {
            return responderCom(conversa, List.of(MENSAGEM_VAZIA), opcoesDaEtapa(conversa));
        }
        conversa.registrarMensagem(Remetente.CLIENTE, texto.trim(), agora());

        if (conversa.foiEscalada()) {
            return situacaoNaFila(conversa, List.of(
                    "Recebi sua mensagem. Ela já está no histórico que o atendente vai ler."));
        }

        Optional<Integer> numero = lerNumero(texto);
        if (conversa.getStatus() == StatusConversa.ESCOLHENDO_ASSUNTO) {
            return responderAssunto(conversa, texto, numero);
        }
        if (numero.isEmpty() && pedeUmaPessoa(texto)) {
            conversa.registrarPasso("Cliente digitou “" + texto.trim() + "”; o bot perguntou o assunto.");
            return perguntarAssunto(conversa);
        }
        return responderMenuInicial(conversa, texto, numero);
    }

    private RespostaChatbot responderMenuInicial(Conversa conversa, String texto, Optional<Integer> numero) {
        Optional<OpcaoMenu> escolhida = numero.flatMap(motorTriagem::escolher);
        if (escolhida.isEmpty()) {
            if (numero.isEmpty()) {
                Optional<String> daIa = assistente.responder(texto.trim());
                if (daIa.isPresent()) {
                    conversa.registrarPasso("Cliente perguntou “" + texto.trim() + "”; a IA respondeu.");
                    return responderCom(conversa, List.of(daIa.get()), itens(motorTriagem.getMenuInicial()));
                }
            }
            conversa.registrarPasso("Não entendeu “" + texto.trim() + "” e mostrou o menu de novo.");
            String erro = "Não encontrei essa opção. Digite um número de 1 a "
                    + motorTriagem.getMenuInicial().size() + ", ou digite atendente.";
            return responderCom(conversa, List.of(erro), itens(motorTriagem.getMenuInicial()));
        }

        OpcaoMenu opcao = escolhida.get();
        if (opcao.temSubopcoes()) {
            conversa.registrarPasso("Cliente escolheu “" + opcao.getTitulo() + "”; o bot perguntou o assunto.");
            return perguntarAssunto(conversa);
        }
        return encaminhar(conversa, opcao);
    }

    private RespostaChatbot responderAssunto(Conversa conversa, String texto, Optional<Integer> numero) {
        Optional<OpcaoMenu> assunto = numero.flatMap(motorTriagem::escolherAssunto);
        if (assunto.isEmpty()) {
            List<OpcaoMenu> assuntos = motorTriagem.opcaoFalarComAtendente().getSubopcoes();
            conversa.registrarPasso("Não entendeu o assunto “" + texto.trim() + "” e perguntou de novo.");
            return responderCom(conversa,
                    List.of("Não encontrei esse assunto. Digite um número de 1 a " + assuntos.size() + "."),
                    itens(assuntos));
        }
        return encaminhar(conversa, assunto.get());
    }

    private RespostaChatbot perguntarAssunto(Conversa conversa) {
        conversa.pedirAssunto();
        OpcaoMenu falarComAtendente = motorTriagem.opcaoFalarComAtendente();
        return responderCom(conversa, List.of(falarComAtendente.getResposta()),
                itens(falarComAtendente.getSubopcoes()));
    }

    /** Põe a conversa na fila do setor e conta ao cliente a posição (p. 5). */
    private RespostaChatbot encaminhar(Conversa conversa, OpcaoMenu opcao) {
        Setor setor = opcao.getSetor();
        conversa.registrarPasso("Cliente escolheu “" + opcao.getTitulo()
                + "”; o bot encaminhou para a fila do setor " + setor.getNome() + ".");
        int posicao = fila.encaminhar(conversa, setor);

        List<String> mensagens = List.of(
                opcao.getResposta(),
                "Encaminhei seu atendimento para uma pessoa do setor " + setor.getNome() + ".",
                RESUMO_ENVIADO,
                textoDaPosicao(posicao) + " Seu protocolo é " + conversa.getProtocolo() + ".");
        return responderCom(conversa, mensagens, List.of());
    }

    private RespostaChatbot situacaoNaFila(Conversa conversa, List<String> antes) {
        List<String> mensagens = new ArrayList<>(antes);
        Optional<String> atendente = fila.atendenteResponsavel(conversa);
        if (atendente.isPresent()) {
            mensagens.add(atendente.get() + " está com o seu caso e já pode ler toda a conversa.");
        } else {
            mensagens.add(textoDaPosicao(fila.posicaoNaFila(conversa)));
        }
        return responderCom(conversa, mensagens, List.of());
    }

    /** "Você é o 3º da fila." */
    static String textoDaPosicao(int posicao) {
        if (posicao <= 0) {
            return "Seu caso está com a equipe de atendimento.";
        }
        return "Você é o " + posicao + "º da fila.";
    }

    /** Registra as falas do bot no histórico e monta a resposta para a tela. */
    private RespostaChatbot responderCom(Conversa conversa, List<String> mensagens, List<ItemMenu> opcoes) {
        LocalDateTime quando = agora();
        for (String mensagem : mensagens) {
            conversa.registrarMensagem(Remetente.BOT, mensagem, quando);
        }
        if (!opcoes.isEmpty()) {
            String lista = opcoes.stream()
                    .map(item -> item.numero() + ". " + item.titulo())
                    .collect(Collectors.joining(" · "));
            conversa.registrarMensagem(Remetente.BOT, "Opções: " + lista, quando);
        }
        return new RespostaChatbot(conversa.getProtocolo(), mensagens, opcoes, conversa.foiEscalada());
    }

    private List<ItemMenu> opcoesDaEtapa(Conversa conversa) {
        if (conversa.foiEscalada()) {
            return List.of();
        }
        if (conversa.getStatus() == StatusConversa.ESCOLHENDO_ASSUNTO) {
            return itens(motorTriagem.opcaoFalarComAtendente().getSubopcoes());
        }
        return itens(motorTriagem.getMenuInicial());
    }

    private static List<ItemMenu> itens(List<OpcaoMenu> opcoes) {
        List<ItemMenu> itens = new ArrayList<>();
        for (int i = 0; i < opcoes.size(); i++) {
            itens.add(new ItemMenu(i + 1, opcoes.get(i).getTitulo()));
        }
        return itens;
    }

    private static String titulos(List<ItemMenu> itens) {
        return itens.stream().map(ItemMenu::titulo).collect(Collectors.joining(", "));
    }

    private static Optional<Integer> lerNumero(String texto) {
        Matcher matcher = NUMERO.matcher(texto);
        return matcher.matches() ? Optional.of(Integer.parseInt(matcher.group(1))) : Optional.empty();
    }

    static boolean pedeUmaPessoa(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
        return PEDIDO_DE_PESSOA.matcher(semAcento).find();
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(relogio);
    }
}