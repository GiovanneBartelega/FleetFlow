package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.local.RotaEntity
import com.fleetflow.mobile.data.local.StatusViagem
import com.fleetflow.mobile.data.local.ViagemEntity
import com.fleetflow.mobile.data.model.MotoristaDto
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.model.VeiculoDto
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.MotoristasRepository
import com.fleetflow.mobile.data.repository.RegrasViagem
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.ui.components.FfAvatar
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfEsqueleto
import com.fleetflow.mobile.ui.components.FfPlaca
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.FfSelo
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.TamanhoPlaca
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException

// Abrir viagem em passos curtos: veículo, rota e hodômetro. Administrador e Gestor de frota
// escolhem antes um motorista cadastrado; o motorista usa o próprio usuário. Funciona sem
// internet: grava no aparelho e entra na fila de sincronização. Só a lista de motoristas
// precisa de conexão (ela fica na memória durante a sessão).
@Composable
fun AbrirViagemScreen(
    usuario: UserResponseDto,
    onVoltar: () -> Unit,
    onAberta: (ViagemEntity) -> Unit,
) {
    val cores = FfTheme.cores
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val podeSelecionarMotorista = usuario.perfil.nome in listOf("Administrador", "GestorFrota")
    var erroMotoristas by remember { mutableStateOf<String?>(null) }
    var motoristasSemConexao by remember { mutableStateOf(false) }
    // Começa "carregando" para não piscar o aviso de lista vazia antes da primeira busca.
    var carregandoMotoristas by remember { mutableStateOf(podeSelecionarMotorista) }
    val rotas by remember { ViagemRepository.observarRotas() }.collectAsState(initial = emptyList())
    val viagens by remember { ViagemRepository.observarViagens() }.collectAsState(initial = emptyList())

    fun carregarMotoristas() {
        scope.launch {
            MotoristasRepository.init(context)
            carregandoMotoristas = true
            erroMotoristas = null
            motoristasSemConexao = false
            try {
                MotoristasRepository.carregar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                motoristasSemConexao = true
                erroMotoristas = "Sem conexão para carregar os motoristas."
            } catch (e: Exception) {
                erroMotoristas = e.message ?: "Não foi possível carregar os motoristas."
            } finally {
                carregandoMotoristas = false
            }
        }
    }

    // Ao abrir a tela, baixa de novo rotas e viagens: a rota cadastrada há pouco em Rotas já
    // aparece. Sem internet, ficam as do aparelho.
    LaunchedEffect(Unit) { ViagemRepository.carregar() }
    LaunchedEffect(usuario.id) { if (podeSelecionarMotorista) carregarMotoristas() }

    // Só aparecem veículos disponíveis e sem viagem aberta no aparelho, inclusive as que
    // ainda não subiram para o servidor.
    val emViagem = viagens.filter { it.status == StatusViagem.ABERTA }.map { it.veiculoId }.toSet()
    val disponiveis = FrotaRepository.veiculos.filter { it.status == "Disponivel" && it.id !in emViagem }

    var motoristaId by remember { mutableStateOf<String?>(null) }
    var buscaMotorista by remember { mutableStateOf("") }
    var veiculoId by remember { mutableStateOf<String?>(null) }
    var rotaId by remember { mutableStateOf<String?>(null) }
    var hodometro by remember { mutableStateOf("") }
    var tentouSalvar by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val motoristas = if (podeSelecionarMotorista) MotoristasRepository.motoristas.sortedBy { it.nome.lowercase() } else emptyList()
    val motorista = motoristas.firstOrNull { it.id == motoristaId }
    val veiculo = disponiveis.firstOrNull { it.id == veiculoId }
    val rota = rotas.firstOrNull { it.id == rotaId }
    // Quem escolhe o motorista tem um passo a mais no começo.
    val primeiro = if (podeSelecionarMotorista) 2 else 1
    val faltando = listOfNotNull(
        "o motorista".takeIf { podeSelecionarMotorista && motorista == null },
        "o veículo".takeIf { veiculo == null },
        "a rota".takeIf { rota == null },
    )
    val hodometroNumero = hodometro.toIntOrNull()
    // Inclui as viagens do aparelho que a frota ainda não recebeu, como no repositório.
    val ultimoRegistrado = veiculo?.let { v ->
        RegrasViagem.ultimoHodometro(
            v.hodometroAtual,
            viagens.filter { it.veiculoId == v.id }.map { it.hodometroFinal ?: it.hodometroInicial },
        )
    }
    val erroHodometro = ultimoRegistrado?.let { RegrasViagem.erroHodometroInicial(hodometroNumero, it) }

    // Ao escolher o veículo, o hodômetro já vem com o último registrado.
    LaunchedEffect(veiculo?.id) {
        if (ultimoRegistrado != null) hodometro = ultimoRegistrado.toString()
    }

    FfTelaFormulario(
        titulo = "Abrir viagem",
        subtitulo = when {
            !podeSelecionarMotorista -> "Motorista: ${usuario.nome}"
            motorista != null -> "Motorista: ${motorista.nome}"
            else -> "Escolha o motorista, o veículo e a rota"
        },
        onVoltar = onVoltar,
        rodape = {
            if (tentouSalvar && faltando.isNotEmpty()) {
                Text(
                    "Escolha ${juntarComE(faltando)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cores.saidaTinta,
                )
            }
            FfBotao(
                if (salvando) "Abrindo..." else "Abrir e fazer o checklist",
                onClick = {
                    tentouSalvar = true
                    erro = null
                    val m = motorista
                    val v = veiculo
                    val r = rota
                    val km = hodometroNumero
                    if (v == null || r == null || km == null || erroHodometro != null) return@FfBotao
                    if (podeSelecionarMotorista && m == null) return@FfBotao
                    salvando = true
                    scope.launch {
                        // Sem escolha (perfil Motorista), a viagem é do próprio usuário.
                        runCatching { ViagemRepository.abrir(v, r, km, m?.id ?: usuario.id, m?.nome ?: usuario.nome) }
                            .onSuccess { onAberta(it) }
                            .onFailure { erro = it.message ?: "Não foi possível abrir a viagem" }
                        salvando = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Iniciar,
                grande = true,
                carregando = salvando,
            )
        },
    ) {
        erro?.let { FfAviso(it, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo) }

        // Motorista: só para Administrador e Gestor de frota, entre os cadastrados.
        if (podeSelecionarMotorista) {
            PassoTitulo(1, "Motorista", feito = motorista != null)
            erroMotoristas?.let {
                FfAviso(
                    if (motoristasSemConexao && motoristas.isNotEmpty()) "Sem conexão. Mostrando os motoristas carregados antes." else it,
                    tom = Tom.ALERTA,
                    icone = if (motoristasSemConexao) FfIcons.SemSinal else FfIcons.AlertaCirculo,
                    acao = "Tentar de novo",
                    onAcao = { carregarMotoristas() },
                )
            }
            if (motoristas.isEmpty()) {
                if (carregandoMotoristas) {
                    repeat(2) { FfEsqueleto(Modifier.fillMaxWidth().height(64.dp), RoundedCornerShape(16.dp)) }
                } else if (erroMotoristas == null) {
                    FfAviso(
                        "Nenhum motorista cadastrado. Cadastre em Mais › Motoristas.",
                        tom = Tom.ALERTA,
                        icone = FfIcons.Usuarios,
                    )
                }
            }
            if (motoristas.size > 5) {
                FfCampo(buscaMotorista, { buscaMotorista = it }, "Buscar motorista", icone = FfIcons.Buscar)
            }
            val termo = buscaMotorista.trim()
            motoristas
                .filter { termo.isEmpty() || it.id == motoristaId || it.nome.contains(termo, true) || it.email.contains(termo, true) }
                .forEach { m -> OpcaoMotorista(m, selecionado = m.id == motoristaId, onClick = { motoristaId = m.id }) }
        }

        // Veículo
        PassoTitulo(primeiro, "Veículo", feito = veiculo != null)
        if (disponiveis.isEmpty()) {
            FfAviso(
                "Nenhum veículo disponível. Os que estão em viagem ou em manutenção não aparecem aqui.",
                tom = Tom.ALERTA,
                icone = FfIcons.Caminhao,
            )
        }
        disponiveis.forEach { v ->
            OpcaoVeiculo(v, selecionado = v.id == veiculoId, onClick = { veiculoId = v.id })
        }

        // Rota
        PassoTitulo(primeiro + 1, "Rota", feito = rota != null)
        if (rotas.isEmpty()) {
            FfAviso(
                "Nenhuma rota salva no aparelho. As rotas são cadastradas em Mais › Rotas; conecte-se uma vez para baixá-las.",
                tom = Tom.ALERTA,
                icone = FfIcons.Mapa,
            )
        }
        rotas.forEach { r ->
            OpcaoRota(r, selecionada = r.id == rotaId, onClick = { rotaId = r.id })
        }

        // Hodômetro
        PassoTitulo(primeiro + 2, "Hodômetro de saída", feito = veiculo != null && erroHodometro == null && hodometroNumero != null)
        FfCampo(
            valor = hodometro,
            onValor = { hodometro = it.filter(Char::isDigit).take(9) },
            rotulo = "Hodômetro inicial (km)",
            icone = FfIcons.Hodometro,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Number),
            erro = if (tentouSalvar && erroHodometro != null) erroHodometro else null,
            ajuda = when {
                ultimoRegistrado != null -> "Último registrado: ${kmViagem(ultimoRegistrado)} km"
                else -> "Escolha o veículo primeiro"
            },
            habilitado = veiculo != null,
        )
        FfRotuloGrupo("Depois de abrir")
        Text(
            "Em seguida vem o checklist de saída. Sem internet, a viagem fica salva no aparelho e sobe sozinha quando a conexão voltar.",
            style = MaterialTheme.typography.bodySmall,
            color = cores.tinta3,
        )
    }
}

@Composable
private fun PassoTitulo(numero: Int, titulo: String, feito: Boolean) {
    val cores = FfTheme.cores
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(if (feito) cores.entradaSuave else cores.primariaSuave),
            contentAlignment = Alignment.Center,
        ) {
            if (feito) Icon(FfIcons.Check, null, tint = cores.entradaTinta, modifier = Modifier.size(16.dp))
            else Text("$numero", style = FfTexto.valor.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize), color = cores.primariaTinta)
        }
        Spacer(Modifier.width(10.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = cores.tinta)
    }
}

