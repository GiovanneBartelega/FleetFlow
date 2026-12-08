package com.fleetflow.mobile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.CorSelo
import com.fleetflow.mobile.ui.theme.FfMovimento
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import com.fleetflow.mobile.ui.theme.Sora

// =======================================================================================
// TOPO DAS TELAS
// =======================================================================================

// Título grande (Sora 24) nas telas das abas; com "voltar", título menor (Sora 18).
@Composable
fun FfTopo(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    onVoltar: (() -> Unit)? = null,
    acoes: @Composable RowScope.() -> Unit = {},
) {
    val cores = FfTheme.cores
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 64.dp)
            .padding(start = if (onVoltar != null) 4.dp else MargemTela, end = 4.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onVoltar != null) {
            FfBotaoIcone(FfIcons.Voltar, "Voltar", onVoltar)
            Spacer(Modifier.width(4.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                titulo,
                style = if (onVoltar != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = cores.tinta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        acoes()
    }
}

// Cabeçalho de seção dentro da tela: título + ação opcional ("Ver todos").
@Composable
fun FfSecao(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    acao: String? = null,
    onAcao: (() -> Unit)? = null,
) {
    val cores = FfTheme.cores
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, color = cores.tinta, modifier = Modifier.semantics { heading() })
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = cores.tinta3)
            }
        }
        if (acao != null && onAcao != null) {
            FfLinkTexto(acao, onAcao)
        }
    }
}

@Composable
fun FfLinkTexto(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, icone: ImageVector? = FfIcons.ChevronDireita) {
    val cores = FfTheme.cores
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texto, style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp), color = cores.primariaTinta)
        if (icone != null) Icon(icone, null, tint = cores.primariaTinta, modifier = Modifier.size(18.dp))
    }
}

// =======================================================================================
// CARTÕES
// =======================================================================================

@Composable
fun FfCartao(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    cor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cores = FfTheme.cores
    val forma = RoundedCornerShape(20.dp)
    Column(
        modifier
            .ffSuperficie(cores, forma, cor ?: cores.superficie)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

// Lista agrupada num cartão (linhas com divisória entre elas).
@Composable
fun FfGrupo(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val cores = FfTheme.cores
    Column(modifier.fillMaxWidth().ffSuperficie(cores, RoundedCornerShape(20.dp)), content = content)
}

@Composable
fun FfDivisor(modifier: Modifier = Modifier, inicio: Dp = 0.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = inicio)
            .height(1.dp)
            .background(FfTheme.cores.linha),
    )
}

// Cartão principal em marinho, com as linhas de rota de fundo (o motivo da marca).
@Composable
fun FfHeroi(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val cores = FfTheme.cores
    val forma = RoundedCornerShape(24.dp)
    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (cores.claro) Modifier.graphicsLayer {
                    shadowElevation = 12.dp.toPx(); shape = forma; clip = true
                    ambientShadowColor = Color(0x380A365E); spotShadowColor = Color(0x380A365E)
                } else Modifier.clip(forma),
            )
            .background(cores.heroi)
            .drawWithCache {
                val traco = Stroke(width = 1.5.dp.toPx())
                val w = size.width
                val h = size.height
                val a = Path().apply {
                    moveTo(w * 0.42f, -10f)
                    cubicTo(w * 0.53f, h * 0.13f, w * 0.70f, h * 0.10f, w * 0.78f, h * 0.23f)
                    cubicTo(w * 0.86f, h * 0.36f, w * 0.84f, h * 0.50f, w + 20f, h * 0.53f)
                }
                val b = Path().apply {
                    moveTo(w * 0.58f, -10f)
                    cubicTo(w * 0.66f, h * 0.10f, w * 0.84f, h * 0.07f, w * 0.92f, h * 0.20f)
                    cubicTo(w * 0.97f, h * 0.28f, w, h * 0.38f, w + 20f, h * 0.41f)
                }
                val c = Path().apply {
                    moveTo(-10f, h * 0.86f)
                    cubicTo(w * 0.17f, h * 0.79f, w * 0.34f, h * 0.93f, w * 0.56f, h * 0.85f)
                    cubicTo(w * 0.78f, h * 0.77f, w * 0.89f, h * 0.74f, w + 20f, h * 0.80f)
                }
                onDrawBehind {
                    drawPath(a, cores.heroiLinha, style = traco)
                    drawPath(b, cores.heroiLinha, style = traco)
                    drawPath(c, cores.heroiLinha, style = traco)
                    drawCircle(cores.heroiLinha, radius = 4.dp.toPx(), center = Offset(w * 0.78f, h * 0.23f), style = traco)
                }
            }
            .padding(contentPadding),
    ) {
        Column(content = content)
    }
}

