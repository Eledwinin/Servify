package com.example.servify.ui.modulos.cliente.propuestas

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.servify.data.model.PropuestaItem
import com.example.servify.ui.componentes.feedback.ServifyPullToRefreshBox
import com.example.servify.ui.navigation.Rutas
import com.example.servify.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropuestasScreen(
    solicitudId: Int,
    onBackClick: () -> Unit,
    onChatClick: (Int, String) -> Unit,
    navController: NavController? = null,
    viewModel: PropuestasViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var propuestaACancelar by remember { mutableStateOf<PropuestaItem?>(null) }

    LaunchedEffect(solicitudId) { viewModel.cargar(solicitudId) }

    DisposableEffect(lifecycleOwner, solicitudId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && solicitudId > 0) {
                viewModel.cargar(solicitudId)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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

    val hayAcuerdo = viewModel.propuestas.any { it.estado.equals("aceptada", ignoreCase = true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Propuestas recibidas",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ServifyTextTitle
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Atrás",
                            tint = ServifyBlueLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ServifyBackground,
                    titleContentColor = ServifyTextTitle,
                    navigationIconContentColor = ServifyBlueLight
                )
            )
        },
        containerColor = ServifyBackground
    ) { padding ->
        ServifyPullToRefreshBox(
            isRefreshing = viewModel.isRefreshing,
            onRefresh = { viewModel.refrescar() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                if (viewModel.isLoading && viewModel.propuestas.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ServifyBlueLight)
                        }
                    }
                } else if (viewModel.propuestas.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Todavía no hay propuestas para esta solicitud",
                                color = ServifyTextMuted,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(
                        items = viewModel.propuestas,
                        key = { p -> "${p.id}_${p.tecnicoId}_${p.estado}" }
                    ) { p ->
                        val estadoNorm = p.estado.lowercase()
                        val esAceptada = estadoNorm == "aceptada"
                        val esInactiva = estadoNorm == "cancelada" || estadoNorm == "rechazada"

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val tecnicoObjetivoId = p.tecnicoId
                                    Toast.makeText(
                                        context,
                                        "Card: ${p.tecnicoNombre} | tecnicoId=$tecnicoObjetivoId | propId=${p.id} | estado=${p.estado}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    if (tecnicoObjetivoId > 0) {
                                        navController?.navigate(
                                            Rutas.DetalleTecnico.crearRuta(tecnicoObjetivoId, mostrarBoton = false)
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = ServifySurface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        p.tecnicoNombre,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ServifyTextTitle
                                    )
                                    p.tecnicoCalificacion?.let {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Star,
                                                null,
                                                tint = ServifyStarYellow,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                "%.1f".format(it),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ServifyStarYellow
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Propone $%.2f".format(p.montoPropuesto),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ServifyBlueLight
                                )

                                val presupuesto = p.presupuestoEstimado
                                if (presupuesto != null && presupuesto != p.montoPropuesto) {
                                    Text(
                                        "Tú pusiste $%.2f".format(presupuesto),
                                        fontSize = 12.sp,
                                        color = ServifyPendingText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (!p.mensaje.isNullOrBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        p.mensaje,
                                        fontSize = 13.sp,
                                        color = ServifyTextMuted,
                                        lineHeight = 18.sp
                                    )
                                }

                                Spacer(Modifier.height(14.dp))

                                when {
                                    esAceptada -> {
                                        Surface(
                                            color = ServifyOnlineGreen.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                "Acuerdo activo",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ServifyOnlineGreen
                                            )
                                        }

                                        if (p.conversacionId != null) {
                                            Spacer(Modifier.height(10.dp))
                                            Button(
                                                onClick = { onChatClick(p.conversacionId, p.tecnicoNombre) },
                                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ServifyBluePrimary)
                                            ) {
                                                Text("Ir al chat", fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = { propuestaACancelar = p },
                                            modifier = Modifier.fillMaxWidth().height(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = ServifyDangerBg,
                                                contentColor = ServifyDanger
                                            ),
                                            border = null
                                        ) {
                                            Text("Cancelar acuerdo", color = ServifyDanger, fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    esInactiva -> {
                                        Surface(
                                            color = ServifyDangerBg,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (estadoNorm == "cancelada") "Acuerdo cancelado" else "No seleccionada",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ServifyDanger
                                            )
                                        }
                                    }

                                    else -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(
                                                onClick = { viewModel.rechazar(p.id) },
                                                enabled = !hayAcuerdo,
                                                modifier = Modifier.weight(1f).height(44.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = ServifyInputBackground,
                                                    contentColor = ServifyTextTitle,
                                                    disabledContainerColor = ServifyInputBackground.copy(alpha = 0.5f),
                                                    disabledContentColor = ServifyTextMuted
                                                ),
                                                border = null
                                            ) {
                                                Text("Rechazar", fontWeight = FontWeight.SemiBold)
                                            }

                                            Button(
                                                onClick = { viewModel.aceptar(p.id) },
                                                enabled = !hayAcuerdo,
                                                modifier = Modifier.weight(1.3f).height(44.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ServifyBluePrimary,
                                                    contentColor = Color.White,
                                                    disabledContainerColor = ServifyInputBackground,
                                                    disabledContentColor = ServifyTextMuted
                                                )
                                            ) {
                                                Text("Aceptar", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (hayAcuerdo) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                "Cancela el acuerdo actual para elegir a otro técnico",
                                                fontSize = 11.sp,
                                                color = ServifyTextMuted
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

    propuestaACancelar?.let { p ->
        AlertDialog(
            onDismissRequest = { propuestaACancelar = null },
            containerColor = ServifySurface,
            title = {
                Text("¿Cancelar el acuerdo?", color = ServifyTextTitle, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Se cerrará el chat con ${p.tecnicoNombre} y tu solicitud volverá a estar disponible para otros técnicos.",
                    color = ServifyTextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cancelarAcuerdo(p.id)
                    propuestaACancelar = null
                }) {
                    Text("Sí, cancelar", color = ServifyDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { propuestaACancelar = null }) {
                    Text("Volver", color = ServifyBlueLight)
                }
            }
        )
    }
}