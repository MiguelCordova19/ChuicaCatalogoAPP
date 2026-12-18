package com.chuica.catalogo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chuica.catalogo.data.model.Brand
import com.chuica.catalogo.data.model.Category
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.model.ProductBadge
import com.chuica.catalogo.ui.theme.CardBorder
import com.chuica.catalogo.ui.theme.Mango
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.StockGray
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

/**
 * Tarjeta de producto del catálogo.
 *
 * La zona superior es el espacio reservado para la foto del producto y,
 * en la esquina inferior izquierda, se muestra el logo de la marca.
 * Cuando el catálogo real esté conectado, aquí se cargará la imagen remota.
 */
@Composable
fun ProductCard(
    product: Product,
    category: Category,
    brand: Brand,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedPrice = remember(product.price) { formatPrice(product.price) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, CardBorder),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.12f),
            ) {
                // Fondo de la foto (placeholder hasta tener las imágenes reales)
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(category.softColor), Color.White)
                            )
                        )
                )
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                )
                Icon(
                    imageVector = categoryIcon(category.id),
                    contentDescription = null,
                    tint = Color(category.accentColor).copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp),
                )

                // Foto real del producto (Supabase Storage). Mientras carga o si
                // el dulce aún no tiene foto, se ve el fondo con el icono.
                val imageUrl = product.coverImageUrl
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                if (!product.inStock) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Color.White.copy(alpha = 0.45f))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(50))
                            .background(OilerNavy.copy(alpha = 0.9f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "Agotado",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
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
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    }
                }

                FavoriteHeart(
                    isFavorite = isFavorite,
                    onToggle = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                )

                BrandLogoBadge(
                    brand = brand,
                    size = 32.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                )
            }

            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = OilerNavy,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.heightIn(min = 40.dp),
                )
                Text(
                    text = brand.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formattedPrice,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (product.inStock) SunsetOrange else StockGray,
                        maxLines = 1,
                    )
                    if (!product.inStock) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(StockGray)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Agotado",
                            style = MaterialTheme.typography.labelSmall,
                            color = StockGray,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
