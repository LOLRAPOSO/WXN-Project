package br.com.wxn.chatbot.servico;

import br.com.wxn.chatbot.conhecimento.OpcaoMenu;
import br.com.wxn.chatbot.enums.Setor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotorTriagemTest {

    private final MotorTriagem motor = new MotorTriagem();

    @Test
    void menuInicialTemAsTresOpcoesComOsNomesDoWireframe() {
        List<String> titulos = motor.getMenuInicial().stream().map(OpcaoMenu::getTitulo).toList();

        assertEquals(List.of("Suporte técnico", "Financeiro", "Falar com atendente"), titulos);
    }

    @Test
    void suporteEFinanceiroEncaminhamParaOProprioSetor() {
        assertEquals(Setor.SUPORTE_TECNICO, motor.escolher(1).orElseThrow().getSetor());
        assertEquals(Setor.FINANCEIRO, motor.escolher(2).orElseThrow().getSetor());
        assertTrue(motor.escolher(1).orElseThrow().encaminhaParaFila());
    }

    @Test
    void falarComAtendentePerguntaOAssunto() {
        OpcaoMenu opcao = motor.escolher(3).orElseThrow();

        assertTrue(opcao.temSubopcoes());
        assertEquals(opcao, motor.opcaoFalarComAtendente());
        assertEquals(Setor.FINANCEIRO, motor.escolherAssunto(2).orElseThrow().getSetor());
    }

    @Test
    void numeroForaDoMenuNaoEscolheNenhumaOpcao() {
        assertTrue(motor.escolher(0).isEmpty());
        assertTrue(motor.escolher(4).isEmpty());
        assertTrue(motor.escolher(-1).isEmpty());
        assertTrue(motor.escolherAssunto(9).isEmpty());
    }

    @Test
    void naoAceitaMenuVazio() {
        assertThrows(IllegalArgumentException.class, () -> new MotorTriagem(List.of()));
    }
}
