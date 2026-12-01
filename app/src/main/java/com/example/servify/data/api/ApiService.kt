package com.example.servify.data.api

import com.example.servify.data.model.AceptarRespuesta
import com.example.servify.data.model.ActualizarPerfilRequest
import com.example.servify.data.model.ActualizarUbicacionRequest
import com.example.servify.data.model.AdminSolicitudesResponse
import com.example.servify.data.model.AdminUsuariosResponse
import com.example.servify.data.model.AuthResponse
import com.example.servify.data.model.CambiarPasswordRequest
import com.example.servify.data.model.CambiarRolRequest
import com.example.servify.data.model.CancelarSolicitudRequest
import com.example.servify.data.model.Categoria
import com.example.servify.data.model.ContratacionDirectaRequest
import com.example.servify.data.model.ContratacionDirectaResponse
import com.example.servify.data.model.ConversacionItem
import com.example.servify.data.model.CrearPaymentSheetRequest
import com.example.servify.data.model.CrearPostulacionRequest
import com.example.servify.data.model.CrearSolicitudRequest
import com.example.servify.data.model.CrearSolicitudRespuesta
import com.example.servify.data.model.DashboardStatsResponse
import com.example.servify.data.model.DetalleSolicitud
import com.example.servify.data.model.FotoPerfilRespuesta
import com.example.servify.data.model.GananciasResumen
import com.example.servify.data.model.GenericResponse
import com.example.servify.data.model.IniciarCierreRequest
import com.example.servify.data.model.IniciarCierreResponse
import com.example.servify.data.model.LlamadaItem
import com.example.servify.data.model.LoginRequest
import com.example.servify.data.model.LoginResponse
import com.example.servify.data.model.MensajeResponse
import com.example.servify.data.model.MensajesRespuesta
import com.example.servify.data.model.MiPostulacion
import com.example.servify.data.model.MiResenaRespuesta
import com.example.servify.data.model.MiSolicitud
import com.example.servify.data.model.PaymentSheetResponse
import com.example.servify.data.model.PerfilCliente
import com.example.servify.data.model.ProfesionalPerfil
import com.example.servify.data.model.PropuestaItem
import com.example.servify.data.model.RegisterRequest
import com.example.servify.data.model.Resena
import com.example.servify.data.model.ResenaRequest
import com.example.servify.data.model.ResponderContratacionRequest
import com.example.servify.data.model.RespuestaVipDto
import com.example.servify.data.model.SolicitarRecuperacionRequest
import com.example.servify.data.model.SolicitudItemTecnico
import com.example.servify.data.model.SolicitudVipDto
import com.example.servify.data.model.TokenLlamadaRespuesta
import com.example.servify.data.model.UsuarioModel
import com.example.servify.data.model.ValidarQrRequest
import com.example.servify.data.model.ValidarQrResponse
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET("api/categories")
    suspend fun getCategories(): Response<List<Categoria>>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/auth/register")
    suspend fun registrarUsuario(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("api/auth/solicitar-recuperacion")
    suspend fun solicitarRecuperacion(@Body request: SolicitarRecuperacionRequest): Response<MensajeResponse>

    @POST("api/auth/cambiar-password")
    suspend fun cambiarPassword(@Body request: CambiarPasswordRequest): Response<MensajeResponse>

    @POST("api/auth/verificar-codigo")
    suspend fun verificarCodigoOtp(@Body request: CambiarPasswordRequest): Response<MensajeResponse>

    @GET("api/users/perfil")
    suspend fun getPerfil(@Header("Authorization") token: String): Response<UsuarioModel>

    @PUT("api/users/perfil")
    suspend fun actualizarPerfil(
        @Header("Authorization") token: String,
        @Body request: ActualizarPerfilRequest
    ): Response<MensajeResponse>

    @PUT("api/users/perfil/ubicacion")
    suspend fun actualizarUbicacion(
        @Header("Authorization") token: String,
        @Body request: ActualizarUbicacionRequest
    ): Response<MensajeResponse>

    @GET("api/users/{id}")
    suspend fun getPerfilProfesional(@Path("id") id: String): Response<ProfesionalPerfil>

    @GET("api/chat/llamadas")
    suspend fun obtenerLlamadas(@Header("Authorization") token: String): Response<List<LlamadaItem>>

    @GET("api/users/profesionales")
    suspend fun getProfesionales(): Response<List<ProfesionalPerfil>>

    @PUT("api/users/{id}/vip")
    suspend fun actualizarEstadoVip(
        @Path("id") idUsuario: Int,
        @Body body: SolicitudVipDto
    ): Response<RespuestaVipDto>

    // MEMBRESÍAS Y PLANES
    @POST("api/users/membresia/suscribir")
    suspend fun suscribirsePlan(
        @Header("Authorization") token: String,
        @Body request: SuscripcionRequest
    ): Response<SuscripcionResponse>

    @POST("api/users/membresia/cancelar")
    suspend fun cancelarPlan(@Header("Authorization") token: String): Response<MensajeResponse>

    // ELIMINACIÓN DE CUENTA
    @DELETE("api/users/perfil/eliminar")
    suspend fun eliminarCuenta(@Header("Authorization") token: String): Response<MensajeResponse>

    // PORTAFOLIO DE TRABAJOS
    @GET("api/users/portafolio")
    suspend fun obtenerPortafolio(@Header("Authorization") token: String): Response<List<FotoPortafolioResponse>>

    @GET("api/users/portafolio/{tecnicoId}")
    suspend fun obtenerPortafolioTecnico(
        @Header("Authorization") token: String,
        @Path("tecnicoId") tecnicoId: Int
    ): Response<List<FotoPortafolioResponse>>

    @GET("api/users/{tecnicoId}/portafolio")
    suspend fun obtenerPortafolioTecnicoAlt(
        @Header("Authorization") token: String,
        @Path("tecnicoId") tecnicoId: Int
    ): Response<List<FotoPortafolioResponse>>

    @Multipart
    @POST("api/users/portafolio")
    suspend fun subirFotoPortafolio(
        @Header("Authorization") token: String,
        @Part foto: MultipartBody.Part
    ): Response<SubirFotoResponse>

    @DELETE("api/users/portafolio/{fotoId}")
    suspend fun eliminarFotoPortafolio(
        @Header("Authorization") token: String,
        @Path("fotoId") fotoId: Int
    ): Response<MensajeResponse>

    @GET("api/users/resenas")
    suspend fun obtenerResenasUsuario(@Header("Authorization") token: String): Response<List<Resena>>

    // Solicitudes
    @POST("api/solicitudes")
    suspend fun crearSolicitud(
        @Header("Authorization") token: String,
        @Body request: CrearSolicitudRequest
    ): Response<CrearSolicitudRespuesta>

    @Multipart
    @POST("api/solicitudes/{id}/fotos")
    suspend fun subirFotos(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Part fotos: List<MultipartBody.Part>
    ): Response<MensajeResponse>

    @GET("api/solicitudes")
    suspend fun obtenerSolicitudes(
        @Header("Authorization") token: String,
        @Query("lat") lat: Double?,
        @Query("lng") lng: Double?
    ): Response<List<SolicitudItemTecnico>>

    @GET("api/solicitudes/mias")
    suspend fun obtenerMisSolicitudes(@Header("Authorization") token: String): Response<List<MiSolicitud>>

    @GET("api/solicitudes/{id}")
    suspend fun obtenerDetalleSolicitud(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<DetalleSolicitud>

    @PUT("api/solicitudes/{id}/cancelar")
    suspend fun cancelarSolicitudCliente(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: CancelarSolicitudRequest
    ): Response<MensajeResponse>

    // PAGOS CON STRIPE
    @POST("api/pagos/crear-payment-sheet")
    suspend fun crearPaymentSheet(
        @Header("Authorization") token: String,
        @Body request: CrearPaymentSheetRequest
    ): Response<PaymentSheetResponse>

    // CIERRE DE SERVICIO, QR Y RESEÑAS
    @POST("api/solicitudes/{id}/iniciar-cierre")
    suspend fun iniciarCierre(
        @Header("Authorization") token: String,
        @Path("id") solicitudId: Int,
        @Body request: IniciarCierreRequest
    ): Response<IniciarCierreResponse>

    @POST("api/solicitudes/validar-qr")
    suspend fun validarQr(
        @Header("Authorization") token: String,
        @Body request: ValidarQrRequest
    ): Response<ValidarQrResponse>

    @POST("api/solicitudes/resenas")
    suspend fun crearResena(
        @Header("Authorization") token: String,
        @Body request: ResenaRequest
    ): Response<GenericResponse>

    // CONTRATACIÓN DIRECTA
    @POST("api/solicitudes/directas")
    suspend fun crearContratacionDirecta(
        @Header("Authorization") token: String,
        @Body request: ContratacionDirectaRequest
    ): Response<MensajeResponse>

    @GET("api/solicitudes/directas/tecnico")
    suspend fun obtenerContratacionesTecnico(
        @Header("Authorization") token: String
    ): Response<List<ContratacionDirectaResponse>>

    @PATCH("api/solicitudes/directas/{id}/estado")
    suspend fun responderContratacionDirecta(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: ResponderContratacionRequest
    ): Response<MensajeResponse>

    // Postulaciones
    @POST("api/postulaciones")
    suspend fun crearPostulacion(
        @Header("Authorization") token: String,
        @Body request: CrearPostulacionRequest
    ): Response<MensajeResponse>

    @GET("api/postulaciones/mias")
    suspend fun obtenerMisPostulaciones(@Header("Authorization") token: String): Response<List<MiPostulacion>>

    @GET("api/postulaciones/agenda")
    suspend fun obtenerAgendaTecnico(
        @Header("Authorization") token: String
    ): Response<List<AgendaItemResponse>>

    @GET("api/postulaciones/solicitud/{id}")
    suspend fun obtenerPropuestas(
        @Header("Authorization") token: String,
        @Path("id") solicitudId: Int
    ): Response<List<PropuestaItem>>

    @PUT("api/postulaciones/{id}/aceptar")
    suspend fun aceptarPropuesta(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<AceptarRespuesta>

    @PUT("api/postulaciones/{id}/rechazar")
    suspend fun rechazarPropuesta(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>

    @PUT("api/postulaciones/{id}/cancelar-acuerdo")
    suspend fun cancelarAcuerdo(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>

    // Cancelación del técnico (propuesta pendiente o acuerdo aceptado con motivo)
    @PUT("api/postulaciones/{id}/cancelar-tecnico")
    suspend fun cancelarPostulacionTecnico(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: CancelarSolicitudRequest
    ): Response<MensajeResponse>

    // ==========================================
    // REPORTES BIDIRECCIONALES (Usuario <-> Admin)
    // ==========================================

    @POST("api/reportes")
    suspend fun crearReporteUsuario(
        @Header("Authorization") token: String,
        @Body body: CrearReporteRequest
    ): Response<MensajeResponse>

    @GET("api/reportes/mios")
    suspend fun obtenerMisReportes(
        @Header("Authorization") token: String
    ): Response<List<ReporteSoporteItem>>

    @POST("api/reportes/{id}/responder")
    suspend fun responderReporte(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: ResponderReporteRequest
    ): Response<MensajeResponse>

    // Chat / Mensajes
    @GET("api/chat/conversaciones")
    suspend fun obtenerConversaciones(
        @Header("Authorization") token: String
    ): Response<List<ConversacionItem>>

    @GET("api/chat/conversaciones/{id}/mensajes")
    suspend fun obtenerMensajes(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Query("despues_de") despuesDe: Int?
    ): Response<MensajesRespuesta>

    @PUT("api/chat/conversaciones/{id}/leidos")
    suspend fun marcarLeidos(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>

    @GET("api/users/{id}/perfil-cliente")
    suspend fun getPerfilCliente(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<PerfilCliente>

    @DELETE("api/postulaciones/{id}")
    suspend fun cancelarPostulacion(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>

    @GET("api/solicitudes/ganancias")
    suspend fun obtenerGanancias(
        @Header("Authorization") token: String
    ): Response<GananciasResumen>

    @POST("api/solicitudes/{id}/ignorar")
    suspend fun ignorarSolicitud(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>

    // MÓDULO ADMINISTRADOR
    @GET("api/admin/dashboard")
    suspend fun getDashboardStats(
        @Header("Authorization") token: String
    ): Response<DashboardStatsResponse>

    @GET("api/admin/usuarios")
    suspend fun getUsuariosAdmin(
        @Header("Authorization") token: String,
        @Query("busqueda") busqueda: String? = null,
        @Query("rol") rol: String? = null
    ): Response<AdminUsuariosResponse>

    @PUT("api/admin/usuarios/{id}/rol")
    suspend fun cambiarRolUsuario(
        @Header("Authorization") token: String,
        @Path("id") idUsuario: Int,
        @Body body: CambiarRolRequest
    ): Response<MensajeResponse>

    @GET("api/admin/solicitudes")
    suspend fun getSolicitudesAdmin(
        @Header("Authorization") token: String,
        @Query("categoria") categoria: String? = null
    ): Response<AdminSolicitudesResponse>

    @PUT("api/admin/solicitudes/{id}/cancelar")
    suspend fun cancelarSolicitudAdmin(
        @Header("Authorization") token: String,
        @Path("id") idSolicitud: Int,
        @Body body: CancelarSolicitudRequest
    ): Response<MensajeResponse>

    @GET("api/chat/conversaciones/{id}/token-llamada")
    suspend fun obtenerTokenLlamada(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<TokenLlamadaRespuesta>

    @Multipart
    @POST("api/users/perfil/foto")
    suspend fun subirFotoPerfil(
        @Header("Authorization") token: String,
        @Part foto: MultipartBody.Part
    ): Response<FotoPerfilRespuesta>

    @GET("api/solicitudes/{id}/mi-resena")
    suspend fun obtenerMiResena(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MiResenaRespuesta>


    @PUT("api/chat/conversaciones/{id}/cancelar-acuerdo")
    suspend fun cancelarAcuerdoChat(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>

    @PUT("api/chat/conversaciones/{id}/vaciar")
    suspend fun vaciarChat(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>

    @DELETE("api/chat/conversaciones/{id}")
    suspend fun eliminarChat(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<MensajeResponse>
}

// ==========================================
// DATA CLASSES / MODELOS DE RESPUESTA
// ==========================================

data class FotoPortafolioResponse(
    val id: Int,
    val foto_url: String,
    val fecha_subida: String? = null
)

data class SubirFotoResponse(
    val mensaje: String,
    val foto: FotoPortafolioResponse
)

data class SuscripcionRequest(
    val monto: Double,
    val tipoPlan: String,
    val metodoPago: String
)

data class SuscripcionResponse(
    val mensaje: String,
    val esVip: Int,
    val tipoPlan: String?,
    val fechaFin: String?,
    val transaccionId: String?
)

data class AgendaItemResponse(
    val postulacion_id: Int? = null,
    val solicitud_id: Int,
    val titulo: String,
    val descripcion: String? = null,
    val direccion_texto: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val estado_solicitud: String,
    val monto: Double = 0.0,
    val cliente_id: Int,
    val cliente_nombre: String,
    val cliente_foto: String? = null,
    val categoria_nombre: String,
    val conversacion_id: Int? = null,
    val mensaje_postulacion: String? = null,
    val fecha_visita: String? = null,
    val fecha_entrega: String? = null
)

data class CrearReporteRequest(
    val asunto: String,
    val mensaje: String,
    val solicitud_id: Int? = null
)

data class ResponderReporteRequest(
    val mensaje: String
)

data class MensajeReporteItem(
    val id: Int,
    val emisor_id: Int,
    val es_admin: Int = 0,
    val mensaje: String,
    val creado_en: String? = null,
    val emisor_nombre: String? = null
)

data class ReporteSoporteItem(
    val id: Int,
    val solicitud_id: Int? = null,
    val asunto: String,
    val estado: String,
    val creado_en: String? = null,
    val actualizado_en: String? = null,
    val mensajes: List<MensajeReporteItem> = emptyList()
)