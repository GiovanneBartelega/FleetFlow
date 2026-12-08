package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfGrupo
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.FfSegmentado
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

// Categorias de entrada e saída. As do sistema não podem ser alteradas; o Gestor só lê.
@Composable
fun CategoriasScreen(onVoltarClick: () -> Unit, somenteLeitura: Boolean = false) {
    BackHandler { onVoltarClick() }
    val scope = rememberCoroutineScope()
    var nomeNovo by remember { mutableStateOf("") }
    var tipoNovo by remember { mutableIntStateOf(0) }     // 0 = Saída, 1 = Entrada
    var aba by remember { mutableIntStateOf(0) }
    var erro by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    suspend fun execute(action: suspend () -> Unit) {
        busy = true
        erro = null
        runCatching { action() }.onFailure { erro = it.message }
        busy = false
    }
    LaunchedEffect(Unit) { execute { FinanceRepository.catalogs() } }

    val saidas = FinanceRepository.categorias.filter { it.tipo != "Entrada" }
    val entradas = FinanceRepository.categorias.filter { it.tipo == "Entrada" }
    val lista = if (aba == 0) saidas else entradas

    TelaCadastroSimples(
        titulo = "Categorias",
        subtitulo = "${FinanceRepository.categorias.size} cadastradas",
        onVoltar = onVoltarClick,
        busy = busy,
        erro = erro,
        formulario = if (somenteLeitura) null else {
            {
                FfCampo(nomeNovo, { nomeNovo = it.take(60) }, "Nome da categoria", icone = FfIcons.Categoria)
                FfSegmentado(listOf("Saída", "Entrada"), tipoNovo, { tipoNovo = it })
                FfBotao(
                    "Adicionar categoria",
                    {
                        if (nomeNovo.isNotBlank()) {
                            scope.launch {
                                execute {
                                    FinanceRepository.createCat(nomeNovo.trim(), if (tipoNovo == 1) "Entrada" else "Saida")
                                    nomeNovo = ""
                                    aba = tipoNovo
                                }
                            }
                        }
                    },
                    Modifier.fillMaxWidth(),
                    icone = FfIcons.Mais,
                    enabled = nomeNovo.isNotBlank() && !busy,
                )
            }
        },
    ) {
        FfSegmentado(listOf("Saídas (${saidas.size})", "Entradas (${entradas.size})"), aba, { aba = it })
        if (lista.isEmpty() && !busy) {
            FfVazio("Nenhuma categoria", "Cadastre a primeira acima.", icone = FfIcons.Categoria)
        } else {
            FfGrupo {
                lista.forEachIndexed { i, c ->
                    if (i > 0) FfDivisor(inicio = 72.dp)
                    LinhaCadastro(
                        titulo = c.titulo,
                        subtitulo = if (c.tipo == "Entrada") "Entrada" else "Saída",
                        icone = if (c.tipo == "Entrada") FfIcons.SetaSubindo else FfIcons.SetaDescendo,
                        tom = if (c.tipo == "Entrada") Tom.ENTRADA else Tom.NEUTRO,
                        doSistema = c.ehSistema,
                        somenteLeitura = somenteLeitura,
                        rotuloEdicao = "Nome da categoria",
                        onEditar = { nome -> scope.launch { execute { FinanceRepository.editCat(c.id, nome) } } },
                        onExcluir = { scope.launch { execute { FinanceRepository.deleteCat(c.id) } } },
                    )
                }
            }
        }
    }
}

// Esqueleto comum de Categorias e Formas de pagamento: topo, formulário de inclusão e lista.
@Composable
internal fun TelaCadastroSimples(
    titulo: String,
    subtitulo: String?,
    onVoltar: () -> Unit,
    busy: Boolean,
    erro: String?,
    formulario: (@Composable () -> Unit)?,
    lista: @Composable () -> Unit,
) {
    val cores = FfTheme.cores
    Column(Modifier.fillMaxSize()) {
        FfTopo(titulo, subtitulo = subtitulo, onVoltar = onVoltar)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = cores.destaque, trackColor = cores.linha)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MargemTela)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                erro?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }
                if (formulario != null) {
                    FfCartao(Modifier.fillMaxWidth().ffEntrada(0)) {
                        FfRotuloGrupo("Novo cadastro")
                        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { formulario() }
                    }
                } else {
                    FfAviso("Você pode consultar, mas não alterar estes cadastros.", tom = Tom.INFO, icone = FfIcons.Cadeado)
                }
                Column(Modifier.ffEntrada(1), verticalArrangement = Arrangement.spacedBy(12.dp)) { lista() }
            }
        }
    }
}

// Linha de um cadastro com editar e excluir (ou o selo "Padrão" nos itens do sistema).
@Composable
internal fun LinhaCadastro(
    titulo: String,
    subtitulo: String?,
    icone: ImageVector,
    tom: Tom,
    doSistema: Boolean,
    somenteLeitura: Boolean,
    rotuloEdicao: String,
    onEditar: (String) -> Unit,
    onExcluir: () -> Unit,
) {
    val cores = FfTheme.cores
    var editando by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    var nome by remember(titulo) { mutableStateOf(titulo) }
    FfLinha(
        titulo = titulo,
        subtitulo = subtitulo,
        icone = icone,
        tom = tom,
        final = {
            when {
                doSistema -> FfSelo("Padrão", Tom.NEUTRO, icone = FfIcons.Cadeado)
                somenteLeitura -> Unit
                else -> Row {
                    FfBotaoIcone(FfIcons.Editar, "Editar $titulo", { nome = titulo; editando = true })
                    FfBotaoIcone(FfIcons.Lixeira, "Excluir $titulo", { excluir = true }, cor = cores.saidaTinta)
                }
            }
        },
    )
    if (editando) {
        AlertDialog(
            onDismissRequest = { editando = false },
            containerColor = cores.superficie,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Editar", style = MaterialTheme.typography.titleLarge, color = cores.tinta) },
            text = { FfCampo(nome, { nome = it.take(60) }, rotuloEdicao) },
            confirmButton = {
                FfBotao("Salvar", { editando = false; onEditar(nome.trim()) }, enabled = nome.isNotBlank())
            },
            dismissButton = { FfBotao("Cancelar", { editando = false }, estilo = EstiloBotao.TEXTO) },
        )
    }
    if (excluir) {
        FfConfirmar(
            titulo = "Excluir cadastro?",
            mensagem = "“$titulo” será excluído dos cadastros.",
            confirmar = "Excluir",
            onConfirmar = { excluir = false; onExcluir() },
            onCancelar = { excluir = false },
        )
    }
}
