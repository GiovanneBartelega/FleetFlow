package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.model.OrdemServicoDto
import com.fleetflow.mobile.data.model.OrdemServicoRequestDto
import com.fleetflow.mobile.data.model.VeiculoDto
import com.fleetflow.mobile.data.model.VeiculoRequestDto
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.GravidadeAlerta
import com.fleetflow.mobile.data.repository.RegrasAlertas
import com.fleetflow.mobile.data.repository.isoDate
import com.fleetflow.mobile.ui.components.AnelProgresso
import com.fleetflow.mobile.ui.components.AppDropdown
import com.fleetflow.mobile.ui.components.CalendarioEmPortugues
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfCampoData
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfChip
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfEspacoFab
import com.fleetflow.mobile.ui.components.FfFab
import com.fleetflow.mobile.ui.components.FfFiltros
import com.fleetflow.mobile.ui.components.FfGrupo
import com.fleetflow.mobile.ui.components.FfHeroi
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfMedidor
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.FfSecao
import com.fleetflow.mobile.ui.components.FfSegmentado
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.MoneyField
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.atualizadoEm
import com.fleetflow.mobile.ui.components.dataBr
import com.fleetflow.mobile.ui.components.dataDaApi
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.formatMoney
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch
import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private enum class FrotaTela { LISTA, DETALHE, VEICULO, ORDEM }

// Frota e manutenção. Administrador e Gestor cadastram; Financeiro e motorista só consultam.
// Cartões com a placa, a situação e a revisão; o detalhe do veículo reúne documentos,
// revisão e as ordens de serviço dele.
@Composable
fun FrotaScreen(
    podeEditar: Boolean,
    mostrarOrdens: Boolean = true,
    onRotasClick: (() -> Unit)? = null,
    onAlertasClick: (() -> Unit)? = null,
    // Só para quem cadastra motoristas (Administrador e Gestor de frota).
    onMotoristasClick: (() -> Unit)? = null,
    totalAlertas: Int = 0,
    onMessage: (String) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var tela by rememberSaveable { mutableStateOf(FrotaTela.LISTA) }
    var veiculoId by rememberSaveable { mutableStateOf<String?>(null) }
    var editando by rememberSaveable { mutableStateOf(false) }
    var erroCarga by remember { mutableStateOf<String?>(null) }
    var erroFormulario by remember { mutableStateOf<String?>(null) }
    var salvando by remember { mutableStateOf(false) }

    fun recarregar() {
        scope.launch {
            erroCarga = null
            runCatching { FrotaRepository.carregar(incluirOrdens = mostrarOrdens) }
                .onFailure { erroCarga = mensagemDeErroFrota(it) }
        }
    }

    // Roda uma ação na API. Sucesso: volta para onde faz sentido e mostra a confirmação.
    // Erro: no formulário aparece no topo; fora dele, vira mensagem.
    fun executar(confirmacao: String, voltarPara: FrotaTela, acao: suspend () -> Unit) {
        if (salvando) return
        scope.launch {
            salvando = true
            erroFormulario = null
            val resultado = runCatching { acao() }
            salvando = false
            resultado
                .onSuccess {
                    tela = voltarPara
                    onMessage(confirmacao)
                }
                .onFailure { erro ->
                    val mensagem = mensagemDeErroFrota(erro)
                    if (tela == FrotaTela.VEICULO || tela == FrotaTela.ORDEM) erroFormulario = mensagem else onMessage(mensagem)
                }
        }
    }

    LaunchedEffect(mostrarOrdens) {
        erroCarga = null
        runCatching { FrotaRepository.carregar(incluirOrdens = mostrarOrdens) }
            .onFailure { erroCarga = mensagemDeErroFrota(it) }
    }

    BackHandler(enabled = tela != FrotaTela.LISTA) {
        tela = when (tela) {
            FrotaTela.VEICULO -> if (editando && veiculoId != null) FrotaTela.DETALHE else FrotaTela.LISTA
            else -> FrotaTela.LISTA
        }
        erroFormulario = null
    }

    val veiculo = veiculoId?.let { id -> FrotaRepository.veiculos.firstOrNull { it.id == id } }

    val reduzir = FfTheme.reduzirAnimacoes
    AnimatedContent(
        targetState = tela,
        transitionSpec = {
            val d = if (reduzir) 0 else 200
            fadeIn(tween(d)) togetherWith fadeOut(tween(d / 2))
        },
        label = "frota",
    ) { t ->
        when {
            t == FrotaTela.DETALHE && veiculo != null -> DetalheVeiculo(
                veiculo = veiculo,
                podeEditar = podeEditar,
                mostrarOrdens = mostrarOrdens,
                onVoltar = { tela = FrotaTela.LISTA },
                onEditar = { editando = true; erroFormulario = null; tela = FrotaTela.VEICULO },
                onExcluir = { executar("Veículo excluído", FrotaTela.LISTA) { FrotaRepository.excluirVeiculo(veiculo) } },
                onConcluirOrdem = { item, data -> executar("Ordem de serviço concluída", FrotaTela.DETALHE) { FrotaRepository.concluirOrdem(item, data.toString()) } },
                onExcluirOrdem = { item -> executar("Ordem de serviço excluída", FrotaTela.DETALHE) { FrotaRepository.excluirOrdem(item) } },
            )
            t == FrotaTela.VEICULO -> VeiculoFormulario(
                atual = if (editando) veiculo else null,
                erroServidor = erroFormulario,
                salvando = salvando,
                onVoltar = { tela = if (editando && veiculo != null) FrotaTela.DETALHE else FrotaTela.LISTA; erroFormulario = null },
                onSalvar = { body ->
                    val atual = if (editando) veiculo else null
                    executar("Veículo salvo", if (atual != null) FrotaTela.DETALHE else FrotaTela.LISTA) { FrotaRepository.salvarVeiculo(atual, body) }
                },
            )
            t == FrotaTela.ORDEM -> OrdemFormulario(
                veiculos = FrotaRepository.veiculos,
                inicial = veiculo?.takeIf { aceitaOrdem(it) },
                erroServidor = erroFormulario,
                salvando = salvando,
                onVoltar = { tela = FrotaTela.LISTA; erroFormulario = null },
                onSalvar = { body ->
                    executar("Ordem criada. A despesa foi lançada em Finanças.", FrotaTela.LISTA) { FrotaRepository.criarOrdem(body) }
                },
            )
            else -> FrotaLista(
                podeEditar = podeEditar,
                mostrarOrdens = mostrarOrdens,
                erroCarga = erroCarga,
                totalAlertas = totalAlertas,
                onRotasClick = onRotasClick,
                onAlertasClick = onAlertasClick,
                onMotoristasClick = onMotoristasClick,
                onTentarDeNovo = { recarregar() },
                onNovoVeiculo = { veiculoId = null; editando = false; erroFormulario = null; tela = FrotaTela.VEICULO },
                onVeiculo = { veiculoId = it.id; tela = FrotaTela.DETALHE },
                onNovaOrdem = { veiculoId = null; erroFormulario = null; tela = FrotaTela.ORDEM },
                onConcluirOrdem = { item, data -> executar("Ordem de serviço concluída", FrotaTela.LISTA) { FrotaRepository.concluirOrdem(item, data.toString()) } },
                onExcluirOrdem = { item -> executar("Ordem de serviço excluída", FrotaTela.LISTA) { FrotaRepository.excluirOrdem(item) } },
            )
        }
    }
}

