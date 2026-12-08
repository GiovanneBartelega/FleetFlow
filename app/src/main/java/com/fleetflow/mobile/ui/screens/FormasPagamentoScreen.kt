package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfGrupo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.icons.FfIcons
import kotlinx.coroutines.launch

// Formas de pagamento (Pix, boleto, cartão...). As do sistema não podem ser alteradas.
@Composable
fun FormasPagamentoScreen(onVoltarClick: () -> Unit, somenteLeitura: Boolean = false) {
    BackHandler { onVoltarClick() }
    val scope = rememberCoroutineScope()
    var nomeNovo by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    suspend fun execute(action: suspend () -> Unit) {
        busy = true
        erro = null
        runCatching { action() }.onFailure { erro = it.message }
        busy = false
    }
    LaunchedEffect(Unit) { execute { FinanceRepository.catalogs() } }

    TelaCadastroSimples(
        titulo = "Formas de pagamento",
        subtitulo = "${FinanceRepository.formas.size} cadastradas",
        onVoltar = onVoltarClick,
        busy = busy,
        erro = erro,
        formulario = if (somenteLeitura) null else {
            {
                FfCampo(nomeNovo, { nomeNovo = it.take(60) }, "Nome da forma de pagamento", icone = FfIcons.Cartao)
                FfBotao(
                    "Adicionar forma",
                    {
                        if (nomeNovo.isNotBlank()) {
                            scope.launch { execute { FinanceRepository.createForma(nomeNovo.trim()); nomeNovo = "" } }
                        }
                    },
                    Modifier.fillMaxWidth(),
                    icone = FfIcons.Mais,
                    enabled = nomeNovo.isNotBlank() && !busy,
                )
            }
        },
    ) {
        if (FinanceRepository.formas.isEmpty() && !busy) {
            FfVazio("Nenhuma forma de pagamento", "Cadastre a primeira acima.", icone = FfIcons.Cartao)
        } else {
            FfGrupo {
                FinanceRepository.formas.forEachIndexed { i, forma ->
                    if (i > 0) FfDivisor(inicio = 72.dp)
                    LinhaCadastro(
                        titulo = forma.nome,
                        subtitulo = null,
                        icone = when {
                            forma.nome.contains("pix", ignoreCase = true) -> FfIcons.Raio
                            forma.nome.contains("boleto", ignoreCase = true) -> FfIcons.Recibo
                            forma.nome.contains("cart", ignoreCase = true) -> FfIcons.Cartao
                            forma.nome.contains("dinheiro", ignoreCase = true) -> FfIcons.Dinheiro
                            else -> FfIcons.Moeda
                        },
                        tom = Tom.INFO,
                        doSistema = forma.ehSistema,
                        somenteLeitura = somenteLeitura,
                        rotuloEdicao = "Nome da forma de pagamento",
                        onEditar = { nome -> scope.launch { execute { FinanceRepository.editForma(forma.id, nome) } } },
                        onExcluir = { scope.launch { execute { FinanceRepository.deleteForma(forma.id) } } },
                    )
                }
            }
        }
    }
}
