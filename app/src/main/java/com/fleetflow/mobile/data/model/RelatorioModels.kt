package com.fleetflow.mobile.data.model

// Respostas dos relatórios da API (src/services/relatorios.js e docs/CONTRATO-RELATORIOS-25-11.md).
// Campos que a API devolve como null quando não dá para dividir (ex.: custo por km sem km rodado)
// ficam como Double? aqui. Todos têm valor padrão: campo que não vier não quebra a leitura.

// GET /api/relatorios/rentabilidade: um grupo por veículo, rota ou motorista.
data class RelatorioResponseDto(
    val grupos: List<RelatorioGrupoDto> = emptyList(),
    val totais: RelatorioTotaisDto = RelatorioTotaisDto(),
)

data class RelatorioGrupoDto(
    val chave: String? = null,
    val rotulo: String? = null,
    val viagens: Int = 0,
    val viagensSemKm: Int = 0,
    val receita: Double = 0.0,
    val despesa: Double = 0.0,
    val custoVariavel: Double = 0.0,
    val lucro: Double = 0.0,
    val margemPercentual: Double? = null,
    val kmRodados: Double = 0.0,
    val receitaPorKm: Double? = null,
    val custoPorKm: Double? = null,
    val lucroPorKm: Double? = null,
    val litros: Double = 0.0,
    val consumoMedioKmL: Double? = null,
    val precoMedioLitro: Double? = null,
)

data class RelatorioTotaisDto(
    val viagens: Int = 0,
    val viagensSemKm: Int = 0,
    val receita: Double = 0.0,
    val despesa: Double = 0.0,
    val custoVariavel: Double = 0.0,
    val lucro: Double = 0.0,
    val margemPercentual: Double? = null,
    val kmRodados: Double = 0.0,
    val receitaPorKm: Double? = null,
    val custoPorKm: Double? = null,
    val lucroPorKm: Double? = null,
    val litros: Double = 0.0,
    val consumoMedioKmL: Double? = null,
    val precoMedioLitro: Double? = null,
)

// GET /api/relatorios/financeiro (US14): todas as transações do período e o resumo por categoria.
data class RelatorioFinanceiroDto(
    val totais: TotaisFinanceiroDto = TotaisFinanceiroDto(),
    val transacoes: List<TransacaoRelatorioDto> = emptyList(),
    val resumoPorCategoria: List<CategoriaRelatorioDto> = emptyList(),
)

data class TotaisFinanceiroDto(
    val transacoes: Int = 0,
    val receitas: Double = 0.0,
    val despesas: Double = 0.0,
    val resultado: Double = 0.0,
)

data class TransacaoRelatorioDto(
    val id: String? = null,
    val data: String? = null,            // "2026-11-03": pagamento (caixa) ou vencimento (competência)
    val descricao: String? = null,
    val categoria: String? = null,
    val tipo: String? = null,            // "Entrada" ou "Saida"
    val formaPagamento: String? = null,
    val valor: Double = 0.0,             // sempre positivo; o tipo diz se entra ou sai
    val status: String? = null,          // "Pago" ou "Pendente"
)

data class CategoriaRelatorioDto(
    val categoriaId: String? = null,
    val categoria: String? = null,
    val tipo: String? = null,
    val quantidade: Int = 0,
    val valor: Double = 0.0,
)

// GET /api/relatorios/logistico: uma linha por viagem encerrada no período.
data class RelatorioLogisticoDto(
    val linhas: List<ViagemRelatorioDto> = emptyList(),
    val totais: TotaisLogisticoDto = TotaisLogisticoDto(),
)

data class ViagemRelatorioDto(
    val id: String? = null,
    val data: String? = null,            // fechamento da viagem, em UTC
    val rota: String? = null,
    val veiculo: String? = null,         // placa
    val motorista: String? = null,
    val kmRodados: Double = 0.0,
    val receitas: Double = 0.0,
    val despesas: Double = 0.0,
    val resultado: Double = 0.0,
    val custoPorKm: Double? = null,
    val litros: Double = 0.0,
    val consumoMedio: Double? = null,    // km/L
)

data class TotaisLogisticoDto(
    val viagens: Int = 0,
    val kmRodados: Double = 0.0,
    val receitas: Double = 0.0,
    val despesas: Double = 0.0,
    val litros: Double = 0.0,
    val resultado: Double = 0.0,
    val custoPorKm: Double? = null,
    val consumoMedio: Double? = null,
)

// O que a tela mostra e exporta: um dos três relatórios, conforme o filtro. É também o que fica
// no cache local dos painéis, para a exportação funcionar sem conexão.
data class RelatorioCompleto(
    val financeiro: RelatorioFinanceiroDto? = null,
    val logistico: RelatorioLogisticoDto? = null,
    val rentabilidade: RelatorioResponseDto? = null,
)
