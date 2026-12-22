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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chuica.catalogo.data.repository.CatalogRepository
import com.chuica.catalogo.data.repository.DownloadPhase
import com.chuica.catalogo.data.repository.DownloadProgress
import com.chuica.catalogo.data.repository.DownloadSummary
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.state.UpdatesUiState
import com.chuica.catalogo.ui.state.UpdatesViewModel
import com.chuica.catalogo.ui.state.updatesViewModelFactory
import com.chuica.catalogo.ui.theme.ErrorRed
import com.chuica.catalogo.ui.theme.OceanSoft
import com.chuica.catalogo.ui.theme.OceanWater
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.OrangeSoft
import com.chuica.catalogo.ui.theme.SuccessGreen
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted

@Composable
fun UpdatesScreen(
    lastSyncLabel: String,
    repository: CatalogRepository,
    onSynced: (String) -> Unit,
    onCatalogDownloaded: () -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: UpdatesViewModel = viewModel(factory = updatesViewModelFactory(repository))
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    // Al terminar una descarga completa se actualiza la hora mostrada y se
    // avisa al resto de pantallas para que recarguen desde la caché local.
    LaunchedEffect(uiState) {
        val state = uiState
        if (state is UpdatesUiState.Done) {
            onSynced(state.label)
            onCatalogDownloaded()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
    ) {
        UpdatesHeader(canGoBack = canGoBack, onBack = onBack)
        Spacer(Modifier.height(20.dp))

        when (val state = uiState) {
            is UpdatesUiState.Idle -> UpdatesIdleContent(
                lastSyncLabel = lastSyncLabel,
                onDownload = viewModel::startDownload,
            )

            is UpdatesUiState.Running -> UpdatesLoadingContent(progress = state.progress)

            is UpdatesUiState.Done -> UpdatesDoneContent(
                summary = state.summary,
                label = state.label,
                onDownloadAgain = viewModel::startDownload,
                onDone = viewModel::reset,
            )

            is UpdatesUiState.Error -> UpdatesErrorContent(
                message = state.message,
                onRetry = viewModel::startDownload,
                onCancel = viewModel::reset,
            )
        }
    }
}

@Composable
private fun UpdatesHeader(canGoBack: Boolean, onBack: () -> Unit) {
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
}

@Composable
private fun UpdatesIdleContent(
    lastSyncLabel: String,
    onDownload: () -> Unit,
) {
    Column {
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
                        imageVector = ChuicaIcons.Cloud,
                        contentDescription = null,
                        tint = OilerNavy,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Catálogo en línea",
                        style = MaterialTheme.typography.titleLarge,
                        color = OilerNavy,
                    )
                    Text(
                        text = "Última actualización · $lastSyncLabel",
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
                    .background(SunsetOrange)
                    .clickable(onClick = onDownload)
                    .padding(vertical = 15.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ChuicaIcons.Download,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "Descargar catálogo para sin conexión",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Guarda en la tablet los productos, categorías, tipos, marcas, banners e " +
                    "imágenes para ver el catálogo sin internet.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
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
                text = "Pulsa «Descargar catálogo para sin conexión» para guardar todos los datos y " +
                    "todas las imágenes en la tablet, con avance y resultado al terminar.",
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
private fun UpdatesLoadingContent(progress: DownloadProgress) {
    val title = when (progress.phase) {
        DownloadPhase.CONNECTING -> "Conectando con el catálogo…"
        DownloadPhase.META -> "Descargando categorías, marcas y banners…"
        DownloadPhase.PRODUCTS -> "Descargando productos…"
        DownloadPhase.SAVING -> "Guardando la información en la tablet…"
        DownloadPhase.IMAGES -> "Guardando imágenes para sin conexión…"
    }
    val detail = when (progress.phase) {
        DownloadPhase.CONNECTING -> "Comprobando la conexión a internet"
        DownloadPhase.META -> "Categorías, tipos de dulce, marcas, banners y contadores"
        DownloadPhase.PRODUCTS ->
            if (progress.total > 0) "${progress.current} de ${progress.total} productos"
            else "Preparando la descarga…"
        DownloadPhase.SAVING -> "${progress.total} productos listos para guardarse"
        DownloadPhase.IMAGES ->
            if (progress.total > 0) "${progress.current} de ${progress.total} imágenes"
            else "Buscando imágenes…"
    }
    val fraction = if (progress.total > 0) {
        (progress.current.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(OceanSoft),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(54.dp),
                color = SunsetOrange,
                trackColor = OceanWater,
                strokeWidth = 5.dp,
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = OilerNavy,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
        )

        if (progress.total > 0) {
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = SunsetOrange,
                trackColor = OceanWater,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(OrangeSoft)
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = ChuicaIcons.Cloud,
                contentDescription = null,
                tint = OilerNavy,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = "No cierres la app ni quites el internet mientras se guarda la información. " +
                    "Al terminar verás si la descarga se completó.",
                style = MaterialTheme.typography.labelSmall,
                color = OilerNavy,
            )
        }
    }
}

@Composable
private fun UpdatesDoneContent(
    summary: DownloadSummary,
    label: String,
    onDownloadAgain: () -> Unit,
    onDone: () -> Unit,
) {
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
                    text = "¡Catálogo guardado!",
                    style = MaterialTheme.typography.titleLarge,
                    color = OilerNavy,
                )
                Text(
                    text = "La tablet ya puede mostrar el catálogo sin internet",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SummaryRow("Productos guardados", summary.products.toString())
        SummaryRow(
            "Imágenes descargadas",
            "${summary.imagesDownloaded} de ${summary.imagesTotal}",
        )
        SummaryRow("Categorías y tipos", "${summary.categories} y ${summary.types}")
        SummaryRow("Marcas", summary.brands.toString())
        SummaryRow("Banners", summary.banners.toString())
        SummaryRow("Guardado", label)

        if (summary.imagesFailed > 0) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(OrangeSoft)
                    .padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = ChuicaIcons.CloudOff,
                    contentDescription = null,
                    tint = OilerNavy,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "${summary.imagesFailed} imagen(es) no se pudieron descargar. Conéctate a " +
                        "internet y pulsa «Descargar de nuevo» para completar la descarga.",
                    style = MaterialTheme.typography.labelSmall,
                    color = OilerNavy,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        ActionButton(
            text = "Descargar de nuevo",
            background = OceanSoft,
            contentColor = OilerNavy,
            onClick = onDownloadAgain,
        )
        Spacer(Modifier.height(10.dp))
        ActionButton(
            text = "Listo",
            background = SunsetOrange,
            contentColor = Color.White,
            onClick = onDone,
        )
    }
}

@Composable
private fun UpdatesErrorContent(
    message: String,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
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
                    .background(Color(0xFFFDECEC)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ChuicaIcons.Close,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "No se pudo guardar el catálogo",
                    style = MaterialTheme.typography.titleLarge,
                    color = OilerNavy,
                )
                Text(
                    text = "La descarga no se completó",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = OilerNavy,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Revisa que la tablet tenga conexión a internet y vuelve a intentarlo. " +
                "La información que ya estaba guardada no se perdió.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )

        Spacer(Modifier.height(18.dp))

        ActionButton(
            text = "Reintentar",
            background = SunsetOrange,
            contentColor = Color.White,
            onClick = onRetry,
        )
        Spacer(Modifier.height(10.dp))
        ActionButton(
            text = "Cancelar",
            background = OceanSoft,
            contentColor = OilerNavy,
            onClick = onCancel,
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = OilerNavy,
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    background: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
        )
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
