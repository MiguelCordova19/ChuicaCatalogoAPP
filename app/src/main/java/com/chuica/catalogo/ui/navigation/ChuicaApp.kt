package com.chuica.catalogo.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.chuica.catalogo.data.favorites.FavoritesStore
import com.chuica.catalogo.data.model.ProductFilter
import com.chuica.catalogo.ui.components.BottomBarItem
import com.chuica.catalogo.ui.components.FloatingBottomBar
import com.chuica.catalogo.ui.screens.BrandsScreen
import com.chuica.catalogo.ui.screens.CandyTypesScreen
import com.chuica.catalogo.ui.screens.CategoriesScreen
import com.chuica.catalogo.ui.screens.FavoritesScreen
import com.chuica.catalogo.ui.screens.HomeScreen
import com.chuica.catalogo.ui.screens.ProductDetailDialog
import com.chuica.catalogo.ui.screens.ProductsScreen
import com.chuica.catalogo.ui.screens.UpdatesScreen
import com.chuica.catalogo.ui.theme.AppBackground

sealed interface Destination {
    data object Home : Destination
    data object Products : Destination
    data object Categories : Destination
    data object Types : Destination
    data object Brands : Destination
    data object Favorites : Destination
    data object Updates : Destination
}

private data class BottomSection(
    val destination: Destination,
    val item: BottomBarItem,
)

private val bottomSections = listOf(
    BottomSection(Destination.Home, BottomBarItem("Inicio", Icons.Rounded.Home)),
    BottomSection(Destination.Products, BottomBarItem("Productos", Icons.Rounded.Storefront)),
    BottomSection(Destination.Favorites, BottomBarItem("Favoritos", Icons.Rounded.Favorite)),
    BottomSection(Destination.Updates, BottomBarItem("Sync", Icons.Rounded.Sync)),
)

@Composable
fun ChuicaApp() {
    val context = LocalContext.current
    val favorites = remember { FavoritesStore(context) }
    val favoriteIds by favorites.ids

    val backStack = remember { mutableStateListOf<Destination>(Destination.Home) }
    var filter by remember { mutableStateOf(ProductFilter()) }
    var lastSyncLabel by rememberSaveable { mutableStateOf("Hoy, 08:12") }
    var selectedProductId by rememberSaveable { mutableStateOf<String?>(null) }

    val current = backStack.last()

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun navigateTo(destination: Destination) {
        backStack.add(destination)
    }

    fun openProducts(newFilter: ProductFilter) {
        filter = newFilter
        if (backStack.last() != Destination.Products) {
            backStack.add(Destination.Products)
        }
    }

    fun selectSection(destination: Destination) {
        if (destination == Destination.Products) filter = ProductFilter()
        backStack.clear()
        backStack.add(destination)
    }

    fun openProduct(productId: String) {
        selectedProductId = productId
    }

    BackHandler(enabled = backStack.size > 1 && selectedProductId == null) { goBack() }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = AppBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            FloatingBottomBar(
                items = bottomSections.map { it.item },
                selectedIndex = bottomSections.indexOfFirst { it.destination == current },
                onSelect = { index -> selectSection(bottomSections[index].destination) },
            )
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (current) {
                Destination.Home -> HomeScreen(
                    lastSyncLabel = lastSyncLabel,
                    favoriteIds = favoriteIds,
                    onToggleFavorite = favorites::toggle,
                    onOpenUpdates = { navigateTo(Destination.Updates) },
                    onOpenProducts = { openProducts(ProductFilter()) },
                    onOpenCategory = { openProducts(ProductFilter(categoryId = it)) },
                    onOpenType = { openProducts(ProductFilter(typeId = it)) },
                    onOpenBrand = { openProducts(ProductFilter(brandId = it)) },
                    onOpenProduct = { openProduct(it) },
                    onSeeAllCategories = { navigateTo(Destination.Categories) },
                    onSeeAllTypes = { navigateTo(Destination.Types) },
                    onSeeAllBrands = { navigateTo(Destination.Brands) },
                )

                Destination.Products -> ProductsScreen(
                    filter = filter,
                    onFilterChange = { filter = it },
                    favoriteIds = favoriteIds,
                    onToggleFavorite = favorites::toggle,
                    onOpenProduct = { openProduct(it) },
                    canGoBack = backStack.size > 1,
                    onBack = { goBack() },
                )

                Destination.Categories -> CategoriesScreen(
                    onOpenCategory = { openProducts(ProductFilter(categoryId = it)) },
                    canGoBack = backStack.size > 1,
                    onBack = { goBack() },
                )

                Destination.Types -> CandyTypesScreen(
                    onOpenType = { openProducts(ProductFilter(typeId = it)) },
                    canGoBack = backStack.size > 1,
                    onBack = { goBack() },
                )

                Destination.Brands -> BrandsScreen(
                    onOpenBrand = { openProducts(ProductFilter(brandId = it)) },
                    canGoBack = backStack.size > 1,
                    onBack = { goBack() },
                )

                Destination.Favorites -> FavoritesScreen(
                    favoriteIds = favoriteIds,
                    onToggleFavorite = favorites::toggle,
                    onOpenProduct = { openProduct(it) },
                    onExplore = { openProducts(ProductFilter()) },
                )

                Destination.Updates -> UpdatesScreen(
                    lastSyncLabel = lastSyncLabel,
                    onSynced = { lastSyncLabel = it },
                    canGoBack = backStack.size > 1,
                    onBack = { goBack() },
                )
            }
        }
    }

    selectedProductId?.let { productId ->
        ProductDetailDialog(
            productId = productId,
            favoriteIds = favoriteIds,
            onToggleFavorite = favorites::toggle,
            onOpenCategory = { categoryId ->
                selectedProductId = null
                openProducts(ProductFilter(categoryId = categoryId))
            },
            onOpenType = { typeId ->
                selectedProductId = null
                openProducts(ProductFilter(typeId = typeId))
            },
            onOpenBrand = { brandId ->
                selectedProductId = null
                openProducts(ProductFilter(brandId = brandId))
            },
            onDismiss = { selectedProductId = null },
        )
    }
}
