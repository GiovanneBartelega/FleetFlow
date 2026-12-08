package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.GravidadeAlerta
import com.fleetflow.mobile.data.repository.RegrasAlertas
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.ui.components.BarraProporcao
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfFab
import com.fleetflow.mobile.ui.components.FfHeroi
import com.fleetflow.mobile.ui.components.FfIndicador
import com.fleetflow.mobile.ui.components.FfLegenda
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfSecao
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.atualizadoEm
import com.fleetflow.mobile.ui.components.dataDaApi
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.components.rememberValorAnimado
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.Ambar
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import com.fleetflow.mobile.ui.theme.Marinho
import java.time.LocalDate

// Início do Gestor de frota: a frota agora (em viagem, disponível, na oficina), os números do
// mês, as viagens em andamento e o que pede atenção (documentos e manutenção). Tudo sai do
// que já está no aparelho; a API atualiza por trás.
@Composable
fun HomeGestorScreen(
    usuario: UserResponseDto,
    pendentes: Int,
    onVerViagens: () -> Unit,
    onVerFrota: () -> Unit,
    onVerAlertas: () -> Unit,
    onPendencias: () -> Unit,
    onNovaViagem: () -> Unit,
) {
    val viagens by remember { ViagemRepository.observarViagens() }.collectAsState(initial = emptyList())
    LaunchedEffect(Unit) {
        runCatching { FrotaRepository.carregar(incluirOrdens = true) }
        ViagemRepository.carregar()
    }
    val veiculos = FrotaRepository.veiculos.toList()
    val alertas = remember(veiculos) { RegrasAlertas.gerar(veiculos) }
    val emAndamento = viagens.filter { it.aberta() }.sortedByDescending { it.dataAbertura }
    val inicioMes = LocalDate.now().withDayOfMonth(1)
    val fechadasNoMes = viagens.filter { v ->
        !v.aberta() && dataDaApi(v.dataFechamento)?.let { !it.isBefore(inicioMes) } == true
    }
    val kmMes = fechadasNoMes.sumOf { it.kmRodados() ?: 0 }
    val duasColunas = larguraJanela() != Largura.COMPACTA

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            CabecalhoInicio(usuario, pendentes, alertas.size, onPendencias, onVerAlertas)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = MargemTela).padding(bottom = 104.dp).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 1180.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (duasColunas) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                CartaoFrotaAgora(onVerFrota, Modifier.ffEntrada(0))
                                NumerosDoMes(fechadasNoMes.size, kmMes, emAndamento.size, Modifier.ffEntrada(1))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                ViagensAgora(emAndamento, onVerViagens, Modifier.ffEntrada(1))
                                AtencaoFrota(alertas, onVerAlertas, Modifier.ffEntrada(2))
                            }
                        }
                    } else {
                        CartaoFrotaAgora(onVerFrota, Modifier.ffEntrada(0))
                        NumerosDoMes(fechadasNoMes.size, kmMes, emAndamento.size, Modifier.ffEntrada(1))
                        ViagensAgora(emAndamento, onVerViagens, Modifier.ffEntrada(2))
                        AtencaoFrota(alertas, onVerAlertas, Modifier.ffEntrada(3))
                    }
                }
            }
        }
        FfFab(
            "Nova viagem",
            FfIcons.Mais,
            onNovaViagem,
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(MargemTela),
        )
    }
}

