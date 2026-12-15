package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chuica.catalogo.data.model.Brand
import com.chuica.catalogo.data.model.CandyType
import com.chuica.catalogo.data.model.Category
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.sample.SampleCatalog
import com.chuica.catalogo.ui.components.BadgePill
import com.chuica.catalogo.ui.components.BrandLogoBadge
import com.chuica.catalogo.ui.components.FavoriteHeart
import com.chuica.catalogo.ui.components.QuickChip
import com.chuica.catalogo.ui.components.categoryIcon
import com.chuica.catalogo.ui.components.formatPrice
import com.chuica.catalogo.ui.theme.CardBorder
import com.chuica.catalogo.ui.theme.Mango
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.StockGray
import com.chuica.catalogo.ui.theme.SuccessGreen
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

/**
 * Ventana emergente con el detalle del producto. Se abre sobre la pantalla
 * actual sin cambiar de pestaña.
 */
@Composable
fun ProductDetailDialog(
    productId: String,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenType: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val product = SampleCatalog.product(productId) ?: return
    val category = SampleCatalog.category(product.categoryId) ?: return
    val type = SampleCatalog.type(product.typeId) ?: return
    val brand = SampleCatalog.brand(product.brandId) ?: return
    val isFavorite = product.id in favoriteIds

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onDismiss() }
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            val wide = maxWidth >= 900.dp
            val cardHeight = if (maxHeight < 520.dp) maxHeight else 520.dp
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .heightIn(max = if (wide) cardHeight else maxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {},
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 20.dp),
            ) {
                if (wide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                    ) {
                        DetailHero(
                            product = product,
                            category = category,
                            brand = brand,
                            isFavorite = isFavorite,
                            wide = true,
                            onClose = onDismiss,
                            onToggleFavorite = { onToggleFavorite(product.id) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        DetailInfo(
                            product = product,
                            category = category,
                            type = type,
                            brand = brand,
                            onOpenCategory = onOpenCategory,
                            onOpenType = onOpenType,
                            onOpenBrand = onOpenBrand,
                            centered = true,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        DetailHero(
                            product = product,
                            category = category,
                            brand = brand,
                            isFavorite = isFavorite,
                            wide = false,
                            onClose = onDismiss,
                            onToggleFavorite = { onToggleFavorite(product.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp),
                        )
                        DetailInfo(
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
        }
    }
}

@Composable
private fun DetailHero(
    product: Product,
    category: Category,
    brand: Brand,
    isFavorite: Boolean,
    wide: Boolean,
    onClose: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(Color(category.softColor), Color.White)
            )
        )
    ) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(if (wide) 190.dp else 138.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.55f))
        )
        Icon(
            imageVector = categoryIcon(category.id),
            contentDescription = null,
            tint = Color(category.accentColor).copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.Center)
                .size(if (wide) 92.dp else 64.dp),
        )

        if (!product.inStock) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(OilerNavy.copy(alpha = 0.9f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Agotado por el momento",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }
        }

        product.badge?.let { badge ->
            if (product.inStock) {
                BadgePill(
                    text = badge.label,
                    backgroundColor = if (badge.label == "Popular") Mango else SunsetOrange,
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                )
            }
        }

        FavoriteHeart(
            isFavorite = isFavorite,
            onToggle = onToggleFavorite,
            containerSize = 42.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp),
        )

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.94f)),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cerrar",
                tint = OilerNavy,
            )
        }

        BrandLogoBadge(
            brand = brand,
            size = 52.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailInfo(
    product: Product,
    category: Category,
    type: CandyType,
    brand: Brand,
    onOpenCategory: (String) -> Unit,
    onOpenType: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = if (centered) Arrangement.Center else Arrangement.Top,
    ) {
        Text(
            text = brand.name.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = Color(brand.color),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = product.name,
            style = MaterialTheme.typography.headlineLarge,
            color = OilerNavy,
        )
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatPrice(product.price),
                style = MaterialTheme.typography.headlineSmall,
                color = if (product.inStock) SunsetOrange else StockGray,
            )
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (product.inStock) Color.White else Color.White)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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

        Spacer(Modifier.height(16.dp))
        Text(
            text = product.description,
            style = MaterialTheme.typography.bodyLarge,
            color = TextMuted,
        )

        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CardBorder)
        )
        Spacer(Modifier.height(16.dp))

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

        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(Color.White)
                .padding(14.dp)
        ) {
            Text(
                text = "Catálogo de consulta. El precio es referencial y la " +
                    "disponibilidad puede cambiar sin previo aviso.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
