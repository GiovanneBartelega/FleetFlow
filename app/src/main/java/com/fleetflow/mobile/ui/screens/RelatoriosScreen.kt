package com.fleetflow.mobile.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.fleetflow.mobile.data.export.CompartilharArquivo
import com.fleetflow.mobile.data.export.ExportarRelatorio
import com.fleetflow.mobile.data.export.FiltrosRelatorio
import com.fleetflow.mobile.data.export.LinhaViagemRelatorio
import com.fleetflow.mobile.data.export.LinhasRelatorio
import com.fleetflow.mobile.data.export.OrigemDados
import com.fleetflow.mobile.data.export.PeriodoRelatorio
import com.fleetflow.mobile.data.export.RegimeRelatorio
import com.fleetflow.mobile.data.export.StatusRelatorio
import com.fleetflow.mobile.data.export.TipoRelatorio
import com.fleetflow.mobile.data.export.dataBr
import com.fleetflow.mobile.data.export.dataBrDaApi
import com.fleetflow.mobile.data.export.ehEntrada
import com.fleetflow.mobile.data.export.inteiroBr
import com.fleetflow.mobile.data.export.moedaBr
import com.fleetflow.mobile.data.export.moedaOuTraco
import com.fleetflow.mobile.data.export.numeroBr
import com.fleetflow.mobile.data.export.numeroOuTraco
import com.fleetflow.mobile.data.export.percentualBr
import com.fleetflow.mobile.data.model.CategoriaRelatorioDto
import com.fleetflow.mobile.data.model.RelatorioCompleto
import com.fleetflow.mobile.data.model.RelatorioGrupoDto
import com.fleetflow.mobile.data.model.RelatorioTotaisDto
import com.fleetflow.mobile.data.model.TotaisFinanceiroDto
import com.fleetflow.mobile.data.model.TotaisLogisticoDto
import com.fleetflow.mobile.data.model.TransacaoRelatorioDto
import com.fleetflow.mobile.data.repository.EstadoPainel
import com.fleetflow.mobile.data.repository.RelatorioRepository
import com.fleetflow.mobile.ui.components.AvisoPainel
import com.fleetflow.mobile.ui.components.BarraProporcao
import com.fleetflow.mobile.ui.components.CarimboAtualizacao
import com.fleetflow.mobile.ui.components.EstadoVazioPainel
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfChip
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfFiltros
import com.fleetflow.mobile.ui.components.FfHeroi
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfMedidor
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.FfSecao
import com.fleetflow.mobile.ui.components.FfSegmentado
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.rememberPainel
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

