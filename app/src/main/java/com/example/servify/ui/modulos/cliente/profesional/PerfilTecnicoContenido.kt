package com.example.servify.ui.modulos.cliente.profesional

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.servify.data.api.FotoPortafolioResponse
import com.example.servify.data.model.ProfesionalPerfil
import com.example.servify.ui.componentes.indicadores.AvatarUsuario
import com.example.servify.ui.modulos.modulos_compartidos.messages.ChatConfig
import com.example.servify.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerfilTecnicoContenido(
    perfil: ProfesionalPerfil,
    fotosPortafolio: List<FotoPortafolioResponse>? = null
) {
    val especialidadesSeguras = perfil.especialidades.orEmpty()
    val resenasSeguras = perfil.resenas.orEmpty()

    val categoriaPrincipal = perfil.oficio.orEmpty().ifBlank {
        especialidadesSeguras.firstOrNull() ?: "Técnico Profesional"
    }

    val listaFotos = remember(fotosPortafolio, perfil.portafolio) {
        val externas = fotosPortafolio.orEmpty()
        val delPerfil = perfil.portafolio.orEmpty()
        (externas + delPerfil)
            .filter { !it.foto_url.isNullOrBlank() }
            .associateBy { it.id }
            .values
            .toList()
    }

    var fotoSeleccionadaZoom by remember { mutableStateOf<String?>(null) }
    var mostrarModalVerTodos by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {

        // Cabecera Principal con Avatar, Nombre, Badge de Categoría y Calificación
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarUsuario(
                nombre = perfil.nombreCompleto,
                fotoUrl = perfil.fotoUrl,
                tamano = 72.dp
            )

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = perfil.nombreCompleto,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = ServifyTextTitle
                )

                Spacer(Modifier.height(4.dp))

                Surface(
                    color = ServifyCianSoft.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = categoriaPrincipal,
                        color = ServifyBluePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = ServifyStarYellow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "%.1f (%d reseñas)".format(perfil.calificacionPromedio, perfil.totalResenas),
                        fontSize = 13.sp,
                        color = ServifyTextMuted
                    )
                }
            }
        }

        // Insignias destacadas de experiencia, trabajos y VIP
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Insignia("${perfil.anosExperiencia} años de experiencia", ServifyCianSoft, ServifyBluePrimary)
            if (perfil.trabajosCompletados > 0)
                Insignia("${perfil.trabajosCompletados} trabajos completados", Color(0xFFE0E7FF), Color(0xFF4338CA))

            val plan = perfil.tipoPlan?.trim()?.uppercase().orEmpty()
            if (plan.contains("SEMANAL")) {
                Insignia("📅 Plan Semanal", Color(0xFFDCFCE7), Color(0xFF15803D))
            } else if (plan.contains("VIP") || (plan.isEmpty() && perfil.esVip == 1)) {
                Insignia("⭐ VIP", ServifyPendingBg, ServifyPendingText)
            }
        }

        Seccion("Sobre mí") {
            Text(
                text = perfil.biografia?.takeIf { it.isNotBlank() }
                    ?: "Este profesional aún no ha escrito su descripción.",
                fontSize = 14.sp,
                color = ServifyTextMuted,
                lineHeight = 20.sp
            )
        }

        // SECCIÓN PORTAFOLIO DE TRABAJOS DEL TÉCNICO
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Portafolio de Trabajos (${listaFotos.size})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = ServifyTextTitle
                )
                if (listaFotos.isNotEmpty()) {
                    TextButton(
                        onClick = { mostrarModalVerTodos = true },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Ver todos",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ServifyBluePrimary
                        )
                    }
                }
            }

            if (listaFotos.isEmpty()) {
                Surface(
                    color = ServifySurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = ServifyTextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Este profesional aún no ha publicado fotografías de sus trabajos en el portafolio.",
                            fontSize = 13.sp,
                            color = ServifyTextMuted,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(listaFotos, key = { it.id }) { foto ->
                        val urlRaw = foto.foto_url.orEmpty()
                        val urlCompleta = if (urlRaw.startsWith("http")) urlRaw
                        else ChatConfig.SERVER_URL.trimEnd('/') + "/" + urlRaw.trimStart('/')

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 2.dp,
                            color = ServifySurface,
                            modifier = Modifier
                                .size(110.dp)
                                .clickable { fotoSeleccionadaZoom = urlCompleta }
                        ) {
                            AsyncImage(
                                model = urlCompleta,
                                contentDescription = "Trabajo del técnico",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        if (especialidadesSeguras.isNotEmpty()) {
            Seccion("Otras Especialidades") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    especialidadesSeguras.forEach { Insignia(it, ServifyInputBackground, ServifyTextTitle) }
                }
            }
        }

        Seccion("Reseñas y comentarios") {
            if (resenasSeguras.isEmpty()) {
                Surface(
                    color = ServifySurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aún sin reseñas. Las opiniones aparecerán aquí cuando termine sus primeros trabajos.",
                        modifier = Modifier.padding(14.dp),
                        fontSize = 13.sp,
                        color = ServifyTextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    resenasSeguras.forEach { r ->
                        Surface(
                            color = ServifySurface,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = r.autorNombre,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = ServifyTextTitle
                                    )
                                    Text(
                                        text = "★".repeat(r.calificacion.coerceIn(0, 5)),
                                        color = ServifyStarYellow,
                                        fontSize = 14.sp
                                    )
                                }
                                if (!r.comentario.isNullOrBlank()) {
                                    Text(
                                        text = r.comentario,
                                        fontSize = 13.sp,
                                        color = ServifyTextMuted,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // DIÁLOGO "VER TODOS" - GALERÍA COMPLETA DE TRABAJOS
    if (mostrarModalVerTodos) {
        AlertDialog(
            onDismissRequest = { mostrarModalVerTodos = false },
            containerColor = ServifySurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Portafolio de ${perfil.nombreCompleto.split(" ").firstOrNull() ?: "Técnico"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ServifyTextTitle
                    )
                    IconButton(
                        onClick = { mostrarModalVerTodos = false },
                        modifier = Modifier
                            .size(32.dp)
                            .background(ServifyInputBackground, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = ServifyTextTitle,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(listaFotos, key = { it.id }) { foto ->
                            val urlRaw = foto.foto_url.orEmpty()
                            val urlCompleta = if (urlRaw.startsWith("http")) urlRaw
                            else ChatConfig.SERVER_URL.trimEnd('/') + "/" + urlRaw.trimStart('/')

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 2.dp,
                                color = ServifyInputBackground,
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clickable {
                                        fotoSeleccionadaZoom = urlCompleta
                                    }
                            ) {
                                AsyncImage(
                                    model = urlCompleta,
                                    contentDescription = "Trabajo técnico",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarModalVerTodos = false }) {
                    Text("Cerrar", fontWeight = FontWeight.Bold, color = ServifyBluePrimary)
                }
            }
        )
    }

    // MODAL DE ZOOM PARA VER UNA FOTO EN TAMAÑO COMPLETO
    fotoSeleccionadaZoom?.let { url ->
        Dialog(
            onDismissRequest = { fotoSeleccionadaZoom = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f))
                    .clickable { fotoSeleccionadaZoom = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Vista ampliada de trabajo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                IconButton(
                    onClick = { fotoSeleccionadaZoom = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(24.dp)
                        .size(40.dp)
                        .background(Color.White.copy(alpha = 0.3f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar imagen",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ServifyTextTitle)
        contenido()
    }
}

@Composable
private fun Insignia(texto: String, fondo: Color, colorTexto: Color) {
    Surface(color = fondo, shape = RoundedCornerShape(10.dp)) {
        Text(
            text = texto,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colorTexto
        )
    }
}