// "o motorista, o veículo e a rota"
private fun juntarComE(itens: List<String>): String =
    if (itens.size <= 1) itens.joinToString() else itens.dropLast(1).joinToString(", ") + " e " + itens.last()

@Composable
private fun OpcaoMotorista(motorista: MotoristaDto, selecionado: Boolean, onClick: () -> Unit) {
    val cores = FfTheme.cores
    OpcaoSelecionavel(selecionado, onClick) {
        FfAvatar(motorista.nome, tamanho = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(motorista.nome, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(motorista.email, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (motorista.cnhVencida()) {
            Spacer(Modifier.width(8.dp))
            FfSelo("CNH vencida", Tom.SAIDA)
        }
    }
}

@Composable
private fun OpcaoVeiculo(veiculo: VeiculoDto, selecionado: Boolean, onClick: () -> Unit) {
    val cores = FfTheme.cores
    OpcaoSelecionavel(selecionado, onClick) {
        FfPlaca(veiculo.placa, tamanho = TamanhoPlaca.PEQUENA)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${veiculo.marca} ${veiculo.modelo}", style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${kmViagem(veiculo.hodometroAtual)} km · ${veiculo.capacidadeCargaToneladas} t", style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
        }
    }
}

@Composable
private fun OpcaoRota(rota: RotaEntity, selecionada: Boolean, onClick: () -> Unit) {
    val cores = FfTheme.cores
    OpcaoSelecionavel(selecionada, onClick) {
        Icon(FfIcons.Rota, null, tint = if (selecionada) cores.primariaTinta else cores.tinta3, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${rota.origem} → ${rota.destino}", style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${rota.nome} · cerca de ${kmViagem(rota.distanciaEstimadaKm)} km", style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// Linha tocável com borda; a escolhida ganha borda marinho e o ícone de marcado.
@Composable
private fun OpcaoSelecionavel(selecionada: Boolean, onClick: () -> Unit, conteudo: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val cores = FfTheme.cores
    val forma = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(forma)
            .background(if (selecionada) cores.primariaSuave else cores.superficie)
            .border(BorderStroke(if (selecionada) 2.dp else 1.dp, if (selecionada) cores.primaria else cores.linha), forma)
            .semantics { this.selected = selecionada }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        conteudo()
        if (selecionada) {
            Spacer(Modifier.width(8.dp))
            Icon(FfIcons.CheckCirculo, "Selecionado", tint = cores.primaria, modifier = Modifier.size(22.dp))
        }
    }
}
