package com.example.servify.ui.modulos.trabajador.muro

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.servify.data.SessionManager
import com.example.servify.data.model.ContratacionDirectaResponse
import com.example.servify.ui.componentes.cards.BotonAccesoRapido
import com.example.servify.ui.componentes.cards.ItemContratacionDirecta
import com.example.servify.ui.componentes.cards.TarjetaGananciasTecnico
import com.example.servify.ui.componentes.cards.TarjetaSolicitudMuro
import com.example.servify.ui.componentes.feedback.ServifyPullToRefreshBox
import com.example.servify.ui.componentes.navegacion.TopBarConMenu
import com.example.servify.ui.navigation.Rutas
import com.example.servify.ui.theme.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.Locale

fun obtenerDireccionTextoTecnico(context: Context, lat: Double, lng: Double, onResultado: (String?) -> Unit) {
    try {
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(lat, lng, 1) { direcciones ->
                val dir = direcciones.firstOrNull()
                val texto = if (dir != null) {
                    val localidad = dir.locality ?: dir.subAdminArea ?: dir.adminArea
                    val pais = dir.countryName
                    if (!localidad.isNullOrBlank() && !pais.isNullOrBlank()) "$localidad, $pais"
                    else dir.getAddressLine(0)
                } else null
                onResultado(texto)
            }
        } else {
            @Suppress("DEPRECATION")
            val direcciones = geocoder.getFromLocation(lat, lng, 1)
            val dir = direcciones?.firstOrNull()
            val texto = if (dir != null) {
                val localidad = dir.locality ?: dir.subAdminArea ?: dir.adminArea
                val pais = dir.countryName
                if (!localidad.isNullOrBlank() && !pais.isNullOrBlank()) "$localidad, $pais"
                else dir.getAddressLine(0)
            } else null
            onResultado(texto)
        }
    } catch (e: Exception) {
        android.util.Log.e("GEOCODER", "Error obteniendo dirección: ${e.message}")
        onResultado(null)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MuroSolicitudesScreen(
    navController: NavController,
    viewModel: MuroSolicitudesViewModel = viewModel()
) {
    val esVip = SessionManager.esVip
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val listaSolicitudes = viewModel.solicitudes
    val contratacionesDirectas = viewModel.contratacionesDirectas

    var categoriaSeleccionada by remember { mutableStateOf("Todas") }
    var textoBusqueda by remember { mutableStateOf("") }
    var mostrarModalDirectas by remember { mutableStateOf(false) }

    var tienePermisoUbicacion by remember { mutableStateOf(false) }
    var textoUbicacion by remember { mutableStateOf("Obteniendo GPS...") }
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    @SuppressLint("MissingPermission")
    fun obtenerUbicacionGpsTecnico() {
        textoUbicacion = "Obteniendo GPS..."
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                val loc = location ?: run {
                    try { fusedLocationClient.lastLocation.result } catch (_: Exception) { null }
                }
                if (loc != null && loc.latitude != 0.0 && loc.longitude != 0.0) {
                    textoUbicacion = "GPS Activo"
                    val lat = loc.latitude
                    val lng = loc.longitude
                    SessionManager.actualizarUbicacion(lat, lng)
                    obtenerDireccionTextoTecnico(context, lat, lng) { dirTexto ->
                        viewModel.actualizarUbicacionTecnico(lat, lng, dirTexto)
                    }
                } else {
                    textoUbicacion = "GPS sin señal"
                }
            }
            .addOnFailureListener {
                textoUbicacion = "Error GPS"
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val concedido = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        tienePermisoUbicacion = concedido
        if (concedido) {
            obtenerUbicacionGpsTecnico()
        } else {
            textoUbicacion = "Permiso denegado"
            Toast.makeText(
                context,
                "Activar la ubicación permite que los clientes cercanos te encuentren en el mapa",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            tienePermisoUbicacion = true
            obtenerUbicacionGpsTecnico()
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    var contratacionARechazar by remember { mutableStateOf<ContratacionDirectaResponse?>(null) }
    var motivoRechazoTexto by remember { mutableStateOf("") }

    val qrScanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract()
    ) { result ->
        if (result.contents != null) {
            viewModel.validarQrCliente(result.contents)
        } else {
            Toast.makeText(context, "Escaneo cancelado", Toast.LENGTH_SHORT).show()
        }
    }

    val tipoPlanActual = SessionManager.tipoPlanActivo
        ?.takeIf { it.isNotBlank() }
        ?: SessionManager.usuarioActual?.tipoPlan.orEmpty()

    val esSemanal = tipoPlanActual.contains("Semanal", ignoreCase = true)
    val esPro = tipoPlanActual.contains("PRO", ignoreCase = true) ||
            tipoPlanActual.contains("VIP", ignoreCase = true) ||
            (esVip && !esSemanal)

    val textoBoton = when {
        esSemanal -> "Plan Semanal"
        esPro -> "¡Eres Plan Pro! ⭐"
        else -> "VER PLANES"
    }

    val colorFondoBoton = when {
        esSemanal -> Color(0xFFE0F2FE)
        esPro -> ServifyPendingBg
        else -> Color(0xFFE0E7FF)
    }

    val colorTextoBoton = when {
        esSemanal -> Color(0xFF0284C7)
        esPro -> ServifyPendingText
        else -> Color(0xFF4338CA)
    }

    var periodo by remember { mutableStateOf("mes") }

    LaunchedEffect(Unit) {
        viewModel.cargarCategorias()
        viewModel.cargarGanancias()
        viewModel.cargarSolicitudes()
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

    LaunchedEffect(viewModel.irACalificar) {
        if (viewModel.irACalificar) {
            val solId = viewModel.solicitudIdParaCalificar ?: 0
            val cliId = viewModel.clienteIdParaCalificar ?: 0
            viewModel.cargarGanancias()
            viewModel.resenaNavegada()
            navController.navigate(Rutas.CrearResena.crearRuta(solId, cliId))
        }
    }

    val solicitudesFiltradas = remember(listaSolicitudes, categoriaSeleccionada, textoBusqueda) {
        val consulta = textoBusqueda.trim().lowercase(Locale.getDefault())
        listaSolicitudes.filter { solicitud ->
            val coincideCategoria = categoriaSeleccionada == "Todas" ||
                    solicitud.categoriaNombre.equals(categoriaSeleccionada, ignoreCase = true)

            val coincideTexto = consulta.isEmpty() ||
                    solicitud.titulo.lowercase(Locale.getDefault()).contains(consulta) ||
                    solicitud.descripcion.lowercase(Locale.getDefault()).contains(consulta) ||
                    solicitud.categoriaNombre.lowercase(Locale.getDefault()).contains(consulta) ||
                    (solicitud.clienteNombre?.lowercase(Locale.getDefault())?.contains(consulta) == true)

            coincideCategoria && coincideTexto
        }
    }

    Scaffold(
        topBar = {
            TopBarConMenu(
                navController = navController,
                titulo = "Servify",
                accionesDerecha = {
                    BadgedBox(
                        badge = {
                            if (contratacionesDirectas.isNotEmpty()) {
                                Badge(containerColor = ServifyDanger, contentColor = Color.White) {
                                    Text(contratacionesDirectas.size.toString())
                                }
                            }
                        },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable { mostrarModalDirectas = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Solicitudes Directas",
                            tint = ServifyBlueLight,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            if (!esVip) navController.navigate(Rutas.PlanesMembresia.ruta)
                            else navController.navigate(Rutas.Perfil.ruta)
                        },
                        color = colorFondoBoton,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = textoBoton,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorTextoBoton
                        )
                    }
                }
            )
        },
        containerColor = ServifyBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        ServifyPullToRefreshBox(
            isRefreshing = viewModel.isRefreshing,
            onRefresh = {
                viewModel.refrescarMuro()
                if (tienePermisoUbicacion) obtenerUbicacionGpsTecnico()
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp + imeBottomDp)
            ) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Button(
                            onClick = {
                                if (!tienePermisoUbicacion) {
                                    permissionLauncher.launch(
                                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                    )
                                } else {
                                    obtenerUbicacionGpsTecnico()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tienePermisoUbicacion) ServifyDarkNavy else ServifyDanger
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(
                                imageVector = if (tienePermisoUbicacion) Icons.Default.LocationOn else Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (tienePermisoUbicacion) textoUbicacion else "Activar Permiso GPS",
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                item {
                    TarjetaGananciasTecnico(
                        ganancias = viewModel.ganancias,
                        periodo = periodo,
                        totalResenasTecnico = viewModel.totalResenasTecnico,
                        onCambiarPeriodo = { periodo = it }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BotonAccesoRapido("Mi Agenda", Icons.Default.ViewAgenda, Modifier.weight(1f)) {
                            navController.navigate(Rutas.AgendaTecnico.ruta)
                        }

                        BotonAccesoRapido("Escanear QR", Icons.Default.QrCodeScanner, Modifier.weight(1f)) {
                            val options = ScanOptions().apply {
                                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                setPrompt("Escanea el código QR del cliente para confirmar el cierre")
                                setCameraId(0)
                                setBeepEnabled(true)
                                setBarcodeImageEnabled(false)
                                setOrientationLocked(false)
                            }
                            qrScanLauncher.launch(options)
                        }

                        BotonAccesoRapido("Reportes", Icons.Default.LocalOffer, Modifier.weight(1f)) {
                            navController.navigate(Rutas.ReportesSoporte.ruta)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Solicitudes Disponibles", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ServifyTextTitle)
                            Text("Nuevos trabajos en tu zona", fontSize = 12.sp, color = ServifyTextMuted)
                        }

                        FilterChip(
                            selected = false,
                            onClick = { navController.navigate(Rutas.MapaSolicitudes.ruta) },
                            label = { Text("Ver Mapa", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            leadingIcon = {
                                Icon(Icons.Default.LocationOn, "Ver Mapa", tint = ServifyBluePrimary, modifier = Modifier.size(14.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ServifyCianSoft,
                                labelColor = ServifyBluePrimary
                            ),
                            border = null,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = textoBusqueda,
                        onValueChange = { textoBusqueda = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(bringIntoViewRequester)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        delay(180)
                                        bringIntoViewRequester.bringIntoView()
                                    }
                                }
                            },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = {
                            Text(
                                text = "Buscar por título, descripción o categoría...",
                                fontSize = 13.sp,
                                color = ServifyTextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar solicitud",
                                tint = ServifyBluePrimary
                            )
                        },
                        trailingIcon = {
                            if (textoBusqueda.isNotEmpty()) {
                                IconButton(onClick = { textoBusqueda = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar búsqueda",
                                        tint = ServifyTextMuted
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ServifySurface,
                            unfocusedContainerColor = ServifySurface,
                            focusedTextColor = ServifyTextTitle,
                            unfocusedTextColor = ServifyTextTitle,
                            cursorColor = ServifyBluePrimary,
                            focusedBorderColor = ServifyBluePrimary,
                            unfocusedBorderColor = ServifyBorder.copy(alpha = 0.7f)
                        )
                    )
                }

                item {
                    val categoriasDinamicas = remember(viewModel.categorias, listaSolicitudes) {
                        val desdeApi = viewModel.categorias.map { it.nombre }
                        val desdeSolicitudes = listaSolicitudes
                            .mapNotNull { it.categoriaNombre.trim().takeIf { nom -> nom.isNotEmpty() } }

                        val combinadas = (desdeApi + desdeSolicitudes)
                            .distinctBy { it.lowercase(Locale.getDefault()) }

                        listOf("Todas") + combinadas
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        categoriasDinamicas.forEach { cat ->
                            val seleccionada = categoriaSeleccionada.equals(cat, ignoreCase = true)
                            FilterChip(
                                selected = seleccionada,
                                onClick = { categoriaSeleccionada = cat },
                                label = {
                                    Text(
                                        text = cat,
                                        fontSize = 12.sp,
                                        fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ServifySurface,
                                    selectedContainerColor = ServifyBluePrimary,
                                    labelColor = ServifyTextTitle,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = seleccionada,
                                    borderColor = ServifyBorder.copy(alpha = 0.7f),
                                    selectedBorderColor = ServifyBluePrimary
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                        }
                    }
                }

                if (viewModel.isLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ServifyBluePrimary)
                        }
                    }
                } else if (solicitudesFiltradas.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (textoBusqueda.isNotBlank()) {
                                    "No se encontraron solicitudes para \"${textoBusqueda.trim()}\""
                                } else {
                                    "No hay solicitudes disponibles en esta categoría"
                                },
                                color = ServifyTextMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    items(solicitudesFiltradas, key = { it.id }) { solicitud ->
                        TarjetaSolicitudMuro(
                            solicitud = solicitud,
                            onVerDetalle = { navController.navigate("detalle_averia/${solicitud.id}") },
                            onIgnorar = { viewModel.ignorar(solicitud.id) },
                            onPostular = {
                                val tituloCodificado = URLEncoder.encode(solicitud.titulo, "UTF-8")
                                val montoQuery = solicitud.presupuestoEstimado ?: 0.0
                                navController.navigate("enviar_propuesta/${solicitud.id}/$tituloCodificado?presupuesto=$montoQuery")
                            }
                        )
                    }
                }
            }
        }
    }

    if (mostrarModalDirectas) {
        AlertDialog(
            onDismissRequest = { mostrarModalDirectas = false },
            containerColor = ServifySurface,
            title = {
                Text("Contrataciones Directas Recibidas ✉️", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ServifyTextTitle)
            },
            text = {
                if (contratacionesDirectas.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("No tienes solicitudes directas pendientes.", fontSize = 13.sp, color = ServifyTextMuted)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                    ) {
                        items(contratacionesDirectas, key = { it.id }) { item ->
                            ItemContratacionDirecta(
                                contratacion = item,
                                onAceptar = { montoPropuesto ->
                                    viewModel.responderContratacion(
                                        idContratacion = item.id,
                                        estado = "aceptado",
                                        montoPropuesto = montoPropuesto
                                    )
                                },
                                onRechazar = { motivoRechazoTexto = ""; contratacionARechazar = item },
                                onEliminar = { motivoRechazoTexto = ""; contratacionARechazar = item },
                                onIrAlChat = {
                                    val convId = item.conversacion_id ?: 0
                                    if (convId > 0) {
                                        mostrarModalDirectas = false
                                        navController.navigate("chat/$convId")
                                    } else {
                                        viewModel.cargarSolicitudes()
                                        Toast.makeText(
                                            context,
                                            "Actualizando chat, intenta de nuevo en un segundo",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarModalDirectas = false }) {
                    Text("Cerrar", color = ServifyBlueLight, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    contratacionARechazar?.let { seleccionada ->
        AlertDialog(
            onDismissRequest = { contratacionARechazar = null },
            containerColor = ServifySurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text("Rechazar solicitud directa", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = ServifyTextTitle)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Indícale a ${seleccionada.cliente_nombre} el motivo por el cual no puedes tomar este trabajo:",
                        fontSize = 13.sp,
                        color = ServifyTextMuted,
                        lineHeight = 18.sp
                    )
                    OutlinedTextField(
                        value = motivoRechazoTexto,
                        onValueChange = { motivoRechazoTexto = it },
                        placeholder = { Text("Ej. No tengo disponibilidad esta semana...", fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val motivoLimpio = motivoRechazoTexto.trim()
                        if (motivoLimpio.isEmpty()) {
                            Toast.makeText(context, "Por favor escribe el motivo", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.responderContratacion(seleccionada.id, "rechazado", motivoLimpio)
                            contratacionARechazar = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ServifyDanger)
                ) {
                    Text("Confirmar rechazo", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { contratacionARechazar = null }) {
                    Text("Cancelar", color = ServifyTextMuted)
                }
            }
        )
    }
}