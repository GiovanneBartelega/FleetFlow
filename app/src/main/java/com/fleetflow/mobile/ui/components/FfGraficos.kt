package com.fleetflow.mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fleetflow.mobile.ui.theme.FfMovimento
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

// Gráficos do FleetFlow, desenhados em Canvas (sem biblioteca nova).
// Entradas em marinho e saídas em âmbar: as duas cores se distinguem também pelo claro/escuro.

data class PontoFluxo(val rotulo: String, val entradas: Double, val saidas: Double, val descricao: String = rotulo)
data class Fatia(val rotulo: String, val valor: Double, val cor: Color)

// Teto "redondo" do eixo: 186.400 -> 200.000; 9.840 -> 10.000.
fun tetoEixo(maior: Double): Double {
    if (maior <= 0) return 1.0
    val ordem = 10.0.pow(kotlin.math.floor(log10(maior)))
    val fator = maior / ordem
    val passo = when {
        fator <= 1 -> 1.0
        fator <= 2 -> 2.0
        fator <= 2.5 -> 2.5
        fator <= 5 -> 5.0
        else -> 10.0
    }
    return passo * ordem
}

fun rotuloEixo(valor: Double): String = when {
    valor >= 1_000_000 -> numeroBr(valor / 1_000_000, if (valor % 1_000_000 == 0.0) 0 else 1) + " mi"
    valor >= 1_000 -> numeroBr(valor / 1_000, if (valor % 1_000 == 0.0) 0 else 1) + " mil"
    else -> numeroBr(valor, 0)
}

