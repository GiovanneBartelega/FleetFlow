# Entrega de 25/11: app (Douglas + Gabriel Claro)

Base: o pacote `FleetFlow-integracao-25-11` do Giovane (integração de 18/11 com os relatórios da API de 25/11). Neste pacote estão:

- a parte do Douglas: tela de relatórios e compartilhamento pelo share sheet;
- a parte do Gabriel Claro: geração do PDF e do CSV dos relatórios financeiro e logístico.

A divisão de tarefas previa QuestPDF e CsvHelper, que são bibliotecas .NET. Como o app é Kotlin, o PDF usa o `PdfDocument` do próprio Android e o CSV é gerado como texto: nenhuma biblioteca nova e nenhuma mudança no Gradle.

Nenhum arquivo da API, do banco ou do Gradle mudou. O ZIP traz **só os arquivos novos e alterados** em relação ao pacote do Giovane, nas mesmas pastas: é só copiar por cima. Não há arquivo para apagar.

## 1. O que a tela faz

A tela Relatórios fica na aba do Financeiro e do Gestor de Frota. O Administrador, que já tem 5 abas (o limite da barra), abre pelo botão "Relatórios e exportação" no fim da home.

| Relatório | Endpoint | Quem vê | Arquivo |
|---|---|---|---|
| Financeiro (US14) | `GET /api/relatorios/financeiro` | Administrador e Financeiro | PDF com os totais, o resumo por categoria e todas as transações; CSV com uma linha por transação |
| Por viagem (logístico) | `GET /api/relatorios/logistico` | Todos os perfis da tela | Uma linha por viagem encerrada: data, rota, veículo, motorista, km, receitas, despesas, resultado, custo por km e consumo |
| Por veículo, rota ou motorista | `GET /api/relatorios/rentabilidade` | Todos os perfis da tela | Rentabilidade da frota, uma linha por grupo |

- **Filtros:** período (este mês, mês passado, 12 meses) e regime (caixa ou competência). No financeiro por competência aparece também o status (todos, pagos ou pendentes); no de caixa só entram as transações pagas.
- **Nome do arquivo** (especificação: previsível, como `fleetflow-financeiro-2026-09.pdf`): `fleetflow-financeiro-2026-11.pdf`, `fleetflow-financeiro-competencia-pendentes-2026-11.csv`, `fleetflow-logistico-2025-12-a-2026-11.pdf`, `fleetflow-rentabilidade-veiculo-2026-11.csv`.
- **PDF:** logo e título; período e filtros; hora em que foi gerado e hora dos dados; os 4 totais; as tabelas, com os nomes das colunas repetidos em cada página; linha TOTAL; "Página N" no rodapé. Saída aparece com sinal de menos e em vermelho; entrada, em verde.
- **CSV** (especificação, Módulo 6): o cabeçalho na primeira linha e uma linha por registro, sem título nem total; UTF-8 com BOM, separador `;`, vírgula decimal, sem símbolo de moeda e datas em dd/MM/yyyy. Abre direto no Excel em português.
- **Sem conexão:** a tela abre com o último relatório salvo no aparelho (o cache dos painéis de 18/11) e exporta mesmo assim. O PDF avisa no cabeçalho e no rodapé: "Sem conexão: este relatório usa os dados sincronizados em …".
- **Relatório grande** (especificação: acima de 5.000 linhas, em segundo plano e com progresso): a geração roda fora da tela, com barra de progresso ("Gerando o PDF: 1.234 de 34.915 linhas"). Dá para sair da tela: se a tela estiver aberta quando o arquivo ficar pronto, o share sheet abre na hora; senão, quando a pessoa volta aparece "O PDF ficou pronto" com o botão Compartilhar. Na massa de 12 meses (≈35 mil transações) o PDF financeiro tem cerca de 1.350 páginas.
- **Na tela**, as listas mostram as 100 primeiras transações ou viagens, com o aviso "Mostrando 100 de N. O PDF e o CSV trazem todas."

## 2. Parte do Douglas (25/11)

### Entrou

- Tela de relatórios com os filtros, a leitura de `GET /api/relatorios/rentabilidade` (`RelatoriosApi`, `RelatorioModels`) e os cards de totais e de cada grupo.
- Compartilhamento pelo share sheet com `FileProvider` (`CompartilharArquivo`) e a pasta `relatorios/` do cache em `res/xml/file_paths.xml`.
- Aba Relatórios do Financeiro e do Gestor de Frota (`FleetFlowApp`).
- PDF com `PdfDocument` e CSV em texto, sem mexer no Gradle. Essa era a parte do Gabriel Claro, que partiu do que o Douglas fez em vez de começar outra versão.

