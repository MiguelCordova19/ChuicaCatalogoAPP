package com.chuica.catalogo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chuica.catalogo.data.model.CatalogBanner
import com.chuica.catalogo.ui.theme.OceanWater
import com.chuica.catalogo.ui.theme.PlusJakarta
import com.chuica.catalogo.ui.theme.SunsetOrange
import kotlinx.coroutines.delay

private const val AUTO_ADVANCE_MS = 5000L

@Composable
fun BannerCarousel(
    banners: List<CatalogBanner>,
    onBannerClick: (CatalogBanner) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (banners.isEmpty()) return

    // Página inicial lejana para poder avanzar siempre hacia la derecha en bucle.
    val startPage = rememberStartPage(banners.size)
    val pagerState = rememberPagerState(initialPage = startPage) { Int.MAX_VALUE }

    LaunchedEffect(pagerState, banners.size) {
        while (true) {
            delay(AUTO_ADVANCE_MS)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val banner = banners[page % banners.size]
            BannerCard(banner = banner, onClick = { onBannerClick(banner) })
        }
        Spacer(Modifier.height(12.dp))
        val current = pagerState.currentPage % banners.size
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            banners.indices.forEach { index ->
                val selected = index == current
                Box(
                    Modifier
                        .height(6.dp)
                        .width(if (selected) 24.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) SunsetOrange else OceanWater)
                )
            }
        }
    }
}

@Composable
private fun rememberStartPage(size: Int): Int {
    val mid = Int.MAX_VALUE / 2
    return mid - (mid % size)
}

@Composable
fun BannerCard(
    banner: CatalogBanner,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(banner.startColor), Color(banner.endColor))
                )
            )
            .clickable(onClick = onClick),
    ) {
        // Decoración
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 46.dp, y = 16.dp)
                .size(190.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-46).dp)
                .size(150.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        )
        Icon(
            imageVector = Icons.Rounded.Icecream,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.20f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 30.dp)
                .size(92.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 24.dp)
                .fillMaxWidth(0.74f),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = banner.tag,
                    fontFamily = PlusJakarta,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    color = Color.White,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = banner.title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = banner.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
