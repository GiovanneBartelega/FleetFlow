package com.fleetflow.mobile.data.export

import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.app.Activity
import androidx.core.content.FileProvider
import java.io.File

// Abre o "share sheet" do Android (WhatsApp, e-mail, Drive, salvar em arquivos...).
// O arquivo precisa estar numa pasta declarada em res/xml/file_paths.xml (aqui: cache/relatorios).
object CompartilharArquivo {

    // Pasta onde os relatórios são gerados; o file_paths.xml aponta para "relatorios/" do cache.
    fun pastaRelatorios(context: Context): File = File(context.cacheDir, "relatorios").apply { mkdirs() }

    fun compartilhar(context: Context, arquivo: File, mime: String, assunto: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, assunto)
            clipData = ClipData.newRawUri(arquivo.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val seletor = Intent.createChooser(envio, "Compartilhar relatório")
        if (context.findActivity() == null) seletor.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(seletor)
    }

    private fun Context.findActivity(): Activity? {
        var c: Context? = this
        while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
        return null
    }
}
