package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.Profile
import com.fleetflow.mobile.data.local.RotaEntity
import com.fleetflow.mobile.data.local.SituacaoSync
import com.fleetflow.mobile.data.local.StatusViagem
import com.fleetflow.mobile.data.local.ViagemEntity
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.RegrasViagem
import com.fleetflow.mobile.profileFromRole
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfLinhaRota
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.dataDaApi
import com.fleetflow.mobile.ui.components.diaRelativo
import com.fleetflow.mobile.ui.components.haQuantoTempo
import com.fleetflow.mobile.ui.components.horaBr
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfMovimento
import com.fleetflow.mobile.ui.theme.FfTheme

// Peças das telas de viagem usadas pela lista (Viagens e Histórico), pelo Início do gestor
// e pela Minha viagem do motorista.

internal fun ViagemEntity.aberta() = status == StatusViagem.ABERTA

internal fun ViagemEntity.checklistOk() = checklistRespondido && checklistLiberado

internal fun ViagemEntity.precisaAtencao() =
    situacaoSync == SituacaoSync.ERRO || situacaoSync == SituacaoSync.CONFLITO

internal fun ViagemEntity.kmRodados(): Int? = hodometroFinal?.let { RegrasViagem.kmRodados(hodometroInicial, it) }

// "Qui, 26 nov · 06:20"
internal fun quandoViagem(iso: String?): String {
    val data = dataDaApi(iso) ?: return "—"
    return "${diaRelativo(data)} · ${horaBr(iso)}"
}

// Cidade sem o estado, para caber na linha da rota: "São Paulo/SP" fica inteiro; nomes
// muito longos são cortados com reticências pelo Text.
@Composable
private fun PontaRota(texto: String, rotulo: String, modifier: Modifier = Modifier, alinharFim: Boolean = false) {
    val cores = FfTheme.cores
    Column(modifier, horizontalAlignment = if (alinharFim) Alignment.End else Alignment.Start) {
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = cores.tinta3)
        Text(
            texto,
            style = MaterialTheme.typography.titleSmall,
            color = cores.tinta,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (alinharFim) TextAlign.End else TextAlign.Start,
        )
    }
}

// Origem, linha da rota e destino.
@Composable
internal fun TrechoViagem(viagem: ViagemEntity, modifier: Modifier = Modifier, noHeroi: Boolean = false) {
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) {
        contentDescription = "De ${viagem.rotaOrigem} para ${viagem.rotaDestino}"
    }) {
        Row {
            PontaRota(viagem.rotaOrigem, "De", Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            PontaRota(viagem.rotaDestino, "Para", Modifier.weight(1f), alinharFim = true)
        }
        Spacer(Modifier.height(4.dp))
        // Viagem fechada: trilha cheia. Aberta: o app não sabe o km de agora (só o da saída),
        // então a linha mostra o trajeto sem inventar progresso.
        FfLinhaRota(if (viagem.aberta()) null else 1f, noHeroi = noHeroi, mostrarCaminhao = false)
    }
}

// Selo da sincronização: só aparece quando a viagem ainda não está igual à do servidor.
@Composable
internal fun SeloSyncViagem(viagem: ViagemEntity) {
    when (viagem.situacaoSync) {
        SituacaoSync.PENDENTE -> FfSelo("Na fila", Tom.ALERTA, icone = FfIcons.Enviando)
        SituacaoSync.ERRO -> FfSelo("Não enviada", Tom.SAIDA, icone = FfIcons.AlertaCirculo)
        SituacaoSync.CONFLITO -> FfSelo("Conflito", Tom.SAIDA, icone = FfIcons.Alerta)
        else -> Unit
    }
}

@Composable
internal fun SeloStatusViagem(viagem: ViagemEntity) {
    if (viagem.aberta()) FfSelo("Em viagem", Tom.INFO, icone = FfIcons.Navegacao)
    else FfSelo("Concluída", Tom.ENTRADA, icone = FfIcons.Chegada)
}

