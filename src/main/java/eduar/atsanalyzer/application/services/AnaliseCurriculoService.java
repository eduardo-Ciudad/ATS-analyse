package eduar.atsanalyzer.application.services;

import eduar.atsanalyzer.domain.model.ResultadoAnalise;
import eduar.atsanalyzer.domain.port.in.AnalisarCurriculoUseCase;
import eduar.atsanalyzer.domain.port.out.AiAnalyzerPort;
import eduar.atsanalyzer.domain.port.out.PdfExtractorPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Slf4j
@Service
@RequiredArgsConstructor
public class AnaliseCurriculoService implements AnalisarCurriculoUseCase {

    private final PdfExtractorPort pdfExtractor;
    private final AiAnalyzerPort aiAnalyzer;

    @Override
    public ResultadoAnalise executar(byte[] conteudoPdf, String nomeArquivo, String descricaoVaga) {
        log.info("Iniciando análise - arquivo: {}, tamanho: {} bytes", nomeArquivo, conteudoPdf.length);

        String textoCurriculo = pdfExtractor.extrairTexto(conteudoPdf, nomeArquivo);

        ResultadoAnalise resultado = aiAnalyzer.analisar(textoCurriculo, descricaoVaga);

        log.info("Análise concluída - score: {}, status: {}",
                resultado.scoreGeral(), resultado.statusGeral());

        return resultado;
    }
}
