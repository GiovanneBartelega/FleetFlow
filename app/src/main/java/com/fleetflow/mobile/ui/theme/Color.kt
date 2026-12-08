package com.fleetflow.mobile.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// FleetFlow 2.0 — "Rota e Fluxo".
// As cores saem da logo: o marinho do fundo e o âmbar do F. As telas pegam as cores de
// FfTheme.cores (claro ou escuro), nunca de uma constante fixa, para o tema escuro funcionar
// em todo o app.

// Escalas da marca (iguais nos dois temas).
object Marinho {
    val c900 = Color(0xFF061E36)
    val c800 = Color(0xFF082B4C)
    val c700 = Color(0xFF0A365E)   // fundo da logo: cor principal
    val c600 = Color(0xFF12487C)
    val c500 = Color(0xFF1D5FA0)
    val c400 = Color(0xFF4A86C8)
    val c300 = Color(0xFF8DBBEE)
    val c200 = Color(0xFFC9DCF1)
    val c100 = Color(0xFFEAF2FB)
}

object Ambar {
    val c700 = Color(0xFFA65A04)   // âmbar para texto (contraste AA no claro)
    val c500 = Color(0xFFF59E28)   // o F da logo: ação principal e destaque
    val c300 = Color(0xFFF8C77A)
    val c100 = Color(0xFFFFF3E0)
}

@Immutable
data class FfCores(
    val claro: Boolean,
    // Fundos
    val fundo: Color,
    val superficie: Color,
    val superficie2: Color,
    val afundado: Color,
    val linha: Color,
    val linha2: Color,
    // Texto
    val tinta: Color,
    val tinta2: Color,
    val tinta3: Color,
    // Marca
    val primaria: Color,
    val sobrePrimaria: Color,
    val primariaSuave: Color,
    val primariaTinta: Color,
    val destaque: Color,
    val sobreDestaque: Color,
    val destaqueSuave: Color,
    val destaqueTinta: Color,
    // Entradas, saídas e avisos
    val entrada: Color,
    val entradaTinta: Color,
    val entradaSuave: Color,
    val saida: Color,
    val saidaTinta: Color,
    val saidaSuave: Color,
    val infoSuave: Color,
    val infoTinta: Color,
    // Cartão principal (herói)
    val heroi: Color,
    val heroiLinha: Color,
    val sobreHeroi: Color,
    val sobreHeroi2: Color,
    val heroiChip: Color,
    // Gráficos: entradas em marinho e saídas em âmbar (diferem também para daltônicos)
    val serieEntrada: Color,
    val serieSaida: Color,
    val categorias: List<Color>,
)

val CoresClaras = FfCores(
    claro = true,
    fundo = Color(0xFFF2F5F9),
    superficie = Color(0xFFFFFFFF),
    superficie2 = Color(0xFFF7F9FC),
    afundado = Color(0xFFE9EEF4),
    linha = Color(0xFFE3E8EF),
    linha2 = Color(0xFFD3DBE6),
    tinta = Color(0xFF0F1E33),
    tinta2 = Color(0xFF4B5A70),
    tinta3 = Color(0xFF5B6B82),
    primaria = Marinho.c700,
    sobrePrimaria = Color.White,
    primariaSuave = Marinho.c100,
    primariaTinta = Marinho.c700,
    destaque = Ambar.c500,
    sobreDestaque = Marinho.c900,
    destaqueSuave = Ambar.c100,
    destaqueTinta = Ambar.c700,
    entrada = Color(0xFF12946B),
    entradaTinta = Color(0xFF0B6E50),
    entradaSuave = Color(0xFFE2F5EC),
    saida = Color(0xFFD64545),
    saidaTinta = Color(0xFFB42318),
    saidaSuave = Color(0xFFFDECEC),
    infoSuave = Marinho.c100,
    infoTinta = Marinho.c600,
    heroi = Marinho.c700,
    heroiLinha = Color.White.copy(alpha = 0.13f),
    sobreHeroi = Color.White,
    sobreHeroi2 = Marinho.c200,
    heroiChip = Color.White.copy(alpha = 0.12f),
    serieEntrada = Marinho.c600,
    serieSaida = Ambar.c500,
    categorias = listOf(
        Ambar.c500, Marinho.c700, Marinho.c400, Ambar.c300,
        Color(0xFF9DB5D1), Color(0xFFC7D0DC), Color(0xFF5B6B82), Color(0xFFE58B0F),
    ),
)

val CoresEscuras = FfCores(
    claro = false,
    fundo = Color(0xFF0A1420),
    superficie = Color(0xFF111E2F),
    superficie2 = Color(0xFF16263A),
    afundado = Color(0xFF0D1826),
    linha = Color(0xFF1F3249),
    linha2 = Color(0xFF2A4160),
    tinta = Color(0xFFE8EEF6),
    tinta2 = Color(0xFFA3B3C8),
    tinta3 = Color(0xFF8496AE),
    primaria = Marinho.c300,
    sobrePrimaria = Marinho.c900,
    primariaSuave = Color(0xFF17324F),
    primariaTinta = Color(0xFFA9CDF3),
    destaque = Ambar.c500,
    sobreDestaque = Marinho.c900,
    destaqueSuave = Color(0xFF3A2A12),
    destaqueTinta = Color(0xFFF7B65A),
    entrada = Color(0xFF2FB487),
    entradaTinta = Color(0xFF5CD3A3),
    entradaSuave = Color(0xFF0F2E25),
    saida = Color(0xFFE25C5C),
    saidaTinta = Color(0xFFF59A94),
    saidaSuave = Color(0xFF3A1A1E),
    infoSuave = Color(0xFF17324F),
    infoTinta = Color(0xFFA9CDF3),
    heroi = Color(0xFF0F2A47),
    heroiLinha = Color.White.copy(alpha = 0.09f),
    sobreHeroi = Color(0xFFF2F6FB),
    sobreHeroi2 = Color(0xFFB4C8E0),
    heroiChip = Color.White.copy(alpha = 0.10f),
    serieEntrada = Marinho.c300,
    serieSaida = Ambar.c500,
    categorias = listOf(
        Ambar.c500, Marinho.c300, Marinho.c400, Ambar.c300,
        Color(0xFF56708F), Color(0xFF34465E), Color(0xFF8496AE), Color(0xFFE58B0F),
    ),
)

val LocalFfCores = staticCompositionLocalOf { CoresClaras }

// Selo vermelho de contagem (alertas): mesma cor nos dois temas, branco por cima passa no AA.
val CorSelo = Color(0xFFC0362C)

// ---------------------------------------------------------------------------------------
// Nomes antigos: o PDF dos relatórios (data/export/RelatorioPdf.kt) ainda usa estas
// constantes para desenhar. Os valores seguem a nova identidade.
val Petroleo = Marinho.c700
val AmbarDourado = Ambar.c500
val VerdeEsmeralda = Color(0xFF0B6E50)
val Vermelho = Color(0xFFB42318)
val TextoPrincipal = Color(0xFF0F1E33)
val TextoSecundario = Color(0xFF4B5A70)
val CinzaSuave = Color(0xFFF2F5F9)
val FundoInsight = Ambar.c100
val Branco = Color(0xFFFFFFFF)
