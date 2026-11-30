package com.example.servify.ui.modulos.modulos_compartidos.messages

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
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
import com.example.servify.data.PresenciaManager
import com.example.servify.data.SessionManager
import com.example.servify.data.model.LlamadaItem
import com.example.servify.ui.componentes.feedback.ServifyPullToRefreshBox
import com.example.servify.ui.componentes.indicadores.AvatarUsuario
import com.example.servify.ui.componentes.indicadores.IndicadorEstadoLinea
import com.example.servify.ui.componentes.navegacion.TopBarConMenu
import com.example.servify.ui.navigation.Rutas
import com.example.servify.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversacionesScreen(
    navController: NavController,
    viewModel: ConversacionesViewModel = viewModel(),
    llamadasViewModel: LlamadasHistorialViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val estadosPresencia by PresenciaManager.estadosUsuarios.collectAsState()

    var pestañaActiva by remember { mutableStateOf(0) }
    var textoBusqueda by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.cargar()
                llamadasViewModel.cargar()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel.conversaciones.size) {
        viewModel.conversaciones.forEach { c ->
            if (!c.otroFoto.isNullOrBlank()) {
                SessionManager.fotosConversaciones[c.id] = c.otroFoto
            }
        }
    }

    LaunchedEffect(llamadasViewModel.llamadas.size) {
        llamadasViewModel.llamadas.forEach { l ->
            if (!l.otroFoto.isNullOrBlank()) {
                SessionManager.fotosConversaciones[l.conversacionId] = l.otroFoto
            }
        }
    }

    LaunchedEffect(viewModel.mensajeError) {
        viewModel.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.mensajeError = null
        }
    }

    Scaffold(
        topBar = {
            TopBarConMenu(navController = navController, titulo = "Mensajería")
        },
        containerColor = ServifyBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            TabRow(
                selectedTabIndex = pestañaActiva,
                containerColor = ServifyInputBackground,
                contentColor = ServifyBlueLight,
                indicator = {},
                divider = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Tab(
                    selected = pestañaActiva == 0,
                    onClick = { pestañaActiva = 0 },
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (pestañaActiva == 0) ServifySurface else Color.Transparent),
                    text = {
                        Text(
                            "Chats",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (pestañaActiva == 0) ServifyBlueLight else ServifyTextMuted
                        )
                    }
                )
                Tab(
                    selected = pestañaActiva == 1,
                    onClick = {
                        pestañaActiva = 1
                        llamadasViewModel.cargar()
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (pestañaActiva == 1) ServifySurface else Color.Transparent),
                    text = {
                        Text(
                            "Llamadas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (pestañaActiva == 1) ServifyBlueLight else ServifyTextMuted
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (pestañaActiva == 0) {
                OutlinedTextField(
                    value = textoBusqueda,
                    onValueChange = { textoBusqueda = it },
                    placeholder = { Text("Buscar conversación...", color = ServifyTextMuted, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ServifyTextMuted) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ServifySurface,
                        unfocusedContainerColor = ServifySurface,
                        disabledContainerColor = ServifySurface,
                        focusedTextColor = ServifyTextTitle,
                        unfocusedTextColor = ServifyTextTitle,
                        focusedBorderColor = ServifyBlueLight,
                        unfocusedBorderColor = ServifyBorder
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                val conversacionesFiltradas = viewModel.conversaciones.filter {
                    it.otroNombre.contains(textoBusqueda, ignoreCase = true) ||
                            it.solicitudTitulo.contains(textoBusqueda, ignoreCase = true)
                }

                ServifyPullToRefreshBox(
                    isRefreshing = viewModel.isRefreshing,
                    onRefresh = { viewModel.refrescar() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (viewModel.isLoading && viewModel.conversaciones.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = ServifyBlueLight)
                                }
                            }
                        } else if (conversacionesFiltradas.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "Aún no tienes conversaciones activas",
                                        color = ServifyTextMuted,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        } else {
                            items(conversacionesFiltradas, key = { it.id }) { c ->
                                val estaEnLinea = estadosPresencia[c.otroId]
                                    ?: PresenciaManager.estaEnLinea(c.otroId, c.ultimoMensajeEn)

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            SessionManager.fotosConversaciones[c.id] = c.otroFoto
                                            navController.navigate(Rutas.Chat.crearRuta(c.id, c.otroNombre))
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = ServifySurface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(contentAlignment = Alignment.BottomEnd) {
                                            AvatarUsuario(
                                                nombre = c.otroNombre,
                                                fotoUrl = c.otroFoto,
                                                tamano = 48.dp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .background(ServifySurface, CircleShape)
                                                    .padding(2.dp)
                                                    .background(
                                                        if (estaEnLinea) Color(0xFF22C55E) else Color(0xFF9CA3AF),
                                                        CircleShape
                                                    )
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(14.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                ) {
                                                    Text(
                                                        text = c.otroNombre,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = ServifyTextTitle,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    IndicadorEstadoLinea(
                                                        estaEnLinea = estaEnLinea,
                                                        mostrarTexto = false,
                                                        tamanoPunto = 7.dp
                                                    )
                                                }
                                                Text(
                                                    text = horaDe(c.ultimoMensajeEn),
                                                    fontSize = 11.sp,
                                                    color = ServifyTextMuted
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(2.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = c.solicitudTitulo,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = ServifyBlueLight,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                IndicadorEstadoLinea(
                                                    estaEnLinea = estaEnLinea,
                                                    mostrarTexto = true,
                                                    tamanoPunto = 6.dp,
                                                    tamanoTexto = 10.sp
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(2.dp))

                                            val subtituloChat = if (c.activa == 0) {
                                                "Chat deshabilitado"
                                            } else {
                                                c.ultimoMensaje ?: "Sin mensajes todavía"
                                            }

                                            Text(
                                                text = subtituloChat,
                                                fontSize = 13.sp,
                                                fontWeight = if (c.activa == 0) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (c.activa == 0) ServifyStarYellow else ServifyTextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (c.noLeidos > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .background(ServifyBluePrimary, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${c.noLeidos}",
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val miId = SessionManager.usuarioActual?.id ?: 0

                ServifyPullToRefreshBox(
                    isRefreshing = llamadasViewModel.isRefreshing,
                    onRefresh = { llamadasViewModel.refrescar() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (llamadasViewModel.isLoading && llamadasViewModel.llamadas.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = ServifyBlueLight)
                                }
                            }
                        } else if (llamadasViewModel.llamadas.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "No hay registros de llamadas recientes",
                                        color = ServifyTextMuted,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        } else {
                            items(llamadasViewModel.llamadas, key = { it.id }) { llamada ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = ServifySurface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    FilaLlamada(l = llamada, miId = miId) {
                                        SessionManager.fotosConversaciones[llamada.conversacionId] = llamada.otroFoto
                                        navController.navigate(Rutas.Chat.crearRuta(llamada.conversacionId, llamada.otroNombre))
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

@Composable
fun FilaLlamada(l: LlamadaItem, miId: Int, onClick: () -> Unit) {
    val saliente = l.emisorId == miId

    val colorEstado = when (l.estado) {
        "completada" -> Color(0xFF0D9488)
        "rechazada" -> Color(0xFFEF4444)
        "cancelada" -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    val estadoTexto = when (l.estado) {
        "completada" -> "Duración: %02d:%02d".format((l.duracionSeg ?: 0) / 60, (l.duracionSeg ?: 0) % 60)
        "rechazada" -> "Llamada rechazada"
        "cancelada" -> "Llamada cancelada"
        else -> "Llamada perdida"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarUsuario(
            nombre = l.otroNombre,
            fotoUrl = l.otroFoto?.takeIf { it.isNotBlank() }
                ?: SessionManager.fotosConversaciones[l.conversacionId],
            tamano = 50.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = l.otroNombre,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = ServifyTextTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (l.esVideo == 1) Icons.Default.Videocam else Icons.Default.Call,
                    contentDescription = null,
                    tint = colorEstado,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${if (saliente) "Saliente" else "Entrante"} · $estadoTexto",
                    fontSize = 12.sp,
                    color = colorEstado,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Text(
            text = horaDe(l.iniciadaEn),
            fontSize = 11.sp,
            color = ServifyTextMuted,
            fontWeight = FontWeight.Medium
        )
    }
}