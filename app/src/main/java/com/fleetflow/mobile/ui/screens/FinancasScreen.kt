package com.fleetflow.mobile.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.data.repository.ViagensRepository
import com.fleetflow.mobile.ui.components.AppDropdown
import com.fleetflow.mobile.ui.components.BarraProporcao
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
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.FfSegmentado
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfValor
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.MoneyField
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.dataDaTela
import com.fleetflow.mobile.ui.components.diaRelativo
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.formatMoney
import com.fleetflow.mobile.ui.components.reais
import com.fleetflow.mobile.ui.components.valorApi
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.UUID

// ============================================================
// MODELO (usado também pelo FinanceRepository)
// ============================================================

enum class Tipo {
    ENTRADA,
    SAIDA
}

enum class StatusMov {
    PENDENTE,
    PAGO
}

data class Movimentacao(
    val id: String = UUID.randomUUID().toString(),
    val descricao: String,
    val valorCentavos: Long,
    val tipo: Tipo,
    val categoria: String,
    val formaPagamento: String,
    val data: String,
    val status: StatusMov,
    val dataVencimento: String? = null,
    val dataPagamento: String? = null,
    val comprovanteUri: Uri? = null,
    val syncVersion: Int? = null,
    val criadoEm: Long = System.currentTimeMillis(),
    val viagemId: String? = null
)

object MovimentacaoRepo {
    val itens = mutableStateListOf<Movimentacao>()

    fun clear() {
        FinanceRepository.clear()
    }
}

val CATEGORIAS: List<String>
    get() = FinanceRepository.categorias.map { it.titulo }

val FORMAS: List<String>
    get() = FinanceRepository.formas.map { it.nome }

fun tipoDaCategoria(cat: String): Tipo =
    if (FinanceRepository.categorias.firstOrNull { it.titulo == cat }?.tipo == "Entrada") Tipo.ENTRADA else Tipo.SAIDA

fun centsToBRL(cents: Long): String = "R$ " + formatMoney(cents.toString())

val hoje: String
    get() = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(Date())

// ============================================================
// TELA
// ============================================================

