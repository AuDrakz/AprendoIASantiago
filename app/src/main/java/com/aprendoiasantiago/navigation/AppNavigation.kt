package com.aprendoiasantiago.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aprendoiasantiago.R
import com.aprendoiasantiago.data.local.UserPreferencesRepository
import com.aprendoiasantiago.model.Rol
import com.aprendoiasantiago.ui.components.BarraInferiorFlotante
import com.aprendoiasantiago.ui.components.IconoQr
import com.aprendoiasantiago.ui.components.ItemBarraFlotante
import com.aprendoiasantiago.ui.screens.BienvenidaScreen
import com.aprendoiasantiago.ui.screens.CampanaNotificaciones
import com.aprendoiasantiago.ui.screens.DetalleVideoScreen
import com.aprendoiasantiago.ui.screens.EditarPerfilScreen
import com.aprendoiasantiago.ui.screens.GestionJugadoresScreen
import com.aprendoiasantiago.ui.screens.GestionPuntosScreen
import com.aprendoiasantiago.ui.screens.ListaPuntosScreen
import com.aprendoiasantiago.ui.screens.MapaScreen
import com.aprendoiasantiago.ui.screens.NotificacionesScreen
import com.aprendoiasantiago.ui.screens.PerfilRankingScreen
import com.aprendoiasantiago.ui.screens.QrScannerScreen
import com.aprendoiasantiago.ui.screens.RegistroJugadorScreen
import com.aprendoiasantiago.ui.screens.SeleccionJugadorScreen
import com.aprendoiasantiago.viewmodel.EscanerViewModel
import com.aprendoiasantiago.viewmodel.EstadoSesion
import com.aprendoiasantiago.viewmodel.NotificacionesViewModel
import com.aprendoiasantiago.viewmodel.PerfilViewModel
import com.aprendoiasantiago.viewmodel.PuntosViewModel
import com.aprendoiasantiago.viewmodel.SesionViewModel
import kotlinx.coroutines.delay

private data class ItemBarra(
    val screen: Screen,
    @param:StringRes val etiqueta: Int,
    val icono: ImageVector
)

/** Cliente: la experiencia de juego. */
private val itemsCliente = listOf(
    ItemBarra(
        Screen.ListaPuntos,
        R.string.nav_puntos,
        Icons.AutoMirrored.Filled.List
    ),
    ItemBarra(
        Screen.Mapa,
        R.string.nav_mapa,
        Icons.Filled.Place
    ),
    ItemBarra(
        Screen.ScannerQR,
        R.string.nav_escaner,
        IconoQr
    ),
    ItemBarra(
        Screen.Perfil,
        R.string.nav_perfil,
        Icons.Filled.Person
    )
)

/** Administrador: gestiona puntos QR y jugadores. */
private val itemsAdministrador = listOf(
    ItemBarra(
        Screen.GestionPuntos,
        R.string.nav_gestion_puntos,
        Icons.Filled.Edit
    ),
    ItemBarra(
        Screen.GestionJugadores,
        R.string.nav_gestion_jugadores,
        Icons.Filled.AccountBox
    ),
    ItemBarra(
        Screen.Mapa,
        R.string.nav_mapa,
        Icons.Filled.Place
    ),
    ItemBarra(
        Screen.Perfil,
        R.string.nav_perfil,
        Icons.Filled.Person
    )
)

/**
 * Creador de contenido: gestiona las cápsulas de video y además juega como
 * cualquier cliente (lista de puntos con totales/visitados/pendientes y escáner QR).
 */
private val itemsGenerador = listOf(
    ItemBarra(
        Screen.GestionPuntos,
        R.string.nav_gestion_capsulas,
        Icons.Filled.Edit
    ),
    ItemBarra(
        Screen.ListaPuntos,
        R.string.nav_puntos,
        Icons.AutoMirrored.Filled.List
    ),
    ItemBarra(
        Screen.ScannerQR,
        R.string.nav_escaner,
        IconoQr
    ),
    ItemBarra(
        Screen.Mapa,
        R.string.nav_mapa,
        Icons.Filled.Place
    ),
    ItemBarra(
        Screen.Perfil,
        R.string.nav_perfil,
        Icons.Filled.Person
    )
)

