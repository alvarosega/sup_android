package com.alvarosega.trackingventas.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import com.alvarosega.trackingventas.ui.tracking.MainMapViewModel
import com.alvarosega.trackingventas.ui.tracking.MapMode
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alvarosega.trackingventas.data.local.SessionManager
import com.alvarosega.trackingventas.innovaciones.ui.InnovacionesScreen
import com.alvarosega.trackingventas.innovaciones.ui.InnovacionesViewModel
import com.alvarosega.trackingventas.ui.avance.AvanceMensualScreen
import com.alvarosega.trackingventas.ui.avance.AvanceMensualViewModel
import com.alvarosega.trackingventas.ui.home.HomeScreen
import com.alvarosega.trackingventas.ui.login.LoginScreen
import com.alvarosega.trackingventas.ui.rechazos.PedidosRechazadosScreen
import com.alvarosega.trackingventas.ui.pizarra.PizarraScreen
import com.alvarosega.trackingventas.ui.pizarra.PizarraViewModel
import com.alvarosega.trackingventas.ui.precios.PrecioProductosScreen
import com.alvarosega.trackingventas.ui.precios.PrecioProductosViewModel
import com.alvarosega.trackingventas.ui.rechazos.PedidosRechazadosViewModel
import com.alvarosega.trackingventas.ui.saneamiento.SaneamientoFormScreen
import com.alvarosega.trackingventas.ui.saneamiento.SaneamientoViewModel
import com.alvarosega.trackingventas.ui.tracking.MainMapScreen
import com.alvarosega.trackingventas.ui.visita.VisitaRegistrationScreen
import com.alvarosega.trackingventas.ui.visita.VisitaViewModel

object Screen {
    const val LOGIN = "login"
    const val HOME = "home"
    const val MAP = "map?mode={mode}"
    const val PIZARRA = "pizarra_screen"
    const val AVANCE_MENSUAL = "avance_mensual"
    const val EDICIONES_CLIENTES = "ediciones_clientes"
    const val VISITA_REGISTRATION = "visita_registration"
    const val SANEAMIENTO_FORM = "saneamiento_form?clientId={clientId}"
    const val PEDIDOS_RECHAZADOS = "pedidos_rechazados"
    const val PRECIO_PRODUCTOS = "precio_productos"
    const val INNOVACIONES = "innovaciones"
}

private const val NAV_ANIM_DURATION_MS = 260

