package com.fleetflow.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Campos, seletores e diálogos no visual 2.0. As assinaturas antigas (MoneyField, AppDropdown,
// EmptyState, formatMoney) continuam as mesmas para as telas que já usavam.

// ---------------------------------------------------------------
// CAMPO DE TEXTO
// ---------------------------------------------------------------

@Composable
fun ffCoresCampo(): TextFieldColors {
    val c = FfTheme.cores
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.primaria,
        unfocusedBorderColor = c.linha2,
        focusedLabelColor = c.primariaTinta,
        unfocusedLabelColor = c.tinta3,
        cursorColor = c.primaria,
        focusedContainerColor = c.superficie,
        unfocusedContainerColor = c.superficie,
        disabledContainerColor = c.afundado,
        disabledBorderColor = c.linha,
        disabledTextColor = c.tinta2,
        disabledLabelColor = c.tinta3,
        focusedTextColor = c.tinta,
        unfocusedTextColor = c.tinta,
        errorBorderColor = c.saidaTinta,
        errorLabelColor = c.saidaTinta,
        errorSupportingTextColor = c.saidaTinta,
        focusedLeadingIconColor = c.tinta2,
        unfocusedLeadingIconColor = c.tinta3,
        focusedTrailingIconColor = c.tinta2,
        unfocusedTrailingIconColor = c.tinta3,
    )
}

