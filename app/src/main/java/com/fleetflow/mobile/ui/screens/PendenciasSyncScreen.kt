package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.local.AvisoSyncEntity
import com.fleetflow.mobile.data.local.OperacaoSyncEntity
import com.fleetflow.mobile.data.local.SituacaoSync
import com.fleetflow.mobile.data.local.VerboSync
import com.fleetflow.mobile.data.repository.PendenciaSync
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.data.sync.Conectividade
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfBolha
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfLinkTexto
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfSecao
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

// Pendências de sincronização: o que ainda não subiu, o erro de cada item, tentar de novo e
// descartar. Também mostra os avisos da resolução de conflito, quando o app descartou uma
// alteração sozinho. Abre por Mais/Perfil e pelo ícone de sincronização.
@Composable
fun PendenciasSyncScreen(
    podeOperar: Boolean = true,
    onVoltar: () -> Unit,
) {
    BackHandler { onVoltar() }
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    // null até o Room responder, para não mostrar "Tudo sincronizado" antes da hora.
    val pendenciasDoRoom by remember { ViagemRepository.observarPendencias() }.collectAsState(initial = null)
    val pendencias = pendenciasDoRoom.orEmpty()
    val avisos by remember { ViagemRepository.observarAvisos() }.collectAsState(initial = emptyList())
    var descartando by remember { mutableStateOf<PendenciaSync?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    val totalOperacoes = pendencias.sumOf { it.operacoes.size }
    val comProblema = pendencias.count { it.situacao != SituacaoSync.PENDENTE }

    Column(Modifier.fillMaxSize()) {
        FfTopo("Sincronização", subtitulo = "O que ainda não subiu para o servidor", onVoltar = onVoltar)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (pendenciasDoRoom != null) {
                item(key = "resumo") {
                    ResumoSincronizacao(
                        totalOperacoes = totalOperacoes,
                        comProblema = comProblema,
                        mensagem = mensagem,
                        modifier = Modifier.widthIn(max = 720.dp).ffEntrada(0),
                        onEnviarAgora = {
                            ViagemRepository.sincronizarAgora()
                            mensagem = "Enviando o que está na fila."
                        },
                    )
                }
            }
            if (avisos.isNotEmpty()) {
                item(key = "titulo-avisos") {
                    FfSecao(
                        "Avisos",
                        Modifier.widthIn(max = 720.dp),
                        acao = "Limpar avisos",
                        onAcao = { scope.launch { ViagemRepository.dispensarAvisos() } },
                    )
                }
                items(avisos, key = { "aviso-${it.id}" }) { aviso ->
                    CartaoAviso(aviso, Modifier.widthIn(max = 720.dp), onOk = { scope.launch { ViagemRepository.dispensarAviso(aviso.id) } })
                }
            }
            if (pendenciasDoRoom != null && pendencias.isEmpty()) {
                item(key = "vazio") {
                    FfVazio(
                        titulo = "Tudo sincronizado",
                        mensagem = "Nenhuma alteração deste aparelho está esperando para subir.",
                        icone = FfIcons.Sincronizado,
                    )
                }
            } else if (pendencias.isNotEmpty()) {
                item(key = "titulo-fila") { FfSecao("Esperando para subir", Modifier.widthIn(max = 720.dp)) }
                items(pendencias, key = { it.registroId }) { pendencia ->
                    CartaoPendencia(
                        pendencia = pendencia,
                        podeOperar = podeOperar,
                        modifier = Modifier.widthIn(max = 720.dp),
                        onTentarDeNovo = {
                            scope.launch {
                                ViagemRepository.tentarDeNovo(pendencia.registroId)
                                mensagem = "A viagem voltou para a fila de envio."
                            }
                        },
                        onDescartar = { descartando = pendencia },
                    )
                }
            }
        }
    }

    descartando?.let { pendencia ->
        FfConfirmar(
            titulo = "Descartar alterações?",
            mensagem = if (pendencia.viagem?.idServidor == null) {
                "Esta viagem não chegou ao servidor e será apagada deste aparelho."
            } else {
                "As alterações que não subiram serão apagadas e a viagem volta a mostrar o que está no servidor."
            },
            confirmar = "Descartar",
            onConfirmar = {
                descartando = null
                scope.launch {
                    ViagemRepository.descartarAlteracoes(pendencia.registroId)
                    ViagemRepository.carregar()
                }
            },
            onCancelar = { descartando = null },
        )
    }
}

// Ícone grande + frase: sincronizado, sincronizando, sem conexão ou com pendências.
@Composable
private fun ResumoSincronizacao(totalOperacoes: Int, comProblema: Int, mensagem: String?, modifier: Modifier, onEnviarAgora: () -> Unit) {
    val cores = FfTheme.cores
    val online = Conectividade.online
    data class Estado(val icone: ImageVector, val tom: Tom, val titulo: String, val texto: String)
    val e = when {
        !online -> Estado(FfIcons.SemNuvem, Tom.ALERTA, "Sem conexão", "As alterações ficam salvas no aparelho e sobem quando a internet voltar.")
        ViagemRepository.enviando -> Estado(FfIcons.Enviando, Tom.INFO, "Enviando", "Mandando a fila para o servidor…")
        totalOperacoes == 0 -> Estado(FfIcons.Sincronizado, Tom.ENTRADA, "Tudo sincronizado", "Nada esperando para subir.")
        comProblema > 0 -> Estado(
            FfIcons.AlertaCirculo, Tom.SAIDA, "Precisa de atenção",
            if (comProblema == 1) "1 viagem não conseguiu subir." else "$comProblema viagens não conseguiram subir.",
        )
        else -> Estado(
            FfIcons.Enviando, Tom.ALERTA, "Na fila",
            if (totalOperacoes == 1) "1 alteração esperando para subir." else "$totalOperacoes alterações esperando para subir.",
        )
    }
    FfCartao(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FfBolha(e.icone, e.tom, tamanho = 52.dp, tamanhoIcone = 26.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(e.titulo, style = MaterialTheme.typography.titleMedium, color = cores.tinta)
                Text(e.texto, style = MaterialTheme.typography.bodyMedium, color = cores.tinta2)
            }
        }
        if (mensagem != null) {
            Spacer(Modifier.height(10.dp))
            Text(mensagem, style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
        }
        if (totalOperacoes > 0) {
            Spacer(Modifier.height(14.dp))
            FfBotao(
                "Enviar agora",
                onEnviarAgora,
                Modifier.fillMaxWidth(),
                icone = FfIcons.Enviando,
                enabled = online && !ViagemRepository.enviando,
                carregando = ViagemRepository.enviando,
            )
        }
    }
}

