package eduar.atsanalyzer;

import eduar.atsanalyzer.adapters.outbound.pdf.PdfBoxAdapter;
import eduar.atsanalyzer.infrastructure.config.exceptions.PdfProcessingException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class PdfBoxAdapterTest {

    private final PdfBoxAdapter adapter = new PdfBoxAdapter();

    @Test
    @DisplayName("arquivo vazio -> PdfProcessingException")
    void deveLancarExcecao_quandoArquivoVazio() {
        assertThrows(PdfProcessingException.class,
                () -> adapter.extrairTexto(new byte[0], "vazio.pdf"));
    }

    @Test
    @DisplayName("filename null → PdfProcessingException")
    void deveLancarExcecao_quandoFilenameNull() {
        assertThrows(PdfProcessingException.class,
                () -> adapter.extrairTexto("conteudo".getBytes(), null));
    }

    @Test
    @DisplayName("arquivo não-PDF → PdfProcessingException")
    void deveLancarExcecao_quandoNaoEhPdf() {
        assertThrows(PdfProcessingException.class,
                () -> adapter.extrairTexto("conteudo".getBytes(), "curriculo.docx"));
    }

    @Test
    @DisplayName("PDF válido com texto → retorna texto extraído")
    void deveExtrairTexto_quandoPdfValido() throws IOException {
        byte[] pdfBytes = criarPdfComTexto("Eduardo Ciudad - Desenvolvedor Java");

        String resultado = adapter.extrairTexto(pdfBytes, "curriculo.pdf");

        assertTrue(resultado.contains("Eduardo Ciudad"));
    }

    @Test
    @DisplayName("PDF sem texto extraível → PdfProcessingException")
    void deveLancarExcecao_quandoPdfSemTexto() throws IOException {
        byte[] pdfBytes = criarPdfVazio();

        assertThrows(PdfProcessingException.class,
                () -> adapter.extrairTexto(pdfBytes, "vazio.pdf"));
    }

    private byte[] criarPdfComTexto(String texto) throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(doc, page)) {
                content.beginText();
                content.setFont(PDType1Font.HELVETICA, 12);
                content.newLineAtOffset(50, 700);
                content.showText(texto);
                content.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] criarPdfVazio() throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(out);
            return out.toByteArray();
        }
    }
}