// ---------------------------------------------------------------------------------------
// LISTA
// ---------------------------------------------------------------------------------------
@Composable
private fun FrotaLista(
    podeEditar: Boolean,
    mostrarOrdens: Boolean,
    erroCarga: String?,
    totalAlertas: Int,
    onRotasClick: (() -> Unit)?,
    onAlertasClick: (() -> Unit)?,
    onMotoristasClick: (() -> Unit)?,
    onTentarDeNovo: () -> Unit,
    onNovoVeiculo: () -> Unit,
    onVeiculo: (VeiculoDto) -> Unit,
    onNovaOrdem: () -> Unit,
    onConcluirOrdem: (OrdemServicoDto, LocalDate) -> Unit,
    onExcluirOrdem: (OrdemServicoDto) -> Unit,
) {
    val cores = FfTheme.cores
    val veiculos = FrotaRepository.veiculos
    val ordens = FrotaRepository.ordens
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var filtro by rememberSaveable { mutableStateOf("") }
    var busca by rememberSaveable { mutableStateOf("") }
    var ordemParaExcluir by remember { mutableStateOf<OrdemServicoDto?>(null) }
    var ordemParaConcluir by remember { mutableStateOf<OrdemServicoDto?>(null) }
    val alertas = remember(veiculos.toList()) { RegrasAlertas.gerar(veiculos.toList()) }
    val podeAbrirOrdem = veiculos.any { aceitaOrdem(it) }
    val colunas = when (larguraJanela()) {
        Largura.COMPACTA -> 1
        Largura.MEDIA -> 2
        Largura.EXPANDIDA -> 3
    }
    val visiveis = veiculos.filter { v ->
        (filtro.isEmpty() || v.status == filtro) &&
            (busca.isBlank() || v.placa.contains(busca.replace("-", "").trim(), ignoreCase = true) ||
                "${v.marca} ${v.modelo}".contains(busca.trim(), ignoreCase = true))
    }
    val abertas = ordens.count { !it.concluida }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            FfTopo(
                if (mostrarOrdens) "Frota" else "Veículos",
                subtitulo = "${veiculos.size} ${if (veiculos.size == 1) "veículo" else "veículos"} · ${veiculos.count { it.status == "EmViagem" }} em viagem",
            ) {
                if (onMotoristasClick != null) FfBotaoIcone(FfIcons.Usuarios, "Motoristas", onMotoristasClick)
                if (onRotasClick != null) FfBotaoIcone(FfIcons.Mapa, "Rotas", onRotasClick)
                if (onAlertasClick != null) FfBotaoIcone(FfIcons.Sino, "Alertas", onAlertasClick, selo = totalAlertas.takeIf { it > 0 })
            }
            if (FrotaRepository.carregando) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = cores.destaque, trackColor = cores.linha)
            LazyVerticalGrid(
                columns = GridCells.Fixed(colunas),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (mostrarOrdens) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfSegmentado(
                            listOf("Veículos (${veiculos.size})", if (abertas > 0) "Manutenção ($abertas)" else "Manutenção"),
                            aba,
                            { aba = it },
                            Modifier.widthIn(max = 520.dp),
                        )
                    }
                }
                if (FrotaRepository.semConexao) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfAviso(
                            FrotaRepository.salvoEm?.let { "Sem conexão. Mostrando a frota salva no aparelho (${atualizadoEm(it)})." }
                                ?: "Sem conexão e ainda não há frota salva no aparelho.",
                            tom = Tom.ALERTA,
                            icone = FfIcons.SemSinal,
                            acao = "Tentar de novo",
                            onAcao = onTentarDeNovo,
                        )
                    }
                }
                if (erroCarga != null && !FrotaRepository.semConexao) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfAviso(erroCarga, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo, acao = "Tentar de novo", onAcao = onTentarDeNovo)
                    }
                }

                if (aba == 0 || !mostrarOrdens) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FfCampo(busca, { busca = it }, "Buscar placa ou modelo", icone = FfIcons.Buscar, modifier = Modifier.widthIn(max = 720.dp))
                            FfFiltros {
                                FfChip("Todos", filtro.isEmpty(), { filtro = "" }, contagem = veiculos.size)
                                FfChip("Disponíveis", filtro == "Disponivel", { filtro = if (filtro == "Disponivel") "" else "Disponivel" }, contagem = veiculos.count { it.status == "Disponivel" })
                                FfChip("Em viagem", filtro == "EmViagem", { filtro = if (filtro == "EmViagem") "" else "EmViagem" }, contagem = veiculos.count { it.status == "EmViagem" })
                                FfChip("Na oficina", filtro == "EmManutencao", { filtro = if (filtro == "EmManutencao") "" else "EmManutencao" }, contagem = veiculos.count { it.status == "EmManutencao" })
                                FfChip("Inativos", filtro == "Inativo", { filtro = if (filtro == "Inativo") "" else "Inativo" }, contagem = veiculos.count { it.status == "Inativo" })
                            }
                        }
                    }
                    if (veiculos.isEmpty() && FrotaRepository.carregando) {
                        items(3) { FfEsqueleto(Modifier.fillMaxWidth().height(150.dp), RoundedCornerShape(20.dp)) }
                    } else if (visiveis.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            FfVazio(
                                titulo = if (veiculos.isEmpty()) "Nenhum veículo cadastrado" else "Nenhum veículo neste filtro",
                                mensagem = when {
                                    veiculos.isNotEmpty() -> "Troque o filtro ou a busca."
                                    podeEditar -> "Toque em Veículo para cadastrar o primeiro da frota."
                                    else -> "Os veículos cadastrados pelo gestor aparecem aqui."
                                },
                                icone = FfIcons.Caminhao,
                            )
                        }
                    }
                    items(visiveis, key = { it.id }) { v ->
                        CartaoVeiculo(
                            v,
                            alertas.filter { it.veiculoId == v.id },
                            Modifier.ffEntrada(visiveis.indexOf(v).coerceAtMost(6)),
                        ) { onVeiculo(v) }
                    }
                } else {
                    if (podeEditar && veiculos.isNotEmpty() && !podeAbrirOrdem) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            FfAviso("Nenhum veículo pode receber ordem agora: os que estão em viagem ou inativos ficam de fora.", tom = Tom.INFO)
                        }
                    }
                    if (ordens.isEmpty() && !FrotaRepository.carregando) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            FfVazio("Nenhuma ordem de serviço", "As manutenções registradas aparecem aqui.", icone = FfIcons.Manutencao)
                        }
                    }
                    val ordenadas = ordens.sortedWith(compareBy<OrdemServicoDto> { it.concluida }.thenByDescending { it.dataManutencao })
                    items(ordenadas, key = { it.id }) { o ->
                        CartaoOrdem(o, podeEditar, onConcluir = { ordemParaConcluir = o }, onExcluir = { ordemParaExcluir = o })
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { FfEspacoFab() }
            }
        }
        if (podeEditar) {
            val ehManutencao = mostrarOrdens && aba == 1
            FfFab(
                if (ehManutencao) "Ordem" else "Veículo",
                FfIcons.Mais,
                if (ehManutencao) onNovaOrdem else onNovoVeiculo,
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(MargemTela),
                descricao = if (ehManutencao) "Nova ordem de serviço" else "Cadastrar veículo",
            )
        }
    }

    ordemParaExcluir?.let { item ->
        FfConfirmar(
            titulo = "Excluir ordem de serviço?",
            mensagem = "\"${item.descricao}\" sai da lista. A despesa que ela gerou em Finanças não é apagada.",
            confirmar = "Excluir",
            onConfirmar = { ordemParaExcluir = null; onExcluirOrdem(item) },
            onCancelar = { ordemParaExcluir = null },
        )
    }
    ordemParaConcluir?.let { item ->
        val inicio = dataDaApi(item.dataManutencao) ?: LocalDate.now()
        SeletorDeData(
            titulo = "Data de conclusão",
            inicial = if (LocalDate.now().isBefore(inicio)) inicio else LocalDate.now(),
            minima = inicio,
            onConfirmar = { data -> ordemParaConcluir = null; onConcluirOrdem(item, data) },
            onCancelar = { ordemParaConcluir = null },
        )
    }
}

