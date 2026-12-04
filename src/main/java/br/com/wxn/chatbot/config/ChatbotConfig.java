package br.com.wxn.chatbot.config;

import br.com.wxn.chatbot.ia.AssistenteIa;
import br.com.wxn.chatbot.modelo.Atendente;
import br.com.wxn.chatbot.repositorio.AtendenteRepository;
import br.com.wxn.chatbot.servico.Chatbot;
import br.com.wxn.chatbot.servico.FilaDeAtendimento;
import br.com.wxn.chatbot.servico.MotorTriagem;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Registra no Spring as classes da camada de negócio que são Java puro
 * (o Chatbot e o MotorTriagem), para continuarem testáveis sem o servidor.
 */
@Configuration
public class ChatbotConfig {

    /** Horário de Brasília, mesmo quando o servidor roda em UTC (como no Render). */
    @Bean
    public Clock relogio() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }

    @Bean
    public MotorTriagem motorTriagem() {
        return new MotorTriagem();
    }

    @Bean
    public Chatbot chatbot(MotorTriagem motorTriagem, FilaDeAtendimento fila, Clock relogio,
                           AssistenteIa assistente) {
        return new Chatbot(motorTriagem, fila, relogio, assistente);
    }

    /**
     * Enquanto não há login (modo administrador, p. 9), a tela "Casos escalados"
     * escolhe o atendente numa lista. Estes são os atendentes de exemplo.
     */
    @Bean
    public CommandLineRunner cadastrarAtendentesDeExemplo(AtendenteRepository atendentes) {
        return args -> {
            if (atendentes.count() == 0) {
                atendentes.save(new Atendente("Ana Souza"));
                atendentes.save(new Atendente("Bruno Lima"));
                atendentes.save(new Atendente("Carla Mendes"));
            }
        };
    }
}