package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.local.ViagemEntity
import com.fleetflow.mobile.data.repository.RegrasViagem
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfHeroi
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.rememberValorAnimado
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

// Fechar viagem: hodômetro final e os km rodados na hora. Hodômetro menor ou igual ao
// inicial bloqueia; acima de 3.000 km pede confirmação.
@Composable
fun FecharViagemScreen(
    viagemId: String,
    onVoltar: () -> Unit,
    onResponderChecklist: () -> Unit,
    onFechada: (kmRodados: Int) -> Unit,
) {
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    var viagem by remember { mutableStateOf<ViagemEntity?>(null) }
    var hodometro by remember { mutableStateOf("") }
    var tentouSalvar by remember { mutableStateOf(false) }
    var confirmarAlta by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viagemId) { viagem = ViagemRepository.buscar(viagemId) }

    fun fechar(hodometroFinal: Int, kmRodados: Int) {
        salvando = true
        scope.launch {
            runCatching { ViagemRepository.fechar(viagemId, hodometroFinal) }
                .onSuccess { onFechada(kmRodados) }
                .onFailure { erro = it.message ?: "Não foi possível fechar a viagem" }
            salvando = false
        }
    }

    val v = viagem
    val hodometroFinal = hodometro.toIntOrNull()
    val erroHodometro = v?.let { RegrasViagem.erroHodometroFinal(it.hodometroInicial, hodometroFinal) }
    val kmRodados = if (v != null && hodometroFinal != null && erroHodometro == null) {
        RegrasViagem.kmRodados(v.hodometroInicial, hodometroFinal)
    } else {
        null
    }
    val checklistOk = v != null && v.checklistRespondido && v.checklistLiberado

    FfTelaFormulario(
        titulo = "Fechar viagem",
        onVoltar = onVoltar,
        rodape = {
            FfBotao(
                if (salvando) "Fechando..." else "Fechar viagem",
                onClick = {
                    tentouSalvar = true
                    erro = null
                    val atual = v ?: return@FfBotao
                    val valorFinal = hodometroFinal
                    val km = kmRodados
                    if (!checklistOk || valorFinal == null || km == null) return@FfBotao
                    if (RegrasViagem.quilometragemAlta(atual.hodometroInicial, valorFinal)) confirmarAlta = true
                    else fechar(valorFinal, km)
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Chegada,
                grande = true,
                enabled = v != null,
                carregando = salvando,
            )
        },
    ) {
        if (v == null) {
            FfEsqueleto(Modifier.fillMaxWidth().height(160.dp), RoundedCornerShape(24.dp))
            return@FfTelaFormulario
        }

        FfHeroi(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FfPlaca(v.veiculoPlaca, tamanho = TamanhoPlaca.PEQUENA)
                Spacer(Modifier.padding(start = 10.dp))
                Text("${v.veiculoMarca} ${v.veiculoModelo}", style = MaterialTheme.typography.bodySmall, color = cores.sobreHeroi2)
            }
            Spacer(Modifier.height(14.dp))
            TrechoViagem(v, noHeroi = true)
            Spacer(Modifier.height(12.dp))
            Text(
                "Saída ${quandoViagem(v.dataAbertura)} · hodômetro ${kmViagem(v.hodometroInicial)} km",
                style = MaterialTheme.typography.bodySmall,
                color = cores.sobreHeroi2,
            )
        }

        erro?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }

        if (!checklistOk) {
            FfAviso(
                if (!v.checklistRespondido) "Responda o checklist antes de fechar a viagem."
                else "Há item obrigatório com problema no checklist. Resolva e responda o checklist de novo.",
                tom = Tom.ALERTA,
                icone = FfIcons.Checklist,
                acao = if (!v.checklistRespondido) "Responder checklist" else "Responder de novo",
                onAcao = onResponderChecklist,
            )
        }

        FfCampo(
            valor = hodometro,
            onValor = { hodometro = it.filter(Char::isDigit).take(9) },
            rotulo = "Hodômetro final (km)",
            icone = FfIcons.Hodometro,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Number),
            erro = if (tentouSalvar && erroHodometro != null) erroHodometro else null,
            ajuda = "Maior que ${kmViagem(v.hodometroInicial)} km",
        )

        // Km rodados aparecem enquanto o motorista digita.
        FfCartao(Modifier.fillMaxWidth(), cor = if (kmRodados != null) cores.entradaSuave else cores.superficie) {
            Text("Km rodados nesta viagem", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
            val animado = rememberValorAnimado((kmRodados ?: 0).toDouble())
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (kmRodados == null) "—" else kmViagem(animado.toInt()),
                    style = FfTexto.heroi.copy(fontSize = FfTexto.numero.fontSize * 1.4f),
                    color = if (kmRodados != null) cores.entradaTinta else cores.tinta3,
                )
                if (kmRodados != null) {
                    Text(" km", style = MaterialTheme.typography.titleMedium, color = cores.entradaTinta, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            if (kmRodados != null && RegrasViagem.quilometragemAlta(v.hodometroInicial, hodometroFinal ?: 0)) {
                Text("Diferença alta: confira o hodômetro antes de fechar.", style = MaterialTheme.typography.bodySmall, color = cores.destaqueTinta)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Sem internet, o fechamento fica salvo no aparelho e sobe sozinho quando a conexão voltar.",
                style = MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
            )
        }
        if (!checklistOk) {
            FfBotao(
                "Abrir o checklist",
                onResponderChecklist,
                Modifier.fillMaxWidth(),
                estilo = EstiloBotao.CONTORNO,
                icone = FfIcons.Checklist,
            )
        }
    }

    if (confirmarAlta && hodometroFinal != null && kmRodados != null) {
        FfConfirmar(
            titulo = "Confirma a quilometragem?",
            mensagem = "A diferença parece alta: ${kmViagem(kmRodados)} km nesta viagem.",
            confirmar = "Confirmar",
            onConfirmar = { confirmarAlta = false; fechar(hodometroFinal, kmRodados) },
            onCancelar = { confirmarAlta = false },
            perigo = false,
            icone = FfIcons.Hodometro,
        )
    }
}
