package com.aprendoiasantiago.ui.screens

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprendoiasantiago.R
import com.aprendoiasantiago.data.remote.NotificacionDto
import com.aprendoiasantiago.ui.components.AvisoRed
import com.aprendoiasantiago.ui.components.bordeNeon
import com.aprendoiasantiago.viewmodel.NotificacionesViewModel

private val TIPOS = listOf(
    "ANUNCIO" to R.string.tipo_anuncio,
    "ALERTA" to R.string.tipo_alerta,
    "MENSAJE" to R.string.tipo_mensaje
)

private val AUDIENCIAS = listOf(
    "TODOS" to R.string.aud_todos,
    "CLIENTES" to R.string.aud_clientes,
    "CREADORES" to R.string.aud_creadores,
    "ADMINS" to R.string.aud_admins,
    "INDIVIDUAL" to R.string.aud_individual
)

@StringRes
private fun etiquetaTipo(tipo: String): Int = when (tipo) {
    "ALERTA" -> R.string.tipo_alerta
    "MENSAJE" -> R.string.tipo_mensaje
    else -> R.string.tipo_anuncio
}

/** Campana con contador de no leídas. Se muestra en todas las pantallas. */
@Composable
fun CampanaNotificaciones(
    noLeidas: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        BadgedBox(
            badge = {
                if (noLeidas > 0) {
                    Badge { Text(if (noLeidas > 99) "99+" else noLeidas.toString()) }
                }
            }
        ) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = stringResource(R.string.notif_titulo)
            )
        }
    }
}

/** Bandeja de notificaciones. Solo el Administrador ve el botón para enviar avisos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionesScreen(
    viewModel: NotificacionesViewModel,
    esAdmin: Boolean,
    onVolver: () -> Unit
) {
    val lista by viewModel.notificaciones.collectAsStateWithLifecycle()
    var mostrandoFormulario by remember { mutableStateOf(false) }
    var expandidaId by remember { mutableStateOf<Long?>(null) }
    var aEliminar by remember { mutableStateOf<NotificacionDto?>(null) }

    LaunchedEffect(Unit) { viewModel.cargar() }
    AvisoRed(viewModel.red)

    if (mostrandoFormulario) {
        DialogoEnviar(viewModel = viewModel, onCerrar = { mostrandoFormulario = false })
    }

    aEliminar?.let { notificacion ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            title = { Text(stringResource(R.string.notif_eliminar_titulo)) },
            text = { Text(stringResource(R.string.notif_eliminar_texto)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.eliminar(notificacion.id)
                        aEliminar = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.gestion_eliminar),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { aEliminar = null }) {
                    Text(stringResource(R.string.gestion_cancelar))
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.notif_titulo),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.notif_volver)
                        )
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::marcarTodasLeidas) {
                        Text(stringResource(R.string.notif_marcar_todas))
                    }
                }
            )
        },
        floatingActionButton = {
            if (esAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { mostrandoFormulario = true },
                    icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                    text = { Text(stringResource(R.string.notif_enviar)) }
                )
            }
        }
    ) { innerPadding ->
        if (lista.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.notif_vacio))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(lista, key = { it.id }) { notificacion ->
                    TarjetaNotificacion(
                        n = notificacion,
                        expandida = expandidaId == notificacion.id,
                        onClick = {
                            expandidaId =
                                if (expandidaId == notificacion.id) null else notificacion.id
                            if (!notificacion.leida) viewModel.marcarLeida(notificacion.id)
                        },
                        onEliminar = { aEliminar = notificacion }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaNotificacion(
    n: NotificacionDto,
    expandida: Boolean,
    onClick: () -> Unit,
    onEliminar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val color = when (n.tipo) {
        "ALERTA" -> colores.error
        "MENSAJE" -> colores.tertiary
        else -> colores.primary
    }
    val icono = when (n.tipo) {
        "ALERTA" -> Icons.Filled.Warning
        "MENSAJE" -> Icons.Filled.Email
        else -> Icons.Filled.Info
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = bordeNeon(),
        colors = CardDefaults.cardColors(
            containerColor = if (n.leida) colores.surface else colores.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row {
                        Text(
                            text = stringResource(etiquetaTipo(n.tipo)),
                            style = MaterialTheme.typography.labelMedium,
                            color = color
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = n.fecha.take(16).replace('T', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.onSurfaceVariant
                        )
                    }
                    Text(
                        text = n.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (n.leida) FontWeight.Normal else FontWeight.Bold,
                        maxLines = if (expandida) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!n.leida) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(color, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Icon(
                    imageVector = if (expandida) Icons.Filled.KeyboardArrowUp
                    else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colores.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expandida) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Text(text = n.mensaje, style = MaterialTheme.typography.bodyMedium)
                    if (n.propia) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.notif_propia),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.onSurfaceVariant
                            )
                            TextButton(onClick = onEliminar) {
                                Text(
                                    text = stringResource(R.string.gestion_eliminar),
                                    color = colores.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoEnviar(viewModel: NotificacionesViewModel, onCerrar: () -> Unit) {
    val destinatarios by viewModel.destinatarios.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    var tipo by remember { mutableStateOf("ANUNCIO") }
    var audiencia by remember { mutableStateOf("TODOS") }
    var destinatarioId by remember { mutableStateOf<Long?>(null) }
    var titulo by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.cargarDestinatarios() }

    val valido = titulo.isNotBlank() && mensaje.isNotBlank() &&
            (audiencia != "INDIVIDUAL" || destinatarioId != null)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.notif_nuevo_titulo)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.notif_tipo), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TIPOS.forEach { (valor, etiqueta) ->
                        FilterChip(
                            selected = tipo == valor,
                            onClick = { tipo = valor },
                            label = { Text(stringResource(etiqueta)) }
                        )
                    }
                }

                Text(stringResource(R.string.notif_audiencia), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AUDIENCIAS.forEach { (valor, etiqueta) ->
                        FilterChip(
                            selected = audiencia == valor,
                            onClick = { audiencia = valor },
                            label = { Text(stringResource(etiqueta)) }
                        )
                    }
                }

                if (audiencia == "INDIVIDUAL") {
                    Text(
                        stringResource(R.string.notif_elegir_jugador),
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        destinatarios.forEach { jugador ->
                            FilterChip(
                                selected = destinatarioId == jugador.id,
                                onClick = { destinatarioId = jugador.id },
                                label = { Text(jugador.nombreUsuario) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = titulo,
                    onValueChange = { if (it.length <= 80) titulo = it },
                    label = { Text(stringResource(R.string.notif_campo_titulo)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mensaje,
                    onValueChange = { if (it.length <= 1000) mensaje = it },
                    label = { Text(stringResource(R.string.notif_campo_mensaje)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valido,
                onClick = {
                    viewModel.enviar(
                        tipo = tipo,
                        audiencia = audiencia,
                        titulo = titulo,
                        mensaje = mensaje,
                        destinatarioId = if (audiencia == "INDIVIDUAL") destinatarioId else null
                    ) { ok ->
                        if (ok) {
                            Toast.makeText(
                                contexto,
                                contexto.getString(R.string.notif_enviado),
                                Toast.LENGTH_SHORT
                            ).show()
                            onCerrar()
                        }
                    }
                }
            ) { Text(stringResource(R.string.notif_enviar)) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(stringResource(R.string.gestion_cancelar))
            }
        }
    )
}