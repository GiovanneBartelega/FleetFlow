package com.fleetflow.mobile

import android.graphics.Color as CorAndroid
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.fleetflow.mobile.data.model.UserResponseDto
import com.fleetflow.mobile.data.prefs.Aparencia
import com.fleetflow.mobile.data.prefs.PreferenciasApp
import com.fleetflow.mobile.data.repository.ApiException
import com.fleetflow.mobile.data.repository.AuthRepository
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.data.repository.FrotaRepository
import com.fleetflow.mobile.data.repository.PainelRepository
import com.fleetflow.mobile.data.repository.RotasRepository
import com.fleetflow.mobile.data.repository.MotoristasRepository
import com.fleetflow.mobile.data.repository.ViagemRepository
import com.fleetflow.mobile.data.repository.ViagensRepository
import com.fleetflow.mobile.data.sync.Conectividade
import com.fleetflow.mobile.data.sync.SyncScheduler
import com.fleetflow.mobile.ui.screens.AcessoNegadoScreen
import com.fleetflow.mobile.ui.screens.AguardandoScreen
import com.fleetflow.mobile.ui.screens.LoginScreen
import com.fleetflow.mobile.ui.screens.MovimentacaoRepo
import com.fleetflow.mobile.ui.theme.FleetFlowTheme
import com.fleetflow.mobile.ui.theme.Marinho
import com.fleetflow.mobile.ui.theme.TemaApp
import kotlinx.coroutines.launch
import java.io.IOException

// Antes do login, o MainActivity decide a tela. Depois, quem manda é o FleetFlowApp.
// A antiga tela de boas-vindas saiu: a abertura nativa do Android (logo no fundo marinho)
// fica na tela enquanto a sessão é conferida, e o app vai direto para o Login ou para o Início.
sealed class Tela {
    object Carregando : Tela()      // conferindo se já existe uma sessão salva
    object Login : Tela()
    object Aguardando : Tela()
    object ContaBloqueada : Tela()  // conta bloqueada ou desativada pelo administrador
    object App : Tela()
}

// Para onde vai um usuário conforme o status que a API devolve.
private fun telaPara(user: UserResponseDto): Tela = when (user.status) {
    "Ativo" -> Tela.App
    "AguardandoAprovacao" -> Tela.Aguardando
    else -> Tela.ContaBloqueada
}

