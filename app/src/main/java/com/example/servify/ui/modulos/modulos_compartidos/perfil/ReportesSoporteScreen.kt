package com.example.servify.ui.modulos.modulos_compartidos.perfil

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.servify.data.SessionManager
import com.example.servify.data.api.CrearReporteRequest
import com.example.servify.data.api.ReporteSoporteItem
import com.example.servify.data.api.ResponderReporteRequest
import com.example.servify.data.api.RetrofitClient
import com.example.servify.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SolicitudReferenciaReporte(
    val id: Int,
    val titulo: String,
    val detalleExtra: String
)

class ReportesSoporteViewModel : ViewModel() {
    var reportes by mutableStateOf<List<ReporteSoporteItem>>(emptyList())
        private set
    var solicitudesDisponibles by mutableStateOf<List<SolicitudReferenciaReporte>>(emptyList())
        private set
    var cargando by mutableStateOf(false)
        private set
    var enviando by mutableStateOf(false)
        private set
    var feedback by mutableStateOf<String?>(null)

    init {
        cargar()
        cargarSolicitudesContexto()
    }

    fun cargar() {
        val token = SessionManager.token ?: return
        viewModelScope.launch {
            cargando = true
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.obtenerMisReportes("Bearer $token")
                }
                if (res.isSuccessful) {
                    reportes = res.body().orEmpty()
                }
            } catch (e: Exception) {
                feedback = "Error al cargar reportes: ${e.message}"
            } finally {
                cargando = false
            }
        }
    }

    private fun cargarSolicitudesContexto() {
        val token = SessionManager.token ?: return
        val esTecnico = SessionManager.esTecnico
        viewModelScope.launch {
            try {
                val lista = withContext(Dispatchers.IO) {
                    if (esTecnico) {
                        val res = RetrofitClient.instance.obtenerMisPostulaciones("Bearer $token")
                        if (res.isSuccessful) {
                            res.body().orEmpty().distinctBy { it.solicitudId }.take(10).map { p ->
                                SolicitudReferenciaReporte(
                                    id = p.solicitudId,
                                    titulo = p.titulo,
                                    detalleExtra = p.estadoSolicitud ?: p.estado
                                )
                            }
                        } else emptyList()
                    } else {
                        val res = RetrofitClient.instance.obtenerMisSolicitudes("Bearer $token")
                        if (res.isSuccessful) {
                            res.body().orEmpty().take(10).map { s ->
                                val tec = s.tecnicoNombre?.takeIf { it.isNotBlank() }?.let { " · Técnico: $it" } ?: ""
                                SolicitudReferenciaReporte(
                                    id = s.id,
                                    titulo = s.titulo,
                                    detalleExtra = "${s.estado}$tec"
                                )
                            }
                        } else emptyList()
                    }
                }
                solicitudesDisponibles = lista
            } catch (_: Exception) {
            }
        }
    }

    fun crearReporte(
        asunto: String,
        mensaje: String,
        solicitudId: Int?,
        onSuccess: () -> Unit
    ) {
        val token = SessionManager.token ?: return
        if (asunto.isBlank() || mensaje.isBlank()) return
        viewModelScope.launch {
            enviando = true
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.crearReporteUsuario(
                        "Bearer $token",
                        CrearReporteRequest(
                            asunto = asunto.trim(),
                            mensaje = mensaje.trim(),
                            solicitud_id = solicitudId
                        )
                    )
                }
                if (res.isSuccessful) {
                    feedback = "Reporte enviado al administrador"
                    cargar()
                    onSuccess()
                } else {
                    feedback = "No se pudo enviar (${res.code()})"
                }
            } catch (e: Exception) {
                feedback = "Error de red: ${e.message}"
            } finally {
                enviando = false
            }
        }
    }

    fun responder(reporteId: Int, mensaje: String, onSuccess: () -> Unit) {
        val token = SessionManager.token ?: return
        if (mensaje.isBlank()) return
        viewModelScope.launch {
            enviando = true
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.responderReporte(
                        "Bearer $token",
                        reporteId,
                        ResponderReporteRequest(mensaje = mensaje.trim())
                    )
                }
                if (res.isSuccessful) {
                    feedback = "Respuesta enviada"
                    cargar()
                    onSuccess()
                } else {
                    feedback = "Error al responder (${res.code()})"
                }
            } catch (e: Exception) {
                feedback = "Error de red: ${e.message}"
            } finally {
                enviando = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportesSoporteScreen(
    onBackClick: () -> Unit,
    viewModel: ReportesSoporteViewModel = viewModel()
) {
    val context = LocalContext.current
    var mostrarNuevoDialog by remember { mutableStateOf(false) }
    var nuevoAsunto by remember { mutableStateOf("") }
    var nuevoMensaje by remember { mutableStateOf("") }
    var solicitudSeleccionadaId by remember { mutableStateOf<Int?>(null) }

    var reporteSeleccionadoId by remember { mutableStateOf<Int?>(null) }
    var respuestaTexto by remember { mutableStateOf("") }

    val reporteSeleccionado = remember(viewModel.reportes, reporteSeleccionadoId) {
        viewModel.reportes.find { it.id == reporteSeleccionadoId }
    }

    LaunchedEffect(viewModel.feedback) {
        viewModel.feedback?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.feedback = null
        }
    }

    if (mostrarNuevoDialog) {
        AlertDialog(
            onDismissRequest = { if (!viewModel.enviando) mostrarNuevoDialog = false },
            containerColor = ServifySurface,
            title = { Text("Nuevo reporte al Administrador", fontWeight = FontWeight.Bold, color = ServifyTextTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (viewModel.solicitudesDisponibles.isNotEmpty()) {
                        Text(
                            text = "¿Sobre qué trabajo o solicitud es el reporte?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ServifyTextTitle
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = solicitudSeleccionadaId == null,
                                onClick = { solicitudSeleccionadaId = null },
                                label = { Text("Consulta general", fontSize = 11.sp) }
                            )
                            viewModel.solicitudesDisponibles.forEach { item ->
                                FilterChip(
                                    selected = solicitudSeleccionadaId == item.id,
                                    onClick = {
                                        solicitudSeleccionadaId = item.id
                                        if (nuevoAsunto.isBlank()) {
                                            nuevoAsunto = "Incidencia en: ${item.titulo}"
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = item.titulo,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 150.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = nuevoAsunto,
                        onValueChange = { nuevoAsunto = it },
                        label = { Text("Asunto") },
                        placeholder = { Text("Ej. Técnico no llegó / Problema con servicio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nuevoMensaje,
                        onValueChange = { nuevoMensaje = it },
                        label = { Text("Detalle") },
                        placeholder = { Text("Explica lo ocurrido para que el admin te responda...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.crearReporte(nuevoAsunto, nuevoMensaje, solicitudSeleccionadaId) {
                            nuevoAsunto = ""
                            nuevoMensaje = ""
                            solicitudSeleccionadaId = null
                            mostrarNuevoDialog = false
                        }
                    },
                    enabled = !viewModel.enviando && nuevoAsunto.isNotBlank() && nuevoMensaje.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary)
                ) {
                    Text(if (viewModel.enviando) "Enviando..." else "Enviar reporte", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarNuevoDialog = false }) {
                    Text("Cancelar", color = ServifyTextMuted)
                }
            }
        )
    }

    reporteSeleccionado?.let { rep ->
        AlertDialog(
            onDismissRequest = { if (!viewModel.enviando) reporteSeleccionadoId = null },
            containerColor = ServifySurface,
            title = {
                Column {
                    Text("REP-${rep.id}: ${rep.asunto}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ServifyTextTitle)
                    Text("Estado: ${rep.estado.uppercase()}", fontSize = 11.sp, color = ServifyBlueLight)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(rep.mensajes) { m ->
                            val esAdmin = m.es_admin == 1
                            Surface(
                                color = if (esAdmin) ServifyBluePrimary.copy(alpha = 0.16f) else ServifyInputBackground,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = if (esAdmin) "Administrador" else (m.emisor_nombre ?: "Tú"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (esAdmin) ServifyBlueLight else ServifyTextTitle
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(text = m.mensaje, fontSize = 13.sp, color = ServifyTextBody)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = respuestaTexto,
                        onValueChange = { respuestaTexto = it },
                        placeholder = { Text("Responder al administrador...") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    viewModel.responder(rep.id, respuestaTexto) {
                                        respuestaTexto = ""
                                    }
                                },
                                enabled = !viewModel.enviando && respuestaTexto.isNotBlank()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = ServifyBluePrimary)
                            }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { reporteSeleccionadoId = null }) {
                    Text("Cerrar", color = ServifyBlueLight, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reportes y Soporte", fontWeight = FontWeight.Bold, color = ServifyTextTitle) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = ServifyBlueLight)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.cargar() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = ServifyBlueLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ServifySurface)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    solicitudSeleccionadaId = viewModel.solicitudesDisponibles.firstOrNull()?.id
                    nuevoAsunto = ""
                    nuevoMensaje = ""
                    mostrarNuevoDialog = true
                },
                containerColor = ServifyBluePrimary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Nuevo reporte", fontWeight = FontWeight.Bold) }
            )
        },
        containerColor = ServifyBackground
    ) { padding ->
        if (viewModel.cargando && viewModel.reportes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ServifyBluePrimary)
            }
        } else if (viewModel.reportes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "No tienes reportes enviados. Toca \"Nuevo reporte\" si necesitas comunicarte con administración.",
                    color = ServifyTextMuted,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(viewModel.reportes, key = { it.id }) { rep ->
                    val ultimo = rep.mensajes.lastOrNull()
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            respuestaTexto = ""
                            reporteSeleccionadoId = rep.id
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ServifySurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("REP-${rep.id}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ServifyTextMuted)
                                Surface(
                                    color = if (rep.estado == "respondido") ServifyCianSoft else ServifyPendingBg,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (rep.estado == "respondido") "RESPONDIDO POR ADMIN" else "EN REVISIÓN",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rep.estado == "respondido") ServifyBluePrimary else ServifyPendingText
                                    )
                                }
                            }
                            Text(rep.asunto, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ServifyTextTitle)
                            if (ultimo != null) {
                                Text(
                                    text = "${if (ultimo.es_admin == 1) "Admin: " else "Tú: "}${ultimo.mensaje}",
                                    fontSize = 13.sp,
                                    color = ServifyTextMuted,
                                    maxLines = 2
                                )
                            }
                            Text(
                                text = "Toca para ver hilo (${rep.mensajes.size} mensajes) y responder ›",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ServifyBlueLight
                            )
                        }
                    }
                }
            }
        }
    }
}