// Relatórios com exportação em PDF e planilha (CSV) pelo compartilhamento do Android:
// - Financeiro (US14): transações do período e o resumo por categoria (Administrador e Financeiro);
// - Por viagem: o relatório logístico, uma linha por viagem encerrada;
// - Por veículo, rota ou motorista: a rentabilidade da frota.
// Cada combinação de filtros é um painel do cache local: abre na hora o que já foi visto e, sem
// conexão, exporta os números salvos.
@Composable
fun RelatoriosScreen(
    podeFinanceiro: Boolean = true,
    onMessage: (String) -> Unit = {},
    onVoltar: (() -> Unit)? = null,
) {
    if (onVoltar != null) BackHandler { onVoltar() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tipos = remember(podeFinanceiro) { TipoRelatorio.disponiveis(podeFinanceiro) }
    var tipoEscolhido by rememberSaveable { mutableStateOf(tipos.first()) }
    var periodo by rememberSaveable { mutableStateOf(PeriodoRelatorio.ESTE_MES) }
    var regime by rememberSaveable { mutableStateOf(RegimeRelatorio.CAIXA) }
    var status by rememberSaveable { mutableStateOf(StatusRelatorio.TODOS) }
    val tipo = if (tipoEscolhido in tipos) tipoEscolhido else tipos.first()
    // As datas são calculadas quando o filtro muda: o arquivo bate com o que está na tela.
    val filtros = remember(tipo, periodo, regime, status) { FiltrosRelatorio.de(tipo, periodo, regime, status) }
    val painel = rememberPainel(filtros.chaveCache(), RelatorioCompleto::class.java) {
        RelatorioRepository.carregar(context, filtros)
    }
    fun atualizar() { scope.launch { painel.carregar(forcar = true) } }

    // Exportação em segundo plano (ExportarRelatorio): continua se a pessoa sair da tela.
    val exportacao by ExportarRelatorio.estado.collectAsState()
    AcompanharVisibilidade(context)

    fun compartilhar(pronto: ExportarRelatorio.Estado.Pronto) {
        runCatching { CompartilharArquivo.compartilhar(context, pronto.arquivo, pronto.formato.mime, pronto.assunto) }
            .onFailure { onMessage("Não foi possível abrir o compartilhamento. Tente de novo.") }
        ExportarRelatorio.concluir()
    }

    LaunchedEffect(exportacao) {
        when (val e = exportacao) {
            is ExportarRelatorio.Estado.Pronto -> if (e.compartilharJa) compartilhar(e)
            is ExportarRelatorio.Estado.Falhou -> {
                onMessage("Não foi possível gerar o ${e.formato.rotulo}. Tente de novo.")
                ExportarRelatorio.concluir()
            }
            else -> Unit
        }
    }

    // Gera o arquivo dos números que estão na tela, com os filtros deles. Sem conexão, usa os
    // dados salvos e o PDF avisa a data do último sync.
    fun exportar(formato: ExportarRelatorio.Formato, dados: EstadoPainel.Dados<RelatorioCompleto>) {
        val origem = OrigemDados(dados.atualizadoEm, semConexao = dados.falha?.semConexao == true)
        ExportarRelatorio.iniciar(context, formato, dados.valor, filtros, origem)
    }

    Column(Modifier.fillMaxSize()) {
        FfTopo("Relatórios", subtitulo = "${dataBr(filtros.inicio)} a ${dataBr(filtros.fim)}", onVoltar = onVoltar)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "filtros") {
                Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FfRotuloGrupo("Relatório")
                    FfFiltros {
                        tipos.forEach { t ->
                            FfChip(t.rotulo, t == tipo, { tipoEscolhido = t }, icone = iconeDoTipo(t))
                        }
                    }
                    FfRotuloGrupo("Período")
                    FfSegmentado(PeriodoRelatorio.entries.map { it.rotulo }, PeriodoRelatorio.entries.indexOf(periodo), { periodo = PeriodoRelatorio.entries[it] })
                    FfRotuloGrupo("Regime")
                    FfSegmentado(RegimeRelatorio.entries.map { it.rotulo }, RegimeRelatorio.entries.indexOf(regime), { regime = RegimeRelatorio.entries[it] })
                    // No regime de caixa só entram as transações pagas: o status só vale no de competência.
                    if (tipo == TipoRelatorio.FINANCEIRO && regime == RegimeRelatorio.COMPETENCIA) {
                        FfRotuloGrupo("Status")
                        FfFiltros {
                            StatusRelatorio.entries.forEach { s -> FfChip(s.rotulo, s == status, { status = s }) }
                        }
                    }
                }
            }

            // Arquivo que ficou pronto enquanto a pessoa estava em outra tela.
            (exportacao as? ExportarRelatorio.Estado.Pronto)?.takeIf { !it.compartilharJa }?.let { pronto ->
                item(key = "pronto") {
                    FfAviso(
                        pronto.arquivo.name,
                        Modifier.widthIn(max = 720.dp),
                        tom = Tom.ENTRADA,
                        icone = FfIcons.CheckCirculo,
                        titulo = "O ${pronto.formato.rotulo} ficou pronto",
                        acao = "Compartilhar",
                        onAcao = { compartilhar(pronto) },
                    )
                }
            }

            when (val estado = painel.estado) {
                // Skeleton nos cartões, e não um círculo girando numa tela vazia.
                EstadoPainel.Carregando -> {
                    item(key = "esq-totais") { FfEsqueleto(Modifier.widthIn(max = 720.dp).fillMaxWidth().height(170.dp), RoundedCornerShape(24.dp)) }
                    items(3, key = { "esq$it" }) { FfEsqueleto(Modifier.widthIn(max = 720.dp).fillMaxWidth().height(90.dp), RoundedCornerShape(20.dp)) }
                }
                is EstadoPainel.Erro -> item(key = "erro") {
                    AvisoPainel(falha = estado.falha, temDadosSalvos = false, onTentarDeNovo = { atualizar() }, modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth())
                }
                is EstadoPainel.Dados -> {
                    val dados = estado.valor
                    item(key = "carimbo") {
                        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CarimboAtualizacao(estado.atualizadoEm, estado.atualizando, onAtualizar = { atualizar() })
                            estado.falha?.let { falha ->
                                AvisoPainel(falha = falha, temDadosSalvos = true, onTentarDeNovo = { atualizar() }, tentando = estado.atualizando, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    if (LinhasRelatorio.vazio(dados)) {
                        item(key = "vazio") {
                            EstadoVazioPainel(
                                icone = FfIcons.Graficos,
                                texto = textoVazio(tipo),
                                acao = if (periodo != PeriodoRelatorio.ULTIMOS_12_MESES) "Ver os últimos 12 meses" else null,
                                onAcao = { periodo = PeriodoRelatorio.ULTIMOS_12_MESES },
                            )
                        }
                    } else {
                        item(key = "exportar") {
                            BotoesExportar(
                                exportacao = exportacao,
                                modifier = Modifier.widthIn(max = 720.dp),
                                onPdf = { exportar(ExportarRelatorio.Formato.PDF, estado) },
                                onCsv = { exportar(ExportarRelatorio.Formato.CSV, estado) },
                            )
                        }
                        when {
                            dados.financeiro != null -> {
                                val f = dados.financeiro
                                item(key = "fin-totais") { CardTotaisFinanceiro(f.totais, Modifier.widthIn(max = 720.dp).ffEntrada(0)) }
                                if (f.resumoPorCategoria.isNotEmpty()) item(key = "fin-cat") { CardCategorias(f.resumoPorCategoria, Modifier.widthIn(max = 720.dp).ffEntrada(1)) }
                                item(key = "fin-titulo") { FfSecao("Transações", Modifier.widthIn(max = 720.dp), subtitulo = "${inteiroBr(f.transacoes.size)} no período") }
                                items(f.transacoes.take(LinhasRelatorio.LIMITE_NA_TELA)) { CardTransacao(it, Modifier.widthIn(max = 720.dp)) }
                                if (f.transacoes.size > LinhasRelatorio.LIMITE_NA_TELA) {
                                    item(key = "fin-limite") { AvisoLimite(f.transacoes.size, "transações", "todas") }
                                }
                            }
                            dados.logistico != null -> {
                                val linhas = LinhasRelatorio.porViagem(dados.logistico)
                                item(key = "log-totais") { CardTotaisLogistico(dados.logistico.totais, Modifier.widthIn(max = 720.dp).ffEntrada(0)) }
                                item(key = "log-titulo") { FfSecao("Viagens", Modifier.widthIn(max = 720.dp), subtitulo = "${inteiroBr(linhas.size)} encerradas no período") }
                                items(linhas.take(LinhasRelatorio.LIMITE_NA_TELA)) { CardViagem(it, Modifier.widthIn(max = 720.dp)) }
                                if (linhas.size > LinhasRelatorio.LIMITE_NA_TELA) {
                                    item(key = "log-limite") { AvisoLimite(linhas.size, "viagens", "todas") }
                                }
                            }
                            dados.rentabilidade != null -> {
                                val grupos = dados.rentabilidade.grupos
                                val maior = grupos.maxOfOrNull { abs(it.lucro) }?.takeIf { it > 0 } ?: 1.0
                                item(key = "ren-totais") { CardTotais(dados.rentabilidade.totais, Modifier.widthIn(max = 720.dp).ffEntrada(0)) }
                                items(grupos, key = { "grupo:${it.chave}" }) { CardGrupo(it, tipo, maior, Modifier.widthIn(max = 720.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun iconeDoTipo(t: TipoRelatorio): ImageVector = when (t) {
    TipoRelatorio.FINANCEIRO -> FfIcons.Recibo
    TipoRelatorio.VIAGEM -> FfIcons.Rota
    TipoRelatorio.VEICULO -> FfIcons.Caminhao
    TipoRelatorio.ROTA -> FfIcons.Mapa
    TipoRelatorio.MOTORISTA -> FfIcons.Usuario
}

private fun textoVazio(tipo: TipoRelatorio): String = when (tipo) {
    TipoRelatorio.FINANCEIRO -> "Nenhuma transação neste período. Escolha outro período ou outro regime."
    TipoRelatorio.VIAGEM -> "Nenhuma viagem encerrada neste período. Escolha outro período."
    else -> "Nenhuma movimentação ou viagem neste período. Escolha outro período ou outro regime."
}

// Diz à exportação se a tela está à vista: aberta e com o app em primeiro plano. Assim, o
// compartilhamento só abre sozinho quando a pessoa está olhando.
@Composable
private fun AcompanharVisibilidade(context: Context) {
    val lifecycle = remember(context) { context.acharActivity()?.lifecycle }
    DisposableEffect(lifecycle) {
        fun atualizar() {
            ExportarRelatorio.telaVisivel = lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true
        }
        val observador = LifecycleEventObserver { _, _ -> atualizar() }
        lifecycle?.addObserver(observador)
        atualizar()
        onDispose {
            lifecycle?.removeObserver(observador)
            ExportarRelatorio.telaVisivel = false
        }
    }
}

private fun Context.acharActivity(): ComponentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    return null
}

@Composable
private fun BotoesExportar(exportacao: ExportarRelatorio.Estado, modifier: Modifier, onPdf: () -> Unit, onCsv: () -> Unit) {
    val cores = FfTheme.cores
    val gerando = exportacao as? ExportarRelatorio.Estado.Gerando
    FfCartao(modifier.fillMaxWidth()) {
        Text("Exportar e compartilhar", style = MaterialTheme.typography.titleSmall, color = cores.tinta)
        Text("O arquivo leva os números desta tela, com os mesmos filtros.", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FfBotao("PDF", onPdf, Modifier.weight(1f), icone = FfIcons.Documento, enabled = gerando == null)
            FfBotao("Planilha (CSV)", onCsv, Modifier.weight(1f), estilo = EstiloBotao.CONTORNO, icone = FfIcons.Planilha, enabled = gerando == null)
        }
        if (gerando != null) {
            Spacer(Modifier.height(12.dp))
            val total = gerando.total
            FfMedidor(if (total > 0) gerando.feitas.toFloat() / total else 0.1f, cor = cores.destaque)
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    total <= 0 -> "Gerando o ${gerando.formato.rotulo}…"
                    gerando.feitas >= total -> "Salvando o ${gerando.formato.rotulo}…"
                    else -> "Gerando o ${gerando.formato.rotulo}: ${inteiroBr(gerando.feitas)} de ${inteiroBr(total)} linhas. " +
                        "Pode sair desta tela; o arquivo continua sendo gerado."
                },
                style = MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
            )
        }
    }
}

// A tela mostra o começo das listas longas; o PDF e o CSV levam tudo.
@Composable
private fun AvisoLimite(total: Int, nome: String, todos: String) {
    Text(
        "Mostrando ${LinhasRelatorio.LIMITE_NA_TELA} de ${inteiroBr(total)} $nome. O PDF e o CSV trazem $todos.",
        style = MaterialTheme.typography.bodySmall,
        color = FfTheme.cores.tinta3,
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(vertical = 4.dp),
    )
}

@Composable
private fun corDoResultado(valor: Double): Color = if (valor >= 0) FfTheme.cores.entradaTinta else FfTheme.cores.saidaTinta

// Totais em cartão marinho: o resultado em destaque e o resto em pares.
@Composable
private fun CartaoTotais(
    rotuloResultado: String,
    resultado: Double,
    pares: List<Pair<String, String>>,
    modifier: Modifier,
    nota: String? = null,
) {
    val cores = FfTheme.cores
    FfHeroi(modifier.fillMaxWidth()) {
        Text(rotuloResultado, style = MaterialTheme.typography.bodyMedium, color = cores.sobreHeroi2)
        Text(
            (if (resultado < 0) "− " else "") + moedaBr(abs(resultado)),
            style = FfTexto.heroi.copy(fontSize = FfTexto.numero.fontSize * 1.3f),
            color = cores.sobreHeroi,
        )
        Spacer(Modifier.height(14.dp))
        pares.chunked(2).forEach { linha ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                linha.forEach { (rotulo, valor) ->
                    Column(Modifier.weight(1f)) {
                        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = cores.sobreHeroi2)
                        Text(valor, style = FfTexto.valor, color = cores.sobreHeroi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (linha.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (nota != null) {
            Spacer(Modifier.height(6.dp))
            Text(nota, style = MaterialTheme.typography.bodySmall, color = cores.sobreHeroi2)
        }
    }
}

@Composable
private fun CardTotaisFinanceiro(t: TotaisFinanceiroDto, modifier: Modifier) {
    CartaoTotais(
        "Resultado do período",
        t.resultado,
        listOf("Receitas" to moedaBr(t.receitas), "Despesas" to moedaBr(t.despesas), "Transações" to inteiroBr(t.transacoes)),
        modifier,
    )
}

@Composable
private fun CardCategorias(resumo: List<CategoriaRelatorioDto>, modifier: Modifier) {
    val cores = FfTheme.cores
    val (entradas, saidas) = resumo.partition { ehEntrada(it.tipo) }
    FfCartao(modifier.fillMaxWidth()) {
        FfSecao("Por categoria")
        val totalEntradas = entradas.sumOf { it.valor }
        val totalSaidas = saidas.sumOf { it.valor }
        if (totalEntradas + totalSaidas > 0) {
            Spacer(Modifier.height(10.dp))
            BarraProporcao(listOf(totalEntradas.toFloat() to cores.serieEntrada, totalSaidas.toFloat() to cores.serieSaida), altura = 10.dp)
        }
        listOf("Entradas" to entradas, "Saídas" to saidas).forEach { (nome, lista) ->
            if (lista.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FfRotuloGrupo(nome)
                val maior = lista.maxOf { it.valor }.takeIf { it > 0 } ?: 1.0
                lista.sortedByDescending { it.valor }.forEachIndexed { i, c ->
                    val cor = if (ehEntrada(c.tipo)) cores.serieEntrada else cores.categorias[i % cores.categorias.size]
                    Column(Modifier.padding(top = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(cor))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${c.categoria.orEmpty().ifBlank { "(sem categoria)" }} · ${inteiroBr(c.quantidade)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cores.tinta2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(moedaBr(c.valor), style = FfTexto.valor, color = cores.tinta)
                        }
                        Spacer(Modifier.height(4.dp))
                        FfMedidor((c.valor / maior).toFloat(), cor = cor, altura = 4.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CardTransacao(t: TransacaoRelatorioDto, modifier: Modifier) {
    val cores = FfTheme.cores
    val entrada = ehEntrada(t.tipo)
    FfCartao(modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        FfLinha(
            titulo = t.descricao.orEmpty().ifBlank { t.categoria.orEmpty() },
            subtitulo = listOf(dataBrDaApi(t.data), t.categoria.orEmpty(), t.formaPagamento.orEmpty(), t.status.orEmpty())
                .filter { it.isNotBlank() }.joinToString(" · "),
            icone = if (entrada) FfIcons.SetaSubindo else FfIcons.SetaDescendo,
            tom = if (entrada) Tom.ENTRADA else Tom.NEUTRO,
            linhasSubtitulo = 2,
            final = {
                Text(
                    (if (entrada) "+ " else "− ") + moedaBr(t.valor),
                    style = FfTexto.valor,
                    color = if (entrada) cores.entradaTinta else cores.tinta,
                )
            },
        )
    }
}

@Composable
private fun CardTotaisLogistico(t: TotaisLogisticoDto, modifier: Modifier) {
    CartaoTotais(
        "Resultado das viagens",
        t.resultado,
        listOf(
            "Viagens" to inteiroBr(t.viagens),
            "Km rodados" to numeroBr(t.kmRodados, 0),
            "Receitas" to moedaBr(t.receitas),
            "Despesas" to moedaBr(t.despesas),
            "Custo por km" to moedaOuTraco(t.custoPorKm),
            "Consumo médio" to "${numeroOuTraco(t.consumoMedio)} km/L",
        ),
        modifier,
    )
}

@Composable
private fun CardTotais(t: RelatorioTotaisDto, modifier: Modifier) {
    CartaoTotais(
        "Lucro do período",
        t.lucro,
        listOf(
            "Receitas" to moedaBr(t.receita),
            "Despesas" to moedaBr(t.despesa),
            "Margem" to percentualBr(t.margemPercentual),
            "Viagens" to t.viagens.toString(),
            "Km rodados" to numeroBr(t.kmRodados, 0),
            "Custo por km" to moedaOuTraco(t.custoPorKm),
        ),
        modifier,
        nota = when {
            t.viagensSemKm == 1 -> "1 viagem sem quilometragem: o custo por km pode ficar impreciso."
            t.viagensSemKm > 1 -> "${t.viagensSemKm} viagens sem quilometragem: o custo por km pode ficar impreciso."
            else -> null
        },
    )
}

@Composable
private fun CardGrupo(g: RelatorioGrupoDto, tipo: TipoRelatorio, maior: Double, modifier: Modifier) {
    val cores = FfTheme.cores
    FfCartao(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(LinhasRelatorio.rotuloGrupo(g, tipo), style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (g.viagens == 1) "1 viagem" else "${g.viagens} viagens", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
            }
            Text(moedaBr(g.lucro), style = FfTexto.valor, color = corDoResultado(g.lucro))
        }
        Spacer(Modifier.height(8.dp))
        FfMedidor((abs(g.lucro) / maior).toFloat(), cor = if (g.lucro >= 0) cores.entrada else cores.saida, altura = 6.dp)
        Spacer(Modifier.height(10.dp))
        FaixaIndicadores(
            "Receitas ${moedaBr(g.receita)}",
            "Despesas ${moedaBr(g.despesa)}",
        )
        Spacer(Modifier.height(6.dp))
        FaixaIndicadores(
            "Margem ${percentualBr(g.margemPercentual)}",
            "${numeroBr(g.kmRodados, 0)} km",
            "${moedaOuTraco(g.custoPorKm)}/km",
        )
    }
}

@Composable
private fun CardViagem(l: LinhaViagemRelatorio, modifier: Modifier) {
    val cores = FfTheme.cores
    FfCartao(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(l.rota, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detalhes = listOf(dataBrDaApi(l.data), l.veiculo, l.motorista).filter { it.isNotBlank() }.joinToString(" · ")
                if (detalhes.isNotBlank()) Text(detalhes, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 2)
            }
            Text(moedaBr(l.resultado), style = FfTexto.valor, color = corDoResultado(l.resultado))
        }
        Spacer(Modifier.height(10.dp))
        FaixaIndicadores(
            "${numeroBr(l.kmRodados, 0)} km",
            "${moedaOuTraco(l.custoPorKm)}/km",
            "${numeroOuTraco(l.consumoMedioKmL)} km/L",
        )
        Spacer(Modifier.height(8.dp))
        FfDivisor()
        Row(Modifier.padding(top = 8.dp)) {
            Text("Receitas ${moedaBr(l.receita)}", style = MaterialTheme.typography.bodySmall, color = cores.entradaTinta, modifier = Modifier.weight(1f))
            Text("Despesas ${moedaBr(l.despesa)}", style = MaterialTheme.typography.bodySmall, color = cores.tinta2)
        }
    }
}

@Composable
private fun FaixaIndicadores(vararg textos: String) {
    val cores = FfTheme.cores
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cores.afundado)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        textos.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = cores.tinta2, maxLines = 1) }
    }
}
