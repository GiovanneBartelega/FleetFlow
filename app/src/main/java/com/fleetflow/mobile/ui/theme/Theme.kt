package com.fleetflow.mobile.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Escolha do usuário em Mais › Aparência. "Sistema" segue o tema do celular.
enum class TemaApp { SISTEMA, CLARO, ESCURO }

// "Reduzir animações" do app (o "Remover animações" do Android já vale para o Compose).
val LocalReduzirAnimacoes = staticCompositionLocalOf { false }

// Acesso curto às cores e estilos do FleetFlow dentro das telas: FfTheme.cores.primaria.
object FfTheme {
    val cores: FfCores
        @Composable @ReadOnlyComposable get() = LocalFfCores.current
    val reduzirAnimacoes: Boolean
        @Composable @ReadOnlyComposable get() = LocalReduzirAnimacoes.current
}

// Curvas de movimento: entradas desaceleram (chegam suaves), trocas usam a curva padrão.
object FfMovimento {
    val desacelerar = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val padrao = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val RAPIDO = 120
    const val CURTO = 200
    const val MEDIO = 380
    const val NUMERO = 650
}

val FfFormas = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun esquemaMaterial(c: FfCores): ColorScheme {
    val base = if (c.claro) lightColorScheme() else darkColorScheme()
    return base.copy(
        primary = c.primaria,
        onPrimary = c.sobrePrimaria,
        primaryContainer = c.primariaSuave,
        onPrimaryContainer = c.primariaTinta,
        inversePrimary = Marinho.c300,
        secondary = c.destaque,
        onSecondary = c.sobreDestaque,
        secondaryContainer = c.destaqueSuave,
        onSecondaryContainer = c.destaqueTinta,
        tertiary = c.entrada,
        onTertiary = Color.White,
        tertiaryContainer = c.entradaSuave,
        onTertiaryContainer = c.entradaTinta,
        error = c.saidaTinta,
        onError = if (c.claro) Color.White else Marinho.c900,
        errorContainer = c.saidaSuave,
        onErrorContainer = c.saidaTinta,
        background = c.fundo,
        onBackground = c.tinta,
        surface = c.superficie,
        onSurface = c.tinta,
        surfaceVariant = c.afundado,
        onSurfaceVariant = c.tinta2,
        surfaceTint = c.superficie,
        inverseSurface = c.tinta,
        inverseOnSurface = c.fundo,
        outline = c.linha2,
        outlineVariant = c.linha,
        surfaceBright = c.superficie,
        surfaceDim = c.afundado,
        surfaceContainerLowest = c.superficie,
        surfaceContainerLow = c.superficie2,
        surfaceContainer = c.superficie,
        surfaceContainerHigh = c.superficie,
        surfaceContainerHighest = c.superficie,
    )
}

@Composable
fun FleetFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduzirAnimacoes: Boolean = false,
    content: @Composable () -> Unit,
) {
    val cores = if (darkTheme) CoresEscuras else CoresClaras
    CompositionLocalProvider(
        LocalFfCores provides cores,
        LocalReduzirAnimacoes provides reduzirAnimacoes,
    ) {
        MaterialTheme(
            colorScheme = esquemaMaterial(cores),
            typography = Typography,
            shapes = FfFormas,
            content = content,
        )
    }
}