// =======================================================================================
// SELOS, BOLHAS, AVATAR, LEGENDA
// =======================================================================================

@Composable
fun FfSelo(texto: String, tom: Tom, modifier: Modifier = Modifier, icone: ImageVector? = null) {
    Row(
        modifier
            .height(26.dp)
            .clip(CircleShape)
            .background(tom.fundo())
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icone != null) Icon(icone, null, tint = tom.tinta(), modifier = Modifier.size(14.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = tom.tinta(), maxLines = 1)
    }
}

// Selo âmbar cheio (variação positiva no cartão principal).
@Composable
fun FfSeloDestaque(texto: String, modifier: Modifier = Modifier, icone: ImageVector? = null) {
    val cores = FfTheme.cores
    Row(
        modifier.height(26.dp).clip(CircleShape).background(cores.destaque).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icone != null) Icon(icone, null, tint = cores.sobreDestaque, modifier = Modifier.size(14.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = cores.sobreDestaque, maxLines = 1)
    }
}

@Composable
fun FfBolha(icone: ImageVector, tom: Tom, modifier: Modifier = Modifier, tamanho: Dp = 44.dp, tamanhoIcone: Dp = 22.dp) {
    Box(
        modifier.size(tamanho).clip(RoundedCornerShape(tamanho * 0.32f)).background(tom.fundo()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, null, tint = tom.tinta(), modifier = Modifier.size(tamanhoIcone))
    }
}

@Composable
fun FfAvatar(nome: String, modifier: Modifier = Modifier, tamanho: Dp = 44.dp) {
    val cores = FfTheme.cores
    Box(
        modifier.size(tamanho).clip(CircleShape).background(cores.primaria),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            iniciais(nome),
            color = cores.sobrePrimaria,
            fontFamily = Sora,
            fontWeight = FontWeight.Bold,
            fontSize = (tamanho.value * 0.34f).sp,
        )
    }
}

@Composable
fun FfLegenda(cor: Color, texto: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(cor))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = FfTheme.cores.tinta2)
    }
}

// =======================================================================================
// LINHAS DE LISTA
// =======================================================================================

@Composable
fun FfLinha(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    icone: ImageVector? = null,
    tom: Tom = Tom.NEUTRO,
    onClick: (() -> Unit)? = null,
    inicio: (@Composable () -> Unit)? = null,
    final: (@Composable () -> Unit)? = null,
    linhasSubtitulo: Int = 1,
) {
    val cores = FfTheme.cores
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 68.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            inicio != null -> inicio()
            icone != null -> FfBolha(icone, tom)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitulo.isNullOrBlank()) {
                Text(subtitulo, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = cores.tinta3, maxLines = linhasSubtitulo, overflow = TextOverflow.Ellipsis)
            }
        }
        if (final != null) final()
    }
}

// Valor em lista: verde com "+" nas entradas, tinta normal com "−" nas saídas.
@Composable
fun FfValor(valor: Double, entrada: Boolean, modifier: Modifier = Modifier, comSinal: Boolean = true) {
    val cores = FfTheme.cores
    Text(
        (if (comSinal) (if (entrada) "+ " else "− ") else "") + reais(kotlin.math.abs(valor)),
        style = FfTexto.valor,
        color = if (entrada) cores.entradaTinta else cores.tinta,
        maxLines = 1,
        modifier = modifier,
    )
}

// =======================================================================================
// BOTÕES
// =======================================================================================

enum class EstiloBotao { PRIMARIO, DESTAQUE, CONTORNO, SUAVE, PERIGO, TEXTO }

