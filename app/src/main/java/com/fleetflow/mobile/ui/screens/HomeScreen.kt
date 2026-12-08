package com.fleetflow.mobile.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fleetflow.mobile.data.model.MovDto
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.GravidadeAlerta
import com.fleetflow.mobile.data.repository.RegrasAlertas
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.data.repository.EstadoPainel
import com.fleetflow.mobile.data.sync.Conectividade
import com.fleetflow.mobile.nomeDoPerfil
import com.fleetflow.mobile.ui.components.CarimboAtualizacao
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfAvatar
import com.fleetflow.mobile.ui.components.FfBolha
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfFab
import com.fleetflow.mobile.ui.components.FfHeroi
import com.fleetflow.mobile.ui.components.FfIndicador
import com.fleetflow.mobile.ui.components.FfLegenda
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfSecao
import com.fleetflow.mobile.ui.components.FfSegmentado
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfSeloDestaque
import com.fleetflow.mobile.ui.components.FfValor
import com.fleetflow.mobile.ui.components.Fatia
import com.fleetflow.mobile.ui.components.BarraProporcao
import com.fleetflow.mobile.ui.components.GraficoFluxo
import com.fleetflow.mobile.ui.components.GraficoLinha
import com.fleetflow.mobile.ui.components.GraficoRosca
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.PontoFluxo
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.dataBr
import com.fleetflow.mobile.ui.components.dataDaApi
import com.fleetflow.mobile.ui.components.diaMes
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.components.mesCurto
import com.fleetflow.mobile.ui.components.nomeMes
import com.fleetflow.mobile.ui.components.numeroBr
import com.fleetflow.mobile.ui.components.porcentagem
import com.fleetflow.mobile.ui.components.primeiroNome
import com.fleetflow.mobile.ui.components.reais
import com.fleetflow.mobile.ui.components.reaisCurto
import com.fleetflow.mobile.ui.components.rememberPainel
import com.fleetflow.mobile.ui.components.rememberValorAnimado
import com.fleetflow.mobile.ui.components.saudacao
import com.fleetflow.mobile.ui.components.valorApi
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.Ambar
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs

// Períodos do Início: o código que o FinanceRepository entende e o rótulo do botão.
private val PERIODOS = listOf("7D" to "7 dias", "30D" to "30 dias", "6M" to "6 meses", "12M" to "12 meses")

