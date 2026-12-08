package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.local.ViagemEntity
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.data.sync.Conectividade
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAvatar
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfHeroi
import com.fleetflow.mobile.ui.components.FfIndicador
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfSecao
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.dataDaApi
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.haQuantoTempo
import com.fleetflow.mobile.ui.components.horaBr
import com.fleetflow.mobile.ui.components.primeiroNome
import com.fleetflow.mobile.ui.components.saudacao
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import java.time.LocalDate

// Minha viagem: a tela inicial do motorista. Com viagem aberta, mostra o trajeto e os botões
// grandes do que ele faz na estrada (checklist, fechar, detalhes). Sem viagem, um botão só:
// Abrir viagem. Tudo funciona sem internet.
@Composable
fun MinhaViagemScreen(
    usuario: UserResponseDto,
    pendentes: Int,
    onMessage: (String) -> Unit,
    onPendencias: () -> Unit,
    onVerHistorico: () -> Unit,
) {
    val viagensDoRoom by remember { ViagemRepository.observarViagens() }.collectAsState(initial = null)
    val rotas by remember { ViagemRepository.observarRotas() }.collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        runCatching { FrotaRepository.carregar(incluirOrdens = false) }
        ViagemRepository.carregar()
    }

    val todas = viagensDoRoom.orEmpty()
    val minhas = remember(todas, usuario.id) { todas.filter { it.motoristaId == usuario.id } }
    val aberta = minhas.filter { it.aberta() }.maxByOrNull { it.dataAbertura }
    val ultima = minhas.filter { !it.aberta() }.maxByOrNull { it.dataFechamento ?: it.dataAbertura }

    FluxoViagem(usuario = usuario, viagens = todas, onMessage = onMessage) { acoes ->
        val cores = FfTheme.cores
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // Topo: saudação e sincronização.
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = MargemTela, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FfAvatar(usuario.nome)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${saudacao()}, ${primeiroNome(usuario.nome)}", style = MaterialTheme.typography.titleLarge, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (aberta != null) "Você está em viagem" else "Pronto para a próxima viagem", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                }
                IconeSincronizacao(pendentes, onPendencias)
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = MargemTela).padding(bottom = 24.dp).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (!Conectividade.online) {
                        FfAviso(
                            "Sem internet. Pode seguir usando: tudo fica salvo no aparelho e sobe sozinho quando o sinal voltar.",
                            tom = Tom.ALERTA,
                            icone = FfIcons.SemSinal,
                        )
                    }
                    when {
                        viagensDoRoom == null -> FfEsqueleto(Modifier.fillMaxWidth().height(220.dp), RoundedCornerShape(24.dp))
                        aberta != null -> ViagemEmAndamento(aberta, rotas.firstOrNull { it.id == aberta.rotaId }?.distanciaEstimadaKm, acoes, onVerHistorico)
                        else -> SemViagem(ultima, acoes, onVerHistorico)
                    }

                    // Fila de envio
                    FfCartao(Modifier.fillMaxWidth().ffEntrada(3), onClick = onPendencias) {
                        FfLinhaSync(pendentes)
                    }

                    ResumoSemana(minhas, Modifier.ffEntrada(4))
                }
            }
        }
    }
}

@Composable
private fun FfLinhaSync(pendentes: Int) {
    FfLinha(
        titulo = when (pendentes) {
            0 -> "Tudo sincronizado"
            1 -> "1 registro aguardando envio"
            else -> "$pendentes registros aguardando envio"
        },
        subtitulo = if (pendentes == 0) "Suas viagens estão no servidor" else "Sobem sozinhos quando houver internet",
        icone = if (pendentes == 0) FfIcons.Sincronizado else FfIcons.Enviando,
        tom = if (pendentes == 0) Tom.ENTRADA else Tom.ALERTA,
        final = { Icon(FfIcons.ChevronDireita, null, tint = FfTheme.cores.tinta3) },
    )
}

