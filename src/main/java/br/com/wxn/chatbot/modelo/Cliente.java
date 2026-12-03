package br.com.wxn.chatbot.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**
 * Quem conversa com o bot.
 *
 * O cliente não faz login: no wireframe (p. 2), identificar-se é opcional.
 * Por isso toda conversa começa com um cliente anônimo, que pode ser
 * identificado depois. CPF e telefone são texto: um CPF pode começar com zero
 * e um telefone tem +55 e DDD, o que não cabe num int.
 */
@Entity
public class Cliente {

    static final String NAO_IDENTIFICADO = "Cliente não identificado";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 120)
    private String nome;

    @Column(length = 11)
    private String cpf;

    @Column(length = 20)
    private String telefone;

    protected Cliente() {
        // exigido pelo JPA
    }

    /** Cliente que ainda não disse quem é. */
    public static Cliente anonimo() {
        return new Cliente();
    }

    /**
     * Identifica o cliente pelo nome e CPF.
     *
     * @param cpf com ou sem pontuação ("123.456.789-09" ou "12345678909")
     */
    public void identificar(String nome, String cpf) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome é obrigatório para identificar o cliente.");
        }
        String somenteDigitos = cpf == null ? "" : cpf.replaceAll("\\D", "");
        if (somenteDigitos.length() != 11) {
            throw new IllegalArgumentException("O CPF precisa ter 11 dígitos.");
        }
        this.nome = nome.trim();
        this.cpf = somenteDigitos;
    }

    public void informarTelefone(String telefone) {
        if (telefone == null || telefone.replaceAll("\\D", "").length() < 10) {
            throw new IllegalArgumentException("O telefone precisa ter DDD e número.");
        }
        this.telefone = telefone.trim();
    }

    public boolean estaIdentificado() {
        return nome != null && cpf != null;
    }

    /** Como o cliente aparece para o atendente no resumo do caso (p. 12). */
    public String descricao() {
        return estaIdentificado() ? nome : NAO_IDENTIFICADO;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public String getTelefone() {
        return telefone;
    }
}
