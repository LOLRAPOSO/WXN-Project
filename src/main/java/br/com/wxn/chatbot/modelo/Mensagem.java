package br.com.wxn.chatbot.modelo;

import br.com.wxn.chatbot.enums.Remetente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/**
 * Uma mensagem registrada na conversa. É com elas que o atendente vê
 * "Ver conversa completa" (p. 12). Depois de criada, não muda.
 */
@Entity
public class Mensagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Remetente remetente;

    @Column(nullable = false, length = 1000)
    private String texto;

    @Column(nullable = false)
    private LocalDateTime enviadaEm;

    protected Mensagem() {
        // exigido pelo JPA
    }

    public Mensagem(Remetente remetente, String texto, LocalDateTime enviadaEm) {
        if (remetente == null) {
            throw new IllegalArgumentException("Toda mensagem tem um remetente.");
        }
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("A mensagem não pode ser vazia.");
        }
        if (enviadaEm == null) {
            throw new IllegalArgumentException("A data de envio é obrigatória.");
        }
        this.remetente = remetente;
        this.texto = texto.length() > 1000 ? texto.substring(0, 1000) : texto;
        this.enviadaEm = enviadaEm;
    }

    public Long getId() {
        return id;
    }

    public Remetente getRemetente() {
        return remetente;
    }

    public String getTexto() {
        return texto;
    }

    public LocalDateTime getEnviadaEm() {
        return enviadaEm;
    }
}
