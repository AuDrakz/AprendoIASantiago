package com.aprendoiasantiago.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class NotificacionDto(
    val id: Long,
    val tipo: String,
    val titulo: String,
    val mensaje: String,
    val audiencia: String,
    val fecha: String,
    val expira: String? = null,
    val leida: Boolean = false,
    val propia: Boolean = false
)

data class EnvioNotificacionDto(
    val emisorId: Long,
    val tipo: String,
    val titulo: String,
    val mensaje: String,
    val audiencia: String,
    val destinatarioId: Long? = null,
    val expira: String? = null
)

interface NotificacionApi {
    @GET("api/notificaciones")
    suspend fun listar(
        @Query("jugadorId") jugadorId: Long,
        @Query("rol") rol: String
    ): List<NotificacionDto>

    @POST("api/notificaciones")
    suspend fun enviar(@Body solicitud: EnvioNotificacionDto): NotificacionDto

    @POST("api/notificaciones/{id}/leida")
    suspend fun marcarLeida(@Path("id") id: Long, @Query("jugadorId") jugadorId: Long)

    @DELETE("api/notificaciones/{id}")
    suspend fun eliminar(@Path("id") id: Long, @Query("jugadorId") jugadorId: Long)
}