// Cartão de viagem das listas.
@Composable
internal fun CartaoViagem(
    viagem: ViagemEntity,
    rota: RotaEntity?,
    modifier: Modifier = Modifier,
    podeOperar: Boolean = false,
    podeApagar: Boolean = false,
    onDetalhes: () -> Unit,
    onChecklist: () -> Unit = {},
    onFechar: () -> Unit = {},
    onTentarDeNovo: () -> Unit = {},
    onDescartar: () -> Unit = {},
    onApagar: () -> Unit = {},
) {
    val cores = FfTheme.cores
    val aberta = viagem.aberta()
    FfCartao(modifier.fillMaxWidth(), onClick = onDetalhes) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FfPlaca(viagem.veiculoPlaca, tamanho = TamanhoPlaca.PEQUENA)
            Text(
                "${viagem.veiculoMarca} ${viagem.veiculoModelo}",
                style = MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            SeloStatusViagem(viagem)
        }
        Spacer(Modifier.height(14.dp))
        TrechoViagem(viagem)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(FfIcons.Usuario, null, tint = cores.tinta3, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(viagem.motoristaNome, style = MaterialTheme.typography.bodySmall, color = cores.tinta2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                if (aberta) {
                    "Saída ${quandoViagem(viagem.dataAbertura)}"
                } else {
                    val km = viagem.kmRodados()
                    (km?.let { "${kmViagem(it)} km · " } ?: "") + "chegou ${quandoViagem(viagem.dataFechamento)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
                maxLines = 1,
            )
        }
        if (aberta && rota != null) {
            Text(
                "Rota ${rota.nome} · cerca de ${kmViagem(rota.distanciaEstimadaKm)} km · hodômetro na saída ${kmViagem(viagem.hodometroInicial)}",
                style = MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        val avisos = viagem.situacaoSync != SituacaoSync.SINCRONIZADA || (aberta && !viagem.checklistOk())
        if (avisos) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeloSyncViagem(viagem)
                if (aberta && !viagem.checklistRespondido) FfSelo("Checklist pendente", Tom.ALERTA, icone = FfIcons.Checklist)
                else if (aberta && !viagem.checklistLiberado) FfSelo("Item não conforme", Tom.SAIDA, icone = FfIcons.Alerta)
            }
        }
        if (viagem.precisaAtencao() && viagem.erroSync != null) {
            Spacer(Modifier.height(6.dp))
            Text(viagem.erroSync, style = MaterialTheme.typography.bodySmall, color = cores.saidaTinta)
        }
        if (podeOperar && viagem.precisaAtencao()) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FfBotao("Descartar", onDescartar, Modifier.weight(1f), estilo = EstiloBotao.PERIGO, icone = FfIcons.Lixeira)
                FfBotao("Tentar de novo", onTentarDeNovo, Modifier.weight(1f), estilo = EstiloBotao.SUAVE, icone = FfIcons.Atualizar)
            }
        }
        if (aberta && podeOperar) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!viagem.checklistOk()) {
                    FfBotao(
                        if (!viagem.checklistRespondido) "Checklist" else "Refazer checklist",
                        onChecklist,
                        Modifier.weight(1f),
                        estilo = EstiloBotao.CONTORNO,
                        icone = FfIcons.Checklist,
                    )
                }
                FfBotao("Fechar viagem", onFechar, Modifier.weight(1f), icone = FfIcons.Chegada)
            }
        }
        if (!aberta && podeApagar) {
            Spacer(Modifier.height(4.dp))
            FfBotao("Apagar viagem", onApagar, Modifier.fillMaxWidth(), estilo = EstiloBotao.TEXTO, icone = FfIcons.Lixeira)
        }
    }
}


// Ações que as telas de viagem disparam; o FluxoViagem cuida das telas de abrir, checklist,
// fechar e detalhe por cima da tela que chamou.
class AcoesViagem(
    val abrir: () -> Unit,
    val checklist: (ViagemEntity) -> Unit,
    val fechar: (ViagemEntity) -> Unit,
    val detalhe: (ViagemEntity) -> Unit,
)

private enum class PassoViagem { NENHUM, ABRIR, CHECKLIST, FECHAR, DETALHE }