// Finanças 2.0: resumo do filtro, busca, filtros em chips, lista agrupada por dia com
// rolagem contínua e o lançamento em tela cheia. Tocar num lançamento abre as ações.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancasScreen(
    onMessage: (String) -> Unit,
    onCategorias: () -> Unit = {},
    onFormas: () -> Unit = {},
    onDividas: () -> Unit = {},
    abrirNovo: Boolean = false,
    onNovoAberto: () -> Unit = {},
) {
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Movimentacao?>(null) }
    var busy by remember { mutableStateOf(false) }
    var carregandoMais by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busca by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var carregouUmaVez by remember { mutableStateOf(false) }
    var selecionada by remember { mutableStateOf<Movimentacao?>(null) }
    var excluindo by remember { mutableStateOf<Movimentacao?>(null) }
    var menu by remember { mutableStateOf(false) }

    suspend fun load() {
        busy = true
        error = null
        page = 1
        runCatching {
            FinanceRepository.catalogs()
            FinanceRepository.load(1, busca, status, tipo)
        }.onFailure { error = it.message }
        busy = false
        carregouUmaVez = true
    }

    suspend fun carregarMais() {
        if (carregandoMais || busy || page >= FinanceRepository.totalPages) return
        carregandoMais = true
        runCatching { FinanceRepository.load(page + 1, busca, status, tipo, acumular = true) }
            .onSuccess { page += 1 }
            .onFailure { onMessage(it.message ?: "Não foi possível carregar mais lançamentos") }
        carregandoMais = false
    }

    LaunchedEffect(status, tipo) { load() }
    LaunchedEffect(abrirNovo) {
        if (abrirNovo) {
            editing = null
            showForm = true
            onNovoAberto()
        }
    }
    BackHandler(enabled = showForm) {
        showForm = false
        editing = null
    }

    if (showForm) {
        FormularioLancamento(
            initial = editing,
            busy = busy,
            onInvalid = { onMessage("Preencha valor, descrição, categoria, forma de pagamento e datas válidas") },
            onCancel = {
                showForm = false
                editing = null
            },
            onSave = { m ->
                scope.launch {
                    busy = true
                    runCatching { FinanceRepository.save(m) }
                        .onSuccess { id ->
                            m.comprovanteUri?.let { uri ->
                                runCatching { FinanceRepository.upload(id, uri) }
                                    .onFailure { onMessage("Lançamento salvo. Comprovante não enviado: ${it.message}") }
                            }
                            showForm = false
                            editing = null
                            onMessage(if (m.syncVersion == null) "Lançamento salvo" else "Lançamento atualizado")
                            runCatching { FinanceRepository.load(1, busca, status, tipo); page = 1 }
                                .onFailure { onMessage("Salvo. Falha ao atualizar a lista: ${it.message}") }
                        }
                        .onFailure { onMessage(it.message ?: "Falha ao salvar") }
                    busy = false
                }
            },
        )
        return
    }

    val itens = MovimentacaoRepo.itens
    val listState = rememberLazyListState()
    // Rolagem contínua: perto do fim, busca a próxima página.
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val ultimo = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            ultimo >= info.totalItemsCount - 4
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { carregarMais() }
    }
    val grupos by remember {
        derivedStateOf {
            itens.groupBy { dataDaTela(it.data) }.entries.toList()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            FfTopo(
                "Finanças",
                subtitulo = FinanceRepository.saldo?.let { "Saldo em caixa ${reais(valorApi(it.saldoAtual))}" },
            ) {
                FfBotaoIcone(FfIcons.Atualizar, "Atualizar", { scope.launch { load() } })
                Box {
                    FfBotaoIcone(FfIcons.MaisOpcoes, "Cadastros financeiros", { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = cores.superficie) {
                        DropdownMenuItem(
                            text = { Text("Categorias") },
                            leadingIcon = { Icon(FfIcons.Categoria, null) },
                            onClick = { menu = false; onCategorias() },
                        )
                        DropdownMenuItem(
                            text = { Text("Formas de pagamento") },
                            leadingIcon = { Icon(FfIcons.Cartao, null) },
                            onClick = { menu = false; onFormas() },
                        )
                        DropdownMenuItem(
                            text = { Text("Financiamentos") },
                            leadingIcon = { Icon(FfIcons.Banco, null) },
                            onClick = { menu = false; onDividas() },
                        )
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = cores.destaque, trackColor = cores.linha)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "resumo") { ResumoFiltro(Modifier.widthIn(max = 720.dp).ffEntrada(0)) }
                item(key = "busca") {
                    FfCampo(
                        valor = busca,
                        onValor = { busca = it },
                        rotulo = "Buscar pela descrição",
                        icone = FfIcons.Buscar,
                        teclado = KeyboardOptions(imeAction = ImeAction.Search),
                        acoesTeclado = KeyboardActions(onSearch = { focus.clearFocus(); scope.launch { load() } }),
                        modifier = Modifier.widthIn(max = 720.dp),
                        final = if (busca.isNotEmpty()) {
                            { FfBotaoIcone(FfIcons.Fechar, "Limpar busca", { busca = ""; focus.clearFocus(); scope.launch { load() } }) }
                        } else null,
                    )
                }
                item(key = "filtros") {
                    FfFiltros(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                        FfChip("Todos", status.isEmpty() && tipo.isEmpty(), { status = ""; tipo = "" })
                        FfChip("Pendentes", status == "Pendente", { status = if (status == "Pendente") "" else "Pendente" }, icone = FfIcons.Ampulheta)
                        FfChip("Pagos", status == "Pago", { status = if (status == "Pago") "" else "Pago" }, icone = FfIcons.CheckCirculo)
                        FfChip("Entradas", tipo == "Entrada", { tipo = if (tipo == "Entrada") "" else "Entrada" }, icone = FfIcons.SetaSubindo)
                        FfChip("Saídas", tipo == "Saida", { tipo = if (tipo == "Saida") "" else "Saida" }, icone = FfIcons.SetaDescendo)
                    }
                }
                error?.let { msg ->
                    item(key = "erro") {
                        FfAviso(msg, Modifier.widthIn(max = 720.dp), tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo, acao = "Tentar de novo", onAcao = { scope.launch { load() } })
                    }
                }
                if (!carregouUmaVez && itens.isEmpty()) {
                    items(4, key = { "esq$it" }) { FfEsqueleto(Modifier.widthIn(max = 720.dp).fillMaxWidth().height(64.dp), RoundedCornerShape(16.dp)) }
                } else if (itens.isEmpty() && !busy) {
                    item(key = "vazio") {
                        FfVazio(
                            titulo = if (busca.isBlank() && status.isEmpty() && tipo.isEmpty()) "Nenhum lançamento ainda" else "Nada encontrado",
                            mensagem = if (busca.isBlank() && status.isEmpty() && tipo.isEmpty()) "Registre a primeira entrada ou saída pelo botão Lançamento."
                            else "Troque os filtros ou a busca para ver outros lançamentos.",
                            icone = FfIcons.Recibo,
                            acao = "Novo lançamento",
                            onAcao = { editing = null; showForm = true },
                        )
                    }
                }
                grupos.forEach { (dia, doDia) ->
                    item(key = "dia-${dia ?: "sem"}-${doDia.first().id}") {
                        val total = doDia.sumOf { if (it.tipo == Tipo.ENTRADA) it.valorCentavos else -it.valorCentavos } / 100.0
                        Row(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                dia?.let { diaRelativo(it) } ?: "Sem data",
                                style = MaterialTheme.typography.labelLarge,
                                color = cores.tinta2,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                (if (total < 0) "− " else "+ ") + reais(kotlin.math.abs(total)),
                                style = FfTexto.valor.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                                color = if (total < 0) cores.tinta3 else cores.entradaTinta,
                            )
                        }
                    }
                    items(doDia, key = { it.id }) { m ->
                        LinhaLancamento(m, Modifier.widthIn(max = 720.dp), onClick = { selecionada = m })
                    }
                }
                if (carregandoMais) {
                    item(key = "mais") { FfEsqueleto(Modifier.widthIn(max = 720.dp).fillMaxWidth().height(64.dp), RoundedCornerShape(16.dp)) }
                }
                item(key = "fim") { FfEspacoFab() }
            }
        }
        FfFab(
            "Lançamento",
            FfIcons.Mais,
            { editing = null; showForm = true },
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(MargemTela),
            descricao = "Novo lançamento",
        )
    }

    // Ações do lançamento tocado.
    selecionada?.let { m ->
        val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selecionada = null },
            sheetState = estado,
            containerColor = cores.superficie,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = MargemTela).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(m.descricao, style = MaterialTheme.typography.titleLarge, color = cores.tinta, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${m.categoria} · ${m.formaPagamento}", style = MaterialTheme.typography.bodyMedium, color = cores.tinta3, modifier = Modifier.weight(1f))
                    FfValor(m.valorCentavos / 100.0, m.tipo == Tipo.ENTRADA)
                }
                Text(
                    buildString {
                        if (!m.dataVencimento.isNullOrBlank()) append("Vencimento ${m.dataVencimento}")
                        if (m.status == StatusMov.PAGO && !m.dataPagamento.isNullOrBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(if (m.tipo == Tipo.ENTRADA) "recebido em ${m.dataPagamento}" else "pago em ${m.dataPagamento}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cores.tinta3,
                )
                FfDivisor()
                if (m.status == StatusMov.PENDENTE) {
                    FfBotao(
                        if (m.tipo == Tipo.ENTRADA) "Marcar como recebido" else "Marcar como pago",
                        {
                            selecionada = null
                            scope.launch {
                                runCatching { FinanceRepository.pay(m); load() }
                                    .onSuccess { onMessage(if (m.tipo == Tipo.ENTRADA) "Recebimento registrado" else "Pagamento registrado") }
                                    .onFailure { onMessage(it.message ?: "Erro") }
                            }
                        },
                        Modifier.fillMaxWidth(),
                        icone = FfIcons.CheckCirculo,
                        grande = true,
                    )
                }
                FfBotao(
                    "Editar",
                    { selecionada = null; editing = m; showForm = true },
                    Modifier.fillMaxWidth(),
                    estilo = EstiloBotao.CONTORNO,
                    icone = FfIcons.Editar,
                    grande = true,
                )
                FfBotao(
                    "Excluir",
                    { selecionada = null; excluindo = m },
                    Modifier.fillMaxWidth(),
                    estilo = EstiloBotao.TEXTO,
                    icone = FfIcons.Lixeira,
                )
            }
        }
    }

    excluindo?.let { m ->
        FfConfirmar(
            titulo = "Excluir lançamento?",
            mensagem = "${m.descricao} · ${centsToBRL(m.valorCentavos)}",
            confirmar = "Excluir",
            onConfirmar = {
                excluindo = null
                scope.launch {
                    runCatching { FinanceRepository.delete(m); load() }
                        .onSuccess { onMessage("Lançamento excluído") }
                        .onFailure { onMessage(it.message ?: "Erro") }
                }
            },
            onCancelar = { excluindo = null },
        )
    }
}

