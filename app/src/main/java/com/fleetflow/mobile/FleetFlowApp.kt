package com.fleetflow.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fleetflow.mobile.data.auth.TokenManager
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.RegrasAlertas
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.screens.AcessoNegadoScreen
import com.fleetflow.mobile.ui.screens.AlertasScreen
import com.fleetflow.mobile.ui.screens.CategoriasScreen
import com.fleetflow.mobile.ui.screens.FinancasScreen
import com.fleetflow.mobile.ui.screens.FinanciamentoScreen
import com.fleetflow.mobile.ui.screens.FormasPagamentoScreen
import com.fleetflow.mobile.ui.screens.FrotaScreen
import com.fleetflow.mobile.ui.screens.HomeGestorScreen
import com.fleetflow.mobile.ui.screens.HomeScreen
import com.fleetflow.mobile.ui.screens.ItemMais
import com.fleetflow.mobile.ui.screens.ListaViagensScreen
import com.fleetflow.mobile.ui.screens.MaisScreen
import com.fleetflow.mobile.ui.screens.MinhaViagemScreen
import com.fleetflow.mobile.ui.screens.MotoristasScreen
import com.fleetflow.mobile.ui.screens.PendenciasSyncScreen
import com.fleetflow.mobile.ui.screens.RelatoriosScreen
import com.fleetflow.mobile.ui.screens.RotasScreen
import com.fleetflow.mobile.ui.screens.UsuariosScreen
import com.fleetflow.mobile.ui.theme.CorSelo
import com.fleetflow.mobile.ui.theme.FfMovimento
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

enum class Profile { ADMIN, FINANCEIRO, GESTOR, MOTORISTA }

// A API de Dados fornece perfil.nome em português; aqui ele vira o enum da navegação.
// Texto desconhecido vira null, e null não entra no app.
fun profileFromRole(role: String): Profile? = when (role) {
    "Administrador" -> Profile.ADMIN
    "Financeiro" -> Profile.FINANCEIRO
    "GestorFrota" -> Profile.GESTOR
    "OperadorMotorista" -> Profile.MOTORISTA
    else -> null
}

fun nomeDoPerfil(p: Profile): String = when (p) {
    Profile.ADMIN -> "Administrador"
    Profile.FINANCEIRO -> "Financeiro"
    Profile.GESTOR -> "Gestor de frota"
    Profile.MOTORISTA -> "Motorista"
}

// Mesmo nome legível, a partir do texto que a API devolve ("GestorFrota" vira
// "Gestor de frota"). Texto desconhecido aparece como veio.
fun nomeDoPerfil(nomeNaApi: String): String =
    profileFromRole(nomeNaApi)?.let { nomeDoPerfil(it) } ?: nomeNaApi

// Abas do app 2.0. Cada perfil vê só as do seu trabalho (no máximo cinco); o resto fica em Mais.
enum class Screen(val label: String, val icon: ImageVector) {
    HOME("Início", FfIcons.Inicio),
    FINANCAS("Finanças", FfIcons.Carteira),
    FROTA("Frota", FfIcons.Caminhao),
    VIAGENS("Viagens", FfIcons.Rota),
    RELATORIOS("Relatórios", FfIcons.Graficos),
    ALERTAS("Alertas", FfIcons.Sino),
    MAIS("Mais", FfIcons.Grade),
    MINHA_VIAGEM("Viagem", FfIcons.Navegacao),
    HISTORICO("Histórico", FfIcons.Historico),
    PERFIL("Perfil", FfIcons.Usuario),
}

// A REGRA DE PERMISSÃO: quais abas cada perfil enxerga (tabela de Navegação do plano 2.0).
fun tabsFor(profile: Profile): List<Screen> = when (profile) {
    Profile.ADMIN -> listOf(Screen.HOME, Screen.FINANCAS, Screen.FROTA, Screen.VIAGENS, Screen.MAIS)
    Profile.FINANCEIRO -> listOf(Screen.HOME, Screen.FINANCAS, Screen.RELATORIOS, Screen.MAIS)
    Profile.GESTOR -> listOf(Screen.HOME, Screen.FROTA, Screen.VIAGENS, Screen.ALERTAS, Screen.MAIS)
    Profile.MOTORISTA -> listOf(Screen.MINHA_VIAGEM, Screen.HISTORICO, Screen.ALERTAS, Screen.PERFIL)
}

// Quem cadastra e altera veículos, ordens de serviço e rotas. A API dá escrita em
// veículos e manutenção só para Administrador e Gestor de Frota.
fun podeEditarFrota(p: Profile) = p == Profile.ADMIN || p == Profile.GESTOR

