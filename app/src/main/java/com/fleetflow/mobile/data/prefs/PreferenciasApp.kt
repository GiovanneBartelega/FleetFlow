package com.fleetflow.mobile.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fleetflow.mobile.ui.theme.TemaApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Preferências de aparência do aparelho (Mais › Aparência). Ficam num arquivo separado dos
// tokens: sair da conta não apaga a escolha de tema.
private val Context.preferenciasApp: DataStore<Preferences> by preferencesDataStore(name = "fleetflow_preferencias")

data class Aparencia(
    val tema: TemaApp = TemaApp.SISTEMA,
    val reduzirAnimacoes: Boolean = false,
)

object PreferenciasApp {
    private val TEMA = stringPreferencesKey("tema")
    private val REDUZIR_ANIMACOES = booleanPreferencesKey("reduzir_animacoes")

    fun aparencia(context: Context): Flow<Aparencia> =
        context.applicationContext.preferenciasApp.data.map { p ->
            Aparencia(
                tema = runCatching { TemaApp.valueOf(p[TEMA] ?: TemaApp.SISTEMA.name) }.getOrDefault(TemaApp.SISTEMA),
                reduzirAnimacoes = p[REDUZIR_ANIMACOES] ?: false,
            )
        }

    suspend fun salvarTema(context: Context, tema: TemaApp) {
        context.applicationContext.preferenciasApp.edit { it[TEMA] = tema.name }
    }

    suspend fun salvarReduzirAnimacoes(context: Context, reduzir: Boolean) {
        context.applicationContext.preferenciasApp.edit { it[REDUZIR_ANIMACOES] = reduzir }
    }
}
