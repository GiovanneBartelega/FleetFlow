package com.fleetflow.mobile.ui.screens

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.model.CadastrarMotoristaDto
import com.fleetflow.mobile.data.model.MotoristaDto
import com.fleetflow.mobile.data.repository.MotoristasRepository
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAvatar
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfCampoData
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfChip
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfEspacoFab
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfFab
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.dataBr
import com.fleetflow.mobile.ui.components.dataDaTela
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.components.primeiroNome
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDate

// Motoristas (Administrador e Gestor de frota): cadastro de quem pode ser escolhido ao abrir
// uma viagem. A lista vem da API e fica só na sessão; listar e cadastrar exigem conexão.
@Composable
fun MotoristasScreen(onVoltar: () -> Unit) {
    BackHandler { onVoltar() }
    val cores = FfTheme.cores
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var criando by rememberSaveable { mutableStateOf(false) }
    // Começa "carregando" para não piscar o estado vazio antes da primeira busca.
    var carregando by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var semConexao by remember { mutableStateOf(false) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    var motoristaParaExcluir by remember { mutableStateOf<MotoristaDto?>(null) }
    var motoristaParaEditar by remember { mutableStateOf<MotoristaDto?>(null) }
    var excluindo by remember { mutableStateOf(false) }
    var erroExclusao by remember { mutableStateOf<String?>(null) }
    var busca by rememberSaveable { mutableStateOf("") }

    fun carregar() {
        scope.launch {
            carregando = true
            erro = null
            semConexao = false
            try {
                MotoristasRepository.carregar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                semConexao = true
                erro = "Sem conexão. Conecte-se para carregar os motoristas."
            } catch (e: Exception) {
                erro = e.message ?: "Não foi possível carregar os motoristas."
            } finally {
                carregando = false
            }
        }
    }
    LaunchedEffect(Unit) {
        MotoristasRepository.init(context)
        carregar()
    }

    if (criando) {
        FormularioMotorista(
            onCancelar = { criando = false },
            onSalvo = { nome, reativado ->
                criando = false
                busca = ""
                mensagem = if (reativado) {
                    "${primeiroNome(nome)} foi reativado. O histórico de viagens foi mantido."
                } else {
                    "${primeiroNome(nome)} foi cadastrado e já pode ser escolhido em Abrir viagem."
                }
            },
        )
        return
    }

    val editando = motoristaParaEditar
    if (editando != null) {
        FormularioEditarCnh(
            motorista = editando,
            onCancelar = { motoristaParaEditar = null },
            onSalvo = {
                motoristaParaEditar = null
                mensagem = "CNH de ${primeiroNome(it.nome)} atualizada."
            },
        )
        return
    }

    val todos = MotoristasRepository.motoristas.sortedBy { it.nome.lowercase() }
    val termo = busca.trim()
    val lista = todos.filter { termo.isEmpty() || it.nome.contains(termo, true) || it.email.contains(termo, true) }
    val colunas = if (larguraJanela() == Largura.COMPACTA) 1 else 2

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            FfTopo(
                "Motoristas",
                subtitulo = when (todos.size) {
                    0 -> "Escolhidos ao abrir uma viagem"
                    1 -> "1 motorista cadastrado"
                    else -> "${todos.size} motoristas cadastrados"
                },
                onVoltar = onVoltar,
            ) {
                FfBotaoIcone(FfIcons.Atualizar, "Atualizar", { carregar() }, enabled = !carregando)
            }
            if (carregando) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = cores.destaque, trackColor = cores.linha)
            LazyVerticalGrid(
                columns = GridCells.Fixed(colunas),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (todos.size > 5) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfCampo(busca, { busca = it }, "Buscar por nome ou e-mail", icone = FfIcons.Buscar, modifier = Modifier.widthIn(max = 720.dp))
                    }
                }
                erro?.let { texto ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfAviso(
                            if (semConexao && todos.isNotEmpty()) "Sem conexão. Mostrando os motoristas carregados antes." else texto,
                            tom = Tom.ALERTA,
                            icone = if (semConexao) FfIcons.SemSinal else FfIcons.AlertaCirculo,
                            acao = "Tentar de novo",
                            onAcao = { carregar() },
                        )
                    }
                }
                mensagem?.let { texto ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfAviso(texto, tom = Tom.ENTRADA, icone = FfIcons.CheckCirculo, acao = "OK", onAcao = { mensagem = null })
                    }
                }
                if (todos.isEmpty() && carregando) {
                    items(3) { FfEsqueleto(Modifier.fillMaxWidth().height(112.dp), RoundedCornerShape(20.dp)) }
                } else if (lista.isEmpty() && erro == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FfVazio(
                            titulo = if (todos.isEmpty()) "Nenhum motorista cadastrado" else "Nenhum motorista encontrado",
                            mensagem = if (todos.isEmpty()) {
                                "Cadastre o motorista com o e-mail Google que ele usa para entrar. Depois ele aparece em Abrir viagem."
                            } else {
                                "Troque a busca."
                            },
                            icone = FfIcons.Usuarios,
                            acao = if (todos.isEmpty()) "Cadastrar motorista" else null,
                            onAcao = if (todos.isEmpty()) ({ criando = true }) else null,
                        )
                    }
                }
                itemsIndexed(lista, key = { _, m -> m.id }) { i, m ->
                    CartaoMotorista(m, { motoristaParaEditar = m }, { motoristaParaExcluir = m }, !carregando && !excluindo, Modifier.ffEntrada(i.coerceAtMost(6)))
                }
                item(span = { GridItemSpan(maxLineSpan) }) { FfEspacoFab() }
            }
        }
        FfFab(
            "Motorista",
            FfIcons.UsuarioNovo,
            { criando = true },
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(MargemTela),
            descricao = "Cadastrar motorista",
        )
    }

    motoristaParaExcluir?.let { alvo ->
        FfConfirmar(
            titulo = "Excluir motorista?",
            mensagem = "${alvo.nome} deixará de aparecer na seleção de viagens e não poderá entrar no aplicativo. As viagens anteriores serão preservadas. Para reativar, cadastre novamente com o mesmo e-mail.",
            confirmar = "Excluir",
            carregando = excluindo,
            erro = erroExclusao,
            onCancelar = {
                if (!excluindo) {
                    motoristaParaExcluir = null
                    erroExclusao = null
                }
            },
            onConfirmar = {
                if (!excluindo) {
                    excluindo = true
                    erroExclusao = null
                    scope.launch {
                        try {
                            MotoristasRepository.excluir(alvo.id)
                            motoristaParaExcluir = null
                            mensagem = "Motorista excluído. As viagens anteriores foram preservadas."
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: IOException) {
                            erroExclusao = "Sem conexão. Conecte-se para excluir o motorista."
                        } catch (e: Exception) {
                            erroExclusao = e.message ?: "Não foi possível excluir o motorista."
                        } finally {
                            excluindo = false
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun CartaoMotorista(motorista: MotoristaDto, onEditar: () -> Unit, onExcluir: () -> Unit, podeEditar: Boolean, modifier: Modifier = Modifier) {
    val cores = FfTheme.cores
    FfCartao(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FfAvatar(motorista.nome)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(motorista.nome, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(motorista.email, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FfSelo(
                motorista.categoriaCnh?.let { "CNH $it" } ?: "Categoria não informada",
                if (motorista.categoriaCnh != null) Tom.INFO else Tom.NEUTRO,
                icone = FfIcons.Documento,
            )
            SeloValidadeCnh(motorista.validadeCnh)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FfBotao("Editar CNH", onEditar, Modifier.weight(1f), estilo = EstiloBotao.SUAVE, icone = FfIcons.Editar, enabled = podeEditar)
            FfBotao("Excluir", onExcluir, Modifier.weight(1f), estilo = EstiloBotao.PERIGO, icone = FfIcons.Lixeira, enabled = podeEditar)
        }
    }
}

// Mesma regra da CNH no Perfil: vencida em vermelho, até 30 dias em âmbar, depois em verde.
@Composable
private fun SeloValidadeCnh(validadeCnh: String?) {
    val validade = dataValidadeCnh(validadeCnh) ?: return
    val hoje = LocalDate.now()
    when {
        validade.isBefore(hoje) -> FfSelo("Vencida em ${dataBr(validade)}", Tom.SAIDA, icone = FfIcons.AlertaCirculo)
        validade.isBefore(hoje.plusDays(30)) -> FfSelo("Vence em ${dataBr(validade)}", Tom.ALERTA, icone = FfIcons.CalendarioCheck)
        else -> FfSelo("Válida até ${dataBr(validade)}", Tom.ENTRADA, icone = FfIcons.CalendarioCheck)
    }
}

// Usada também em Abrir viagem, para avisar ao escolher o motorista.
internal fun MotoristaDto.cnhVencida(hoje: LocalDate = LocalDate.now()): Boolean =
    dataValidadeCnh(validadeCnh)?.isBefore(hoje) == true

// ValidadeCnh é uma data civil (DATE), não um horário que deva mudar de fuso.
private fun dataValidadeCnh(valor: String?): LocalDate? =
    valor?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

// Categorias aceitas pela API (schemas.js).
private val CATEGORIAS_CNH = listOf("A", "B", "C", "D", "E", "AB", "AC", "AD", "AE")

// A edição atua na conta já cadastrada, sem alterar o nome ou as viagens.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioEditarCnh(
    motorista: MotoristaDto,
    onCancelar: () -> Unit,
    onSalvo: (MotoristaDto) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var categoria by rememberSaveable(motorista.id) { mutableStateOf(motorista.categoriaCnh) }
    var validade by rememberSaveable(motorista.id) {
        mutableStateOf(dataValidadeCnh(motorista.validadeCnh)?.let { dataBr(it) } ?: "")
    }
    var salvando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    BackHandler { if (!salvando) onCancelar() }

    fun salvar() {
        if (salvando) return
        val data = dataDaTela(validade)
        if (validade.isNotBlank() && data == null) {
            erro = "Informe uma data de validade válida."
            return
        }
        if (categoria == null && data == null) {
            erro = "Selecione a categoria ou informe a validade da CNH."
            return
        }
        salvando = true
        erro = null
        scope.launch {
            try {
                onSalvo(MotoristasRepository.atualizarCnh(motorista.id, categoria, data?.toString()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                erro = "Sem conexão. Conecte-se para atualizar a CNH."
            } catch (e: Exception) {
                erro = e.message ?: "Não foi possível atualizar a CNH."
            } finally {
                salvando = false
            }
        }
    }

    FfTelaFormulario(
        titulo = "Editar CNH",
        subtitulo = motorista.nome,
        onVoltar = { if (!salvando) onCancelar() },
        rodape = {
            FfBotao(
                if (salvando) "Salvando..." else "Salvar CNH",
                onClick = { salvar() },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Salvar,
                grande = true,
                carregando = salvando,
            )
        },
    ) {
        erro?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }
        FfRotuloGrupo("Categoria da CNH")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CATEGORIAS_CNH.forEach { c ->
                FfChip(c, categoria == c, { categoria = c })
            }
        }
        FfCampoData(validade, { validade = it }, "Validade da CNH")
    }
}

// Cadastro em tela cheia. A tela fica aberta até a API responder e mostra o erro se recusar.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioMotorista(onCancelar: () -> Unit, onSalvo: (String, Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    var nome by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf<String?>(null) }
    var validade by rememberSaveable { mutableStateOf("") }
    var tentou by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var salvando by remember { mutableStateOf(false) }
    BackHandler { if (!salvando) onCancelar() }

    val erroNome = if (nome.trim().length < 2) "Informe o nome completo do motorista." else null
    val erroEmail = if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Informe um e-mail válido." else null

    fun salvar() {
        tentou = true
        erro = null
        if (salvando || erroNome != null || erroEmail != null) return
        salvando = true
        scope.launch {
            try {
                val dados = CadastrarMotoristaDto(
                    nome = nome.trim(),
                    email = email.trim(),
                    categoriaCnh = categoria,
                    validadeCnh = dataDaTela(validade)?.toString(),
                )
                val (motorista, reativado) = MotoristasRepository.cadastrar(dados)
                onSalvo(motorista.nome, reativado)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                erro = "Sem conexão. Conecte-se para cadastrar o motorista."
            } catch (e: Exception) {
                erro = e.message ?: "Não foi possível cadastrar o motorista."
            } finally {
                salvando = false
            }
        }
    }

    FfTelaFormulario(
        titulo = "Novo motorista",
        subtitulo = "Ele passa a aparecer em Abrir viagem",
        onVoltar = { if (!salvando) onCancelar() },
        rodape = {
            FfBotao(
                if (salvando) "Salvando..." else "Cadastrar motorista",
                onClick = { salvar() },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.UsuarioNovo,
                grande = true,
                carregando = salvando,
            )
        },
    ) {
        erro?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }
        FfCampo(
            nome,
            { nome = it.take(120) },
            "Nome completo",
            icone = FfIcons.Usuario,
            erro = if (tentou) erroNome else null,
            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        FfCampo(
            email,
            { email = it.filterNot(Char::isWhitespace).take(180) },
            "E-mail Google",
            placeholder = "nome@gmail.com",
            icone = FfIcons.Email,
            erro = if (tentou) erroEmail else null,
            ajuda = "O mesmo e-mail que ele usa para entrar com Google.",
            teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        )
        FfRotuloGrupo("CNH (opcional)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CATEGORIAS_CNH.forEach { c ->
                FfChip(c, categoria == c, { categoria = if (categoria == c) null else c })
            }
        }
        FfCampoData(validade, { validade = it }, "Validade da CNH", permitirLimpar = true)
        FfAviso(
            "Quando ele entrar com esse e-mail Google, a conta já abre como Motorista, sem esperar aprovação.",
            tom = Tom.INFO,
            icone = FfIcons.Info,
        )
        FfAviso(
            "Se o e-mail for de um motorista excluído, o cadastro será reativado. A CNH informada será atualizada e as viagens anteriores serão mantidas.",
            tom = Tom.INFO,
            icone = FfIcons.Info,
        )
    }
}