@Composable
private fun SeloStatusVeiculo(status: String) {
    when (status) {
        "Disponivel" -> FfSelo("Disponível", Tom.ENTRADA, icone = FfIcons.Check)
        "EmViagem" -> FfSelo("Em viagem", Tom.INFO, icone = FfIcons.Navegacao)
        "EmManutencao" -> FfSelo("Na oficina", Tom.SAIDA, icone = FfIcons.Manutencao)
        "Inativo" -> FfSelo("Inativo", Tom.NEUTRO)
        else -> FfSelo(status, Tom.NEUTRO)
    }
}

// Cartão do veículo: placa, situação, modelo, hodômetro e a barra da revisão.
@Composable
private fun CartaoVeiculo(v: VeiculoDto, alertas: List<com.fleetflow.mobile.data.repository.AlertaFrota>, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cores = FfTheme.cores
    FfCartao(modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FfPlaca(v.placa)
            Spacer(Modifier.weight(1f))
            SeloStatusVeiculo(v.status)
        }
        Spacer(Modifier.height(12.dp))
        Text("${v.marca} ${v.modelo}", style = MaterialTheme.typography.titleMedium, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${v.anoFabricacao} · ${milhar(v.hodometroAtual)} km · ${v.capacidadeCargaToneladas} t",
            style = MaterialTheme.typography.bodySmall,
            color = cores.tinta3,
        )
        val faltam = RegrasAlertas.kmParaManutencao(v)
        val intervalo = v.intervaloManutencaoKm
        if (faltam != null && intervalo != null && intervalo > 0) {
            Spacer(Modifier.height(12.dp))
            val usado = ((intervalo - faltam).toFloat() / intervalo).coerceIn(0f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Revisão", style = MaterialTheme.typography.bodySmall, color = cores.tinta3, modifier = Modifier.weight(1f))
                Text(
                    if (faltam < 0) "atrasada ${milhar(-faltam)} km" else "em ${milhar(faltam)} km",
                    style = FfTexto.valor.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                    color = when {
                        faltam < 0 -> cores.saidaTinta
                        faltam <= RegrasAlertas.KM_AVISO_MANUTENCAO -> cores.destaqueTinta
                        else -> cores.tinta2
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
            FfMedidor(
                usado,
                cor = when {
                    faltam < 0 -> cores.saida
                    faltam <= RegrasAlertas.KM_AVISO_MANUTENCAO -> cores.destaque
                    else -> cores.primaria
                },
            )
        }
        if (alertas.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val pior = alertas.first()
            FfSelo(
                if (alertas.size > 1) "${pior.titulo} +${alertas.size - 1}" else pior.titulo,
                if (pior.gravidade == GravidadeAlerta.VENCIDO) Tom.SAIDA else Tom.ALERTA,
                icone = FfIcons.Alerta,
            )
        }
    }
}

@Composable
private fun CartaoOrdem(item: OrdemServicoDto, podeEditar: Boolean, onConcluir: () -> Unit, onExcluir: () -> Unit) {
    val cores = FfTheme.cores
    FfCartao(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FfPlaca(item.veiculo.placa, tamanho = TamanhoPlaca.PEQUENA)
            Spacer(Modifier.width(8.dp))
            FfSelo(item.tipo, if (item.tipo == "Corretiva") Tom.ALERTA else Tom.INFO)
            Spacer(Modifier.weight(1f))
            if (item.concluida) FfSelo("Concluída", Tom.ENTRADA, icone = FfIcons.Check) else FfSelo("Aberta", Tom.ALERTA, icone = FfIcons.Ampulheta)
        }
        Spacer(Modifier.height(10.dp))
        Text(item.descricao, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (item.concluida) "Concluída em ${dataBr(item.dataConclusao)}" else "Desde ${dataBr(item.dataManutencao)}" +
                    (item.hodometroNaManutencao?.let { " · ${milhar(it)} km" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
                modifier = Modifier.weight(1f),
            )
            Text(reaisDoTexto(item.valorTotal), style = FfTexto.valor, color = cores.tinta)
        }
        if (podeEditar) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!item.concluida) FfBotao("Concluir", onConcluir, Modifier.weight(1f), estilo = EstiloBotao.SUAVE, icone = FfIcons.CheckCirculo)
                else Spacer(Modifier.weight(1f))
                FfBotaoIcone(FfIcons.Lixeira, "Excluir ordem de serviço", onExcluir, cor = cores.saidaTinta)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// DETALHE DO VEÍCULO
// ---------------------------------------------------------------------------------------
@Composable
private fun DetalheVeiculo(
    veiculo: VeiculoDto,
    podeEditar: Boolean,
    mostrarOrdens: Boolean,
    onVoltar: () -> Unit,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    onConcluirOrdem: (OrdemServicoDto, LocalDate) -> Unit,
    onExcluirOrdem: (OrdemServicoDto) -> Unit,
) {
    val cores = FfTheme.cores
    var confirmarExclusao by remember { mutableStateOf(false) }
    var ordemParaExcluir by remember { mutableStateOf<OrdemServicoDto?>(null) }
    var ordemParaConcluir by remember { mutableStateOf<OrdemServicoDto?>(null) }
    val alertas = RegrasAlertas.gerar(listOf(veiculo))
    val ordens = FrotaRepository.ordens.filter { it.veiculo.id == veiculo.id }.sortedByDescending { it.dataManutencao }

    Column(Modifier.fillMaxSize()) {
        FfTopo(placaViagem(veiculo.placa), subtitulo = "${veiculo.marca} ${veiculo.modelo}", onVoltar = onVoltar) {
            if (podeEditar) {
                FfBotaoIcone(FfIcons.Editar, "Editar veículo", onEditar)
                FfBotaoIcone(FfIcons.Lixeira, "Excluir veículo", { confirmarExclusao = true }, cor = cores.saidaTinta)
            }
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = MargemTela).padding(bottom = 24.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FfHeroi(Modifier.fillMaxWidth().ffEntrada(0)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FfPlaca(veiculo.placa, tamanho = TamanhoPlaca.GRANDE)
                        Spacer(Modifier.weight(1f))
                        SeloStatusVeiculo(veiculo.status)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Hodômetro", style = MaterialTheme.typography.bodySmall, color = cores.sobreHeroi2)
                            Text("${milhar(veiculo.hodometroAtual)} km", style = FfTexto.numero, color = cores.sobreHeroi)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${veiculo.anoFabricacao} · ${veiculo.capacidadeCargaToneladas} t" +
                                    (veiculo.consumoMedioReferenciaKmL?.let { " · ref. $it km/L" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = cores.sobreHeroi2,
                            )
                        }
                        val faltam = RegrasAlertas.kmParaManutencao(veiculo)
                        val intervalo = veiculo.intervaloManutencaoKm
                        if (faltam != null && intervalo != null && intervalo > 0) {
                            val usado = ((intervalo - faltam).toFloat() / intervalo).coerceIn(0f, 1f)
                            AnelProgresso(
                                usado,
                                if (faltam < 0) cores.saida else if (faltam <= RegrasAlertas.KM_AVISO_MANUTENCAO) cores.destaque else cores.sobreHeroi,
                                tamanho = 92.dp,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (faltam < 0) "atrasada" else milhar(faltam), style = FfTexto.valor, color = cores.sobreHeroi)
                                    Text(if (faltam < 0) "${milhar(-faltam)} km" else "km p/ revisão", style = MaterialTheme.typography.labelSmall, color = cores.sobreHeroi2)
                                }
                            }
                        }
                    }
                }

                alertas.forEach { a ->
                    FfAviso(a.detalhe, tom = if (a.gravidade == GravidadeAlerta.VENCIDO) Tom.SAIDA else Tom.ALERTA, icone = FfIcons.Alerta, titulo = a.titulo)
                }

                FfSecao("Documentos")
                FfGrupo {
                    LinhaDocumento("Licenciamento", veiculo.vencimentoLicenciamento)
                    FfDivisor(inicio = 72.dp)
                    LinhaDocumento("Seguro", veiculo.vencimentoSeguro)
                }

                FfSecao("Revisão")
                FfGrupo {
                    FfLinha(
                        titulo = veiculo.intervaloManutencaoKm?.let { "A cada ${milhar(it)} km" } ?: "Intervalo não informado",
                        subtitulo = veiculo.intervaloManutencaoMeses?.let { "ou a cada $it meses" },
                        icone = FfIcons.Manutencao,
                        tom = Tom.INFO,
                    )
                    FfDivisor(inicio = 72.dp)
                    FfLinha(
                        titulo = veiculo.hodometroUltimaManutencao?.let { "${milhar(it)} km" } ?: "Não informada",
                        subtitulo = "Hodômetro na última manutenção",
                        icone = FfIcons.Hodometro,
                        tom = Tom.INFO,
                    )
                }

                if (mostrarOrdens) {
                    FfSecao("Ordens de serviço", subtitulo = if (ordens.isEmpty()) "Nenhuma registrada" else "${ordens.size} registradas")
                    ordens.forEach { o ->
                        CartaoOrdem(o, podeEditar, onConcluir = { ordemParaConcluir = o }, onExcluir = { ordemParaExcluir = o })
                    }
                }
            }
        }
    }

    if (confirmarExclusao) {
        FfConfirmar(
            titulo = "Excluir veículo?",
            mensagem = "${veiculo.marca} ${veiculo.modelo}, placa ${placaViagem(veiculo.placa)}, sai da lista da frota.",
            confirmar = "Excluir",
            onConfirmar = { confirmarExclusao = false; onExcluir() },
            onCancelar = { confirmarExclusao = false },
        )
    }
    ordemParaExcluir?.let { item ->
        FfConfirmar(
            titulo = "Excluir ordem de serviço?",
            mensagem = "\"${item.descricao}\" sai da lista. A despesa que ela gerou em Finanças não é apagada.",
            confirmar = "Excluir",
            onConfirmar = { ordemParaExcluir = null; onExcluirOrdem(item) },
            onCancelar = { ordemParaExcluir = null },
        )
    }
    ordemParaConcluir?.let { item ->
        val inicio = dataDaApi(item.dataManutencao) ?: LocalDate.now()
        SeletorDeData(
            titulo = "Data de conclusão",
            inicial = if (LocalDate.now().isBefore(inicio)) inicio else LocalDate.now(),
            minima = inicio,
            onConfirmar = { data -> ordemParaConcluir = null; onConcluirOrdem(item, data) },
            onCancelar = { ordemParaConcluir = null },
        )
    }
}

