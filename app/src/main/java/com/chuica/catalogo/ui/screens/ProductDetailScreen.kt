package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chuica.catalogo.data.favorites.FavoritesStore
import com.chuica.catalogo.data.favorites.rememberFavorite
import com.chuica.catalogo.data.model.Brand
import com.chuica.catalogo.data.model.CandyType
import com.chuica.catalogo.data.model.Category
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.model.ProductBadge
import com.chuica.catalogo.data.repository.CatalogMeta
import com.chuica.catalogo.ui.components.BadgePill
import com.chuica.catalogo.ui.components.BrandLogoBadge
import com.chuica.catalogo.ui.components.FavoriteHeart
import com.chuica.catalogo.ui.components.ImageZoomDialog
import com.chuica.catalogo.ui.components.QuickChip
import com.chuica.catalogo.ui.components.WholesalePriceReveal
import com.chuica.catalogo.ui.components.categoryIcon
import com.chuica.catalogo.ui.components.formatPrice
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.theme.AppBackground
import com.chuica.catalogo.ui.theme.CardBorder
import com.chuica.catalogo.ui.theme.Mango
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.StockGray
import com.chuica.catalogo.ui.theme.SuccessGreen
import com.chuica.catalogo.ui.state.ProductsViewModel
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

/** Cuántos productos antes del final de lo cargado se pide la siguiente página. */
private const val LOAD_MORE_THRESHOLD = 3

/**
 * Detalle del producto a pantalla completa: imagen grande sin recortar (con
 * galería deslizable si hay varias fotos) e información clara debajo.
 *
 * El detalle permite deslizar horizontalmente entre los productos del listado
 * desde el que se abrió ([viewer]): primero se recorren las fotos del producto
 * actual y, al llegar al borde de la galería, se pasa al producto anterior o
 * siguiente.
 *
 * En pantallas anchas (tablet en horizontal) la imagen va a la izquierda y la
 * información a la derecha.
 */
@Composable
fun ProductDetailScreen(
    viewer: ProductViewer,
    meta: CatalogMeta,
    favorites: FavoritesStore,
    onOpenCategory: (String) -> Unit,
    onOpenType: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val products = viewer.products
    val pagerState = rememberPagerState(
        initialPage = viewer.initialPage,
        pageCount = { products.size },
    )
    val scope = rememberCoroutineScope()

    // Al acercarse al final de lo ya cargado (lista paginada), pide más.
    LaunchedEffect(pagerState.currentPage, products.size) {
        if (pagerState.currentPage >= products.size - LOAD_MORE_THRESHOLD) {
            viewer.loadMore(scope, ProductsViewModel.PAGE_SIZE)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = AppBackground,
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { index -> products.getOrNull(index)?.id ?: index },
            beyondViewportPageCount = 1,
        ) { page ->
            val product = products.getOrNull(page) ?: return@HorizontalPager
            ProductDetailPage(
                product = product,
                positionLabel = if (viewer.total > 1) {
                    "Producto ${page + 1}/${viewer.total}"
                } else {
                    null
                },
                meta = meta,
                favorites = favorites,
                onOpenCategory = onOpenCategory,
                onOpenType = onOpenType,
                onOpenBrand = onOpenBrand,
                onBack = onBack,
            )
        }
    }
}

/** Contenido de un producto dentro del deslizador horizontal del detalle. */
@Composable
private fun ProductDetailPage(
    product: Product,
    positionLabel: String?,
    meta: CatalogMeta,
    favorites: FavoritesStore,
    onOpenCategory: (String) -> Unit,
    onOpenType: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    onBack: () -> Unit,
) {
    val category = meta.category(product.categoryId) ?: return
    val type = meta.type(product.typeId) ?: return
    val brand = meta.brand(product.brandId) ?: return
    val isFavorite by favorites.rememberFavorite(product.id)
    var zoomImageUrl by remember(product.id) { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val wide = maxWidth >= 840.dp
        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                ProductGallery(
                    product = product,
                    category = category,
                    positionLabel = positionLabel,
                    isFavorite = isFavorite,
                    onBack = onBack,
                    onToggleFavorite = { favorites.toggle(product.id) },
                    onImageClick = { zoomImageUrl = it },
                    wide = true,
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                )
                ProductInfo(
                    product = product,
                    category = category,
                    type = type,
                    brand = brand,
                    onOpenCategory = onOpenCategory,
                    onOpenType = onOpenType,
                    onOpenBrand = onOpenBrand,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                )
            }
        } else {
            val galleryHeight = (maxHeight * 0.5f).coerceIn(300.dp, 560.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                ProductGallery(
                    product = product,
                    category = category,
                    positionLabel = positionLabel,
                    isFavorite = isFavorite,
                    onBack = onBack,
                    onToggleFavorite = { favorites.toggle(product.id) },
                    onImageClick = { zoomImageUrl = it },
                    wide = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(galleryHeight),
                )
                ProductInfo(
                    product = product,
                    category = category,
                    type = type,
                    brand = brand,
                    onOpenCategory = onOpenCategory,
                    onOpenType = onOpenType,
                    onOpenBrand = onOpenBrand,
                )
            }
        }
    }

    zoomImageUrl?.let { url ->
        ImageZoomDialog(
            imageUrl = url,
            title = product.name,
            onDismiss = { zoomImageUrl = null },
        )
    }
}

