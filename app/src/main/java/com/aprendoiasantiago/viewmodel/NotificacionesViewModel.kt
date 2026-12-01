package com.aprendoiasantiago.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprendoiasantiago.data.remote.EnvioNotificacionDto
import com.aprendoiasantiago.data.remote.JugadorApi
import com.aprendoiasantiago.data.remote.JugadorDto
import com.aprendoiasantiago.data.remote.NotificacionApi
import com.aprendoiasantiago.data.remote.NotificacionDto
import com.aprendoiasantiago.data.remote.RetrofitClient
import com.aprendoiasantiago.repository.PuntoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Notificaciones del jugador con sesión y, para el Administrador, el envío de avisos. */
class NotificacionesViewModel(
    private val repositorio: PuntoRepository,
    private val api: NotificacionApi = RetrofitClient.notificacionApi,
    private val jugadorApi: JugadorApi = RetrofitClient.jugadorApi
) : ViewModel() {

    val red = EstadoRed()

    private val _notificaciones = MutableStateFlow<List<NotificacionDto>>(emptyList())
    val notificaciones: StateFlow<List<NotificacionDto>> = _notificaciones.asStateFlow()

    val noLeidas: StateFlow<Int> = _notificaciones
        .map { lista -> lista.count { !it.leida } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _destinatarios = MutableStateFlow<List<JugadorDto>>(emptyList())
    val destinatarios: StateFlow<List<JugadorDto>> = _destinatarios.asStateFlow()

    /** Consulta silenciosa: si falla la red se mantiene la lista anterior. */
    fun cargar() {
        viewModelScope.launch {
            val jugador = repositorio.jugadorActivo.first() ?: return@launch
            try {
                _notificaciones.value = api.listar(jugador.id.toLong(), jugador.rol.name)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Notificaciones", "No se pudo cargar", e)
            }
        }
    }

    fun marcarLeida(id: Long) {
        viewModelScope.launch {
            val jugador = repositorio.jugadorActivo.first() ?: return@launch
            _notificaciones.update { lista ->
                lista.map { if (it.id == id) it.copy(leida = true) else it }
            }
            try {
                api.marcarLeida(id, jugador.id.toLong())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Notificaciones", "No se pudo marcar como leída", e)
            }
        }
    }

    fun marcarTodasLeidas() {
        _notificaciones.value.filter { !it.leida }.forEach { marcarLeida(it.id) }
    }

    /** Solo el Administrador que envió el aviso puede eliminarlo. */
    fun eliminar(id: Long) {
        viewModelScope.launch {
            val jugador = repositorio.jugadorActivo.first() ?: return@launch
            val eliminada = red.ejecutar("eliminar notificación") {
                api.eliminar(id, jugador.id.toLong())
            }
            if (eliminada != null) {
                _notificaciones.update { lista -> lista.filter { it.id != id } }
            }
        }
    }

    /** Lista de jugadores para elegir el destinatario individual (solo Administrador). */
    fun cargarDestinatarios() {
        viewModelScope.launch {
            val admin = repositorio.jugadorActivo.first() ?: return@launch
            try {
                _destinatarios.value = jugadorApi.listar().filter { it.id != admin.id.toLong() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Notificaciones", "No se pudo cargar jugadores", e)
            }
        }
    }

    /** onResultado(true) = enviado. */
    fun enviar(
        tipo: String,
        audiencia: String,
        titulo: String,
        mensaje: String,
        destinatarioId: Long?,
        onResultado: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val admin = repositorio.jugadorActivo.first() ?: return@launch
            val enviada = red.ejecutar("enviar notificación") {
                api.enviar(
                    EnvioNotificacionDto(
                        emisorId = admin.id.toLong(),
                        tipo = tipo,
                        titulo = titulo.trim(),
                        mensaje = mensaje.trim(),
                        audiencia = audiencia,
                        destinatarioId = destinatarioId
                    )
                )
            }
            onResultado(enviada != null)
            if (enviada != null) cargar()
        }
    }
}