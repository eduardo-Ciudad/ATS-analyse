package eduar.atsanalyzer;

import eduar.atsanalyzer.application.services.AnaliseCurriculoService;
import eduar.atsanalyzer.domain.CategoriaAnalise;
import eduar.atsanalyzer.domain.StatusAderencia;
import eduar.atsanalyzer.domain.model.ResultadoAnalise;
import eduar.atsanalyzer.domain.port.out.AiAnalyzerPort;
import eduar.atsanalyzer.domain.port.out.PdfExtractorPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalisarCurriculoServiceTest {

    @Mock
    private PdfExtractorPort pdfExtractor;

    @Mock
    private AiAnalyzerPort aiAnalyzer;

    @InjectMocks
    private AnaliseCurriculoService service;

    private static final ResultadoAnalise RESULTADO_MOCK = new ResultadoAnalise(
            82,
            StatusAderencia.ALTA,
            List.of(
                    new ResultadoAnalise.CategoriaResult(CategoriaAnalise.KEYWORDS, "Palavras-Chave", 90, StatusAderencia.ALTA, "Boa cobertura"),
                    new ResultadoAnalise.CategoriaResult(CategoriaAnalise.CRONOLOGIA, "Cronologia da Carreira", 75, StatusAderencia.ALTA, "Adequada"),
                    new ResultadoAnalise.CategoriaResult(CategoriaAnalise.IMPACTO, "Métricas de Impacto", 60, StatusAderencia.MEDIA, "Faltam métricas"),
                    new ResultadoAnalise.CategoriaResult(CategoriaAnalise.FORMATACAO, "Formatação", 85, StatusAderencia.ALTA, "Limpa")
            ),
            List.of("Adicionar métricas de impacto", "Incluir certificações")
    );

    @Test
    @DisplayName("fluxo completo: extrai texto → analisa com IA → retorna resultado")
    void deveRetornarResultado_quandoFluxoCompleto() {
        when(pdfExtractor.extrairTexto(any(byte[].class), anyString())).thenReturn("texto do currículo");
        when(aiAnalyzer.analisar("texto do currículo", "vaga de dev java")).thenReturn(RESULTADO_MOCK);

        ResultadoAnalise resultado = service.executar("conteudo".getBytes(), "curriculo.pdf", "vaga de dev java");

        verify(pdfExtractor).extrairTexto("conteudo".getBytes(), "curriculo.pdf");
        verify(aiAnalyzer).analisar("texto do currículo", "vaga de dev java");

        assertEquals(82, resultado.scoreGeral());
        assertEquals(StatusAderencia.ALTA, resultado.statusGeral());
    }

    @Test
    @DisplayName("retorna 4 categorias com scores corretos")
    void deveRetornarCategoriasCorretamente() {
        when(pdfExtractor.extrairTexto(any(byte[].class), anyString())).thenReturn("texto");
        when(aiAnalyzer.analisar(anyString(), anyString())).thenReturn(RESULTADO_MOCK);

        ResultadoAnalise resultado = service.executar("conteudo".getBytes(), "curriculo.pdf", "vaga");

        assertEquals(4, resultado.categorias().size());
        assertEquals(CategoriaAnalise.KEYWORDS, resultado.categorias().get(0).categoria());
        assertEquals(StatusAderencia.MEDIA, resultado.categorias().get(2).status());
    }

    @Test
    @DisplayName("retorna sugestões corretamente")
    void deveRetornarSugestoes() {
        when(pdfExtractor.extrairTexto(any(byte[].class), anyString())).thenReturn("texto");
        when(aiAnalyzer.analisar(anyString(), anyString())).thenReturn(RESULTADO_MOCK);

        ResultadoAnalise resultado = service.executar("conteudo".getBytes(), "curriculo.pdf", "vaga");

        assertEquals(2, resultado.sugestoes().size());
        assertEquals("Adicionar métricas de impacto", resultado.sugestoes().get(0));
    }
}