package com.fleetflow.mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.ui.theme.FfCores
import com.fleetflow.mobile.ui.theme.FfMovimento
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

// ---------------------------------------------------------------------------------------
// Tons: a mesma família de cor em selos, bolhas de ícone e avisos.
// ---------------------------------------------------------------------------------------
enum class Tom { NEUTRO, INFO, ENTRADA, SAIDA, ALERTA, HEROI }

@Composable
@ReadOnlyComposable
fun Tom.fundo(): Color = FfTheme.cores.let { c ->
    when (this) {
        Tom.NEUTRO -> c.afundado
        Tom.INFO -> c.infoSuave
        Tom.ENTRADA -> c.entradaSuave
        Tom.SAIDA -> c.saidaSuave
        Tom.ALERTA -> c.destaqueSuave
        Tom.HEROI -> c.heroiChip
    }
}

@Composable
@ReadOnlyComposable
fun Tom.tinta(): Color = FfTheme.cores.let { c ->
    when (this) {
        Tom.NEUTRO -> c.tinta2
        Tom.INFO -> c.infoTinta
        Tom.ENTRADA -> c.entradaTinta
        Tom.SAIDA -> c.saidaTinta
        Tom.ALERTA -> c.destaqueTinta
        Tom.HEROI -> c.sobreHeroi
    }
}

// ---------------------------------------------------------------------------------------
// Largura da janela: celular em pé, celular deitado / tablet pequeno, tablet deitado.
// ---------------------------------------------------------------------------------------
enum class Largura { COMPACTA, MEDIA, EXPANDIDA }

@Composable
@ReadOnlyComposable
fun larguraJanela(): Largura {
    val dp = LocalConfiguration.current.screenWidthDp
    return when {
        dp >= 840 -> Largura.EXPANDIDA
        dp >= 600 -> Largura.MEDIA
        else -> Largura.COMPACTA
    }
}

// ---------------------------------------------------------------------------------------
// Superfície de cartão: sombra leve no claro, contorno fino no escuro.
// ---------------------------------------------------------------------------------------
fun Modifier.ffSuperficie(cores: FfCores, forma: Shape, cor: Color = cores.superficie): Modifier =
    if (cores.claro) {
        this
            .shadow(elevation = 2.dp, shape = forma, ambientColor = Color(0x140F1E33), spotColor = Color(0x1F0F1E33))
            .clip(forma)
            .background(cor)
    } else {
        this
            .clip(forma)
            .background(cor)
            .border(1.dp, cores.linha, forma)
    }

// ---------------------------------------------------------------------------------------
// Movimento
// ---------------------------------------------------------------------------------------

// Cartões entram subindo 10 dp e aparecendo; cada um 40 ms depois do anterior.
// Só transformação e opacidade (barato para a GPU). Desligado em "Reduzir animações".
fun Modifier.ffEntrada(indice: Int = 0): Modifier = composed {
    val reduzir = FfTheme.reduzirAnimacoes
    val progresso = remember { Animatable(if (reduzir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduzir && progresso.value < 1f) {
            delay(indice.coerceIn(0, 8) * 40L)
            progresso.animateTo(1f, tween(FfMovimento.MEDIO, easing = FfMovimento.desacelerar))
        }
    }
    graphicsLayer {
        alpha = progresso.value
        translationY = (1f - progresso.value) * 10.dp.toPx()
    }
}

// Número que conta até o valor novo (650 ms). Termina sempre no valor exato.
@Composable
fun rememberValorAnimado(alvo: Double): Double {
    val reduzir = FfTheme.reduzirAnimacoes
    var mostrado by remember { mutableDoubleStateOf(if (reduzir) alvo else 0.0) }
    LaunchedEffect(alvo, reduzir) {
        if (reduzir) {
            mostrado = alvo
            return@LaunchedEffect
        }
        val inicio = mostrado
        val progresso = Animatable(0f)
        progresso.animateTo(1f, tween(FfMovimento.NUMERO, easing = FfMovimento.desacelerar)) {
            mostrado = inicio + (alvo - inicio) * value
        }
        mostrado = alvo
    }
    return mostrado
}

// Brilho que passa por cima dos blocos de carregamento (1,3 s em loop).
@Composable
fun Modifier.ffBrilho(forma: Shape): Modifier {
    val cores = FfTheme.cores
    val base = cores.afundado
    val luz = cores.superficie2
    val transicao = rememberInfiniteTransition(label = "brilho")
    val deslocamento by transicao.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "deslocamento",
    )
    return this
        .clip(forma)
        .background(base)
        .then(
            if (FfTheme.reduzirAnimacoes) Modifier else Modifier.background(
                Brush.linearGradient(
                    colors = listOf(Color.Transparent, luz.copy(alpha = 0.9f), Color.Transparent),
                    start = Offset(deslocamento * 600f, 0f),
                    end = Offset(deslocamento * 600f + 400f, 0f),
                ),
            ),
        )
}

@Composable
fun FfEsqueleto(modifier: Modifier, forma: Shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
    Box(modifier.ffBrilho(forma))
}

// ---------------------------------------------------------------------------------------
// Dinheiro e números em pt-BR
// ---------------------------------------------------------------------------------------
private val localeBr = Locale.forLanguageTag("pt-BR")

// 48320.5 -> "R$ 48.320,50"
fun reais(valor: Double): String = "R$ " + numeroBr(valor, 2)

// 48320.5 -> "48.320,50" (sem o R$, para o número grande do cartão principal)
fun numeroBr(valor: Double, casas: Int = 2): String {
    val f = NumberFormat.getNumberInstance(localeBr)
    f.minimumFractionDigits = casas
    f.maximumFractionDigits = casas
    return f.format(valor)
}

// 186400.0 -> "R$ 186,4 mil"; 2018300.0 -> "R$ 2,02 mi"
fun reaisCurto(valor: Double): String {
    val abs = kotlin.math.abs(valor)
    val sinal = if (valor < 0) "−" else ""
    return when {
        abs >= 1_000_000 -> "${sinal}R$ ${numeroBr(abs / 1_000_000, 2)} mi"
        abs >= 1_000 -> "${sinal}R$ ${numeroBr(abs / 1_000, 1)} mil"
        else -> "${sinal}R$ ${numeroBr(abs, 0)}"
    }
}

// "1234.5" (texto da API) -> 1234.5
fun valorApi(texto: String?): Double = texto?.replace(',', '.')?.toDoubleOrNull() ?: 0.0

// Iniciais para o avatar: "Ana Ribeiro" -> "AR"
fun iniciais(nome: String): String = nome.trim().split(" ").filter { it.isNotBlank() }
    .take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "?" }

// Distância visual padrão das telas.
val MargemTela: Dp = 16.dp
