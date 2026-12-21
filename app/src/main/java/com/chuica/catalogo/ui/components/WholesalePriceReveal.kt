package com.chuica.catalogo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.OrangeSoft
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

/**
 * Precio mayorista oculto por defecto en el detalle del producto.
 *
 * Solo se muestra cuando el usuario pulsa el enlace «Ver precio mayorista» y
 * vuelve a ocultarse al pulsar de nuevo. El estado se reinicia cuando cambia
 * el producto.
 */
@Composable
fun WholesalePriceReveal(
    productKey: Any,
    wholesalePrice: Double?,
    modifier: Modifier = Modifier,
) {
    if (wholesalePrice == null) return
    var revealed by remember(productKey, wholesalePrice) { mutableStateOf(false) }

    if (!revealed) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .clickable { revealed = true }
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ChuicaIcons.Visibility,
                contentDescription = null,
                tint = SunsetOrange,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "Ver precio mayorista",
                style = MaterialTheme.typography.labelMedium,
                color = OilerNavy,
                maxLines = 1,
            )
        }
    } else {
        val shape = RoundedCornerShape(10.dp)
        Row(
            modifier = modifier
                .clip(shape)
                .background(OrangeSoft)
                .border(1.dp, SunsetOrange.copy(alpha = 0.35f), shape)
                .clickable { revealed = false }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "PRECIO MAYORISTA",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                )
                Text(
                    text = formatPrice(wholesalePrice),
                    style = MaterialTheme.typography.titleSmall,
                    color = SunsetOrange,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = ChuicaIcons.VisibilityOff,
                contentDescription = "Ocultar precio mayorista",
                tint = TextMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Ocultar",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
            )
        }
    }
}
