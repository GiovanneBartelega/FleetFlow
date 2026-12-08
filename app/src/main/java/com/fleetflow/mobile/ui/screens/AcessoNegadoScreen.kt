package com.fleetflow.mobile.ui.screens

import androidx.compose.runtime.Composable
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.icons.FfIcons

// Os textos têm valor padrão: quem chama sem eles continua vendo "Acesso negado".
// A conta bloqueada usa a mesma tela com outros textos.
@Composable
fun AcessoNegadoScreen(
    onVoltarClick: () -> Unit,
    titulo: String = "Acesso negado",
    mensagem: String = "Seu perfil não tem permissão para acessar essa área do FleetFlow.",
    textoBotao: String = "Voltar",
) {
    TelaEstadoConta(
        icone = FfIcons.Cadeado,
        tom = Tom.SAIDA,
        titulo = titulo,
        mensagem = mensagem,
        textoPrincipal = textoBotao,
        onPrincipal = onVoltarClick,
    )
}
