package com.lowprice.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lowprice.app.domain.ShareInbox
import com.lowprice.app.ui.add.AddRoute
import com.lowprice.app.ui.calculator.CalculatorRoute
import com.lowprice.app.ui.detail.DetailRoute
import com.lowprice.app.ui.home.HomeRoute
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.ui.cart.CartScreen
import com.lowprice.app.ui.cart.CartViewModel
import com.lowprice.app.ui.settings.SettingsRoute
import com.lowprice.app.ui.theme.CanvasWhite
import com.lowprice.app.ui.theme.ChampagneDeep
import com.lowprice.app.ui.theme.ChampagneWash
import com.lowprice.app.ui.theme.MutedInk
import com.lowprice.app.ui.theme.SoftLine
import com.lowprice.app.ui.theme.StrongInk

object Routes {
    const val HOME = "home"
    const val ADD = "add"
    const val CALCULATOR = "calculator"
    const val CART = "cart"
    const val SETTINGS = "settings"
    const val DETAIL = "detail/{productId}"

    fun detail(productId: Long): String = "detail/$productId"
}

private data class TabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val tabs = listOf(
    TabItem(Routes.CART, "购物车", Icons.Rounded.ShoppingCart),
    TabItem(Routes.ADD, "添加", Icons.Rounded.AddCircle),
    TabItem(Routes.HOME, "首页", Icons.Rounded.Home),
    TabItem(Routes.CALCULATOR, "计算", Icons.Rounded.Calculate),
    TabItem(Routes.SETTINGS, "设置", Icons.Rounded.Settings)
)

@Composable
fun LowPriceNavHost(openCart: Boolean, onCartOpened: () -> Unit, onExit: () -> Unit) {
    val cart: CartViewModel = viewModel(factory = rememberAppViewModelFactory())
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val sharedDraft by ShareInbox.draft.collectAsStateWithLifecycle()

    fun returnHome() {
        if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
            navController.navigate(Routes.HOME) { launchSingleTop = true }
        }
    }

    fun showCart() {
        if (navController.currentDestination?.route == Routes.CART) return
        navController.navigate(Routes.CART) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(openCart) {
        if (openCart) {
            showCart()
            onCartOpened()
        }
    }

    LaunchedEffect(sharedDraft) {
        if (!openCart && sharedDraft != null && currentRoute != Routes.ADD) {
            navController.navigate(Routes.ADD) {
                launchSingleTop = true
            }
        }
    }

    val showBottomBar = currentRoute == null ||
        tabs.any { it.route == currentRoute }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                LowPriceBottomBar(
                    selectedRoute = currentRoute ?: Routes.HOME,
                    onSelect = { route ->
                        if (route == Routes.HOME && currentRoute != Routes.HOME) {
                            navController.popBackStack(Routes.HOME, inclusive = false)
                        } else if (route != currentRoute) {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = {
                fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 10 }
            },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = {
                fadeIn(tween(180)) + slideInHorizontally(tween(180)) { -it / 10 }
            },
            popExitTransition = { fadeOut(tween(140)) }
        ) {
            composable(Routes.HOME) {
                HomeRoute(
                    onAddProduct = { navController.navigate(Routes.ADD) },
                    onOpenProduct = { navController.navigate(Routes.detail(it)) },
                    onAddToCart = { product ->
                        cart.addProduct(product)
                        showCart()
                    }
                )
            }

            composable(Routes.ADD) {
                AddRoute(
                    onSaved = { id ->
                        navController.navigate(Routes.detail(id)) {
                            popUpTo(Routes.HOME)
                        }
                    },
                    onBack = {
                        ShareInbox.consume()
                        navController.navigate(Routes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.CALCULATOR) {
                BackHandler { returnHome() }
                CalculatorRoute()
            }

            composable(Routes.CART) {
                BackHandler(onBack = onExit)
                CartScreen(cart, onExit)
            }

            composable(Routes.SETTINGS) {
                BackHandler { returnHome() }
                SettingsRoute()
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("productId") { type = NavType.LongType })
            ) {
                BackHandler { returnHome() }
                DetailRoute(
                    onBack = ::returnHome,
                    onDeleted = ::returnHome,
                    onOpenCalculator = { navController.navigate(Routes.CALCULATOR) },
                    onAddToCart = cart::addProduct
                )
            }
        }
    }
}

@Composable
private fun LowPriceBottomBar(
    selectedRoute: String,
    onSelect: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    BottomTab(
                        tab = tab,
                        selected = tab.route == selectedRoute,
                        onClick = { onSelect(tab.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomTab(
    tab: TabItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(28.dp)
                .background(
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    shape = RoundedCornerShape(50)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
