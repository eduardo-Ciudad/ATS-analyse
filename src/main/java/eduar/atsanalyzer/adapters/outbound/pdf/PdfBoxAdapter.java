package eduar.atsanalyzer.adapters.outbound.pdf;

import eduar.atsanalyzer.domain.port.out.PdfExtractorPort;
import eduar.atsanalyzer.infrastructure.config.exceptions.PdfProcessingException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Component
public class PdfBoxAdapter implements PdfExtractorPort {

    @Override
    public String extrairTexto(byte[] conteudoPdf, String nomeArquivo) {
        if (conteudoPdf.length == 0) {
            throw new PdfProcessingException("o arquivo enviado esta vazio");
        }
        if (nomeArquivo == null || !nomeArquivo.toLowerCase().endsWith(".pdf")) {
            throw new PdfProcessingException("Apenas arquivos PDF são aceitos");
        }

        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(conteudoPdf))) {
            PDFTextStripper stripper = new PDFTextStripper();
            String texto = stripper.getText(document);

            if (texto.isBlank()) {
                throw new PdfProcessingException("O PDF não contém texto extraível");
            }

            return texto;

        } catch (IOException e) {
            throw new PdfProcessingException("Erro ao processar o arquivo PDF", e);
        }
    }

}