// Entradas x saídas do filtro atual (totais que a API devolve com a página).
@Composable
private fun ResumoFiltro(modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    val entradas = valorApi(FinanceRepository.totais?.entradas)
    val saidas = valorApi(FinanceRepository.totais?.saidas)
    FfCartao(modifier.fillMaxWidth()) {
        Row {
            Column(Modifier.weight(1f)) {
                Text("Entradas", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                Text(reais(entradas), style = FfTexto.valor, color = cores.entradaTinta, maxLines = 1)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("Saídas", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
                Text(reais(saidas), style = FfTexto.valor, color = cores.tinta, maxLines = 1)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (entradas + saidas > 0) {
            BarraProporcao(listOf(entradas.toFloat() to cores.serieEntrada, saidas.toFloat() to cores.serieSaida), altura = 10.dp)
        } else {
            BarraProporcao(listOf(1f to cores.afundado), altura = 10.dp)
        }
    }
}

// Uma linha da lista: ícone pelo tipo, descrição, categoria e forma, valor e situação.
@Composable
private fun LinhaLancamento(m: Movimentacao, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val entrada = m.tipo == Tipo.ENTRADA
    val vencimento = dataDaTela(m.dataVencimento)
    val atrasado = m.status == StatusMov.PENDENTE && vencimento != null && vencimento.isBefore(LocalDate.now())
    FfCartao(modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(0.dp)) {
        FfLinha(
            titulo = m.descricao,
            subtitulo = "${m.categoria} · ${m.formaPagamento}",
            icone = if (entrada) FfIcons.SetaSubindo else FfIcons.SetaDescendo,
            tom = if (entrada) Tom.ENTRADA else Tom.NEUTRO,
            final = {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FfValor(m.valorCentavos / 100.0, entrada)
                    when {
                        atrasado -> FfSelo("Atrasado", Tom.SAIDA)
                        m.status == StatusMov.PENDENTE -> FfSelo("Pendente", Tom.ALERTA)
                        entrada -> FfSelo("Recebido", Tom.ENTRADA)
                        else -> FfSelo("Pago", Tom.NEUTRO)
                    }
                }
            },
        )
    }
}

// ============================================================
// FORMULÁRIO (tela cheia)
// ============================================================

@Composable
private fun FormularioLancamento(
    initial: Movimentacao?,
    busy: Boolean,
    onInvalid: () -> Unit,
    onCancel: () -> Unit,
    onSave: (Movimentacao) -> Unit,
) {
    val cores = FfTheme.cores
    var viagemSelecionada by remember(initial) { mutableStateOf(initial?.viagemId) }
    LaunchedEffect(Unit) {
        runCatching { FinanceRepository.catalogs() }
        runCatching { ViagensRepository.carregar() }
    }
    fun rotuloViagem(v: com.fleetflow.mobile.data.model.ViagemDto) = "${v.rota.nome} · ${v.veiculo.placa} · ${v.id.take(8)}"
    val opcoesViagem = ViagensRepository.viagens.map { rotuloViagem(it) }
    val nomeViagemSelecionada = ViagensRepository.viagens.firstOrNull { it.id == viagemSelecionada }?.let { rotuloViagem(it) }

    var tipo by remember(initial) { mutableStateOf(initial?.tipo ?: Tipo.SAIDA) }
    var valor by remember(initial) { mutableStateOf(initial?.valorCentavos?.toString() ?: "") }
    var descricao by remember(initial) { mutableStateOf(initial?.descricao ?: "") }
    var categoria by remember(initial) { mutableStateOf(initial?.categoria) }
    var forma by remember(initial) { mutableStateOf(initial?.formaPagamento) }
    var status by remember(initial) { mutableStateOf(initial?.status ?: StatusMov.PENDENTE) }
    var vencimento by remember(initial) { mutableStateOf(initial?.dataVencimento?.takeIf { it.isNotBlank() } ?: hoje) }
    var pagamento by remember(initial) { mutableStateOf(initial?.dataPagamento?.takeIf { it.isNotBlank() } ?: hoje) }
    var comprovante by remember { mutableStateOf<Uri?>(null) }
    var tentouSalvar by remember { mutableStateOf(false) }

    val categoriasDoTipo = FinanceRepository.categorias
        .filter { (it.tipo == "Entrada") == (tipo == Tipo.ENTRADA) }
        .map { it.titulo }
    // Trocar o tipo limpa a categoria que não combina mais.
    LaunchedEffect(tipo, FinanceRepository.categorias.size) {
        val atual = categoria
        if (atual != null && FinanceRepository.categorias.isNotEmpty() && atual !in categoriasDoTipo) categoria = null
    }

    val valorValido = valor.isNotEmpty() && (valor.toLongOrNull() ?: 0) > 0
    val descricaoValida = descricao.isNotBlank()
    val datasValidas = runCatching {
        com.fleetflow.mobile.data.repository.isoDate(vencimento)
        if (status == StatusMov.PAGO) com.fleetflow.mobile.data.repository.isoDate(pagamento)
    }.isSuccess
    val formValido = valorValido && descricaoValida && categoria != null && forma != null && datasValidas

    FfTelaFormulario(
        titulo = if (initial == null) "Novo lançamento" else "Editar lançamento",
        onVoltar = onCancel,
        rodape = {
            FfBotao(
                if (busy) "Salvando..." else "Salvar lançamento",
                onClick = {
                    tentouSalvar = true
                    if (!formValido) {
                        onInvalid()
                        return@FfBotao
                    }
                    onSave(
                        Movimentacao(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            syncVersion = initial?.syncVersion,
                            dataVencimento = vencimento,
                            dataPagamento = if (status == StatusMov.PAGO) pagamento else null,
                            comprovanteUri = comprovante,
                            descricao = descricao.trim(),
                            valorCentavos = valor.toLong(),
                            tipo = tipoDaCategoria(categoria!!),
                            categoria = categoria!!,
                            formaPagamento = forma!!,
                            data = hoje,
                            status = status,
                            viagemId = viagemSelecionada,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Salvar,
                grande = true,
                carregando = busy,
            )
        },
    ) {
        FfSegmentado(
            listOf("Saída", "Entrada"),
            if (tipo == Tipo.SAIDA) 0 else 1,
            { tipo = if (it == 0) Tipo.SAIDA else Tipo.ENTRADA },
        )
        MoneyField(
            value = valor,
            onValueChange = { valor = it },
            label = "Valor",
            isError = tentouSalvar && !valorValido,
            errorText = "Informe um valor maior que zero",
        )
        FfCampo(
            valor = descricao,
            onValor = { descricao = it },
            rotulo = "Descrição",
            placeholder = if (tipo == Tipo.SAIDA) "Ex.: Diesel posto BR — Régis" else "Ex.: Frete Curitiba",
            icone = FfIcons.Texto,
            erro = if (tentouSalvar && !descricaoValida) "Campo obrigatório" else null,
        )
        AppDropdown(
            "Categoria",
            categoriasDoTipo,
            categoria,
            { categoria = it },
            icone = FfIcons.Categoria,
        )
        if (tentouSalvar && categoria == null) {
            Text("Escolha a categoria", style = MaterialTheme.typography.bodySmall, color = cores.saidaTinta)
        }
        AppDropdown(
            "Forma de pagamento",
            FORMAS,
            forma,
            { forma = it },
            icone = FfIcons.Cartao,
        )
        if (tentouSalvar && forma == null) {
            Text("Escolha a forma de pagamento", style = MaterialTheme.typography.bodySmall, color = cores.saidaTinta)
        }

        FfRotuloGrupo("Situação")
        FfSegmentado(
            listOf("Pendente", if (tipo == Tipo.ENTRADA) "Recebido" else "Pago"),
            if (status == StatusMov.PENDENTE) 0 else 1,
            { status = if (it == 0) StatusMov.PENDENTE else StatusMov.PAGO },
        )
        FfCampoData(
            valor = vencimento,
            onValor = { vencimento = it },
            rotulo = "Vencimento",
            erro = if (tentouSalvar && !datasValidas) "Data inválida" else null,
        )
        AnimatedVisibility(
            visible = status == StatusMov.PAGO,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            FfCampoData(
                valor = pagamento,
                onValor = { pagamento = it },
                rotulo = if (tipo == Tipo.ENTRADA) "Data do recebimento" else "Data do pagamento",
            )
        }

        FfRotuloGrupo("Ligações")
        AppDropdown(
            "Viagem (opcional)",
            listOf("Nenhuma") + opcoesViagem,
            nomeViagemSelecionada ?: "Nenhuma",
            { escolhida ->
                viagemSelecionada = if (escolhida == "Nenhuma") null
                else ViagensRepository.viagens.firstOrNull { rotuloViagem(it) == escolhida }?.id
            },
            icone = FfIcons.Rota,
        )
        ComprovanteAnexo(comprovanteUri = comprovante, onComprovanteChange = { comprovante = it })
    }
}
