package com.example.servify.ui.componentes.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.servify.data.SessionManager
import com.example.servify.data.model.ContratacionDirectaResponse
import com.example.servify.data.model.GananciasResumen
import com.example.servify.data.model.SolicitudItemTecnico
import com.example.servify.ui.componentes.indicadores.AvatarUsuario
import com.example.servify.ui.theme.*
import java.util.Locale

@Composable
fun TarjetaGananciasTecnico(
    ganancias: GananciasResumen,
    periodo: String,
    totalResenasTecnico: Int,
    onCambiarPeriodo: (String) -> Unit
) {
    val (monto, trabajos) = when (periodo) {
        "semana" -> ganancias.totalSemana to ganancias.trabajosSemana
        "mes" -> ganancias.totalMes to ganancias.trabajosMes
        else -> ganancias.totalHistorico to ganancias.trabajosHistorico
    }
    val tituloPeriodo = when (periodo) {
        "semana" -> "GANANCIAS (SEMANA ACTUAL)"
        "mes" -> "GANANCIAS DE " + java.time.LocalDate.now().month
            .getDisplayName(java.time.format.TextStyle.FULL, Locale("es", "SV")).uppercase()
        else -> "GANANCIAS TOTALES"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ServifyDarkNavy),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(
                tituloPeriodo,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ServifyBlueLight,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("semana" to "Semana", "mes" to "Mes", "total" to "Total").forEach { (clave, etiqueta) ->
                    Surface(
                        color = if (periodo == clave) Color.White else Color(0xFF1E293B),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable { onCambiarPeriodo(clave) }
                    ) {
                        Text(
                            etiqueta,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (periodo == clave) ServifyDarkNavy else Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "$%.2f".format(Locale.US, monto),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )

            if (periodo == "mes") {
                val anterior = ganancias.totalMesAnterior
                val texto = when {
                    anterior > 0 -> {
                        val pct = (ganancias.totalMes - anterior) / anterior * 100
                        (if (pct >= 0) "▲ " else "▼ ") + "%.0f%% vs mes anterior".format(
                            Locale.US,
                            kotlin.math.abs(pct)
                        )
                    }
                    ganancias.totalMes > 0 -> "Primer mes con ganancias"
                    else -> "Aún sin trabajos pagados este mes"
                }
                Text(
                    texto,
                    fontSize = 12.sp,
                    color = if (anterior > 0 && ganancias.totalMes < anterior) Color(0xFFFCA5A5) else ServifyOnlineGreen
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(10.dp)) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.TrendingUp,
                            null,
                            tint = ServifyOnlineGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            if (trabajos == 1) "1 Trabajo" else "$trabajos Trabajos",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
                Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(10.dp)) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            null,
                            tint = ServifyStarYellow,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "%.1f (%d)".format(
                                Locale.US,
                                SessionManager.usuarioActual?.calificacionPromedio ?: 0.0,
                                totalResenasTecnico
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BotonAccesoRapido(
    titulo: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = ServifySurface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ServifyCianSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = titulo,
                    tint = ServifyBluePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = titulo,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ServifyTextTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TarjetaSolicitudMuro(
    solicitud: SolicitudItemTecnico,
    onVerDetalle: () -> Unit,
    onIgnorar: () -> Unit,
    onPostular: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onVerDetalle() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ServifySurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AvatarUsuario(
                    nombre = solicitud.clienteNombre,
                    fotoUrl = solicitud.clienteFoto,
                    tamano = 42.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = solicitud.clienteNombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = ServifyTextTitle
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = ServifyBluePrimary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = solicitud.distanciaKm?.let { "A %.1f km de ti".format(Locale.US, it) } ?: "Cercano",
                            fontSize = 11.sp,
                            color = ServifyTextMuted
                        )
                    }
                }

                Surface(color = ServifyInputBackground, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = solicitud.categoriaNombre.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ServifyTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = solicitud.titulo,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ServifyTextTitle
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = solicitud.descripcion,
                fontSize = 13.sp,
                color = ServifyTextMuted,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            val presupuesto = solicitud.presupuestoEstimado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Presupuesto estimado:", fontSize = 12.sp, color = ServifyTextMuted)
                Text(
                    text = if (presupuesto != null && presupuesto > 0.0) {
                        "$%.2f".format(Locale.US, presupuesto)
                    } else {
                        "A convenir"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ServifyTextTitle
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onIgnorar,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ServifyInputBackground,
                        contentColor = ServifyTextMuted
                    ),
                    border = null
                ) {
                    Text("Ignorar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onPostular,
                    modifier = Modifier.weight(1.3f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary)
                ) {
                    Text(
                        text = "Enviar Postulación ›",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ItemContratacionDirecta(
    contratacion: ContratacionDirectaResponse,
    onAceptar: (montoPropuesto: Double?) -> Unit,
    onRechazar: () -> Unit,
    onEliminar: () -> Unit,
    onIrAlChat: () -> Unit
) {
    val esAceptada = contratacion.estado.equals("aceptado", ignoreCase = true) ||
            contratacion.estado.equals("aceptada", ignoreCase = true)

    var modoContraoferta by remember { mutableStateOf(false) }
    var montoContraofertaTexto by remember {
        mutableStateOf(
            contratacion.monto_acordado?.takeIf { it > 0.0 }?.let { "%.2f".format(Locale.US, it) } ?: ""
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ServifySurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarUsuario(
                        nombre = contratacion.cliente_nombre,
                        fotoUrl = contratacion.cliente_foto,
                        tamano = 38.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = contratacion.cliente_nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(text = contratacion.categoria_nombre, fontSize = 11.sp, color = ServifyTextMuted)
                    }
                }

                IconButton(
                    onClick = onEliminar,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Rechazar y eliminar solicitud",
                        tint = ServifyDanger,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(text = contratacion.descripcion, fontSize = 13.sp, color = ServifyTextTitle)

            Spacer(modifier = Modifier.height(6.dp))
            val montoCliente = contratacion.monto_acordado
            Text(
                text = if (montoCliente != null && montoCliente > 0.0) {
                    "Presupuesto propuesto: $%.2f".format(Locale.US, montoCliente)
                } else {
                    "Presupuesto: A convenir"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ServifyBluePrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (esAceptada) {
                Button(
                    onClick = onIrAlChat,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary)
                ) {
                    Text("Abrir Chat con el Cliente 💬", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else if (modoContraoferta) {
                OutlinedTextField(
                    value = montoContraofertaTexto,
                    onValueChange = { nuevo ->
                        if (nuevo.isEmpty() || nuevo.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            montoContraofertaTexto = nuevo
                        }
                    },
                    placeholder = { Text("Ej. 30.00", maxLines = 1, fontSize = 14.sp) },
                    prefix = { Text("$", fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { modoContraoferta = false },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Cancelar", fontSize = 12.sp, color = ServifyTextMuted, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val monto = montoContraofertaTexto.toDoubleOrNull()?.takeIf { it > 0.0 }
                            onAceptar(monto)
                        },
                        modifier = Modifier.weight(1.3f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Enviar oferta", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRechazar,
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Rechazar", fontSize = 12.sp, color = ServifyDanger, maxLines = 1)
                        }
                        Button(
                            onClick = { onAceptar(contratacion.monto_acordado) },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Aceptar", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = { modoContraoferta = true },
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "Proponer otro monto",
                            fontSize = 12.sp,
                            color = ServifyBluePrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}