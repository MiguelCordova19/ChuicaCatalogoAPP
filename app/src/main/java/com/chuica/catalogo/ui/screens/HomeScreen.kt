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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chuica.catalogo.data.favorites.FavoritesStore
import com.chuica.catalogo.data.favorites.rememberFavorite
import com.chuica.catalogo.data.repository.CatalogMeta
import com.chuica.catalogo.data.repository.CatalogRepository
import com.chuica.catalogo.ui.components.AdaptiveGrid
import com.chuica.catalogo.ui.components.BannerCarousel
import com.chuica.catalogo.ui.components.BrandRowCard
import com.chuica.catalogo.ui.components.CandyTypeCard
import com.chuica.catalogo.ui.components.CategoryTile
import com.chuica.catalogo.ui.components.EmptyState
import com.chuica.catalogo.ui.components.ErrorState
import com.chuica.catalogo.ui.components.LoadingState
import com.chuica.catalogo.ui.components.LogoMark
import com.chuica.catalogo.ui.components.ProductCard
import com.chuica.catalogo.ui.components.QuickChip
import com.chuica.catalogo.ui.components.SectionHeader
import com.chuica.catalogo.ui.components.SyncStatusChip
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.state.HomeViewModel
import com.chuica.catalogo.ui.state.UiLoad
import com.chuica.catalogo.ui.state.homeViewModelFactory
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.SuccessGreen
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    lastSyncLabel: String,
    meta: CatalogMeta,
    repository: CatalogRepository,
    favorites: FavoritesStore,
    dataVersion: Int,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenType: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    onOpenProduct: (ProductViewer) -> Unit,
    onSeeAllCategories: () -> Unit,
    onSeeAllTypes: () -> Unit,
    onSeeAllBrands: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: HomeViewModel = viewModel(factory = homeViewModelFactory(repository))
    val popularState by viewModel.state.collectAsStateWithLifecycle()
    val homeRefreshing by viewModel.refreshing.collectAsStateWithLifecycle()

    // Recarga los destacados al entrar a Inicio y cada vez que el catálogo se
    // sincroniza (auto-refresh, al volver a la app o al deslizar hacia abajo).
    LaunchedEffect(dataVersion) { viewModel.refresh() }

    PullToRefreshBox(
        isRefreshing = isRefreshing || homeRefreshing,
        onRefresh = {
            onRefresh()
            viewModel.refresh()
        },
        modifier = modifier.fillMaxSize(),
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                banners = meta.banners,
                onBannerClick = { onOpenProducts() },
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickChip(label = "Todo", selected = true, onClick = onOpenProducts)
                }
                items(meta.categories, key = { it.id }) { category ->
                    QuickChip(
                        label = category.name,
                        selected = false,
                        onClick = { onOpenCategory(category.id) },
                    )
                }
            }
        }

        if (meta.categories.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Categorías",
                        actionLabel = "Ver todas",
                        onAction = onSeeAllCategories,
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(meta.categories, key = { it.id }) { category ->
                            CategoryTile(
                                category = category,
                                onClick = { onOpenCategory(category.id) },
                                modifier = Modifier.width(170.dp),
                                productCount = meta.productCount(category.id),
                            )
                        }
                    }
                }
            }
        }

        if (meta.types.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Tipos de dulce",
                        actionLabel = "Ver todos",
                        onAction = onSeeAllTypes,
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(meta.types, key = { it.id }) { type ->
                            val category = meta.category(type.categoryId)
                            if (category != null) {
                                CandyTypeCard(
                                    type = type,
                                    category = category,
                                    onClick = { onOpenType(type.id) },
                                    modifier = Modifier.width(220.dp),
                                    count = meta.productCountByType(type.id),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (meta.brands.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Marcas",
                        actionLabel = "Ver todas",
                        onAction = onSeeAllBrands,
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(meta.brands, key = { it.id }) { brand ->
                            BrandRowCard(
                                brand = brand,
                                onClick = { onOpenBrand(brand.id) },
                                count = meta.productCountByBrand(brand.id),
                            )
                        }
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
                when (val state = popularState) {
                    is UiLoad.Loading -> LoadingState(message = "Cargando productos destacados...")

                    is UiLoad.Error -> ErrorState(
                        message = state.message,
                        onRetry = viewModel::retry,
                        title = "No se pudieron cargar los productos",
                    )

                    is UiLoad.Ready -> {
                        if (state.data.isEmpty()) {
                            EmptyState(
                                icon = ChuicaIcons.Storefront,
                                title = "Aún no hay productos destacados",
                                subtitle = "Agrega dulces desde el dashboard de CHUICA y aparecerán aquí.",
                                modifier = Modifier.height(240.dp),
                            )
                        } else {
                            AdaptiveGrid(
                                items = state.data,
                                minItemWidth = 168.dp,
                            ) { product ->
                                val category = meta.category(product.categoryId)
                                val brand = meta.brand(product.brandId)
                                if (category != null && brand != null) {
                                    val isFavorite by favorites.rememberFavorite(product.id)
                                    ProductCard(
                                        product = product,
                                        category = category,
                                        brand = brand,
                                        isFavorite = isFavorite,
                                        onToggleFavorite = { favorites.toggle(product.id) },
                                        onClick = {
                                            onOpenProduct(
                                                ProductViewer(
                                                    initialProducts = state.data,
                                                    initialIndex = state.data.indexOf(product),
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
                    imageVector = ChuicaIcons.Storefront,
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
                    text = "Catálogo CHUICA · $lastSyncLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
    }
}
