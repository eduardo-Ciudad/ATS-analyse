package eduar.atsanalyzer;

import com.fasterxml.jackson.databind.ObjectMapper;
import eduar.atsanalyzer.adapters.outbound.ia.AnthropicAdapter;
import eduar.atsanalyzer.adapters.outbound.ia.PromptBuilder;
import eduar.atsanalyzer.domain.StatusAderencia;
import eduar.atsanalyzer.domain.model.ResultadoAnalise;
import eduar.atsanalyzer.infrastructure.config.exceptions.AnaliseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnthropicAdapterTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private PromptBuilder promptBuilder;

    @Spy
    private ObjectMapper objectMapper;

    @InjectMocks
    private AnthropicAdapter anthropicAdapter;

    private static final String JSON_RESPOSTA_VALIDA = """
            {
                "scoreGeral": 85,
                "categorias": [
                    {"chave": "keywords", "score": 90, "feedback": "Boa cobertura"},
                    {"chave": "cronologia", "score": 75, "feedback": "Adequado"},
                    {"chave": "impacto", "score": 60, "feedback": "Faltam métricas"},
                    {"chave": "formatacao", "score": 80, "feedback": "Limpo"}
                ],
                "sugestoes": ["Adicionar métricas"]
            }
            """;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(anthropicAdapter, "apiKey", "test-key");
        ReflectionTestUtils.setField(anthropicAdapter, "model", "claude-haiku-4-5-20241022");
    }

    @Test
    @DisplayName("resposta válida → retorna ResultadoAnalise com score e categorias")
    void deveRetornarResultado_quandoRespostaValida() {
        String respostaApi = """
                {
                    "content": [
                        {"type": "text", "text": %s}
                    ]
                }
                """.formatted('"' + JSON_RESPOSTA_VALIDA.replace("\"", "\\\"").replace("\n", "\\n") + '"');

        when(promptBuilder.build(anyString(), anyString())).thenReturn("prompt montado");
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(respostaApi, HttpStatus.OK));

        ResultadoAnalise resultado = anthropicAdapter.analisar("texto curriculo", "vaga dev java");

        assertEquals(85, resultado.scoreGeral());
        assertEquals(StatusAderencia.ALTA, resultado.statusGeral());
        assertEquals(4, resultado.categorias().size());
    }

    @Test
    @DisplayName("RestTemplate lança exceção → AnaliseException")
    void deveLancarAnaliseException_quandoRestTemplateFalha() {
        when(promptBuilder.build(anyString(), anyString())).thenReturn("prompt");
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("Connection refused"));

        assertThrows(AnaliseException.class,
                () -> anthropicAdapter.analisar("texto", "vaga"));
    }

    @Test
    @DisplayName("resposta com body null → AnaliseException")
    void deveLancarAnaliseException_quandoBodyNull() {
        when(promptBuilder.build(anyString(), anyString())).thenReturn("prompt");
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

        assertThrows(AnaliseException.class,
                () -> anthropicAdapter.analisar("texto", "vaga"));
    }
}