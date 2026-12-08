package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.local.ViagemEntity
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.data.sync.Conectividade
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfEspacoFab
import com.fleetflow.mobile.ui.components.FfFab
import com.fleetflow.mobile.ui.components.FfSegmentado
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

// Viagens (e Histórico do motorista): abas Em andamento e Concluídas, cartões com a linha
// da rota, selo de sincronização e as ações do dia a dia. Tudo vem do Room primeiro e a API
// atualiza por trás, então a lista abre sem internet.
@Composable
fun ListaViagensScreen(
    usuario: UserResponseDto,
    podeOperar: Boolean,
    podeVerOrdens: Boolean,
    onMessage: (String) -> Unit,
    titulo: String = "Viagens",
    permiteAbrir: Boolean = true,
    abrirNova: Boolean = false,
    onNovaAberta: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val viagensDoRoom by remember { ViagemRepository.observarViagens() }.collectAsState(initial = null)
    val rotas by remember { ViagemRepository.observarRotas() }.collectAsState(initial = emptyList())
    val pendentes by remember { ViagemRepository.observarPendentes() }.collectAsState(initial = 0)
    val avisos by remember { ViagemRepository.observarTotalAvisos() }.collectAsState(initial = 0)
    var verPendencias by rememberSaveable { mutableStateOf(false) }
    var descartando by remember { mutableStateOf<ViagemEntity?>(null) }
    var apagando by remember { mutableStateOf<ViagemEntity?>(null) }
    var exclusaoEmAndamento by remember { mutableStateOf(false) }
    var erroExclusao by remember { mutableStateOf<String?>(null) }

    suspend fun atualizarTudo() {
        runCatching { FrotaRepository.carregar(incluirOrdens = podeVerOrdens) }
        ViagemRepository.carregar()
    }
    LaunchedEffect(Unit) { atualizarTudo() }

    BackHandler(enabled = verPendencias) { verPendencias = false }
    if (verPendencias) {
        PendenciasSyncScreen(podeOperar = podeOperar, onVoltar = { verPendencias = false })
        return
    }

    val viagens = viagensDoRoom.orEmpty()
    FluxoViagem(
        usuario = usuario,
        viagens = viagens,
        onMessage = onMessage,
        pedirAbrir = abrirNova && permiteAbrir && podeOperar,
        onPedidoAtendido = onNovaAberta,
    ) { acoes ->
        ConteudoLista(
            titulo = titulo,
            viagens = viagens,
            lendoAparelho = viagensDoRoom == null,
            rotas = rotas.associateBy { it.id },
            pendentes = pendentes,
            avisos = avisos,
            podeOperar = podeOperar,
            podeApagar = usuario.perfil.nome in listOf("Administrador", "GestorFrota"),
            podeAbrir = permiteAbrir && podeOperar,
            acoes = acoes,
            onAtualizar = { scope.launch { atualizarTudo() } },
            onPendencias = { verPendencias = true },
            onTentarDeNovo = { viagem ->
                scope.launch { ViagemRepository.tentarDeNovo(viagem.id) }
                onMessage("A viagem voltou para a fila de envio.")
            },
            onDescartar = { descartando = it },
            onApagar = { erroExclusao = null; apagando = it },
        )
    }

    descartando?.let { viagem ->
        FfConfirmar(
            titulo = "Descartar alterações?",
            mensagem = if (viagem.idServidor == null) {
                "Esta viagem não chegou ao servidor e será apagada deste aparelho."
            } else {
                "As alterações que não subiram serão apagadas e a viagem volta a mostrar o que está no servidor."
            },
            confirmar = "Descartar",
            onConfirmar = {
                descartando = null
                scope.launch {
                    ViagemRepository.descartarAlteracoes(viagem.id)
                    atualizarTudo()
                }
            },
            onCancelar = { descartando = null },
        )
    }

    apagando?.let { viagem ->
        FfConfirmar(
            titulo = "Apagar viagem?",
            mensagem = "A viagem encerrada ${viagem.rotaOrigem} → ${viagem.rotaDestino} deixará de aparecer nos relatórios. " +
                "Viagens com despesas, receitas ou abastecimentos ativos não podem ser apagadas. Esta ação não altera o hodômetro do veículo.",
            confirmar = "Apagar",
            carregando = exclusaoEmAndamento,
            erro = erroExclusao,
            onConfirmar = {
                exclusaoEmAndamento = true
                erroExclusao = null
                scope.launch {
                    try {
                        ViagemRepository.apagarViagem(viagem.id)
                        apagando = null
                        onMessage("Viagem apagada.")
                        atualizarTudo()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        erroExclusao = e.message ?: "Não foi possível apagar a viagem."
                    } finally {
                        exclusaoEmAndamento = false
                    }
                }
            },
            onCancelar = { if (!exclusaoEmAndamento) apagando = null },
        )
    }
}

