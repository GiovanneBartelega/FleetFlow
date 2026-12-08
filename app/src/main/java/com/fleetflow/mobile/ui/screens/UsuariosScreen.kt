package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.auth.AuthorizationManager
import com.fleetflow.mobile.data.model.PerfilDto
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.AuthRepository
import com.fleetflow.mobile.nomeDoPerfil
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfAvatar
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfChip
import com.fleetflow.mobile.ui.components.FfConfirmar
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfFiltros
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTopo
import com.fleetflow.mobile.ui.components.FfVazio
import com.fleetflow.mobile.ui.components.MargemTela
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch

// Usuários e acessos (só Administrador): aprovar quem pediu acesso e trocar o perfil.
// Quem está aguardando aparece primeiro.
@Composable
fun UsuariosScreen(
    permissoes: Map<String, String?> = emptyMap(),
    onVoltarClick: () -> Unit
) {
    BackHandler { onVoltarClick() }
    val cores = FfTheme.cores
    val context = LocalContext.current
    val authRepository = remember { AuthRepository(context) }
    val autorizacao = remember(permissoes) { AuthorizationManager(permissoes) }
    val scope = rememberCoroutineScope()

    var usuarios by remember { mutableStateOf<List<UserResponseDto>>(emptyList()) }
    var perfis by remember { mutableStateOf<List<PerfilDto>>(emptyList()) }
    var carregando by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var filtro by rememberSaveable { mutableStateOf("") }
    var trocandoPerfil by remember { mutableStateOf<UserResponseDto?>(null) }
    var confirmarTroca by remember { mutableStateOf<Pair<UserResponseDto, PerfilDto>?>(null) }
    var aprovando by remember { mutableStateOf<String?>(null) }

    fun carregar() {
        scope.launch {
            carregando = true
            erro = null
            authRepository.getUsers()
                .onSuccess { usuarios = it }
                .onFailure { erro = it.message ?: "Erro ao carregar usuários." }
            if (autorizacao.canChangeUserRole()) authRepository.getPerfis().onSuccess { perfis = it }
            carregando = false
        }
    }

    LaunchedEffect(permissoes) {
        if (autorizacao.canManageUsers()) carregar()
        else {
            carregando = false
            erro = "Você não possui permissão para gerenciar ou visualizar usuários."
        }
    }

    val aguardando = usuarios.count { it.status == "AguardandoAprovacao" }
    val ativos = usuarios.count { it.status == "Ativo" }
    val outros = usuarios.size - aguardando - ativos
    val lista = usuarios
        .filter {
            when (filtro) {
                "aguardando" -> it.status == "AguardandoAprovacao"
                "ativos" -> it.status == "Ativo"
                "outros" -> it.status != "Ativo" && it.status != "AguardandoAprovacao"
                else -> true
            }
        }
        .sortedWith(compareBy<UserResponseDto> { if (it.status == "AguardandoAprovacao") 0 else 1 }.thenBy { it.nome.lowercase() })

    Column(Modifier.fillMaxSize()) {
        FfTopo(
            "Usuários e acessos",
            subtitulo = if (usuarios.isEmpty()) null else "${usuarios.size} usuários" + if (aguardando > 0) " · $aguardando aguardando" else "",
            onVoltar = onVoltarClick,
        ) {
            FfBotaoIcone(FfIcons.Atualizar, "Atualizar", { carregar() })
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = MargemTela, end = MargemTela, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "filtros") {
                FfFiltros(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    FfChip("Todos", filtro.isEmpty(), { filtro = "" }, contagem = usuarios.size)
                    FfChip("Aguardando", filtro == "aguardando", { filtro = if (filtro == "aguardando") "" else "aguardando" }, contagem = aguardando, icone = FfIcons.Ampulheta)
                    FfChip("Ativos", filtro == "ativos", { filtro = if (filtro == "ativos") "" else "ativos" }, contagem = ativos, icone = FfIcons.CheckCirculo)
                    if (outros > 0) FfChip("Bloqueados", filtro == "outros", { filtro = if (filtro == "outros") "" else "outros" }, contagem = outros, icone = FfIcons.Cadeado)
                }
            }
            erro?.let { e ->
                item(key = "erro") {
                    FfAviso(e, Modifier.widthIn(max = 720.dp), tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo, acao = "Tentar de novo", onAcao = { carregar() })
                }
            }
            if (carregando && usuarios.isEmpty()) {
                items(4, key = { "esq$it" }) { FfEsqueleto(Modifier.widthIn(max = 720.dp).fillMaxWidth().height(110.dp), RoundedCornerShape(20.dp)) }
            } else if (lista.isEmpty() && erro == null) {
                item(key = "vazio") {
                    FfVazio(
                        if (filtro == "aguardando") "Ninguém aguardando" else "Nenhum usuário encontrado",
                        if (filtro == "aguardando") "Os pedidos de acesso novos aparecem aqui." else "Troque o filtro.",
                        icone = FfIcons.Usuarios,
                    )
                }
            }
            items(lista, key = { it.id }) { u ->
                CartaoUsuario(
                    usuario = u,
                    podeAprovar = autorizacao.canApproveUsers(),
                    podeTrocarPerfil = autorizacao.canChangeUserRole(),
                    aprovando = aprovando == u.id,
                    modifier = Modifier.widthIn(max = 720.dp).ffEntrada(lista.indexOf(u).coerceAtMost(6)),
                    onAprovar = {
                        if (autorizacao.canApproveUsers()) {
                            aprovando = u.id
                            scope.launch {
                                authRepository.approveUser(u.id)
                                    .onSuccess { carregar() }
                                    .onFailure { erro = it.message }
                                aprovando = null
                            }
                        }
                    },
                    onTrocarPerfil = { if (autorizacao.canChangeUserRole()) trocandoPerfil = u },
                )
            }
        }
    }

    trocandoPerfil?.let { alvo ->
        AlertDialog(
            onDismissRequest = { trocandoPerfil = null },
            containerColor = cores.superficie,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Perfil de ${alvo.nome.substringBefore(' ')}", style = MaterialTheme.typography.titleLarge, color = cores.tinta) },
            text = {
                Column {
                    Text("O perfil decide o que a pessoa vê e pode alterar no app.", style = MaterialTheme.typography.bodyMedium, color = cores.tinta2)
                    Spacer(Modifier.height(8.dp))
                    if (perfis.isEmpty()) {
                        Text("Não foi possível carregar os perfis.", style = MaterialTheme.typography.bodySmall, color = cores.saidaTinta)
                    }
                    perfis.forEachIndexed { i, p ->
                        if (i > 0) FfDivisor()
                        val atual = p.nome == alvo.perfil.nome
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !atual, role = Role.RadioButton) {
                                    trocandoPerfil = null
                                    confirmarTroca = alvo to p
                                }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(nomeDoPerfil(p.nome), style = MaterialTheme.typography.bodyLarge, color = if (atual) cores.primariaTinta else cores.tinta, modifier = Modifier.weight(1f))
                            if (atual) Icon(FfIcons.Check, "Perfil atual", tint = cores.primariaTinta, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { FfBotao("Cancelar", { trocandoPerfil = null }, estilo = EstiloBotao.TEXTO) },
        )
    }

    confirmarTroca?.let { (alvo, novo) ->
        FfConfirmar(
            titulo = "Alterar perfil?",
            mensagem = "${alvo.nome} passa de ${nomeDoPerfil(alvo.perfil.nome)} para ${nomeDoPerfil(novo.nome)}. Essa alteração muda as permissões desse usuário.",
            confirmar = "Alterar",
            perigo = false,
            icone = FfIcons.Seguro,
            onConfirmar = {
                confirmarTroca = null
                scope.launch {
                    authRepository.updateUserPerfil(alvo.id, novo.id)
                        .onSuccess { carregar() }
                        .onFailure { erro = it.message }
                }
            },
            onCancelar = { confirmarTroca = null },
        )
    }
}

@Composable
private fun CartaoUsuario(
    usuario: UserResponseDto,
    podeAprovar: Boolean,
    podeTrocarPerfil: Boolean,
    aprovando: Boolean,
    modifier: Modifier,
    onAprovar: () -> Unit,
    onTrocarPerfil: () -> Unit,
) {
    val cores = FfTheme.cores
    val aguardando = usuario.status == "AguardandoAprovacao"
    FfCartao(modifier.fillMaxWidth(), cor = if (aguardando) cores.destaqueSuave else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FfAvatar(usuario.nome)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(usuario.nome, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(usuario.email, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when (usuario.status) {
                "Ativo" -> FfSelo("Ativo", Tom.ENTRADA)
                "AguardandoAprovacao" -> FfSelo("Aguardando", Tom.ALERTA, icone = FfIcons.Ampulheta)
                "Bloqueado" -> FfSelo("Bloqueado", Tom.SAIDA, icone = FfIcons.Cadeado)
                else -> FfSelo(usuario.status, Tom.NEUTRO)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FfBotao(
                nomeDoPerfil(usuario.perfil.nome),
                onTrocarPerfil,
                Modifier.weight(1f),
                estilo = EstiloBotao.CONTORNO,
                icone = if (podeTrocarPerfil) FfIcons.Editar else FfIcons.Seguro,
                enabled = podeTrocarPerfil,
            )
            if (aguardando && podeAprovar) {
                FfBotao("Aprovar", onAprovar, Modifier.weight(1f), icone = FfIcons.UsuarioAprovar, carregando = aprovando)
            }
        }
    }
}
