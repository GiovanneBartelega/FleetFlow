package com.fleetflow.mobile.ui.screens

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.fleetflow.mobile.data.repository.ImagemComprovante
import com.fleetflow.mobile.ui.components.EstiloBotao
import com.fleetflow.mobile.ui.components.FfBotao
import com.fleetflow.mobile.ui.components.FfBotaoIcone
import com.fleetflow.mobile.ui.components.FfRotuloGrupo
import com.fleetflow.mobile.ui.components.ffBrilho
import com.fleetflow.mobile.ui.icons.FfIcons
import com.fleetflow.mobile.ui.theme.FfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// Comprovante do lançamento: foto pela câmera ou imagem da galeria, com prévia na mesma
// posição em que vai para a API (lida reduzida e girada pelo EXIF).
@Composable
fun ComprovanteAnexo(
    comprovanteUri: Uri?,
    onComprovanteChange: (Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cores = FfTheme.cores
    var uriTemporariaCamera by remember { mutableStateOf<Uri?>(null) }

    val launcherCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sucesso ->
        if (sucesso) onComprovanteChange(uriTemporariaCamera)
    }
    val launcherPermissaoCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedida ->
        if (concedida) {
            val uri = criarUriTemporaria(context)
            uriTemporariaCamera = uri
            launcherCamera.launch(uri)
        }
    }
    val launcherGaleria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onComprovanteChange(uri)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FfRotuloGrupo("Comprovante (opcional)")
        if (comprovanteUri != null) {
            var bitmap by remember(comprovanteUri) { mutableStateOf<Bitmap?>(null) }
            LaunchedEffect(comprovanteUri) {
                bitmap = withContext(Dispatchers.IO) {
                    runCatching { ImagemComprovante.carregar(context, comprovanteUri, 800) }.getOrNull()
                }
            }
            val forma = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(forma)
                    .background(cores.afundado)
                    .border(BorderStroke(1.dp, cores.linha), forma),
            ) {
                val imagem = bitmap
                if (imagem != null) {
                    Image(
                        bitmap = imagem.asImageBitmap(),
                        contentDescription = "Comprovante anexado",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize().ffBrilho(forma))
                }
                FfBotaoIcone(
                    FfIcons.Lixeira,
                    "Remover comprovante",
                    { onComprovanteChange(null) },
                    Modifier.align(Alignment.TopEnd).padding(6.dp),
                    cor = cores.saidaTinta,
                    fundo = cores.superficie,
                )
            }
        } else {
            Text(
                "Foto da nota, recibo ou cupom. Ajuda na conferência do financeiro.",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = cores.tinta3,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FfBotao(
                if (comprovanteUri == null) "Tirar foto" else "Nova foto",
                onClick = {
                    val jaTemPermissao = ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (jaTemPermissao) {
                        val uri = criarUriTemporaria(context)
                        uriTemporariaCamera = uri
                        launcherCamera.launch(uri)
                    } else {
                        launcherPermissaoCamera.launch(android.Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.weight(1f),
                estilo = EstiloBotao.CONTORNO,
                icone = FfIcons.Camera,
            )
            FfBotao(
                "Galeria",
                onClick = {
                    launcherGaleria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f),
                estilo = EstiloBotao.CONTORNO,
                icone = FfIcons.Imagem,
            )
        }
    }
}

private fun criarUriTemporaria(context: android.content.Context): Uri {
    val pastaImagens = context.getExternalFilesDir("images") ?: context.filesDir
    pastaImagens.mkdirs()
    val arquivo = File(pastaImagens, "comprovante_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        arquivo
    )
}