@Composable
fun FfBotao(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    estilo: EstiloBotao = EstiloBotao.PRIMARIO,
    icone: ImageVector? = null,
    grande: Boolean = false,
    enabled: Boolean = true,
    carregando: Boolean = false,
) {
    val cores = FfTheme.cores
    val interacao = remember { MutableInteractionSource() }
    val pressionado by interacao.collectIsPressedAsState()
    val escala by animateFloatAsState(
        if (pressionado && !FfTheme.reduzirAnimacoes) 0.97f else 1f,
        tween(FfMovimento.RAPIDO, easing = FfMovimento.padrao),
        label = "aperto",
    )
    val ativo = enabled && !carregando
    val (fundo, conteudo) = when {
        !ativo && estilo != EstiloBotao.TEXTO && estilo != EstiloBotao.CONTORNO -> cores.afundado to cores.tinta3
        estilo == EstiloBotao.PRIMARIO -> cores.primaria to cores.sobrePrimaria
        estilo == EstiloBotao.DESTAQUE -> cores.destaque to cores.sobreDestaque
        estilo == EstiloBotao.SUAVE -> cores.primariaSuave to cores.primariaTinta
        estilo == EstiloBotao.PERIGO -> cores.saidaSuave to cores.saidaTinta
        else -> Color.Transparent to (if (ativo) cores.primariaTinta else cores.tinta3)
    }
    val forma = RoundedCornerShape(if (grande) 16.dp else 14.dp)
    Row(
        modifier
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .defaultMinSize(minHeight = if (grande) 56.dp else 52.dp)
            .clip(forma)
            .background(fundo)
            .then(if (estilo == EstiloBotao.CONTORNO) Modifier.border(BorderStroke(1.5.dp, cores.linha2), forma) else Modifier)
            .clickable(interactionSource = interacao, indication = androidx.compose.material3.ripple(), enabled = ativo, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (estilo == EstiloBotao.TEXTO) 12.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (carregando) {
            CircularProgressIndicator(Modifier.size(18.dp), color = conteudo, strokeWidth = 2.dp)
        } else if (icone != null) {
            Icon(icone, null, tint = conteudo, modifier = Modifier.size(if (grande) 22.dp else 20.dp))
        }
        Text(
            texto,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = if (grande) 17.sp else 16.sp),
            color = conteudo,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun FfBotaoIcone(
    icone: ImageVector,
    descricao: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selo: Int? = null,
    ponto: Boolean = false,
    cor: Color? = null,
    fundo: Color? = null,
    enabled: Boolean = true,
) {
    val cores = FfTheme.cores
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(if (fundo != null) Modifier.background(fundo) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, null, tint = (cor ?: cores.tinta2).copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(24.dp))
        if (selo != null && selo > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 6.dp)
                    .heightIn(min = 18.dp)
                    .clip(CircleShape)
                    .background(CorSelo)
                    .border(2.dp, cores.fundo, CircleShape)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (selo > 99) "99+" else selo.toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        } else if (ponto) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = (-10).dp, y = 10.dp).size(10.dp)
                    .clip(CircleShape).background(cores.destaque).border(2.dp, cores.fundo, CircleShape),
            )
        }
    }
}

// Botão de ação principal flutuante, em âmbar.
@Composable
fun FfFab(texto: String?, icone: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, descricao: String? = texto) {
    val cores = FfTheme.cores
    if (texto != null) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(18.dp),
            containerColor = cores.destaque,
            contentColor = cores.sobreDestaque,
            icon = { Icon(icone, null) },
            text = { Text(texto, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)) },
        )
    } else {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.semantics { if (descricao != null) contentDescription = descricao },
            shape = RoundedCornerShape(18.dp),
            containerColor = cores.destaque,
            contentColor = cores.sobreDestaque,
        ) { Icon(icone, null) }
    }
}

// =======================================================================================
// FILTROS E SEGMENTADO
// =======================================================================================

@Composable
fun FfChip(
    texto: String,
    selecionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contagem: Int? = null,
    icone: ImageVector? = null,
) {
    val cores = FfTheme.cores
    val fundo by animateColorAsState(if (selecionado) cores.primaria else cores.superficie, tween(FfMovimento.CURTO), label = "chip")
    val conteudo by animateColorAsState(if (selecionado) cores.sobrePrimaria else cores.tinta2, tween(FfMovimento.CURTO), label = "chipTexto")
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(fundo)
            .then(if (!selecionado) Modifier.border(1.dp, cores.linha2, CircleShape) else Modifier)
            .selectable(selected = selecionado, onClick = onClick, role = Role.Tab)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icone != null) Icon(icone, null, tint = conteudo, modifier = Modifier.size(18.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp), color = conteudo, maxLines = 1)
        if (contagem != null) {
            Text(contagem.toString(), style = FfTexto.valor.copy(fontSize = 13.sp), color = conteudo.copy(alpha = 0.85f))
        }
    }
}

