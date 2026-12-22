package com.chuica.catalogo.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chuica.catalogo.data.AppContainer
import com.chuica.catalogo.data.favorites.FavoritesStore
import com.chuica.catalogo.data.model.ProductFilter
import com.chuica.catalogo.ui.components.BottomBarItem
import com.chuica.catalogo.ui.components.ErrorState
import com.chuica.catalogo.ui.components.FloatingBottomBar
import com.chuica.catalogo.ui.components.LoadingState
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.screens.BrandsScreen
import com.chuica.catalogo.ui.screens.CandyTypesScreen
import com.chuica.catalogo.ui.screens.CategoriesScreen
import com.chuica.catalogo.ui.screens.FavoritesScreen
import com.chuica.catalogo.ui.screens.HomeScreen
import com.chuica.catalogo.ui.screens.PdfCatalogScreen
import com.chuica.catalogo.ui.screens.ProductDetailScreen
import com.chuica.catalogo.ui.screens.ProductFilterRequest
import com.chuica.catalogo.ui.screens.ProductViewer
import com.chuica.catalogo.ui.screens.ProductsScreen
import com.chuica.catalogo.ui.screens.UpdatesScreen
import com.chuica.catalogo.ui.state.CatalogViewModel
import com.chuica.catalogo.ui.state.UiLoad
import com.chuica.catalogo.ui.state.catalogViewModelFactory
import com.chuica.catalogo.ui.theme.AppBackground
import kotlinx.coroutines.delay

/** Cada cuánto se sincroniza el catálogo mientras la app está visible. */
private const val AUTO_REFRESH_INTERVAL_MS = 30_000L

sealed interface Destination {
    data object Home : Destination
    data object Products : Destination
    data object Categories : Destination
    data object Types : Destination
    data object Brands : Destination
    data object Favorites : Destination
    data object Pdf : Destination
    data object Updates : Destination
}

private data class BottomSection(
    val destination: Destination,
    val item: BottomBarItem,
)

private val bottomSections = listOf(
    BottomSection(Destination.Home, BottomBarItem("Inicio", ChuicaIcons.Home)),
    BottomSection(Destination.Products, BottomBarItem("Productos", ChuicaIcons.Storefront)),
    BottomSection(Destination.Favorites, BottomBarItem("Favoritos", ChuicaIcons.Favorite)),
    BottomSection(Destination.Pdf, BottomBarItem("PDF", ChuicaIcons.PictureAsPdf)),
    BottomSection(Destination.Updates, BottomBarItem("Sync", ChuicaIcons.Sync)),
)