@Composable
private fun CartaoAviso(aviso: AvisoSyncEntity, modifier: Modifier, onOk: () -> Unit) {
    val cores = FfTheme.cores
    FfCartao(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            FfBolha(FfIcons.Info, Tom.INFO, tamanho = 36.dp, tamanhoIcone = 18.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(aviso.titulo, style = MaterialTheme.typography.titleSmall, color = cores.tinta)
                Text(aviso.mensagem, style = MaterialTheme.typography.bodyMedium, color = cores.tinta2)
                Text(dataHoraLocal(aviso.criadoEm), style = MaterialTheme.typography.labelSmall, color = cores.tinta3)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            FfLinkTexto("Entendi", onOk, icone = null)
        }
    }
}

@Composable
private fun CartaoPendencia(
    pendencia: PendenciaSync,
    podeOperar: Boolean,
    modifier: Modifier,
    onTentarDeNovo: () -> Unit,
    onDescartar: () -> Unit,
) {
    val cores = FfTheme.cores
    val viagem = pendencia.viagem
    val situacao = pendencia.situacao
    FfCartao(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            viagem?.let { FfPlaca(it.veiculoPlaca, tamanho = TamanhoPlaca.PEQUENA); Spacer(Modifier.width(10.dp)) }
            Text(
                viagem?.let { "${it.rotaOrigem} → ${it.rotaDestino}" } ?: "Viagem",
                style = MaterialTheme.typography.titleSmall,
                color = cores.tinta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            when (situacao) {
                SituacaoSync.ERRO -> FfSelo("Erro", Tom.SAIDA)
                SituacaoSync.CONFLITO -> FfSelo("Conflito", Tom.ALERTA)
                else -> FfSelo("Na fila", Tom.INFO)
            }
        }
        viagem?.let {
            Text("Aberta em ${dataHoraViagem(it.dataAbertura)}", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pendencia.operacoes.forEach { operacao -> LinhaOperacao(operacao) }
        }
        val precisaAtencao = situacao == SituacaoSync.ERRO || situacao == SituacaoSync.CONFLITO
        if (podeOperar) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FfBotao("Descartar", onDescartar, Modifier.weight(1f), estilo = EstiloBotao.PERIGO, icone = FfIcons.Lixeira)
                if (precisaAtencao) FfBotao("Tentar de novo", onTentarDeNovo, Modifier.weight(1f), estilo = EstiloBotao.SUAVE, icone = FfIcons.Atualizar)
            }
        }
    }
}

// Uma linha por operação da fila: o que é, em que pé está e o erro, se houver.
@Composable
private fun LinhaOperacao(operacao: OperacaoSyncEntity) {
    val cores = FfTheme.cores
    val (icone, cor) = iconeDaSituacao(operacao.situacao)
    Row(verticalAlignment = Alignment.Top) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.padding(top = 2.dp).size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(nomeDaOperacao(operacao.verbo), style = MaterialTheme.typography.bodyMedium, color = cores.tinta)
            val detalhe = when (operacao.situacao) {
                SituacaoSync.ERRO -> operacao.ultimoErro ?: "A API recusou esta alteração."
                SituacaoSync.CONFLITO -> operacao.ultimoErro ?: "Conflito com o servidor, aguardando revisão."
                else -> if (operacao.tentativas > 0) {
                    "Tentativa ${operacao.tentativas} de ${ViagemRepository.MAX_TENTATIVAS} falhou: " + (operacao.ultimoErro ?: "sem conexão")
                } else {
                    "Salva em ${dataHoraLocal(operacao.criadoEm)}, esperando a conexão."
                }
            }
            Text(detalhe, style = MaterialTheme.typography.bodySmall, color = if (operacao.situacao == SituacaoSync.ERRO) cores.saidaTinta else cores.tinta3)
        }
    }
}

@Composable
private fun iconeDaSituacao(situacao: String): Pair<ImageVector, Color> {
    val cores = FfTheme.cores
    return when (situacao) {
        SituacaoSync.ERRO -> FfIcons.AlertaCirculo to cores.saidaTinta
        SituacaoSync.CONFLITO -> FfIcons.Alerta to cores.destaqueTinta
        else -> FfIcons.Enviando to cores.primariaTinta
    }
}

private fun nomeDaOperacao(verbo: String): String = when (verbo) {
    VerboSync.ABRIR -> "Abertura da viagem"
    VerboSync.CHECKLIST -> "Checklist de saída"
    VerboSync.FECHAR -> "Fechamento da viagem"
    else -> verbo
}
