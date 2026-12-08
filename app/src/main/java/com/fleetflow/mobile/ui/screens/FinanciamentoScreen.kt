package com.fleetflow.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.fleetflow.mobile.data.model.DividaRequestDto
import com.fleetflow.mobile.data.repository.FinanceRepository
import com.fleetflow.mobile.data.repository.isoDate
import com.fleetflow.mobile.ui.components.AppDropdown
import com.fleetflow.mobile.ui.components.FfAviso
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfCampo
import com.fleetflow.mobile.ui.components.FfCampoData
import com.fleetflow.mobile.ui.components.FfCartao
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.FfTelaFormulario
import com.fleetflow.mobile.ui.components.MoneyField
import com.fleetflow.mobile.ui.components.Tom
import com.fleetflow.mobile.ui.components.reais
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTexto
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.launch
import java.math.BigDecimal

// Financiamento: cadastra a dívida e a API gera as parcelas como lançamentos pendentes.
@Composable
fun FinanciamentoScreen(onVoltarClick: () -> Unit, @Suppress("UNUSED_PARAMETER") formatarComoData: (String) -> String = { it }) {
    BackHandler { onVoltarClick() }
    val cores = FfTheme.cores
    var descricao by remember { mutableStateOf("") }
    var valor by remember { mutableStateOf("") }
    var quantidade by remember { mutableStateOf("") }
    var vencimento by remember { mutableStateOf(hoje) }
    var categoria by remember { mutableStateOf<String?>(null) }
    var forma by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var mensagem by remember { mutableStateOf<Pair<String, Boolean>?>(null) }   // texto, sucesso
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { runCatching { FinanceRepository.catalogs() }.onFailure { mensagem = (it.message ?: "Erro") to false } }

    val parcelas = quantidade.toIntOrNull() ?: 0
    val centavos = valor.toLongOrNull() ?: 0

    FfTelaFormulario(
        titulo = "Novo financiamento",
        subtitulo = "As parcelas viram lançamentos pendentes",
        onVoltar = onVoltarClick,
        rodape = {
            FfBotao(
                if (busy) "Salvando..." else "Salvar financiamento",
                onClick = {
                    scope.launch {
                        busy = true
                        runCatching {
                            require(descricao.isNotBlank()) { "Informe a descrição" }
                            require(parcelas in 1..480) { "Informe de 1 a 480 parcelas" }
                            require(centavos > 0) { "Informe um valor maior que zero" }
                            val cat = FinanceRepository.categorias.firstOrNull { it.titulo == categoria } ?: error("Selecione uma categoria")
                            val method = FinanceRepository.formas.firstOrNull { it.nome == forma } ?: error("Selecione uma forma de pagamento")
                            val date = isoDate(vencimento) ?: error("Informe a data do primeiro vencimento")
                            FinanceRepository.createDivida(
                                DividaRequestDto(descricao.trim(), cat.id, method.id, parcelas, BigDecimal.valueOf(centavos, 2).toPlainString(), date)
                            )
                        }.onSuccess {
                            mensagem = "Financiamento salvo com $parcelas ${if (parcelas == 1) "parcela" else "parcelas"}." to true
                            descricao = ""; valor = ""; quantidade = ""
                        }.onFailure { mensagem = (it.message ?: "Falha ao salvar") to false }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                icone = FfIcons.Salvar,
                grande = true,
                carregando = busy,
            )
        },
    ) {
        mensagem?.let { (texto, ok) ->
            FfAviso(texto, tom = if (ok) Tom.ENTRADA else Tom.SAIDA, icone = if (ok) FfIcons.CheckCirculo else FfIcons.AlertaCirculo)
        }
        FfCampo(descricao, { descricao = it }, "Descrição", placeholder = "Ex.: Financiamento Volvo FH 540", icone = FfIcons.Texto)
        MoneyField(value = valor, onValueChange = { valor = it }, label = "Valor da parcela")
        FfCampo(
            quantidade,
            { quantidade = it.filter(Char::isDigit).take(3) },
            "Quantidade de parcelas",
            icone = FfIcons.Calendario,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Number),
            ajuda = "De 1 a 480",
        )
        FfCampoData(vencimento, { vencimento = it }, "Primeiro vencimento")
        FfRotuloGrupo("Classificação")
        AppDropdown("Categoria", FinanceRepository.categorias.filter { it.tipo == "Saida" }.map { it.titulo }, categoria, { categoria = it }, icone = FfIcons.Categoria)
        AppDropdown("Forma de pagamento", FORMAS, forma, { forma = it }, icone = FfIcons.Cartao)

        if (parcelas > 0 && centavos > 0) {
            FfCartao(Modifier.fillMaxWidth(), cor = cores.primariaSuave) {
                Text("Total do financiamento", style = MaterialTheme.typography.bodySmall, color = cores.primariaTinta)
                Text(reais(centavos * parcelas / 100.0), style = FfTexto.numero, color = cores.tinta)
                Column {
                    Text(
                        "$parcelas × ${reais(centavos / 100.0)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cores.tinta2,
                    )
                }
            }
        }
    }
}
