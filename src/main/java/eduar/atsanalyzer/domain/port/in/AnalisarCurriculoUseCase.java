package eduar.atsanalyzer.domain.port.in;

import eduar.atsanalyzer.domain.model.ResultadoAnalise;

public interface AnalisarCurriculoUseCase {
    ResultadoAnalise executar(byte[] conteudoPdf, String nomeArquivo, String descricaoVaga);
}
