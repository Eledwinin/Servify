package com.example.servify.data.model

import com.google.gson.annotations.SerializedName

// Objeto para enviar la solicitud directa al Backend
data class ContratacionDirectaRequest(
    @SerializedName("tecnico_id") val tecnico_id: Int,
    @SerializedName("categoria_id") val categoria_id: Int,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("monto_acordado") val monto_acordado: Double? = null
)

// Objeto que responde el Backend al consultar las solicitudes del técnico (Sobrecito)
data class ContratacionDirectaResponse(
    @SerializedName("id") val id: Int,
    @SerializedName("cliente_id") val cliente_id: Int,
    @SerializedName("tecnico_id") val tecnico_id: Int,
    @SerializedName("categoria_id") val categoria_id: Int,
    @SerializedName("solicitud_id") val solicitud_id: Int? = null,
    @SerializedName("conversacion_id") val conversacion_id: Int? = null,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("monto_acordado") val monto_acordado: Double? = null,
    @SerializedName("estado") val estado: String = "pendiente",
    @SerializedName("motivo_rechazo") val motivo_rechazo: String? = null,
    @SerializedName("creado_en") val creado_en: String? = null,
    @SerializedName("cliente_nombre") val cliente_nombre: String = "Cliente",
    @SerializedName("cliente_foto") val cliente_foto: String? = null,
    @SerializedName("cliente_telefono") val cliente_telefono: String? = null,
    @SerializedName("categoria_nombre") val categoria_nombre: String = "General",
    @SerializedName("estado_pago", alternate = ["estadoPago"]) val estadoPago: String? = null,
    @SerializedName("metodo_pago", alternate = ["metodoPago"]) val metodoPago: String? = null,
    @SerializedName("codigo_qr_token", alternate = ["codigoQrToken", "qr_token"]) val codigoQrToken: String? = null,
    @SerializedName("tiene_resena", alternate = ["ya_calificada", "ya_califico", "tieneResena"]) val tieneResena: Boolean = false
)

// Objeto para cambiar el estado (Aceptar o Rechazar con motivo)
data class ResponderContratacionRequest(
    @SerializedName("estado") val estado: String,
    @SerializedName("motivo") val motivo: String? = null,
    @SerializedName("monto_propuesto") val monto_propuesto: Double? = null
)