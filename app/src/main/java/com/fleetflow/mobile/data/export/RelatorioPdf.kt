package com.fleetflow.mobile.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.graphics.toArgb
import com.fleetflow.mobile.R
import com.fleetflow.mobile.data.model.RelatorioCompleto
import com.fleetflow.mobile.data.model.RelatorioFinanceiroDto
import com.fleetflow.mobile.data.model.RelatorioLogisticoDto
import com.fleetflow.mobile.data.model.RelatorioResponseDto
import com.fleetflow.mobile.ui.theme.AmbarDourado
import com.fleetflow.mobile.ui.theme.Branco
import com.fleetflow.mobile.ui.theme.CinzaSuave
import com.fleetflow.mobile.ui.theme.FundoInsight
import com.fleetflow.mobile.ui.theme.Petroleo
import com.fleetflow.mobile.ui.theme.TextoPrincipal
import com.fleetflow.mobile.ui.theme.TextoSecundario
import com.fleetflow.mobile.ui.theme.VerdeEsmeralda
import com.fleetflow.mobile.ui.theme.Vermelho
import java.io.File
import java.io.FileOutputStream

// PDF feito com a API nativa do Android (android.graphics.pdf.PdfDocument), sem biblioteca nova
// no Gradle. Especificação, Módulo 6: cabeçalho com a logo, período e filtros, os totais, a
// tabela detalhada e, no financeiro, o resumo por categoria; sem conexão, o rodapé diz a data
// dos dados sincronizados. As cores são os tokens do tema (Color.kt).
//
// As linhas são desenhadas uma a uma, sem montar a tabela inteira na memória: o relatório
// financeiro de 12 meses passa de 30 mil transações.
object RelatorioPdf {

    private const val MARGEM = 36f
    private const val PAD = 4f
    private const val ALTURA_LINHA = 18f
    private const val ALTURA_TITULO = 22f
    private const val RODAPE = 34f            // espaço reservado no pé de cada página
    private const val TAMANHO_TEXTO = 8.5f
    private const val TAMANHO_MINIMO = 5.5f   // número que não cabe na coluna encolhe até aqui

    private val COR_PRIMARIA = Petroleo.toArgb()
    private val COR_ACENTO = AmbarDourado.toArgb()
    private val COR_TEXTO = TextoPrincipal.toArgb()
    private val COR_SECUNDARIA = TextoSecundario.toArgb()
    private val COR_ZEBRA = CinzaSuave.toArgb()
    private val COR_AVISO = FundoInsight.toArgb()
    private val COR_POSITIVO = VerdeEsmeralda.toArgb()
    private val COR_NEGATIVO = Vermelho.toArgb()
    private val COR_BRANCO = Branco.toArgb()

    private class Coluna(val titulo: String, val peso: Float, val numero: Boolean)
    private class Celula(val texto: String, val cor: Int? = null)
    private class Cartao(val rotulo: String, val valor: String, val cor: Int)

    // Uma tabela do documento. As linhas são geradas na hora de desenhar (`linha(i)`).
    private class Tabela(
        val titulo: String?,
        val colunas: List<Coluna>,
        val quantidade: Int,
        val linha: (Int) -> List<Celula>,
        val total: List<Celula>?,
    )

    private class Documento(
        val paisagem: Boolean,
        val cartoes: List<Cartao>,
        val tabelas: List<Tabela>,
        val nota: String?,
    )

