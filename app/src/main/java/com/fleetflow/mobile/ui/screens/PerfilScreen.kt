package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.BuildConfig
import com.fleetflow.mobile.Profile
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.prefs.Aparencia
import com.fleetflow.mobile.data.prefs.PreferenciasApp
import com.fleetflow.mobile.data.sync.Conectividade
import com.fleetflow.mobile.nomeDoPerfil
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAvatar
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfGrupo
import com.fleetflow.mobile.ui.components.FfInterruptor
import com.fleetflow.mobile.ui.components.FfLinha
import com.fleetflow.mobile.ui.components.FfSegmentado
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.dataBr
import com.fleetflow.mobile.ui.components.dataDaApi
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import com.fleetflow.mobile.ui.theme.TemaApp
import kotlinx.coroutines.launch
import java.time.LocalDate

// Atalhos da tela Mais. Quais aparecem depende do perfil (FleetFlowApp monta a lista).
enum class ItemMais(val titulo: String, val icone: ImageVector, val secao: String) {
    RELATORIOS("Relatórios", FfIcons.Graficos, "Gestão"),
    FINANCIAMENTOS("Financiamentos", FfIcons.Banco, "Gestão"),
    ROTAS("Rotas", FfIcons.Mapa, "Gestão"),
    MOTORISTAS("Motoristas", FfIcons.Usuarios, "Gestão"),
    USUARIOS("Usuários e acessos", FfIcons.Usuarios, "Gestão"),
    CATEGORIAS("Categorias", FfIcons.Categoria, "Cadastros"),
    FORMAS("Formas de pagamento", FfIcons.Cartao, "Cadastros"),
    ALERTAS("Alertas da frota", FfIcons.Sino, "Aplicativo"),
    PENDENCIAS("Pendências de sincronização", FfIcons.Enviando, "Aplicativo"),
}

private fun ItemMais.descricao(pendentes: Int, alertas: Int): String = when (this) {
    ItemMais.RELATORIOS -> "Financeiro e logístico em PDF ou planilha"
    ItemMais.FINANCIAMENTOS -> "Contratos e parcelas"
    ItemMais.ROTAS -> "Origem, destino e distância"
    ItemMais.MOTORISTAS -> "Cadastro para escolher ao abrir viagem"
    ItemMais.USUARIOS -> "Aprovar contas e trocar perfis"
    ItemMais.CATEGORIAS -> "Entradas e saídas"
    ItemMais.FORMAS -> "Pix, boleto, cartão e outras"
    ItemMais.ALERTAS -> when (alertas) {
        0 -> "Nenhum alerta agora"
        1 -> "1 alerta pede atenção"
        else -> "$alertas alertas pedem atenção"
    }
    ItemMais.PENDENCIAS -> when (pendentes) {
        0 -> "Tudo sincronizado"
        1 -> "1 registro aguardando envio"
        else -> "$pendentes registros aguardando envio"
    }
}

