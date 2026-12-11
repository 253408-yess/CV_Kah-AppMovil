package com.yess.cvkahu.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navigation
import com.yess.cvkahu.KahuApplication
import com.yess.cvkahu.di.ViewModelFactory
import com.yess.cvkahu.domain.model.UserRoles
import com.yess.cvkahu.ui.auth.AuthUiState
import com.yess.cvkahu.ui.auth.AuthViewModel
import com.yess.cvkahu.ui.auth.LoginScreen
import com.yess.cvkahu.ui.auth.RegisterScreen
import com.yess.cvkahu.ui.owner.CitasDuenioScreen
import com.yess.cvkahu.ui.owner.CitasDuenioViewModel
import com.yess.cvkahu.ui.owner.MisMascotasScreen
import com.yess.cvkahu.ui.vet.CitasAgendadasVetScreen
import com.yess.cvkahu.ui.vet.CitasVetViewModel
import com.yess.cvkahu.ui.vet.DashboardVetScreen

@Composable
fun KahuNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val container = (context.applicationContext as KahuApplication).container
    val factory = remember(container) { ViewModelFactory(container) }
    val authViewModel: AuthViewModel = viewModel(factory = factory)
    val authState by authViewModel.uiState.collectAsState()
    val start = remember { homeRouteForRole((authViewModel.uiState.value as? AuthUiState.Success)?.user?.role) ?: "login" }

    val logout: () -> Unit = {
        authViewModel.logout {
            navController.navigate("login") {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    val onAuthenticated: (String) -> Unit = { role ->
        homeRouteForRole(role)?.let { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController, startDestination = start) {
        composable("login") {
            LoginScreen(authViewModel, onAuthenticated, onNavigateToRegister = {
                authViewModel.clearError()
                navController.navigate("register") { launchSingleTop = true }
            })
        }
        composable("register") {
            RegisterScreen(authViewModel, onAuthenticated, onNavigateBack = {
                authViewModel.clearError()
                navController.popBackStack()
            })
        }
        navigation(startDestination = "mis_mascotas", route = "owner") {
            composable("mis_mascotas") { entry ->
                ProtectedContent(authState, authViewModel.getToken(), UserRoles.OWNER, logout) {
                    val graphEntry = remember(entry) { navController.getBackStackEntry("owner") }
                    val vm: CitasDuenioViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = factory)
                    MisMascotasScreen(vm, onNavigateToAppointments = {
                        navController.navigate("citas_duenio") { launchSingleTop = true }
                    }, onLogout = logout)
                }
            }
            composable("citas_duenio") { entry ->
                ProtectedContent(authState, authViewModel.getToken(), UserRoles.OWNER, logout) {
                    val graphEntry = remember(entry) { navController.getBackStackEntry("owner") }
                    val vm: CitasDuenioViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = factory)
                    CitasDuenioScreen(vm, onBackClick = { navController.popBackStack() })
                }
            }
        }
        navigation(startDestination = "dashboard_vet", route = "vet") {
            composable("dashboard_vet") {
                ProtectedContent(authState, authViewModel.getToken(), UserRoles.VET, logout) {
                    DashboardVetScreen(
                        onNavigateToAppointments = { navController.navigate("citas_vet") { launchSingleTop = true } },
                        onLogout = logout
                    )
                }
            }
            composable("citas_vet") { entry ->
                ProtectedContent(authState, authViewModel.getToken(), UserRoles.VET, logout) {
                    val graphEntry = remember(entry) { navController.getBackStackEntry("vet") }
                    val vm: CitasVetViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = factory)
                    CitasAgendadasVetScreen(vm, onBackClick = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun ProtectedContent(
    state: AuthUiState, token: String?, role: String, onUnauthorized: () -> Unit, content: @Composable () -> Unit
) {
    if (state is AuthUiState.Success && state.user.role == role && !token.isNullOrBlank()) {
        content()
    } else {
        LaunchedEffect(Unit) { onUnauthorized() }
    }
}
