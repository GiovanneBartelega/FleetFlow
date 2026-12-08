package com.fleetflow.mobile.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.repository.FalhaPainel
import com.fleetflow.mobile.data.repository.Painel
import com.fleetflow.mobile.data.repository.RegrasCache
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.delay
import java.lang.reflect.Type

// Estados de carregamento dos painéis (entrega de 18/11), no visual 2.0. Especificação:
// "Lista carregando: skeleton nos cards, e não tela em branco"; "Falha de rede: Tentar de
// novo"; "Gráfico sem dados mostra estado vazio explicando o que fazer"; cache com carimbo
// "atualizado às HH:mm".

// Cria o painel da tela e já carrega: mostra o que está salvo e busca na API se passou da
// validade. Trocar a chave (outro período) troca o painel. Para listas e tipos genéricos,
// passe o tipo com TypeToken: object : TypeToken<List<X>>() {}.type
@Composable
fun <T : Any> rememberPainel(chave: String, tipo: Type, buscar: suspend () -> T): Painel<T> {
    // A busca mais recente que a tela passou, mesmo que ela mude sem trocar a chave.
    val buscarAtual by rememberUpdatedState(buscar)
    val painel = remember(chave) { Painel(chave, tipo, buscar = { buscarAtual() }) }
    LaunchedEffect(painel) { painel.carregar() }
    return painel
}

// Bloco com brilho no lugar de um número ou de um gráfico que ainda não chegou.
// `cor` ficou por compatibilidade; o esqueleto usa as cores do tema.
@Composable
fun BlocoEsqueleto(
    modifier: Modifier = Modifier,
    forma: Shape = RoundedCornerShape(8.dp),
    @Suppress("UNUSED_PARAMETER") cor: Color = Color.Unspecified,
) {
    Box(modifier.ffBrilho(forma).semantics { contentDescription = "Carregando" })
}

// "Atualizado às 18:42" e o botão de atualizar; enquanto busca a versão nova, gira.
@Composable
fun CarimboAtualizacao(
    atualizadoEm: Long,
    atualizando: Boolean,
    onAtualizar: () -> Unit,
    modifier: Modifier = Modifier,
    cor: Color = Color.Unspecified,
) {
    val tinta = if (cor == Color.Unspecified) FfTheme.cores.tinta3 else cor
    // Relê a hora a cada minuto: com a tela aberta na virada do dia, o texto passa a ter a data.
    val agora by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(60_000)
            value = System.currentTimeMillis()
        }
    }
    Row(modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(FfIcons.Sincronizado, null, tint = tinta, modifier = Modifier.size(16.dp))
        Text(
            "  " + RegrasCache.textoAtualizacao(atualizadoEm, agora),
            style = MaterialTheme.typography.labelMedium,
            color = tinta,
        )
        if (atualizando) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(16.dp), color = tinta, strokeWidth = 2.dp)
            }
        } else {
            FfBotaoIcone(FfIcons.Atualizar, "Atualizar", onAtualizar, cor = tinta)
        }
    }
}

// Aviso quando a busca falha. Com números na tela, diz que eles são os salvos no aparelho;
// sem nada salvo, explica o que falta. Sempre com Tentar de novo.
@Composable
fun AvisoPainel(
    falha: FalhaPainel,
    temDadosSalvos: Boolean,
    onTentarDeNovo: () -> Unit,
    modifier: Modifier = Modifier,
    tentando: Boolean = false,
    @Suppress("UNUSED_PARAMETER") fundo: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") conteudo: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") corErro: Color = Color.Unspecified,
) {
    FfAviso(
        texto = RegrasCache.textoAviso(falha.semConexao, falha.mensagem, temDadosSalvos),
        modifier = modifier,
        tom = if (falha.semConexao) Tom.ALERTA else Tom.SAIDA,
        icone = if (falha.semConexao) FfIcons.SemSinal else FfIcons.AlertaCirculo,
        acao = if (tentando) "Tentando..." else "Tentar de novo",
        onAcao = if (tentando) null else onTentarDeNovo,
    )
}

// Gráfico ou lista sem dados no período: a frase diz o que fazer, nunca uma área em branco.
@Composable
fun EstadoVazioPainel(
    icone: ImageVector,
    texto: String,
    modifier: Modifier = Modifier,
    acao: String? = null,
    onAcao: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") cor: Color = Color.Unspecified,
) {
    FfVazio(
        titulo = "Nada por aqui",
        mensagem = texto,
        modifier = modifier,
        icone = icone,
        acao = acao,
        onAcao = if (acao != null) onAcao else null,
    )
}