private fun itemsPara(rol: Rol): List<ItemBarra> = when (rol) {
    Rol.CLIENTE -> itemsCliente
    Rol.ADMINISTRADOR -> itemsAdministrador
    Rol.GENERADOR -> itemsGenerador
}

private fun rutaInicialPara(rol: Rol): String = when (rol) {
    Rol.CLIENTE -> Screen.ListaPuntos.route
    Rol.ADMINISTRADOR, Rol.GENERADOR -> Screen.GestionPuntos.route
}

/** Punto de entrada: decide entre el flujo de acceso y la app según la sesión. */
@Composable
fun AppNavigation(
    puntosViewModel: PuntosViewModel,
    perfilViewModel: PerfilViewModel,
    escanerViewModel: EscanerViewModel,
    sesionViewModel: SesionViewModel,
    notificacionesViewModel: NotificacionesViewModel,
    userPreferencesRepository: UserPreferencesRepository,
    windowSizeClass: WindowSizeClass
) {
    val estado by sesionViewModel.estado.collectAsStateWithLifecycle()
    val estadoActual = estado

    when (estadoActual) {
        EstadoSesion.Cargando -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        EstadoSesion.SinSesion -> {
            NavegacionAcceso(sesionViewModel = sesionViewModel)
        }

        is EstadoSesion.ConSesion -> {
            // key(rol): al cambiar de rol se reconstruye la navegación desde cero
            key(estadoActual.rol) {
                NavegacionPrincipal(
                    rol = estadoActual.rol,
                    puntosViewModel = puntosViewModel,
                    perfilViewModel = perfilViewModel,
                    escanerViewModel = escanerViewModel,
                    sesionViewModel = sesionViewModel,
                    notificacionesViewModel = notificacionesViewModel,
                    userPreferencesRepository = userPreferencesRepository,
                    windowSizeClass = windowSizeClass
                )
            }
        }
    }
}

