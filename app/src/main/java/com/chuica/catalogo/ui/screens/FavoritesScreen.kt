package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chuica.catalogo.data.sample.SampleCatalog
import com.chuica.catalogo.ui.components.EmptyState
import com.chuica.catalogo.ui.components.ProductCard
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.TextMuted

@Composable
fun FavoritesScreen(
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val products = remember(favoriteIds) {
        SampleCatalog.products.filter { it.id in favoriteIds }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    text = "Favoritos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OilerNavy,
                )
                Text(
                    text = if (products.size == 1) {
                        "1 producto guardado"
                    } else {
                        "${products.size} productos guardados"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        if (products.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = "Aún no tienes favoritos",
                    subtitle = "Toca el corazón de cualquier producto y aparecerá aquí.",
                    actionLabel = "Explorar productos",
                    onAction = onExplore,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            items(products, key = { it.id }) { product ->
                val category = SampleCatalog.category(product.categoryId)
                val brand = SampleCatalog.brand(product.brandId)
                if (category != null && brand != null) {
                    ProductCard(
                        product = product,
                        category = category,
                        brand = brand,
                        isFavorite = true,
                        onToggleFavorite = { onToggleFavorite(product.id) },
                        onClick = { onOpenProduct(product.id) },
                    )
                }
            }
        }
    }
}