// Linha de filtros que rola na horizontal, de ponta a ponta da tela.
@Composable
fun FfFiltros(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = MargemTela),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// Controle segmentado (período, abas curtas). O indicador desliza até a opção escolhida.
@Composable
fun FfSegmentado(
    opcoes: List<String>,
    selecionado: Int,
    onSelecionar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cores = FfTheme.cores
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(cores.afundado)
            .padding(3.dp),
    ) {
        val largura = maxWidth / opcoes.size.coerceAtLeast(1)
        val deslocamento by animateDpAsState(
            largura * selecionado,
            tween(if (FfTheme.reduzirAnimacoes) 0 else 260, easing = FfMovimento.padrao),
            label = "segmento",
        )
        Box(
            Modifier
                .offset(x = deslocamento)
                .width(largura)
                .height(44.dp)
                .ffSuperficie(cores, CircleShape, if (cores.claro) cores.superficie else cores.superficie2),
        )
        Row(Modifier.fillMaxWidth()) {
            opcoes.forEachIndexed { i, texto ->
                val ativo = i == selecionado
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(CircleShape)
                        .selectable(selected = ativo, onClick = { onSelecionar(i) }, role = Role.Tab),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        texto,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
                        color = if (ativo) cores.tinta else cores.tinta2,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// =======================================================================================
// PLACA MERCOSUL E LINHA DA ROTA
// =======================================================================================

enum class TamanhoPlaca(val largura: Dp, val faixa: Dp, val fonte: Int, val altura: Dp) {
    PEQUENA(76.dp, 6.dp, 13, 18.dp),
    NORMAL(92.dp, 8.dp, 16, 22.dp),
    GRANDE(156.dp, 13.dp, 27, 40.dp),
}

@Composable
fun FfPlaca(codigo: String, modifier: Modifier = Modifier, tamanho: TamanhoPlaca = TamanhoPlaca.NORMAL) {
    val forma = RoundedCornerShape(if (tamanho == TamanhoPlaca.GRANDE) 9.dp else 6.dp)
    Column(
        modifier
            .width(tamanho.largura)
            .clip(forma)
            .background(Color.White)
            .border(if (tamanho == TamanhoPlaca.GRANDE) 2.dp else 1.5.dp, Color(0xFF23324A), forma)
            .semantics { contentDescription = "Placa ${codigo.uppercase()}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(tamanho.faixa).background(Color(0xFF1F4FA8)), contentAlignment = Alignment.Center) {
            if (tamanho != TamanhoPlaca.PEQUENA) {
                Text("BRASIL", color = Color.White, fontSize = (tamanho.faixa.value * 0.62f).sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, lineHeight = (tamanho.faixa.value).sp)
            }
        }
        Text(
            codigo.uppercase(),
            color = Color(0xFF0F1E33),
            fontFamily = Sora,
            fontWeight = FontWeight.Bold,
            fontSize = tamanho.fonte.sp,
            letterSpacing = (tamanho.fonte * 0.06f).sp,
            lineHeight = tamanho.altura.value.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

// A linha da rota: ponto de saída, trilha tracejada e anel âmbar de chegada (o traço do F).
// Com progresso, o trecho feito fica cheio e o caminhão aparece onde o motorista está.
@Composable
fun FfLinhaRota(
    progresso: Float?,
    modifier: Modifier = Modifier,
    noHeroi: Boolean = false,
    mostrarCaminhao: Boolean = true,
) {
    val cores = FfTheme.cores
    val alvo = (progresso ?: 0f).coerceIn(0f, 1f)
    val animado by animateFloatAsState(
        alvo,
        tween(if (FfTheme.reduzirAnimacoes) 0 else 800, easing = FfMovimento.desacelerar),
        label = "rota",
    )
    val corFeito = if (noHeroi) cores.sobreHeroi else cores.primaria
    val corTrilha = if (noHeroi) Color.White.copy(alpha = 0.28f) else cores.linha2
    val corFundoAnel = if (noHeroi) cores.heroi else cores.superficie
    BoxWithConstraints(modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.CenterStart) {
        Canvas(Modifier.fillMaxWidth().height(32.dp)) {
            val y = size.height / 2
            val inicioX = 6.dp.toPx()
            val fimX = size.width - 8.dp.toPx()
            drawLine(
                corTrilha, Offset(inicioX, y), Offset(fimX, y), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
            )
            if (progresso != null && animado > 0f) {
                drawLine(corFeito, Offset(inicioX, y), Offset(inicioX + (fimX - inicioX) * animado, y), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(corFeito, radius = 6.dp.toPx(), center = Offset(inicioX, y))
            drawCircle(corFundoAnel, radius = 8.dp.toPx(), center = Offset(fimX, y))
            drawCircle(cores.destaque, radius = 6.25.dp.toPx(), center = Offset(fimX, y), style = Stroke(3.5.dp.toPx()))
        }
        if (progresso != null && mostrarCaminhao) {
            val xDp = 6.dp + (maxWidth - 14.dp) * animado
            Box(
                Modifier
                    .offset(x = xDp - 16.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (noHeroi) cores.heroi else cores.superficie)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(cores.destaque),
                contentAlignment = Alignment.Center,
            ) {
                Icon(FfIcons.Caminhao, null, tint = cores.sobreDestaque, modifier = Modifier.size(16.dp))
            }
        }
    }
}

// Barra de progresso com cantos arredondados (revisão, metas, proporções).
@Composable
fun FfMedidor(progresso: Float, modifier: Modifier = Modifier, cor: Color? = null, altura: Dp = 8.dp) {
    val cores = FfTheme.cores
    val animado by animateFloatAsState(
        progresso.coerceIn(0f, 1f),
        tween(if (FfTheme.reduzirAnimacoes) 0 else 700, easing = FfMovimento.desacelerar),
        label = "medidor",
    )
    Box(modifier.fillMaxWidth().height(altura).clip(CircleShape).background(cores.afundado)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(animado).clip(CircleShape).background(cor ?: cores.primaria))
    }
}

// =======================================================================================
// INTERRUPTOR, AVISO, ESTADO VAZIO, INDICADOR
// =======================================================================================

@Composable
fun FfInterruptor(
    titulo: String,
    marcado: Boolean,
    onMudar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    icone: ImageVector? = null,
) {
    val cores = FfTheme.cores
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = marcado, onValueChange = onMudar, role = Role.Switch)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icone != null) FfBolha(icone, Tom.NEUTRO, tamanho = 40.dp, tamanhoIcone = 20.dp)
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = cores.tinta)
            if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = cores.tinta3)
        }
        Switch(
            checked = marcado,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = cores.primaria,
                checkedThumbColor = cores.sobrePrimaria,
                uncheckedTrackColor = cores.linha2,
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
fun FfAviso(
    texto: String,
    modifier: Modifier = Modifier,
    tom: Tom = Tom.INFO,
    icone: ImageVector = FfIcons.Info,
    titulo: String? = null,
    acao: String? = null,
    onAcao: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tom.fundo()).padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icone, null, tint = tom.tinta(), modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            if (titulo != null) Text(titulo, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = tom.tinta())
            Text(texto, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp), color = tom.tinta())
        }
        if (acao != null && onAcao != null) {
            Text(
                acao,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
                color = tom.tinta(),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onAcao).padding(horizontal = 10.dp, vertical = 12.dp),
            )
        }
    }
}

