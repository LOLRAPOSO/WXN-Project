package br.com.wxn.chatbot.modelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClienteTest {

    @Test
    void clienteAnonimoApareceComoNaoIdentificado() {
        Cliente cliente = Cliente.anonimo();

        assertFalse(cliente.estaIdentificado());
        assertEquals("Cliente não identificado", cliente.descricao());
    }

    @Test
    void cpfGuardaSoOsDigitosEMantemOZeroDaFrente() {
        Cliente cliente = Cliente.anonimo();
        cliente.identificar("Maria", "012.345.678-90");

        assertEquals("01234567890", cliente.getCpf());
        assertTrue(cliente.estaIdentificado());
        assertEquals("Maria", cliente.descricao());
    }

    @Test
    void cpfComMenosDeOnzeDigitosERecusado() {
        Cliente cliente = Cliente.anonimo();

        assertThrows(IllegalArgumentException.class, () -> cliente.identificar("Maria", "123.456"));
        assertFalse(cliente.estaIdentificado());
    }

    @Test
    void telefoneComDdiEDddCabeNoCampo() {
        Cliente cliente = Cliente.anonimo();
        cliente.informarTelefone("+55 (81) 99999-1234");

        assertEquals("+55 (81) 99999-1234", cliente.getTelefone());
    }
}