@Composable
private fun LinhaDocumento(nome: String, vencimento: String?) {
    val dias = RegrasAlertas.diasAte(vencimento, LocalDate.now())
    FfLinha(
        titulo = nome,
        subtitulo = vencimento?.let { "Vence em ${dataBr(it)}" } ?: "Vencimento não informado",
        icone = FfIcons.Documento,
        tom = when {
            dias == null -> Tom.NEUTRO
            dias < 0 -> Tom.SAIDA
            dias <= RegrasAlertas.DIAS_AVISO_DOCUMENTO -> Tom.ALERTA
            else -> Tom.ENTRADA
        },
        final = {
            when {
                dias == null -> Unit
                dias < 0 -> FfSelo("Vencido", Tom.SAIDA)
                dias <= RegrasAlertas.DIAS_AVISO_DOCUMENTO -> FfSelo("$dias dias", Tom.ALERTA)
                else -> FfSelo("Em dia", Tom.ENTRADA, icone = FfIcons.Check)
            }
        },
    )
}

// ---------------------------------------------------------------------------------------
// FORMULÁRIOS
// ---------------------------------------------------------------------------------------
@Composable
private fun VeiculoFormulario(
    atual: VeiculoDto?,
    erroServidor: String?,
    salvando: Boolean,
    onVoltar: () -> Unit,
    onSalvar: (VeiculoRequestDto) -> Unit,
) {
    var placa by remember(atual) { mutableStateOf(atual?.placa ?: "") }
    var marca by remember(atual) { mutableStateOf(atual?.marca ?: "") }
    var modelo by remember(atual) { mutableStateOf(atual?.modelo ?: "") }
    var ano by remember(atual) { mutableStateOf(atual?.anoFabricacao?.toString() ?: "") }
    var capacidade by remember(atual) { mutableStateOf(atual?.capacidadeCargaToneladas ?: "") }
    var hodometro by remember(atual) { mutableStateOf(atual?.hodometroAtual?.toString() ?: "0") }
    var status by remember(atual) { mutableStateOf(atual?.status ?: "Disponivel") }
    var intervaloKm by remember(atual) { mutableStateOf(atual?.intervaloManutencaoKm?.toString() ?: "") }
    var intervaloMeses by remember(atual) { mutableStateOf(atual?.intervaloManutencaoMeses?.toString() ?: "") }
    var ultimaManutencao by remember(atual) { mutableStateOf(atual?.hodometroUltimaManutencao?.toString() ?: "") }
    var licenciamento by remember(atual) { mutableStateOf(atual?.vencimentoLicenciamento?.let { dataDaApi(it)?.let { d -> dataBr(d) } } ?: "") }
    var seguro by remember(atual) { mutableStateOf(atual?.vencimentoSeguro?.let { dataDaApi(it)?.let { d -> dataBr(d) } } ?: "") }
    var consumo by remember(atual) { mutableStateOf(atual?.consumoMedioReferenciaKmL ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    val statusOpcoes = listOf("Disponivel", "EmViagem", "EmManutencao", "Inativo")

    FfTelaFormulario(
        titulo = if (atual == null) "Novo veículo" else "Editar veículo",
        onVoltar = onVoltar,
        rodape = {
            FfBotao(
                if (salvando) "Salvando..." else "Salvar veículo",
                onClick = {
                    val body = runCatching {
                        VeiculoRequestDto(
                            placa = placa.replace("-", "").trim(),
                            marca = marca.trim(),
                            modelo = modelo.trim(),
                            anoFabricacao = ano.trim().toInt(),
                            capacidadeCargaToneladas = capacidade.trim().replace(',', '.').toDouble(),
                            status = status,
                            hodometroAtual = hodometro.trim().toInt(),
                            intervaloManutencaoKm = intervaloKm.trim().takeIf { it.isNotEmpty() }?.toInt(),
                            intervaloManutencaoMeses = intervaloMeses.trim().takeIf { it.isNotEmpty() }?.toInt(),
                            hodometroUltimaManutencao = ultimaManutencao.trim().takeIf { it.isNotEmpty() }?.toInt(),
                            vencimentoLicenciamento = isoDate(licenciamento),
                            vencimentoSeguro = isoDate(seguro),
                            consumoMedioReferenciaKmL = consumo.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDouble(),
                        )
                    }.getOrElse { erro = "Revise placa, ano, capacidade, hodômetro e as datas."; return@FfBotao }
                    erro = null
                    onSalvar(body)
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Salvar,
                grande = true,
                carregando = salvando,
            )
        },
    ) {
        (erro ?: erroServidor)?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }
        FfRotuloGrupo("Identificação")
        FfCampo(placa, { placa = it.uppercase().take(8) }, "Placa", icone = FfIcons.Caminhao, ajuda = "ABC-1234 ou ABC1D23")
        if (placa.replace("-", "").length == 7) FfPlaca(placa.replace("-", ""))
        FfCampo(marca, { marca = it }, "Marca")
        FfCampo(modelo, { modelo = it }, "Modelo")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FfCampo(ano, { ano = it.filter(Char::isDigit).take(4) }, "Ano", Modifier.weight(1f), teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
            FfCampo(capacidade, { capacidade = it.replace(',', '.') }, "Carga (t)", Modifier.weight(1f), teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        FfCampo(hodometro, { hodometro = it.filter(Char::isDigit).take(9) }, "Hodômetro atual (km)", icone = FfIcons.Hodometro, teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
        FfRotuloGrupo("Situação")
        AppDropdown("Status", statusOpcoes.map { statusLegivel(it) }, statusLegivel(status), { escolhido -> status = statusOpcoes.first { statusLegivel(it) == escolhido } })
        FfRotuloGrupo("Revisão")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FfCampo(intervaloKm, { intervaloKm = it.filter(Char::isDigit).take(7) }, "A cada (km)", Modifier.weight(1f), teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
            FfCampo(intervaloMeses, { intervaloMeses = it.filter(Char::isDigit).take(3) }, "Ou a cada (meses)", Modifier.weight(1f), teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        FfCampo(ultimaManutencao, { ultimaManutencao = it.filter(Char::isDigit).take(9) }, "Hodômetro na última manutenção", teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
        FfRotuloGrupo("Documentos e consumo")
        FfCampoData(licenciamento, { licenciamento = it }, "Vencimento do licenciamento", permitirLimpar = true)
        FfCampoData(seguro, { seguro = it }, "Vencimento do seguro", permitirLimpar = true)
        FfCampo(consumo, { consumo = it.replace(',', '.') }, "Consumo de referência (km/L)", icone = FfIcons.Combustivel, teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    }
}

// Nova ordem de serviço (manutenção). Ao salvar, a API grava a ordem e lança a despesa em
// Finanças na mesma operação.
@Composable
private fun OrdemFormulario(
    veiculos: List<VeiculoDto>,
    inicial: VeiculoDto?,
    erroServidor: String?,
    salvando: Boolean,
    onVoltar: () -> Unit,
    onSalvar: (OrdemServicoRequestDto) -> Unit,
) {
    val disponiveis = veiculos.filter { aceitaOrdem(it) }
    var veiculoRotulo by remember { mutableStateOf(inicial?.let { rotuloVeiculo(it) }) }
    val veiculo = disponiveis.firstOrNull { rotuloVeiculo(it) == veiculoRotulo }
    var data by remember { mutableStateOf(dataBr(LocalDate.now())) }
    var descricao by remember { mutableStateOf("") }
    var tipo by remember { mutableIntStateOf(0) }    // 0 = Preventiva, 1 = Corretiva
    var valorDigitos by remember { mutableStateOf("") }
    var hodometro by remember { mutableStateOf("") }
    var formaNome by remember { mutableStateOf<String?>(null) }
    var tentouSalvar by remember { mutableStateOf(false) }
    var erroCatalogo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (FinanceRepository.formas.isEmpty()) {
            runCatching { FinanceRepository.catalogs() }
                .onFailure { erroCatalogo = "Não foi possível carregar as formas de pagamento. ${mensagemDeErroFrota(it)}" }
        }
    }
    // Ao escolher o veículo, o hodômetro já vem com o valor atual dele.
    LaunchedEffect(veiculo?.id) { if (veiculo != null) hodometro = veiculo.hodometroAtual.toString() }

    val forma = FinanceRepository.formas.firstOrNull { it.nome == formaNome }
    val dataIso = runCatching { isoDate(data) }.getOrNull()
    val erroVeiculo = if (veiculo == null) "Escolha o veículo." else null
    val erroDescricao = if (descricao.isBlank()) "Descreva o serviço." else null
    val erroValor = if ((valorDigitos.toLongOrNull() ?: 0L) <= 0L) "Informe um valor maior que zero." else null
    val erroHodometro = if (hodometro.isNotBlank() && hodometro.toIntOrNull() == null) "Use só números." else null
    val erroForma = if (forma == null) "Escolha a forma de pagamento." else null
    val erroData = if (dataIso == null) "Escolha a data." else null
    val valido = listOf(erroVeiculo, erroDescricao, erroValor, erroHodometro, erroForma, erroData).all { it == null }

    FfTelaFormulario(
        titulo = "Nova ordem de serviço",
        subtitulo = "A despesa entra em Finanças como pendente",
        onVoltar = onVoltar,
        rodape = {
            FfBotao(
                if (salvando) "Salvando..." else "Criar ordem e despesa",
                onClick = {
                    tentouSalvar = true
                    if (valido && veiculo != null && forma != null && dataIso != null) {
                        onSalvar(
                            OrdemServicoRequestDto(
                                veiculoId = veiculo.id,
                                dataManutencao = dataIso,
                                descricao = descricao.trim(),
                                tipo = if (tipo == 0) "Preventiva" else "Corretiva",
                                valorTotal = BigDecimal(valorDigitos).movePointLeft(2).toPlainString(),
                                hodometroNaManutencao = hodometro.toIntOrNull(),
                                formaPagamentoId = forma.id,
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Manutencao,
                grande = true,
                carregando = salvando,
            )
        },
    ) {
        (erroServidor ?: erroCatalogo)?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }
        AppDropdown("Veículo", disponiveis.map { rotuloVeiculo(it) }, veiculoRotulo, { veiculoRotulo = it }, icone = FfIcons.Caminhao)
        ErroDoCampo(if (tentouSalvar) erroVeiculo else null)
        FfSegmentado(listOf("Preventiva", "Corretiva"), tipo, { tipo = it })
        FfCampoData(data, { data = it }, "Data da manutenção", erro = if (tentouSalvar) erroData else null)
        FfCampo(
            descricao,
            { if (it.length <= 200) descricao = it },
            "Descrição do serviço",
            placeholder = "Ex.: Troca de óleo e filtros",
            icone = FfIcons.Texto,
            erro = if (tentouSalvar) erroDescricao else null,
            ajuda = "${descricao.length}/200",
        )
        MoneyField(valorDigitos, { valorDigitos = it }, "Valor total", isError = tentouSalvar && erroValor != null, errorText = erroValor)
        FfCampo(
            hodometro,
            { hodometro = it.filter { c -> c.isDigit() }.take(9) },
            "Hodômetro na manutenção (km)",
            icone = FfIcons.Hodometro,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Number),
            erro = erroHodometro,
            ajuda = "Opcional. Vem com o hodômetro atual do veículo.",
        )
        AppDropdown("Forma de pagamento", FinanceRepository.formas.map { it.nome }, formaNome, { formaNome = it }, icone = FfIcons.Cartao)
        ErroDoCampo(if (tentouSalvar) erroForma else null)
    }
}

@Composable
private fun ErroDoCampo(mensagem: String?) {
    if (mensagem != null) Text(mensagem, color = FfTheme.cores.saidaTinta, style = MaterialTheme.typography.bodySmall)
}

// Calendário do Material 3 com data mínima (conclusão da ordem). Datas do DatePicker em UTC.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorDeData(
    titulo: String,
    inicial: LocalDate,
    minima: LocalDate?,
    onConfirmar: (LocalDate) -> Unit,
    onCancelar: () -> Unit,
) {
    val cores = FfTheme.cores
    CalendarioEmPortugues {
        val minimaMillis = minima?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = inicial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = minimaMillis == null || utcTimeMillis >= minimaMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = onCancelar,
            confirmButton = {
                TextButton(
                    onClick = { estado.selectedDateMillis?.let { onConfirmar(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } },
                    enabled = estado.selectedDateMillis != null,
                ) { Text("Concluir", color = cores.primariaTinta) }
            },
            dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar", color = cores.tinta2) } },
            colors = DatePickerDefaults.colors(containerColor = cores.superficie),
        ) {
            CalendarioEmPortugues {
                DatePicker(
                    state = estado,
                    title = { Text(titulo, Modifier.padding(start = 24.dp, top = 16.dp), color = cores.tinta2) },
                    colors = DatePickerDefaults.colors(
                        containerColor = cores.superficie,
                        selectedDayContainerColor = cores.primaria,
                        selectedDayContentColor = cores.sobrePrimaria,
                        todayDateBorderColor = cores.destaque,
                    ),
                )
            }
        }
    }
}

// ---------- formatação e regras pequenas ----------

// Veículo em viagem ou inativo não recebe ordem de serviço.
private fun aceitaOrdem(v: VeiculoDto) = v.status != "EmViagem" && v.status != "Inativo"

private fun rotuloVeiculo(v: VeiculoDto) = "${placaViagem(v.placa)} · ${v.marca} ${v.modelo}"

private fun statusLegivel(status: String) = when (status) {
    "Disponivel" -> "Disponível"
    "EmViagem" -> "Em viagem"
    "EmManutencao" -> "Em manutenção"
    else -> status
}

// 120000 -> "120.000"
private fun milhar(valor: Int): String = valor.toString().reversed().chunked(3).joinToString(".").reversed()

// "1234.5" (texto decimal da API) -> "R$ 1.234,50"
private fun reaisDoTexto(valor: String): String = runCatching {
    val centavos = BigDecimal(valor).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toBigInteger()
    "R$ " + formatMoney(centavos.toString())
}.getOrDefault("R$ $valor")

// Sem conexão é a falha mais comum no celular; o resto vem da API, já em português.
private fun mensagemDeErroFrota(erro: Throwable): String = when (erro) {
    is IOException -> "Sem conexão com o servidor. Confira a internet e tente de novo."
    else -> erro.message ?: "Algo deu errado. Tente de novo."
}
