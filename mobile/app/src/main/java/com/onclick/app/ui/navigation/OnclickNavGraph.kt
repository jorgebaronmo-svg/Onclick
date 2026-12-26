package com.onclick.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.onclick.app.core.network.SessionExpiryNotifier
import com.onclick.app.data.model.UserRole
import com.onclick.app.di.AppContainer
import com.onclick.app.ui.screens.admin.AdminCanchasScreen
import com.onclick.app.ui.screens.admin.AdminCanchasViewModel
import com.onclick.app.ui.screens.admin.AdminDashboardScreen
import com.onclick.app.ui.screens.admin.AdminDashboardViewModel
import com.onclick.app.ui.screens.admin.AdminSedesScreen
import com.onclick.app.ui.screens.admin.AdminSedesViewModel
import com.onclick.app.ui.screens.canchadetail.CanchaDetailScreen
import com.onclick.app.ui.screens.canchadetail.CanchaDetailViewModel
import com.onclick.app.ui.screens.home.HomeScreen
import com.onclick.app.ui.screens.home.HomeViewModel
import com.onclick.app.ui.screens.login.LoginScreen
import com.onclick.app.ui.screens.login.LoginViewModel
import com.onclick.app.ui.screens.profile.ProfileScreen
import com.onclick.app.ui.screens.profile.ProfileViewModel
import com.onclick.app.ui.screens.register.RegisterScreen
import com.onclick.app.ui.screens.register.RegisterViewModel
import com.onclick.app.ui.screens.reservas.ReservasScreen
import com.onclick.app.ui.screens.reservas.ReservasViewModel
import com.onclick.app.ui.screens.splash.SplashScreen
import com.onclick.app.ui.screens.splash.SplashViewModel
import com.onclick.app.ui.screens.verify2fa.Verify2faScreen
import com.onclick.app.ui.screens.verify2fa.Verify2faViewModel
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickPrimaryContainer
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextSecondary

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login?email={email}&message={message}"
    const val REGISTER = "register"
    const val VERIFY_2FA = "verify2fa?email={email}&mailSent={mailSent}&expires={expires}&message={message}"
    const val HOME = "home"
    const val RESERVAS = "reservas"
    const val ADMIN_DASHBOARD = "admin/dashboard"
    const val ADMIN_SEDES = "admin/sedes"
    const val ADMIN_CANCHAS = "admin/canchas"
    const val PROFILE = "profile"
    const val CANCHA_DETAIL = "cancha/{id}?nombre={nombre}&sede={sede}&precio={precio}"

    fun login(email: String? = null, message: String? = null): String {
        val e = Uri.encode(email.orEmpty())
        val m = Uri.encode(message.orEmpty())
        return "login?email=$e&message=$m"
    }

    fun verify2fa(email: String, mailSent: Boolean, expires: Int, message: String): String {
        val e = Uri.encode(email)
        val m = Uri.encode(message)
        return "verify2fa?email=$e&mailSent=$mailSent&expires=$expires&message=$m"
    }

    fun canchaDetail(id: Int, nombre: String, sede: String, precio: Int): String {
        val n = Uri.encode(nombre)
        val s = Uri.encode(sede)
        return "cancha/$id?nombre=$n&sede=$s&precio=$precio"
    }
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(Routes.HOME, "Inicio", Icons.Outlined.Home),
    BottomNavItem(Routes.RESERVAS, "Reservas", Icons.Outlined.CalendarMonth),
    BottomNavItem(Routes.PROFILE, "Perfil", Icons.Outlined.Person)
)