// Gestão de usuários: só Administrador, como diz a especificação.
fun podeGerenciarUsuarios(p: Profile) = p == Profile.ADMIN

// Relatório financeiro (transações): Administrador e Financeiro. A especificação deixa o Gestor
// de Frota exportar só o relatório logístico.
fun podeVerRelatorioFinanceiro(p: Profile) = p == Profile.ADMIN || p == Profile.FINANCEIRO

// Telas que abrem por cima das abas (pela tela Mais, por atalhos do Início e da Frota).
enum class Destino { CATEGORIAS, FORMAS, FINANCIAMENTOS, PENDENCIAS, ROTAS, RELATORIOS, ALERTAS, USUARIOS, MOTORISTAS }

@Composable
fun FleetFlowApp(usuario: UserResponseDto, onLogout: () -> Unit) {
    val context = LocalContext.current
    var permissoes by remember(usuario.id) { mutableStateOf<Map<String, String?>>(emptyMap()) }
    LaunchedEffect(usuario.id) { permissoes = TokenManager(context).getPermissoes() }
    val perfil = profileFromRole(usuario.perfil.nome)
    if (perfil == null) {
        // Perfil que o app não conhece: por segurança, não entra.
        AcessoNegadoScreen(onVoltarClick = onLogout)
        return
    }

    val tabs = tabsFor(perfil)
    // O motorista cai direto em Minha viagem; os outros perfis, no Início.
    var atual by rememberSaveable(perfil) { mutableStateOf(tabs.first()) }
    var destino by rememberSaveable { mutableStateOf<Destino?>(null) }
    // Pedido de "novo lançamento" vindo do botão âmbar do Início.
    var pedirNovoLancamento by remember { mutableStateOf(false) }
    // Pedido de "nova viagem" vindo do Início do gestor.
    var pedirNovaViagem by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val mensagem: (String) -> Unit = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
    val pendentes by remember { ViagemRepository.observarPendentes() }.collectAsState(initial = 0)
    // Selo da aba Alertas: recalcula sozinho quando a frota muda.
    val totalAlertas by remember { derivedStateOf { RegrasAlertas.gerar(FrotaRepository.veiculos.toList()).size } }
    var confirmarSaida by remember { mutableStateOf(false) }

    // A frota alimenta o selo de alertas desde a abertura do app.
    LaunchedEffect(perfil) { runCatching { FrotaRepository.carregar(incluirOrdens = podeEditarFrota(perfil) || perfil == Profile.FINANCEIRO) } }

    BackHandler(enabled = destino != null) { destino = null }
    BackHandler(enabled = destino == null && atual != tabs.first()) { atual = tabs.first() }

    val sair: () -> Unit = { if (pendentes > 0) confirmarSaida = true else onLogout() }

    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            icon = { Icon(FfIcons.SemNuvem, null) },
            title = { Text("Sair com alterações pendentes?") },
            text = {
                Text(
                    if (pendentes == 1) "1 alteração ainda não subiu para o servidor e será apagada deste aparelho."
                    else "$pendentes alterações ainda não subiram para o servidor e serão apagadas deste aparelho."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmarSaida = false; onLogout() }) {
                    Text("Sair mesmo assim", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text("Cancelar") } },
        )
    }

    // Itens da tela Mais conforme o perfil (tabela de Navegação do plano 2.0).
    val itensMais = remember(perfil) {
        buildList {
            if (perfil == Profile.ADMIN || perfil == Profile.GESTOR) add(ItemMais.RELATORIOS)
            if (perfil == Profile.ADMIN || perfil == Profile.FINANCEIRO) add(ItemMais.FINANCIAMENTOS)
            if (podeEditarFrota(perfil)) add(ItemMais.ROTAS)
            // Cadastro de motoristas: mesma permissão da API (Administrador e Gestor de frota).
            if (podeEditarFrota(perfil)) add(ItemMais.MOTORISTAS)
            if (podeGerenciarUsuarios(perfil)) add(ItemMais.USUARIOS)
            if (perfil == Profile.ADMIN || perfil == Profile.FINANCEIRO) {
                add(ItemMais.CATEGORIAS)
                add(ItemMais.FORMAS)
                add(ItemMais.ALERTAS)
            }
            add(ItemMais.PENDENCIAS)
        }
    }

    val largura = larguraJanela()
    val compacta = largura == Largura.COMPACTA
    val selecionar: (Screen) -> Unit = { tela -> atual = tela; destino = null }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = FfTheme.cores.fundo,
        bottomBar = {
            if (compacta) {
                BarraInferior(tabs, atual.takeIf { destino == null }, totalAlertas, selecionar)
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Row(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            if (!compacta) {
                TrilhoLateral(tabs, atual.takeIf { destino == null }, totalAlertas, selecionar)
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val reduzir = FfTheme.reduzirAnimacoes
                AnimatedContent(
                    targetState = destino to atual,
                    transitionSpec = {
                        val d = if (reduzir) 0 else FfMovimento.CURTO
                        fadeIn(tween(d)) togetherWith fadeOut(tween(d / 2))
                    },
                    label = "conteudo",
                ) { (dest, aba) ->
                    if (dest != null) {
                        val voltar = { destino = null }
                        when (dest) {
                            Destino.CATEGORIAS -> CategoriasScreen(onVoltarClick = voltar, somenteLeitura = perfil == Profile.GESTOR)
                            Destino.FORMAS -> FormasPagamentoScreen(onVoltarClick = voltar, somenteLeitura = perfil == Profile.GESTOR)
                            Destino.FINANCIAMENTOS -> FinanciamentoScreen(onVoltarClick = voltar)
                            Destino.PENDENCIAS -> PendenciasSyncScreen(podeOperar = perfil != Profile.FINANCEIRO, onVoltar = voltar)
                            Destino.ROTAS -> RotasScreen(somenteLeitura = !podeEditarFrota(perfil), onVoltar = voltar)
                            Destino.RELATORIOS -> RelatoriosScreen(
                                podeFinanceiro = podeVerRelatorioFinanceiro(perfil),
                                onMessage = mensagem,
                                onVoltar = voltar,
                            )
                            Destino.ALERTAS -> AlertasScreen(incluirOrdens = podeEditarFrota(perfil), onVoltar = voltar)
                            Destino.USUARIOS ->
                                if (podeGerenciarUsuarios(perfil)) UsuariosScreen(permissoes = permissoes, onVoltarClick = voltar)
                                else AcessoNegadoScreen(onVoltarClick = voltar)
                            Destino.MOTORISTAS ->
                                if (podeEditarFrota(perfil)) MotoristasScreen(onVoltar = voltar)
                                else AcessoNegadoScreen(onVoltarClick = voltar)
                        }
                    } else {
                        when (aba) {
                            Screen.HOME ->
                                if (perfil == Profile.GESTOR) {
                                    HomeGestorScreen(
                                        usuario = usuario,
                                        pendentes = pendentes,
                                        onVerViagens = { selecionar(Screen.VIAGENS) },
                                        onVerFrota = { selecionar(Screen.FROTA) },
                                        onVerAlertas = { selecionar(Screen.ALERTAS) },
                                        onPendencias = { destino = Destino.PENDENCIAS },
                                        onNovaViagem = { pedirNovaViagem = true; selecionar(Screen.VIAGENS) },
                                    )
                                } else {
                                    HomeScreen(
                                        usuario = usuario,
                                        pendentes = pendentes,
                                        totalAlertas = totalAlertas,
                                        onVerAlertas = { destino = Destino.ALERTAS },
                                        onPendencias = { destino = Destino.PENDENCIAS },
                                        onVerFinancas = { selecionar(Screen.FINANCAS) },
                                        onVerFrota = if (Screen.FROTA in tabs) ({ selecionar(Screen.FROTA) }) else null,
                                        onNovoLancamento = { pedirNovoLancamento = true; selecionar(Screen.FINANCAS) },
                                    )
                                }
                            Screen.FINANCAS -> FinancasScreen(
                                onCategorias = { destino = Destino.CATEGORIAS },
                                onFormas = { destino = Destino.FORMAS },
                                onDividas = { destino = Destino.FINANCIAMENTOS },
                                onMessage = mensagem,
                                abrirNovo = pedirNovoLancamento,
                                onNovoAberto = { pedirNovoLancamento = false },
                            )
                            Screen.FROTA -> FrotaScreen(
                                podeEditar = podeEditarFrota(perfil),
                                mostrarOrdens = podeEditarFrota(perfil),
                                onRotasClick = { destino = Destino.ROTAS },
                                onAlertasClick = { if (Screen.ALERTAS in tabs) selecionar(Screen.ALERTAS) else destino = Destino.ALERTAS },
                                onMotoristasClick = if (podeEditarFrota(perfil)) ({ destino = Destino.MOTORISTAS }) else null,
                                totalAlertas = totalAlertas,
                                onMessage = mensagem,
                            )
                            // Viagens gravadas primeiro no Room e enviadas pela fila de sincronização.
                            Screen.VIAGENS -> ListaViagensScreen(
                                usuario = usuario,
                                podeOperar = perfil != Profile.FINANCEIRO,
                                podeVerOrdens = podeEditarFrota(perfil),
                                onMessage = mensagem,
                                abrirNova = pedirNovaViagem,
                                onNovaAberta = { pedirNovaViagem = false },
                            )
                            Screen.HISTORICO -> ListaViagensScreen(
                                usuario = usuario,
                                podeOperar = true,
                                podeVerOrdens = false,
                                onMessage = mensagem,
                                titulo = "Histórico",
                                permiteAbrir = false,
                            )
                            Screen.MINHA_VIAGEM -> MinhaViagemScreen(
                                usuario = usuario,
                                pendentes = pendentes,
                                onMessage = mensagem,
                                onPendencias = { destino = Destino.PENDENCIAS },
                                onVerHistorico = { selecionar(Screen.HISTORICO) },
                            )
                            Screen.RELATORIOS -> RelatoriosScreen(
                                podeFinanceiro = podeVerRelatorioFinanceiro(perfil),
                                onMessage = mensagem,
                            )
                            Screen.ALERTAS -> AlertasScreen(incluirOrdens = podeEditarFrota(perfil))
                            Screen.MAIS, Screen.PERFIL -> MaisScreen(
                                usuario = usuario,
                                perfil = perfil,
                                itens = if (perfil == Profile.MOTORISTA) listOf(ItemMais.PENDENCIAS) else itensMais,
                                pendentes = pendentes,
                                totalAlertas = totalAlertas,
                                onItem = { item ->
                                    destino = when (item) {
                                        ItemMais.RELATORIOS -> Destino.RELATORIOS
                                        ItemMais.FINANCIAMENTOS -> Destino.FINANCIAMENTOS
                                        ItemMais.ROTAS -> Destino.ROTAS
                                        ItemMais.MOTORISTAS -> Destino.MOTORISTAS
                                        ItemMais.USUARIOS -> Destino.USUARIOS
                                        ItemMais.CATEGORIAS -> Destino.CATEGORIAS
                                        ItemMais.FORMAS -> Destino.FORMAS
                                        ItemMais.ALERTAS -> Destino.ALERTAS
                                        ItemMais.PENDENCIAS -> Destino.PENDENCIAS
                                    }
                                },
                                onSair = sair,
                            )
                        }
                    }
                }
            }
        }
    }
}