@Composable
private fun ViagemEmAndamento(viagem: ViagemEntity, distanciaKm: Int?, acoes: AcoesViagem, onVerHistorico: () -> Unit) {
    val cores = FfTheme.cores
    FfHeroi(Modifier.fillMaxWidth().ffEntrada(0)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FfSelo("Em viagem", Tom.HEROI, icone = FfIcons.Navegacao)
            Spacer(Modifier.weight(1f))
            haQuantoTempo(viagem.dataAbertura)?.let {
                Text("Saiu $it", style = MaterialTheme.typography.bodySmall, color = cores.sobreHeroi2)
            }
        }
        Spacer(Modifier.height(16.dp))
        TrechoViagem(viagem, noHeroi = true)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FfPlaca(viagem.veiculoPlaca, tamanho = TamanhoPlaca.PEQUENA)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("${viagem.veiculoMarca} ${viagem.veiculoModelo}", style = MaterialTheme.typography.bodySmall, color = cores.sobreHeroi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Saída às ${horaBr(viagem.dataAbertura)} · ${kmViagem(viagem.hodometroInicial)} km" +
                        (distanciaKm?.let { " · rota de ~${kmViagem(it)} km" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = cores.sobreHeroi2,
                    maxLines = 2,
                )
            }
        }
        SeloSyncViagemHeroi(viagem)
    }

    if (!viagem.checklistRespondido) {
        FfAviso(
            "Responda o checklist de saída antes de seguir. Sem ele, a viagem não pode ser fechada.",
            tom = Tom.ALERTA,
            icone = FfIcons.Checklist,
            acao = "Fazer agora",
            onAcao = { acoes.checklist(viagem) },
        )
    } else if (!viagem.checklistLiberado) {
        FfAviso(
            "Um item obrigatório ficou com problema. Resolva e responda o checklist de novo para poder fechar a viagem.",
            tom = Tom.SAIDA,
            icone = FfIcons.Alerta,
            acao = "Responder de novo",
            onAcao = { acoes.checklist(viagem) },
        )
    }

    // Botões grandes: dá para tocar de luva, em pé ao lado do caminhão.
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.ffEntrada(1)) {
        BotaoGrande(
            "Checklist",
            if (viagem.checklistOk()) "Conferido" else "Pendente",
            FfIcons.Checklist,
            if (viagem.checklistOk()) Tom.ENTRADA else Tom.ALERTA,
            { acoes.checklist(viagem) },
            Modifier.weight(1f),
        )
        BotaoGrande("Fechar viagem", "Hodômetro final", FfIcons.Chegada, Tom.INFO, { acoes.fechar(viagem) }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.ffEntrada(2)) {
        BotaoGrande("Detalhes", "Datas e hodômetros", FfIcons.Info, Tom.NEUTRO, { acoes.detalhe(viagem) }, Modifier.weight(1f))
        BotaoGrande("Histórico", "Viagens anteriores", FfIcons.Historico, Tom.NEUTRO, onVerHistorico, Modifier.weight(1f))
    }
}

@Composable
private fun SeloSyncViagemHeroi(viagem: ViagemEntity) {
    if (viagem.situacaoSync == com.fleetflow.mobile.data.local.SituacaoSync.SINCRONIZADA) return
    Spacer(Modifier.height(12.dp))
    SeloSyncViagem(viagem)
}

@Composable
private fun SemViagem(ultima: ViagemEntity?, acoes: AcoesViagem, onVerHistorico: () -> Unit) {
    val cores = FfTheme.cores
    FfHeroi(Modifier.fillMaxWidth().ffEntrada(0)) {
        Text("Nenhuma viagem em andamento", style = MaterialTheme.typography.titleLarge, color = cores.sobreHeroi)
        Spacer(Modifier.height(6.dp))
        Text(
            "Escolha o veículo e a rota, confira o hodômetro e faça o checklist. Leva menos de um minuto.",
            style = MaterialTheme.typography.bodyMedium,
            color = cores.sobreHeroi2,
        )
        Spacer(Modifier.height(18.dp))
        FfBotao("Abrir viagem", acoes.abrir, Modifier.fillMaxWidth(), estilo = EstiloBotao.DESTAQUE, icone = FfIcons.Iniciar, grande = true)
    }
    if (ultima != null) {
        FfSecao("Última viagem", acao = "Histórico", onAcao = onVerHistorico)
        CartaoViagem(ultima, rota = null, onDetalhes = { acoes.detalhe(ultima) })
    }
}

// Viagens e km da semana (das viagens fechadas que estão no aparelho).
@Composable
private fun ResumoSemana(minhas: List<ViagemEntity>, modifier: Modifier = Modifier) {
    val desde = LocalDate.now().minusDays(6)
    val daSemana = minhas.filter { v ->
        val data = dataDaApi(v.dataFechamento ?: v.dataAbertura)
        data != null && !data.isBefore(desde)
    }
    val km = daSemana.sumOf { it.kmRodados() ?: 0 }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FfIndicador("Viagens em 7 dias", "${daSemana.size}", Modifier.weight(1f), icone = FfIcons.Rota, tom = Tom.INFO)
        FfIndicador("Km rodados em 7 dias", kmViagem(km), Modifier.weight(1f), icone = FfIcons.Hodometro, tom = Tom.ALERTA)
    }
}

// Botão quadrado grande com ícone, título e uma linha de apoio.
@Composable
private fun BotaoGrande(titulo: String, apoio: String, icone: ImageVector, tom: Tom, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    Column(
        modifier
            .heightIn(min = 112.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(cores.superficie)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        com.fleetflow.mobile.ui.components.FfBolha(icone, tom, tamanho = 44.dp, tamanhoIcone = 24.dp)
        Spacer(Modifier.height(12.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = cores.tinta)
        Text(apoio, style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
    }
}
