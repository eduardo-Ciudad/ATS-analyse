package eduar.atsanalyzer.domain.port.out;

import eduar.atsanalyzer.domain.model.ResultadoAnalise;

public interface AiAnalyzerPort {
    ResultadoAnalise analisar(String textoCurriculo,  String descricaoVaga);
}