// Barras de entradas x saídas por período. Tocar num grupo seleciona (o resumo acima mostra).
@Composable
fun GraficoFluxo(
    pontos: List<PontoFluxo>,
    selecionado: Int?,
    onSelecionar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    alturaBarras: Dp = 140.dp,
    larguraBarra: Dp = 12.dp,
) {
    val cores = FfTheme.cores
    val teto = tetoEixo(pontos.maxOfOrNull { max(it.entradas, it.saidas) } ?: 0.0)
    val reduzir = FfTheme.reduzirAnimacoes
    // Crescimento inicial das barras (uma vez), depois as alturas acompanham os dados.
    val entrada = remember { Animatable(if (reduzir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduzir) entrada.animateTo(1f, tween(560, easing = FfMovimento.desacelerar))
    }
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(alturaBarras + 26.dp)) {
            // Linhas de referência e rótulos do eixo (0, metade, teto).
            Canvas(Modifier.fillMaxWidth().height(alturaBarras).padding(start = 44.dp)) {
                listOf(0f, 0.5f, 1f).forEach { f ->
                    val y = size.height * (1f - f)
                    drawLine(cores.linha, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
            }
            listOf(1f to teto, 0.5f to teto / 2, 0f to 0.0).forEach { (f, v) ->
                Text(
                    rotuloEixo(v),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = cores.tinta3,
                    modifier = Modifier
                        .width(40.dp)
                        .offset(y = alturaBarras * (1f - f) - 8.dp),
                    maxLines = 1,
                )
            }
            Row(
                Modifier.fillMaxSize().padding(start = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                pontos.forEachIndexed { i, p ->
                    val ativo = i == selecionado
                    val fundo = if (ativo) cores.superficie2 else Color.Transparent
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(fundo)
                            .selectable(selected = ativo, onClick = { onSelecionar(i) }, role = Role.Tab)
                            .clearAndSetSemantics {
                                contentDescription = "${p.descricao}: entradas ${reaisCurto(p.entradas)}, saídas ${reaisCurto(p.saidas)}"
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            Modifier.height(alturaBarras),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BarraAnimada((p.entradas / teto).toFloat(), cores.serieEntrada, larguraBarra, alturaBarras, entrada.value, i)
                            BarraAnimada((p.saidas / teto).toFloat(), cores.serieSaida, larguraBarra, alturaBarras, entrada.value, i)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            p.rotulo,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (ativo) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (ativo) cores.tinta else cores.tinta3,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarraAnimada(fracao: Float, cor: Color, largura: Dp, alturaMax: Dp, entrada: Float, indice: Int) {
    val alvo by animateFloatAsState(
        fracao.coerceIn(0f, 1f),
        tween(if (FfTheme.reduzirAnimacoes) 0 else 420, easing = FfMovimento.desacelerar),
        label = "barra",
    )
    // Cada barra começa um pouco depois da anterior (escada de 50 ms no primeiro desenho).
    val atraso = (indice * 0.08f).coerceAtMost(0.5f)
    val crescimento = ((entrada - atraso) / (1f - atraso)).coerceIn(0f, 1f)
    Box(
        Modifier
            .width(largura)
            .height((alturaMax * alvo).coerceAtLeast(if (fracao > 0f) 2.dp else 0.dp))
            .graphicsLayer {
                scaleY = crescimento
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
            .background(cor),
    )
}

// Rosca de participação (saídas por categoria). Desenha-se uma vez ao aparecer.
@Composable
fun GraficoRosca(
    fatias: List<Fatia>,
    modifier: Modifier = Modifier,
    tamanho: Dp = 128.dp,
    espessura: Dp = 16.dp,
    centro: @Composable () -> Unit = {},
) {
    val cores = FfTheme.cores
    val total = fatias.sumOf { it.valor }.takeIf { it > 0 } ?: 1.0
    val reduzir = FfTheme.reduzirAnimacoes
    val progresso = remember { Animatable(if (reduzir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduzir) {
            delay(120)
            progresso.animateTo(1f, tween(900, easing = FfMovimento.desacelerar))
        }
    }
    Box(modifier.size(tamanho), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val traco = espessura.toPx()
            val arcoSize = Size(size.width - traco, size.height - traco)
            val topLeft = Offset(traco / 2, traco / 2)
            drawArc(cores.afundado, 0f, 360f, false, topLeft, arcoSize, style = Stroke(traco))
            var inicio = -90f
            val varredura = 360f * progresso.value
            fatias.forEach { f ->
                val angulo = (f.valor / total * 360.0).toFloat()
                val visivel = (minOf(inicio + angulo, -90f + varredura) - inicio).coerceAtLeast(0f)
                val folga = if (fatias.size > 1) 1.2f else 0f
                if (visivel > folga * 2) {
                    drawArc(f.cor, inicio + folga, visivel - folga * 2, false, topLeft, arcoSize, style = Stroke(traco, cap = StrokeCap.Butt))
                }
                inicio += angulo
            }
        }
        centro()
    }
}

// Linha suave com área preenchida, revelada da esquerda para a direita.
@Composable
fun GraficoLinha(
    valores: List<Double>,
    cor: Color,
    modifier: Modifier = Modifier,
    preencher: Boolean = true,
    corFundoPonto: Color = FfTheme.cores.heroi,
) {
    val reduzir = FfTheme.reduzirAnimacoes
    val revelar = remember { Animatable(if (reduzir) 1f else 0f) }
    LaunchedEffect(valores) {
        if (!reduzir) {
            revelar.snapTo(0f)
            revelar.animateTo(1f, tween(1000, easing = FfMovimento.desacelerar))
        }
    }
    Canvas(
        modifier.drawWithContent {
            clipRect(right = size.width * revelar.value + 8.dp.toPx()) { this@drawWithContent.drawContent() }
        },
    ) {
        if (valores.size < 2) return@Canvas
        val menor = valores.min()
        val maior = valores.max()
        val faixa = (maior - menor).takeIf { it > 0 } ?: 1.0
        val margemV = 8.dp.toPx()
        val pontos = valores.mapIndexed { i, v ->
            Offset(
                x = 4.dp.toPx() + (size.width - 8.dp.toPx()) * i / (valores.size - 1),
                y = size.height - margemV - ((v - menor) / faixa).toFloat() * (size.height - margemV * 2.5f),
            )
        }
        val linha = Path().apply {
            moveTo(pontos[0].x, pontos[0].y)
            for (i in 0 until pontos.size - 1) {
                val p0 = pontos[(i - 1).coerceAtLeast(0)]
                val p1 = pontos[i]
                val p2 = pontos[i + 1]
                val p3 = pontos[(i + 2).coerceAtMost(pontos.size - 1)]
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                    p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                    p2.x, p2.y,
                )
            }
        }
        if (preencher) {
            val area = Path().apply {
                addPath(linha)
                lineTo(pontos.last().x, size.height)
                lineTo(pontos.first().x, size.height)
                close()
            }
            drawPath(area, cor.copy(alpha = 0.16f))
        }
        drawPath(linha, cor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(corFundoPonto, 6.5.dp.toPx(), pontos.last())
        drawCircle(cor, 4.5.dp.toPx(), pontos.last())
    }
}

// Barra horizontal dividida em partes (situação da frota, entradas x saídas).
@Composable
fun BarraProporcao(partes: List<Pair<Float, Color>>, modifier: Modifier = Modifier, altura: Dp = 12.dp) {
    val total = partes.sumOf { it.first.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
    val reduzir = FfTheme.reduzirAnimacoes
    val crescer = remember { Animatable(if (reduzir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduzir) crescer.animateTo(1f, tween(700, easing = FfMovimento.desacelerar))
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(altura)
            .graphicsLayer { scaleX = crescer.value; transformOrigin = TransformOrigin(0f, 0.5f) },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val visiveis = partes.filter { it.first > 0f }
        visiveis.forEachIndexed { i, (valor, cor) ->
            val forma = RoundedCornerShape(
                topStart = if (i == 0) altura / 2 else 2.dp, bottomStart = if (i == 0) altura / 2 else 2.dp,
                topEnd = if (i == visiveis.lastIndex) altura / 2 else 2.dp, bottomEnd = if (i == visiveis.lastIndex) altura / 2 else 2.dp,
            )
            Box(Modifier.weight(valor / total).fillMaxHeight().clip(forma).background(cor))
        }
    }
}

// Anel de progresso (revisão do veículo).
@Composable
fun AnelProgresso(progresso: Float, cor: Color, modifier: Modifier = Modifier, tamanho: Dp = 84.dp, espessura: Dp = 9.dp, centro: @Composable () -> Unit = {}) {
    val cores = FfTheme.cores
    val animado by animateFloatAsState(
        progresso.coerceIn(0f, 1f),
        tween(if (FfTheme.reduzirAnimacoes) 0 else 900, easing = FfMovimento.desacelerar),
        label = "anel",
    )
    Box(modifier.size(tamanho).semantics { contentDescription = "${(progresso * 100).toInt()}%" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val traco = espessura.toPx()
            val s = Size(size.width - traco, size.height - traco)
            val tl = Offset(traco / 2, traco / 2)
            drawArc(cores.afundado, 0f, 360f, false, tl, s, style = Stroke(traco))
            drawArc(cor, -90f, 360f * animado, false, tl, s, style = Stroke(traco, cap = StrokeCap.Round))
        }
        centro()
    }
}

// Quantas casas para mostrar porcentagem: 46 -> "46%"; 0,4 -> "0,4%".
fun porcentagem(valor: Double): String =
    if (valor >= 10 || valor == 0.0) "${numeroBr(valor, 0)}%" else "${numeroBr(valor, 1)}%"

// Garante pelo menos 1 para dividir (gráficos sem dados).
fun maximoSeguro(valores: List<Double>): Double = max(1.0, ceil(valores.maxOrNull() ?: 1.0))