// Início do Administrador e do Financeiro: o resultado do período em destaque, o que pede
// atenção, o fluxo de caixa tocável, as saídas por categoria, os veículos que mais rendem,
// os próximos vencimentos e a previsão de caixa. Tudo vem dos endpoints de indicadores e
// fica salvo no aparelho para abrir sem internet.
@Composable
fun HomeScreen(
    usuario: UserResponseDto,
    pendentes: Int,
    totalAlertas: Int,
    onVerAlertas: () -> Unit,
    onPendencias: () -> Unit,
    onVerFinancas: () -> Unit,
    onVerFrota: (() -> Unit)?,
    onNovoLancamento: () -> Unit,
) {
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    var periodo by rememberSaveable { mutableStateOf("6M") }
    var erroSaldo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { FinanceRepository.refreshSaldo() }.onFailure {
            erroSaldo = if (it is java.io.IOException) "Sem conexão com o servidor." else it.message
        }
    }
    LaunchedEffect(periodo) { FinanceRepository.carregarHistoricoDashboard(periodo) }

    val vencimentos = rememberPainel(
        "home-vencimentos",
        object : TypeToken<List<MovDto>>() {}.type,
    ) { FinanceRepository.proximosVencimentos() }

    val largura = larguraJanela()
    val duasColunas = largura != Largura.COMPACTA

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            CabecalhoInicio(usuario, pendentes, totalAlertas + FinanceRepository.alertasSaldoDashboard.size, onPendencias, onVerAlertas)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MargemTela)
                    .padding(bottom = 104.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 1180.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    FfSegmentado(
                        opcoes = PERIODOS.map { it.second },
                        selecionado = PERIODOS.indexOfFirst { it.first == periodo }.coerceAtLeast(0),
                        onSelecionar = { periodo = PERIODOS[it].first },
                        modifier = Modifier.ffEntrada(0).let { if (duasColunas) it.widthIn(max = 520.dp) else it },
                    )
                    if (FinanceRepository.semConexaoDashboard || (!Conectividade.online && FinanceRepository.kpisDashboard != null)) {
                        FfAviso(
                            "Sem conexão. Mostrando os números salvos no aparelho.",
                            tom = Tom.ALERTA,
                            icone = FfIcons.SemSinal,
                            acao = "Tentar de novo",
                            onAcao = { scope.launch { FinanceRepository.carregarHistoricoDashboard(periodo) } },
                        )
                    } else if (FinanceRepository.erroDashboard != null && FinanceRepository.kpisDashboard == null) {
                        FfAviso(
                            FinanceRepository.erroDashboard!!,
                            tom = Tom.SAIDA,
                            icone = FfIcons.AlertaCirculo,
                            acao = "Tentar de novo",
                            onAcao = { scope.launch { FinanceRepository.carregarHistoricoDashboard(periodo) } },
                        )
                    }

                    if (duasColunas) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                CartaoResultado(periodo, Modifier.ffEntrada(1))
                                Saldos(Modifier.ffEntrada(2))
                                CartaoAtencao(pendentes, onVerAlertas, onPendencias, onVerFrota, Modifier.ffEntrada(3))
                                CartaoVencimentos(vencimentos.estado, onVerFinancas, Modifier.ffEntrada(4))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                CartaoFluxo(periodo, Modifier.ffEntrada(2))
                                CartaoCategorias(Modifier.ffEntrada(3))
                                CartaoRanking(Modifier.ffEntrada(4))
                                CartaoPrevisao(Modifier.ffEntrada(5))
                            }
                        }
                    } else {
                        CartaoResultado(periodo, Modifier.ffEntrada(1))
                        Saldos(Modifier.ffEntrada(2))
                        CartaoAtencao(pendentes, onVerAlertas, onPendencias, onVerFrota, Modifier.ffEntrada(3))
                        CartaoFluxo(periodo, Modifier.ffEntrada(4))
                        CartaoCategorias(Modifier.ffEntrada(5))
                        CartaoRanking(Modifier.ffEntrada(6))
                        CartaoVencimentos(vencimentos.estado, onVerFinancas, Modifier.ffEntrada(7))
                        CartaoPrevisao(Modifier.ffEntrada(8))
                    }

                    FinanceRepository.salvoEmDashboard?.let { salvo ->
                        CarimboAtualizacao(
                            atualizadoEm = salvo,
                            atualizando = FinanceRepository.carregandoDashboard,
                            onAtualizar = {
                                scope.launch {
                                    FinanceRepository.carregarHistoricoDashboard(periodo)
                                    runCatching { FinanceRepository.refreshSaldo() }
                                    vencimentos.carregar(forcar = true)
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                    if (erroSaldo != null && FinanceRepository.saldo == null) {
                        Text(
                            "Saldo: ${erroSaldo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cores.tinta3,
                        )
                    }
                }
            }
        }
        FfFab(
            "Lançamento",
            FfIcons.Mais,
            onNovoLancamento,
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(MargemTela),
            descricao = "Novo lançamento",
        )
    }
}

// Topo do Início: avatar, saudação, sincronização e sino.
@Composable
internal fun CabecalhoInicio(
    usuario: UserResponseDto,
    pendentes: Int,
    alertas: Int,
    onPendencias: () -> Unit,
    onAlertas: () -> Unit,
    subtitulo: String = nomeDoPerfil(usuario.perfil.nome),
) {
    val cores = FfTheme.cores
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = MargemTela, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FfAvatar(usuario.nome)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${saudacao()}, ${primeiroNome(usuario.nome)}",
                style = MaterialTheme.typography.titleLarge,
                color = cores.tinta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1)
        }
        IconeSincronizacao(pendentes, onPendencias)
        FfBotaoIcone(FfIcons.Sino, if (alertas > 0) "$alertas alertas" else "Alertas", onAlertas, selo = alertas)
    }
}

