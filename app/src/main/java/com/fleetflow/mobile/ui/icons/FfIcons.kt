package com.fleetflow.mobile.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ícones do FleetFlow 2.0: Lucide (https://lucide.dev, licença ISC), contorno de 2 px.
// Só os ícones que o app usa, desenhados como vetor: substituem o material-icons-extended.
// O Icon() pinta o traço com a cor do texto (tint), como qualquer ícone do Material.
object FfIcons {
    val Inicio: ImageVector by lazy {
        lucide(
        "Inicio",
        "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
        "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
        )
    }
    val Carteira: ImageVector by lazy {
        lucide(
        "Carteira",
        "M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1",
        "M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4",
        )
    }
    val Caminhao: ImageVector by lazy {
        lucide(
        "Caminhao",
        "M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2",
        "M15 18H9",
        "M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14",
        "M15 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "M5 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        )
    }
    val Rota: ImageVector by lazy {
        lucide(
        "Rota",
        "M3 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        "M9 19h8.5a3.5 3.5 0 0 0 0-7h-11a3.5 3.5 0 0 1 0-7H15",
        "M15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        )
    }
    val Grade: ImageVector by lazy {
        lucide(
        "Grade",
        "M4 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
        "M15 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
        "M15 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
        "M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
        )
    }
    val Sino: ImageVector by lazy {
        lucide(
        "Sino",
        "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9",
        "M10.3 21a1.94 1.94 0 0 0 3.4 0",
        )
    }
    val Usuario: ImageVector by lazy {
        lucide(
        "Usuario",
        "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2",
        "M8 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        )
    }
    val Usuarios: ImageVector by lazy {
        lucide(
        "Usuarios",
        "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
        "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M22 21v-2a4 4 0 0 0-3-3.87",
        "M16 3.13a4 4 0 0 1 0 7.75",
        )
    }
    val SetaSubindo: ImageVector by lazy {
        lucide(
        "SetaSubindo",
        "M7 7h10v10",
        "M7 17 17 7",
        )
    }
    val SetaDescendo: ImageVector by lazy {
        lucide(
        "SetaDescendo",
        "m7 7 10 10",
        "M17 7v10H7",
        )
    }
    val Alta: ImageVector by lazy {
        lucide(
        "Alta",
        "M22 7 L13.5 15.5 L8.5 10.5 L2 17",
        "M16 7 L22 7 L22 13",
        )
    }
    val Queda: ImageVector by lazy {
        lucide(
        "Queda",
        "M22 17 L13.5 8.5 L8.5 13.5 L2 7",
        "M16 17 L22 17 L22 11",
        )
    }
    val Mais: ImageVector by lazy {
        lucide(
        "Mais",
        "M5 12h14",
        "M12 5v14",
        )
    }
    val Buscar: ImageVector by lazy {
        lucide(
        "Buscar",
        "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
        "m21 21-4.3-4.3",
        )
    }
    val Filtros: ImageVector by lazy {
        lucide(
        "Filtros",
        "M21 4L14 4",
        "M10 4L3 4",
        "M21 12L12 12",
        "M8 12L3 12",
        "M21 20L16 20",
        "M12 20L3 20",
        "M14 2L14 6",
        "M8 10L8 14",
        "M16 18L16 22",
        )
    }
    val Calendario: ImageVector by lazy {
        lucide(
        "Calendario",
        "M8 2v4",
        "M16 2v4",
        "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z",
        "M3 10h18",
        )
    }
    val ChevronDireita: ImageVector by lazy {
        lucide(
        "ChevronDireita",
        "m9 18 6-6-6-6",
        )
    }
    val ChevronEsquerda: ImageVector by lazy {
        lucide(
        "ChevronEsquerda",
        "m15 18-6-6 6-6",
        )
    }
    val ChevronBaixo: ImageVector by lazy {
        lucide(
        "ChevronBaixo",
        "m6 9 6 6 6-6",
        )
    }
    val Fechar: ImageVector by lazy {
        lucide(
        "Fechar",
        "M18 6 6 18",
        "m6 6 12 12",
        )
    }
    val Check: ImageVector by lazy {
        lucide(
        "Check",
        "M20 6 9 17l-5-5",
        )
    }
    val CheckCirculo: ImageVector by lazy {
        lucide(
        "CheckCirculo",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "m9 12 2 2 4-4",
        )
    }
    val Alerta: ImageVector by lazy {
        lucide(
        "Alerta",
        "m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3",
        "M12 9v4",
        "M12 17h.01",
        )
    }
    val AlertaCirculo: ImageVector by lazy {
        lucide(
        "AlertaCirculo",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 8L12 12",
        "M12 16L12.01 16",
        )
    }
    val Manutencao: ImageVector by lazy {
        lucide(
        "Manutencao",
        "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z",
        )
    }
    val Combustivel: ImageVector by lazy {
        lucide(
        "Combustivel",
        "M3 22L15 22",
        "M4 9L14 9",
        "M14 22V4a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v18",
        "M14 13h2a2 2 0 0 1 2 2v2a2 2 0 0 0 2 2a2 2 0 0 0 2-2V9.83a2 2 0 0 0-.59-1.42L18 5",
        )
    }
    val Hodometro: ImageVector by lazy {
        lucide(
        "Hodometro",
        "m12 14 4-4",
        "M3.34 19a10 10 0 1 1 17.32 0",
        )
    }
    val Local: ImageVector by lazy {
        lucide(
        "Local",
        "M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0",
        "M9 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        )
    }
    val Chegada: ImageVector by lazy {
        lucide(
        "Chegada",
        "M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z",
        "M4 22L4 15",
        )
    }
    val Checklist: ImageVector by lazy {
        lucide(
        "Checklist",
        "M9 2h6a1 1 0 0 1 1 1v2a1 1 0 0 1 -1 1h-6a1 1 0 0 1 -1 -1v-2a1 1 0 0 1 1 -1Z",
        "M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2",
        "m9 14 2 2 4-4",
        )
    }
    val Documento: ImageVector by lazy {
        lucide(
        "Documento",
        "M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z",
        "M14 2v4a2 2 0 0 0 2 2h4",
        "M10 9H8",
        "M16 13H8",
        "M16 17H8",
        )
    }
    val Baixar: ImageVector by lazy {
        lucide(
        "Baixar",
        "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
        "M7 10 L12 15 L17 10",
        "M12 15L12 3",
        )
    }
    val Compartilhar: ImageVector by lazy {
        lucide(
        "Compartilhar",
        "M15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        "M3 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        "M15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        "M8.59 13.51L15.42 17.49",
        "M15.41 6.51L8.59 10.49",
        )
    }
    val SemNuvem: ImageVector by lazy {
        lucide(
        "SemNuvem",
        "m2 2 20 20",
        "M5.782 5.782A7 7 0 0 0 9 19h8.5a4.5 4.5 0 0 0 1.307-.193",
        "M21.532 16.5A4.5 4.5 0 0 0 17.5 10h-1.79A7.008 7.008 0 0 0 10 5.07",
        )
    }
    val Enviando: ImageVector by lazy {
        lucide(
        "Enviando",
        "M12 13v8",
        "M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242",
        "m8 17 4-4 4 4",
        )
    }
    val Atualizar: ImageVector by lazy {
        lucide(
        "Atualizar",
        "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8",
        "M21 3v5h-5",
        "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16",
        "M8 16H3v5",
        )
    }
    val SemSinal: ImageVector by lazy {
        lucide(
        "SemSinal",
        "M12 20h.01",
        "M8.5 16.429a5 5 0 0 1 7 0",
        "M5 12.859a10 10 0 0 1 5.17-2.69",
        "M19 12.859a10 10 0 0 0-2.007-1.523",
        "M2 8.82a15 15 0 0 1 4.177-2.643",
        "M22 8.82a15 15 0 0 0-11.288-3.764",
        "m2 2 20 20",
        )
    }
    val Seguro: ImageVector by lazy {
        lucide(
        "Seguro",
        "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z",
        "m9 12 2 2 4-4",
        )
    }
    val Sair: ImageVector by lazy {
        lucide(
        "Sair",
        "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4",
        "M16 17 L21 12 L16 7",
        "M21 12L9 12",
        )
    }
    val Sol: ImageVector by lazy {
        lucide(
        "Sol",
        "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M12 2v2",
        "M12 20v2",
        "m4.93 4.93 1.41 1.41",
        "m17.66 17.66 1.41 1.41",
        "M2 12h2",
        "M20 12h2",
        "m6.34 17.66-1.41 1.41",
        "m19.07 4.93-1.41 1.41",
        )
    }
    val Lua: ImageVector by lazy {
        lucide(
        "Lua",
        "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z",
        )
    }
    val Categoria: ImageVector by lazy {
        lucide(
        "Categoria",
        "M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z",
        "M7 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0",
        )
    }
    val Cartao: ImageVector by lazy {
        lucide(
        "Cartao",
        "M4 5h16a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z",
        "M2 10L22 10",
        )
    }
    val Recibo: ImageVector by lazy {
        lucide(
        "Recibo",
        "M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1Z",
        "M16 8h-6a2 2 0 1 0 0 4h4a2 2 0 1 1 0 4H8",
        "M12 17.5v-11",
        )
    }
    val Camera: ImageVector by lazy {
        lucide(
        "Camera",
        "M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3z",
        "M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        )
    }
    val Link: ImageVector by lazy {
        lucide(
        "Link",
        "M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71",
        "M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71",
        )
    }
    val Relogio: ImageVector by lazy {
        lucide(
        "Relogio",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 6 L12 12 L16 14",
        )
    }
    val Pizza: ImageVector by lazy {
        lucide(
        "Pizza",
        "M21 12c.552 0 1.005-.449.95-.998a10 10 0 0 0-8.953-8.951c-.55-.055-.998.398-.998.95v8a1 1 0 0 0 1 1z",
        "M21.21 15.89A10 10 0 1 1 8 2.83",
        )
    }
    val Graficos: ImageVector by lazy {
        lucide(
        "Graficos",
        "M3 3v16a2 2 0 0 0 2 2h16",
        "M18 17V9",
        "M13 17V5",
        "M8 17v-3",
        )
    }
    val Planilha: ImageVector by lazy {
        lucide(
        "Planilha",
        "M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z",
        "M14 2v4a2 2 0 0 0 2 2h4",
        "M8 13h2",
        "M14 13h2",
        "M8 17h2",
        "M14 17h2",
        )
    }
    val Ajustes: ImageVector by lazy {
        lucide(
        "Ajustes",
        "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        )
    }
    val Dinheiro: ImageVector by lazy {
        lucide(
        "Dinheiro",
        "M4 6h16a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2Z",
        "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "M6 12h.01M18 12h.01",
        )
    }
    val Moeda: ImageVector by lazy {
        lucide(
        "Moeda",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M16 8h-6a2 2 0 1 0 0 4h4a2 2 0 1 1 0 4H8",
        "M12 18V6",
        )
    }
    val Navegacao: ImageVector by lazy {
        lucide(
        "Navegacao",
        "M3 11 L22 2 L13 21 L11 13 L3 11Z",
        )
    }
    val Ampulheta: ImageVector by lazy {
        lucide(
        "Ampulheta",
        "M5 22h14",
        "M5 2h14",
        "M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22",
        "M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2",
        )
    }
    val Info: ImageVector by lazy {
        lucide(
        "Info",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 16v-4",
        "M12 8h.01",
        )
    }
    val Camadas: ImageVector by lazy {
        lucide(
        "Camadas",
        "m12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83Z",
        "m22 17.65-9.17 4.16a2 2 0 0 1-1.66 0L2 17.65",
        "m22 12.65-9.17 4.16a2 2 0 0 1-1.66 0L2 12.65",
        )
    }
    val Cronometro: ImageVector by lazy {
        lucide(
        "Cronometro",
        "M10 2L14 2",
        "M12 14L15 11",
        "M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
        )
    }
    val Celular: ImageVector by lazy {
        lucide(
        "Celular",
        "M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-16a2 2 0 0 1 2 -2Z",
        "M12 18h.01",
        )
    }
    val Tablet: ImageVector by lazy {
        lucide(
        "Tablet",
        "M6 2h12a2 2 0 0 1 2 2v16a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-16a2 2 0 0 1 2 -2Z",
        "M12 18L12.01 18",
        )
    }
    val Paleta: ImageVector by lazy {
        lucide(
        "Paleta",
        "M13 6.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0",
        "M17 10.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0",
        "M8 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0",
        "M6 12.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0",
        "M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z",
        )
    }
    val Texto: ImageVector by lazy {
        lucide(
        "Texto",
        "M4 7 L4 4 L20 4 L20 7",
        "M9 20L15 20",
        "M12 4L12 20",
        )
    }
    val Raio: ImageVector by lazy {
        lucide(
        "Raio",
        "M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z",
        )
    }
    val Cadeado: ImageVector by lazy {
        lucide(
        "Cadeado",
        "M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-7a2 2 0 0 1 2 -2Z",
        "M7 11V7a5 5 0 0 1 10 0v4",
        )
    }
    val GraficoLinha: ImageVector by lazy {
        lucide(
        "GraficoLinha",
        "M3 3v16a2 2 0 0 0 2 2h16",
        "m19 9-5 5-4-4-3 3",
        )
    }
    val ListaCheck: ImageVector by lazy {
        lucide(
        "ListaCheck",
        "m3 17 2 2 4-4",
        "m3 7 2 2 4-4",
        "M13 6h8",
        "M13 12h8",
        "M13 18h8",
        )
    }
    val Reticencias: ImageVector by lazy {
        lucide(
        "Reticencias",
        "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        )
    }
    val Agenda: ImageVector by lazy {
        lucide(
        "Agenda",
        "M21 7.5V6a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h3.5",
        "M16 2v4",
        "M8 2v4",
        "M3 10h5",
        "M17.5 17.5 16 16.3V14",
        "M10 16a6 6 0 1 0 12 0a6 6 0 1 0 -12 0",
        )
    }
    val Mapa: ImageVector by lazy {
        lucide(
        "Mapa",
        "M14.106 5.553a2 2 0 0 0 1.788 0l3.659-1.83A1 1 0 0 1 21 4.619v12.764a1 1 0 0 1-.553.894l-4.553 2.277a2 2 0 0 1-1.788 0l-4.212-2.106a2 2 0 0 0-1.788 0l-3.659 1.83A1 1 0 0 1 3 19.381V6.618a1 1 0 0 1 .553-.894l4.553-2.277a2 2 0 0 1 1.788 0z",
        "M15 5.764v15",
        "M9 3.236v15",
        )
    }
    val Historico: ImageVector by lazy {
        lucide(
        "Historico",
        "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
        "M3 3v5h5",
        "M12 7v5l4 2",
        )
    }
    val Caixa: ImageVector by lazy {
        lucide(
        "Caixa",
        "M22 12 L16 12 L14 15 L10 15 L8 12 L2 12",
        "M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z",
        )
    }
    val Pacote: ImageVector by lazy {
        lucide(
        "Pacote",
        "M11 21.73a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73z",
        "M12 22V12",
        "m3.3 7 7.703 4.734a2 2 0 0 0 1.994 0L20.7 7",
        "m7.5 4.27 9 5.15",
        )
    }
    val Voltar: ImageVector by lazy {
        lucide(
        "Voltar",
        "m12 19-7-7 7-7",
        "M19 12H5",
        )
    }
    val ChevronCima: ImageVector by lazy {
        lucide(
        "ChevronCima",
        "m18 15-6-6-6 6",
        )
    }
    val Editar: ImageVector by lazy {
        lucide(
        "Editar",
        "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z",
        "m15 5 4 4",
        )
    }
    val Lixeira: ImageVector by lazy {
        lucide(
        "Lixeira",
        "M3 6h18",
        "M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6",
        "M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2",
        "M10 11L10 17",
        "M14 11L14 17",
        )
    }
    val Sincronizado: ImageVector by lazy {
        lucide(
        "Sincronizado",
        "m17 15-5.5 5.5L9 18",
        "M5 17.743A7 7 0 1 1 15.71 10h1.79a4.5 4.5 0 0 1 1.5 8.742",
        )
    }
    val Entrar: ImageVector by lazy {
        lucide(
        "Entrar",
        "M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4",
        "M10 17 L15 12 L10 7",
        "M15 12L3 12",
        )
    }
    val Imagem: ImageVector by lazy {
        lucide(
        "Imagem",
        "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z",
        "M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21",
        )
    }
    val Anexo: ImageVector by lazy {
        lucide(
        "Anexo",
        "m21.44 11.05-9.19 9.19a6 6 0 0 1-8.49-8.49l8.57-8.57A4 4 0 1 1 18 8.84l-8.59 8.57a2 2 0 0 1-2.83-2.83l8.49-8.48",
        )
    }
    val Banco: ImageVector by lazy {
        lucide(
        "Banco",
        "M3 22L21 22",
        "M6 18L6 11",
        "M10 18L10 11",
        "M14 18L14 11",
        "M18 18L18 11",
        "M12 2 L20 7 L4 7Z",
        )
    }
    val MaisOpcoes: ImageVector by lazy {
        lucide(
        "MaisOpcoes",
        "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M11 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M11 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        )
    }
    val Menos: ImageVector by lazy {
        lucide(
        "Menos",
        "M5 12h14",
        )
    }
    val Cancelar: ImageVector by lazy {
        lucide(
        "Cancelar",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "m15 9-6 6",
        "m9 9 6 6",
        )
    }
    val Email: ImageVector by lazy {
        lucide(
        "Email",
        "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2Z",
        "m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7",
        )
    }
    val UsuarioAprovar: ImageVector by lazy {
        lucide(
        "UsuarioAprovar",
        "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
        "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M16 11 L18 13 L22 9",
        )
    }
    val UsuarioBloquear: ImageVector by lazy {
        lucide(
        "UsuarioBloquear",
        "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
        "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M17 8L22 13",
        "M22 8L17 13",
        )
    }
    val UsuarioNovo: ImageVector by lazy {
        lucide(
        "UsuarioNovo",
        "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
        "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M19 8L19 14",
        "M22 11L16 11",
        )
    }
    val Ordenar: ImageVector by lazy {
        lucide(
        "Ordenar",
        "m21 16-4 4-4-4",
        "M17 20V4",
        "m3 8 4-4 4 4",
        "M7 4v16",
        )
    }
    val CalendarioCheck: ImageVector by lazy {
        lucide(
        "CalendarioCheck",
        "M8 2v4",
        "M16 2v4",
        "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z",
        "M3 10h18",
        "m9 16 2 2 4-4",
        )
    }
    val Circulo: ImageVector by lazy {
        lucide(
        "Circulo",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        )
    }
    val Iniciar: ImageVector by lazy {
        lucide(
        "Iniciar",
        "M6 3 L20 12 L6 21 L6 3Z",
        )
    }
    val Ver: ImageVector by lazy {
        lucide(
        "Ver",
        "M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        )
    }
    val Porcento: ImageVector by lazy {
        lucide(
        "Porcento",
        "M19 5L5 19",
        "M4 6.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0",
        "M15 17.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0",
        )
    }
    val Salvar: ImageVector by lazy {
        lucide(
        "Salvar",
        "M15.2 3a2 2 0 0 1 1.4.6l3.8 3.8a2 2 0 0 1 .6 1.4V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z",
        "M17 21v-7a1 1 0 0 0-1-1H8a1 1 0 0 0-1 1v7",
        "M7 3v4a1 1 0 0 0 1 1h7",
        )
    }
    val SetaDireita: ImageVector by lazy {
        lucide(
        "SetaDireita",
        "M5 12h14",
        "m12 5 7 7-7 7",
        )
    }
}

private fun lucide(nome: String, vararg caminhos: String): ImageVector =
    ImageVector.Builder(
        name = nome,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        caminhos.forEach { d ->
            addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
