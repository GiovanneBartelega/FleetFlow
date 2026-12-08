package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.repository.AlertaFrota
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.GravidadeAlerta
import com.fleetflow.mobile.data.repository.RegrasAlertas
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfChip
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfFiltros
import com.fleetflow.mobile.ui.components.FfIndicador
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.atualizadoEm
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

// Alertas da frota calculados no aparelho com os dados de cada veículo: licenciamento e
// seguro vencendo (30 dias) e manutenção pelo km (500 km). Funciona sem internet.
@Composable
fun AlertasScreen(incluirOrdens: Boolean = true, onVoltar: (() -> Unit)? = null) {
    if (onVoltar != null) BackHandler { onVoltar() }
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    var filtro by rememberSaveable { mutableStateOf("") }   // "", "doc", "man"
    var erro by remember { mutableStateOf<String?>(null) }

    suspend fun carregar() {
        erro = null
        runCatching { FrotaRepository.carregar(incluirOrdens = incluirOrdens) }
            .onFailure { if (it !is java.io.IOException) erro = it.message }
    }
    LaunchedEffect(Unit) { carregar() }

    val veiculos = FrotaRepository.veiculos.toList()
    val todos = remember(veiculos) { RegrasAlertas.gerar(veiculos) }
    val alertas = todos.filter { a ->
        when (filtro) {
            "doc" -> !a.titulo.startsWith("Manuten")
            "man" -> a.titulo.startsWith("Manuten")
            else -> true
        }
    }
    val urgentes = todos.count { it.gravidade == GravidadeAlerta.VENCIDO }

    Column(Modifier.fillMaxSize()) {
        FfTopo("Alertas", subtitulo = if (todos.isEmpty()) "Nada pedindo atenção" else "${todos.size} pedindo atenção", onVoltar = onVoltar) {
            FfBotaoIcone(FfIcons.Atualizar, "Atualizar", { scope.launch { carregar() } })
        }
        if (FrotaRepository.carregando) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = cores.destaque, trackColor = cores.linha)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "resumo") {
                Row(Modifier.widthIn(max = 720.dp).ffEntrada(0), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FfIndicador("Urgentes", "$urgentes", Modifier.weight(1f), icone = FfIcons.AlertaCirculo, tom = Tom.SAIDA)
                    FfIndicador("Em breve", "${todos.size - urgentes}", Modifier.weight(1f), icone = FfIcons.Relogio, tom = Tom.ALERTA)
                }
            }
            item(key = "filtros") {
                FfFiltros(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    FfChip("Todos", filtro.isEmpty(), { filtro = "" }, contagem = todos.size)
                    FfChip("Documentos", filtro == "doc", { filtro = if (filtro == "doc") "" else "doc" }, icone = FfIcons.Documento)
                    FfChip("Manutenção", filtro == "man", { filtro = if (filtro == "man") "" else "man" }, icone = FfIcons.Manutencao)
                }
            }
            if (FrotaRepository.semConexao) {
                item(key = "offline") {
                    FfAviso(
                        FrotaRepository.salvoEm?.let { "Sem conexão. Alertas calculados com a frota salva ${atualizadoEm(it)}." }
                            ?: "Sem conexão e ainda não há frota salva no aparelho.",
                        Modifier.widthIn(max = 720.dp),
                        tom = Tom.ALERTA,
                        icone = FfIcons.SemSinal,
                    )
                }
            }
            erro?.let { e ->
                item(key = "erro") { FfAviso(e, Modifier.widthIn(max = 720.dp), tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo, acao = "Tentar de novo", onAcao = { scope.launch { carregar() } }) }
            }
            if (veiculos.isEmpty() && FrotaRepository.carregando) {
                items(3, key = { "esq$it" }) { FfEsqueleto(Modifier.widthIn(max = 720.dp).fillMaxWidth().height(72.dp), RoundedCornerShape(16.dp)) }
            } else if (alertas.isEmpty()) {
                item(key = "vazio") {
                    FfVazio(
                        titulo = "Tudo em dia",
                        mensagem = "Nenhum documento vencendo e nenhuma manutenção perto do limite.",
                        icone = FfIcons.CheckCirculo,
                    )
                }
            }
            val grupos = alertas.groupBy { it.gravidade }
            listOf(GravidadeAlerta.VENCIDO, GravidadeAlerta.ATENCAO).forEach { g ->
                val doGrupo = grupos[g].orEmpty()
                if (doGrupo.isNotEmpty()) {
                    item(key = "titulo-$g") {
                        Text(
                            if (g == GravidadeAlerta.VENCIDO) "URGENTE" else "EM BREVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (g == GravidadeAlerta.VENCIDO) cores.saidaTinta else cores.destaqueTinta,
                            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 8.dp, start = 4.dp),
                        )
                    }
                    items(doGrupo, key = { "${it.veiculoId}-${it.titulo}" }) { a -> CartaoAlerta(a, Modifier.widthIn(max = 720.dp)) }
                }
            }
            item(key = "nota") {
                Text(
                    "Documentos avisam com até 30 dias; manutenção, a partir de 500 km do intervalo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cores.tinta3,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun CartaoAlerta(a: AlertaFrota, modifier: Modifier = Modifier) {
    val vencido = a.gravidade == GravidadeAlerta.VENCIDO
    FfCartao(modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        FfLinha(
            titulo = a.titulo,
            subtitulo = a.detalhe,
            icone = if (a.titulo.startsWith("Manuten")) FfIcons.Manutencao else FfIcons.Documento,
            tom = if (vencido) Tom.SAIDA else Tom.ALERTA,
            final = { FfPlaca(a.placa, tamanho = TamanhoPlaca.PEQUENA) },
        )
    }
}
