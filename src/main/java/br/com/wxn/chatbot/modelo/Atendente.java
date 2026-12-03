package br.com.wxn.chatbot.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**
 * Funcionário da WXN que assume os casos escalados.
 *
 * Na Semana 16 a tela "Casos escalados" abre sem login (ver o acompanhamento),
 * então o atendente ainda não tem credenciais. Quando o modo administrador
 * entrar (p. 9), a senha vai para cá como hash, conferida por um método
 * do tipo senhaConfere(tentativa), sem getter público.
 */
@Entity
public class Atendente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    protected Atendente() {
        // exigido pelo JPA
    }

    public Atendente(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do atendente é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }
}