// Barra inferior: o item ativo ganha a pílula âmbar suave, o ícone âmbar escuro e o texto forte.
@Composable
private fun BarraInferior(
    tabs: List<Screen>,
    selecionada: Screen?,
    totalAlertas: Int,
    onSelecionar: (Screen) -> Unit,
) {
    val cores = FfTheme.cores
    NavigationBar(containerColor = cores.superficie, tonalElevation = 0.dp) {
        tabs.forEach { aba ->
            val ativa = aba == selecionada
            NavigationBarItem(
                selected = ativa,
                onClick = { onSelecionar(aba) },
                icon = { IconeAba(aba, totalAlertas) },
                label = {
                    Text(
                        aba.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = cores.destaqueTinta,
                    selectedTextColor = cores.tinta,
                    indicatorColor = cores.destaqueSuave,
                    unselectedIconColor = cores.tinta3,
                    unselectedTextColor = cores.tinta3,
                ),
            )
        }
    }
}

// Trilho lateral para celular deitado e tablet (largura a partir de 600 dp).
@Composable
private fun TrilhoLateral(
    tabs: List<Screen>,
    selecionada: Screen?,
    totalAlertas: Int,
    onSelecionar: (Screen) -> Unit,
) {
    val cores = FfTheme.cores
    NavigationRail(
        containerColor = cores.superficie,
        header = {
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(R.drawable.logo_fleetflow),
                contentDescription = "FleetFlow",
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(12.dp))
        },
    ) {
        tabs.forEach { aba ->
            NavigationRailItem(
                selected = aba == selecionada,
                onClick = { onSelecionar(aba) },
                icon = { IconeAba(aba, totalAlertas) },
                label = { Text(aba.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = cores.destaqueTinta,
                    selectedTextColor = cores.tinta,
                    indicatorColor = cores.destaqueSuave,
                    unselectedIconColor = cores.tinta3,
                    unselectedTextColor = cores.tinta3,
                ),
            )
        }
    }
}

@Composable
private fun IconeAba(aba: Screen, totalAlertas: Int) {
    if (aba == Screen.ALERTAS && totalAlertas > 0) {
        BadgedBox(badge = {
            Badge(containerColor = CorSelo, contentColor = androidx.compose.ui.graphics.Color.White) {
                Text(if (totalAlertas > 99) "99+" else "$totalAlertas")
            }
        }) { Icon(aba.icon, contentDescription = null) }
    } else {
        Icon(aba.icon, contentDescription = null)
    }
}
