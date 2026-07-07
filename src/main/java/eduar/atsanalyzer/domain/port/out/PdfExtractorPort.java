package eduar.atsanalyzer.domain.port.out;

public interface PdfExtractorPort {

    String extrairTexto(byte[] conteudoPdf, String nomeArquivo);
}
