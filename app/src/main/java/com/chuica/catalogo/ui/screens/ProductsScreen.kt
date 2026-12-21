package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.chuica.catalogo.data.favorites.FavoritesStore
import com.chuica.catalogo.data.favorites.rememberFavorite
import com.chuica.catalogo.data.model.ProductFilter
import com.chuica.catalogo.data.model.ProductSort
import com.chuica.catalogo.data.repository.CatalogMeta
import com.chuica.catalogo.data.repository.CatalogRepository
import com.chuica.catalogo.ui.components.EmptyState
import com.chuica.catalogo.ui.components.ErrorState
import com.chuica.catalogo.ui.components.FilterMenuChip
import com.chuica.catalogo.ui.components.LoadingState
import com.chuica.catalogo.ui.components.ProductCard
import com.chuica.catalogo.ui.components.QuickChip
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.state.ProductsViewModel
import com.chuica.catalogo.ui.state.productsViewModelFactory
import com.chuica.catalogo.ui.state.toUserMessage
import com.chuica.catalogo.ui.theme.CardBorder
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted
import kotlinx.coroutines.delay

/**
 * Petición de navegación hacia Productos con un filtro inicial.
 * El [id] cambia en cada petición nueva; así la pantalla se reinicia solo
 * cuando realmente se pidió un filtro distinto.
 */
data class ProductFilterRequest(
    val id: Long,
    val filter: ProductFilter,
)

private const val SEARCH_DEBOUNCE_MS = 250L

