package br.com.wxn.chatbot.modelo;

import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.enums.StatusCaso;
import br.com.wxn.chatbot.excecao.CasoJaAssumidoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * O "Ticket" do projeto: uma conversa que o bot passou para uma pessoa.
 *
 * É o que aparece na tela "Casos escalados" (p. 12 do wireframe). O caso não
 * tem protocolo próprio: usa o da conversa que o originou. O setor é copiado
 * da conversa no momento em que o caso entra na fila, para que a fila não
 * mude se a conversa for reclassificada depois.
 */
@Entity
public class CasoEscalado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "conversa_id", unique = true)
    private Conversa conversa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Setor setor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusCaso status;

    @ManyToOne
    @JoinColumn(name = "atendente_id")
    private Atendente atendente;

    @Column(nullable = false)
    private LocalDateTime criadoEm;

    private LocalDateTime assumidoEm;

    protected CasoEscalado() {
        // exigido pelo JPA
    }

    /**
     * Escala a conversa: o caso nasce aguardando na fila do setor
     * e a conversa passa a estar "na fila".
     */
    public CasoEscalado(Conversa conversa, Setor setor, LocalDateTime criadoEm) {
        if (conversa == null) {
            throw new IllegalArgumentException("Todo caso vem de uma conversa.");
        }
        if (criadoEm == null) {
            throw new IllegalArgumentException("A data de criação é obrigatória.");
        }
        conversa.entrarNaFila(setor);
        this.conversa = conversa;
        this.setor = setor;
        this.criadoEm = criadoEm;
        this.status = StatusCaso.AGUARDANDO;
    }

    /**
     * O atendente assume o caso, que sai da fila.
     *
     * @throws CasoJaAssumidoException se outro atendente já assumiu
     */
    public void assumir(Atendente quem, LocalDateTime agora) {
        if (quem == null) {
            throw new IllegalArgumentException("É preciso dizer qual atendente assume o caso.");
        }
        if (atendente != null) {
            if (mesmoAtendente(atendente, quem)) {
                return; // clicar duas vezes não muda nada
            }
            throw new CasoJaAssumidoException(getProtocolo(), atendente.getNome());
        }
        this.atendente = quem;
        this.assumidoEm = agora;
        this.status = StatusCaso.EM_ATENDIMENTO;
        conversa.iniciarAtendimento();
    }

    private static boolean mesmoAtendente(Atendente a, Atendente b) {
        if (a == b) {
            return true;
        }
        return a.getId() != null && Objects.equals(a.getId(), b.getId());
    }

    public boolean estaNaFila() {
        return status == StatusCaso.AGUARDANDO;
    }

    /**
     * Minutos de espera. É calculado, e não guardado: um valor salvo no banco
     * ficaria errado um minuto depois. Depois de assumido, para de contar.
     */
    public long tempoDeEsperaEmMinutos(LocalDateTime agora) {
        LocalDateTime fim = assumidoEm != null ? assumidoEm : agora;
        return Math.max(0, Duration.between(criadoEm, fim).toMinutes());
    }

    /** O assunto que aparece no resumo: por enquanto, o setor escolhido pelo cliente. */
    public String getAssunto() {
        return setor.getNome();
    }

    /** O que o bot já tentou antes de escalar, para o atendente não começar do zero. */
    public List<String> oQueOBotJaTentou() {
        return conversa.getPassosDaTriagem();
    }

    public String getProtocolo() {
        return conversa.getProtocolo();
    }

    public Long getId() {
        return id;
    }

    public Conversa getConversa() {
        return conversa;
    }

    public Setor getSetor() {
        return setor;
    }

    public StatusCaso getStatus() {
        return status;
    }

    public Atendente getAtendente() {
        return atendente;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAssumidoEm() {
        return assumidoEm;
    }
}
