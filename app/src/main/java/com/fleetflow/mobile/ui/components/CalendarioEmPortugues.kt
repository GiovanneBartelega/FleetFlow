package com.fleetflow.mobile.ui.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

// O calendário usa a configuração para datas e o contexto para seus textos.
// O idioma é aplicado apenas ao calendário, sem alterar o idioma do aparelho.
@Composable
fun CalendarioEmPortugues(conteudo: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val configuracao = LocalConfiguration.current
    val portugues = remember(configuracao) {
        Configuration(configuracao).apply { setLocale(Locale.forLanguageTag("pt-BR")) }
    }
    val contextoPortugues = remember(contexto, portugues) { contexto.createConfigurationContext(portugues) }
    CompositionLocalProvider(
        LocalContext provides contextoPortugues,
        LocalConfiguration provides portugues,
        content = conteudo,
    )
}