@Composable
internal fun FluxoViagem(
    usuario: UserResponseDto,
    viagens: List<ViagemEntity>,
    onMessage: (String) -> Unit,
    pedirAbrir: Boolean = false,
    onPedidoAtendido: () -> Unit = {},
    onFechada: () -> Unit = {},
    conteudo: @Composable (AcoesViagem) -> Unit,
) {
    var passo by rememberSaveable { mutableStateOf(PassoViagem.NENHUM) }
    var selecionada by rememberSaveable { mutableStateOf<String?>(null) }
    // Para onde o checklist volta: a tela de origem, ou o fechamento que pediu o checklist.
    var depoisDoChecklist by rememberSaveable { mutableStateOf(PassoViagem.NENHUM) }

    LaunchedEffect(pedirAbrir) {
        if (pedirAbrir) {
            passo = PassoViagem.ABRIR
            onPedidoAtendido()
        }
    }
    BackHandler(enabled = passo != PassoViagem.NENHUM) { passo = PassoViagem.NENHUM }

    // Só Administrador e Financeiro leem lançamentos na API.
    val verFinanceiro = remember(usuario.perfil.nome) {
        profileFromRole(usuario.perfil.nome).let { it == Profile.ADMIN || it == Profile.FINANCEIRO }
    }
    val acoes = AcoesViagem(
        abrir = { passo = PassoViagem.ABRIR },
        checklist = { v -> selecionada = v.id; depoisDoChecklist = PassoViagem.NENHUM; passo = PassoViagem.CHECKLIST },
        fechar = { v -> selecionada = v.id; passo = PassoViagem.FECHAR },
        detalhe = { v -> selecionada = v.id; passo = PassoViagem.DETALHE },
    )
    // O detalhe lê a viagem da lista a cada mudança: quando a abertura sobe para a API e a
    // viagem ganha o id do servidor, os lançamentos aparecem sem sair da tela.
    val atual = selecionada?.let { id -> viagens.firstOrNull { it.id == id } }

    val reduzir = FfTheme.reduzirAnimacoes
    AnimatedContent(
        targetState = passo,
        transitionSpec = {
            val d = if (reduzir) 0 else FfMovimento.CURTO
            fadeIn(tween(d)) togetherWith fadeOut(tween(d / 2))
        },
        label = "fluxoViagem",
    ) { p ->
        val id = selecionada
        when {
            p == PassoViagem.ABRIR -> AbrirViagemScreen(
                usuario = usuario,
                onVoltar = { passo = PassoViagem.NENHUM },
                onAberta = { viagem ->
                    selecionada = viagem.id
                    depoisDoChecklist = PassoViagem.NENHUM
                    passo = PassoViagem.CHECKLIST
                    onMessage("Viagem aberta. Agora faça o checklist de saída.")
                },
            )
            p == PassoViagem.CHECKLIST && id != null -> ChecklistViagemScreen(
                viagemId = id,
                onVoltar = { passo = PassoViagem.NENHUM },
                onSalvo = { liberado ->
                    passo = depoisDoChecklist
                    onMessage(
                        if (liberado) "Checklist salvo. Boa viagem!"
                        else "Checklist salvo. Com item obrigatório não conforme, a viagem não pode ser fechada."
                    )
                },
            )
            p == PassoViagem.FECHAR && id != null -> FecharViagemScreen(
                viagemId = id,
                onVoltar = { passo = PassoViagem.NENHUM },
                onResponderChecklist = {
                    depoisDoChecklist = PassoViagem.FECHAR
                    passo = PassoViagem.CHECKLIST
                },
                onFechada = { km ->
                    passo = PassoViagem.NENHUM
                    onFechada()
                    onMessage("Viagem fechada: ${kmViagem(km)} km rodados.")
                },
            )
            p == PassoViagem.DETALHE && atual != null -> DetalheViagemScreen(
                viagem = atual,
                onVoltar = { passo = PassoViagem.NENHUM },
                mostrarFinanceiro = verFinanceiro,
            )
            else -> conteudo(acoes)
        }
    }
}
