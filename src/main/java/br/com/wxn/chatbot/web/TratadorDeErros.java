package br.com.wxn.chatbot.web;

import br.com.wxn.chatbot.excecao.CasoJaAssumidoException;
import br.com.wxn.chatbot.excecao.NaoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Transforma as exceções do negócio em respostas HTTP com uma mensagem que a
 * tela mostra para a pessoa, em vez de um erro 500 genérico.
 */
@RestControllerAdvice
public class TratadorDeErros {

    /** O corpo das respostas de erro: {"mensagem": "..."} */
    public record Erro(String mensagem) {
    }

    @ExceptionHandler(CasoJaAssumidoException.class)
    public ResponseEntity<Erro> casoJaAssumido(CasoJaAssumidoException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new Erro(e.getMessage()));
    }

    @ExceptionHandler(NaoEncontradoException.class)
    public ResponseEntity<Erro> naoEncontrado(NaoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new Erro(e.getMessage()));
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Erro> pedidoInvalido(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new Erro(e.getMessage()));
    }
}