### Mudou na junção

| No pacote | Problema | Como ficou |
|---|---|---|
| CSV com 5 linhas de título e filtros antes do cabeçalho e uma linha TOTAL no fim | Especificação: uma linha por registro, sem formatação, para importar em planilha ou sistema contábil. O título vira linha de dados na importação e o TOTAL soma em dobro | A primeira linha é o cabeçalho; sem título, filtros nem total |
| Só rentabilidade por veículo, rota e motorista | A US14 pede o arquivo com todas as transações do período (Data, Descrição, Categoria, Valor e Status), e a especificação pede o relatório logístico por viagem | Relatórios Financeiro e Por viagem, com os endpoints de 25/11 |
| Sem conexão, a tela mostrava só o erro e não exportava | Especificação: offline, exporta com os dados sincronizados e a data do último sync no rodapé | Cache dos painéis e aviso no PDF |
| Cada exportação apagava todos os arquivos da pasta | O app que recebe o compartilhamento pode ler o arquivo só na hora do envio (o Gmail anexa quando a pessoa toca em Enviar): o anexo sumia se outro relatório fosse exportado antes | O arquivo fica um dia no aparelho e é gravado num temporário antes de trocar de nome |
| Nome `relatorio-fleetflow-veiculo-2026-11-01-a-2026-11-30.pdf` | Especificação: nome previsível, como `fleetflow-financeiro-2026-09.pdf` | Nomes da seção 1 |
| PDF sem logo, com as cores escritas no código e números que podiam invadir a coluna do lado | Especificação: logo e filtros no cabeçalho | Logo, cores do tema e número grande que encolhe em vez de invadir a coluna |
| Círculo girando ao carregar; cores fixas do tema claro; filtros perdidos ao girar o celular | Especificação, "Feedback visual": skeleton nos cards; no modo escuro a tela ficava clara | Skeleton, aviso com "Tentar de novo", estado vazio com "Ver os últimos 12 meses", cores do tema e filtros com `rememberSaveable` |
| Administrador sem caminho para os relatórios | A API libera os relatórios para ele, mas ele não tem a aba | Botão na home |
| Mensagens de erro fixas | A API manda o motivo em `{error: {message}}` | A tela mostra a mensagem da API |

## 3. Para o back-end (Giovane e Bruna)

1. **Data do `/logistico` fora do formato do resto da API.** `gerarRelatorioLogistico` devolve `data: row.DataFechamento` direto do banco, e com `dateStrings: true` isso sai como `"2026-11-09 23:56:00.000"` (UTC, sem o `Z`). Os outros endpoints passam o DATETIME por `toIso()` (`"2026-11-09T23:56:00.000Z"`), e o contrato mostra só a data. O app já lê os três formatos e converte para o fuso do aparelho; mesmo assim vale usar `toIso(row.DataFechamento)` para ficar igual ao resto. Não troque por `DATE(...)`: no banco em UTC, uma viagem fechada às 23:56 em São Paulo cairia no dia seguinte.
2. **O Gestor de Frota recebe o financeiro pela API.** `/financeiro` e `/consolidado` usam `requireAccess('relatorios', 'read')`, que libera o GestorFrota. A especificação deixa o Gestor exportar só o relatório logístico. O app já esconde o financeiro para ele, mas a API é quem protege o dado.
3. **`/consolidado` não é usado pelo app.** A tela mostra um relatório por vez, e cada um tem o seu cache e o seu arquivo; além disso, o consolidado entrega o bloco financeiro também para o Gestor. Com a massa de 12 meses, só o financeiro tem ≈35 mil transações.
4. **`MockData.kt` ficou fora do pacote.** Na integração de 18/11 saiu o `app/src/main/java/com/fleetflow/mobile/data/MockData.kt` e ficou a cópia `app/src/main/java/data/MockData.kt`. Compila, porque as duas declaram o mesmo pacote, mas é o arquivo errado no lugar errado: o certo é mover de volta para `com/fleetflow/mobile/data/`.

## 4. O que já foi testado