/** Bienvenida → Acceso (registro o inicio de sesión). Sin barra de navegación. */
@Composable
private fun NavegacionAcceso(sesionViewModel: SesionViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Bienvenida.route
    ) {
        composable(Screen.Bienvenida.route) {
            BienvenidaScreen(
                onComenzar = {
                    navController.navigate(Screen.RegistroJugador.route)
                }
            )
        }

        // Al registrarse o ingresar, la sesión se abre y AppNavigation cambia sola
        composable(Screen.RegistroJugador.route) {
            RegistroJugadorScreen(
                viewModel = sesionViewModel,
                onVolver = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun NavegacionPrincipal(
    rol: Rol,
    puntosViewModel: PuntosViewModel,
    perfilViewModel: PerfilViewModel,
    escanerViewModel: EscanerViewModel,
    sesionViewModel: SesionViewModel,
    notificacionesViewModel: NotificacionesViewModel,
    userPreferencesRepository: UserPreferencesRepository,
    windowSizeClass: WindowSizeClass
) {
    val navController = rememberNavController()
    val items = itemsPara(rol)

    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val noLeidas by notificacionesViewModel.noLeidas.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        while (true) {
            notificacionesViewModel.cargar()
            delay(30_000)
        }
    }

    val irAPestana: (String) -> Unit = { ruta ->
        navController.navigate(ruta) {
            popUpTo(navController.graph.startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navHost: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier) {
            AppNavHost(
                navController = navController,
                rol = rol,
                puntosViewModel = puntosViewModel,
                perfilViewModel = perfilViewModel,
                escanerViewModel = escanerViewModel,
                sesionViewModel = sesionViewModel,
                notificacionesViewModel = notificacionesViewModel,
                userPreferencesRepository = userPreferencesRepository,
                modifier = Modifier.fillMaxSize()
            )
            if (rutaActual != Screen.Notificaciones.route) {
                CampanaNotificaciones(
                    noLeidas = noLeidas,
                    onClick = {
                        navController.navigate(Screen.Notificaciones.route) {
                            launchSingleTop = true
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 8.dp, end = 8.dp)
                )
            }
        }
    }

    if (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail {
                items.forEach { item ->
                    NavigationRailItem(
                        selected = rutaActual == item.screen.route,
                        onClick = {
                            irAPestana(item.screen.route)
                        },
                        icon = {
                            Icon(
                                imageVector = item.icono,
                                contentDescription = stringResource(item.etiqueta)
                            )
                        },
                        label = {
                            Text(stringResource(item.etiqueta))
                        }
                    )
                }
            }

            navHost(Modifier.weight(1f))
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                BarraInferiorFlotante(
                    items = items.map { item ->
                        ItemBarraFlotante(
                            ruta = item.screen.route,
                            etiqueta = stringResource(item.etiqueta),
                            icono = item.icono,
                            destacado = item.screen == Screen.ScannerQR
                        )
                    },
                    rutaActual = rutaActual,
                    onSeleccion = irAPestana
                )
            }
        ) { innerPadding ->
            navHost(
                Modifier.padding(
                    bottom = innerPadding.calculateBottomPadding()
                )
            )
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    rol: Rol,
    puntosViewModel: PuntosViewModel,
    perfilViewModel: PerfilViewModel,
    escanerViewModel: EscanerViewModel,
    sesionViewModel: SesionViewModel,
    notificacionesViewModel: NotificacionesViewModel,
    userPreferencesRepository: UserPreferencesRepository,
    modifier: Modifier
) {
    NavHost(
        navController = navController,
        startDestination = rutaInicialPara(rol),
        modifier = modifier
    ) {
        // --- Vistas del Cliente ---

        composable(Screen.ListaPuntos.route) {
            ListaPuntosScreen(
                viewModel = puntosViewModel,
                onIrAEscaner = {
                    navController.navigate(Screen.ScannerQR.route)
                },
                onVerDetalle = { puntoId ->
                    navController.navigate(
                        Screen.DetalleVideo.crearRuta(puntoId)
                    )
                }
            )
        }

        composable(Screen.ScannerQR.route) {
            QrScannerScreen(
                viewModel = escanerViewModel,
                onVerVideo = { puntoId ->
                    navController.navigate(
                        Screen.DetalleVideo.crearRuta(puntoId)
                    )
                }
            )
        }

        // --- Vistas de Administrador y Creador de Contenido ---

        composable(Screen.GestionPuntos.route) {
            GestionPuntosScreen(
                esAdmin = rol == Rol.ADMINISTRADOR,
                viewModel = puntosViewModel
            )
        }

        composable(Screen.GestionJugadores.route) {
            GestionJugadoresScreen(viewModel = sesionViewModel)
        }

        // --- Compartidas por los tres roles ---

        composable(Screen.Mapa.route) {
            MapaScreen(
                viewModel = puntosViewModel,
                esAdmin = rol == Rol.ADMINISTRADOR,
                onVerDetalle = { puntoId ->
                    navController.navigate(
                        Screen.DetalleVideo.crearRuta(puntoId)
                    )
                }
            )
        }

        composable(
            route = Screen.DetalleVideo.route,
            arguments = listOf(
                navArgument(Screen.DetalleVideo.ARG_PUNTO_ID) {
                    type = NavType.IntType
                }
            )
        ) { entrada ->
            val puntoId = entrada.arguments?.getInt(
                Screen.DetalleVideo.ARG_PUNTO_ID
            )

            val uiState by puntosViewModel.uiState
                .collectAsStateWithLifecycle()

            DetalleVideoScreen(
                punto = uiState.puntos.firstOrNull { punto ->
                    punto.id == puntoId
                },
                onVolver = {
                    navController.popBackStack()
                },
                onSelfie = {
                    // La pantalla debe gestionar la ruta de la selfie
                    // si el callback está declarado como () -> Unit.
                }
            )
        }

        composable(Screen.Notificaciones.route) {
            NotificacionesScreen(
                viewModel = notificacionesViewModel,
                esAdmin = rol == Rol.ADMINISTRADOR,
                onVolver = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Perfil.route) {
            PerfilRankingScreen(
                viewModel = perfilViewModel,
                userPreferencesRepository = userPreferencesRepository,
                onEditarPerfil = {
                    navController.navigate(Screen.EditarPerfil.route)
                },
                onCerrarSesion = sesionViewModel::cerrarSesion
            )
        }

        composable(Screen.EditarPerfil.route) {
            EditarPerfilScreen(
                viewModel = perfilViewModel,
                onVolver = {
                    navController.popBackStack()
                }
            )
        }
    }
}