// Ícone discreto de sincronização (especificação): nuvem ok, enviando ou com fila.
@Composable
internal fun IconeSincronizacao(pendentes: Int, onClick: () -> Unit) {
    val cores = FfTheme.cores
    val (icone, descricao) = when {
        !Conectividade.online -> FfIcons.SemNuvem to "Sem conexão"
        ViagemRepository.enviando -> FfIcons.Enviando to "Sincronizando"
        pendentes > 0 -> FfIcons.Enviando to "$pendentes pendências de sincronização"
        else -> FfIcons.Sincronizado to "Tudo sincronizado"
    }
    FfBotaoIcone(
        icone,
        "$descricao. Ver pendências",
        onClick,
        selo = pendentes.takeIf { it > 0 },
        cor = if (!Conectividade.online || pendentes > 0) cores.destaqueTinta else cores.tinta3,
    )
}

// ---------------------------------------------------------------------------------------
// Cartão principal: resultado do período
// ---------------------------------------------------------------------------------------
@Composable
private fun CartaoResultado(periodo: String, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val kpis = FinanceRepository.kpisDashboard
    val carregando = FinanceRepository.carregandoDashboard && kpis == null
    FfHeroi(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Resultado do período", style = MaterialTheme.typography.bodyMedium, color = cores.sobreHeroi2, modifier = Modifier.weight(1f))
            kpis?.margemPercentual?.let { margem ->
                if (margem >= 0) FfSeloDestaque("Margem ${porcentagem(margem)}", icone = FfIcons.Alta)
                else FfSelo("Margem ${porcentagem(margem)}", Tom.HEROI, icone = FfIcons.Queda)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (carregando) {
            FfEsqueleto(Modifier.width(220.dp).height(40.dp), RoundedCornerShape(10.dp))
        } else {
            val resultado = kpis?.resultado ?: 0.0
            val mostrado = rememberValorAnimado(resultado)
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = "Resultado do período: ${if (resultado < 0) "negativo, " else ""}${reais(abs(resultado))}"
            }) {
                Text(
                    (if (resultado < 0) "−" else "") + "R$ ",
                    style = MaterialTheme.typography.titleLarge,
                    color = cores.sobreHeroi2,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Text(numeroBr(abs(mostrado)), style = FfTexto.heroi, color = cores.sobreHeroi, maxLines = 1)
            }
        }
        val inicio = dataDaApi(kpis?.inicio)
        val fim = dataDaApi(kpis?.fim)
        if (inicio != null && fim != null) {
            Text(
                "De ${dataBr(inicio)} a ${dataBr(fim)} · só o que foi pago",
                style = MaterialTheme.typography.bodySmall,
                color = cores.sobreHeroi2,
            )
        }
        // Linha do resultado acumulado mês a mês (a partir de três meses).
        val serie = remember(FinanceRepository.historicoDashboard) {
            var acumulado = 0.0
            FinanceRepository.historicoDashboard.map { acumulado += it.receita - it.despesa; acumulado }
        }
        if (serie.size >= 3 && (periodo == "6M" || periodo == "12M")) {
            Spacer(Modifier.height(12.dp))
            GraficoLinha(serie, Ambar.c500, Modifier.fillMaxWidth().height(52.dp), corFundoPonto = cores.heroi)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniValorHeroi("Entradas", kpis?.receitas, FfIcons.SetaSubindo, Modifier.weight(1f))
            MiniValorHeroi("Saídas", kpis?.despesas, FfIcons.SetaDescendo, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniValorHeroi(rotulo: String, valor: Double?, icone: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    val cores = FfTheme.cores
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(cores.heroiChip).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icone, null, tint = Ambar.c300, modifier = Modifier.size(18.dp))
        Column {
            Text(rotulo, style = MaterialTheme.typography.bodySmall, color = cores.sobreHeroi2)
            Text(valor?.let { reaisCurto(it) } ?: "—", style = FfTexto.valor, color = cores.sobreHeroi, maxLines = 1)
        }
    }
}

// Saldo atual (pago) e previsto (com os pendentes), como no Início antigo.
@Composable
private fun Saldos(modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val saldo = FinanceRepository.saldo
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FfIndicador(
            "Saldo em caixa",
            saldo?.let { reais(valorApi(it.saldoAtual)) } ?: "—",
            Modifier.weight(1f),
            icone = FfIcons.Carteira,
            tom = Tom.INFO,
            rodape = if (saldo != null) {
                { Text("A receber ${reaisCurto(valorApi(saldo.aReceber))}", style = MaterialTheme.typography.bodySmall, color = cores.entradaTinta) }
            } else null,
        )
        FfIndicador(
            "Saldo previsto",
            saldo?.let { reais(valorApi(it.saldoPrevisto)) } ?: "—",
            Modifier.weight(1f),
            icone = FfIcons.Ampulheta,
            tom = Tom.ALERTA,
            rodape = if (saldo != null) {
                { Text("A pagar ${reaisCurto(valorApi(saldo.aPagar))}", style = MaterialTheme.typography.bodySmall, color = cores.saidaTinta) }
            } else null,
        )
    }
}

// ---------------------------------------------------------------------------------------
// Atenção: caixa previsto negativo, alertas da frota e fila de sincronização
// ---------------------------------------------------------------------------------------
@Composable
private fun CartaoAtencao(
    pendentes: Int,
    onVerAlertas: () -> Unit,
    onPendencias: () -> Unit,
    onVerFrota: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val alertasFrota = remember(FrotaRepository.veiculos.toList()) { RegrasAlertas.gerar(FrotaRepository.veiculos.toList()) }
    val alertasCaixa = FinanceRepository.alertasSaldoDashboard
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FfSecao("Atenção", acao = if (alertasFrota.isNotEmpty()) "Ver todos" else null, onAcao = onVerAlertas)
        FfCartao(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
            var linhas = 0
            alertasCaixa.firstOrNull()?.let { a ->
                FfLinha(
                    titulo = "Caixa previsto negativo",
                    subtitulo = a.mensagem,
                    icone = FfIcons.Queda,
                    tom = Tom.SAIDA,
                    linhasSubtitulo = 2,
                    final = { FfSelo(reaisCurto(a.saldoProjetado), Tom.SAIDA) },
                )
                linhas++
            }
            alertasFrota.take(2).forEach { a ->
                if (linhas > 0) FfDivisor(inicio = 72.dp)
                FfLinha(
                    titulo = "${a.titulo} · ${a.placa}",
                    subtitulo = a.detalhe,
                    icone = if (a.titulo.startsWith("Manuten")) FfIcons.Manutencao else FfIcons.Documento,
                    tom = if (a.gravidade == GravidadeAlerta.VENCIDO) Tom.SAIDA else Tom.ALERTA,
                    onClick = onVerFrota ?: onVerAlertas,
                    final = {
                        FfSelo(
                            if (a.gravidade == GravidadeAlerta.VENCIDO) "Urgente" else "Em breve",
                            if (a.gravidade == GravidadeAlerta.VENCIDO) Tom.SAIDA else Tom.ALERTA,
                        )
                    },
                )
                linhas++
            }
            if (pendentes > 0) {
                if (linhas > 0) FfDivisor(inicio = 72.dp)
                FfLinha(
                    titulo = if (pendentes == 1) "1 registro aguardando envio" else "$pendentes registros aguardando envio",
                    subtitulo = "Vão sozinhos quando houver internet",
                    icone = FfIcons.Enviando,
                    tom = Tom.ALERTA,
                    onClick = onPendencias,
                    final = { Icon(FfIcons.ChevronDireita, null, tint = FfTheme.cores.tinta3) },
                )
                linhas++
            }
            if (linhas == 0) {
                FfLinha(
                    titulo = "Tudo em dia",
                    subtitulo = "Nenhum documento, manutenção ou caixa pedindo atenção",
                    icone = FfIcons.CheckCirculo,
                    tom = Tom.ENTRADA,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Fluxo de caixa: barras por mês (6 e 12 meses) ou proporção (7 e 30 dias)
// ---------------------------------------------------------------------------------------
@Composable
private fun CartaoFluxo(periodo: String, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val historico = FinanceRepository.historicoDashboard
    val porMes = periodo == "6M" || periodo == "12M"
    val pontos = remember(historico, periodo) { pontosPorMes(historico, periodo) }
    var selecionado by remember(periodo, pontos.size) { mutableIntStateOf(pontos.lastIndex) }

    FfCartao(modifier.fillMaxWidth()) {
        FfSecao(
            "Fluxo de caixa",
            subtitulo = if (porMes) "Por mês · toque num mês para ver" else "Entradas e saídas pagas no período",
        )
        Spacer(Modifier.height(12.dp))
        when {
            FinanceRepository.carregandoDashboard && historico.isEmpty() -> {
                FfEsqueleto(Modifier.fillMaxWidth().height(170.dp), RoundedCornerShape(14.dp))
            }
            pontos.all { it.entradas == 0.0 && it.saidas == 0.0 } -> {
                Text(
                    "Nenhum lançamento pago neste período. Os lançamentos marcados como pagos aparecem aqui.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cores.tinta2,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
            porMes -> {
                val ponto = pontos.getOrNull(selecionado)
                if (ponto != null) {
                    AnimatedContent(
                        targetState = ponto,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                        label = "mes",
                    ) { p ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cores.superficie2).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Resultado · ${p.descricao}", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                                val res = p.entradas - p.saidas
                                Text(
                                    (if (res < 0) "− " else "") + reais(abs(res)),
                                    style = FfTexto.numero.copy(fontSize = 20.sp),
                                    color = if (res < 0) cores.saidaTinta else cores.tinta,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("+ ${reaisCurto(p.entradas)}", style = FfTexto.valor.copy(fontSize = 13.sp), color = cores.entradaTinta)
                                Text("− ${reaisCurto(p.saidas)}", style = FfTexto.valor.copy(fontSize = 13.sp), color = cores.tinta2)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                GraficoFluxo(
                    pontos = pontos,
                    selecionado = selecionado,
                    onSelecionar = { selecionado = it },
                    larguraBarra = if (pontos.size > 6) 8.dp else 12.dp,
                )
            }
            else -> {
                val entradas = FinanceRepository.kpisDashboard?.receitas ?: pontos.sumOf { it.entradas }
                val saidas = FinanceRepository.kpisDashboard?.despesas ?: pontos.sumOf { it.saidas }
                BarraProporcao(
                    listOf(entradas.toFloat() to cores.serieEntrada, saidas.toFloat() to cores.serieSaida),
                    altura = 16.dp,
                )
                Spacer(Modifier.height(12.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("Entradas", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                        Text(reais(entradas), style = FfTexto.valor, color = cores.entradaTinta)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Saídas", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                        Text(reais(saidas), style = FfTexto.valor, color = cores.tinta)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FfLegenda(cores.serieEntrada, "Entradas")
            FfLegenda(cores.serieSaida, "Saídas")
        }
    }
}

// Os meses do período, inclusive os que não tiveram lançamento (barra zerada).
private fun pontosPorMes(historico: List<com.fleetflow.mobile.data.MovimentacaoMensal>, periodo: String): List<PontoFluxo> {
    val hoje = LocalDate.now()
    val inicio = when (periodo) {
        "7D" -> hoje.minusDays(6)
        "30D" -> hoje.minusDays(29)
        "6M" -> hoje.minusMonths(5).withDayOfMonth(1)
        else -> hoje.minusMonths(11).withDayOfMonth(1)
    }
    val porChave = historico.associateBy { it.mesAbreviado.take(7) }
    val meses = mutableListOf<YearMonth>()
    var m = YearMonth.from(inicio)
    while (!m.isAfter(YearMonth.from(hoje))) { meses += m; m = m.plusMonths(1) }
    val variosAnos = meses.map { it.year }.distinct().size > 1
    return meses.map { ym ->
        val item = porChave[ym.toString()]
        val data = ym.atDay(1)
        PontoFluxo(
            rotulo = mesCurto(data) + if (variosAnos && ym.monthValue == 1) "/${ym.year % 100}" else "",
            entradas = item?.receita ?: 0.0,
            saidas = item?.despesa ?: 0.0,
            descricao = "${nomeMes(data)} de ${ym.year}",
        )
    }
}

// ---------------------------------------------------------------------------------------
// Saídas por categoria (rosca)
// ---------------------------------------------------------------------------------------
@Composable
private fun CartaoCategorias(modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val categorias = FinanceRepository.despesasCategoriaDashboard
    val total = categorias.sumOf { it.valor }
    FfCartao(modifier.fillMaxWidth()) {
        FfSecao("Saídas por categoria", subtitulo = if (total > 0) "Total pago ${reais(total)}" else null)
        Spacer(Modifier.height(14.dp))
        if (categorias.isEmpty()) {
            if (FinanceRepository.carregandoDashboard) {
                FfEsqueleto(Modifier.fillMaxWidth().height(128.dp), RoundedCornerShape(14.dp))
            } else {
                Text("Sem saídas pagas no período.", style = MaterialTheme.typography.bodyMedium, color = cores.tinta2)
            }
            return@FfCartao
        }
        val ordenadas = categorias.sortedByDescending { it.valor }
        val principais = ordenadas.take(5)
        val outros = ordenadas.drop(5).sumOf { it.valor }
        val fatias = principais.mapIndexed { i, c -> Fatia(c.categoria, c.valor, cores.categorias[i % cores.categorias.size]) } +
            (if (outros > 0) listOf(Fatia("Outros", outros, cores.linha2)) else emptyList())
        val maior = principais.first()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            GraficoRosca(fatias, tamanho = 128.dp, espessura = 18.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(porcentagem(maior.percentual), style = FfTexto.numero, color = cores.tinta)
                    Text(
                        maior.categoria.lowercase(),
                        style = MaterialTheme.typography.bodySmall,
                        color = cores.tinta3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 84.dp),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fatias.forEach { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(f.cor))
                        Spacer(Modifier.width(8.dp))
                        Text(f.rotulo, style = MaterialTheme.typography.bodyMedium, color = cores.tinta2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            porcentagem(if (total > 0) f.valor * 100 / total else 0.0),
                            style = FfTexto.valor.copy(fontSize = 13.sp),
                            color = cores.tinta,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Ranking de veículos (mais rentáveis / maiores despesas)
// ---------------------------------------------------------------------------------------
@Composable
private fun CartaoRanking(modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val rankings = FinanceRepository.rankingsDashboard
    var aba by rememberSaveable { mutableIntStateOf(0) }
    FfCartao(modifier.fillMaxWidth()) {
        FfSecao("Veículos", subtitulo = "Resultado por placa no período")
        Spacer(Modifier.height(12.dp))
        FfSegmentado(listOf("Mais rentáveis", "Maiores despesas"), aba, { aba = it })
        Spacer(Modifier.height(8.dp))
        val lista = (if (aba == 0) rankings?.maisRentaveis else rankings?.maioresDespesas).orEmpty().take(3)
        if (lista.isEmpty()) {
            Text(
                if (FinanceRepository.carregandoDashboard) "Carregando..." else "Sem lançamentos ligados a veículos no período.",
                style = MaterialTheme.typography.bodyMedium,
                color = cores.tinta2,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            lista.forEachIndexed { i, v ->
                if (i > 0) FfDivisor()
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(if (i == 0) cores.destaqueSuave else cores.afundado),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${i + 1}", style = FfTexto.valor.copy(fontSize = 13.sp), color = if (i == 0) cores.destaqueTinta else cores.tinta2)
                    }
                    FfPlaca(v.placa, tamanho = TamanhoPlaca.PEQUENA)
                    Column(Modifier.weight(1f)) {
                        Text("Entradas ${reaisCurto(v.receitas)}", style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1)
                        Text("Saídas ${reaisCurto(v.despesas)}", style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1)
                    }
                    if (aba == 0) FfValor(v.resultado, v.resultado >= 0)
                    else Text(reais(v.despesas), style = FfTexto.valor, color = cores.tinta)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Próximos vencimentos (contas pendentes dos próximos 15 dias e as atrasadas)
// ---------------------------------------------------------------------------------------
@Composable
private fun CartaoVencimentos(estado: EstadoPainel<List<MovDto>>, onVerTudo: () -> Unit, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FfSecao("Próximos vencimentos", subtitulo = "Pendentes dos próximos 15 dias", acao = "Ver tudo", onAcao = onVerTudo)
        FfCartao(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
            when (estado) {
                is EstadoPainel.Carregando -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { FfEsqueleto(Modifier.fillMaxWidth().height(44.dp), RoundedCornerShape(12.dp)) }
                }
                is EstadoPainel.Erro -> FfLinha(
                    titulo = "Não foi possível carregar",
                    subtitulo = estado.falha.mensagem,
                    icone = if (estado.falha.semConexao) FfIcons.SemSinal else FfIcons.AlertaCirculo,
                    tom = Tom.ALERTA,
                )
                is EstadoPainel.Dados -> {
                    val lista = estado.valor.take(4)
                    if (lista.isEmpty()) {
                        FfLinha(
                            titulo = "Nada vencendo",
                            subtitulo = "Nenhuma conta pendente para os próximos 15 dias",
                            icone = FfIcons.CalendarioCheck,
                            tom = Tom.ENTRADA,
                        )
                    }
                    lista.forEachIndexed { i, m ->
                        if (i > 0) FfDivisor(inicio = 72.dp)
                        val entrada = m.categoria.tipo == "Entrada"
                        val venc = dataDaApi(m.dataVencimento)
                        val dias = venc?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
                        FfLinha(
                            titulo = m.descricao,
                            subtitulo = "${m.formaPagamento.nome} · ${if (entrada) "recebe" else "vence"} ${venc?.let { diaMes(it) } ?: "—"}",
                            icone = if (entrada) FfIcons.SetaSubindo else FfIcons.SetaDescendo,
                            tom = if (entrada) Tom.ENTRADA else Tom.NEUTRO,
                            onClick = onVerTudo,
                            final = {
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FfValor(valorApi(m.valor), entrada)
                                    when {
                                        dias == null -> Unit
                                        dias < 0 -> FfSelo("Atrasada", Tom.SAIDA)
                                        dias == 0L -> FfSelo("Hoje", Tom.ALERTA)
                                        dias <= 3 -> FfSelo("Em $dias ${if (dias == 1L) "dia" else "dias"}", Tom.ALERTA)
                                        else -> FfSelo("Em $dias dias", Tom.NEUTRO)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Previsão de caixa (12 meses)
// ---------------------------------------------------------------------------------------
@Composable
private fun CartaoPrevisao(modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val previsao = FinanceRepository.previsaoDashboard ?: return
    val meses = previsao.previsao
    if (meses.isEmpty()) return
    val ultimo = meses.last()
    val menor = meses.minBy { it.saldoProjetado }
    FfCartao(modifier.fillMaxWidth()) {
        FfSecao("Previsão de caixa", subtitulo = "Saldo projetado com os lançamentos pendentes")
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Em ${meses.size} meses", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                Text(
                    (if (ultimo.saldoProjetado < 0) "− " else "") + reais(abs(ultimo.saldoProjetado)),
                    style = FfTexto.numero,
                    color = if (ultimo.saldoProjetado < 0) cores.saidaTinta else cores.tinta,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Menor saldo", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                Text(
                    (if (menor.saldoProjetado < 0) "− " else "") + reaisCurto(abs(menor.saldoProjetado)),
                    style = FfTexto.valor,
                    color = if (menor.saldoProjetado < 0) cores.saidaTinta else cores.tinta2,
                )
            }
        }
        if (meses.size >= 2) {
            Spacer(Modifier.height(12.dp))
            GraficoLinha(
                meses.map { it.saldoProjetado },
                if (menor.saldoProjetado < 0) cores.saida else cores.primaria,
                Modifier.fillMaxWidth().height(64.dp),
                corFundoPonto = cores.superficie,
            )
        }
    }
}
