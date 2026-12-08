package com.fleetflow.mobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.fleetflow.mobile.R
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.repository.ApiException
import com.fleetflow.mobile.data.repository.AuthRepository
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBolha
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfDivisor
import com.fleetflow.mobile.ui.components.Largura
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.ffEntrada
import com.fleetflow.mobile.ui.components.larguraJanela
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.Ambar
import com.fleetflow.mobile.ui.theme.FfMovimento
import com.fleetflow.mobile.ui.theme.FfTheme
import com.fleetflow.mobile.ui.theme.Marinho
import com.fleetflow.mobile.ui.theme.Sora
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Usuários de teste inseridos no banco (um por perfil) para validar o app sem
// depender de uma conta Google real. Exigem DEV_LOGIN=true na API (uso local).
private data class PerfilDeTeste(val rotulo: String, val email: String)

private val PERFIS_DE_TESTE = listOf(
    PerfilDeTeste("Administrador", "admin.teste@fleetflow.com"),
    PerfilDeTeste("Financeiro", "financeiro.teste@fleetflow.com"),
    PerfilDeTeste("Gestor de Frota", "gestorfrota.teste@fleetflow.com"),
    PerfilDeTeste("Operador Motorista", "motorista.teste@fleetflow.com"),
)

// Troca o erro técnico ("Failed to connect to /10.0.2.2:3000") por uma mensagem que
// diz o que fazer (US15). Erros da API já chegam em português.
private fun mensagemDeErroLogin(erro: Throwable?): String = when (erro) {
    is java.io.IOException ->
        "Não foi possível conectar ao servidor. Confira a internet ou se a API está rodando e tente de novo."
    null -> "Falha no login."
    else -> erro.message ?: "Falha no login."
}

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit = {},
    onUserLoginSuccess: (UserResponseDto) -> Unit = { onLoginSuccess() },
    onAccountPending: () -> Unit = {},
    onAccountBlocked: () -> Unit = {}
) {
    var carregando by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var mostrarPerfisDeTeste by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val authRepository = remember { AuthRepository(context) }
    val coroutineScope = rememberCoroutineScope()

    fun tratarResultado(result: Result<UserResponseDto>) {
        if (result.isSuccess) {
            onUserLoginSuccess(result.getOrThrow())
            return
        }
        val erro = result.exceptionOrNull()
        if (erro is ApiException) {
            when (erro.code) {
                "ACCOUNT_PENDING" -> { onAccountPending(); return }
                "ACCOUNT_BLOCKED", "ACCOUNT_DISABLED" -> { onAccountBlocked(); return }
            }
        }
        errorMessage = mensagemDeErroLogin(erro)
    }

    fun performRealGoogleLogin() {
        coroutineScope.launch {
            carregando = true
            errorMessage = null
            try {
                val credentialManager = CredentialManager.create(context)
                val webClientId = context.getString(R.string.default_web_client_id)

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setServerClientId(webClientId)
                    .setFilterByAuthorizedAccounts(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(context, request)
                val credential = result.credential

                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken
                    tratarResultado(authRepository.loginWithGoogle(idToken))
                } else {
                    errorMessage = "Tipo de credencial inválido."
                }
            } catch (ex: NoCredentialException) {
                errorMessage = "Nenhuma conta Google encontrada no aparelho. Adicione uma conta Google nas Configurações do Android" +
                    if (com.fleetflow.mobile.BuildConfig.DEBUG) " ou use um perfil de teste." else "."
            } catch (ex: GetCredentialCancellationException) {
                errorMessage = "Login com Google cancelado."
            } catch (ex: GetCredentialException) {
                errorMessage = "Login Google falhou: ${ex.message}"
            } catch (ex: Exception) {
                errorMessage = "Erro inesperado: ${ex.message}"
            } finally {
                carregando = false
            }
        }
    }

    fun performDevLogin(email: String) {
        coroutineScope.launch {
            carregando = true
            errorMessage = null
            tratarResultado(authRepository.loginDev(email))
            carregando = false
        }
    }

    val cores = FfTheme.cores
    val largo = larguraJanela() != Largura.COMPACTA

    val painelEntrar: @Composable (Modifier) -> Unit = { mod ->
        Column(
            mod
                .background(cores.superficie)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text("Entrar", style = MaterialTheme.typography.headlineMedium, color = cores.tinta)
                Spacer(Modifier.height(4.dp))
                Text("Use a conta Google cadastrada pela sua empresa.", style = MaterialTheme.typography.bodyLarge, color = cores.tinta2)
            }
            FfBotao(
                texto = if (carregando) "Entrando..." else "Entrar com Google",
                onClick = { performRealGoogleLogin() },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Entrar,
                grande = true,
                carregando = carregando,
            )
            if (errorMessage != null) {
                FfAviso(errorMessage!!, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo)
            }
            if (com.fleetflow.mobile.BuildConfig.DEBUG) {
                FfBotao(
                    texto = if (mostrarPerfisDeTeste) "Esconder perfis de teste" else "Perfis de teste (emulador)",
                    onClick = { mostrarPerfisDeTeste = !mostrarPerfisDeTeste },
                    modifier = Modifier.fillMaxWidth(),
                    estilo = EstiloBotao.TEXTO,
                    icone = FfIcons.Usuarios,
                    enabled = !carregando,
                )
                AnimatedVisibility(
                    visible = mostrarPerfisDeTeste,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PERFIS_DE_TESTE.forEach { perfil ->
                            FfBotao(
                                texto = "Entrar como ${perfil.rotulo}",
                                onClick = { performDevLogin(perfil.email) },
                                modifier = Modifier.fillMaxWidth(),
                                estilo = EstiloBotao.CONTORNO,
                                enabled = !carregando,
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FfBolha(FfIcons.Seguro, Tom.INFO, tamanho = 32.dp, tamanhoIcone = 18.dp)
                Text(
                    "Seus registros ficam salvos no aparelho e são enviados sozinhos quando a internet voltar.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = cores.tinta2,
                )
            }
            FfDivisor()
            Text(
                "Primeiro acesso? Sua conta fica aguardando a liberação do administrador.",
                style = MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
            )
        }
    }

    if (largo) {
        Row(Modifier.fillMaxSize().background(Marinho.c700)) {
            PainelMarca(Modifier.weight(1f).fillMaxHeight())
            Box(
                Modifier.fillMaxHeight().width(460.dp).background(cores.fundo).statusBarsPadding().navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                painelEntrar(
                    Modifier
                        .padding(24.dp)
                        .widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(28.dp)),
                )
            }
        }
    } else {
        Column(Modifier.fillMaxSize().background(Marinho.c700)) {
            PainelMarca(Modifier.weight(1f).fillMaxWidth())
            painelEntrar(
                Modifier
                    .fillMaxWidth()
                    .ffEntrada(1)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding(),
            )
        }
    }
}

// Parte marinho do login: logo, mapa de rotas e a frase da marca.
@Composable
private fun PainelMarca(modifier: Modifier) {
    val reduzir = FfTheme.reduzirAnimacoes
    val tracado = remember { Animatable(if (reduzir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduzir) {
            delay(200)
            tracado.animateTo(1f, tween(1100, easing = FfMovimento.desacelerar))
        }
    }
    Box(modifier.statusBarsPadding()) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val linhas = Color.White.copy(alpha = 0.08f)
            val traco = Stroke(1.5.dp.toPx())
            fun curva(x0: Float, y0: Float, c1x: Float, c1y: Float, c2x: Float, c2y: Float, x1: Float, y1: Float) =
                Path().apply { moveTo(x0 * w, y0 * h); cubicTo(c1x * w, c1y * h, c2x * w, c2y * h, x1 * w, y1 * h) }
            listOf(
                curva(-0.03f, 0.22f, 0.25f, 0.18f, 0.45f, 0.30f, 1.03f, 0.17f),
                curva(-0.03f, 0.38f, 0.20f, 0.42f, 0.50f, 0.34f, 1.03f, 0.43f),
                curva(-0.03f, 0.56f, 0.30f, 0.52f, 0.60f, 0.62f, 1.03f, 0.50f),
                curva(0.23f, -0.02f, 0.30f, 0.30f, 0.18f, 0.55f, 0.33f, 1.02f),
                curva(0.69f, -0.02f, 0.64f, 0.30f, 0.80f, 0.55f, 0.74f, 1.02f),
                curva(-0.03f, 0.78f, 0.30f, 0.74f, 0.66f, 0.82f, 1.03f, 0.73f),
            ).forEach { drawPath(it, linhas, style = traco) }

            val rota = curva(0.16f, 0.65f, 0.40f, 0.65f, 0.36f, 0.45f, 0.51f, 0.44f)
            rota.cubicTo(0.66f * w, 0.43f * h, 0.78f * w, 0.38f * h, 0.82f * w, 0.27f * h)
            val medida = PathMeasure().apply { setPath(rota, false) }
            val parcial = Path()
            medida.getSegment(0f, medida.length * tracado.value, parcial, true)
            drawPath(parcial, Ambar.c500, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Color.White, 7.dp.toPx(), Offset(0.16f * w, 0.65f * h))
            if (tracado.value > 0.98f) {
                drawCircle(Marinho.c700, 9.dp.toPx(), Offset(0.82f * w, 0.27f * h))
                drawCircle(Ambar.c500, 7.dp.toPx(), Offset(0.82f * w, 0.27f * h), style = Stroke(4.dp.toPx()))
            }
        }
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.logo_fleetflow), contentDescription = null, modifier = Modifier.size(44.dp))
                Text("FleetFlow", fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Ambar.c500)
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Sua frota e o seu caixa no mesmo lugar.",
                fontFamily = Sora,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                color = Color.White,
                modifier = Modifier.widthIn(max = 340.dp).ffEntrada(0),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(FfIcons.SemSinal, null, tint = Marinho.c200, modifier = Modifier.size(18.dp))
                Text(
                    "Viagens, abastecimentos e lançamentos, mesmo sem internet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Marinho.c200,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