@Composable
fun FfCampo(
    valor: String,
    onValor: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    icone: ImageVector? = null,
    teclado: KeyboardOptions = KeyboardOptions.Default,
    acoesTeclado: KeyboardActions = KeyboardActions.Default,
    erro: String? = null,
    ajuda: String? = null,
    linhaUnica: Boolean = true,
    habilitado: Boolean = true,
    final: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        label = { Text(rotulo) },
        placeholder = placeholder?.let { { Text(it, color = FfTheme.cores.tinta3) } },
        leadingIcon = icone?.let { { Icon(it, null, modifier = Modifier.size(20.dp)) } },
        trailingIcon = final,
        keyboardOptions = teclado,
        keyboardActions = acoesTeclado,
        isError = erro != null,
        supportingText = (erro ?: ajuda)?.let { { Text(it) } },
        singleLine = linhaUnica,
        minLines = if (linhaUnica) 1 else 3,
        enabled = habilitado,
        shape = RoundedCornerShape(14.dp),
        colors = ffCoresCampo(),
        modifier = modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------
// 1) CAMPO DE VALOR (R$)
// ---------------------------------------------------------------

@Composable
fun MoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    errorText: String? = null,
) {
    val texto = formatMoney(value)
    OutlinedTextField(
        value = TextFieldValue(texto, selection = TextRange(texto.length)),
        onValueChange = { digitado ->
            onValueChange(digitado.text.filter { it.isDigit() }.trimStart('0').take(12))
        },
        label = { Text(label) },
        leadingIcon = { Text("R$", style = MaterialTheme.typography.bodyMedium, color = FfTheme.cores.tinta2) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        isError = isError,
        supportingText = { if (isError && errorText != null) Text(errorText) },
        singleLine = true,
        textStyle = FfTexto.valor.copy(fontSize = 17.sp, color = FfTheme.cores.tinta),
        shape = RoundedCornerShape(14.dp),
        colors = ffCoresCampo(),
        modifier = modifier.fillMaxWidth(),
    )
}

// Transforma "123450" em "1.234,50".
fun formatMoney(digits: String): String {
    if (digits.isEmpty()) return ""
    val cents = digits.toLong()
    val reais = (cents / 100).toString().reversed().chunked(3).joinToString(".").reversed()
    return "%s,%02d".format(reais, cents % 100)
}

// ---------------------------------------------------------------
// 2) SELETOR COM PESQUISA
// ---------------------------------------------------------------

@Composable
fun AppDropdown(
    label: String,
    options: List<String>,
    selected: String?,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    habilitado: Boolean = true,
) {
    val cores = FfTheme.cores
    var expanded by remember { mutableStateOf(false) }
    var pesquisa by remember { mutableStateOf("") }
    val filtradas = remember(options, pesquisa) {
        if (pesquisa.isBlank()) options else options.filter { it.contains(pesquisa.trim(), ignoreCase = true) }
    }

    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = habilitado,
            label = { Text(label) },
            placeholder = { Text("Selecione", color = cores.tinta3) },
            leadingIcon = icone?.let { { Icon(it, null, modifier = Modifier.size(20.dp)) } },
            trailingIcon = { Icon(if (expanded) FfIcons.ChevronCima else FfIcons.ChevronBaixo, contentDescription = "Abrir opções") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = ffCoresCampo(),
            modifier = Modifier.fillMaxWidth(),
        )
        // Recebe o toque em toda a área do campo.
        Box(
            Modifier
                .matchParentSize()
                .clickable(enabled = habilitado, role = Role.DropdownList) {
                    pesquisa = ""
                    expanded = true
                },
        )
    }

    if (expanded) {
        Dialog(
            onDismissRequest = { expanded = false; pesquisa = "" },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 560.dp).heightIn(max = 620.dp),
                shape = RoundedCornerShape(28.dp),
                color = cores.superficie,
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(label, style = MaterialTheme.typography.titleLarge, color = cores.tinta)
                    if (options.size > 6) {
                        FfCampo(pesquisa, { pesquisa = it }, "Pesquisar", icone = FfIcons.Buscar)
                    }
                    if (filtradas.isEmpty()) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 100.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (options.isEmpty()) "Nenhuma opção disponível." else "Nenhum resultado para “$pesquisa”.",
                                color = cores.tinta2,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                            items(filtradas, key = { it }) { opcao ->
                                val marcada = opcao == selected
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable(role = Role.Button) {
                                            onSelected(opcao)
                                            expanded = false
                                            pesquisa = ""
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        opcao,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (marcada) cores.primariaTinta else cores.tinta,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (marcada) Icon(FfIcons.Check, null, tint = cores.primariaTinta, modifier = Modifier.size(20.dp))
                                }
                                FfDivisor()
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { expanded = false; pesquisa = "" }) { Text("Fechar", color = cores.primariaTinta) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------
// 3) DATA (calendário do Material 3, guardando "dd/MM/aaaa" como a tela já fazia)
// ---------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FfCampoData(
    valor: String,
    onValor: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    erro: String? = null,
    permitirLimpar: Boolean = false,
) {
    val cores = FfTheme.cores
    var aberto by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            label = { Text(rotulo) },
            placeholder = { Text("dd/mm/aaaa", color = cores.tinta3) },
            leadingIcon = { Icon(FfIcons.Calendario, null, modifier = Modifier.size(20.dp)) },
            isError = erro != null,
            supportingText = erro?.let { { Text(it) } },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = ffCoresCampo(),
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clickable(role = Role.Button) { aberto = true })
    }
    if (aberto) {
        CalendarioEmPortugues {
            val inicial = dataDaTela(valor) ?: LocalDate.now()
            val estado = rememberDatePickerState(
                initialSelectedDateMillis = inicial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            )
            DatePickerDialog(
                onDismissRequest = { aberto = false },
                confirmButton = {
                    TextButton(onClick = {
                        estado.selectedDateMillis?.let { ms ->
                            onValor(dataBr(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()))
                        }
                        aberto = false
                    }) { Text("Usar data", color = cores.primariaTinta) }
                },
                dismissButton = {
                    Row {
                        if (permitirLimpar && valor.isNotBlank()) {
                            TextButton(onClick = { onValor(""); aberto = false }) { Text("Limpar", color = cores.saidaTinta) }
                        }
                        TextButton(onClick = { aberto = false }) { Text("Cancelar", color = cores.tinta2) }
                    }
                },
                colors = DatePickerDefaults.colors(containerColor = cores.superficie),
            ) {
                CalendarioEmPortugues {
                    DatePicker(
                        state = estado,
                        colors = DatePickerDefaults.colors(
                            containerColor = cores.superficie,
                            selectedDayContainerColor = cores.primaria,
                            selectedDayContentColor = cores.sobrePrimaria,
                            todayDateBorderColor = cores.destaque,
                            todayContentColor = cores.tinta,
                        ),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------
// 4) ESTADO VAZIO (assinatura antiga) e DIÁLOGO DE CONFIRMAÇÃO
// ---------------------------------------------------------------

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    FfVazio(titulo = title, mensagem = message, modifier = modifier, icone = icon, acao = actionLabel, onAcao = onAction)
}

// Confirmação com o mesmo visual em todo o app. Ação destrutiva fica em vermelho.
@Composable
fun FfConfirmar(
    titulo: String,
    mensagem: String,
    confirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    perigo: Boolean = true,
    icone: ImageVector? = if (perigo) FfIcons.Lixeira else FfIcons.Info,
    carregando: Boolean = false,
    erro: String? = null,
) {
    val cores = FfTheme.cores
    AlertDialog(
        onDismissRequest = { if (!carregando) onCancelar() },
        containerColor = cores.superficie,
        shape = RoundedCornerShape(28.dp),
        icon = icone?.let { { FfBolha(it, if (perigo) Tom.SAIDA else Tom.INFO, tamanho = 48.dp, tamanhoIcone = 24.dp) } },
        title = { Text(titulo, style = MaterialTheme.typography.titleLarge, color = cores.tinta, textAlign = TextAlign.Center) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(mensagem, style = MaterialTheme.typography.bodyMedium, color = cores.tinta2)
                if (erro != null) FfAviso(erro, tom = Tom.SAIDA, icone = FfIcons.AlertaCirculo)
            }
        },
        confirmButton = {
            FfBotao(
                if (carregando) "Aguarde..." else confirmar,
                onConfirmar,
                estilo = if (perigo) EstiloBotao.PERIGO else EstiloBotao.PRIMARIO,
                carregando = carregando,
            )
        },
        dismissButton = {
            FfBotao("Cancelar", onCancelar, estilo = EstiloBotao.TEXTO, enabled = !carregando)
        },
    )
}

// ---------------------------------------------------------------
// 5) TELA DE FORMULÁRIO (cheia, com o botão de salvar sempre visível acima do teclado)
// ---------------------------------------------------------------

@Composable
fun FfTelaFormulario(
    titulo: String,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    rodape: (@Composable ColumnScope.() -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val cores = FfTheme.cores
    Column(modifier.fillMaxSize().background(cores.fundo).imePadding()) {
        FfTopo(titulo, subtitulo = subtitulo, onVoltar = onVoltar)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MargemTela)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp), content = conteudo)
        }
        if (rodape != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(cores.superficie)
                    .navigationBarsPadding()
                    .padding(horizontal = MargemTela, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), content = rodape)
            }
        }
    }
}

// Rótulo pequeno em maiúsculas acima de um grupo de campos.
@Composable
fun FfRotuloGrupo(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = FfTheme.cores.tinta3,
        modifier = modifier.padding(start = 4.dp, top = 4.dp),
    )
}

// Espaço no fim das listas para o botão flutuante não cobrir o último item.
@Composable
fun FfEspacoFab() = Spacer(Modifier.height(88.dp))
