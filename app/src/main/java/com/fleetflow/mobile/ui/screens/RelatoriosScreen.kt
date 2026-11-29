package com.fleetflow.mobile.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.fleetflow.mobile.ui.components.BlocoEsqueleto
import com.fleetflow.mobile.ui.components.CarimboAtualizacao
import com.fleetflow.mobile.ui.components.EstadoVazioPainel
import com.fleetflow.mobile.ui.components.rememberPainel
import kotlinx.coroutines.launch

// Tela de relatórios e compartilhamento pelo share sheet (Douglas, 25/11) com a exportação em PDF
// e CSV (Gabriel Claro, 25/11). Relatórios:
// - Financeiro (US14): todas as transações do período e o resumo por categoria. Só para o
//   Administrador e o Financeiro;
// - Por viagem: o relatório logístico, uma linha por viagem encerrada;
// - Por veículo, rota ou motorista: a rentabilidade da frota.
// Cada combinação de filtros é um painel do cache local: abre na hora o que já foi visto e, sem
// conexão, exporta os números salvos.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatoriosScreen(
    podeFinanceiro: Boolean = true,
    onMessage: (String) -> Unit = {},
    onVoltar: (() -> Unit)? = null,
) {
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Relatórios") },
                navigationIcon = {
                    if (onVoltar != null) {
                        IconButton(onClick = onVoltar) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChipsLinha("Relatório", tipos, tipo, { it.rotulo }) { tipoEscolhido = it }
                    ChipsLinha("Período", PeriodoRelatorio.entries, periodo, { it.rotulo }) { periodo = it }
                    ChipsLinha("Regime", RegimeRelatorio.entries, regime, { it.rotulo }) { regime = it }
                    // No regime de caixa só entram as transações pagas: o status só faz sentido
                    // no de competência.
                    if (tipo == TipoRelatorio.FINANCEIRO && regime == RegimeRelatorio.COMPETENCIA) {
                        ChipsLinha("Status", StatusRelatorio.entries, status, { it.rotulo }) { status = it }
                    }
                    Text(
                        "${dataBr(filtros.inicio)} a ${dataBr(filtros.fim)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Arquivo que ficou pronto enquanto a pessoa estava em outra tela.
            (exportacao as? ExportarRelatorio.Estado.Pronto)?.takeIf { !it.compartilharJa }?.let { pronto ->
                item {
                    ArquivoPronto(
                        pronto = pronto,
                        onCompartilhar = { compartilhar(pronto) },
                        onDispensar = { ExportarRelatorio.concluir() },
                    )
                }
            }

            when (val estado = painel.estado) {
                // Skeleton nos cards, e não um círculo girando numa tela vazia (especificação).
                EstadoPainel.Carregando -> {
                    item { BlocoEsqueleto(Modifier.width(150.dp).height(14.dp)) }
                    item { CartaoEsqueleto(linhas = 6) }
                    items(3) { CartaoEsqueleto(linhas = 3) }
                }

                is EstadoPainel.Erro -> item {
                    AvisoPainel(
                        falha = estado.falha,
                        temDadosSalvos = false,
                        onTentarDeNovo = { atualizar() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                is EstadoPainel.Dados -> {
                    val dados = estado.valor
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CarimboAtualizacao(estado.atualizadoEm, estado.atualizando, onAtualizar = { atualizar() })
                            estado.falha?.let { falha ->
                                AvisoPainel(
                                    falha = falha,
                                    temDadosSalvos = true,
                                    onTentarDeNovo = { atualizar() },
                                    tentando = estado.atualizando,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    if (LinhasRelatorio.vazio(dados)) {
                        item {
                            EstadoVazioPainel(
                                icone = Icons.Rounded.Assessment,
                                texto = textoVazio(tipo),
                                acao = if (periodo != PeriodoRelatorio.ULTIMOS_12_MESES) "Ver os últimos 12 meses" else null,
                                onAcao = { periodo = PeriodoRelatorio.ULTIMOS_12_MESES },
                            )
                        }
                    } else {
                        item {
                            BotoesExportar(
                                exportacao = exportacao,
                                onPdf = { exportar(ExportarRelatorio.Formato.PDF, estado) },
                                onCsv = { exportar(ExportarRelatorio.Formato.CSV, estado) },
                            )
                        }
                        when {
                            dados.financeiro != null -> {
                                val f = dados.financeiro
                                item { CardTotaisFinanceiro(f.totais) }
                                if (f.resumoPorCategoria.isNotEmpty()) item { CardCategorias(f.resumoPorCategoria) }
                                item { TituloLista("Transações") }
                                items(f.transacoes.take(LinhasRelatorio.LIMITE_NA_TELA)) { CardTransacao(it) }
                                if (f.transacoes.size > LinhasRelatorio.LIMITE_NA_TELA) {
                                    item { AvisoLimite(f.transacoes.size, "transações", "todas") }
                                }
                            }
                            dados.logistico != null -> {
                                val linhas = LinhasRelatorio.porViagem(dados.logistico)
                                item { CardTotaisLogistico(dados.logistico.totais) }
                                items(linhas.take(LinhasRelatorio.LIMITE_NA_TELA)) { CardViagem(it) }
                                if (linhas.size > LinhasRelatorio.LIMITE_NA_TELA) {
                                    item { AvisoLimite(linhas.size, "viagens", "todas") }
                                }
                            }
                            dados.rentabilidade != null -> {
                                item { CardTotais(dados.rentabilidade.totais) }
                                items(dados.rentabilidade.grupos, key = { "grupo:${it.chave}" }) { CardGrupo(it, tipo) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun textoVazio(tipo: TipoRelatorio): String = when (tipo) {
    TipoRelatorio.FINANCEIRO -> "Nenhuma transação neste período. Escolha outro período ou outro regime."
    TipoRelatorio.VIAGEM -> "Nenhuma viagem encerrada neste período. Escolha outro período."
    else -> "Nenhuma movimentação ou viagem neste período. Escolha outro período ou outro regime."
}

// Diz à exportação se a tela está à vista: aberta e com o app em primeiro plano. Assim, o share
// sheet só abre sozinho quando a pessoa está olhando.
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
private fun <T> ChipsLinha(titulo: String, opcoes: List<T>, selecionado: T, rotulo: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opcoes.forEach { op ->
                FilterChip(selected = op == selecionado, onClick = { onSelect(op) }, label = { Text(rotulo(op)) })
            }
        }
    }
}

@Composable
private fun BotoesExportar(exportacao: ExportarRelatorio.Estado, onPdf: () -> Unit, onCsv: () -> Unit) {
    val gerando = exportacao as? ExportarRelatorio.Estado.Gerando
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onPdf,
                enabled = gerando == null,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Exportar PDF")
            }
            OutlinedButton(
                onClick = onCsv,
                enabled = gerando == null,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Exportar CSV")
            }
        }
        if (gerando != null) {
            // Especificação: relatório grande é exportado em segundo plano, com o progresso.
            val total = gerando.total
            if (total > 0) {
                LinearProgressIndicator(progress = { gerando.feitas.toFloat() / total }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            Text(
                when {
                    total <= 0 -> "Gerando o ${gerando.formato.rotulo}…"
                    gerando.feitas >= total -> "Salvando o ${gerando.formato.rotulo}…"
                    else -> "Gerando o ${gerando.formato.rotulo}: ${inteiroBr(gerando.feitas)} de ${inteiroBr(total)} linhas. " +
                        "Pode sair desta tela; o arquivo continua sendo gerado."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ArquivoPronto(pronto: ExportarRelatorio.Estado.Pronto, onCompartilhar: () -> Unit, onDispensar: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "O ${pronto.formato.rotulo} ficou pronto",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                pronto.arquivo.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDispensar) { Text("Dispensar") }
                Button(onClick = onCompartilhar) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Compartilhar")
                }
            }
        }
    }
}

@Composable
private fun CartaoRelatorio(conteudo: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) { conteudo() }
    }
}

@Composable
private fun CartaoEsqueleto(linhas: Int) {
    CartaoRelatorio {
        BlocoEsqueleto(Modifier.fillMaxWidth(0.5f).height(16.dp))
        repeat(linhas) { BlocoEsqueleto(Modifier.fillMaxWidth().height(12.dp)) }
    }
}

@Composable
private fun corDoResultado(valor: Double): Color =
    if (valor >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error

@Composable
private fun TituloLista(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp),
    )
}

// A tela mostra o começo das listas longas; o PDF e o CSV levam tudo.
@Composable
private fun AvisoLimite(total: Int, nome: String, todos: String) {
    Text(
        "Mostrando ${LinhasRelatorio.LIMITE_NA_TELA} de ${inteiroBr(total)} $nome. O PDF e o CSV trazem $todos.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    )
}

@Composable
private fun CardTotaisFinanceiro(t: TotaisFinanceiroDto) {
    CartaoRelatorio {
        Text("Total do período", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LinhaValor("Receitas", moedaBr(t.receitas), MaterialTheme.colorScheme.tertiary)
        LinhaValor("Despesas", moedaBr(t.despesas), MaterialTheme.colorScheme.error)
        LinhaValor("Resultado", moedaBr(t.resultado), corDoResultado(t.resultado), destaque = true)
        LinhaValor("Transações", inteiroBr(t.transacoes))
    }
}

@Composable
private fun CardCategorias(resumo: List<CategoriaRelatorioDto>) {
    CartaoRelatorio {
        Text("Resumo por categoria", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val (entradas, saidas) = resumo.partition { ehEntrada(it.tipo) }
        listOf("Entradas" to entradas, "Saídas" to saidas).forEach { (nome, lista) ->
            if (lista.isNotEmpty()) {
                Text(nome, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                lista.forEach { c ->
                    LinhaValor(
                        "${c.categoria.orEmpty().ifBlank { "(sem categoria)" }} (${inteiroBr(c.quantidade)})",
                        moedaBr(c.valor),
                        if (ehEntrada(c.tipo)) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun CardTransacao(t: TransacaoRelatorioDto) {
    val entrada = ehEntrada(t.tipo)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    t.descricao.orEmpty().ifBlank { t.categoria.orEmpty() },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(dataBrDaApi(t.data), t.categoria.orEmpty(), t.formaPagamento.orEmpty(), t.status.orEmpty())
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                (if (entrada) "+ " else "− ") + moedaBr(t.valor),
                color = if (entrada) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun CardTotaisLogistico(t: TotaisLogisticoDto) {
    CartaoRelatorio {
        Text("Total do período", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LinhaValor("Viagens", inteiroBr(t.viagens))
        LinhaValor("Km rodados", numeroBr(t.kmRodados, 0))
        LinhaValor("Receitas", moedaBr(t.receitas), MaterialTheme.colorScheme.tertiary)
        LinhaValor("Despesas", moedaBr(t.despesas), MaterialTheme.colorScheme.error)
        LinhaValor("Resultado", moedaBr(t.resultado), corDoResultado(t.resultado), destaque = true)
        LinhaValor("Custo por km", moedaOuTraco(t.custoPorKm))
        LinhaValor("Consumo médio", "${numeroOuTraco(t.consumoMedio)} km/L")
    }
}

@Composable
private fun CardTotais(t: RelatorioTotaisDto) {
    CartaoRelatorio {
        Text("Total do período", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LinhaValor("Receitas", moedaBr(t.receita), MaterialTheme.colorScheme.tertiary)
        LinhaValor("Despesas", moedaBr(t.despesa), MaterialTheme.colorScheme.error)
        LinhaValor("Resultado", moedaBr(t.lucro), corDoResultado(t.lucro), destaque = true)
        LinhaValor("Margem", percentualBr(t.margemPercentual))
        LinhaValor("Viagens", t.viagens.toString())
        LinhaValor("Km rodados", numeroBr(t.kmRodados, 0))
        LinhaValor("Custo por km", moedaOuTraco(t.custoPorKm))
        if (t.viagensSemKm > 0) {
            Text(
                if (t.viagensSemKm == 1) "1 viagem sem quilometragem: o custo por km pode ficar impreciso."
                else "${t.viagensSemKm} viagens sem quilometragem: o custo por km pode ficar impreciso.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CardGrupo(g: RelatorioGrupoDto, tipo: TipoRelatorio) {
    CartaoRelatorio {
        Text(
            LinhasRelatorio.rotuloGrupo(g, tipo),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            if (g.viagens == 1) "1 viagem" else "${g.viagens} viagens",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinhaValor("Receitas", moedaBr(g.receita))
        LinhaValor("Despesas", moedaBr(g.despesa))
        LinhaValor("Resultado", moedaBr(g.lucro), corDoResultado(g.lucro), destaque = true)
        FaixaIndicadores(
            "Margem ${percentualBr(g.margemPercentual)}",
            "${numeroBr(g.kmRodados, 0)} km",
            "${moedaOuTraco(g.custoPorKm)}/km",
        )
    }
}

@Composable
private fun CardViagem(l: LinhaViagemRelatorio) {
    CartaoRelatorio {
        Text(l.rota, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        val detalhes = listOf(dataBrDaApi(l.data), l.veiculo, l.motorista).filter { it.isNotBlank() }.joinToString(" · ")
        if (detalhes.isNotBlank()) {
            Text(detalhes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinhaValor("Receitas", moedaBr(l.receita))
        LinhaValor("Despesas", moedaBr(l.despesa))
        LinhaValor("Resultado", moedaBr(l.resultado), corDoResultado(l.resultado), destaque = true)
        FaixaIndicadores(
            "${numeroBr(l.kmRodados, 0)} km",
            "${moedaOuTraco(l.custoPorKm)}/km",
            "${numeroOuTraco(l.consumoMedioKmL)} km/L",
        )
    }
}

@Composable
private fun FaixaIndicadores(vararg textos: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        textos.forEach {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LinhaValor(rotulo: String, valor: String, cor: Color = Color.Unspecified, destaque: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            rotulo,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            valor,
            color = if (cor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else cor,
            fontWeight = if (destaque) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
