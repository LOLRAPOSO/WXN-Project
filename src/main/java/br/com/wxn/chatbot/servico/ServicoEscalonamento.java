package br.com.wxn.chatbot.servico;

import br.com.wxn.chatbot.enums.Remetente;
import br.com.wxn.chatbot.enums.Setor;
import br.com.wxn.chatbot.enums.StatusCaso;
import br.com.wxn.chatbot.excecao.NaoEncontradoException;
import br.com.wxn.chatbot.modelo.Atendente;
import br.com.wxn.chatbot.modelo.CasoEscalado;
import br.com.wxn.chatbot.modelo.Conversa;
import br.com.wxn.chatbot.repositorio.AtendenteRepository;
import br.com.wxn.chatbot.repositorio.CasoEscaladoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * A fila de atendimento (Épico 3): escalar a conversa da triagem, listar a
 * fila por ordem de chegada e deixar um atendente assumir um caso.
 */
@Service
@Transactional
public class ServicoEscalonamento implements FilaDeAtendimento {

    private final CasoEscaladoRepository casos;
    private final AtendenteRepository atendentes;
    private final Clock relogio;

    public ServicoEscalonamento(CasoEscaladoRepository casos, AtendenteRepository atendentes, Clock relogio) {
        this.casos = casos;
        this.atendentes = atendentes;
        this.relogio = relogio;
    }

    // ---------- O lado do cliente (chamado pelo Chatbot) ----------

    @Override
    public int encaminhar(Conversa conversa, Setor setor) {
        CasoEscalado caso = casos.save(new CasoEscalado(conversa, setor, agora()));
        return posicaoDe(caso);
    }

    @Override
    @Transactional(readOnly = true)
    public int posicaoNaFila(Conversa conversa) {
        return casos.findByConversa_Protocolo(conversa.getProtocolo())
                .filter(CasoEscalado::estaNaFila)
                .map(this::posicaoDe)
                .orElse(0);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> atendenteResponsavel(Conversa conversa) {
        return casos.findByConversa_Protocolo(conversa.getProtocolo())
                .map(CasoEscalado::getAtendente)
                .map(Atendente::getNome);
    }

    /** A posição sai da própria fila: quantos casos chegaram antes, mais um. */
    private int posicaoDe(CasoEscalado caso) {
        List<CasoEscalado> fila = fila();
        for (int i = 0; i < fila.size(); i++) {
            if (fila.get(i).getId().equals(caso.getId())) {
                return i + 1;
            }
        }
        return 0;
    }

    // ---------- O lado do atendente (tela "Casos escalados") ----------

    /** Os casos aguardando, do que chegou primeiro para o último. */
    @Transactional(readOnly = true)
    public List<CasoEscalado> fila() {
        return casos.findByStatusOrderByCriadoEmAscIdAsc(StatusCaso.AGUARDANDO);
    }

    /** Os casos já assumidos, do mais recente para o mais antigo. */
    @Transactional(readOnly = true)
    public List<CasoEscalado> emAtendimento() {
        return casos.findByStatusOrderByAssumidoEmDesc(StatusCaso.EM_ATENDIMENTO);
    }

    @Transactional(readOnly = true)
    public CasoEscalado buscar(Long idCaso) {
        return casos.findById(idCaso)
                .orElseThrow(() -> new NaoEncontradoException("Não existe caso com o número " + idCaso + "."));
    }

    /**
     * O atendente assume o caso. Se outra pessoa já assumiu, o próprio caso
     * recusa com {@link br.com.wxn.chatbot.excecao.CasoJaAssumidoException}.
     */
    public CasoEscalado assumir(Long idCaso, Long idAtendente) {
        CasoEscalado caso = buscar(idCaso);
        Atendente atendente = atendentes.findById(idAtendente)
                .orElseThrow(() -> new NaoEncontradoException("Não existe atendente com o número " + idAtendente + "."));

        boolean jaEraDele = caso.getAtendente() != null
                && caso.getAtendente().getId().equals(atendente.getId());
        caso.assumir(atendente, agora());
        if (!jaEraDele) {
            caso.getConversa().registrarMensagem(Remetente.SISTEMA,
                    atendente.getNome() + " assumiu o atendimento.", agora());
        }
        return casos.save(caso);
    }

    @Transactional(readOnly = true)
    public List<Atendente> atendentes() {
        return atendentes.findAllByOrderByNomeAsc();
    }

    public LocalDateTime agora() {
        return LocalDateTime.now(relogio);
    }
}