// Estado vazio: a linha da rota em vez de ilustração pesada, o que aconteceu e o que fazer.
@Composable
fun FfVazio(
    titulo: String,
    mensagem: String,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    acao: String? = null,
    onAcao: (() -> Unit)? = null,
) {
    val cores = FfTheme.cores
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icone != null) {
            FfBolha(icone, Tom.INFO, tamanho = 64.dp, tamanhoIcone = 30.dp)
        } else {
            Canvas(Modifier.width(168.dp).height(96.dp)) {
                val p = Path().apply {
                    moveTo(16.dp.toPx(), 76.dp.toPx())
                    cubicTo(56.dp.toPx(), 76.dp.toPx(), 48.dp.toPx(), 28.dp.toPx(), 92.dp.toPx(), 28.dp.toPx())
                    cubicTo(126.dp.toPx(), 28.dp.toPx(), 140.dp.toPx(), 52.dp.toPx(), 152.dp.toPx(), 20.dp.toPx())
                }
                drawPath(p, cores.linha2, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 10.dp.toPx()))))
                drawCircle(cores.primaria, 8.dp.toPx(), Offset(16.dp.toPx(), 76.dp.toPx()))
                drawCircle(cores.superficie, 10.dp.toPx(), Offset(152.dp.toPx(), 20.dp.toPx()))
                drawCircle(cores.destaque, 7.5.dp.toPx(), Offset(152.dp.toPx(), 20.dp.toPx()), style = Stroke(5.dp.toPx()))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(titulo, style = MaterialTheme.typography.titleLarge, color = cores.tinta, textAlign = TextAlign.Center)
        Text(mensagem, style = MaterialTheme.typography.bodyMedium, color = cores.tinta2, textAlign = TextAlign.Center)
        if (acao != null && onAcao != null) {
            Spacer(Modifier.height(8.dp))
            FfBotao(acao, onAcao, icone = FfIcons.Mais)
        }
    }
}

// Indicador (KPI) em cartão: rótulo, número grande e rodapé opcional.
@Composable
fun FfIndicador(
    rotulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    tom: Tom = Tom.INFO,
    rodape: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val cores = FfTheme.cores
    FfCartao(modifier, onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icone != null) FfBolha(icone, tom, tamanho = 32.dp, tamanhoIcone = 18.dp)
            Text(rotulo, style = MaterialTheme.typography.bodySmall, color = cores.tinta3, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        Text(valor, style = FfTexto.numero, color = cores.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (rodape != null) {
            Spacer(Modifier.height(6.dp))
            rodape()
        }
    }
}
