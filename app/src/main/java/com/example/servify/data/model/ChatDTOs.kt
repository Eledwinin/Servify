package com.example.servify.data.model

import com.google.gson.annotations.SerializedName

data class ConversacionItem(
    @SerializedName("id") val id: Int,
    @SerializedName("solicitud_id") val solicitudId: Int,
    @SerializedName("activa") val activa: Int = 1,
    @SerializedName("solicitud_titulo") val solicitudTitulo: String,
    @SerializedName("otro_id") val otroId: Int,
    @SerializedName("otro_nombre") val otroNombre: String,
    @SerializedName("ultimo_mensaje") val ultimoMensaje: String? = null,
    @SerializedName("otro_foto") val otroFoto: String? = null,
    @SerializedName("ultimo_mensaje_en") val ultimoMensajeEn: String? = null,
    @SerializedName("no_leidos") val noLeidos: Int = 0
)

data class MensajesRespuesta(
    @SerializedName("activa") val activa: Boolean = true,
    @SerializedName("acuerdoCerrado") val acuerdoCerrado: Boolean = false,
    @SerializedName("mensajes") val mensajes: List<Mensaje> = emptyList()
)

data class TokenLlamadaRespuesta(
    @SerializedName("token") val token: String,
    @SerializedName("canal") val canal: String
)

data class LlamadaItem(
    @SerializedName("id") val id: Int,
    @SerializedName("conversacion_id") val conversacionId: Int,
    @SerializedName("emisor_id") val emisorId: Int,
    @SerializedName("es_video") val esVideo: Int = 0,
    @SerializedName("estado") val estado: String,
    @SerializedName("iniciada_en") val iniciadaEn: String? = null,
    @SerializedName("duracion_seg") val duracionSeg: Int? = null,
    @SerializedName("otro_nombre") val otroNombre: String,
    @SerializedName("otro_foto") val otroFoto: String? = null //

)