package br.com.wxn.chatbot.repositorio;

import br.com.wxn.chatbot.modelo.Conversa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Acesso às conversas gravadas no banco. */
public interface ConversaRepository extends JpaRepository<Conversa, Long> {

    Optional<Conversa> findByProtocolo(String protocolo);

    /** Quantos protocolos já foram emitidos com esse prefixo (o dia, em yyyyMMdd). */
    long countByProtocoloStartingWith(String prefixo);
}
