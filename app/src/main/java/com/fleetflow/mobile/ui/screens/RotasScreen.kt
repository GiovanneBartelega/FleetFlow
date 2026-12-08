package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.model.RotaDto
import com.fleetflow.mobile.data.model.RotaRequestDto
import com.fleetflow.mobile.data.repository.RotasRepository
import com.fleetflow.mobile.data.repository.ViagensRepository
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfEspacoFab
import com.fleetflow.mobile.ui.components.FfFab
import com.fleetflow.mobile.ui.components.FfLinhaRota
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch
import java.io.IOException

// Rotas cadastradas na API. Lista, cadastro, edição e exclusão passam pelo RotasRepository,
// que também atualiza a cópia de rotas do aparelho usada em Abrir viagem.

// Viagens que usam a rota (a API não deixa excluir rota com viagens).
private fun viagensDaRota(r: RotaDto): Int = ViagensRepository.viagens.count { it.rota.id == r.id }

@Composable
fun RotasScreen(somenteLeitura: Boolean = false, onVoltar: (() -> Unit)? = null) {
    if (onVoltar != null) BackHandler { onVoltar() }
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    var busca by remember { mutableStateOf("") }
    var formulario by remember { mutableStateOf<RotaDto?>(null) }
    var criando by remember { mutableStateOf(false) }
    var excluindo by remember { mutableStateOf<RotaDto?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }

    suspend fun recarregar() {
        RotasRepository.carregar()
        runCatching { ViagensRepository.carregar() }
    }
    LaunchedEffect(Unit) { recarregar() }

    if (criando || formulario != null) {
        val inicial = formulario
        FormularioRota(
            inicial = inicial,
            onSalvar = { dados ->
                if (inicial == null) RotasRepository.criar(dados)
                else {
                    // Depois de um conflito, a lista já tem a versão nova: salvar de novo grava
                    // esta por cima, agora sabendo da outra alteração.
                    val maisRecente = RotasRepository.rotas.firstOrNull { it.id == inicial.id } ?: inicial
                    RotasRepository.editar(maisRecente, dados)
                }
            },
            onSalvo = {
                mensagem = if (inicial == null) "Rota cadastrada. Ela já aparece em Abrir viagem." else "Rota atualizada."
                criando = false
                formulario = null
            },
            onCancelar = { criando = false; formulario = null },
        )
        return
    }

    val termo = busca.trim()
    val todas = RotasRepository.rotas
    val lista = todas.filter {
        termo.isEmpty() || it.nome.contains(termo, true) || it.origem.contains(termo, true) || it.destino.contains(termo, true)
    }
    val colunas = if (larguraJanela() == Largura.COMPACTA) 1 else 2

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            FfTopo("Rotas", subtitulo = if (todas.size == 1) "1 rota cadastrada" else "${todas.size} rotas cadastradas", onVoltar = onVoltar)
            if (RotasRepository.carregando) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = cores.destaque, trackColor = cores.linha)
            LazyVerticalGrid(
                columns = GridCells.Fixed(colunas),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FfCampo(busca, { busca = it }, "Buscar por nome, origem ou destino", icone = FfIcons.Buscar, modifier = Modifier.widthIn(max = 720.dp))
                }
                RotasRepository.erro?.let { erro ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfAviso(
                            if (RotasRepository.semConexao && todas.isNotEmpty()) "Sem conexão. Mostrando as rotas carregadas antes." else erro,
                            tom = Tom.ALERTA,
                            icone = FfIcons.SemSinal,
                            acao = "Tentar de novo",
                            onAcao = { scope.launch { recarregar() } },
                        )
                    }
                }
                mensagem?.let { texto ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfAviso(texto, tom = Tom.ENTRADA, icone = FfIcons.CheckCirculo, acao = "OK", onAcao = { mensagem = null })
                    }
                }
                if (todas.isEmpty() && RotasRepository.carregando) {
                    items(3) { FfEsqueleto(Modifier.fillMaxWidth().height(130.dp), RoundedCornerShape(20.dp)) }
                } else if (lista.isEmpty() && RotasRepository.erro == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfVazio(
                            titulo = if (todas.isEmpty()) "Nenhuma rota cadastrada" else "Nenhuma rota encontrada",
                            mensagem = if (todas.isEmpty() && !somenteLeitura) "Cadastre a primeira para os motoristas abrirem viagens." else "Troque a busca.",
                            icone = FfIcons.Mapa,
                            acao = if (todas.isEmpty() && !somenteLeitura) "Nova rota" else null,
                            onAcao = if (todas.isEmpty() && !somenteLeitura) ({ criando = true }) else null,
                        )
                    }
                }
                items(lista, key = { it.id }) { r ->
                    CartaoRota(
                        r,
                        somenteLeitura,
                        Modifier.ffEntrada(lista.indexOf(r).coerceAtMost(6)),
                        onEditar = { formulario = r },
                        onExcluir = { excluindo = r },
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) { FfEspacoFab() }
            }
        }
        if (!somenteLeitura) {
            FfFab("Rota", FfIcons.Mais, { criando = true }, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(MargemTela), descricao = "Nova rota")
        }
    }

    excluindo?.let { alvo ->
        val usadas = viagensDaRota(alvo)
        if (usadas > 0) {
            FfConfirmar(
                titulo = "Rota em uso",
                mensagem = "${alvo.nome} tem $usadas ${if (usadas == 1) "viagem" else "viagens"} e não pode ser excluída: ela continua no histórico das viagens.",
                confirmar = "Entendi",
                onConfirmar = { excluindo = null },
                onCancelar = { excluindo = null },
                perigo = false,
                icone = FfIcons.Info,
            )
        } else {
            FfConfirmar(
                titulo = "Excluir rota?",
                mensagem = "${alvo.nome} será removida e deixa de aparecer em Abrir viagem.",
                confirmar = "Excluir",
                onConfirmar = {
                    excluindo = null
                    scope.launch {
                        mensagem = runCatching { RotasRepository.remover(alvo) }.fold(
                            onSuccess = { "Rota excluída." },
                            onFailure = { erro -> mensagemDeErroRota(erro) },
                        )
                    }
                },
                onCancelar = { excluindo = null },
            )
        }
    }
}