@Composable
private fun ProductGallery(
    product: Product,
    category: Category,
    positionLabel: String?,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onImageClick: (String) -> Unit,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    val images = remember(product.id, product.imageUrls) {
        product.imageUrls.filter { it.isNotBlank() }
    }
    val pagerState = rememberPagerState(pageCount = { images.size.coerceAtLeast(1) })

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Color(category.softColor), AppBackground))
        )
    ) {
        if (images.isEmpty()) {
            // Sin fotos: placeholder con el icono de la categoría.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(if (wide) 230.dp else 178.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.6f))
            )
            Icon(
                imageVector = categoryIcon(category.id),
                contentDescription = null,
                tint = Color(category.accentColor).copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (wide) 108.dp else 82.dp),
            )
        } else {
            // La foto se ve completa (ContentScale.Fit, sin recortes) y se
            // desliza horizontalmente para ver las demás fotos del dulce.
            // Al llegar al borde, el deslizamiento pasa al pager de productos
            // del detalle. Con una sola foto no intercepta el gesto.
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.matchParentSize(),
                userScrollEnabled = images.size > 1,
            ) { page ->
                AsyncImage(
                    model = images[page],
                    contentDescription = "${product.name} — imagen ${page + 1} de ${images.size}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, end = 20.dp, top = 66.dp, bottom = 44.dp)
                        .clickable { onImageClick(images[page]) },
                )
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.94f)),
        ) {
            Icon(
                imageVector = ChuicaIcons.ArrowBack,
                contentDescription = "Volver",
                tint = OilerNavy,
            )
        }

        FavoriteHeart(
            isFavorite = isFavorite,
            onToggle = onToggleFavorite,
            containerSize = 46.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
        )

        // Indicador superior: posición del producto en el listado y, si hay
        // varias fotos, cuál se está viendo.
        val counterLabel = buildList {
            if (!positionLabel.isNullOrBlank()) add(positionLabel)
            if (images.size > 1) add("Foto ${pagerState.currentPage + 1}/${images.size}")
        }.joinToString(" · ")
        if (counterLabel.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp, start = 64.dp, end = 64.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = counterLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = OilerNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (images.size > 1) {
            if (images.size <= 10) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(images.size) { index ->
                        val selected = pagerState.currentPage == index
                        Box(
                            Modifier
                                .height(6.dp)
                                .width(if (selected) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (selected) SunsetOrange else Color(0xFFB9C1D4))
                        )
                    }
                }
            }
        }

        if (images.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.94f))
                    .clickable { images.getOrNull(pagerState.currentPage)?.let(onImageClick) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ChuicaIcons.ZoomIn,
                    contentDescription = null,
                    tint = OilerNavy,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Ampliar",
                    style = MaterialTheme.typography.labelSmall,
                    color = OilerNavy,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductInfo(
    product: Product,
    category: Category,
    type: CandyType,
    brand: Brand,
    onOpenCategory: (String) -> Unit,
    onOpenType: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 32.dp),
    ) {
        // Marca (logo y nombre más grandes), disponibilidad y etiqueta
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandLogoBadge(brand = brand, size = 58.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = brand.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(brand.color),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (product.inStock) SuccessGreen else StockGray)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (product.inStock) "Disponible" else "Agotado",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.inStock) TextMuted else StockGray,
                    )
                }
            }
            product.badge?.let { badge ->
                if (product.inStock) {
                    BadgePill(
                        text = badge.label,
                        backgroundColor = when (badge) {
                            ProductBadge.NEW -> SunsetOrange
                            ProductBadge.POPULAR -> Mango
                            ProductBadge.SEASONAL -> Color(0xFF6B4EAB)
                        },
                        contentColor = Color.White,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = product.name,
            style = MaterialTheme.typography.headlineLarge,
            color = OilerNavy,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "PRECIO HORIZONTAL",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = formatPrice(product.price),
            style = MaterialTheme.typography.headlineMedium,
            color = if (product.inStock) SunsetOrange else StockGray,
        )

        if (product.wholesalePrice != null) {
            Spacer(Modifier.height(4.dp))
            WholesalePriceReveal(
                productKey = product.id,
                wholesalePrice = product.wholesalePrice,
            )
        }

        if (!product.inStock) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Producto agotado por el momento",
                style = MaterialTheme.typography.labelMedium,
                color = StockGray,
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = product.description.ifBlank { "Sin descripción." },
            style = MaterialTheme.typography.bodyLarge,
            color = TextMuted,
        )

        Spacer(Modifier.height(22.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CardBorder)
        )

        Spacer(Modifier.height(18.dp))

        Text(
            text = "Clasificación",
            style = MaterialTheme.typography.titleMedium,
            color = OilerNavy,
        )
        Spacer(Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickChip(
                label = category.name,
                selected = false,
                onClick = { onOpenCategory(category.id) },
            )
            QuickChip(
                label = type.name,
                selected = false,
                onClick = { onOpenType(type.id) },
            )
            QuickChip(
                label = brand.name,
                selected = false,
                onClick = { onOpenBrand(brand.id) },
            )
        }

        Spacer(Modifier.height(22.dp))

        val noteShape = MaterialTheme.shapes.medium
        Box(
            Modifier
                .fillMaxWidth()
                .clip(noteShape)
                .background(Color.White)
                .border(1.dp, CardBorder, noteShape)
                .padding(14.dp)
        ) {
            Text(
                text = "Catálogo de consulta. El precio es referencial y la " +
                    "disponibilidad puede cambiar sin previo aviso.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
    }
}
