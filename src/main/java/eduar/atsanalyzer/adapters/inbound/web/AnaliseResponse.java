package eduar.atsanalyzer.adapters.inbound.web;

import eduar.atsanalyzer.domain.CategoriaAnalise;
import eduar.atsanalyzer.domain.StatusAderencia;
import eduar.atsanalyzer.domain.model.ResultadoAnalise;

import java.util.List;

public record AnaliseResponse(
        int scoreGeral,
        StatusAderencia statusGeral,
        List<CategoriaResponse> categorias,
        List<String> sugestoes
) {
    public static AnaliseResponse from(ResultadoAnalise resultado) {
        List<CategoriaResponse> categorias = resultado.categorias().stream()
                .map(c -> new CategoriaResponse(
                        c.categoria(),
                        c.descricao(),
                        c.score(),
                        c.status(),
                        c.feedback()
                ))
                .toList();

        return new AnaliseResponse(
                resultado.scoreGeral(),
                resultado.statusGeral(),
                categorias,
                resultado.sugestoes()
        );
    }

    public record CategoriaResponse(
            CategoriaAnalise categoria,
            String descricao,
            int score,
            StatusAderencia status,
            String feedback
    ) {
    }
}

