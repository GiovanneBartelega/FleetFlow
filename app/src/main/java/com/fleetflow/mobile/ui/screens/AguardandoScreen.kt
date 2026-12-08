package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.R
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfBolha
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme

// Um modelo só para as telas de estado da conta (aguardando liberação, acesso negado,
// conta bloqueada): logo no topo, ícone, título, explicação e as ações embaixo.
@Composable
fun TelaEstadoConta(
    icone: ImageVector,
    tom: Tom,
    titulo: String,
    mensagem: String,
    textoPrincipal: String,
    onPrincipal: () -> Unit,
    textoSecundario: String? = null,
    onSecundario: (() -> Unit)? = null,
) {
    val cores = FfTheme.cores
    Column(
        Modifier
            .fillMaxSize()
            .background(cores.fundo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.logo_fleetflow), contentDescription = "Logo do FleetFlow", modifier = Modifier.size(52.dp))
        Column(
            Modifier.weight(1f).widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            FfBolha(icone, tom, modifier = Modifier.ffEntrada(0), tamanho = 76.dp, tamanhoIcone = 34.dp)
            Spacer(Modifier.height(20.dp))
            Text(titulo, style = MaterialTheme.typography.headlineSmall, color = cores.tinta, textAlign = TextAlign.Center, modifier = Modifier.ffEntrada(1))
            Spacer(Modifier.height(8.dp))
            Text(mensagem, style = MaterialTheme.typography.bodyLarge, color = cores.tinta2, textAlign = TextAlign.Center, modifier = Modifier.ffEntrada(2))
        }
        Column(Modifier.fillMaxWidth().widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FfBotao(textoPrincipal, onPrincipal, Modifier.fillMaxWidth(), grande = true)
            if (textoSecundario != null && onSecundario != null) {
                FfBotao(textoSecundario, onSecundario, Modifier.fillMaxWidth(), estilo = EstiloBotao.CONTORNO, grande = true)
            }
        }
    }
}

@Composable
fun AguardandoScreen(onSairClick: () -> Unit, onVerificar: (() -> Unit)? = null) {
    TelaEstadoConta(
        icone = FfIcons.Ampulheta,
        tom = Tom.ALERTA,
        titulo = "Seu acesso está em análise",
        mensagem = "O administrador da empresa precisa liberar sua conta antes de você usar o FleetFlow. Quando for aprovada, é só abrir o app de novo.",
        textoPrincipal = if (onVerificar != null) "Verificar de novo" else "Sair da conta",
        onPrincipal = onVerificar ?: onSairClick,
        textoSecundario = if (onVerificar != null) "Sair da conta" else null,
        onSecundario = if (onVerificar != null) onSairClick else null,
    )
}
