package br.com.wxn.chatbot.servico;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Regra do protocolo, como aparece no wireframe (p. 2): a data do dia
 * seguida de uma sequência de cinco dígitos. Ex.: 2026112200042.
 */
public final class GeradorProtocolo {

    private static final DateTimeFormatter DIA = DateTimeFormatter.BASIC_ISO_DATE; // yyyyMMdd
    static final int MAXIMO_POR_DIA = 99_999;

    private GeradorProtocolo() {
    }

    /** O prefixo comum a todos os protocolos do dia. */
    public static String prefixoDoDia(LocalDate dia) {
        return dia.format(DIA);
    }

    /**
     * @param dia               o dia da conversa
     * @param jaEmitidosNoDia   quantos protocolos já saíram nesse dia
     */
    public static String gerar(LocalDate dia, long jaEmitidosNoDia) {
        if (jaEmitidosNoDia < 0) {
            throw new IllegalArgumentException("A quantidade emitida não pode ser negativa.");
        }
        long sequencia = jaEmitidosNoDia + 1;
        if (sequencia > MAXIMO_POR_DIA) {
            throw new IllegalStateException("Limite de protocolos do dia atingido.");
        }
        return prefixoDoDia(dia) + String.format("%05d", sequencia);
    }
}