@Composable
fun AppNavGraph(
    sessionManager: SessionManager
) {
    val navController = rememberNavController()

    val startDest = if (!sessionManager.getToken().isNullOrBlank()) {
        Screen.HOME
    } else {
        Screen.LOGIN
    }

    // Redirección global ante HTTP 401 (cuenta inactiva / token revocado)
    LaunchedEffect(sessionManager) {
        sessionManager.unauthorizedEvents.collect {
            if (navController.currentDestination?.route != Screen.LOGIN) {
                navController.navigate(Screen.LOGIN) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDest,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> (fullWidth * 0.16f).toInt() },
                animationSpec = tween(NAV_ANIM_DURATION_MS, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(NAV_ANIM_DURATION_MS))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() },
                animationSpec = tween(NAV_ANIM_DURATION_MS, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(NAV_ANIM_DURATION_MS - 40))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -(fullWidth * 0.10f).toInt() },
                animationSpec = tween(NAV_ANIM_DURATION_MS, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(NAV_ANIM_DURATION_MS))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> (fullWidth * 0.16f).toInt() },
                animationSpec = tween(NAV_ANIM_DURATION_MS, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(NAV_ANIM_DURATION_MS - 40))
        }
    ) {
        composable(Screen.LOGIN) {
            LoginScreen(
                onLoginSuccess = { _ ->
                    navController.navigate(Screen.HOME) {
                        popUpTo(Screen.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.HOME) { homeBackStackEntry ->
            val sharedMainMapViewModel: MainMapViewModel = hiltViewModel(homeBackStackEntry)
            HomeScreen(
                viewModel = sharedMainMapViewModel,
                onNavigateToMap = {
                    navController.navigate("map?mode=VISITAS")
                },
                onNavigateToEdicionCliente = {
                    navController.navigate(Screen.EDICIONES_CLIENTES)
                },
                onNavigateToPizarra = {
                    navController.navigate(Screen.PIZARRA)
                },
                onNavigateToAvanceMensual = {
                    navController.navigate(Screen.AVANCE_MENSUAL)
                },
                onNavigateToAltaCliente = {
                    navController.navigate("saneamiento_form")
                },
                onNavigateToHistorialAltas = {
                    navController.navigate("historial_altas")
                },
                onNavigateToRechazos = {
                    navController.navigate(Screen.PEDIDOS_RECHAZADOS)
                },
                onNavigateToPrecioProductos = {
                    navController.navigate(Screen.PRECIO_PRODUCTOS)
                },
                onNavigateToInnovaciones = {
                    navController.navigate(Screen.INNOVACIONES)
                },
                onLogout = {
                    if (!sessionManager.getToken().isNullOrBlank()) {
                        sessionManager.clearSession()
                    }
                    navController.navigate(Screen.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.EDICIONES_CLIENTES) {
            val edicionesViewModel: com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel = hiltViewModel()
            com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesScreen(
                viewModel = edicionesViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToEditarCliente = { clienteId ->
                    navController.navigate("saneamiento_form?clientId=$clienteId")
                },
                onNavigateToAltaCliente = {
                    navController.navigate("saneamiento_form")
                }
            )
        }

        composable("historial_altas") {
            val historialAltasViewModel: com.alvarosega.trackingventas.ui.saneamiento.HistorialAltasViewModel = hiltViewModel()
            com.alvarosega.trackingventas.ui.saneamiento.HistorialAltasScreen(
                viewModel = historialAltasViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.PIZARRA) {
            val pizarraViewModel: PizarraViewModel = hiltViewModel()
            PizarraScreen(
                viewModel = pizarraViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.AVANCE_MENSUAL) {
            val avanceMensualViewModel: AvanceMensualViewModel = hiltViewModel()
            AvanceMensualScreen(
                viewModel = avanceMensualViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.PEDIDOS_RECHAZADOS) {
            val rechazosViewModel: PedidosRechazadosViewModel = hiltViewModel()
            PedidosRechazadosScreen(
                viewModel = rechazosViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.PRECIO_PRODUCTOS) {
            val precioProductosViewModel: PrecioProductosViewModel = hiltViewModel()
            PrecioProductosScreen(
                viewModel = precioProductosViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.INNOVACIONES) {
            val innovacionesViewModel: InnovacionesViewModel = hiltViewModel()
            InnovacionesScreen(
                viewModel = innovacionesViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.MAP,
            arguments = listOf(
                navArgument("mode") {
                    type = NavType.StringType
                    defaultValue = "VISITAS"
                }
            )
        ) { backStackEntry ->
            val visitaViewModel: VisitaViewModel = hiltViewModel(backStackEntry)
            val homeBackStackEntry = remember(backStackEntry) {
                navController.getBackStackEntry(Screen.HOME)
            }
            val mainMapViewModel: MainMapViewModel = hiltViewModel(homeBackStackEntry)
            val modeArg = backStackEntry.arguments?.getString("mode") ?: "VISITAS"

            LaunchedEffect(modeArg) {
                if (modeArg == "EDICION" || modeArg == "CENSO") {
                    mainMapViewModel.setMapMode(MapMode.CENSO)
                } else {
                    mainMapViewModel.setMapMode(MapMode.VISITAS)
                }
            }

            MainMapScreen(
                viewModel = mainMapViewModel,
                visitaViewModel = visitaViewModel,
                onBack = {
                    navController.popBackStack()
                },
                onNavigateToVisita = {
                    navController.navigate(Screen.VISITA_REGISTRATION)
                },
                onNavigateToAltaCliente = {
                    navController.navigate("saneamiento_form")
                },
                onNavigateToEditarCliente = { client ->
                    navController.navigate("saneamiento_form?clientId=${client.clientId}")
                },
                onNavigateToInventario = { clienteId ->
                    navController.navigate("inventario_screen?clientId=$clienteId")
                }
            )
        }
        composable(Screen.VISITA_REGISTRATION) {
            val mapBackStackEntry = remember(it) {
                navController.getBackStackEntry(Screen.MAP)
            }
            val sharedVisitaViewModel: VisitaViewModel = hiltViewModel(mapBackStackEntry)

            VisitaRegistrationScreen(
                viewModel = sharedVisitaViewModel,
                sellerCode = "VENDEDOR",
                isInventarioOnlyMode = false,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onRegisteredSuccessfully = {
                    navController.popBackStack()
                },
                onNavigateToSaneamiento = { clientId ->
                    if (clientId != null) {
                        navController.navigate("saneamiento_form?clientId=$clientId")
                    } else {
                        navController.navigate("saneamiento_form")
                    }
                }
            )
        }
        composable("toma_stock_form") {
            val mapBackStackEntry = remember(it) {
                navController.getBackStackEntry(Screen.MAP)
            }
            val sharedVisitaViewModel: VisitaViewModel = hiltViewModel(mapBackStackEntry)

            VisitaRegistrationScreen(
                viewModel = sharedVisitaViewModel,
                sellerCode = "VENDEDOR",
                isInventarioOnlyMode = true,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onRegisteredSuccessfully = {
                    navController.popBackStack()
                },
                onNavigateToSaneamiento = { clientId ->
                    if (clientId != null) {
                        navController.navigate("saneamiento_form?clientId=$clientId")
                    } else {
                        navController.navigate("saneamiento_form")
                    }
                }
            )
        }

        composable(
            route = Screen.SANEAMIENTO_FORM,
            arguments = listOf(
                navArgument("clientId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments?.getString("clientId")
            val clientId = rawId?.toLongOrNull()
            val saneamientoViewModel: SaneamientoViewModel = hiltViewModel()

            SaneamientoFormScreen(
                viewModel = saneamientoViewModel,
                clientId = clientId,
                sellerCode = "VENDEDOR",
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSavedSuccessfully = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "inventario_screen?clientId={clientId}&autoProceedToVisita={autoProceedToVisita}",
            arguments = listOf(
                navArgument("clientId") {
                    type = NavType.StringType
                    nullable = false
                    defaultValue = "0"
                },
                navArgument("autoProceedToVisita") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments?.getString("clientId")
            val autoProceed = backStackEntry.arguments?.getBoolean("autoProceedToVisita") ?: false
            val clientId = rawId?.toLongOrNull() ?: 0L
            val inventarioViewModel: com.alvarosega.trackingventas.ui.inventario.InventarioViewModel = hiltViewModel()

            com.alvarosega.trackingventas.ui.inventario.InventarioScreen(
                viewModel = inventarioViewModel,
                clientId = clientId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSavedSuccessfully = {
                    if (autoProceed) {
                        navController.navigate(Screen.VISITA_REGISTRATION) {
                            popUpTo(Screen.MAP) { inclusive = false }
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }
    }
}