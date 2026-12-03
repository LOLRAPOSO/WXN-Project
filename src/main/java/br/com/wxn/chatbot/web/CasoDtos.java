package br.com.wxn.chatbot.web;

import br.com.wxn.chatbot.modelo.Atendente;
import br.com.wxn.chatbot.modelo.CasoEscalado;
import br.com.wxn.chatbot.modelo.Mensagem;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** O formato em que os casos saem para a tela (JSON). Só dados, sem regra. */
public final class CasoDtos {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private CasoDtos() {
    }

    public record Painel(List<CasoNaLista> fila, List<CasoNaLista> emAtendimento) {
    }

    /** Um card da fila (p. 12): protocolo, setor e tempo de espera. */
    public record CasoNaLista(Long id, String protocolo, String setor, long tempoDeEsperaMinutos,
                              String status, String atendente, String chegouEm) {

        static CasoNaLista de(CasoEscalado caso, LocalDateTime agora) {
            return new CasoNaLista(
                    caso.getId(),
                    caso.getProtocolo(),
                    caso.getSetor().getNome(),
                    caso.tempoDeEsperaEmMinutos(agora),
                    caso.getStatus().getNome(),
                    caso.getAtendente() == null ? null : caso.getAtendente().getNome(),
                    caso.getCriadoEm().format(HORA));
        }
    }

    /** O caso selecionado: resumo, "O que o bot já tentou" e a conversa completa. */
    public record CasoDetalhe(Long id, String protocolo, String cliente, String setor, String assunto,
                              String status, boolean naFila, long tempoDeEsperaMinutos, String atendente,
                              String chegouEm, List<String> oQueOBotJaTentou, List<MensagemDto> conversa) {

        static CasoDetalhe de(CasoEscalado caso, LocalDateTime agora) {
            return new CasoDetalhe(
                    caso.getId(),
                    caso.getProtocolo(),
                    caso.getConversa().getCliente().descricao(),
                    caso.getSetor().getNome(),
                    caso.getAssunto(),
                    caso.getStatus().getNome(),
                    caso.estaNaFila(),
                    caso.tempoDeEsperaEmMinutos(agora),
                    caso.getAtendente() == null ? null : caso.getAtendente().getNome(),
                    caso.getCriadoEm().format(HORA),
                    List.copyOf(caso.oQueOBotJaTentou()),
                    caso.getConversa().getMensagens().stream().map(MensagemDto::de).toList());
        }
    }

    public record MensagemDto(String remetente, String autor, String texto, String hora) {

        static MensagemDto de(Mensagem mensagem) {
            return new MensagemDto(
                    mensagem.getRemetente().name(),
                    mensagem.getRemetente().getNome(),
                    mensagem.getTexto(),
                    mensagem.getEnviadaEm().format(DateTimeFormatter.ofPattern("HH:mm")));
        }
    }

    public record AtendenteDto(Long id, String nome) {

        static AtendenteDto de(Atendente atendente) {
            return new AtendenteDto(atendente.getId(), atendente.getNome());
        }
    }

    /** O que o chat do cliente mostra enquanto espera (p. 5). */
    public record SituacaoDoCliente(String protocolo, String status, int posicaoNaFila, String atendente) {
    }
}
