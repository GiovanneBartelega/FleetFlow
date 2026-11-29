package com.fleetflow.mobile.data.export

import com.fleetflow.mobile.data.model.RelatorioCompleto
import com.fleetflow.mobile.data.model.RelatorioGrupoDto
import com.fleetflow.mobile.data.model.RelatorioLogisticoDto

// Uma linha do relatório logístico (especificação, Módulo 6): data, rota, veículo, motorista,
// km rodados, receitas, despesas, resultado, custo por km e consumo médio (e os litros).
data class LinhaViagemRelatorio(
    val data: String?,        // como veio da API; na tela e nos arquivos, dataBrDaApi
    val rota: String,
    val veiculo: String,
    val motorista: String,
    val kmRodados: Double,
    val receita: Double,
    val despesa: Double,
    val resultado: Double,
    val custoPorKm: Double?,
    val litros: Double,
    val consumoMedioKmL: Double?,
)

// Monta as linhas que a tela, o PDF e o CSV mostram. Sem Android, para o teste unitário.
object LinhasRelatorio {

    // A tela mostra só o começo das listas longas; o PDF e o CSV levam tudo.
    const val LIMITE_NA_TELA = 100

    // GET /api/relatorios/logistico já manda uma linha por viagem encerrada, em ordem de
    // fechamento, com rota, placa e motorista. Viagem sem rota aparece com o começo do id.
    fun porViagem(logistico: RelatorioLogisticoDto): List<LinhaViagemRelatorio> =
        logistico.linhas.map { v ->
            LinhaViagemRelatorio(
                data = v.data,
                rota = v.rota?.takeIf { it.isNotBlank() } ?: "Viagem ${v.id?.take(8) ?: "sem identificação"}",
                veiculo = v.veiculo?.takeIf { it.isNotBlank() }?.let(::placaBr).orEmpty(),
                motorista = v.motorista.orEmpty(),
                kmRodados = v.kmRodados,
                receita = v.receitas,
                despesa = v.despesas,
                resultado = v.resultado,
                custoPorKm = v.custoPorKm,
                litros = v.litros,
                consumoMedioKmL = v.consumoMedio,
            )
        }

    // Nome do grupo da rentabilidade: a placa vem da API sem o hífen; grupo sem vínculo
    // (lançamento sem veículo, por exemplo) ganha um nome em vez de ficar em branco.
    fun rotuloGrupo(g: RelatorioGrupoDto, tipo: TipoRelatorio): String {
        val rotulo = g.rotulo?.takeIf { it.isNotBlank() } ?: g.chave?.takeIf { it.isNotBlank() }
            ?: return "(sem vínculo)"
        return if (tipo == TipoRelatorio.VEICULO) placaBr(rotulo) else rotulo
    }

    // Quantas linhas de dados o arquivo vai ter (para a barra de progresso da exportação).
    fun quantidade(completo: RelatorioCompleto): Int =
        (completo.financeiro?.let { it.transacoes.size + it.resumoPorCategoria.size } ?: 0) +
            (completo.logistico?.linhas?.size ?: 0) +
            (completo.rentabilidade?.grupos?.size ?: 0)

    fun vazio(completo: RelatorioCompleto): Boolean = when {
        completo.financeiro != null -> completo.financeiro.transacoes.isEmpty()
        completo.logistico != null -> completo.logistico.linhas.isEmpty()
        completo.rentabilidade != null -> completo.rentabilidade.grupos.isEmpty()
        else -> true
    }
}
