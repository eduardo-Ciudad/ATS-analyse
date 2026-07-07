package eduar.atsanalyzer.domain.model;

import eduar.atsanalyzer.domain.CategoriaAnalise;
import eduar.atsanalyzer.domain.StatusAderencia;

import java.util.List;

public record ResultadoAnalise(
        int scoreGeral,
        StatusAderencia statusGeral,
        List<CategoriaResult> categorias,
        List<String> sugestoes
) {

    public record CategoriaResult(
            CategoriaAnalise categoria,
            String descricao,
            int score,
            StatusAderencia status,
            String feedback
    ) {
    }
}