@Composable
fun OnclickNavGraph(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val session by container.sessionManager.sessionFlow.collectAsStateWithLifecycle(initialValue = null)
    val isAdmin = session?.user?.userRole == UserRole.ADMINISTRADOR
    val navItems = if (isAdmin) {
        listOf(
            BottomNavItem(Routes.HOME, "Inicio", Icons.Outlined.Home),
            BottomNavItem(Routes.RESERVAS, "Reservas", Icons.Outlined.CalendarMonth),
            BottomNavItem(Routes.ADMIN_DASHBOARD, "Admin", Icons.Outlined.AdminPanelSettings),
            BottomNavItem(Routes.PROFILE, "Perfil", Icons.Outlined.Person)
        )
    } else {
        bottomNavItems
    }
    val showBottomBar = currentRoute in setOf(Routes.HOME, Routes.RESERVAS, Routes.ADMIN_DASHBOARD, Routes.PROFILE)

    // Redirección global ante 401 en cualquier pantalla protegida
    LaunchedEffect(Unit) {
        SessionExpiryNotifier.events.collect { message ->
            navController.navigate(Routes.login(message = message)) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        containerColor = OnclickBackground,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = OnclickSurface,
                    tonalElevation = 4.dp
                ) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OnclickPrimary,
                                selectedTextColor = OnclickPrimary,
                                indicatorColor = OnclickPrimaryContainer,
                                unselectedIconColor = OnclickTextSecondary,
                                unselectedTextColor = OnclickTextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            composable(Routes.SPLASH) {
                val vm: SplashViewModel = viewModel {
                    SplashViewModel(container.sessionManager, container.authRepository)
                }
                SplashScreen(
                    viewModel = vm,
                    onNavigateLogin = {
                        navController.navigate(Routes.login()) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Routes.LOGIN,
                arguments = listOf(
                    navArgument("email") { type = NavType.StringType; defaultValue = "" },
                    navArgument("message") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                val vm: LoginViewModel = viewModel { LoginViewModel(container.authRepository) }
                val prefilledEmail = entry.arguments?.getString("email")?.takeIf { it.isNotBlank() }
                val message = entry.arguments?.getString("message")?.takeIf { it.isNotBlank() }

                LoginScreen(
                    viewModel = vm,
                    prefilledEmail = prefilledEmail,
                    infoMessage = message,
                    onNavigateRegister = { navController.navigate(Routes.REGISTER) },
                    onNavigateOtp = { pending ->
                        navController.navigate(
                            Routes.verify2fa(
                                email = pending.email,
                                mailSent = pending.mailSent,
                                expires = pending.expiresInMinutes,
                                message = pending.message
                            )
                        )
                    }
                )
            }

            composable(Routes.REGISTER) {
                val vm: RegisterViewModel = viewModel { RegisterViewModel(container.authRepository) }
                RegisterScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onRegisterSuccess = { email, msg ->
                        navController.navigate(Routes.login(email = email, message = msg)) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = Routes.VERIFY_2FA,
                arguments = listOf(
                    navArgument("email") { type = NavType.StringType; defaultValue = "" },
                    navArgument("mailSent") { type = NavType.BoolType; defaultValue = true },
                    navArgument("expires") { type = NavType.IntType; defaultValue = 10 },
                    navArgument("message") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                val email = entry.arguments?.getString("email").orEmpty()
                val mailSent = entry.arguments?.getBoolean("mailSent") ?: true
                val expires = entry.arguments?.getInt("expires") ?: 10
                val message = entry.arguments?.getString("message")?.takeIf { it.isNotBlank() }

                val vm: Verify2faViewModel = viewModel {
                    Verify2faViewModel(
                        authRepository = container.authRepository,
                        email = email,
                        mailSent = mailSent,
                        expiresInMinutes = expires,
                        initialMessage = message
                    )
                }
                Verify2faScreen(
                    viewModel = vm,
                    onBackToLogin = { navController.popBackStack() },
                    onVerified = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel {
                    HomeViewModel(container.catalogRepository, container.sessionManager)
                }
                HomeScreen(
                    viewModel = vm,
                    onSelectCancha = { cancha ->
                        navController.navigate(
                            Routes.canchaDetail(
                                id = cancha.id,
                                nombre = cancha.nombre,
                                sede = cancha.sede.orEmpty(),
                                precio = cancha.precio
                            )
                        )
                    }
                )
            }

            composable(
                route = Routes.CANCHA_DETAIL,
                arguments = listOf(
                    navArgument("id") { type = NavType.IntType },
                    navArgument("nombre") { type = NavType.StringType; defaultValue = "Cancha" },
                    navArgument("sede") { type = NavType.StringType; defaultValue = "Onclick" },
                    navArgument("precio") { type = NavType.IntType; defaultValue = 0 }
                )
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 0
                val nombre = entry.arguments?.getString("nombre").orEmpty().ifBlank { "Cancha" }
                val sede = entry.arguments?.getString("sede").orEmpty().ifBlank { "Sede Onclick" }
                val precio = entry.arguments?.getInt("precio") ?: 0

                val vm: CanchaDetailViewModel = viewModel {
                    CanchaDetailViewModel(
                        catalogRepository = container.catalogRepository,
                        reservasRepository = container.reservasRepository,
                        canchaId = id,
                        canchaNombre = nombre,
                        sede = sede,
                        precioHora = precio
                    )
                }
                CanchaDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onGoToReservas = {
                        navController.navigate(Routes.RESERVAS) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.RESERVAS) {
                val vm: ReservasViewModel = viewModel {
                    ReservasViewModel(container.reservasRepository)
                }
                ReservasScreen(
                    viewModel = vm,
                    onExploreCanchas = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(Routes.ADMIN_DASHBOARD) {
                val vm: AdminDashboardViewModel = viewModel {
                    AdminDashboardViewModel(container.adminRepository)
                }
                AdminDashboardScreen(
                    viewModel = vm,
                    onOpenSedes = { navController.navigate(Routes.ADMIN_SEDES) },
                    onOpenCanchas = { navController.navigate(Routes.ADMIN_CANCHAS) }
                )
            }

            composable(Routes.ADMIN_SEDES) {
                val vm: AdminSedesViewModel = viewModel {
                    AdminSedesViewModel(container.adminRepository)
                }
                AdminSedesScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ADMIN_CANCHAS) {
                val vm: AdminCanchasViewModel = viewModel {
                    AdminCanchasViewModel(container.adminRepository)
                }
                AdminCanchasScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PROFILE) {
                val vm: ProfileViewModel = viewModel {
                    ProfileViewModel(container.authRepository, container.sessionManager)
                }
                ProfileScreen(
                    viewModel = vm,
                    onOpenAdminDashboard = {
                        navController.navigate(Routes.ADMIN_DASHBOARD) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenAdminSedes = { navController.navigate(Routes.ADMIN_SEDES) },
                    onOpenAdminCanchas = { navController.navigate(Routes.ADMIN_CANCHAS) },
                    onLoggedOut = {
                        navController.navigate(Routes.login()) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