@Composable
fun ChuicaApp(container: AppContainer) {
    val context = LocalContext.current
    // Los favoritos se leen dentro de cada tarjeta, no aquí en la raíz: así
    // marcar un corazón no vuelve a componer toda la app.
    val favorites = remember { FavoritesStore(context) }
    val repository = container.catalogRepository

    // Categorías, tipos y marcas se cargan una sola vez desde Supabase.
    val catalogViewModel: CatalogViewModel =
        viewModel(factory = catalogViewModelFactory(repository, container.realtime))
    val metaState by catalogViewModel.state.collectAsStateWithLifecycle()
    val catalogRefreshing by catalogViewModel.refreshing.collectAsStateWithLifecycle()
    val dataVersion by catalogViewModel.dataVersion.collectAsStateWithLifecycle()

    // Recarga automática: al volver a la app y cada 30 segundos mientras está
    // visible. Las pantallas se actualizan solas cuando cambia dataVersion.
    val lifecycleOwner = LocalLifecycleOwner.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { catalogViewModel.refresh() }
    LaunchedEffect(lifecycleOwner, catalogViewModel) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(AUTO_REFRESH_INTERVAL_MS)
                catalogViewModel.refresh()
            }
        }
    }

    val backStack = remember { mutableStateListOf<Destination>(Destination.Home) }
    // Cada petición de abrir Productos lleva un id propio: un id nuevo reinicia
    // la pantalla con el filtro solicitado; abrir/cerrar el detalle de un
    // producto no lo cambia y conserva búsqueda, filtros y scroll.
    var productRequest by remember {
        mutableStateOf(ProductFilterRequest(0L, ProductFilter()))
    }
    var lastSyncLabel by rememberSaveable { mutableStateOf("Hoy, 08:12") }
    // Sesión del detalle: lista ordenada del listado de origen y posición del
    // producto tocado, para poder deslizar entre productos.
    var productViewer by remember { mutableStateOf<ProductViewer?>(null) }

    val current = backStack.last()

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun navigateTo(destination: Destination) {
        backStack.add(destination)
    }

    fun openProducts(newFilter: ProductFilter) {
        productRequest = ProductFilterRequest(productRequest.id + 1, newFilter)
        if (backStack.last() != Destination.Products) {
            backStack.add(Destination.Products)
        }
    }

    fun selectSection(destination: Destination) {
        if (destination == Destination.Products) {
            productRequest = ProductFilterRequest(productRequest.id + 1, ProductFilter())
        }
        backStack.clear()
        backStack.add(destination)
    }

    BackHandler(enabled = backStack.size > 1 && productViewer == null) { goBack() }
    // Con el detalle abierto, el botón Atrás del sistema vuelve a la pantalla anterior.
    BackHandler(enabled = productViewer != null) { productViewer = null }

    val readyMeta = (metaState as? UiLoad.Ready)?.data
    val viewer = productViewer

    Box(modifier = Modifier.fillMaxSize()) {
        // La navegación principal sigue montada debajo del detalle para no
        // perder scroll, filtros ni páginas ya cargadas al volver.
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                // Con el detalle abierto, la pantalla de abajo queda tapada:
                // se oculta también para lectores de pantalla / accesibilidad.
                .then(
                    if (viewer != null) Modifier.clearAndSetSemantics { }
                    else Modifier
                ),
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
                when (val state = metaState) {
                    is UiLoad.Loading -> LoadingState(modifier = Modifier.align(Alignment.Center))

                    is UiLoad.Error -> ErrorState(
                        message = state.message,
                        onRetry = catalogViewModel::retry,
                        modifier = Modifier.align(Alignment.Center),
                        title = "No se pudo conectar con el catálogo",
                    )

                    is UiLoad.Ready -> {
                        val meta = state.data
                        when (current) {
                            Destination.Home -> HomeScreen(
                                lastSyncLabel = lastSyncLabel,
                                meta = meta,
                                repository = repository,
                                favorites = favorites,
                                dataVersion = dataVersion,
                                isRefreshing = catalogRefreshing,
                                onRefresh = catalogViewModel::refresh,
                                onOpenUpdates = { navigateTo(Destination.Updates) },
                                onOpenProducts = { openProducts(ProductFilter()) },
                                onOpenCategory = { openProducts(ProductFilter(categoryId = it)) },
                                onOpenType = { openProducts(ProductFilter(typeId = it)) },
                                onOpenBrand = { openProducts(ProductFilter(brandId = it)) },
                                onOpenProduct = { productViewer = it },
                                onSeeAllCategories = { navigateTo(Destination.Categories) },
                                onSeeAllTypes = { navigateTo(Destination.Types) },
                                onSeeAllBrands = { navigateTo(Destination.Brands) },
                            )

                            Destination.Products -> key(productRequest.id) {
                                ProductsScreen(
                                    initialFilter = productRequest.filter,
                                    meta = meta,
                                    repository = repository,
                                    favorites = favorites,
                                    dataVersion = dataVersion,
                                    isRefreshing = catalogRefreshing,
                                    onRefresh = catalogViewModel::refresh,
                                    onOpenProduct = { productViewer = it },
                                    canGoBack = backStack.size > 1,
                                    onBack = { goBack() },
                                )
                            }

                            Destination.Categories -> CategoriesScreen(
                                meta = meta,
                                onOpenCategory = { openProducts(ProductFilter(categoryId = it)) },
                                canGoBack = backStack.size > 1,
                                onBack = { goBack() },
                            )

                            Destination.Types -> CandyTypesScreen(
                                meta = meta,
                                onOpenType = { openProducts(ProductFilter(typeId = it)) },
                                canGoBack = backStack.size > 1,
                                onBack = { goBack() },
                            )

                            Destination.Brands -> BrandsScreen(
                                meta = meta,
                                onOpenBrand = { openProducts(ProductFilter(brandId = it)) },
                                canGoBack = backStack.size > 1,
                                onBack = { goBack() },
                            )

                            Destination.Favorites -> FavoritesScreen(
                                meta = meta,
                                repository = repository,
                                favorites = favorites,
                                dataVersion = dataVersion,
                                isRefreshing = catalogRefreshing,
                                onRefresh = catalogViewModel::refresh,
                                onOpenProduct = { productViewer = it },
                                onExplore = { openProducts(ProductFilter()) },
                            )

                            Destination.Pdf -> PdfCatalogScreen(
                                meta = meta,
                                repository = repository,
                            )

                            Destination.Updates -> UpdatesScreen(
                                lastSyncLabel = lastSyncLabel,
                                repository = repository,
                                onSynced = { lastSyncLabel = it },
                                onCatalogDownloaded = catalogViewModel::notifyCatalogChanged,
                                canGoBack = backStack.size > 1,
                                onBack = { goBack() },
                            )
                        }
                    }
                }
            }
        }

        // Detalle del producto a pantalla completa, encima de todo (sin barra inferior).
        if (viewer != null && readyMeta != null) {
            // Cada sesión nueva (producto tocado en otro listado) reinicia el pager.
            key(viewer) {
                ProductDetailScreen(
                    viewer = viewer,
                    meta = readyMeta,
                    favorites = favorites,
                    onOpenCategory = { categoryId ->
                        productViewer = null
                        openProducts(ProductFilter(categoryId = categoryId))
                    },
                    onOpenType = { typeId ->
                        productViewer = null
                        openProducts(ProductFilter(typeId = typeId))
                    },
                    onOpenBrand = { brandId ->
                        productViewer = null
                        openProducts(ProductFilter(brandId = brandId))
                    },
                    onBack = { productViewer = null },
                )
            }
        }
    }
}