// Véus das barras do sistema nos Androids antigos, onde o ícone escuro na barra não existe.
private val VEU_CLARO = CorAndroid.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val VEU_ESCURO = CorAndroid.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {

    // Segura a abertura nativa enquanto a sessão é conferida (no máximo 1,5 s).
    @Volatile
    private var conferindoSessao = true

    override fun onCreate(savedInstanceState: Bundle?) {
        val abertura = installSplashScreen()
        super.onCreate(savedInstanceState)
        val inicio = SystemClock.elapsedRealtime()
        abertura.setKeepOnScreenCondition {
            conferindoSessao && SystemClock.elapsedRealtime() - inicio < 1500
        }
        enableEdgeToEdge()

        FinanceRepository.init(applicationContext)
        FrotaRepository.init(applicationContext)
        // ViagemRepository: viagens no aparelho e fila de sincronização (offline-first).
        // ViagensRepository e RotasRepository: leitura das viagens e cadastro de rotas na API.
        ViagemRepository.init(applicationContext)
        ViagensRepository.init(applicationContext)
        RotasRepository.init(applicationContext)
        // Cache local dos painéis da home e de BI (entrega de 18/11).
        PainelRepository.init(applicationContext)
        Conectividade.iniciar(applicationContext)
        // Fila de sincronização: tenta agora e, depois, a cada 15 minutos quando houver rede.
        SyncScheduler.agendarPeriodico(applicationContext)
        SyncScheduler.enviarAgora(applicationContext)

        // "Remover animações" do Android também liga o modo sem animação do app.
        val animacoesDoSistemaDesligadas = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)

        setContent {
            val aparencia by remember { PreferenciasApp.aparencia(applicationContext) }
                .collectAsState(initial = Aparencia())
            val sistemaEscuro = isSystemInDarkTheme()
            val escuro = when (aparencia.tema) {
                TemaApp.SISTEMA -> sistemaEscuro
                TemaApp.CLARO -> false
                TemaApp.ESCURO -> true
            }

            val authRepository = remember { AuthRepository(applicationContext) }
            val scope = rememberCoroutineScope()

            var telaAtual by remember { mutableStateOf<Tela>(Tela.Carregando) }
            var usuario by remember { mutableStateOf<UserResponseDto?>(null) }

            // Ícones da barra de status: claros sobre o marinho (login e carregando) e no
            // tema escuro; escuros sobre o fundo claro do app.
            val iconesClaros = escuro || telaAtual is Tela.Login || telaAtual is Tela.Carregando
            DisposableEffect(iconesClaros, escuro) {
                enableEdgeToEdge(
                    statusBarStyle = if (iconesClaros) SystemBarStyle.dark(CorAndroid.TRANSPARENT)
                    else SystemBarStyle.light(CorAndroid.TRANSPARENT, CorAndroid.TRANSPARENT),
                    navigationBarStyle = if (escuro) SystemBarStyle.dark(VEU_ESCURO)
                    else SystemBarStyle.light(VEU_CLARO, VEU_ESCURO),
                )
                onDispose { }
            }

            FleetFlowTheme(
                darkTheme = escuro,
                reduzirAnimacoes = aparencia.reduzirAnimacoes || animacoesDoSistemaDesligadas,
            ) {
                fun entrar(user: UserResponseDto) {
                    usuario = user
                    PainelRepository.usarConta(user.id)
                    telaAtual = telaPara(user)
                }

                fun sair() {
                    scope.launch {
                        // Primeiro o cache dos painéis, que é só local: os números financeiros
                        // saem do aparelho mesmo que o logout na API demore ou falhe.
                        PainelRepository.limpar()
                        FinanceRepository.limparHistoricoDashboard()
                        authRepository.logout()
                        FrotaRepository.limpar()
                        ViagemRepository.limpar()
                    }
                    MovimentacaoRepo.clear()
                    FrotaRepository.clear()
                    ViagensRepository.limparEstado()
                    RotasRepository.limparEstado()
                    MotoristasRepository.limpar()
                    usuario = null
                    telaAtual = Tela.Login
                }

                // Confere a sessão de novo (botão "Verificar de novo" da tela de espera).
                fun conferirSessao() {
                    scope.launch {
                        val user = authRepository.getCurrentUser().getOrNull()
                        if (user != null) entrar(user)
                    }
                }

                // Sessão que sobrevive a fechar o app (US15).
                LaunchedEffect(Unit) {
                    if (!authRepository.isLoggedIn()) {
                        telaAtual = Tela.Login
                        conferindoSessao = false
                        return@LaunchedEffect
                    }
                    val resultado = authRepository.getCurrentUser()
                    val user = resultado.getOrNull()
                    val erro = resultado.exceptionOrNull()
                    telaAtual = when {
                        user != null -> { usuario = user; PainelRepository.usarConta(user.id); telaPara(user) }
                        // Sem conexão: entra com o usuário salvo no último acesso, para o
                        // motorista conseguir usar o app sem sinal.
                        erro is IOException -> {
                            val salvo = authRepository.getUsuarioSalvo()
                            if (salvo != null && salvo.status == "Ativo") {
                                usuario = salvo
                                PainelRepository.usarConta(salvo.id)
                                Tela.App
                            } else Tela.Login
                        }
                        erro is ApiException && erro.code == "ACCOUNT_PENDING" -> Tela.Aguardando
                        erro is ApiException && (erro.code == "ACCOUNT_BLOCKED" || erro.code == "ACCOUNT_DISABLED") -> Tela.ContaBloqueada
                        else -> Tela.Login   // sessão expirada ou inválida
                    }
                    conferindoSessao = false
                }

                // Troca de tela com um esmaecer curto (sem deslizar).
                AnimatedContent(
                    targetState = telaAtual,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "tela",
                ) { tela ->
                    when (tela) {
                        is Tela.Carregando -> TelaCarregando()

                        is Tela.Login -> LoginScreen(
                            onAccountPending = { telaAtual = Tela.Aguardando },
                            onAccountBlocked = { telaAtual = Tela.ContaBloqueada },
                            onUserLoginSuccess = { user -> entrar(user) },
                        )

                        is Tela.Aguardando -> AguardandoScreen(
                            onSairClick = { sair() },
                            onVerificar = { conferirSessao() },
                        )

                        is Tela.ContaBloqueada -> AcessoNegadoScreen(
                            titulo = "Conta bloqueada",
                            mensagem = "Sua conta foi bloqueada ou desativada. Fale com o administrador do FleetFlow.",
                            textoBotao = "Sair",
                            onVoltarClick = { sair() },
                        )

                        // A partir daqui, as abas vêm do perfil que o backend mandou.
                        is Tela.App -> usuario?.let { u ->
                            FleetFlowApp(usuario = u, onLogout = { sair() })
                        }
                    }
                }
            }
        }
    }
}

// Continuação da abertura nativa: mesmo fundo e mesma logo, com o indicador de progresso
// (só aparece se a conferência da sessão passar de 1,5 s, por exemplo com rede lenta).
@Composable
private fun TelaCarregando() {
    Box(Modifier.fillMaxSize().background(Marinho.c700), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "FleetFlow",
                modifier = Modifier.size(240.dp),
            )
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                trackColor = Marinho.c600,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text("Conferindo sua sessão…", color = Marinho.c200, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
