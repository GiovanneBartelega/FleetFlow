package com.fleetflow.mobile.data.export

import java.io.File

// Faxina da pasta de relatórios (cache/relatorios). Sem Android, para o teste unitário.
object ArquivosRelatorio {

    // Arquivo exportado fica um dia no aparelho. O app que recebeu o compartilhamento pode ler
    // o arquivo só na hora de enviar (o Gmail anexa quando a pessoa toca em Enviar): apagar
    // tudo a cada exportação, como antes, quebrava esse envio.
    const val GUARDAR_MS = 24L * 60 * 60 * 1000

    fun limparAntigos(pasta: File, agora: Long) {
        pasta.listFiles()?.filter { it.isFile && agora - it.lastModified() > GUARDAR_MS }?.forEach { it.delete() }
    }
}
