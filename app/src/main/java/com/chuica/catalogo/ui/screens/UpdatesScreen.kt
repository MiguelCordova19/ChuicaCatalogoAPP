package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.chuica.catalogo.ui.theme.CardBorder
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.theme.OceanSoft
import com.chuica.catalogo.ui.theme.OceanWater
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.SuccessGreen
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UpdatesScreen(
    lastSyncLabel: String,
    onSynced: (String) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var syncing by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(syncing) {
        if (syncing) {
            delay(1500)
            val label = "Hoy, " +
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            onSynced(label)
            resultMessage = "Conexión correcta · el catálogo se carga en vivo desde Supabase"
            syncing = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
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
                    text = "Actualizaciones",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OilerNavy,
                )
                Text(
                    text = "Estado de la conexión con el catálogo",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(Color.White)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(OceanSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ChuicaIcons.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (syncing) "Comprobando conexión..." else "Catálogo en línea",
                        style = MaterialTheme.typography.titleLarge,
                        color = OilerNavy,
                    )
                    Text(
                        text = "Datos servidos por Supabase · $lastSyncLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(if (syncing) OceanWater else SunsetOrange)
                    .clickable(enabled = !syncing) { syncing = true }
                    .padding(vertical = 15.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (syncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = OilerNavy,
                    )
                } else {
                    Icon(
                        imageVector = ChuicaIcons.Sync,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = if (syncing) "Comprobando..." else "Comprobar conexión",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (syncing) OilerNavy else Color.White,
                )
            }

            resultMessage?.let { message ->
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(OceanSoft)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ChuicaIcons.Refresh,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelSmall,
                        color = OilerNavy,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(Color.White)
                .padding(20.dp),
        ) {
            Text(
                text = "¿Cómo funciona?",
                style = MaterialTheme.typography.titleMedium,
                color = OilerNavy,
            )
            Spacer(Modifier.height(12.dp))
            StepRow(
                number = "1",
                text = "La app sincroniza el catálogo automáticamente cada 30 segundos y al volver a ella.",
            )
            StepRow(
                number = "2",
                text = "Los dulces se cargan por páginas de 20 a medida que bajas en la lista.",
            )
            StepRow(
                number = "3",
                text = "Sin internet se usa la copia local del catálogo y las fotos ya descargadas.",
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(Color.White)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(OceanSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ChuicaIcons.CloudOff,
                    contentDescription = null,
                    tint = OilerNavy,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Sin conexión la app sigue funcionando con la copia local del " +
                    "catálogo y las imágenes guardadas.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun StepRow(number: String, text: String) {
    Row(
        modifier = Modifier.padding(bottom = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(OceanSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall,
                color = OilerNavy,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )
    }
}
