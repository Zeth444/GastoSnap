package com.gastosnap.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gastosnap.app.AppContainer
import com.gastosnap.app.data.local.SessionState
import com.gastosnap.app.ui.auth.LoginScreen
import com.gastosnap.app.ui.auth.LoginViewModel
import com.gastosnap.app.ui.auth.RegisterScreen
import com.gastosnap.app.ui.auth.RegisterViewModel
import com.gastosnap.app.ui.gastos.GastoFormScreen
import com.gastosnap.app.ui.gastos.GastoFormViewModel
import com.gastosnap.app.ui.gastos.GastoListScreen
import com.gastosnap.app.ui.gastos.GastoListViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

@Serializable
data object RegisterRoute

@Serializable
data object GastosRoute

@Serializable
data object GastoFormRoute

@Composable
fun AppNavigation(container: AppContainer) {
    val session by container.sessionStore.state.collectAsStateWithLifecycle(initialValue = SessionState.Loading)
    when (session) {
        SessionState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> AppNavHost(container, session)
    }
}

@Composable
private fun AppNavHost(container: AppContainer, session: SessionState) {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val onMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    val loggedIn = session is SessionState.LoggedIn
    val startDestination: Any = remember { if (loggedIn) GastosRoute else LoginRoute }

    val backStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(loggedIn, backStackEntry) {
        val destination = backStackEntry?.destination ?: return@LaunchedEffect
        val onAuthScreen = destination.hasRoute<LoginRoute>() || destination.hasRoute<RegisterRoute>()
        if (!loggedIn && !onAuthScreen) {
            navController.navigate(LoginRoute) { popUpTo(navController.graph.id) { inclusive = true } }
        } else if (loggedIn && onAuthScreen) {
            navController.navigate(GastosRoute) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable<LoginRoute> {
            val vm: LoginViewModel = viewModel(factory = LoginViewModel.factory(container))
            LoginScreen(
                viewModel = vm,
                snackbar = snackbar,
                onMessage = onMessage,
                onGoRegister = { navController.navigate(RegisterRoute) },
            )
        }
        composable<RegisterRoute> {
            val vm: RegisterViewModel = viewModel(factory = RegisterViewModel.factory(container))
            RegisterScreen(
                viewModel = vm,
                snackbar = snackbar,
                onMessage = onMessage,
                onRegistered = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable<GastosRoute> {
            val vm: GastoListViewModel = viewModel(factory = GastoListViewModel.factory(container))
            GastoListScreen(
                viewModel = vm,
                nombre = (session as? SessionState.LoggedIn)?.nombre.orEmpty(),
                snackbar = snackbar,
                onMessage = onMessage,
                onAdd = { navController.navigate(GastoFormRoute) },
                onLogout = {
                    scope.launch {
                        container.authRepository.logout()
                        onMessage("Sesión cerrada")
                    }
                },
            )
        }
        composable<GastoFormRoute> {
            val vm: GastoFormViewModel = viewModel(factory = GastoFormViewModel.factory(container))
            GastoFormScreen(
                viewModel = vm,
                snackbar = snackbar,
                onMessage = onMessage,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