    // `progresso` recebe quantas linhas de dados já foram desenhadas.
    fun gerar(
        context: Context,
        destino: File,
        completo: RelatorioCompleto,
        filtros: FiltrosRelatorio,
        origem: OrigemDados,
        progresso: (Int) -> Unit = {},
    ) {
        val modelo = montar(completo, filtros)
        val largura = if (modelo.paisagem) 842 else 595   // A4 em pontos (1/72 pol)
        val altura = if (modelo.paisagem) 595 else 842
        val logo = carregarLogo(context)
        val doc = PdfDocument()
        try {
            val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_TEXTO; textSize = TAMANHO_TEXTO }
            val negrito = Paint(texto).apply { typeface = Typeface.DEFAULT_BOLD }
            val zebra = Paint().apply { color = COR_ZEBRA }
            val util = largura - 2 * MARGEM

            var numero = 0
            var pagina: PdfDocument.Page? = null
            var y = 0f
            var feitas = 0
            var tabelaAtual: Tabela? = null
            var larguras: List<Float> = emptyList()

            fun cabe(alturaExtra: Float) = y + alturaExtra <= altura - RODAPE

            // Título da seção e linha com os nomes das colunas.
            fun abrirTabela(t: Tabela, continuacao: Boolean) {
                val c = pagina!!.canvas
                t.titulo?.let {
                    val titulo = if (continuacao) "$it (continuação)" else it
                    c.drawText(titulo, MARGEM, y + 14f, Paint(negrito).apply { textSize = 10.5f; color = COR_PRIMARIA })
                    y += ALTURA_TITULO
                }
                y = cabecalhoTabela(c, y, t.colunas, larguras)
            }

            // Fecha a página atual (com o rodapé) e abre outra. No meio de uma tabela, a nova
            // página repete o título e os nomes das colunas.
            fun novaPagina() {
                pagina?.let { rodape(it.canvas, largura, altura, numero, filtros, origem); doc.finishPage(it) }
                numero++
                val p = doc.startPage(PdfDocument.PageInfo.Builder(largura, altura, numero).create())
                pagina = p
                y = if (numero == 1) cabecalho(p.canvas, largura, logo, modelo.cartoes, filtros, origem) else MARGEM
                tabelaAtual?.let { abrirTabela(it, continuacao = true) }
            }

            novaPagina()
            modelo.tabelas.forEachIndexed { indice, t ->
                tabelaAtual = null
                larguras = largurasDasColunas(t.colunas, util)
                if (indice > 0) y += 10f
                // Título, nomes das colunas e ao menos uma linha na mesma página.
                if (!cabe((if (t.titulo != null) ALTURA_TITULO else 0f) + 2 * ALTURA_LINHA)) novaPagina()
                abrirTabela(t, continuacao = false)
                tabelaAtual = t

                if (t.quantidade == 0) {
                    pagina!!.canvas.drawText("Nenhum registro no período.", MARGEM + PAD, y + 12f, texto)
                    y += ALTURA_LINHA
                }
                for (i in 0 until t.quantidade) {
                    if (!cabe(ALTURA_LINHA)) novaPagina()
                    val c = pagina!!.canvas
                    if (i % 2 == 1) c.drawRect(MARGEM, y, largura - MARGEM, y + ALTURA_LINHA, zebra)
                    desenharLinha(c, y, t.linha(i), t.colunas, larguras, texto)
                    y += ALTURA_LINHA
                    progresso(++feitas)
                }

                // Linha de total: na mesma página da última linha, ou numa nova se não couber.
                t.total?.let { total ->
                    if (!cabe(ALTURA_LINHA + 4f)) novaPagina()
                    val c = pagina!!.canvas
                    c.drawLine(MARGEM, y + 1f, largura - MARGEM, y + 1f, Paint().apply { color = COR_PRIMARIA; strokeWidth = 1f })
                    desenharLinha(c, y + 2f, total, t.colunas, larguras, negrito)
                    y += ALTURA_LINHA + 6f
                }
                tabelaAtual = null
            }

            modelo.nota?.let { nota ->
                if (!cabe(14f)) novaPagina()
                val aviso = Paint(texto).apply { color = COR_SECUNDARIA; textSize = 7.5f }
                pagina!!.canvas.drawText(nota, MARGEM, y + 10f, aviso)
            }

            pagina?.let { rodape(it.canvas, largura, altura, numero, filtros, origem); doc.finishPage(it) }
            destino.parentFile?.mkdirs()
            FileOutputStream(destino).use { doc.writeTo(it) }
        } finally {
            doc.close()
            logo?.recycle()
        }
    }

    private fun montar(completo: RelatorioCompleto, filtros: FiltrosRelatorio): Documento = when {
        completo.financeiro != null -> financeiro(completo.financeiro)
        completo.logistico != null -> logistico(completo.logistico)
        else -> rentabilidade(completo.rentabilidade ?: RelatorioResponseDto(), filtros.tipo)
    }

    // US14: todas as transações do período (Data, Descrição, Categoria, Valor e Status) e,
    // antes delas, o resumo por categoria. Paisagem, para a descrição caber.
    private fun financeiro(f: RelatorioFinanceiroDto): Documento {
        val t = f.totais
        val cartoes = listOf(
            Cartao("Receitas", moedaBr(t.receitas), COR_POSITIVO),
            Cartao("Despesas", moedaBr(t.despesas), COR_NEGATIVO),
            Cartao("Resultado", moedaBr(t.resultado), corDoResultado(t.resultado)),
            Cartao("Transações", inteiroBr(t.transacoes), COR_TEXTO),
        )
        // Participação de cada categoria no total do seu tipo (entradas ou saídas).
        val totalPorTipo = f.resumoPorCategoria.groupBy { ehEntrada(it.tipo) }.mapValues { (_, l) -> l.sumOf { it.valor } }
        val resumo = Tabela(
            titulo = "Resumo por categoria",
            colunas = listOf(
                Coluna("Categoria", 3.0f, false),
                Coluna("Tipo", 1.2f, false),
                Coluna("Transações", 1.2f, true),
                Coluna("Valor (R$)", 1.6f, true),
                Coluna("% do tipo", 1.1f, true),
            ),
            quantidade = f.resumoPorCategoria.size,
            linha = { i ->
                val r = f.resumoPorCategoria[i]
                val base = totalPorTipo[ehEntrada(r.tipo)] ?: 0.0
                listOf(
                    Celula(r.categoria.orEmpty().ifBlank { "(sem categoria)" }),
                    Celula(tipoBr(r.tipo)),
                    Celula(inteiroBr(r.quantidade)),
                    Celula(numeroBr(r.valor), if (ehEntrada(r.tipo)) COR_POSITIVO else COR_NEGATIVO),
                    Celula(if (base > 0) percentualBr(r.valor / base * 100) else "—"),
                )
            },
            total = null,
        )
        val transacoes = Tabela(
            titulo = "Transações",
            colunas = listOf(
                Coluna("Data", 1.0f, false),
                Coluna("Descrição", 3.4f, false),
                Coluna("Categoria", 1.8f, false),
                Coluna("Forma de pagamento", 1.6f, false),
                Coluna("Status", 1.0f, false),
                Coluna("Valor (R$)", 1.4f, true),
            ),
            quantidade = f.transacoes.size,
            linha = { i ->
                val tr = f.transacoes[i]
                val entrada = ehEntrada(tr.tipo)
                listOf(
                    Celula(dataBrDaApi(tr.data).ifBlank { "—" }),
                    Celula(tr.descricao.orEmpty().ifBlank { "—" }),
                    Celula(tr.categoria.orEmpty()),
                    Celula(tr.formaPagamento.orEmpty()),
                    Celula(tr.status.orEmpty()),
                    // Saída com sinal de menos e em vermelho: a coluna soma o resultado.
                    Celula(numeroBr(if (entrada) tr.valor else -tr.valor), if (entrada) COR_POSITIVO else COR_NEGATIVO),
                )
            },
            total = listOf(
                Celula("TOTAL"),
                Celula(if (t.transacoes == 1) "1 transação" else "${inteiroBr(t.transacoes)} transações"),
                Celula(""), Celula(""), Celula(""),
                Celula(numeroBr(t.resultado), corDoResultado(t.resultado)),
            ),
        )
        return Documento(paisagem = true, cartoes = cartoes, tabelas = listOf(resumo, transacoes), nota = null)
    }

    // Relatório logístico: uma linha por viagem encerrada. Paisagem, porque são 10 colunas.
    private fun logistico(l: RelatorioLogisticoDto): Documento {
        val t = l.totais
        val linhas = LinhasRelatorio.porViagem(l)
        val cartoes = listOf(
            Cartao("Viagens", inteiroBr(t.viagens), COR_TEXTO),
            Cartao("Km rodados", numeroBr(t.kmRodados, 0), COR_TEXTO),
            Cartao("Resultado", moedaBr(t.resultado), corDoResultado(t.resultado)),
            Cartao("Custo por km", moedaOuTraco(t.custoPorKm), COR_TEXTO),
        )
        val tabela = Tabela(
            titulo = null,
            colunas = listOf(
                Coluna("Data", 1.1f, false),
                Coluna("Rota", 2.6f, false),
                Coluna("Veículo", 1.1f, false),
                Coluna("Motorista", 1.9f, false),
                Coluna("Km", 0.9f, true),
                Coluna("Receitas", 1.2f, true),
                Coluna("Despesas", 1.2f, true),
                Coluna("Resultado", 1.2f, true),
                Coluna("R$/km", 0.9f, true),
                Coluna("km/L", 0.8f, true),
            ),
            quantidade = linhas.size,
            linha = { i ->
                val v = linhas[i]
                listOf(
                    Celula(dataBrDaApi(v.data).ifBlank { "—" }),
                    Celula(v.rota),
                    Celula(v.veiculo.ifBlank { "—" }),
                    Celula(v.motorista.ifBlank { "—" }),
                    Celula(numeroBr(v.kmRodados, 0)),
                    Celula(numeroBr(v.receita)),
                    Celula(numeroBr(v.despesa)),
                    Celula(numeroBr(v.resultado), corDoResultado(v.resultado)),
                    Celula(numeroOuTraco(v.custoPorKm)),
                    Celula(numeroOuTraco(v.consumoMedioKmL)),
                )
            },
            total = listOf(
                Celula("TOTAL"), Celula(if (t.viagens == 1) "1 viagem" else "${inteiroBr(t.viagens)} viagens"), Celula(""), Celula(""),
                Celula(numeroBr(t.kmRodados, 0)), Celula(numeroBr(t.receitas)), Celula(numeroBr(t.despesas)),
                Celula(numeroBr(t.resultado), corDoResultado(t.resultado)), Celula(numeroOuTraco(t.custoPorKm)),
                Celula(numeroOuTraco(t.consumoMedio)),
            ),
        )
        return Documento(paisagem = true, cartoes = cartoes, tabelas = listOf(tabela), nota = null)
    }

    // Rentabilidade por veículo, rota ou motorista (a tela do Douglas). Retrato.
    private fun rentabilidade(r: RelatorioResponseDto, tipo: TipoRelatorio): Documento {
        val t = r.totais
        val cartoes = listOf(
            Cartao("Receitas", moedaBr(t.receita), COR_POSITIVO),
            Cartao("Despesas", moedaBr(t.despesa), COR_NEGATIVO),
            Cartao("Resultado", moedaBr(t.lucro), corDoResultado(t.lucro)),
            Cartao("Margem", percentualBr(t.margemPercentual), COR_TEXTO),
        )
        val tabela = Tabela(
            titulo = null,
            colunas = listOf(
                Coluna(tipo.coluna.ifBlank { "Grupo" }, 3.2f, false),
                Coluna("Viagens", 0.9f, true),
                Coluna("Receitas", 1.5f, true),
                Coluna("Despesas", 1.5f, true),
                Coluna("Resultado", 1.5f, true),
                Coluna("Margem", 1.0f, true),
                Coluna("Km", 1.1f, true),
                Coluna("R$/km", 1.0f, true),
            ),
            quantidade = r.grupos.size,
            linha = { i ->
                val g = r.grupos[i]
                listOf(
                    Celula(LinhasRelatorio.rotuloGrupo(g, tipo)),
                    Celula(g.viagens.toString()),
                    Celula(numeroBr(g.receita)),
                    Celula(numeroBr(g.despesa)),
                    Celula(numeroBr(g.lucro), corDoResultado(g.lucro)),
                    Celula(percentualBr(g.margemPercentual)),
                    Celula(numeroBr(g.kmRodados, 0)),
                    Celula(numeroOuTraco(g.custoPorKm)),
                )
            },
            total = listOf(
                Celula("TOTAL"), Celula(t.viagens.toString()), Celula(numeroBr(t.receita)), Celula(numeroBr(t.despesa)),
                Celula(numeroBr(t.lucro), corDoResultado(t.lucro)), Celula(percentualBr(t.margemPercentual)),
                Celula(numeroBr(t.kmRodados, 0)), Celula(numeroOuTraco(t.custoPorKm)),
            ),
        )
        val semKm = t.viagensSemKm
        val nota = when {
            semKm == 1 -> "1 viagem sem quilometragem registrada: o custo por km pode ficar impreciso."
            semKm > 1 -> "$semKm viagens sem quilometragem registrada: o custo por km pode ficar impreciso."
            else -> null
        }
        return Documento(paisagem = false, cartoes = cartoes, tabelas = listOf(tabela), nota = nota)
    }

    // Primeira página: faixa com a logo, filtros, origem dos dados e os totais.
    // Retorna a altura onde a primeira tabela começa.
    private fun cabecalho(
        c: Canvas,
        largura: Int,
        logo: Bitmap?,
        cartoes: List<Cartao>,
        filtros: FiltrosRelatorio,
        origem: OrigemDados,
    ): Float {
        c.drawRect(0f, 0f, largura.toFloat(), 64f, Paint().apply { color = COR_PRIMARIA })
        c.drawRect(0f, 64f, largura.toFloat(), 67f, Paint().apply { color = COR_ACENTO })
        var xTitulo = MARGEM
        if (logo != null) {
            // A logo tem fundo azul: um contorno claro para ela não sumir na faixa azul.
            c.drawRoundRect(RectF(MARGEM - 1.5f, 10.5f, MARGEM + 43.5f, 55.5f), 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_BRANCO })
            c.drawBitmap(logo, null, RectF(MARGEM, 12f, MARGEM + 42f, 54f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            xTitulo = MARGEM + 54f
        }
        c.drawText("FleetFlow", xTitulo, 31f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_BRANCO; textSize = 18f; typeface = Typeface.DEFAULT_BOLD })
        c.drawText(filtros.titulo, xTitulo, 49f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_BRANCO; textSize = 11f })

        // Especificação: o PDF diz no cabeçalho o período e os filtros usados.
        val info = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_SECUNDARIA; textSize = 8.5f }
        c.drawText(filtros.descricao(), MARGEM, 84f, info)
        c.drawText(
            "Gerado em ${dataHoraBr(System.currentTimeMillis())}   ·   Dados de ${dataHoraBr(origem.atualizadoEm)}",
            MARGEM, 97f, info,
        )
        var y = 97f
        if (origem.semConexao) {
            y += 16f
            c.drawRect(MARGEM, y - 11f, largura - MARGEM, y + 5f, Paint().apply { color = COR_AVISO })
            c.drawText(
                "Sem conexão: este relatório usa os dados sincronizados em ${dataHoraBr(origem.atualizadoEm)}.",
                MARGEM + PAD, y, Paint(info).apply { color = COR_TEXTO; typeface = Typeface.DEFAULT_BOLD },
            )
        }

        // Cartões de totais.
        val topo = y + 12f
        val espaco = 8f
        val larguraCartao = (largura - 2 * MARGEM - (cartoes.size - 1) * espaco) / cartoes.size
        val titulo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_SECUNDARIA; textSize = 8f }
        cartoes.forEachIndexed { i, cartao ->
            val x = MARGEM + i * (larguraCartao + espaco)
            c.drawRoundRect(RectF(x, topo, x + larguraCartao, topo + 44f), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_ZEBRA })
            c.drawText(cartao.rotulo, x + 8f, topo + 16f, titulo)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cartao.cor; textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
            encolher(p, cartao.valor, larguraCartao - 16f, 8f)
            c.drawText(cartao.valor, x + 8f, topo + 34f, p)
        }
        return topo + 44f + 16f
    }

    private fun largurasDasColunas(colunas: List<Coluna>, util: Float): List<Float> {
        val soma = colunas.sumOf { it.peso.toDouble() }.toFloat()
        return colunas.map { util * it.peso / soma }
    }

    private fun cabecalhoTabela(c: Canvas, y: Float, colunas: List<Coluna>, larguras: List<Float>): Float {
        c.drawRect(MARGEM, y, MARGEM + larguras.sum(), y + ALTURA_LINHA, Paint().apply { color = COR_PRIMARIA })
        val branco = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_BRANCO; textSize = 8f; typeface = Typeface.DEFAULT_BOLD }
        var x = MARGEM
        colunas.forEachIndexed { i, coluna ->
            desenharCelula(c, coluna.titulo, x, larguras[i], y + 12f, branco, coluna.numero)
            x += larguras[i]
        }
        return y + ALTURA_LINHA
    }

    private fun desenharLinha(
        c: Canvas,
        y: Float,
        linha: List<Celula>,
        colunas: List<Coluna>,
        larguras: List<Float>,
        base: Paint,
    ) {
        var x = MARGEM
        linha.forEachIndexed { i, celula ->
            val p = if (celula.cor != null) Paint(base).apply { color = celula.cor } else base
            desenharCelula(c, celula.texto, x, larguras[i], y + 12f, p, colunas[i].numero)
            x += larguras[i]
        }
    }

    // Texto que não cabe é cortado com "…". Número nunca é cortado nem invade a coluna do
    // lado: a letra encolhe até caber (valor acima de R$ 1 milhão, por exemplo).
    private fun desenharCelula(c: Canvas, texto: String, x: Float, largura: Float, baseline: Float, base: Paint, numero: Boolean) {
        val disponivel = largura - 2 * PAD
        var p = base
        var s = texto
        if (p.measureText(s) > disponivel) {
            if (numero) {
                p = Paint(base)
                encolher(p, s, disponivel, TAMANHO_MINIMO)
            }
            if (p.measureText(s) > disponivel) s = cortar(s, p, disponivel)
        }
        val xTexto = if (numero) x + largura - PAD - p.measureText(s) else x + PAD
        c.drawText(s, xTexto, baseline, p)
    }

    private fun encolher(p: Paint, s: String, largura: Float, minimo: Float) {
        while (p.textSize > minimo && p.measureText(s) > largura) p.textSize -= 0.5f
    }

    private fun cortar(s: String, p: Paint, largura: Float): String {
        val n = p.breakText(s, true, largura - p.measureText("…"), null)
        return if (n <= 0) "…" else s.take(n) + "…"
    }

    private fun rodape(c: Canvas, largura: Int, altura: Int, numero: Int, filtros: FiltrosRelatorio, origem: OrigemDados) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COR_SECUNDARIA; textSize = 7.5f }
        val y = altura - 18f
        c.drawLine(MARGEM, y - 10f, largura - MARGEM, y - 10f, Paint().apply { color = COR_ZEBRA; strokeWidth = 1f })
        val dados = if (origem.semConexao) "sem conexão: dados sincronizados em ${dataHoraBr(origem.atualizadoEm)}"
        else "dados de ${dataHoraBr(origem.atualizadoEm)}"
        val pagina = "Página $numero"
        val texto = "FleetFlow · ${filtros.titulo} · $dados"
        val espaco = largura - 2 * MARGEM - p.measureText(pagina) - 12f
        c.drawText(if (p.measureText(texto) > espaco) cortar(texto, p, espaco) else texto, MARGEM, y, p)
        c.drawText(pagina, largura - MARGEM - p.measureText(pagina), y, p)
    }

    private fun corDoResultado(v: Double): Int = if (v >= 0) COR_POSITIVO else COR_NEGATIVO

    // A logo do app (1254 px) reduzida na leitura: no PDF ela ocupa 42 pontos.
    private fun carregarLogo(context: Context): Bitmap? = runCatching {
        BitmapFactory.decodeResource(
            context.resources,
            R.drawable.logo_icone,
            BitmapFactory.Options().apply { inSampleSize = 8 },
        )
    }.getOrNull()
}
