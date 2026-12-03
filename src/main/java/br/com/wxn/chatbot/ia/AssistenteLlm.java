package br.com.wxn.chatbot.ia;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Fala com qualquer API no formato OpenAI (Groq, Cerebras, xAI, Ollama...).
 * Trocar de provedor é mudar LLM_URL, LLM_MODELO e LLM_API_KEY, sem mexer aqui.
 *
 * Usa o RestClient do Spring, que serializa o JSON sozinho. Assim o código não
 * depende de qual versão do Jackson o Spring Boot trouxe.
 */
@Component
public class AssistenteLlm implements AssistenteIa {

    private static final Logger log = LoggerFactory.getLogger(AssistenteLlm.class);
    private static final String MARCADOR_ESCALAR = "[ESCALAR]";

    private final boolean ativo;
    private final String url;
    private final String modelo;
    private final String apiKey;
    private final int maxTokens;
    private final String promptSistema;
    private final RestClient http;

    public AssistenteLlm(@Value("${llm.ativo:false}") boolean ativo,
                         @Value("${llm.url}") String url,
                         @Value("${llm.modelo:}") String modelo,
                         @Value("${llm.api-key:}") String apiKey,
                         @Value("${llm.timeout:20}") int timeoutSegundos,
                         @Value("${llm.max-tokens:300}") int maxTokens) throws IOException {
        this.ativo = ativo;
        this.url = url;
        this.modelo = modelo;
        this.apiKey = apiKey;
        this.maxTokens = maxTokens;
        this.promptSistema = new String(
                new ClassPathResource("prompts/sistema.txt").getInputStream().readAllBytes(),
                StandardCharsets.UTF_8);

        HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
        fabrica.setReadTimeout(Duration.ofSeconds(timeoutSegundos));
        this.http = RestClient.builder().requestFactory(fabrica).build();
    }

    @Override
    public Optional<String> responder(String pergunta) {
        if (!ativo || modelo.isBlank() || apiKey.isBlank()) {
            return Optional.empty();
        }
        try {
            Map<String, Object> corpo = Map.of(
                    "model", modelo,
                    "temperature", 0.2,
                    "max_tokens", maxTokens,
                    "messages", List.of(
                            Map.of("role", "system", "content", promptSistema),
                            Map.of("role", "user", "content", mascarar(pergunta))));

            RespostaApi resposta = http.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(corpo)
                    .retrieve()
                    .body(RespostaApi.class);

            String texto = resposta.choices().get(0).message().content();
            texto = texto == null ? "" : texto.replaceAll("(?s)<think>.*?</think>", "").trim();
            if (texto.isBlank() || texto.contains(MARCADOR_ESCALAR)) {
                return Optional.empty();
            }
            return Optional.of(texto);
        } catch (Exception e) {
            // Só a mensagem do erro: nunca logar a chave nem o cabeçalho Authorization.
            log.warn("Falha ao chamar a IA: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** Nada de CPF ou cartão sai do servidor. */
    static String mascarar(String texto) {
        return texto
                .replaceAll("\\b\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}\\b", "[CPF]")
                .replaceAll("\\b(?:\\d[ -]?){13,16}\\b", "[CARTAO]");
    }

    /** Só os campos da resposta que interessam: choices[0].message.content. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RespostaApi(List<Escolha> choices) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Escolha(Mensagem message) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Mensagem(String content) {
        }
    }
}