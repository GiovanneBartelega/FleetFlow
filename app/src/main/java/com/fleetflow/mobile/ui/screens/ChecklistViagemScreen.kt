package com.fleetflow.mobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.local.ItemChecklistEntity
import com.fleetflow.mobile.data.model.RespostaChecklistItem
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfMedidor
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

// Checklist de saída: um toque por item, botões grandes para quem está em pé ao lado do
// caminhão. Item com problema pede uma observação. Funciona sem internet: as respostas sobem
// pela mesma fila da viagem.
@Composable
fun ChecklistViagemScreen(
    viagemId: String,
    onVoltar: () -> Unit,
    onSalvo: (liberado: Boolean) -> Unit,
) {
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    val itens by remember { ViagemRepository.observarItensChecklist() }.collectAsState(initial = emptyList())
    val respostas = remember { mutableStateMapOf<String, Boolean>() }     // id do item -> conforme
    val observacoes = remember { mutableStateMapOf<String, String>() }
    var tentouSalvar by remember { mutableStateOf(false) }
    var confirmarNaoConforme by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val faltando = itens.filter { it.id !in respostas }
    val semObservacao = itens.filter { respostas[it.id] == false && observacoes[it.id].isNullOrBlank() }
    val obrigatoriosNaoConformes = itens.filter { it.obrigatorio && respostas[it.id] == false }
    val respondidos = itens.size - faltando.size

    fun salvar() {
        salvando = true
        scope.launch {
            val lista = itens.map { item ->
                val conforme = respostas[item.id] == true
                RespostaChecklistItem(
                    itemChecklistId = item.id,
                    conforme = conforme,
                    // O campo só aparece no item com problema; texto que sobrou de antes não vai.
                    observacao = if (conforme) null else observacoes[item.id]?.trim()?.takeIf { it.isNotEmpty() },
                )
            }
            runCatching { ViagemRepository.responderChecklist(viagemId, lista) }
                .onSuccess { liberado -> onSalvo(liberado) }
                .onFailure { erro = it.message ?: "Não foi possível salvar o checklist" }
            salvando = false
        }
    }

    FfTelaFormulario(
        titulo = "Checklist de saída",
        subtitulo = if (itens.isEmpty()) null else "$respondidos de ${itens.size} itens conferidos",
        onVoltar = onVoltar,
        rodape = {
            if (tentouSalvar && faltando.isNotEmpty()) {
                Text(
                    if (faltando.size == 1) "Falta conferir 1 item." else "Faltam ${faltando.size} itens para conferir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cores.saidaTinta,
                )
            } else if (tentouSalvar && semObservacao.isNotEmpty()) {
                Text("Descreva o problema dos itens marcados.", style = MaterialTheme.typography.bodySmall, color = cores.saidaTinta)
            }
            FfBotao(
                if (salvando) "Salvando..." else "Salvar checklist",
                onClick = {
                    tentouSalvar = true
                    erro = null
                    if (itens.isEmpty() || faltando.isNotEmpty() || semObservacao.isNotEmpty()) return@FfBotao
                    if (obrigatoriosNaoConformes.isNotEmpty()) confirmarNaoConforme = true else salvar()
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Salvar,
                grande = true,
                enabled = itens.isNotEmpty(),
                carregando = salvando,
            )
        },
    ) {
        if (itens.isNotEmpty()) {
            FfMedidor(
                respondidos.toFloat() / itens.size,
                modifier = Modifier.fillMaxWidth(),
                cor = if (obrigatoriosNaoConformes.isEmpty()) cores.entrada else cores.saida,
                altura = 8.dp,
            )
            Text(
                "Confira cada item antes de sair. Item com problema pede uma observação.",
                style = MaterialTheme.typography.bodyMedium,
                color = cores.tinta2,
            )
        }
        erro?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }
        if (itens.isEmpty()) {
            FfVazio(
                titulo = "Checklist não baixado",
                mensagem = "Conecte-se uma vez para baixar os itens do checklist.",
                icone = FfIcons.Checklist,
            )
        }
        itens.forEach { item ->
            CartaoItemChecklist(
                item = item,
                conforme = respostas[item.id],
                observacao = observacoes[item.id].orEmpty(),
                mostrarErros = tentouSalvar,
                onResposta = { respostas[item.id] = it },
                onObservacao = { observacoes[item.id] = it },
            )
        }
    }

    if (confirmarNaoConforme) {
        FfConfirmar(
            titulo = "Item obrigatório com problema",
            mensagem = "${obrigatoriosNaoConformes.joinToString { it.nome }}: com problema. " +
                "Assim a viagem não pode ser fechada. Depois de resolver, responda o checklist de novo. Salvar assim mesmo?",
            confirmar = "Salvar assim",
            onConfirmar = { confirmarNaoConforme = false; salvar() },
            onCancelar = { confirmarNaoConforme = false },
            perigo = true,
            icone = FfIcons.Alerta,
        )
    }
}

@Composable
private fun CartaoItemChecklist(
    item: ItemChecklistEntity,
    conforme: Boolean?,
    observacao: String,
    mostrarErros: Boolean,
    onResposta: (Boolean) -> Unit,
    onObservacao: (String) -> Unit,
) {
    val cores = FfTheme.cores
    FfCartao(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(item.nome, style = MaterialTheme.typography.titleMedium, color = cores.tinta, modifier = Modifier.weight(1f))
            if (item.obrigatorio) FfSelo("Obrigatório", Tom.NEUTRO)
        }
        Spacer(Modifier.heightIn(min = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoResposta("Conforme", FfIcons.Check, conforme == true, negativo = false, onClick = { onResposta(true) }, modifier = Modifier.weight(1f))
            BotaoResposta("Problema", FfIcons.Fechar, conforme == false, negativo = true, onClick = { onResposta(false) }, modifier = Modifier.weight(1f))
        }
        if (mostrarErros && conforme == null) {
            Text("Responda este item", color = cores.saidaTinta, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
        }
        AnimatedVisibility(
            visible = conforme == false,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(Modifier.padding(top = 12.dp)) {
                FfCampo(
                    valor = observacao,
                    onValor = { onObservacao(it.take(200)) },
                    rotulo = "O que está com problema?",
                    erro = if (mostrarErros && observacao.isBlank()) "Descreva o problema encontrado neste item" else null,
                    linhaUnica = false,
                )
            }
        }
    }
}

// Botão grande de resposta: o escolhido fica cheio (verde ou vermelho) e com ícone; o outro,
// só com contorno. Ícone e texto juntos, nunca só a cor.
@Composable
private fun BotaoResposta(
    texto: String,
    icone: ImageVector,
    selecionado: Boolean,
    negativo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cores = FfTheme.cores
    val forma = RoundedCornerShape(16.dp)
    val fundo by animateColorAsState(
        when {
            !selecionado -> cores.superficie
            negativo -> cores.saidaSuave
            else -> cores.entradaSuave
        },
        tween(160),
        label = "fundoResposta",
    )
    val tinta = when {
        !selecionado -> cores.tinta2
        negativo -> cores.saidaTinta
        else -> cores.entradaTinta
    }
    Row(
        modifier
            .heightIn(min = 56.dp)
            .clip(forma)
            .background(fundo)
            .border(BorderStroke(if (selecionado) 2.dp else 1.dp, if (selecionado) tinta else cores.linha2), forma)
            .selectable(selected = selecionado, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icone, null, tint = tinta, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = tinta)
    }
}
