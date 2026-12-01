package com.example.servify.ui.modulos.modulos_compartidos.messages

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.servify.data.LlamadasManager
import com.example.servify.data.SessionManager
import com.example.servify.ui.componentes.cards.TarjetaOfertaItem
import com.example.servify.ui.componentes.indicadores.AvatarUsuario
import com.example.servify.ui.componentes.indicadores.IndicadorEstadoLinea
import com.example.servify.ui.navigation.Rutas
import com.example.servify.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

fun horaDe(iso: String?): String {
    if (iso.isNullOrBlank() || iso.length < 19) return ""
    return try {
        val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(entrada.parse(iso.take(19))!!)
    } catch (_: Exception) { "" }
}

private fun fechaCorta(iso: String?): String {
    if (iso.isNullOrBlank() || iso.length < 10) return ""
    return try {
        val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val salida = SimpleDateFormat("dd MMM yyyy", Locale("es", "ES"))
        salida.format(entrada.parse(iso.take(10))!!)
    } catch (_: Exception) { iso.take(10) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    conversacionId: Int,
    nombreOtro: String,
    onBackClick: () -> Unit,
    navController: NavController,
    fotoOtro: String? = null,
    viewModel: ChatViewModel = viewModel(),
    onVerPerfil: () -> Unit = {},
    onReportarUsuario: (motivo: String) -> Unit = {},
    onVaciarChat: () -> Unit = {}
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var texto by remember { mutableStateOf("") }
    var mostrarModalOferta by remember { mutableStateOf(false) }

    var menuAbierto by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf<String?>(null) } // "vaciar", "cancelar" o "eliminar"
    var mostrarDialogoReporte by remember { mutableStateOf(false) }
    var mostrarPerfilModal by remember { mutableStateOf(false) }

    var mostrarDialogoLLamada by remember { mutableStateOf(false) }
    var tipoVideoLlamadaEntrante by remember { mutableStateOf(false) }

    val idObjetivo by remember(viewModel.otroId, viewModel.mensajes.size, viewModel.miId) {
        derivedStateOf {
            if (viewModel.otroId > 0) viewModel.otroId
            else viewModel.mensajes.lastOrNull { it.emisorId != viewModel.miId && it.emisorId > 0 }?.emisorId ?: 0
        }
    }

    val nombreMostrado by remember(
        nombreOtro,
        viewModel.perfilProfesionalOtro?.nombreCompleto,
        viewModel.perfilClienteOtro?.nombre
    ) {
        derivedStateOf {
            when {
                nombreOtro.isNotBlank() -> nombreOtro
                !viewModel.perfilProfesionalOtro?.nombreCompleto.isNullOrBlank() ->
                    viewModel.perfilProfesionalOtro!!.nombreCompleto
                !viewModel.perfilClienteOtro?.nombre.isNullOrBlank() ->
                    viewModel.perfilClienteOtro!!.nombre
                else -> "Usuario"
            }
        }
    }

    val hayAcuerdoCerrado by remember(viewModel.acuerdoCerrado, viewModel.mensajes) {
        derivedStateOf {
            val ultimaOfertaRechazada = viewModel.mensajes
                .lastOrNull { it.tipo == "oferta" || it.contenido.startsWith("Propuesta de oferta") }
                ?.estadoOferta.equals("rechazada", ignoreCase = true)

            if (ultimaOfertaRechazada) {
                false
            } else {
                viewModel.acuerdoCerrado || viewModel.mensajes.any { m ->
                    m.estadoOferta.equals("aceptada", ignoreCase = true)
                }
            }
        }
    }

    val trabajoTerminado = viewModel.trabajoTerminado
    val trabajoCompletadoEsperandoQr = !trabajoTerminado && viewModel.activa && viewModel.trabajoCompletadoEsperandoQr

    LaunchedEffect(conversacionId) { viewModel.iniciar(conversacionId) }

    LaunchedEffect(idObjetivo, nombreOtro) {
        if (nombreOtro.isBlank() && idObjetivo > 0) {
            viewModel.cargarPerfilOtro(idObjetivo)
        }
    }
    LaunchedEffect(viewModel.mensajeError) {
        viewModel.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.mensajeError = null
        }
    }

    LaunchedEffect(viewModel.mensajes.size) {
        if (viewModel.mensajes.isNotEmpty()) {
            listState.animateScrollToItem(viewModel.mensajes.lastIndex)
        }
    }

    LaunchedEffect(LlamadasManager.llamadaEntrante) {
        if (LlamadasManager.llamadaEntrante == null) {
            mostrarDialogoLLamada = false
        }
    }

    LaunchedEffect(viewModel.llamadaEntrante) {
        viewModel.llamadaEntrante?.let { (_, esVideo) ->
            tipoVideoLlamadaEntrante = esVideo
            mostrarDialogoLLamada = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AvatarUsuario(
                                nombre = nombreMostrado,
                                fotoUrl = fotoOtro ?: SessionManager.fotosConversaciones[conversacionId] ?: viewModel.fotoOtro,
                                tamano = 40.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .background(ServifySurface, CircleShape)
                                    .padding(1.5.dp)
                                    .background(
                                        if (viewModel.otroEstaEnLinea) Color(0xFF22C55E) else Color(0xFF9CA3AF),
                                        CircleShape
                                    )
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                nombreMostrado,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = ServifyTextTitle
                            )
                            IndicadorEstadoLinea(
                                estaEnLinea = viewModel.otroEstaEnLinea,
                                mostrarTexto = true,
                                tamanoPunto = 8.dp,
                                tamanoTexto = 11.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = ServifyTextTitle)
                    }
                },
                actions = {
                    if (viewModel.activa) {
                        IconButton(onClick = {
                            LlamadasManager.llamar(conversacionId, false)
                            navController.navigate(Rutas.Call.crearRuta("chat_${conversacionId}", false))
                        }) {
                            Icon(Icons.Default.Call, contentDescription = "Llamar", tint = ServifyTextTitle)
                        }

                        IconButton(onClick = {
                            LlamadasManager.llamar(conversacionId, true)
                            navController.navigate(Rutas.Call.crearRuta("chat_${conversacionId}", true))
                        }) {
                            Icon(Icons.Default.Videocam, contentDescription = "Videollamada", tint = ServifyTextTitle)
                        }
                    }

                    Box {
                        IconButton(onClick = { menuAbierto = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones", tint = ServifyTextTitle)
                        }
                        DropdownMenu(
                            expanded = menuAbierto,
                            onDismissRequest = { menuAbierto = false },
                            containerColor = ServifySurface,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Ver perfil", color = ServifyTextTitle) },
                                leadingIcon = { Icon(Icons.Default.Person, null, tint = ServifyBluePrimary) },
                                onClick = {
                                    menuAbierto = false
                                    mostrarPerfilModal = true
                                    viewModel.cargarPerfilOtro(idObjetivo)
                                    onVerPerfil()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reportar usuario", color = ServifyTextTitle) },
                                leadingIcon = { Icon(Icons.Default.Flag, null, tint = ServifyBluePrimary) },
                                onClick = { menuAbierto = false; mostrarDialogoReporte = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Vaciar chat", color = ServifyTextTitle) },
                                leadingIcon = { Icon(Icons.Default.DeleteSweep, null, tint = ServifyTextMuted) },
                                onClick = { menuAbierto = false; confirmar = "vaciar" }
                            )
                            if (viewModel.activa && !trabajoCompletadoEsperandoQr && !trabajoTerminado) {
                                DropdownMenuItem(
                                    text = { Text("Cancelar acuerdo", color = ServifyDanger) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = ServifyDanger) },
                                    onClick = {
                                        menuAbierto = false
                                        confirmar = "cancelar"
                                    }
                                )
                            } else if (!viewModel.activa && !trabajoTerminado) {
                                DropdownMenuItem(
                                    text = { Text("Eliminar chat", color = ServifyDanger) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = ServifyDanger) },
                                    onClick = { menuAbierto = false; confirmar = "eliminar" }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ServifySurface)
            )
        },
        containerColor = ServifyBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            when {
                trabajoTerminado -> {
                    Surface(color = Color(0xFFDCFCE7), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "TRABAJO TERMINADO",
                                fontSize = 13.sp,
                                color = Color(0xFF15803D),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                viewModel.verificandoEstadoQr -> Unit

                trabajoCompletadoEsperandoQr -> {
                    Surface(color = Color(0xFFDBEAFE), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "El trabajo ha sido completado. Esperando escanear el QR.",
                                fontSize = 13.sp,
                                color = Color(0xFF1E40AF),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                hayAcuerdoCerrado && viewModel.activa -> {
                    Surface(color = Color(0xFFCCFBF1), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Ya han llegado a un acuerdo económico",
                                fontSize = 13.sp,
                                color = Color(0xFF0F766E),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (viewModel.isLoading && viewModel.mensajes.isEmpty()) {
                    CircularProgressIndicator(color = ServifyBluePrimary, modifier = Modifier.align(Alignment.Center))
                } else if (viewModel.mensajes.isEmpty()) {
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("¡Empieza la conversación!", fontWeight = FontWeight.Bold, color = ServifyTextTitle, fontSize = 15.sp)
                        Text(
                            "Escribe el primer mensaje o haz una propuesta económica",
                            color = ServifyTextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        items(viewModel.mensajes, key = { it.id }) { m ->
                            val tipoMensaje = m.tipo ?: "texto"
                            val esOfertaReal = tipoMensaje == "oferta" || m.contenido.startsWith("Propuesta de oferta") || (m.monto != null && m.monto > 0.0)

                            when {
                                tipoMensaje == "sistema" -> {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                        Surface(color = ServifySurface, shape = RoundedCornerShape(10.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                val esLlamada = m.contenido.contains("llamada", ignoreCase = true) || m.contenido.contains("videollamada", ignoreCase = true)
                                                if (esLlamada) {
                                                    Icon(
                                                        if (m.contenido.contains("video", ignoreCase = true)) Icons.Default.Videocam else Icons.Default.Call,
                                                        contentDescription = null,
                                                        tint = ServifyTextMuted,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Text(
                                                    text = m.contenido,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = ServifyTextMuted,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                                esOfertaReal -> {
                                    val montoExtraido = m.monto ?: m.contenido.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                                    TarjetaOfertaItem(
                                        mensaje = m.copy(monto = montoExtraido),
                                        esMio = m.emisorId == viewModel.miId,
                                        onAceptar = { viewModel.responderOferta(m.id, "aceptar") },
                                        onRechazar = { viewModel.responderOferta(m.id, "rechazar") },
                                        horaFormateada = horaDe(m.enviadoEn)
                                    )
                                }
                                else -> {
                                    val mio = m.emisorId == viewModel.miId
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mio) Arrangement.End else Arrangement.Start) {
                                        Surface(
                                            color = if (mio) ServifyBluePrimary else ServifySurface,
                                            shape = RoundedCornerShape(
                                                topStart = 18.dp, topEnd = 18.dp,
                                                bottomStart = if (mio) 18.dp else 4.dp,
                                                bottomEnd = if (mio) 4.dp else 18.dp
                                            ),
                                            shadowElevation = 1.5.dp,
                                            border = if (mio) null else BorderStroke(1.dp, ServifyBorder),
                                            modifier = Modifier.widthIn(max = 290.dp)
                                        ) {
                                            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                                Text(
                                                    m.contenido,
                                                    fontSize = 15.sp,
                                                    color = if (mio) Color.White else ServifyTextTitle
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    horaDe(m.enviadoEn),
                                                    fontSize = 10.sp,
                                                    color = if (mio) Color.White.copy(alpha = 0.75f) else ServifyTextMuted,
                                                    modifier = Modifier.align(Alignment.End)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!viewModel.activa && !trabajoTerminado) {
                Surface(color = ServifyPendingBg, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Chat deshabilitado: el acuerdo fue cancelado.",
                            fontSize = 13.sp,
                            color = ServifyStarYellow,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { confirmar = "eliminar" },
                            colors = ButtonDefaults.buttonColors(containerColor = ServifyDanger),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Eliminar chat", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Surface(color = ServifySurface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = texto,
                            onValueChange = { texto = it },
                            placeholder = { Text("Escribe un mensaje...", color = ServifyTextMuted) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4,
                            trailingIcon = {
                                if (!hayAcuerdoCerrado && !trabajoTerminado) {
                                    IconButton(onClick = { mostrarModalOferta = true }) {
                                        Icon(Icons.Default.Add, contentDescription = "Proponer precio", tint = ServifyTextMuted, modifier = Modifier.size(22.dp))
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = ServifyTextTitle,
                                unfocusedTextColor = ServifyTextTitle,
                                cursorColor = ServifyBluePrimary,
                                focusedBorderColor = ServifyBluePrimary,
                                unfocusedBorderColor = ServifyBorder,
                                focusedContainerColor = ServifyInputBackground,
                                unfocusedContainerColor = ServifyInputBackground
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { viewModel.enviar(texto); texto = "" },
                            enabled = texto.isNotBlank(),
                            modifier = Modifier
                                .size(48.dp)
                                .background(if (texto.isNotBlank()) ServifyBluePrimary else ServifyBorder, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (mostrarModalOferta && !hayAcuerdoCerrado && !trabajoTerminado && viewModel.activa) {
        ModalProponerPrecio(
            onDismiss = { mostrarModalOferta = false },
            onEnviar = { monto -> viewModel.enviarOferta(monto); mostrarModalOferta = false }
        )
    }

    if (mostrarDialogoReporte) {
        var motivo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { mostrarDialogoReporte = false },
            title = { Text("Reportar usuario", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ServifyTextTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Cuéntanos qué pasó con $nombreMostrado para que podamos revisarlo.", fontSize = 13.sp, color = ServifyTextMuted)
                    OutlinedTextField(
                        value = motivo,
                        onValueChange = { motivo = it },
                        placeholder = { Text("Motivo del reporte", color = ServifyTextMuted) },
                        shape = RoundedCornerShape(14.dp),
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ServifyTextTitle,
                            unfocusedTextColor = ServifyTextTitle,
                            focusedBorderColor = ServifyBluePrimary,
                            unfocusedBorderColor = ServifyBorder,
                            cursorColor = ServifyBluePrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onReportarUsuario(motivo.trim()); mostrarDialogoReporte = false; Toast.makeText(context, "Reporte enviado", Toast.LENGTH_SHORT).show() },
                    enabled = motivo.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Reportar", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoReporte = false }) { Text("Cancelar", color = ServifyTextMuted, fontWeight = FontWeight.Bold) }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = ServifySurface
        )
    }

    if (confirmar != null) {
        val accion = confirmar!!
        val tituloDialogo = when (accion) {
            "vaciar" -> "Vaciar chat"
            "cancelar" -> "Cancelar acuerdo"
            else -> "Eliminar chat"
        }
        val textoDialogo = when (accion) {
            "vaciar" -> "Se ocultarán los mensajes actuales de este chat en tu cuenta."
            "cancelar" -> "Se cancelará el acuerdo activo, la solicitud volverá a quedar disponible y el chat quedará deshabilitado."
            else -> "Se quitará este chat de tu lista. Esta acción no se puede deshacer."
        }
        val textoBoton = when (accion) {
            "vaciar" -> "Vaciar"
            "cancelar" -> "Cancelar acuerdo"
            else -> "Eliminar"
        }

        AlertDialog(
            onDismissRequest = { confirmar = null },
            title = { Text(tituloDialogo, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ServifyTextTitle) },
            text = { Text(textoDialogo, fontSize = 14.sp, color = ServifyTextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmar = null
                        when (accion) {
                            "vaciar" -> {
                                viewModel.vaciar()
                                onVaciarChat()
                            }
                            "cancelar" -> viewModel.cancelarAcuerdo()
                            "eliminar" -> viewModel.eliminar { onBackClick() }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyDanger),
                    shape = RoundedCornerShape(10.dp)
                ) { Text(textoBoton, color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmar = null }) { Text("Cancelar", color = ServifyTextMuted, fontWeight = FontWeight.Bold) }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = ServifySurface
        )
    }

    if (mostrarDialogoLLamada) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(if (tipoVideoLlamadaEntrante) Icons.Default.Videocam else Icons.Default.Call, null, tint = ServifyBluePrimary, modifier = Modifier.size(36.dp)) },
            title = { Text(if (tipoVideoLlamadaEntrante) "Videollamada entrante" else "Llamada de voz entrante", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ServifyTextTitle) },
            text = { Text("$nombreMostrado te está llamando...", fontSize = 14.sp, color = ServifyTextMuted, textAlign = TextAlign.Center) },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoLLamada = false
                        LlamadasManager.responder(conversacionId, true)
                        viewModel.limpiarLlamadaEntrante()
                        navController.navigate(Rutas.Call.crearRuta("chat_$conversacionId", tipoVideoLlamadaEntrante))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Aceptar", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        mostrarDialogoLLamada = false
                        LlamadasManager.responder(conversacionId, false)
                        viewModel.limpiarLlamadaEntrante()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ServifyDanger),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Rechazar", fontWeight = FontWeight.Bold) }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = ServifySurface
        )
    }

    if (mostrarPerfilModal) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { mostrarPerfilModal = false },
            sheetState = sheetState,
            containerColor = ServifySurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    viewModel.cargandoPerfil -> {
                        Spacer(Modifier.height(24.dp))
                        CircularProgressIndicator(color = ServifyBluePrimary)
                        Text("Cargando perfil...", fontSize = 13.sp, color = ServifyTextMuted)
                        Spacer(Modifier.height(24.dp))
                    }

                    viewModel.errorPerfil != null -> {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = viewModel.errorPerfil ?: "Error al cargar",
                            color = ServifyDanger,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                    }

                    viewModel.perfilProfesionalOtro != null -> {
                        val prof = viewModel.perfilProfesionalOtro!!
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AvatarUsuario(
                                nombre = prof.nombreCompleto,
                                fotoUrl = prof.fotoUrl ?: fotoOtro,
                                tamano = 82.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(ServifySurface, CircleShape)
                                    .padding(2.dp)
                                    .background(
                                        if (viewModel.otroEstaEnLinea) Color(0xFF22C55E) else Color(0xFF9CA3AF),
                                        CircleShape
                                    )
                            )
                        }

                        Text(
                            text = prof.nombreCompleto,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = ServifyTextTitle
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = ServifyBluePrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = prof.oficio,
                                    color = ServifyBluePrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            if (prof.esVip == 1) {
                                Surface(
                                    color = Color(0xFFFEF3C7),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = Color(0xFFD97706),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = prof.tipoPlan ?: "PRO",
                                            color = Color(0xFFB45309),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        IndicadorEstadoLinea(
                            estaEnLinea = viewModel.otroEstaEnLinea,
                            mostrarTexto = true,
                            tamanoPunto = 8.dp,
                            tamanoTexto = 12.sp
                        )

                        Surface(
                            color = ServifyBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ServifyBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = String.format(Locale.US, "★ %.1f", prof.calificacionPromedio),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = ServifyTextTitle
                                    )
                                    Text("${prof.totalResenas} reseñas", fontSize = 12.sp, color = ServifyTextMuted)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${prof.anosExperiencia} años",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = ServifyTextTitle
                                    )
                                    Text("Experiencia", fontSize = 12.sp, color = ServifyTextMuted)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${prof.trabajosCompletados}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = ServifyTextTitle
                                    )
                                    Text("Completados", fontSize = 12.sp, color = ServifyTextMuted)
                                }
                            }
                        }

                        if (!prof.biografia.isNullOrBlank()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Acerca de",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = ServifyTextTitle
                                )
                                Text(
                                    text = prof.biografia,
                                    fontSize = 14.sp,
                                    color = ServifyTextMuted
                                )
                            }
                        }

                        if (prof.especialidades.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Especialidades",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = ServifyTextTitle
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    prof.especialidades.forEach { esp ->
                                        Surface(
                                            color = ServifyBackground,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, ServifyBorder)
                                        ) {
                                            Text(
                                                text = esp,
                                                fontSize = 12.sp,
                                                color = ServifyTextTitle,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (prof.resenas.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Reseñas recientes",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = ServifyTextTitle
                                )
                                prof.resenas.take(3).forEach { r ->
                                    Surface(
                                        color = ServifyBackground,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, ServifyBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = r.autorNombre,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    color = ServifyTextTitle
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = ServifyStarYellow,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(2.dp))
                                                    Text(
                                                        text = "${r.calificacion}.0",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ServifyTextTitle
                                                    )
                                                }
                                            }
                                            if (!r.comentario.isNullOrBlank()) {
                                                Text(
                                                    text = r.comentario,
                                                    fontSize = 12.sp,
                                                    color = ServifyTextMuted,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    viewModel.perfilClienteOtro != null -> {
                        val cli = viewModel.perfilClienteOtro!!
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AvatarUsuario(
                                nombre = cli.nombre,
                                fotoUrl = cli.fotoUrl ?: fotoOtro,
                                tamano = 82.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(ServifySurface, CircleShape)
                                    .padding(2.dp)
                                    .background(
                                        if (viewModel.otroEstaEnLinea) Color(0xFF22C55E) else Color(0xFF9CA3AF),
                                        CircleShape
                                    )
                            )
                        }

                        Text(
                            text = cli.nombre,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = ServifyTextTitle
                        )

                        Surface(
                            color = ServifyBluePrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Cliente en Servify",
                                color = ServifyBluePrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        IndicadorEstadoLinea(
                            estaEnLinea = viewModel.otroEstaEnLinea,
                            mostrarTexto = true,
                            tamanoPunto = 8.dp,
                            tamanoTexto = 12.sp
                        )

                        if (!cli.miembroDesde.isNullOrBlank()) {
                            Text(
                                text = "Miembro desde ${fechaCorta(cli.miembroDesde)}",
                                fontSize = 12.sp,
                                color = ServifyTextMuted
                            )
                        }

                        Surface(
                            color = ServifyBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ServifyBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = String.format(Locale.US, "★ %.1f", cli.calificacion),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = ServifyTextTitle
                                    )
                                    Text("${cli.totalResenas} reseñas", fontSize = 12.sp, color = ServifyTextMuted)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${cli.solicitudesPublicadas}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = ServifyTextTitle
                                    )
                                    Text("Publicadas", fontSize = 12.sp, color = ServifyTextMuted)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${cli.solicitudesCompletadas}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = ServifyTextTitle
                                    )
                                    Text("Completadas", fontSize = 12.sp, color = ServifyTextMuted)
                                }
                            }
                        }

                        if (cli.resenas.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Reseñas recientes",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = ServifyTextTitle
                                )
                                cli.resenas.take(3).forEach { r ->
                                    Surface(
                                        color = ServifyBackground,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, ServifyBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = r.autorNombre,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    color = ServifyTextTitle
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = ServifyStarYellow,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(2.dp))
                                                    Text(
                                                        text = "${r.calificacion}.0",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ServifyTextTitle
                                                    )
                                                }
                                            }
                                            if (!r.solicitudTitulo.isNullOrBlank()) {
                                                Text(
                                                    text = "Servicio: ${r.solicitudTitulo}",
                                                    fontSize = 11.sp,
                                                    color = ServifyBluePrimary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            if (!r.comentario.isNullOrBlank()) {
                                                Text(
                                                    text = r.comentario,
                                                    fontSize = 12.sp,
                                                    color = ServifyTextMuted,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { mostrarPerfilModal = false },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cerrar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}