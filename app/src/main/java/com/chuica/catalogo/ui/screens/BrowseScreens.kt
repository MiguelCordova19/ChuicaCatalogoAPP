package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chuica.catalogo.data.repository.CatalogMeta
import com.chuica.catalogo.ui.components.BrandCard
import com.chuica.catalogo.ui.components.CandyTypeCard
import com.chuica.catalogo.ui.components.CategoryTile
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.TextMuted

@Composable
private fun BrowseHeader(
    title: String,
    subtitle: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
) {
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
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = OilerNavy,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
    }
}

@Composable
fun CategoriesScreen(
    meta: CatalogMeta,
    onOpenCategory: (String) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
            BrowseHeader(
                title = "Categorías",
                subtitle = "Explora el catálogo por tipo de producto",
                canGoBack = canGoBack,
                onBack = onBack,
            )
        }
        items(meta.categories, key = { it.id }, contentType = { "category" }) { category ->
            CategoryTile(
                category = category,
                onClick = { onOpenCategory(category.id) },
                productCount = meta.productCount(category.id),
            )
        }
    }
}

@Composable
fun CandyTypesScreen(
    meta: CatalogMeta,
    onOpenType: (String) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 250.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
            BrowseHeader(
                title = "Tipos de dulce",
                subtitle = "Chocolates, gomitas, paletas y más",
                canGoBack = canGoBack,
                onBack = onBack,
            )
        }
        items(meta.types, key = { it.id }, contentType = { "type" }) { type ->
            val category = meta.category(type.categoryId)
            if (category != null) {
                CandyTypeCard(
                    type = type,
                    category = category,
                    onClick = { onOpenType(type.id) },
                    count = meta.productCountByType(type.id),
                )
            }
        }
    }
}

@Composable
fun BrandsScreen(
    meta: CatalogMeta,
    onOpenBrand: (String) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
            BrowseHeader(
                title = "Marcas",
                subtitle = "Encuentra tus marcas favoritas",
                canGoBack = canGoBack,
                onBack = onBack,
            )
        }
        items(meta.brands, key = { it.id }, contentType = { "brand" }) { brand ->
            BrandCard(
                brand = brand,
                onClick = { onOpenBrand(brand.id) },
                count = meta.productCountByBrand(brand.id),
            )
        }
    }
}
