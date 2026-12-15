package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chuica.catalogo.data.sample.SampleCatalog
import com.chuica.catalogo.ui.components.AdaptiveGrid
import com.chuica.catalogo.ui.components.BannerCarousel
import com.chuica.catalogo.ui.components.BrandRowCard
import com.chuica.catalogo.ui.components.CandyTypeCard
import com.chuica.catalogo.ui.components.CategoryTile
import com.chuica.catalogo.ui.components.LogoMark
import com.chuica.catalogo.ui.components.ProductCard
import com.chuica.catalogo.ui.components.QuickChip
import com.chuica.catalogo.ui.components.SearchLauncher
import com.chuica.catalogo.ui.components.SectionHeader
import com.chuica.catalogo.ui.components.SyncStatusChip
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.SuccessGreen
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

@Composable
fun HomeScreen(
    lastSyncLabel: String,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenType: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onSeeAllCategories: () -> Unit,
    onSeeAllTypes: () -> Unit,
    onSeeAllBrands: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val popular = SampleCatalog.products.filter { it.badge != null && it.inStock }.take(8)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogoMark()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "CHUICA",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp,
                        ),
                        color = OilerNavy,
                    )
                    Text(
                        text = "Catálogo de dulces",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                SyncStatusChip(label = lastSyncLabel, onClick = onOpenUpdates)
            }
        }

        item {
            BannerCarousel(
                banners = SampleCatalog.banners,
                onBannerClick = { onOpenProducts() },
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickChip(label = "Todo", selected = true, onClick = onOpenProducts)
                }
                items(SampleCatalog.categories) { category ->
                    QuickChip(
                        label = category.name,
                        selected = false,
                        onClick = { onOpenCategory(category.id) },
                    )
                }
            }
        }

        item {
            Column {
                SectionHeader(
                    title = "Categorías",
                    actionLabel = "Ver todas",
                    onAction = onSeeAllCategories,
                )
                Spacer(Modifier.height(12.dp))
                AdaptiveGrid(
                    items = SampleCatalog.categories,
                    minItemWidth = 150.dp,
                ) { category ->
                    CategoryTile(
                        category = category,
                        productCount = SampleCatalog.productCount(category.id),
                        onClick = { onOpenCategory(category.id) },
                    )
                }
            }
        }

        item {
            Column {
                SectionHeader(
                    title = "Tipos de dulce",
                    actionLabel = "Ver todos",
                    onAction = onSeeAllTypes,
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(SampleCatalog.types) { type ->
                        val category = SampleCatalog.category(type.categoryId)
                        if (category != null) {
                            CandyTypeCard(
                                type = type,
                                category = category,
                                count = SampleCatalog.productCountByType(type.id),
                                onClick = { onOpenType(type.id) },
                                modifier = Modifier.width(220.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            Column {
                SectionHeader(
                    title = "Marcas",
                    actionLabel = "Ver todas",
                    onAction = onSeeAllBrands,
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(SampleCatalog.brands) { brand ->
                        BrandRowCard(
                            brand = brand,
                            count = SampleCatalog.productCountByBrand(brand.id),
                            onClick = { onOpenBrand(brand.id) },
                        )
                    }
                }
            }
        }

        item {
            Column {
                SectionHeader(
                    title = "Populares",
                    actionLabel = "Ver todo",
                    onAction = onOpenProducts,
                )
                Spacer(Modifier.height(12.dp))
                AdaptiveGrid(
                    items = popular,
                    minItemWidth = 168.dp,
                ) { product ->
                    val category = SampleCatalog.category(product.categoryId)
                    val brand = SampleCatalog.brand(product.brandId)
                    if (category != null && brand != null) {
                        ProductCard(
                            product = product,
                            category = category,
                            brand = brand,
                            isFavorite = product.id in favoriteIds,
                            onToggleFavorite = { onToggleFavorite(product.id) },
                            onClick = { onOpenProduct(product.id) },
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(SunsetOrange)
                    .clickable(onClick = onOpenProducts)
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Ver todo el catálogo",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(SuccessGreen)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Funciona sin conexión · actualizado $lastSyncLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
}
