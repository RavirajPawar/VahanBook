package com.vahanbook.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.vahanbook.app.auth.AuthViewModel
import com.vahanbook.app.data.repository.VahanBookRepository
import com.vahanbook.app.ui.analytics.AnalyticsViewModel
import com.vahanbook.app.ui.auth.BiometricLockScreen
import com.vahanbook.app.ui.auth.LoginScreen
import com.vahanbook.app.ui.capital.CapitalViewModel
import com.vahanbook.app.ui.inventory.AddEditVehicleScreen
import com.vahanbook.app.ui.inventory.InventoryScreen
import com.vahanbook.app.ui.inventory.InventoryViewModel

object VahanBookRoutes {
    const val LOGIN = "login"
    const val BIOMETRIC_LOCK = "biometric_lock"
    const val WORKSPACE = "workspace"
    const val MAIN = "main"
    const val VEHICLE_DETAIL = "vehicle_detail/{vehicleId}"
    const val ADD_EDIT_VEHICLE = "add_edit_vehicle?vehicleId={vehicleId}"

    fun vehicleDetail(vehicleId: String): String = "vehicle_detail/$vehicleId"

    fun addEditVehicle(vehicleId: String? = null): String {
        return if (vehicleId.isNullOrBlank()) {
            "add_edit_vehicle"
        } else {
            "add_edit_vehicle?vehicleId=$vehicleId"
        }
    }
}

private enum class MainTab(
    val label: String,
    val icon: ImageVector
) {
    INVENTORY("Inventory", Icons.Outlined.TwoWheeler),
    CAPITAL("Capital", Icons.Outlined.AccountBalanceWallet),
    ANALYTICS("Analytics", Icons.Outlined.BarChart)
}

@Composable
fun VahanBookNavHost(
    authViewModel: AuthViewModel,
    repository: VahanBookRepository,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val authState by authViewModel.uiState.collectAsState()

    val startDestination = remember {
        when {
            !authState.isAuthenticated -> VahanBookRoutes.LOGIN
            !authState.isUnlocked -> VahanBookRoutes.BIOMETRIC_LOCK
            else -> VahanBookRoutes.WORKSPACE
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(authState.isAuthenticated, authState.isUnlocked, currentRoute) {
        when {
            !authState.isAuthenticated -> {
                if (currentRoute != VahanBookRoutes.LOGIN) {
                    navController.navigate(VahanBookRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            authState.isAuthenticated && authState.isUnlocked -> {
                if (currentRoute == VahanBookRoutes.LOGIN ||
                    currentRoute == VahanBookRoutes.BIOMETRIC_LOCK
                ) {
                    navController.navigate(VahanBookRoutes.WORKSPACE) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(route = VahanBookRoutes.LOGIN) {
            LoginScreen(
                uiState = authState,
                onSignIn = authViewModel::signIn,
                onSendPasswordReset = authViewModel::sendPasswordReset,
                onClearMessages = authViewModel::clearMessages
            )
        }

        composable(route = VahanBookRoutes.BIOMETRIC_LOCK) {
            BiometricLockScreen(
                userEmail = authState.userEmail,
                errorMessage = authState.errorMessage,
                onUnlocked = authViewModel::onBiometricUnlocked,
                onBiometricError = authViewModel::onBiometricError,
                onNoDeviceLockFallback = {
                    authViewModel.fallbackToPasswordLogin()
                },
                onSignOut = authViewModel::signOut
            )
        }

        navigation(
            route = VahanBookRoutes.WORKSPACE,
            startDestination = VahanBookRoutes.MAIN
        ) {
            composable(route = VahanBookRoutes.MAIN) { backStackEntry ->
                val workspaceEntry = remember(backStackEntry) {
                    navController.getBackStackEntry(VahanBookRoutes.WORKSPACE)
                }
                val inventoryViewModel: InventoryViewModel = viewModel(
                    viewModelStoreOwner = workspaceEntry,
                    factory = InventoryViewModel.provideFactory(repository)
                )
                val capitalViewModel: CapitalViewModel = viewModel(
                    viewModelStoreOwner = workspaceEntry,
                    factory = CapitalViewModel.provideFactory(repository)
                )
                val analyticsViewModel: AnalyticsViewModel = viewModel(
                    viewModelStoreOwner = workspaceEntry,
                    factory = AnalyticsViewModel.provideFactory(repository)
                )

                MainScaffold(
                    authViewModel = authViewModel,
                    inventoryViewModel = inventoryViewModel,
                    capitalViewModel = capitalViewModel,
                    analyticsViewModel = analyticsViewModel,
                    onVehicleClick = { vehicleId ->
                        navController.navigate(VahanBookRoutes.vehicleDetail(vehicleId))
                    },
                    onAddVehicleClick = {
                        navController.navigate(VahanBookRoutes.addEditVehicle())
                    }
                )
            }

            composable(
                route = VahanBookRoutes.VEHICLE_DETAIL,
                arguments = listOf(
                    navArgument("vehicleId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val vehicleId = backStackEntry.arguments?.getString("vehicleId").orEmpty()
                // TODO(Phase 5): Replace with VehicleDetailScreen
                VehicleDetailPlaceholder(
                    vehicleId = vehicleId,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = VahanBookRoutes.ADD_EDIT_VEHICLE,
                arguments = listOf(
                    navArgument("vehicleId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val workspaceEntry = remember(backStackEntry) {
                    navController.getBackStackEntry(VahanBookRoutes.WORKSPACE)
                }
                val inventoryViewModel: InventoryViewModel = viewModel(
                    viewModelStoreOwner = workspaceEntry,
                    factory = InventoryViewModel.provideFactory(repository)
                )
                val vehicleId = backStackEntry.arguments?.getString("vehicleId")

                AddEditVehicleScreen(
                    vehicleId = vehicleId,
                    inventoryViewModel = inventoryViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun MainScaffold(
    authViewModel: AuthViewModel,
    inventoryViewModel: InventoryViewModel,
    capitalViewModel: CapitalViewModel,
    analyticsViewModel: AnalyticsViewModel,
    onVehicleClick: (String) -> Unit,
    onAddVehicleClick: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.INVENTORY) }

    // Reference viewModels here so Phase 5 & Phase 6 screens slot in without changing NavHost signature.
    @Suppress("UNUSED_EXPRESSION")
    capitalViewModel
    @Suppress("UNUSED_EXPRESSION")
    analyticsViewModel

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                MainTab.INVENTORY -> {
                    InventoryScreen(
                        inventoryViewModel = inventoryViewModel,
                        authViewModel = authViewModel,
                        onVehicleClick = onVehicleClick,
                        onAddVehicleClick = onAddVehicleClick
                    )
                }

                MainTab.CAPITAL -> {
                    // TODO(Phase 5): Replace with CapitalScreen
                    TabPlaceholderScreen(
                        title = "Capital Pool",
                        subtitle = "Cashbook, partner payouts, and pool balance coming in Phase 5."
                    )
                }

                MainTab.ANALYTICS -> {
                    // TODO(Phase 6): Replace with AnalyticsScreen
                    TabPlaceholderScreen(
                        title = "Analytics",
                        subtitle = "Profit split, cost charts, and aging watchlist coming in Phase 6."
                    )
                }
            }
        }
    }
}

@Composable
private fun TabPlaceholderScreen(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleDetailPlaceholder(
    vehicleId: String,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vehicle Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Vehicle Detail Placeholder",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Vehicle ID: $vehicleId",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
