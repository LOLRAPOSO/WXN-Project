package br.com.wxn.chatbot.repositorio;

import br.com.wxn.chatbot.enums.StatusCaso;
import br.com.wxn.chatbot.modelo.CasoEscalado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Acesso aos casos escalados, que formam a fila de atendimento. */
public interface CasoEscaladoRepository extends JpaRepository<CasoEscalado, Long> {

    /** A fila: os casos com esse status, do mais antigo para o mais novo (ordem de chegada). */
    List<CasoEscalado> findByStatusOrderByCriadoEmAscIdAsc(StatusCaso status);

    /** Os casos já assumidos, do assumido mais recente para o mais antigo. */
    List<CasoEscalado> findByStatusOrderByAssumidoEmDesc(StatusCaso status);

    Optional<CasoEscalado> findByConversa_Protocolo(String protocolo);
}