private fun mensagemDeErroRota(erro: Throwable): String = when (erro) {
    is IOException -> "Sem conexão. Cadastro de rotas precisa de internet."
    else -> erro.message ?: "Não foi possível salvar a rota."
}

@Composable
private fun CartaoRota(r: RotaDto, somenteLeitura: Boolean, modifier: Modifier = Modifier, onEditar: () -> Unit, onExcluir: () -> Unit) {
    val cores = FfTheme.cores
    FfCartao(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.nome, style = MaterialTheme.typography.titleMedium, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            FfSelo("${kmViagem(r.distanciaEstimadaKm)} km", Tom.INFO, icone = FfIcons.Hodometro)
        }
        Spacer(Modifier.height(12.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Text("De", style = MaterialTheme.typography.labelSmall, color = cores.tinta3)
                Text(r.origem, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("Para", style = MaterialTheme.typography.labelSmall, color = cores.tinta3)
                Text(r.destino, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(4.dp))
        FfLinhaRota(1f, mostrarCaminhao = false)
        r.descricao?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val usadas = viagensDaRota(r)
            Text(
                if (usadas == 1) "1 viagem nesta rota" else "$usadas viagens nesta rota",
                style = FfTexto.valor.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                color = cores.tinta2,
                modifier = Modifier.weight(1f),
            )
            if (!somenteLeitura) {
                FfBotaoIcone(FfIcons.Editar, "Editar ${r.nome}", onEditar)
                FfBotaoIcone(FfIcons.Lixeira, "Excluir ${r.nome}", onExcluir, cor = cores.saidaTinta)
            }
        }
    }
}

// Formulário em tela cheia: onSalvar chama a API; a tela fica aberta até ela responder e
// mostra o erro se recusar.
@Composable
private fun FormularioRota(
    inicial: RotaDto?,
    onSalvar: suspend (RotaRequestDto) -> Unit,
    onSalvo: () -> Unit,
    onCancelar: () -> Unit,
) {
    BackHandler { onCancelar() }
    val scope = rememberCoroutineScope()
    var nome by remember { mutableStateOf(inicial?.nome ?: "") }
    var origem by remember { mutableStateOf(inicial?.origem ?: "") }
    var destino by remember { mutableStateOf(inicial?.destino ?: "") }
    var distancia by remember { mutableStateOf(inicial?.distanciaEstimadaKm?.toString() ?: "") }
    var descricao by remember { mutableStateOf(inicial?.descricao ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    var salvando by remember { mutableStateOf(false) }

    FfTelaFormulario(
        titulo = if (inicial == null) "Nova rota" else "Editar rota",
        onVoltar = { if (!salvando) onCancelar() },
        rodape = {
            FfBotao(
                if (salvando) "Salvando..." else "Salvar rota",
                onClick = {
                    val dist = distancia.toIntOrNull()
                    val msg = when {
                        nome.isBlank() || origem.isBlank() || destino.isBlank() -> "Preencha nome, origem e destino."
                        origem.trim().equals(destino.trim(), ignoreCase = true) -> "Origem e destino precisam ser diferentes."
                        dist == null || dist <= 0 -> "Informe a distância em km (maior que zero)."
                        RotasRepository.parExiste(origem, destino, inicial?.id) -> "Já existe uma rota com essa origem e destino."
                        else -> null
                    }
                    erro = msg
                    if (msg == null && dist != null) {
                        salvando = true
                        scope.launch {
                            val dados = RotaRequestDto(
                                nome = nome.trim(),
                                origem = origem.trim(),
                                destino = destino.trim(),
                                distanciaEstimadaKm = dist,
                                descricao = descricao.trim().ifBlank { null },
                            )
                            runCatching { onSalvar(dados) }
                                .onSuccess { onSalvo() }
                                .onFailure { erro = mensagemDeErroRota(it) }
                            salvando = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Salvar,
                grande = true,
                carregando = salvando,
            )
        },
    ) {
        erro?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }
        FfCampo(nome, { nome = it.take(100) }, "Nome da rota", placeholder = "Ex.: Sul de Minas – Campinas", icone = FfIcons.Rota)
        FfCampo(origem, { origem = it.take(120) }, "Origem", placeholder = "Ex.: Varginha - MG", icone = FfIcons.Local)
        FfCampo(destino, { destino = it.take(120) }, "Destino", placeholder = "Ex.: Campinas - SP", icone = FfIcons.Chegada)
        FfCampo(
            distancia,
            { distancia = it.filter(Char::isDigit).take(5) },
            "Distância (km)",
            icone = FfIcons.Hodometro,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        FfCampo(descricao, { descricao = it.take(500) }, "Descrição (opcional)", linhaUnica = false)
        if (origem.isNotBlank() && destino.isNotBlank()) {
            FfCartao(Modifier.fillMaxWidth()) {
                Row {
                    Text(origem.trim(), style = MaterialTheme.typography.titleSmall, color = FfTheme.cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(destino.trim(), style = MaterialTheme.typography.titleSmall, color = FfTheme.cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
                FfLinhaRota(1f, mostrarCaminhao = true)
            }
        }
    }
}
