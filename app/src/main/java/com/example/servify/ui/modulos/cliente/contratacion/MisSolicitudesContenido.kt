package com.example.servify.ui.modulos.cliente.contratacion

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.servify.data.SessionManager
import com.example.servify.data.model.MiSolicitud
import com.example.servify.ui.componentes.feedback.ServifyPullToRefreshBox
import com.example.servify.ui.navigation.Rutas
import com.example.servify.ui.theme.*
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class OpcionFiltroSolicitud(
    val clave: String,
    val etiqueta: String
)

private val FILTROS_SOLICITUD_EN_CURSO = listOf(
    OpcionFiltroSolicitud("TODAS", "Todas"),
    OpcionFiltroSolicitud("PUBLICADA", "Publicadas"),
    OpcionFiltroSolicitud("EN_PROCESO", "En proceso"),
    OpcionFiltroSolicitud("POR_CERRAR", "Por cerrar")
)

private val FILTROS_SOLICITUD_HISTORIAL = listOf(
    OpcionFiltroSolicitud("TODAS", "Todas"),
    OpcionFiltroSolicitud("COMPLETADA", "Completadas"),
    OpcionFiltroSolicitud("CANCELADA", "Canceladas")
)

private val FILTROS_SOLICITUD_DIRECTAS = listOf(
    OpcionFiltroSolicitud("TODAS", "Todas"),
    OpcionFiltroSolicitud("PENDIENTE", "Pendientes"),
    OpcionFiltroSolicitud("ACEPTADA", "Aceptadas"),
    OpcionFiltroSolicitud("RECHAZADA", "No aceptadas")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisSolicitudesContenido(
    navController: NavController,
    viewModel: MisSolicitudesViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var filtroEstado by remember { mutableStateOf("TODAS") }
    var pestañaSeleccionada by remember { mutableStateOf(0) }
    var solicitudParaCerrar by remember { mutableStateOf<MiSolicitud?>(null) }
    var solicitudParaCancelar by remember { mutableStateOf<MiSolicitud?>(null) }
    var motivoCancelacion by remember { mutableStateOf("") }

    val userId = SessionManager.usuarioActual?.id ?: 0
    val prefs = remember(userId) {
        context.getSharedPreferences("servify_directas_tab_vistas_$userId", Context.MODE_PRIVATE)
    }
    var clavesVistasTab by remember(userId) {
        mutableStateOf(prefs.getStringSet("claves_vistas", emptySet())?.toSet() ?: emptySet())
    }

    fun claveVista(s: MiSolicitud): String = "${s.id}_${s.estado.lowercase()}"

    LaunchedEffect(Unit) { viewModel.cargar() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.cargar()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(pestañaSeleccionada) {
        filtroEstado = "TODAS"
    }

    LaunchedEffect(viewModel.mensajeError) {
        viewModel.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.mensajeError = null
        }
    }

    LaunchedEffect(viewModel.mensajeExito) {
        viewModel.mensajeExito?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeExito = null
        }
    }

    fun esSolicitudDirecta(s: MiSolicitud): Boolean {
        return s.titulo.startsWith("Contratación Directa", ignoreCase = true) ||
                s.estado.equals("directa", ignoreCase = true)
    }

    val solicitudesDirectas = remember(viewModel.solicitudes) {
        viewModel.solicitudes.filter { esSolicitudDirecta(it) }
    }
    val directasRespondidas = remember(solicitudesDirectas) {
        solicitudesDirectas.filter {
            it.estado.lowercase() in listOf("rechazado", "rechazada", "aceptado", "aceptada", "en_proceso")
        }
    }
    val directasNoVistasCount = remember(directasRespondidas, clavesVistasTab) {
        directasRespondidas.count { !clavesVistasTab.contains(claveVista(it)) }
    }

    LaunchedEffect(pestañaSeleccionada, directasRespondidas) {
        if (pestañaSeleccionada == 2 && directasRespondidas.isNotEmpty()) {
            val nuevoSet = HashSet(clavesVistasTab).apply {
                directasRespondidas.forEach { add(claveVista(it)) }
            }
            prefs.edit().putStringSet("claves_vistas", nuevoSet).commit()
            clavesVistasTab = nuevoSet
        }
    }

    val solicitudesEnCurso = remember(viewModel.solicitudes) {
        viewModel.solicitudes.filter { s ->
            !esSolicitudDirecta(s) && (
                    s.estado.equals("pendiente", ignoreCase = true) ||
                            s.estado.equals("en_proceso", ignoreCase = true) ||
                            s.estado.equals("esperando_pago", ignoreCase = true) ||
                            s.estado.equals("pendiente_pago", ignoreCase = true) ||
                            s.estado.equals("en_cierre", ignoreCase = true)
                    )
        }
    }

    val solicitudesHistorial = remember(viewModel.solicitudes) {
        viewModel.solicitudes.filter { s ->
            !esSolicitudDirecta(s) && (
                    s.estado.equals("completado", ignoreCase = true) ||
                            s.estado.equals("completada", ignoreCase = true) ||
                            s.estado.equals("cancelado", ignoreCase = true) ||
                            s.estado.equals("cancelada", ignoreCase = true) ||
                            s.estado.equals("rechazado", ignoreCase = true) ||
                            s.estado.equals("rechazada", ignoreCase = true)
                    )
        }
    }

    val basePestana = when (pestañaSeleccionada) {
        0 -> solicitudesEnCurso
        1 -> solicitudesHistorial
        else -> solicitudesDirectas
    }

    val listaActual = remember(basePestana, pestañaSeleccionada, filtroEstado) {
        if (filtroEstado == "TODAS") {
            basePestana
        } else {
            basePestana.filter { s ->
                val est = s.estado.lowercase()
                when (filtroEstado) {
                    "PUBLICADA" -> est == "pendiente"
                    "EN_PROCESO" -> est == "en_proceso"
                    "POR_CERRAR" -> est in setOf("esperando_pago", "pendiente_pago", "en_cierre")
                    "COMPLETADA" -> est in setOf("completado", "completada")
                    "CANCELADA" -> est in setOf("cancelado", "cancelada", "rechazado", "rechazada")
                    "PENDIENTE" -> est in setOf("pendiente", "directa")
                    "ACEPTADA" -> est in setOf(
                        "aceptada",
                        "aceptado",
                        "en_proceso",
                        "esperando_pago",
                        "pendiente_pago",
                        "en_cierre",
                        "completado",
                        "completada"
                    )
                    "RECHAZADA" -> est in setOf("rechazada", "rechazado", "cancelado", "cancelada")
                    else -> true
                }
            }
        }
    }

    val opcionesFiltroActual = when (pestañaSeleccionada) {
        0 -> FILTROS_SOLICITUD_EN_CURSO
        1 -> FILTROS_SOLICITUD_HISTORIAL
        else -> FILTROS_SOLICITUD_DIRECTAS
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        TabRow(
            selectedTabIndex = pestañaSeleccionada,
            containerColor = ServifyInputBackground,
            contentColor = ServifyBluePrimary,
            indicator = {},
            divider = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Tab(
                selected = pestañaSeleccionada == 0,
                onClick = { pestañaSeleccionada = 0 },
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (pestañaSeleccionada == 0) ServifySurface else Color.Transparent),
                text = {
                    Text(
                        "En Curso",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (pestañaSeleccionada == 0) ServifyBluePrimary else ServifyTextMuted
                    )
                }
            )
            Tab(
                selected = pestañaSeleccionada == 1,
                onClick = { pestañaSeleccionada = 1 },
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (pestañaSeleccionada == 1) ServifySurface else Color.Transparent),
                text = {
                    Text(
                        "Historial",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (pestañaSeleccionada == 1) ServifyBluePrimary else ServifyTextMuted
                    )
                }
            )
            Tab(
                selected = pestañaSeleccionada == 2,
                onClick = { pestañaSeleccionada = 2 },
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (pestañaSeleccionada == 2) ServifySurface else Color.Transparent),
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Directas ✉️",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (pestañaSeleccionada == 2) ServifyBluePrimary else ServifyTextMuted
                        )
                        if (directasNoVistasCount > 0 && pestañaSeleccionada != 2) {
                            Badge(
                                containerColor = ServifyDanger,
                                contentColor = Color.White
                            ) {
                                Text(
                                    text = directasNoVistasCount.toString(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            )
        }

        if (opcionesFiltroActual.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(opcionesFiltroActual, key = { it.clave }) { opcion ->
                    val seleccionado = filtroEstado == opcion.clave
                    FilterChip(
                        selected = seleccionado,
                        onClick = { filtroEstado = opcion.clave },
                        label = {
                            Text(
                                text = opcion.etiqueta,
                                fontSize = 12.sp,
                                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = seleccionado,
                            borderColor = ServifyBluePrimary.copy(alpha = 0.55f),
                            selectedBorderColor = ServifyBlueLight
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ServifyBluePrimary,
                            selectedLabelColor = Color.White,
                            containerColor = ServifySurface,
                            labelColor = ServifyTextTitle
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ServifyPullToRefreshBox(
            isRefreshing = viewModel.isRefreshing,
            onRefresh = { viewModel.refrescar() },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (viewModel.isLoading && viewModel.solicitudes.isEmpty()) {
                    item {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ServifyBluePrimary)
                        }
                    }
                } else if (listaActual.isEmpty()) {
                    item {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    filtroEstado != "TODAS" -> "No hay solicitudes con ese estado"
                                    pestañaSeleccionada == 0 -> "No tienes solicitudes en curso"
                                    pestañaSeleccionada == 1 -> "No hay historial de solicitudes"
                                    else -> "No has enviado contrataciones directas"
                                },
                                color = ServifyTextMuted,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(listaActual, key = { it.id }) { s ->
                        val estadoLower = s.estado.lowercase()
                        val esDirectaRechazada = pestañaSeleccionada == 2 &&
                                estadoLower in listOf("rechazada", "rechazado")
                        val esCompletada = estadoLower in listOf("completado", "completada")
                        val nombreTecnico = s.tecnicoNombre?.takeIf { it.isNotBlank() }

                        val (textoEstado, colorFondo, colorTexto) = when (estadoLower) {
                            "aceptada", "aceptado" -> Triple("ACEPTADA", ServifyCianSoft, ServifyBluePrimary)
                            "rechazada", "rechazado" -> Triple(
                                if (pestañaSeleccionada == 2) "NO ACEPTADA" else "RECHAZADA",
                                ServifyDangerBg,
                                ServifyDanger
                            )
                            "cancelado", "cancelada" -> Triple("CANCELADO", ServifyDangerBg, ServifyDanger)
                            "directa", "pendiente" -> Triple(
                                if (pestañaSeleccionada == 2) "PENDIENTE" else "PUBLICADA",
                                ServifyPendingBg,
                                ServifyPendingText
                            )
                            "en_proceso" -> Triple("EN PROCESO", ServifyCianSoft, ServifyBluePrimary)
                            "esperando_pago", "pendiente_pago", "en_cierre" -> Triple(
                                "ESPERANDO ESCANEO QR",
                                ServifyPendingBg,
                                ServifyPendingText
                            )
                            "completado", "completada" -> Triple("COMPLETADA", ServifyCianSoft, ServifyBluePrimary)
                            else -> Triple(s.estado.uppercase(), ServifyInputBackground, ServifyTextMuted)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val idTecnico = s.tecnicoId?.takeIf { it > 0 }

                                    when {
                                        pestañaSeleccionada == 2 -> {
                                            if (idTecnico != null) {
                                                navController.navigate(Rutas.DetalleTecnico.crearRuta(idTecnico))
                                            }
                                        }

                                        esCompletada -> {
                                            if (!s.tieneResena) {
                                                val idTecCalificar = idTecnico ?: 1
                                                if (idTecCalificar > 0) {
                                                    navController.navigate(Rutas.CrearResena.crearRuta(s.id, idTecCalificar))
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "No se encontró el técnico asociado",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }

                                        estadoLower in listOf(
                                            "en_proceso",
                                            "aceptada",
                                            "aceptado",
                                            "esperando_pago",
                                            "pendiente_pago",
                                            "en_cierre"
                                        ) -> {
                                            navController.navigate(Rutas.PropuestasSolicitud.crearRuta(s.id))
                                        }

                                        estadoLower in listOf("cancelado", "cancelada", "rechazado", "rechazada") -> {
                                        }

                                        else -> {
                                            if (idTecnico != null) {
                                                navController.navigate(Rutas.DetalleTecnico.crearRuta(idTecnico))
                                            } else {
                                                navController.navigate(Rutas.PropuestasSolicitud.crearRuta(s.id))
                                            }
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = ServifySurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = ServifyInputBackground,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = s.categoriaNombre.uppercase(),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ServifyTextMuted
                                        )
                                    }
                                    Surface(
                                        color = colorFondo,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = textoEstado,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorTexto
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = s.titulo,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ServifyTextTitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    val regexAdmin = Regex("""\[Dada de baja por Administración — Motivo:\s*([^\]]+)]""")
                                    val regexTecnico = Regex("""\[Acuerdo cancelado por técnico \(([^)]+)\) — Motivo:\s*([^\]]+)]""")

                                    val matchAdmin = regexAdmin.find(s.descripcion)
                                    val matchTecnico = regexTecnico.findAll(s.descripcion).lastOrNull()

                                    val motivoBajaAdmin = matchAdmin?.groupValues?.getOrNull(1)?.trim()
                                    val nombreTecCancelo = matchTecnico?.groupValues?.getOrNull(1)?.trim()
                                    val motivoCancelacionTecnico = matchTecnico?.groupValues?.getOrNull(2)?.trim()

                                    val descripcionLimpia = s.descripcion
                                        .replace(regexAdmin, "")
                                        .replace(regexTecnico, "")
                                        .trim()

                                    if (descripcionLimpia.isNotBlank()) {
                                        if (pestañaSeleccionada == 2) {
                                            Surface(
                                                color = ServifyInputBackground.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "Tu mensaje:",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ServifyBluePrimary
                                                    )
                                                    Text(
                                                        text = "“$descripcionLimpia”",
                                                        fontSize = 13.sp,
                                                        color = ServifyTextTitle,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis,
                                                        lineHeight = 18.sp
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = descripcionLimpia,
                                                fontSize = 13.sp,
                                                color = ServifyTextMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }

                                    if (!motivoCancelacionTecnico.isNullOrBlank() && estadoLower == "pendiente") {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            color = Color(0xFFFFFBEB),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "⚠️ Acuerdo cancelado por ${nombreTecCancelo ?: "el técnico"}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFB45309)
                                                )
                                                Text(
                                                    text = "Motivo: $motivoCancelacionTecnico",
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF78350F),
                                                    lineHeight = 17.sp
                                                )
                                                Text(
                                                    text = "Tu solicitud volvió a estar visible para que otros técnicos se postulen.",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF92400E)
                                                )
                                            }
                                        }
                                    }

                                    if (!motivoBajaAdmin.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            color = Color(0xFFFEF2F2),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "⚠️ Dada de baja por Administración",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFDC2626)
                                                )
                                                Text(
                                                    text = "Motivo: $motivoBajaAdmin",
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF7F1D1D),
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                if (pestañaSeleccionada == 2 && nombreTecnico != null && !esDirectaRechazada) {
                                    val aceptada = estadoLower in listOf(
                                        "aceptada",
                                        "aceptado",
                                        "en_proceso",
                                        "esperando_pago",
                                        "pendiente_pago",
                                        "en_cierre",
                                        "completado",
                                        "completada"
                                    )
                                    Surface(
                                        color = if (aceptada) ServifyCianSoft.copy(alpha = 0.55f) else ServifyInputBackground,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Profesional solicitado",
                                                    fontSize = 10.sp,
                                                    color = ServifyTextMuted
                                                )
                                                Text(
                                                    text = nombreTecnico,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ServifyTextTitle,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = if (aceptada) "Aceptada" else "Pendiente",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (aceptada) ServifyBluePrimary else ServifyPendingText
                                            )
                                        }
                                    }
                                }

                                if (esDirectaRechazada) {
                                    Surface(
                                        color = Color(0xFFFEF2F2),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val nombreTec = nombreTecnico ?: "El técnico"
                                            Text(
                                                text = "❌ $nombreTec no aceptó la solicitud",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFDC2626)
                                            )
                                            if (!s.motivoRechazo.isNullOrBlank()) {
                                                Text(
                                                    text = "Motivo: ${s.motivoRechazo}",
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF7F1D1D),
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = ServifyBorder.copy(alpha = 0.5f))

                                if (pestañaSeleccionada == 2) {
                                    val estadosEnCursoDirecta = listOf(
                                        "aceptada",
                                        "aceptado",
                                        "en_proceso",
                                        "esperando_pago",
                                        "pendiente_pago",
                                        "en_cierre"
                                    )
                                    val aceptada = estadoLower in estadosEnCursoDirecta
                                    val esperandoQr = estadoLower in listOf(
                                        "esperando_pago",
                                        "pendiente_pago",
                                        "en_cierre"
                                    ) || !s.codigoQrToken.isNullOrBlank()

                                    val montoMostrar = s.montoFinal?.takeIf { it > 0.0 }
                                        ?: s.presupuestoEstimado?.takeIf { it > 0.0 }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = when {
                                                        esCompletada -> "Servicio completado"
                                                        esperandoQr -> "Listo para escanear QR"
                                                        aceptada -> "¡El técnico aceptó la contratación!"
                                                        esDirectaRechazada -> ""
                                                        else -> "Esperando respuesta del técnico..."
                                                    },
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (aceptada || esCompletada) ServifyBluePrimary else ServifyTextMuted
                                                )
                                                if (montoMostrar != null && !esDirectaRechazada) {
                                                    Text(
                                                        text = "Monto: $%.2f".format(Locale.US, montoMostrar),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ServifyTextTitle
                                                    )
                                                }
                                            }

                                            if (estadoLower in listOf("pendiente", "directa")) {
                                                OutlinedButton(
                                                    onClick = {
                                                        motivoCancelacion = ""
                                                        solicitudParaCancelar = s
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, ServifyDanger),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "Cancelar",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ServifyDanger
                                                    )
                                                }
                                            }

                                            if (esCompletada) {
                                                if (s.tieneResena) {
                                                    Surface(
                                                        color = ServifyCianSoft,
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Text(
                                                            text = "⭐ Calificado",
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ServifyBluePrimary
                                                        )
                                                    }
                                                } else {
                                                    val idTecnico = s.tecnicoId ?: 0
                                                    Button(
                                                        onClick = {
                                                            if (idTecnico > 0) {
                                                                navController.navigate(Rutas.CrearResena.crearRuta(s.id, idTecnico))
                                                            } else {
                                                                Toast.makeText(
                                                                    context,
                                                                    "No se encontró el técnico asociado",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = "Calificar ⭐",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (aceptada) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (nombreTecnico != null) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            val convId = s.conversacionId?.takeIf { it > 0 } ?: 0
                                                            if (convId > 0) {
                                                                navController.navigate(Rutas.Chat.crearRuta(convId, nombreTecnico))
                                                            } else {
                                                                Toast.makeText(
                                                                    context,
                                                                    "No se encontró la conversación activa",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, ServifyBluePrimary),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                                    ) {
                                                        Text(
                                                            text = "Ir al chat",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ServifyBluePrimary
                                                        )
                                                    }
                                                }

                                                Button(
                                                    onClick = { solicitudParaCerrar = s },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = if (esperandoQr) "Mostrar QR" else "Finalizar Trabajo",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (pestañaSeleccionada == 1) {
                                            val fechaFormateada = remember(s.creadoEn) { formatearFechaCorta(s.creadoEn) }
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CalendarToday,
                                                    contentDescription = null,
                                                    tint = ServifyTextMuted,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = fechaFormateada,
                                                    fontSize = 12.sp,
                                                    color = ServifyTextMuted,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }

                                            if (esCompletada) {
                                                if (s.tieneResena) {
                                                    Surface(
                                                        color = ServifyCianSoft,
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Text(
                                                            text = "⭐ Calificado",
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ServifyBluePrimary
                                                        )
                                                    }
                                                } else {
                                                    val idTecnico = s.tecnicoId ?: 0
                                                    Button(
                                                        onClick = {
                                                            if (idTecnico > 0) {
                                                                navController.navigate(Rutas.CrearResena.crearRuta(s.id, idTecnico))
                                                            } else {
                                                                Toast.makeText(
                                                                    context,
                                                                    "No se encontró el técnico asociado",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = "Calificar ⭐",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }

                                            val monto = s.presupuestoEstimado
                                            Text(
                                                text = if (monto != null && monto > 0.0) {
                                                    "$%.2f".format(Locale.US, monto)
                                                } else {
                                                    "A convenir"
                                                },
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = ServifyTextTitle
                                            )
                                        } else {
                                            Text(
                                                text = when (s.totalPropuestas) {
                                                    0 -> "Sin propuestas todavía"
                                                    1 -> "1 propuesta recibida"
                                                    else -> "${s.totalPropuestas} propuestas recibidas"
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ServifyTextMuted,
                                                modifier = Modifier.weight(1f)
                                            )

                                            if (estadoLower in listOf("pendiente", "directa")) {
                                                OutlinedButton(
                                                    onClick = {
                                                        motivoCancelacion = ""
                                                        solicitudParaCancelar = s
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, ServifyDanger),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "Cancelar",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ServifyDanger
                                                    )
                                                }
                                            }

                                            if (estadoLower in listOf(
                                                    "en_proceso",
                                                    "aceptada",
                                                    "aceptado",
                                                    "esperando_pago",
                                                    "pendiente_pago",
                                                    "en_cierre"
                                                )
                                            ) {
                                                Button(
                                                    onClick = { solicitudParaCerrar = s },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        if (estadoLower in listOf(
                                                                "esperando_pago",
                                                                "pendiente_pago",
                                                                "en_cierre"
                                                            ) || !s.codigoQrToken.isNullOrBlank()
                                                        ) {
                                                            "Mostrar QR"
                                                        } else {
                                                            "Finalizar Trabajo"
                                                        },
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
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
            }
        }
    }

    solicitudParaCancelar?.let { solicitud ->
        AlertDialog(
            onDismissRequest = { if (!viewModel.cancelandoSolicitud) solicitudParaCancelar = null },
            containerColor = ServifySurface,
            title = {
                Text(
                    text = "Cancelar solicitud",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = ServifyTextTitle
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "¿Seguro que deseas cancelar \"${solicitud.titulo}\"? Indica el motivo para notificar al administrador.",
                        fontSize = 13.sp,
                        color = ServifyTextBody
                    )
                    OutlinedTextField(
                        value = motivoCancelacion,
                        onValueChange = { motivoCancelacion = it },
                        label = { Text("Motivo de la cancelación") },
                        placeholder = { Text("Ej: Ya resolví el problema / Cambio de fecha...") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = solicitud.id
                        val motivoFinal = motivoCancelacion.ifBlank { "Cancelada por el cliente" }
                        solicitudParaCancelar = null
                        viewModel.cancelarSolicitud(id, motivoFinal)
                    },
                    enabled = !viewModel.cancelandoSolicitud,
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyDanger)
                ) {
                    Text(
                        text = if (viewModel.cancelandoSolicitud) "Cancelando..." else "Sí, cancelar",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { solicitudParaCancelar = null },
                    enabled = !viewModel.cancelandoSolicitud
                ) {
                    Text("Volver", color = ServifyTextMuted)
                }
            }
        )
    }

    solicitudParaCerrar?.let { solicitud ->
        val tokenQrValido = viewModel.qrTokenGenerado ?: solicitud.codigoQrToken
        val estadoLower = solicitud.estado.lowercase()
        val yaRegistroPago = !solicitud.codigoQrToken.isNullOrBlank() ||
                solicitud.estadoPago.equals("pagado", ignoreCase = true) ||
                !solicitud.metodoPago.isNullOrBlank() ||
                estadoLower in listOf("esperando_pago", "pendiente_pago", "en_cierre")

        DialogoCierreCliente(
            solicitudId = solicitud.id,
            tecnicoId = solicitud.tecnicoId,
            qrToken = tokenQrValido,
            yaRegistroPago = yaRegistroPago,
            metodoPagoExistente = solicitud.metodoPago,
            cargando = viewModel.cargandoCierre,
            onDismissRequest = {
                solicitudParaCerrar = null
                viewModel.limpiarEstadoCierre()
                viewModel.cargar()
            },
            onConfirmarPago = { metodoPago ->
                if (metodoPago == "tarjeta" && !yaRegistroPago) {
                    val idActual = solicitud.id
                    solicitudParaCerrar = null
                    viewModel.limpiarEstadoCierre()
                    navController.navigate(Rutas.CheckoutPago.crearRuta(idActual))
                } else {
                    viewModel.iniciarCierreSolicitud(solicitud.id, metodoPago, solicitud.tecnicoId)
                }
            },
            onCalificarClick = {
                val idSolFinal = solicitud.id
                val idTecnicoBruto = solicitud.tecnicoId ?: viewModel.tecnicoIdParaCalificar ?: 0
                val idTecnicoFinal = if (idTecnicoBruto > 0) idTecnicoBruto else 1

                solicitudParaCerrar = null
                viewModel.limpiarEstadoCierre()

                if (idSolFinal > 0) {
                    navController.navigate(Rutas.CrearResena.crearRuta(idSolFinal, idTecnicoFinal))
                } else {
                    Toast.makeText(context, "Error al identificar la solicitud", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

private fun formatearFechaCorta(raw: String?): String {
    if (raw.isNullOrBlank()) return "Sin fecha"
    val formatterSalida = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("es", "SV"))
    return try {
        OffsetDateTime.parse(raw).format(formatterSalida)
    } catch (_: Exception) {
        try {
            LocalDate.parse(raw.take(10)).format(formatterSalida)
        } catch (_: Exception) {
            raw.take(10)
        }
    }
}