package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chuica.catalogo.data.favorites.FavoritesStore
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.repository.CatalogMeta
import com.chuica.catalogo.data.repository.CatalogRepository
import com.chuica.catalogo.ui.components.EmptyState
import com.chuica.catalogo.ui.components.ErrorState
import com.chuica.catalogo.ui.components.LoadingState
import com.chuica.catalogo.ui.components.ProductCard
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.state.UiLoad
import com.chuica.catalogo.ui.state.toUserMessage
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.TextMuted
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    meta: CatalogMeta,
    repository: CatalogRepository,
    favorites: FavoritesStore,
    dataVersion: Int,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenProduct: (ProductViewer) -> Unit,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Esta pantalla sí depende de la lista completa de favoritos: es su contenido.
    val favoriteIds by favorites.ids
    var refreshKey by remember { mutableIntStateOf(0) }

    // Los favoritos guardan solo IDs; los productos se piden a Supabase.
    val state by produceState<UiLoad<List<Product>>>(
        initialValue = UiLoad.Loading,
        favoriteIds,
        refreshKey,
        dataVersion,
    ) {
        value = if (favoriteIds.isEmpty()) {
            UiLoad.Ready(emptyList())
        } else {
            try {
                UiLoad.Ready(repository.productsByIds(favoriteIds))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiLoad.Error(e.toUserMessage())
            }
        }
    }

    val favoritesRefreshing = state is UiLoad.Loading && favoriteIds.isNotEmpty()

    PullToRefreshBox(
        isRefreshing = isRefreshing || favoritesRefreshing,
        onRefresh = {
            onRefresh()
            refreshKey++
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
            Column {
                Text(
                    text = "Favoritos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OilerNavy,
                )
                val subtitle = when (val current = state) {
                    is UiLoad.Ready -> if (current.data.size == 1) {
                        "1 producto guardado"
                    } else {
                        "${current.data.size} productos guardados"
                    }

                    else -> "Tus dulces guardados en este dispositivo"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        if (favoriteIds.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                EmptyState(
                    icon = ChuicaIcons.FavoriteBorder,
                    title = "Aún no tienes favoritos",
                    subtitle = "Toca el corazón de cualquier producto y aparecerá aquí.",
                    actionLabel = "Explorar productos",
                    onAction = onExplore,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            when (val current = state) {
                is UiLoad.Loading -> {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "loading") {
                        LoadingState(message = "Cargando tus favoritos...")
                    }
                }

                is UiLoad.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "error") {
                        ErrorState(
                            message = current.message,
                            onRetry = { refreshKey++ },
                            title = "No se pudieron cargar los favoritos",
                        )
                    }
                }

                is UiLoad.Ready -> {
                    if (current.data.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                            EmptyState(
                                icon = ChuicaIcons.FavoriteBorder,
                                title = "Tus favoritos ya no están disponibles",
                                subtitle = "Los productos guardados fueron eliminados del catálogo.",
                                actionLabel = "Explorar productos",
                                onAction = onExplore,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        items(current.data, key = { it.id }) { product ->
                            val category = meta.category(product.categoryId)
                            val brand = meta.brand(product.brandId)
                            if (category != null && brand != null) {
                                ProductCard(
                                    product = product,
                                    category = category,
                                    brand = brand,
                                    isFavorite = true,
                                    onToggleFavorite = { favorites.toggle(product.id) },
                                    onClick = {
                                        onOpenProduct(
                                            ProductViewer(
                                                initialProducts = current.data,
                                                initialIndex = current.data.indexOf(product),
                                            )
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