// Tela Mais (e Perfil do motorista): quem está logado, atalhos do perfil, aparência e sair.
@Composable
fun MaisScreen(
    usuario: UserResponseDto,
    perfil: Profile,
    itens: List<ItemMais>,
    pendentes: Int,
    totalAlertas: Int,
    onItem: (ItemMais) -> Unit,
    onSair: () -> Unit,
) {
    val cores = FfTheme.cores
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aparencia by remember { PreferenciasApp.aparencia(context) }.collectAsState(initial = Aparencia())
    val motorista = perfil == Profile.MOTORISTA

    Column(Modifier.fillMaxSize()) {
        FfTopo(if (motorista) "Perfil" else "Mais")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MargemTela)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                // Quem está logado
                FfCartao(Modifier.fillMaxWidth().ffEntrada(0)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FfAvatar(usuario.nome, tamanho = 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(usuario.nome, style = MaterialTheme.typography.titleMedium, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(usuario.email, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(8.dp))
                            FfSelo(nomeDoPerfil(usuario.perfil.nome), Tom.INFO, icone = FfIcons.Seguro)
                        }
                    }
                    if (motorista && (usuario.categoriaCnh != null || usuario.validadeCnh != null)) {
                        Spacer(Modifier.height(14.dp))
                        FfDivisor()
                        Spacer(Modifier.height(12.dp))
                        LinhaCnh(usuario)
                    }
                }

                // Atalhos do perfil, agrupados
                itens.groupBy { it.secao }.entries.forEachIndexed { grupo, (secao, doGrupo) ->
                    Column(Modifier.ffEntrada(grupo + 1), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TituloSecaoMais(secao)
                        FfGrupo {
                            doGrupo.forEachIndexed { i, item ->
                                if (i > 0) FfDivisor(inicio = 72.dp)
                                FfLinha(
                                    titulo = item.titulo,
                                    subtitulo = item.descricao(pendentes, totalAlertas),
                                    icone = item.icone,
                                    tom = when {
                                        item == ItemMais.PENDENCIAS && pendentes > 0 -> Tom.ALERTA
                                        item == ItemMais.ALERTAS && totalAlertas > 0 -> Tom.SAIDA
                                        else -> Tom.INFO
                                    },
                                    onClick = { onItem(item) },
                                    final = {
                                        Icon(FfIcons.ChevronDireita, null, tint = cores.tinta3)
                                    },
                                )
                            }
                        }
                    }
                }

                // Aparência
                Column(Modifier.ffEntrada(itens.size + 1), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TituloSecaoMais("Aparência")
                    FfGrupo {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Tema", style = MaterialTheme.typography.titleSmall, color = cores.tinta)
                            val opcoes = listOf(TemaApp.CLARO, TemaApp.ESCURO, TemaApp.SISTEMA)
                            FfSegmentado(
                                opcoes = listOf("Claro", "Escuro", "Sistema"),
                                selecionado = opcoes.indexOf(aparencia.tema).coerceAtLeast(0),
                                onSelecionar = { i -> scope.launch { PreferenciasApp.salvarTema(context, opcoes[i]) } },
                            )
                            Text(
                                if (motorista) "O escuro cansa menos a vista dirigindo à noite."
                                else "Sistema segue o tema do celular.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cores.tinta3,
                            )
                        }
                        FfDivisor()
                        FfInterruptor(
                            titulo = "Reduzir animações",
                            subtitulo = "O app também segue o “Remover animações” do Android",
                            marcado = aparencia.reduzirAnimacoes,
                            onMudar = { v -> scope.launch { PreferenciasApp.salvarReduzirAnimacoes(context, v) } },
                            icone = FfIcons.Raio,
                        )
                    }
                }

                if (!Conectividade.online) {
                    Text(
                        "Sem internet agora. Você continua usando o app; o que for registrado sobe quando a conexão voltar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cores.tinta3,
                    )
                }

                FfBotao(
                    "Sair da conta",
                    onSair,
                    Modifier.fillMaxWidth(),
                    estilo = EstiloBotao.PERIGO,
                    icone = FfIcons.Sair,
                    grande = true,
                )
                Text(
                    "FleetFlow ${BuildConfig.VERSION_NAME} · novo visual 2.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = cores.tinta3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TituloSecaoMais(texto: String) {
    Text(
        texto.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = FfTheme.cores.tinta3,
        modifier = Modifier.padding(start = 4.dp),
    )
}

// CNH do motorista: categoria e validade, com aviso quando está perto de vencer.
@Composable
private fun LinhaCnh(usuario: UserResponseDto) {
    val cores = FfTheme.cores
    val validade = dataDaApi(usuario.validadeCnh)
    val hoje = LocalDate.now()
    val tom = when {
        validade == null -> Tom.NEUTRO
        validade.isBefore(hoje) -> Tom.SAIDA
        validade.isBefore(hoje.plusDays(30)) -> Tom.ALERTA
        else -> Tom.ENTRADA
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text("CNH", style = MaterialTheme.typography.labelSmall, color = cores.tinta3)
            Text(
                "Categoria ${usuario.categoriaCnh ?: "—"}",
                style = MaterialTheme.typography.titleSmall,
                color = cores.tinta,
            )
        }
        if (validade != null) {
            FfSelo(
                when {
                    validade.isBefore(hoje) -> "Vencida em ${dataBr(validade)}"
                    else -> "Válida até ${dataBr(validade)}"
                },
                tom,
                icone = FfIcons.CalendarioCheck,
            )
        }
    }
}

// Margens internas padrão de cartões de lista (usado por outras telas de Mais).
internal val PaddingLista = PaddingValues(horizontal = MargemTela, vertical = 8.dp)
