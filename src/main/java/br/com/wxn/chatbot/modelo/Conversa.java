package br.com.wxn.chatbot.modelo;

import br.com.wxn.chatbot.enums.Remetente;
import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.enums.StatusConversa;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Uma conversa do cliente com o bot, identificada pelo protocolo.
 *
 * O protocolo nasce quando a conversa começa (p. 2 do wireframe) e é por ele
 * que o atendente encontra o caso (p. 12). A conversa guarda duas coisas que o
 * atendente recebe junto com o caso: o histórico de mensagens e os passos que
 * o bot já tentou.
 */
@Entity
public class Conversa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String protocolo;

    @Column(nullable = false)
    private LocalDateTime iniciadaEm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusConversa status;

    /** Setor escolhido na triagem; fica vazio até o cliente escolher. */
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Setor setor;

    @ManyToOne(cascade = CascadeType.PERSIST, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "conversa_id")
    @OrderColumn(name = "ordem")
    private List<Mensagem> mensagens = new ArrayList<>();

    /** "O que o bot já tentou", em frases curtas, na ordem em que aconteceu. */
    @ElementCollection
    @CollectionTable(name = "passo_triagem", joinColumns = @JoinColumn(name = "conversa_id"))
    @OrderColumn(name = "ordem")
    @Column(name = "descricao", length = 300)
    private List<String> passosDaTriagem = new ArrayList<>();

    protected Conversa() {
        // exigido pelo JPA
    }

    public Conversa(String protocolo, Cliente cliente, LocalDateTime iniciadaEm) {
        if (protocolo == null || protocolo.isBlank()) {
            throw new IllegalArgumentException("Toda conversa tem um protocolo.");
        }
        if (cliente == null) {
            throw new IllegalArgumentException("Toda conversa tem um cliente, mesmo que anônimo.");
        }
        if (iniciadaEm == null) {
            throw new IllegalArgumentException("A data de início é obrigatória.");
        }
        this.protocolo = protocolo;
        this.cliente = cliente;
        this.iniciadaEm = iniciadaEm;
        this.status = StatusConversa.EM_TRIAGEM;
    }

    public Mensagem registrarMensagem(Remetente remetente, String texto, LocalDateTime quando) {
        Mensagem mensagem = new Mensagem(remetente, texto, quando);
        mensagens.add(mensagem);
        return mensagem;
    }

    public void registrarPasso(String descricao) {
        if (descricao != null && !descricao.isBlank()) {
            passosDaTriagem.add(descricao);
        }
    }

    /** O cliente pediu uma pessoa: o bot pergunta o assunto antes de pôr na fila. */
    public void pedirAssunto() {
        exigirStatus(StatusConversa.EM_TRIAGEM, StatusConversa.ESCOLHENDO_ASSUNTO);
        this.status = StatusConversa.ESCOLHENDO_ASSUNTO;
    }

    /** O cliente cancelou o pedido de atendente e voltou para o menu inicial. */
    public void voltarParaTriagem() {
        exigirStatus(StatusConversa.EM_TRIAGEM, StatusConversa.ESCOLHENDO_ASSUNTO);
        this.status = StatusConversa.EM_TRIAGEM;
    }

    /** A conversa foi escalada e o caso entrou na fila do setor. */
    public void entrarNaFila(Setor setor) {
        if (setor == null) {
            throw new IllegalArgumentException("Para entrar na fila é preciso um setor.");
        }
        exigirStatus(StatusConversa.EM_TRIAGEM, StatusConversa.ESCOLHENDO_ASSUNTO);
        this.setor = setor;
        this.status = StatusConversa.NA_FILA;
    }

    /** Um atendente assumiu o caso desta conversa. */
    public void iniciarAtendimento() {
        exigirStatus(StatusConversa.NA_FILA);
        this.status = StatusConversa.EM_ATENDIMENTO;
    }

    public boolean foiEscalada() {
        return status == StatusConversa.NA_FILA || status == StatusConversa.EM_ATENDIMENTO;
    }

    private void exigirStatus(StatusConversa... permitidos) {
        for (StatusConversa permitido : permitidos) {
            if (status == permitido) {
                return;
            }
        }
        throw new IllegalStateException("A conversa " + protocolo + " está " + status
                + " e não pode fazer isso agora.");
    }

    public Long getId() {
        return id;
    }

    public String getProtocolo() {
        return protocolo;
    }

    public LocalDateTime getIniciadaEm() {
        return iniciadaEm;
    }

    public StatusConversa getStatus() {
        return status;
    }

    public Setor getSetor() {
        return setor;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public List<Mensagem> getMensagens() {
        return Collections.unmodifiableList(mensagens);
    }

    public List<String> getPassosDaTriagem() {
        return Collections.unmodifiableList(passosDaTriagem);
    }
}