// Situação da frota agora, em uma barra dividida.
@Composable
private fun CartaoFrotaAgora(onVerFrota: () -> Unit, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val veiculos = FrotaRepository.veiculos
    val emViagem = veiculos.count { it.status == "EmViagem" }
    val disponiveis = veiculos.count { it.status == "Disponivel" }
    val oficina = veiculos.count { it.status == "EmManutencao" }
    val inativos = veiculos.count { it.status == "Inativo" }
    val total = veiculos.size
    FfHeroi(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Frota agora", style = MaterialTheme.typography.bodyMedium, color = cores.sobreHeroi2, modifier = Modifier.weight(1f))
            FrotaRepository.salvoEm?.let { salvo ->
                atualizadoEm(salvo)?.let { Text("Atualizado $it", style = MaterialTheme.typography.bodySmall, color = cores.sobreHeroi2) }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (total == 0 && FrotaRepository.carregando) {
            FfEsqueleto(Modifier.fillMaxWidth().height(40.dp), RoundedCornerShape(10.dp))
        } else {
            val animado = rememberValorAnimado(emViagem.toDouble())
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${animado.toInt()}", style = FfTexto.heroi, color = cores.sobreHeroi)
                Text(
                    "  de $total ${if (total == 1) "veículo" else "veículos"} em viagem",
                    style = MaterialTheme.typography.titleMedium,
                    color = cores.sobreHeroi2,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (total > 0) {
            BarraProporcao(
                listOf(
                    emViagem.toFloat() to Ambar.c500,
                    disponiveis.toFloat() to Marinho.c200,
                    oficina.toFloat() to cores.saida,
                    inativos.toFloat() to Marinho.c500,
                ),
                altura = 14.dp,
            )
            Spacer(Modifier.height(12.dp))
            Row {
                LegendaHeroi(Ambar.c500, "Em viagem: $emViagem", Modifier.weight(1f))
                LegendaHeroi(Marinho.c200, "Disponíveis: $disponiveis", Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row {
                LegendaHeroi(cores.saida, "Na oficina: $oficina", Modifier.weight(1f))
                LegendaHeroi(Marinho.c500, "Inativos: $inativos", Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(14.dp))
        com.fleetflow.mobile.ui.components.FfBotao(
            "Ver a frota",
            onVerFrota,
            Modifier.fillMaxWidth(),
            estilo = com.fleetflow.mobile.ui.components.EstiloBotao.DESTAQUE,
            icone = FfIcons.Caminhao,
        )
    }
}

@Composable
private fun LegendaHeroi(cor: androidx.compose.ui.graphics.Color, texto: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(cor))
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = FfTheme.cores.sobreHeroi2, maxLines = 1)
    }
}

// Números do mês: viagens encerradas, km rodados e quantas estão na estrada.
@Composable
private fun NumerosDoMes(viagensMes: Int, kmMes: Int, emAndamento: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FfIndicador("Viagens no mês", "$viagensMes", Modifier.weight(1f), icone = FfIcons.Chegada, tom = Tom.ENTRADA)
        FfIndicador("Km no mês", kmViagem(kmMes), Modifier.weight(1f), icone = FfIcons.Hodometro, tom = Tom.INFO)
        FfIndicador("Na estrada", "$emAndamento", Modifier.weight(1f), icone = FfIcons.Navegacao, tom = Tom.ALERTA)
    }
}

// As viagens abertas agora (até três), com a linha da rota.
@Composable
private fun ViagensAgora(emAndamento: List<com.fleetflow.mobile.data.local.ViagemEntity>, onVerViagens: () -> Unit, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FfSecao("Viagens em andamento", acao = "Ver todas", onAcao = onVerViagens)
        if (emAndamento.isEmpty()) {
            FfCartao(Modifier.fillMaxWidth()) {
                Text("Nenhuma viagem aberta agora.", style = MaterialTheme.typography.bodyMedium, color = cores.tinta2)
            }
        }
        emAndamento.take(3).forEach { v ->
            FfCartao(Modifier.fillMaxWidth(), onClick = onVerViagens) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FfPlaca(v.veiculoPlaca, tamanho = TamanhoPlaca.PEQUENA)
                    Spacer(Modifier.padding(start = 10.dp))
                    Text(v.motoristaNome, style = MaterialTheme.typography.bodySmall, color = cores.tinta2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (!v.checklistOk()) FfSelo("Checklist", Tom.ALERTA, icone = FfIcons.Checklist)
                    else Text("Saída ${quandoViagem(v.dataAbertura)}", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                }
                Spacer(Modifier.height(12.dp))
                TrechoViagem(v)
            }
        }
    }
}

// Documentos e manutenção que vencem ou venceram.
@Composable
private fun AtencaoFrota(alertas: List<com.fleetflow.mobile.data.repository.AlertaFrota>, onVerAlertas: () -> Unit, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val naOficina = FrotaRepository.veiculos.filter { it.status == "EmManutencao" }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FfSecao("Atenção", acao = if (alertas.isNotEmpty()) "Ver alertas" else null, onAcao = onVerAlertas)
        FfCartao(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
            if (alertas.isEmpty() && naOficina.isEmpty()) {
                FfLinha(
                    titulo = "Tudo em dia",
                    subtitulo = "Nenhum documento ou manutenção pedindo atenção",
                    icone = FfIcons.CheckCirculo,
                    tom = Tom.ENTRADA,
                )
            }
            alertas.take(4).forEachIndexed { i, a ->
                if (i > 0) FfDivisor(inicio = 72.dp)
                FfLinha(
                    titulo = "${a.titulo} · ${a.placa}",
                    subtitulo = a.detalhe,
                    icone = if (a.titulo.startsWith("Manuten")) FfIcons.Manutencao else FfIcons.Documento,
                    tom = if (a.gravidade == GravidadeAlerta.VENCIDO) Tom.SAIDA else Tom.ALERTA,
                    onClick = onVerAlertas,
                    final = {
                        FfSelo(
                            if (a.gravidade == GravidadeAlerta.VENCIDO) "Urgente" else "Em breve",
                            if (a.gravidade == GravidadeAlerta.VENCIDO) Tom.SAIDA else Tom.ALERTA,
                        )
                    },
                )
            }
            naOficina.take(3).forEachIndexed { i, v ->
                if (i > 0 || alertas.isNotEmpty()) FfDivisor(inicio = 72.dp)
                FfLinha(
                    titulo = "${placaViagem(v.placa)} na oficina",
                    subtitulo = "${v.marca} ${v.modelo}",
                    icone = FfIcons.Manutencao,
                    tom = Tom.INFO,
                    final = { Icon(FfIcons.ChevronDireita, null, tint = cores.tinta3) },
                )
            }
        }
    }
}
