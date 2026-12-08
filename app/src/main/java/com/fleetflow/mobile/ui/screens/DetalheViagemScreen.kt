package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.local.SituacaoSync
import com.fleetflow.mobile.data.local.ViagemEntity
import com.fleetflow.mobile.data.repository.FalhaPainel
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfGrupo
import com.fleetflow.mobile.ui.components.FfHeroi
import com.fleetflow.mobile.ui.components.FfIndicador
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfSecao
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfValor
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.reais
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme

// Detalhe da viagem: trajeto, datas, hodômetros, checklist, situação da sincronização e,
// para quem vê o financeiro (Administrador e Financeiro), os lançamentos ligados a ela.
@Composable
fun DetalheViagemScreen(
    viagem: ViagemEntity,
    onVoltar: () -> Unit,
    mostrarFinanceiro: Boolean = true,
) {
    val cores = FfTheme.cores
    var movimentacoes by remember(viagem.id) { mutableStateOf<List<Movimentacao>>(emptyList()) }
    var carregandoFinanceiro by remember { mutableStateOf(false) }
    var erroFinanceiro by remember { mutableStateOf<String?>(null) }
    var mensagemOffline by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viagem.idServidor, mostrarFinanceiro) {
        if (!mostrarFinanceiro) return@LaunchedEffect
        movimentacoes = emptyList()
        erroFinanceiro = null
        mensagemOffline = null
        val servidorId = viagem.idServidor
        if (servidorId.isNullOrBlank()) {
            mensagemOffline = "Os lançamentos aparecem depois que a viagem subir para o servidor."
            carregandoFinanceiro = false
            return@LaunchedEffect
        }
        carregandoFinanceiro = true
        runCatching { FinanceRepository.movimentacoesDaViagem(servidorId) }
            .onSuccess { movimentacoes = it }
            .onFailure { erroFinanceiro = FalhaPainel.de(it).mensagem }
        carregandoFinanceiro = false
    }

    val entradas = movimentacoes.filter { it.tipo == Tipo.ENTRADA }.sumOf { it.valorCentavos } / 100.0
    val saidas = movimentacoes.filter { it.tipo == Tipo.SAIDA }.sumOf { it.valorCentavos } / 100.0
    val aberta = viagem.aberta()
    val km = viagem.kmRodados()

    Column(Modifier.fillMaxSize()) {
        FfTopo("Viagem", subtitulo = viagem.rotaNome, onVoltar = onVoltar)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MargemTela)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FfHeroi(Modifier.fillMaxWidth().ffEntrada(0)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FfPlaca(viagem.veiculoPlaca, tamanho = TamanhoPlaca.PEQUENA)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${viagem.veiculoMarca} ${viagem.veiculoModelo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cores.sobreHeroi2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (aberta) FfSelo("Em viagem", Tom.HEROI, icone = FfIcons.Navegacao)
                        else FfSelo("Concluída", Tom.HEROI, icone = FfIcons.Chegada)
                    }
                    Spacer(Modifier.height(16.dp))
                    TrechoViagem(viagem, noHeroi = true)
                    Spacer(Modifier.height(16.dp))
                    Row {
                        DadoHeroi("Saída", quandoViagem(viagem.dataAbertura), Modifier.weight(1f))
                        DadoHeroi(if (aberta) "Chegada" else "Chegou", if (aberta) "Em andamento" else quandoViagem(viagem.dataFechamento), Modifier.weight(1f))
                        DadoHeroi("Rodados", km?.let { "${kmViagem(it)} km" } ?: "—", Modifier.weight(0.8f), fim = true)
                    }
                }

                if (viagem.precisaAtencao()) {
                    FfAviso(
                        viagem.erroSync ?: "Esta viagem não subiu para o servidor.",
                        tom = Tom.SAIDA,
                        icone = FfIcons.AlertaCirculo,
                        titulo = if (viagem.situacaoSync == SituacaoSync.CONFLITO) "Conflito com o servidor" else "Não enviada",
                    )
                } else if (viagem.situacaoSync == SituacaoSync.PENDENTE) {
                    FfAviso(
                        "Salva no aparelho. Sobe sozinha quando houver internet.",
                        tom = Tom.ALERTA,
                        icone = FfIcons.Enviando,
                    )
                }

                FfGrupo(Modifier.ffEntrada(1)) {
                    LinhaDado("Motorista", viagem.motoristaNome, FfIcons.Usuario)
                    FfDivisor(inicio = 72.dp)
                    LinhaDado("Rota", "${viagem.rotaNome} · ${viagem.rotaOrigem} → ${viagem.rotaDestino}", FfIcons.Rota)
                    FfDivisor(inicio = 72.dp)
                    LinhaDado(
                        "Hodômetro",
                        "Saída ${kmViagem(viagem.hodometroInicial)} km" +
                            (viagem.hodometroFinal?.let { " · chegada ${kmViagem(it)} km" } ?: ""),
                        FfIcons.Hodometro,
                    )
                    FfDivisor(inicio = 72.dp)
                    FfLinha(
                        titulo = "Checklist de saída",
                        subtitulo = when {
                            !viagem.checklistRespondido -> "Ainda não respondido"
                            !viagem.checklistLiberado -> "Item obrigatório com problema"
                            else -> "Tudo conforme"
                        },
                        icone = FfIcons.Checklist,
                        tom = when {
                            !viagem.checklistRespondido -> Tom.ALERTA
                            !viagem.checklistLiberado -> Tom.SAIDA
                            else -> Tom.ENTRADA
                        },
                    )
                    viagem.observacao?.takeIf { it.isNotBlank() }?.let { obs ->
                        FfDivisor(inicio = 72.dp)
                        LinhaDado("Observação", obs, FfIcons.Texto)
                    }
                    FfDivisor(inicio = 72.dp)
                    LinhaDado("Código", viagem.idServidor ?: viagem.id, FfIcons.Info)
                }

                if (mostrarFinanceiro) {
                    FfSecao("Financeiro da viagem", subtitulo = "Lançamentos ligados a esta viagem")
                    when {
                        mensagemOffline != null -> FfAviso(mensagemOffline!!, tom = Tom.INFO, icone = FfIcons.SemNuvem)
                        carregandoFinanceiro -> FfEsqueleto(Modifier.fillMaxWidth().height(120.dp), RoundedCornerShape(20.dp))
                        erroFinanceiro != null -> FfAviso(erroFinanceiro!!, tom = Tom.ALERTA, icone = FfIcons.AlertaCirculo)
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FfIndicador("Entradas", reais(entradas), Modifier.weight(1f), icone = FfIcons.SetaSubindo, tom = Tom.ENTRADA)
                                FfIndicador("Saídas", reais(saidas), Modifier.weight(1f), icone = FfIcons.SetaDescendo, tom = Tom.SAIDA)
                            }
                            val resultado = entradas - saidas
                            FfGrupo {
                                FfLinha(
                                    titulo = "Resultado da viagem",
                                    icone = if (resultado >= 0) FfIcons.Alta else FfIcons.Queda,
                                    tom = if (resultado >= 0) Tom.ENTRADA else Tom.SAIDA,
                                    final = { FfValor(resultado, resultado >= 0) },
                                )
                            }
                            if (movimentacoes.isEmpty()) {
                                Text(
                                    "Nenhum lançamento ligado a esta viagem.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cores.tinta2,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                )
                            } else {
                                FfGrupo {
                                    movimentacoes.forEachIndexed { i, m ->
                                        if (i > 0) FfDivisor(inicio = 72.dp)
                                        val entrada = m.tipo == Tipo.ENTRADA
                                        FfLinha(
                                            titulo = m.descricao,
                                            subtitulo = "${m.categoria} · ${m.formaPagamento} · ${if (m.status == StatusMov.PAGO) "pago" else "pendente"}",
                                            icone = if (entrada) FfIcons.SetaSubindo else FfIcons.SetaDescendo,
                                            tom = if (entrada) Tom.ENTRADA else Tom.NEUTRO,
                                            final = { FfValor(m.valorCentavos / 100.0, entrada) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DadoHeroi(rotulo: String, valor: String, modifier: Modifier = Modifier, fim: Boolean = false) {
    val cores = FfTheme.cores
    Column(modifier, horizontalAlignment = if (fim) Alignment.End else Alignment.Start) {
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = cores.sobreHeroi2)
        Text(valor, style = FfTexto.valor.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = cores.sobreHeroi, maxLines = 2)
    }
}

@Composable
private fun LinhaDado(rotulo: String, valor: String, icone: androidx.compose.ui.graphics.vector.ImageVector) {
    FfLinha(titulo = valor, subtitulo = rotulo, icone = icone, tom = Tom.INFO, linhasSubtitulo = 1)
}