- **Testes unitários:** 23 dos relatórios. São 10 do `RelatorioCsvTest` (uma linha por transação com data, descrição, categoria, valor e status; data da transação que não muda de dia em outro fuso; progresso; uma linha por viagem com litros e consumo e a data em UTC sem o `Z`; rentabilidade; aspas; proteção contra fórmula do Excel; BOM e CRLF; relatório vazio) e 13 do `RelatorioFormatoTest` (períodos; nomes de arquivo com os filtros; status só no financeiro por competência; endpoint e chave de cache de cada relatório; Gestor sem o financeiro; formatação; datas da API; linhas do logístico; rótulos; contagem para o progresso; limite do cache; limpeza da pasta). Passam também com o fuso do computador em UTC e em Tóquio, junto com o `RegrasCacheTest` e o `PainelTest`.
- **PDF:** os três relatórios foram gerados com dados de exemplo e conferidos página a página (cabeçalho, cartões, as duas tabelas do financeiro, continuação em outra página, TOTAL e rodapé). Com 35 mil transações, o PDF financeiro saiu com 1.347 páginas e a barra de progresso chegou ao fim.
- **Android Studio:** compilou sem erros e sem avisos, os 84 testes unitários passaram (`testDebugUnitTest`) e o app instalou e abriu no emulador. Esse teste foi feito na cópia do projeto do Gabriel Claro, que tem a home de 18/11: a mudança na home nova deste pacote (o parâmetro `onRelatoriosClick` e o botão) é a mesma, mas não passou pelo Android Studio sobre ela.
- **Ainda não feito no emulador:** abrir a tela e exportar com a API desta integração no ar (passos abaixo).

## Como testar

1. API desta integração no ar (`npm start`) com as migrations 001 a 009 (a 009 traz 12 meses de dados de teste).
2. Financeiro: aba Relatórios. Administrador: home › "Relatórios e exportação". Gestor de Frota: aba Relatórios, sem a opção Financeiro.
3. Financeiro, mês passado: totais, resumo por categoria e as transações. "Exportar PDF" abre o share sheet; no PDF, o resumo por categoria e a tabela de transações.
4. "Exportar CSV" e abrir no Excel: cabeçalho na primeira linha, acentos certos e valores como número.
5. Regime Competência: aparece o filtro Status; "Pendentes" mostra só as pendentes e o arquivo sai como `fleetflow-financeiro-competencia-pendentes-AAAA-MM`.
6. Por viagem: uma linha por viagem, com data, rota, placa e motorista.
7. 12 meses no Financeiro e "Exportar PDF": a barra mostra as linhas; sair da tela e voltar mostra "O PDF ficou pronto" com Compartilhar.
8. Desligar a API e tocar em Atualizar: o relatório continua na tela com o aviso de sem conexão, e o PDF avisa no cabeçalho e no rodapé que usa os dados sincronizados.

## Arquivos

Novos, 14:

```
app/src/main/java/com/fleetflow/mobile/data/api/RelatoriosApi.kt
app/src/main/java/com/fleetflow/mobile/data/export/ArquivosRelatorio.kt
app/src/main/java/com/fleetflow/mobile/data/export/CompartilharArquivo.kt
app/src/main/java/com/fleetflow/mobile/data/export/ExportarRelatorio.kt
app/src/main/java/com/fleetflow/mobile/data/export/LinhasRelatorio.kt
app/src/main/java/com/fleetflow/mobile/data/export/RelatorioCsv.kt
app/src/main/java/com/fleetflow/mobile/data/export/RelatorioFormato.kt
app/src/main/java/com/fleetflow/mobile/data/export/RelatorioPdf.kt
app/src/main/java/com/fleetflow/mobile/data/model/RelatorioModels.kt
app/src/main/java/com/fleetflow/mobile/data/repository/RelatorioRepository.kt
app/src/main/java/com/fleetflow/mobile/ui/screens/RelatoriosScreen.kt
app/src/test/java/com/fleetflow/mobile/RelatorioCsvTest.kt
app/src/test/java/com/fleetflow/mobile/RelatorioFormatoTest.kt
docs/ENTREGA-25-11-APP.md
```

Alterados, 5:

```
app/src/main/java/com/fleetflow/mobile/FleetFlowApp.kt                       aba e rota da tela de relatórios; financeiro só para Administrador e Financeiro
app/src/main/java/com/fleetflow/mobile/ui/screens/HomeScreen.kt              botão "Relatórios e exportação" para o Administrador
app/src/main/java/com/fleetflow/mobile/data/repository/PainelRepository.kt   resposta grande demais não vai para o cache, e uma leitura que falha não fecha o app
app/src/main/java/com/fleetflow/mobile/data/repository/RegrasCache.kt        limite de tamanho do cache
app/src/main/res/xml/file_paths.xml                                          pasta relatorios/ do FileProvider
```
