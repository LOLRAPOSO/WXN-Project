package br.com.wxn.chatbot.web;

import br.com.wxn.chatbot.servico.ServicoConversa;
import br.com.wxn.chatbot.servico.ServicoEscalonamento;
import br.com.wxn.chatbot.web.CasoDtos.AtendenteDto;
import br.com.wxn.chatbot.web.CasoDtos.CasoDetalhe;
import br.com.wxn.chatbot.web.CasoDtos.CasoNaLista;
import br.com.wxn.chatbot.web.CasoDtos.Painel;
import br.com.wxn.chatbot.web.CasoDtos.SituacaoDoCliente;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * API da tela "Casos escalados" (static/casos-escalados.html, p. 12 do wireframe)
 * e da situação na fila que o chat do cliente acompanha (p. 5).
 *
 * As leituras rodam numa transação só de leitura, para que o histórico da
 * conversa seja carregado enquanto o JSON é montado.
 */
@RestController
@RequestMapping("/api")
public class CasoController {

    private final ServicoEscalonamento servicoEscalonamento;
    private final ServicoConversa servicoConversa;

    public CasoController(ServicoEscalonamento servicoEscalonamento, ServicoConversa servicoConversa) {
        this.servicoEscalonamento = servicoEscalonamento;
        this.servicoConversa = servicoConversa;
    }

    /** A fila (por ordem de chegada) e os casos já assumidos. */
    @GetMapping("/casos")
    @Transactional(readOnly = true)
    public Painel painel() {
        LocalDateTime agora = servicoEscalonamento.agora();
        List<CasoNaLista> fila = servicoEscalonamento.fila().stream()
                .map(caso -> CasoNaLista.de(caso, agora)).toList();
        List<CasoNaLista> emAtendimento = servicoEscalonamento.emAtendimento().stream()
                .map(caso -> CasoNaLista.de(caso, agora)).toList();
        return new Painel(fila, emAtendimento);
    }

    /** O resumo do caso, o que o bot já tentou e a conversa completa. */
    @GetMapping("/casos/{id}")
    @Transactional(readOnly = true)
    public CasoDetalhe detalhe(@PathVariable Long id) {
        return CasoDetalhe.de(servicoEscalonamento.buscar(id), servicoEscalonamento.agora());
    }

    /** "Assumir caso". Responde 409 se outro atendente já assumiu. */
    @PostMapping("/casos/{id}/assumir")
    @Transactional
    public CasoDetalhe assumir(@PathVariable Long id, @RequestBody PedidoAssumir pedido) {
        Long idAtendente = pedido == null ? null : pedido.atendenteId();
        if (idAtendente == null) {
            throw new IllegalArgumentException("Escolha qual atendente vai assumir o caso.");
        }
        return CasoDetalhe.de(servicoEscalonamento.assumir(id, idAtendente), servicoEscalonamento.agora());
    }

    @GetMapping("/atendentes")
    public List<AtendenteDto> atendentes() {
        return servicoEscalonamento.atendentes().stream().map(AtendenteDto::de).toList();
    }

    /** Para o chat do cliente: posição na fila ou quem assumiu. */
    @GetMapping("/chat/situacao")
    @Transactional(readOnly = true)
    public SituacaoDoCliente situacao(@RequestParam String protocolo) {
        var conversa = servicoConversa.buscar(protocolo);
        return new SituacaoDoCliente(
                conversa.getProtocolo(),
                conversa.getStatus().name(),
                servicoEscalonamento.posicaoNaFila(conversa),
                servicoEscalonamento.atendenteResponsavel(conversa).orElse(null));
    }

    /** Corpo do POST: {"atendenteId": 1} */
    public record PedidoAssumir(Long atendenteId) {
    }
}
