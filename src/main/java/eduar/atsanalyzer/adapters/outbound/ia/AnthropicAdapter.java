package eduar.atsanalyzer.adapters.outbound.ia;

import lombok.extern.slf4j.Slf4j;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eduar.atsanalyzer.domain.CategoriaAnalise;
import eduar.atsanalyzer.domain.StatusAderencia;
import eduar.atsanalyzer.domain.model.ResultadoAnalise;
import eduar.atsanalyzer.domain.port.out.AiAnalyzerPort;
import eduar.atsanalyzer.infrastructure.config.exceptions.AnaliseException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;




@Slf4j
@Component
@RequiredArgsConstructor
public class AnthropicAdapter implements AiAnalyzerPort {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final PromptBuilder promptBuilder;

    @Value("${anthropic.api.key}")
    private String apiKey;

    @Value("${anthropic.api.model}")
    private String model;

    private static final String API_URL = "https://api.anthropic.com/v1/messages";

    private static final Map<String, CategoriaAnalise> CATEGORIA_MAP = Map.of(
            "keywords", CategoriaAnalise.KEYWORDS,
            "cronologia", CategoriaAnalise.CRONOLOGIA,
            "impacto", CategoriaAnalise.IMPACTO,
            "formatacao", CategoriaAnalise.FORMATACAO
    );

    @Override
    public ResultadoAnalise analisar(String textoCurriculo, String descricaoVaga) {
        String prompt = promptBuilder.build(textoCurriculo, descricaoVaga);
        String respostaJson = chamarApi(prompt);
        return parsearResposta(respostaJson);
    }

    private String chamarApi(String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", "2023-06-01");

        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", 2048,
                "messages", List.of(
                        Map.of("role", "user", "content", prompt)
                )
        );

        try {
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(API_URL, request, String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            return root.get("content").get(0).get("text").asText();

        } catch (Exception e) {
            log.error("Falha na comunicação com a API da Anthropic: {}", e.getMessage(), e);
            throw new AnaliseException("Erro na comunicação com a API da Anthropic", e);
        }
    }

    private ResultadoAnalise parsearResposta(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);

            int scoreGeral = root.get("scoreGeral").asInt();
            StatusAderencia statusGeral = StatusAderencia.fromScore(scoreGeral);

            List<ResultadoAnalise.CategoriaResult> categorias = new ArrayList<>();
            for (JsonNode node : root.get("categorias")) {
                String chave = node.get("chave").asText();
                CategoriaAnalise categoria = CATEGORIA_MAP.get(chave);

                if (categoria == null) continue;

                int score = node.get("score").asInt();
                categorias.add(new ResultadoAnalise.CategoriaResult(
                        categoria,
                        categoria.getDescricao(),
                        score,
                        StatusAderencia.fromScore(score),
                        node.get("feedback").asText()
                ));
            }

            List<String> sugestoes = new ArrayList<>();
            for (JsonNode node : root.get("sugestoes")) {
                sugestoes.add(node.asText());
            }

            return new ResultadoAnalise(scoreGeral, statusGeral, categorias, sugestoes);

        } catch (JsonProcessingException e) {
            throw new AnaliseException("Erro ao processar resposta da IA", e);
        }
    }
}