@Composable
private fun ConteudoLista(
    titulo: String,
    viagens: List<ViagemEntity>,
    lendoAparelho: Boolean,
    rotas: Map<String, com.fleetflow.mobile.data.local.RotaEntity>,
    pendentes: Int,
    avisos: Int,
    podeOperar: Boolean,
    podeApagar: Boolean,
    podeAbrir: Boolean,
    acoes: AcoesViagem,
    onAtualizar: () -> Unit,
    onPendencias: () -> Unit,
    onTentarDeNovo: (ViagemEntity) -> Unit,
    onDescartar: (ViagemEntity) -> Unit,
    onApagar: (ViagemEntity) -> Unit,
) {
    val cores = FfTheme.cores
    val emAndamento = remember(viagens) { viagens.filter { it.aberta() }.sortedByDescending { it.dataAbertura } }
    val concluidas = remember(viagens) { viagens.filter { !it.aberta() }.sortedByDescending { it.dataFechamento ?: it.dataAbertura } }
    var aba by rememberSaveable { mutableIntStateOf(0) }
    val lista = if (aba == 0) emAndamento else concluidas
    val comProblema = viagens.count { it.precisaAtencao() }
    val colunas = if (larguraJanela() == Largura.COMPACTA) 1 else 2

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            FfTopo(titulo, subtitulo = "${emAndamento.size} em andamento · ${concluidas.size} concluídas") {
                IconeSincronizacao(pendentes, onPendencias)
                com.fleetflow.mobile.ui.components.FfBotaoIcone(FfIcons.Atualizar, "Atualizar", onAtualizar)
            }
            if (ViagemRepository.carregando) {
                LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = cores.destaque, trackColor = cores.linha)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(colunas),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FfSegmentado(
                        listOf("Em andamento (${emAndamento.size})", "Concluídas (${concluidas.size})"),
                        aba,
                        { aba = it },
                        Modifier.widthIn(max = 520.dp),
                    )
                }
                val semRede = !Conectividade.online
                if (semRede || ViagemRepository.semConexao || pendentes > 0 || avisos > 0 || comProblema > 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val conexao = when {
                            semRede -> "Sem conexão. Mostrando as viagens salvas no aparelho."
                            ViagemRepository.semConexao -> "Não foi possível falar com o servidor. Mostrando as viagens salvas no aparelho."
                            else -> ""
                        }
                        val fila = when (pendentes) {
                            0 -> ""
                            1 -> " 1 alteração espera para subir."
                            else -> " $pendentes alterações esperam para subir."
                        }
                        val problema = when (comProblema) {
                            0 -> ""
                            1 -> " 1 viagem precisa de atenção."
                            else -> " $comProblema viagens precisam de atenção."
                        }
                        val aviso = when (avisos) {
                            0 -> ""
                            1 -> " 1 aviso de sincronização."
                            else -> " $avisos avisos de sincronização."
                        }
                        FfAviso(
                            (conexao + fila + problema + aviso).trim(),
                            tom = if (comProblema > 0) Tom.SAIDA else Tom.ALERTA,
                            icone = when {
                                comProblema > 0 -> FfIcons.AlertaCirculo
                                semRede || ViagemRepository.semConexao -> FfIcons.SemNuvem
                                else -> FfIcons.Enviando
                            },
                            acao = if (pendentes > 0 || avisos > 0) "Ver pendências" else null,
                            onAcao = if (pendentes > 0 || avisos > 0) onPendencias else null,
                        )
                    }
                }
                ViagemRepository.erroCarga?.let { mensagem ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfAviso(mensagem, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo, acao = "Tentar de novo", onAcao = onAtualizar)
                    }
                }
                if (lendoAparelho) {
                    items(3) { FfEsqueleto(Modifier.fillMaxWidth().height(170.dp), RoundedCornerShape(20.dp)) }
                } else if (lista.isEmpty() && !ViagemRepository.carregando) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfVazio(
                            titulo = if (aba == 0) "Nenhuma viagem em andamento" else "Nenhuma viagem concluída",
                            mensagem = if (aba == 0 && podeAbrir) "Toque em Nova viagem para registrar a saída de um veículo."
                            else if (aba == 0) "As viagens abertas pelos motoristas aparecem aqui."
                            else "As viagens fechadas aparecem aqui, com os km rodados.",
                            icone = if (aba == 0) FfIcons.Navegacao else FfIcons.Historico,
                            acao = if (aba == 0 && podeAbrir) "Nova viagem" else null,
                            onAcao = if (aba == 0 && podeAbrir) acoes.abrir else null,
                        )
                    }
                }
                items(lista, key = { it.id }) { viagem ->
                    CartaoViagem(
                        viagem = viagem,
                        rota = rotas[viagem.rotaId],
                        modifier = Modifier.ffEntrada(lista.indexOf(viagem).coerceAtMost(6)),
                        podeOperar = podeOperar,
                        podeApagar = podeApagar,
                        onDetalhes = { acoes.detalhe(viagem) },
                        onChecklist = { acoes.checklist(viagem) },
                        onFechar = { acoes.fechar(viagem) },
                        onTentarDeNovo = { onTentarDeNovo(viagem) },
                        onDescartar = { onDescartar(viagem) },
                        onApagar = { onApagar(viagem) },
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) { FfEspacoFab() }
            }
        }
        if (podeAbrir) {
            FfFab(
                "Nova viagem",
                FfIcons.Mais,
                acoes.abrir,
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(MargemTela),
            )
        }
    }
}
