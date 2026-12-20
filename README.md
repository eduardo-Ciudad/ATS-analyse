<div align="center">

# ATSReady

**API que analisa currículos contra vagas com métricas de sistemas ATS e IA**

![Java](https://img.shields.io/badge/Java_17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_3.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Claude](https://img.shields.io/badge/Claude_API-D97757?style=for-the-badge&logo=claude&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)

![Testes](https://img.shields.io/badge/testes-24-16A34A?style=flat-square)

</div>

<br>

<table align="center">
  <tr>
    <td align="center"><strong>4</strong><br><sub>dimensões avaliadas</sub></td>
    <td align="center"><strong>0 a 100</strong><br><sub>score geral e por categoria</sub></td>
    <td align="center"><strong>Stateless</strong><br><sub>sem banco de dados</sub></td>
    <td align="center"><strong>Hexagonal</strong><br><sub>domínio isolado</sub></td>
  </tr>
</table>

## Sobre

O usuário envia o PDF do currículo e a descrição da vaga. A API extrai o texto, pede a análise ao Claude (Anthropic) e devolve um score geral, os scores por categoria e sugestões de melhoria.

**O problema.** Boa parte dos currículos é descartada por sistemas ATS antes de chegar a um recrutador, e o candidato quase nunca sabe por quê. O ATSReady deixa esse processo visível, quebrando a avaliação em quatro dimensões objetivas com feedback que dá para aplicar.

## Métricas avaliadas

| Categoria | O que avalia |
|---|---|
| **Palavras chave** | Match de termos técnicos e habilidades da vaga no currículo |
| **Cronologia** | Ordem cronológica inversa, gaps de carreira e tempo de experiência |
| **Impacto** | Resultados quantificáveis: métricas financeiras, de tempo e de escala |
| **Formatação** | Coluna única, sem tabelas, gráficos ou imagens, seções legíveis por ATS |

| Score | Status | Significado |
|---|---|---|
| 75 a 100 | `ALTA` | Currículo no topo da fila |
| 50 a 74 | `MEDIA` | Fila de revisão, sem prioridade |
| 0 a 49 | `BAIXA` | Risco de descarte automático |

## Decisões técnicas

**Arquitetura hexagonal.** O caso de uso `AnalisarCurriculoUseCase` é uma porta de entrada, e o domínio depende só das portas de saída `PdfExtractorPort` e `AiAnalyzerPort`. O PDFBox e a API da Anthropic são adapters, então trocar o modelo de IA ou a biblioteca de PDF não toca no domínio.

**Stateless.** `(PDF, vaga) → análise` é uma transformação pura, sem nada para persistir. Cada requisição é autocontida.

**Regra no conceito certo.** A classificação do score fica em `StatusAderencia.fromScore`, no próprio enum que ela classifica.

**Prompt como componente.** O `PromptBuilder` isola a engenharia de prompt, que muda com frequência, da orquestração.

**Proteção de custo.** Rate limit de 10 requisições por minuto por IP com Bucket4j e upload limitado a 5 MB.

**Testes sem arquivos externos.** Os PDFs usados nos testes são gerados em memória pelo próprio PDFBox.

## Arquitetura

```mermaid
flowchart LR
    C[Cliente] -->|multipart| W[AnaliseController]
    W --> UC[AnalisarCurriculoUseCase]
    UC --> PDF[PdfExtractorPort]
    UC --> IA[AiAnalyzerPort]
    PDF --> PB[PdfBoxAdapter]
    IA --> AN[AnthropicAdapter]
    AN --> CL[Claude API]
```

```
src/main/java/eduar/atsanalyzer
├── domain
│   ├── model             ResultadoAnalise
│   ├── port/in           AnalisarCurriculoUseCase
│   ├── port/out          PdfExtractorPort, AiAnalyzerPort
│   ├── CategoriaAnalise
│   └── StatusAderencia
├── application/services  AnaliseCurriculoService
├── adapters
│   ├── inbound/web       AnaliseController, AnaliseResponse
│   └── outbound
│       ├── ia            AnthropicAdapter, PromptBuilder
│       └── pdf           PdfBoxAdapter
└── infrastructure/config CORS, rate limit, RestTemplate, Swagger e exceções
```

## Stack

| Camada | Tecnologias |
|---|---|
| Base | Java 17, Spring Boot 3.5, Maven |
| PDF | Apache PDFBox 2.0 |
| IA | Anthropic Claude API |
| Segurança | Bucket4j |
| Documentação | Springdoc OpenAPI |
| Qualidade | JUnit 5, Mockito, MockMvc, GitHub Actions |
| Infra | Docker multi stage |

## Endpoint

```
POST /api/analise
Content-Type: multipart/form-data
```

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `curriculo` | PDF | Arquivo do currículo |
| `descricaoVaga` | texto | Descrição completa da vaga |

<details>
<summary><strong>Exemplo de resposta</strong></summary>

<br>

```json
{
  "scoreGeral": 72,
  "statusGeral": "MEDIA",
  "categorias": [
    {
      "categoria": "KEYWORDS",
      "descricao": "Palavras-Chave",
      "score": 80,
      "status": "ALTA",
      "feedback": "Bom match de termos como 'Spring Boot' e 'REST'. Faltam 'Docker' e 'CI/CD'."
    },
    {
      "categoria": "CRONOLOGIA",
      "descricao": "Cronologia da Carreira",
      "score": 65,
      "status": "MEDIA",
      "feedback": "Ordem cronológica inversa correta, mas há um gap não explicado."
    },
    {
      "categoria": "IMPACTO",
      "descricao": "Métricas de Impacto",
      "score": 55,
      "status": "MEDIA",
      "feedback": "Poucos resultados quantificados. Adicione métricas concretas."
    },
    {
      "categoria": "FORMATACAO",
      "descricao": "Formatação",
      "score": 88,
      "status": "ALTA",
      "feedback": "Layout em coluna única, sem tabelas ou imagens."
    }
  ],
  "sugestoes": [
    "Inclua 'Docker' e 'CI/CD' na seção de habilidades.",
    "Quantifique pelo menos três realizações com métricas concretas."
  ]
}
```

</details>

| Código | Quando |
|---|---|
| `200` | Análise concluída |
| `400` | PDF inválido, vazio ou descrição da vaga ausente |
| `429` | Rate limit excedido (10 requisições por minuto por IP) |
| `500` | Falha na comunicação com a IA ou na leitura da resposta |

## Como rodar

Pré-requisitos: Java 17 e uma chave da API da Anthropic.

```bash
export ANTHROPIC_API_KEY=sua-chave
./mvnw spring-boot:run
```

**Com Docker**

```bash
docker build -t atsready .
docker run -p 8080:8080 -e ANTHROPIC_API_KEY=sua-chave atsready
```

A API fica em `http://localhost:8080` e o Swagger em `/swagger-ui.html`. O modelo padrão é o `claude-sonnet-4-6` e pode ser trocado com `ANTHROPIC_API_MODEL`.

## Testes

```bash
./mvnw test
```

| Classe | O que cobre |
|---|---|
| `StatusAderenciaTest` | Fronteiras 75, 74, 50 e 49 |
| `PromptBuilderTest` | Seções, categorias e inserção do texto no prompt |
| `PdfBoxAdapterTest` | Entrada vazia, não PDF e nula, extração com PDFs gerados em memória |
| `AnthropicAdapterTest` | Caminho feliz, falha de rede e corpo nulo |
| `AnaliseCurriculoServiceTest` | Orquestração, leitura do JSON e chave desconhecida ignorada |
| `RateLimitFilterTest` | Limite por IP, isolamento de buckets e bloqueio na 11ª requisição |

O CI no GitHub Actions roda os testes e gera o JAR a cada push na `main` e em cada pull request, sem banco, porque tudo usa mocks.

<br>

<div align="center">

Feito por **Eduardo** · [LinkedIn](https://www.linkedin.com/in/eduardociudadf) · [GitHub](https://github.com/eduardo-Ciudad) · [Portfólio](https://eduardo.ciudadlab.com.br)

</div>
