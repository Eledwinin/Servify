package com.example.servify.ui.modulos.modulos_compartidos.messages

import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.servify.data.PresenciaManager
import com.example.servify.data.SessionManager
import com.example.servify.data.api.RetrofitClient
import com.example.servify.data.model.Mensaje
import com.example.servify.data.model.MiPostulacion
import com.example.servify.data.model.MiSolicitud
import com.example.servify.data.model.PerfilCliente
import com.example.servify.data.model.ProfesionalPerfil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class ChatViewModel : ViewModel() {
    val mensajes = mutableStateListOf<Mensaje>()
    var activa by mutableStateOf(true)
    var isLoading by mutableStateOf(false)
    var mensajeError by mutableStateOf<String?>(null)
    var miId by mutableStateOf(0)
        private set
    var otroId by mutableStateOf(0)
        private set
    var otroEstaEnLinea by mutableStateOf(false)
        private set
    var acuerdoCerrado by mutableStateOf(false)
        private set
    var trabajoCompletadoEsperandoQr by mutableStateOf(false)
        private set
    var trabajoTerminado by mutableStateOf(false)
        private set
    var verificandoEstadoQr by mutableStateOf(false)
        private set
    var fotoOtro by mutableStateOf<String?>(null)
    var llamadaEntrante by mutableStateOf<Pair<Int, Boolean>?>(null)

    var cargandoPerfil by mutableStateOf(false)
        private set
    var errorPerfil by mutableStateOf<String?>(null)
        private set
    var perfilClienteOtro by mutableStateOf<PerfilCliente?>(null)
        private set
    var perfilProfesionalOtro by mutableStateOf<ProfesionalPerfil?>(null)
        private set

    private var socket: ChatSocket? = null
    private var conversacionId = 0

    init {
        viewModelScope.launch {
            PresenciaManager.estadosUsuarios.collect { estados ->
                if (otroId > 0 && estados.containsKey(otroId)) {
                    otroEstaEnLinea = estados[otroId] == true
                }
            }
        }
    }

    fun iniciar(id: Int, idOtroUsuario: Int = 0) {
        if (id <= 0) {
            mensajeError = "No se encontró la conversación"
            return
        }
        if (idOtroUsuario > 0) {
            otroId = idOtroUsuario
            otroEstaEnLinea = PresenciaManager.estaEnLinea(idOtroUsuario)
        }
        if (conversacionId == id) return
        conversacionId = id
        val token = SessionManager.token ?: return

        viewModelScope.launch {
            miId = withContext(Dispatchers.Default) { idDesdeToken(token) }
            isLoading = true
            sincronizar()
            isLoading = false
        }

        val s = ChatSocket(token)
        s.onConectado = {
            s.unirse(id) { ok ->
                if (ok) viewModelScope.launch { sincronizar() }
            }
        }
        s.onMensaje = { m ->
            viewModelScope.launch {
                agregar(m)
                if (esMensajeDeQrOCompletado(m)) {
                    trabajoCompletadoEsperandoQr = activa && !trabajoTerminado
                }
                if (m.emisorId != miId) {
                    if (m.emisorId > 0) {
                        otroId = m.emisorId
                        otroEstaEnLinea = true
                        PresenciaManager.registrarActividad(m.emisorId)
                    }
                    marcarLeidos()
                }
            }
        }
        s.onOfertaActualizada = { mensajeId, nuevoEstado ->
            viewModelScope.launch {
                val index = mensajes.indexOfFirst { it.id == mensajeId }
                if (index != -1) {
                    val actual = mensajes[index]
                    mensajes[index] = actual.copy(estadoOferta = nuevoEstado)
                    if (actual.emisorId != miId && actual.emisorId > 0) {
                        otroId = actual.emisorId
                        otroEstaEnLinea = true
                        PresenciaManager.registrarActividad(actual.emisorId)
                    }
                }
                acuerdoCerrado = when {
                    nuevoEstado.equals("aceptada", ignoreCase = true) -> true
                    nuevoEstado.equals("rechazada", ignoreCase = true) ->
                        mensajes.any { it.estadoOferta.equals("aceptada", ignoreCase = true) }
                    else -> acuerdoCerrado
                }
            }
        }
        s.onLlamadaEntrante = { convId, esVideo ->
            if (convId == conversacionId) {
                viewModelScope.launch {
                    otroEstaEnLinea = true
                    if (otroId > 0) {
                        PresenciaManager.registrarActividad(otroId)
                    }
                    llamadaEntrante = Pair(convId, esVideo)
                }
            }
        }
        s.onPresenciaCambio = { usuarioId, enLinea ->
            if (usuarioId == otroId || otroId == 0) {
                if (otroId == 0 && usuarioId > 0) otroId = usuarioId
                viewModelScope.launch {
                    otroEstaEnLinea = enLinea
                }
            }
        }
        s.onConversacionCancelada = {
            viewModelScope.launch {
                activa = false
                acuerdoCerrado = false
                trabajoCompletadoEsperandoQr = false
                trabajoTerminado = false
                verificandoEstadoQr = false
            }
        }

        s.conectar()
        socket = s
    }

    fun cancelarAcuerdo() {
        if (trabajoTerminado) {
            mensajeError = "El trabajo ya fue completado"
            return
        }
        if (trabajoCompletadoEsperandoQr) {
            mensajeError = "El trabajo ya fue completado y está esperando escaneo de QR"
            return
        }
        val token = SessionManager.token ?: return
        viewModelScope.launch {
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.cancelarAcuerdoChat("Bearer $token", conversacionId)
                }
                if (res.isSuccessful) {
                    activa = false
                    acuerdoCerrado = false
                    trabajoCompletadoEsperandoQr = false
                    trabajoTerminado = false
                } else {
                    mensajeError = "No se pudo cancelar el acuerdo (${res.code()})"
                }
            } catch (_: Exception) {
                mensajeError = "Error de conexión"
            }
        }
    }

    fun vaciar() {
        val token = SessionManager.token ?: return
        viewModelScope.launch {
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.vaciarChat("Bearer $token", conversacionId)
                }
                if (res.isSuccessful) {
                    mensajes.clear()
                } else {
                    mensajeError = "No se pudo vaciar el chat (${res.code()})"
                }
            } catch (_: Exception) {
                mensajeError = "Error de conexión"
            }
        }
    }

    fun eliminar(onListo: () -> Unit) {
        val token = SessionManager.token ?: return
        viewModelScope.launch {
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.eliminarChat("Bearer $token", conversacionId)
                }
                if (res.isSuccessful) {
                    onListo()
                } else {
                    mensajeError = "No se pudo eliminar el chat (${res.code()})"
                }
            } catch (_: Exception) {
                mensajeError = "Error de conexión"
            }
        }
    }

    private suspend fun sincronizar() {
        val token = SessionManager.token ?: return
        try {
            val ultimo = mensajes.lastOrNull()?.id
            val (body, ok, code) = withContext(Dispatchers.IO) {
                val res = RetrofitClient.instance.obtenerMensajes("Bearer $token", conversacionId, ultimo)
                if (res.isSuccessful) {
                    Triple(res.body(), true, res.code())
                } else {
                    Triple(null, false, res.code())
                }
            }
            if (ok && body != null) {
                activa = body.activa
                if (!trabajoTerminado && !trabajoCompletadoEsperandoQr) {
                    verificandoEstadoQr = true
                }
                val hayAceptadaLocal = mensajes.any { it.estadoOferta.equals("aceptada", ignoreCase = true) }
                acuerdoCerrado = if (!body.activa || trabajoTerminado) false else (body.acuerdoCerrado || hayAceptadaLocal)
                body.mensajes.forEach { agregar(it) }

                val ultimoMensajeOtro = mensajes.lastOrNull { it.emisorId != miId && it.emisorId > 0 }
                if (ultimoMensajeOtro != null) {
                    if (otroId == 0) otroId = ultimoMensajeOtro.emisorId
                    otroEstaEnLinea = PresenciaManager.estaEnLinea(otroId, ultimoMensajeOtro.enviadoEn)
                }
                if (otroId <= 0) {
                    resolverOtroIdDesdeConversaciones(token)
                }
                verificarEstadoQrDeSolicitud(token)
                marcarLeidos()
            } else {
                verificandoEstadoQr = false
                mensajeError = "Error $code al cargar el chat"
            }
        } catch (e: Exception) {
            verificandoEstadoQr = false
            mensajeError = "Error de conexión: ${e.message}"
        }
    }

    private suspend fun verificarEstadoQrDeSolicitud(token: String) {
        verificandoEstadoQr = true
        try {
            trabajoCompletadoEsperandoQr = false
            trabajoTerminado = false

            val bearer = "Bearer $token"

            // 1. Agenda del técnico
            try {
                val resAgenda = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.obtenerAgendaTecnico(bearer)
                }
                if (resAgenda.isSuccessful) {
                    val itemAgenda = resAgenda.body()?.firstOrNull { it.conversacion_id == conversacionId }
                    if (itemAgenda != null) {
                        if (esEstadoCompletado(itemAgenda.estado_solicitud)) {
                            trabajoTerminado = true
                            acuerdoCerrado = false
                            return
                        }
                        if (activa && esEstadoEsperandoQr(itemAgenda.estado_solicitud)) {
                            trabajoCompletadoEsperandoQr = true
                            return
                        }
                    }
                }
            } catch (_: Exception) { }

            // 2. Postulaciones del técnico
            try {
                val resPost = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.obtenerMisPostulaciones(bearer)
                }
                if (resPost.isSuccessful) {
                    val postulaciones: List<MiPostulacion> = resPost.body().orEmpty()
                    val matchTerminado = postulaciones.any { post ->
                        post.conversacionId == conversacionId &&
                                (esEstadoCompletado(post.estadoSolicitud) || esEstadoCompletado(post.estado))
                    }
                    if (matchTerminado) {
                        trabajoTerminado = true
                        acuerdoCerrado = false
                        return
                    }
                    if (activa) {
                        val matchPost = postulaciones.any { post ->
                            post.conversacionId == conversacionId &&
                                    (esEstadoEsperandoQr(post.estadoSolicitud) || esEstadoEsperandoQr(post.estado))
                        }
                        if (matchPost) {
                            trabajoCompletadoEsperandoQr = true
                            return
                        }
                    }
                }
            } catch (_: Exception) { }

            // 3. Solicitudes del cliente
            try {
                val resSol = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.obtenerMisSolicitudes(bearer)
                }
                if (resSol.isSuccessful) {
                    val solicitudes: List<MiSolicitud> = resSol.body().orEmpty()
                    val matchSolTerminada = solicitudes.any { sol ->
                        sol.conversacionId == conversacionId && esEstadoCompletado(sol.estado)
                    }
                    if (matchSolTerminada) {
                        trabajoTerminado = true
                        acuerdoCerrado = false
                        return
                    }
                    if (activa) {
                        val matchDirecto = solicitudes.any { sol ->
                            sol.conversacionId == conversacionId && esEstadoEsperandoQr(sol.estado)
                        }
                        if (matchDirecto) {
                            trabajoCompletadoEsperandoQr = true
                            return
                        }
                        val matchPorTecnico = solicitudes.any { sol ->
                            esEstadoEsperandoQr(sol.estado) &&
                                    (sol.conversacionId == null || sol.conversacionId == conversacionId) &&
                                    (otroId <= 0 || sol.tecnicoId == null || sol.tecnicoId == otroId)
                        }
                        if (matchPorTecnico) {
                            trabajoCompletadoEsperandoQr = true
                            return
                        }
                    }
                }
            } catch (_: Exception) { }

            if (activa && mensajes.any { esMensajeDeQrOCompletado(it) }) {
                trabajoCompletadoEsperandoQr = true
            }
        } finally {
            verificandoEstadoQr = false
        }
    }

    private fun esEstadoCompletado(estado: String?): Boolean {
        if (estado.isNullOrBlank()) return false
        val norm = estado.trim().uppercase()
        return norm == "COMPLETADO" || norm == "COMPLETADA" || norm.contains("COMPLETAD")
    }

    private fun esMensajeDeQrOCompletado(m: Mensaje): Boolean {
        val esSistema = m.tipo.equals("sistema", ignoreCase = true) || m.tipo.equals("evento", ignoreCase = true)
        return esSistema && (
                m.contenido.contains("esperando", ignoreCase = true) && m.contenido.contains("qr", ignoreCase = true) ||
                        m.contenido.contains("escanear el qr", ignoreCase = true) ||
                        m.contenido.contains("escaneo de qr", ignoreCase = true) ||
                        m.contenido.contains("por validar", ignoreCase = true)
                )
    }

    private fun esEstadoEsperandoQr(estado: String?): Boolean {
        if (estado.isNullOrBlank()) return false
        val norm = estado.trim().uppercase()
        if (
            norm.contains("CANCEL") ||
            norm.contains("COMPLET") ||
            norm.contains("EN_PROCESO") ||
            norm.contains("EN PROCESO") ||
            norm.contains("PENDIENTE") ||
            norm.contains("ABIERTA") ||
            norm.contains("DISPONIBLE")
        ) {
            return false
        }
        return norm.contains("ESPERANDO") ||
                norm.contains("ESCANEO") ||
                norm.contains("POR_VALIDAR") ||
                norm.contains("VALIDAR_QR") ||
                norm.contains("POR_ESCANEAR") ||
                norm.contains("QR")
    }

    private suspend fun resolverOtroIdDesdeConversaciones(token: String) {
        try {
            val res = withContext(Dispatchers.IO) {
                RetrofitClient.instance.obtenerConversaciones("Bearer $token")
            }
            if (res.isSuccessful) {
                val conv = res.body()?.firstOrNull { it.id == conversacionId }
                if (conv != null) {
                    if (conv.otroId > 0) {
                        otroId = conv.otroId
                        otroEstaEnLinea = PresenciaManager.estaEnLinea(otroId)
                    }
                    if (!conv.otroFoto.isNullOrBlank()) {
                        fotoOtro = conv.otroFoto
                    }
                }
            }
        } catch (_: Exception) { }
    }

    fun cargarPerfilOtro(usuarioId: Int) {
        val token = SessionManager.token ?: return
        viewModelScope.launch {
            cargandoPerfil = true
            errorPerfil = null
            perfilClienteOtro = null
            perfilProfesionalOtro = null

            var idObjetivo = if (usuarioId > 0) usuarioId else otroId
            if (idObjetivo <= 0) {
                idObjetivo = mensajes.lastOrNull { it.emisorId != miId && it.emisorId > 0 }?.emisorId ?: 0
            }
            if (idObjetivo <= 0) {
                resolverOtroIdDesdeConversaciones(token)
                idObjetivo = otroId
            }

            if (idObjetivo <= 0) {
                errorPerfil = "No se pudo identificar al usuario"
                cargandoPerfil = false
                return@launch
            }

            otroId = idObjetivo

            try {
                val resCliente = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.getPerfilCliente("Bearer $token", idObjetivo)
                }
                if (resCliente.isSuccessful && resCliente.body() != null) {
                    perfilClienteOtro = resCliente.body()
                } else {
                    val resProf = withContext(Dispatchers.IO) {
                        RetrofitClient.instance.getPerfilProfesional(idObjetivo.toString())
                    }
                    if (resProf.isSuccessful && resProf.body() != null) {
                        perfilProfesionalOtro = resProf.body()
                    } else {
                        errorPerfil = "No se pudo cargar la información del perfil"
                    }
                }
            } catch (e: Exception) {
                errorPerfil = "Error de conexión: ${e.message}"
            } finally {
                cargandoPerfil = false
            }
        }
    }

    private suspend fun marcarLeidos() {
        val token = SessionManager.token ?: return
        try {
            withContext(Dispatchers.IO) {
                RetrofitClient.instance.marcarLeidos("Bearer $token", conversacionId)
            }
        } catch (_: Exception) { }
    }

    private fun agregar(m: Mensaje) {
        if (mensajes.none { it.id == m.id }) mensajes.add(m)
    }

    fun enviar(texto: String) {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return
        socket?.enviar(conversacionId, limpio) { ok, error ->
            if (!ok) viewModelScope.launch { mensajeError = error ?: "No se pudo enviar" }
        } ?: run { mensajeError = "Sin conexión con el chat" }
    }

    private fun idDesdeToken(token: String): Int = try {
        val payload = token.split(".")[1]
        val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
        JSONObject(json).optInt("id")
    } catch (_: Exception) { 0 }

    override fun onCleared() {
        socket?.desconectar()
        super.onCleared()
    }

    fun enviarOferta(monto: Double) {
        if (monto <= 0) {
            mensajeError = "Ingresa un monto válido"
            return
        }
        for (i in mensajes.indices) {
            val m = mensajes[i]
            if (m.emisorId == miId && (m.tipo == "oferta" || m.monto != null && m.monto > 0.0) && m.estadoOferta.equals("pendiente", ignoreCase = true)) {
                mensajes[i] = m.copy(estadoOferta = "cancelada")
            }
        }
        socket?.enviarOferta(conversacionId, monto)
    }

    fun responderOferta(mensajeId: Int, accion: String) {
        socket?.responderOferta(mensajeId, conversacionId, accion)
    }

    fun limpiarLlamadaEntrante() {
        llamadaEntrante = null
    }
}