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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chuica.catalogo.data.model.ProductFilter
import com.chuica.catalogo.data.model.ProductSort
import com.chuica.catalogo.data.sample.SampleCatalog
import com.chuica.catalogo.ui.components.EmptyState
import com.chuica.catalogo.ui.components.FilterMenuChip
import com.chuica.catalogo.ui.components.ProductCard
import com.chuica.catalogo.ui.components.QuickChip
import com.chuica.catalogo.ui.theme.CardBorder
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

@Composable
fun ProductsScreen(
    filter: ProductFilter,
    onFilterChange: (ProductFilter) -> Unit,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = SampleCatalog.category(filter.categoryId)
    val type = SampleCatalog.type(filter.typeId)
    val brand = SampleCatalog.brand(filter.brandId)

    val title = when {
        type != null -> type.name
        category != null -> category.name
        brand != null -> brand.name
        else -> "Productos"
    }

    val results = remember(filter, favoriteIds) {
        val base = SampleCatalog.filter(
            query = filter.query,
            categoryId = filter.categoryId,
            typeId = filter.typeId,
            brandId = filter.brandId,
            onlyIds = if (filter.onlyFavorites) favoriteIds else null,
        )
        when (filter.sort) {
            ProductSort.RECOMMENDED -> base.sortedByDescending { it.badge != null }
            ProductSort.NAME -> base.sortedBy { it.name.lowercase() }
            ProductSort.PRICE_LOW -> base.sortedBy { it.price }
            ProductSort.PRICE_HIGH -> base.sortedByDescending { it.price }
            ProductSort.BRAND -> base.sortedBy { SampleCatalog.brand(it.brandId)?.name ?: "" }
        }
    }

    val typesForCategory = if (category != null) {
        SampleCatalog.typesOf(category.id)
    } else {
        SampleCatalog.types
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canGoBack) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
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
                        text = "${results.size} productos en el catálogo",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { onFilterChange(filter.copy(query = it)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Buscar dulces, marcas...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextMuted,
                    )
                },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onFilterChange(filter.copy(query = "")) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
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

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickChip(
                        label = "Todas",
                        selected = filter.categoryId == null,
                        onClick = {
                            onFilterChange(filter.copy(categoryId = null, typeId = null))
                        },
                    )
                }
                items(SampleCatalog.categories) { item ->
                    val selected = filter.categoryId == item.id
                    QuickChip(
                        label = item.name,
                        selected = selected,
                        onClick = {
                            onFilterChange(
                                filter.copy(
                                    categoryId = if (selected) null else item.id,
                                    typeId = null,
                                )
                            )
                        },
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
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
                            onFilterChange(filter.copy(typeId = null))
                            dismiss()
                        },
                    )
                    typesForCategory.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.name) },
                            onClick = {
                                onFilterChange(filter.copy(typeId = item.id))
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
                            onFilterChange(filter.copy(brandId = null))
                            dismiss()
                        },
                    )
                    SampleCatalog.brands.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.name) },
                            onClick = {
                                onFilterChange(filter.copy(brandId = item.id))
                                dismiss()
                            },
                        )
                    }
                }

                FilterMenuChip(
                    label = "Orden: ${filter.sort.label}",
                    active = filter.sort != ProductSort.RECOMMENDED,
                ) { dismiss ->
                    ProductSort.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(sort.label) },
                            onClick = {
                                onFilterChange(filter.copy(sort = sort))
                                dismiss()
                            },
                        )
                    }
                }

                if (filter.categoryId != null || filter.typeId != null ||
                    filter.brandId != null || filter.query.isNotEmpty()
                ) {
                    QuickChip(
                        label = "Limpiar filtros",
                        selected = false,
                        onClick = { onFilterChange(ProductFilter()) },
                    )
                }
            }
        }

        if (results.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Sin resultados",
                    subtitle = "Prueba con otro nombre o cambia los filtros.",
                    actionLabel = "Ver todo el catálogo",
                    onAction = { onFilterChange(ProductFilter()) },
                    modifier = Modifier.height(320.dp),
                )
            }
        } else {
            items(results, key = { it.id }) { product ->
                val productCategory = SampleCatalog.category(product.categoryId)
                val productBrand = SampleCatalog.brand(product.brandId)
                if (productCategory != null && productBrand != null) {
                    ProductCard(
                        product = product,
                        category = productCategory,
                        brand = productBrand,
                        isFavorite = product.id in favoriteIds,
                        onToggleFavorite = { onToggleFavorite(product.id) },
                        onClick = { onOpenProduct(product.id) },
                    )
                }
            }
        }
    }
}
