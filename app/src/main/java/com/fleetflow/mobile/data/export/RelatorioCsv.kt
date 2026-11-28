package com.fleetflow.mobile.data.export

import com.fleetflow.mobile.data.model.RelatorioCompleto
import java.time.ZoneId
import java.util.Locale

// CSV para abrir direto no Excel em português e importar em planilha ou sistema contábil
// (especificação, Módulo 6, e US14): uma linha por registro, sem formatação. A primeira linha é o
// cabeçalho; não há título, filtros nem linha de total. UTF-8 com BOM, separador ";",
// vírgula decimal, sem símbolo de moeda e datas em dd/MM/yyyy.
object RelatorioCsv {

    private val PT_BR = Locale("pt", "BR")
    val BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    // Escreve o CSV em `saida` (o arquivo, na exportação). `progresso` recebe quantas linhas de
    // dados já foram escritas.
    fun escrever(
        completo: RelatorioCompleto,
        tipo: TipoRelatorio,
        saida: Appendable,
        zona: ZoneId = ZoneId.systemDefault(),
        progresso: (Int) -> Unit = {},
    ) {
        var feitas = 0
        fun linha(vararg campos: String) {
            campos.forEachIndexed { i, campo ->
                if (i > 0) saida.append(';')
                saida.append(escapar(campo))
            }
            saida.append("\r\n")
        }
        fun dado(vararg campos: String) { linha(*campos); progresso(++feitas) }

        when {
            completo.financeiro != null -> {
                // US14: Data, Descrição, Categoria, Valor e Status de todas as transações do período.
                linha("Data", "Descrição", "Categoria", "Tipo", "Forma de pagamento", "Status", "Valor (R$)")
                completo.financeiro.transacoes.forEach { t ->
                    dado(
                        dataBrDaApi(t.data, zona), t.descricao.orEmpty(), t.categoria.orEmpty(), tipoBr(t.tipo),
                        t.formaPagamento.orEmpty(), t.status.orEmpty(), num(t.valor),
                    )
                }
            }
            completo.logistico != null -> {
                linha(
                    "Data", "Rota", "Veículo", "Motorista", "Km rodados", "Receitas (R$)", "Despesas (R$)",
                    "Resultado (R$)", "Custo por km (R$)", "Litros", "Consumo médio (km/L)",
                )
                LinhasRelatorio.porViagem(completo.logistico).forEach { l ->
                    dado(
                        dataBrDaApi(l.data, zona), l.rota, l.veiculo, l.motorista, num(l.kmRodados, 0),
                        num(l.receita), num(l.despesa), num(l.resultado), num(l.custoPorKm), num(l.litros),
                        num(l.consumoMedioKmL),
                    )
                }
            }
            else -> {
                linha(
                    tipo.coluna, "Viagens", "Receitas (R$)", "Despesas (R$)", "Resultado (R$)", "Margem (%)",
                    "Km rodados", "Custo por km (R$)", "Litros", "Consumo médio (km/L)",
                )
                completo.rentabilidade?.grupos.orEmpty().forEach { g ->
                    dado(
                        LinhasRelatorio.rotuloGrupo(g, tipo), g.viagens.toString(),
                        num(g.receita), num(g.despesa), num(g.lucro), num(g.margemPercentual, 1),
                        num(g.kmRodados, 0), num(g.custoPorKm), num(g.litros), num(g.consumoMedioKmL),
                    )
                }
            }
        }
    }

    fun gerar(completo: RelatorioCompleto, tipo: TipoRelatorio, zona: ZoneId = ZoneId.systemDefault()): String =
        StringBuilder().also { escrever(completo, tipo, it, zona) }.toString()

    // O arquivo: BOM + UTF-8. Sem o BOM, o Excel em português abre os acentos errado.
    fun bytes(csv: String): ByteArray = BOM + csv.toByteArray(Charsets.UTF_8)

    // Número com vírgula decimal e sem separador de milhar (o Excel reconhece como número).
    // Valor que a API não calcula (custo por km sem km rodado) fica vazio.
    internal fun num(v: Double?, casas: Int = 2): String =
        if (v == null) "" else String.format(PT_BR, "%.${casas}f", v)

    // Aspas quando tem ; " ou quebra de linha. Texto que começa com = + @ ganha um apóstrofo
    // para o Excel não interpretar como fórmula.
    internal fun escapar(valor: String): String {
        var v = valor
        if (v.isNotEmpty() && v[0] in "=+@") v = "'$v"
        return if (v.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
    }
}
