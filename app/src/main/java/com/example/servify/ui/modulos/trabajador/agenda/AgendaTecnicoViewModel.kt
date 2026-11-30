package com.example.servify.ui.modulos.trabajador.agenda

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.servify.data.SessionManager
import com.example.servify.data.api.AgendaItemResponse
import com.example.servify.data.api.RetrofitClient
import com.example.servify.data.model.CancelarSolicitudRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AgendaTecnicoViewModel : ViewModel() {
    var itemsAgenda by mutableStateOf<List<AgendaItemResponse>>(emptyList())
        private set

    var cargando by mutableStateOf(false)
        private set

    var isRefreshing by mutableStateOf(false)
        private set

    var cancelando by mutableStateOf(false)
        private set

    var mensajeFeedback by mutableStateOf<String?>(null)
        private set

    var errorMensaje by mutableStateOf<String?>(null)
        private set

    init {
        cargarAgenda()
    }

    fun limpiarFeedback() {
        mensajeFeedback = null
    }

    fun cargarAgenda() {
        val token = SessionManager.token
        if (token.isNullOrBlank()) {
            errorMensaje = "Sesión no válida"
            return
        }

        viewModelScope.launch {
            cargando = true
            errorMensaje = null
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.obtenerAgendaTecnico("Bearer $token")
                }
                if (res.isSuccessful) {
                    itemsAgenda = res.body().orEmpty()
                } else {
                    errorMensaje = "No se pudo cargar la agenda (${res.code()})"
                }
            } catch (e: Exception) {
                errorMensaje = "Error de conexión: ${e.localizedMessage ?: "Intenta de nuevo"}"
            } finally {
                cargando = false
            }
        }
    }

    fun refrescarAgenda() {
        if (isRefreshing) return
        val token = SessionManager.token
        if (token.isNullOrBlank()) return

        viewModelScope.launch {
            isRefreshing = true
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.obtenerAgendaTecnico("Bearer $token")
                }
                if (res.isSuccessful) {
                    itemsAgenda = res.body().orEmpty()
                }
            } catch (_: Exception) {
            } finally {
                isRefreshing = false
            }
        }
    }

    fun cancelarAcuerdoPorEmergencia(postulacionId: Int, motivo: String, onSuccess: () -> Unit) {
        val token = SessionManager.token ?: return
        if (motivo.isBlank()) {
            mensajeFeedback = "Debes escribir el motivo por el cual no puedes realizar el servicio"
            return
        }

        viewModelScope.launch {
            cancelando = true
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.cancelarPostulacionTecnico(
                        token = "Bearer $token",
                        id = postulacionId,
                        body = CancelarSolicitudRequest(motivo = motivo.trim())
                    )
                }
                if (res.isSuccessful) {
                    mensajeFeedback = res.body()?.mensaje ?: "Acuerdo cancelado y reportado"
                    cargarAgenda()
                    onSuccess()
                } else {
                    mensajeFeedback = "No se pudo cancelar (${res.code()})"
                }
            } catch (e: Exception) {
                mensajeFeedback = "Error de red: ${e.localizedMessage ?: "Intenta de nuevo"}"
            } finally {
                cancelando = false
            }
        }
    }
}