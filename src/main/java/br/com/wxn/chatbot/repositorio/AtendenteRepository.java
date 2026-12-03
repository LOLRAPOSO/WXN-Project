package br.com.wxn.chatbot.repositorio;

import br.com.wxn.chatbot.modelo.Atendente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Acesso aos atendentes cadastrados. */
public interface AtendenteRepository extends JpaRepository<Atendente, Long> {

    List<Atendente> findAllByOrderByNomeAsc();
}