private val ProductFilterSaver = listSaver<ProductFilter, Any?>(
    save = {
        listOf(it.query, it.categoryId, it.typeId, it.brandId, it.onlyFavorites, it.sort.name)
    },
    restore = {
        ProductFilter(
            query = it[0] as String,
            categoryId = it[1] as String?,
            typeId = it[2] as String?,
            brandId = it[3] as String?,
            onlyFavorites = it[4] as Boolean,
            sort = ProductSort.valueOf(it[5] as String),
        )
    },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    initialFilter: ProductFilter,
    meta: CatalogMeta,
    repository: CatalogRepository,
    favorites: FavoritesStore,
    dataVersion: Int,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenProduct: (ProductViewer) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ProductsViewModel = viewModel(factory = productsViewModelFactory(repository))

    // El filtro vive en esta pantalla, no en la raíz de la app: cambiar una
    // categoría u orden ya no recompone la navegación ni la barra inferior.
    var filter by rememberSaveable(stateSaver = ProductFilterSaver) {
        mutableStateOf(initialFilter)
    }
    // Texto visible del buscador. Se lee dentro del campo de búsqueda, así que
    // escribir solo recompone el campo, no la grilla.
    val queryInput = rememberSaveable { mutableStateOf(initialFilter.query) }
    // Texto ya aplicado al filtro, con pequeño retardo (debounce).
    var debouncedQuery by rememberSaveable { mutableStateOf(initialFilter.query) }

    val effectiveFilter = remember(filter, debouncedQuery) {
        filter.copy(query = debouncedQuery)
    }

    val category = meta.category(effectiveFilter.categoryId)
    val type = meta.type(effectiveFilter.typeId)
    val brand = meta.brand(effectiveFilter.brandId)

    val title = when {
        type != null -> type.name
        category != null -> category.name
        brand != null -> brand.name
        else -> "Productos"
    }

    // Solo se leen los IDs de favoritos si el filtro pide "solo favoritos".
    val favoriteIds = if (effectiveFilter.onlyFavorites) favorites.ids.value else null

    // Paging 3: la grilla pide páginas de 20 productos a Supabase a medida que
    // el usuario baja. El flujo se recuerda por filtro para no reiniciar la
    // carga en cada recomposición.
    val pagingFlow = remember(effectiveFilter, favoriteIds) {
        viewModel.pagingFlow(effectiveFilter, favoriteIds.orEmpty())
    }
    val results = pagingFlow.collectAsLazyPagingItems()
    val totalProducts by viewModel.totalProducts.collectAsStateWithLifecycle()

    // Cuando el catálogo se sincroniza (auto-refresh, al volver a la app o al
    // deslizar hacia abajo) se refresca la grilla para mostrar productos nuevos.
    var seenDataVersion by remember { mutableIntStateOf(dataVersion) }
    LaunchedEffect(dataVersion) {
        if (dataVersion != seenDataVersion) {
            seenDataVersion = dataVersion
            results.refresh()
        }
    }

    val typesForCategory = if (category != null) {
        meta.typesOf(category.id)
    } else {
        meta.types
    }

    val hasActiveFilters = effectiveFilter.categoryId != null || effectiveFilter.typeId != null ||
        effectiveFilter.brandId != null || debouncedQuery.isNotEmpty()

    fun clearFilters() {
        filter = ProductFilter()
        queryInput.value = ""
        debouncedQuery = ""
    }

    val pagingRefreshing = results.loadState.refresh is LoadState.Loading && results.itemCount > 0

    PullToRefreshBox(
        isRefreshing = isRefreshing || pagingRefreshing,
        onRefresh = {
            onRefresh()
            results.refresh()
        },
        modifier = modifier.fillMaxSize(),
    ) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canGoBack) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = ChuicaIcons.ArrowBack,
                            contentDescription = "Volver",
                            tint = OilerNavy,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OilerNavy,
                    )
                    Text(
                        text = totalProducts?.let { count ->
                            if (count == 1) "1 producto en el catálogo"
                            else "$count productos en el catálogo"
                        } ?: "Cargando catálogo...",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, contentType = "search") {
            ProductSearchField(
                queryState = queryInput,
                onSearch = { debouncedQuery = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }, contentType = "categories") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickChip(
                        label = "Todas",
                        selected = filter.categoryId == null,
                        onClick = {
                            filter = filter.copy(categoryId = null, typeId = null)
                        },
                    )
                }
                items(meta.categories, key = { it.id }) { item ->
                    val selected = filter.categoryId == item.id
                    QuickChip(
                        label = item.name,
                        selected = selected,
                        onClick = {
                            filter = filter.copy(
                                categoryId = if (selected) null else item.id,
                                typeId = null,
                            )
                        },
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, contentType = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterMenuChip(
                    label = "Tipo: ${type?.name ?: "Todos"}",
                    active = filter.typeId != null,
                ) { dismiss ->
                    DropdownMenuItem(
                        text = { Text("Todos los tipos") },
                        onClick = {
                            filter = filter.copy(typeId = null)
                            dismiss()
                        },
                    )
                    typesForCategory.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.name) },
                            onClick = {
                                filter = filter.copy(typeId = item.id)
                                dismiss()
                            },
                        )
                    }
                }

                FilterMenuChip(
                    label = "Marca: ${brand?.name ?: "Todas"}",
                    active = filter.brandId != null,
                ) { dismiss ->
                    DropdownMenuItem(
                        text = { Text("Todas las marcas") },
                        onClick = {
                            filter = filter.copy(brandId = null)
                            dismiss()
                        },
                    )
                    meta.brands.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.name) },
                            onClick = {
                                filter = filter.copy(brandId = item.id)
                                dismiss()
                            },
                        )
                    }
                }

                FilterMenuChip(
                    label = "Orden: ${filter.sort.label}",
                    active = filter.sort != ProductSort.RECOMMENDED && filter.sort != ProductSort.NAME,
                ) { dismiss ->
                    ProductSort.menuEntries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(sort.label) },
                            onClick = {
                                filter = filter.copy(sort = sort)
                                dismiss()
                            },
                        )
                    }
                }

                if (hasActiveFilters) {
                    QuickChip(
                        label = "Limpiar filtros",
                        selected = false,
                        onClick = { clearFilters() },
                    )
                }
            }
        }

        if (results.itemCount == 0) {
            item(span = { GridItemSpan(maxLineSpan) }, contentType = "state") {
                when (val refresh = results.loadState.refresh) {
                    is LoadState.Loading -> LoadingState()

                    is LoadState.Error -> ErrorState(
                        message = refresh.error.toUserMessage(),
                        onRetry = { results.retry() },
                        title = "No se pudo cargar el catálogo",
                    )

                    is LoadState.NotLoading -> EmptyState(
                        icon = ChuicaIcons.Search,
                        title = if (hasActiveFilters) "Sin resultados" else "Aún no hay productos",
                        subtitle = if (hasActiveFilters) {
                            "Prueba con otro nombre o cambia los filtros."
                        } else {
                            "Agrega dulces desde el dashboard de CHUICA para verlos aquí."
                        },
                        actionLabel = if (hasActiveFilters) "Ver todo el catálogo" else null,
                        onAction = if (hasActiveFilters) ({ clearFilters() }) else null,
                        modifier = Modifier.height(320.dp),
                    )
                }
            }
        } else {
            items(
                count = results.itemCount,
                key = results.itemKey { product -> product.id },
                contentType = results.itemContentType { "product" },
            ) { index ->
                val product = results[index]
                if (product != null) {
                    val productCategory = meta.category(product.categoryId)
                    val productBrand = meta.brand(product.brandId)
                    if (productCategory != null && productBrand != null) {
                        val isFavorite by favorites.rememberFavorite(product.id)
                        ProductCard(
                            product = product,
                            category = productCategory,
                            brand = productBrand,
                            isFavorite = isFavorite,
                            onToggleFavorite = { favorites.toggle(product.id) },
                            onClick = {
                                // El detalle recorre los productos ya cargados
                                // en la grilla y sigue pidiendo páginas al
                                // acercarse al final.
                                val loaded = results.itemSnapshotList.items
                                val start = loaded.indexOfFirst { it.id == product.id }
                                    .takeIf { it >= 0 } ?: index
                                val viewerFilter = effectiveFilter.copy(
                                    onlyIds = if (effectiveFilter.onlyFavorites) {
                                        favorites.ids.value
                                    } else {
                                        null
                                    },
                                )
                                onOpenProduct(
                                    ProductViewer(
                                        initialProducts = loaded,
                                        initialIndex = start,
                                        initialTotal = totalProducts ?: loaded.size,
                                        fetchNextPage = { offset, limit ->
                                            repository.productsPage(viewerFilter, limit, offset)
                                        },
                                    )
                                )
                            },
                        )
                    }
                }
            }

            // Pie de la grilla: indicador al pedir la siguiente página o error
            // con opción de reintentar sin perder lo ya cargado.
            when (val append = results.loadState.append) {
                is LoadState.Loading -> {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "append_loading") {
                        LoadingState(message = "Cargando más productos...")
                    }
                }

                is LoadState.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "append_error") {
                        ErrorState(
                            message = append.error.toUserMessage(),
                            onRetry = { results.retry() },
                            title = "No se pudieron cargar más productos",
                        )
                    }
                }

                is LoadState.NotLoading -> Unit
            }
        }
    }
    }
}

/**
 * Campo de búsqueda aislado: el texto que se escribe vive aquí y solo se avisa
 * a la pantalla cuando el usuario deja de teclear un momento.
 */
@Composable
private fun ProductSearchField(
    queryState: MutableState<String>,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val query = queryState.value
    val currentOnSearch by rememberUpdatedState(onSearch)

    LaunchedEffect(query) {
        // Al borrar se aplica al instante; al escribir se espera un momento
        // para no consultar a Supabase en cada tecla.
        if (query.isNotEmpty()) delay(SEARCH_DEBOUNCE_MS)
        currentOnSearch(query)
    }

    OutlinedTextField(
        value = query,
        onValueChange = { queryState.value = it },
        modifier = modifier,
        placeholder = {
            Text(
                text = "Buscar dulces, marcas, tipos...",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = ChuicaIcons.Search,
                contentDescription = null,
                tint = TextMuted,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { queryState.value = "" }) {
                    Icon(
                        imageVector = ChuicaIcons.Close,
                        contentDescription = "Limpiar búsqueda",
                        tint = TextMuted,
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = SunsetOrange,
            unfocusedBorderColor = CardBorder,
            focusedTextColor = OilerNavy,
            unfocusedTextColor = OilerNavy,
        ),
    )
}
