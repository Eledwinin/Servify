package com.example.servify.ui.modulos.modulos_compartidos.actividad

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.servify.data.SessionManager
import com.example.servify.data.api.RetrofitClient
import com.example.servify.data.model.CancelarSolicitudRequest
import com.example.servify.data.model.MiPostulacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ActividadViewModel : ViewModel() {
    var postulaciones by mutableStateOf<List<MiPostulacion>>(emptyList())
    var isLoading by mutableStateOf(false)
    var isRefreshing by mutableStateOf(false)
        private set
    var cancelando by mutableStateOf(false)
        private set
    var mensajeError by mutableStateOf<String?>(null)
    var mensajeExito by mutableStateOf<String?>(null)

    fun cargarPostulaciones(context: Context? = null) {
        val token = SessionManager.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val (lista, err, code) = withContext(Dispatchers.IO) {
                    val res = RetrofitClient.instance.obtenerMisPostulaciones("Bearer $token")
                    if (res.isSuccessful) {
                        Triple(res.body() ?: emptyList(), null, res.code())
                    } else {
                        val e = res.errorBody()?.string()
                        Triple(emptyList<MiPostulacion>(), e, res.code())
                    }
                }
                if (err == null) {
                    postulaciones = lista
                } else {
                    Log.e("ACTIVIDAD", "Código $code - $err")
                    mensajeError = "Error $code al cargar tus postulaciones"
                }
            } catch (e: Exception) {
                mensajeError = "Error de conexión: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    fun refrescarPostulaciones(context: Context? = null) {
        if (isRefreshing) return
        val token = SessionManager.token ?: return
        viewModelScope.launch {
            isRefreshing = true
            try {
                val (lista, err, code) = withContext(Dispatchers.IO) {
                    val res = RetrofitClient.instance.obtenerMisPostulaciones("Bearer $token")
                    if (res.isSuccessful) {
                        Triple(res.body() ?: emptyList(), null, res.code())
                    } else {
                        val e = res.errorBody()?.string()
                        Triple(emptyList<MiPostulacion>(), e, res.code())
                    }
                }
                if (err == null) {
                    postulaciones = lista
                } else {
                    Log.e("ACTIVIDAD", "Error refrescando postulaciones $code - $err")
                }
            } catch (e: Exception) {
                Log.e("ACTIVIDAD", "Error refrescando: ${e.message}")
            } finally {
                isRefreshing = false
            }
        }
    }

    fun cancelarPostulacionOAcuerdo(
        postulacion: MiPostulacion,
        motivo: String,
        onSuccess: () -> Unit
    ) {
        val token = SessionManager.token ?: return
        val esAceptada = postulacion.estado.equals("aceptada", ignoreCase = true)
        if (esAceptada && motivo.isBlank()) {
            mensajeError = "Debes explicar el motivo por el cual ya no puedes realizar el servicio"
            return
        }

        viewModelScope.launch {
            cancelando = true
            try {
                val (ok, msg, code) = withContext(Dispatchers.IO) {
                    val res = RetrofitClient.instance.cancelarPostulacionTecnico(
                        token = "Bearer $token",
                        id = postulacion.id,
                        body = CancelarSolicitudRequest(motivo = motivo.trim())
                    )
                    if (res.isSuccessful) {
                        Triple(true, res.body()?.mensaje ?: "Cancelado correctamente", res.code())
                    } else {
                        Triple(false, res.errorBody()?.string(), res.code())
                    }
                }
                if (ok) {
                    mensajeExito = msg
                    cargarPostulaciones()
                    onSuccess()
                } else {
                    mensajeError = "No se pudo cancelar ($code)"
                }
            } catch (e: Exception) {
                mensajeError = "Error de red: ${e.localizedMessage ?: "Intenta de nuevo"}"
            } finally {
                cancelando = false
            }
        }
    }
}