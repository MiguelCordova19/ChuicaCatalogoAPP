package com.chuica.catalogo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chuica.catalogo.data.model.Brand
import com.chuica.catalogo.data.repository.CatalogMeta
import com.chuica.catalogo.data.repository.CatalogRepository
import com.chuica.catalogo.ui.components.BrandLogoBadge
import com.chuica.catalogo.ui.icons.ChuicaIcons
import com.chuica.catalogo.ui.pdf.BrandCatalogPdf
import com.chuica.catalogo.ui.pdf.PdfShare
import com.chuica.catalogo.ui.state.toUserMessage
import com.chuica.catalogo.ui.theme.CardBorder
import com.chuica.catalogo.ui.theme.OilerNavy
import com.chuica.catalogo.ui.theme.SuccessGreen
import com.chuica.catalogo.ui.theme.SunsetOrange
import com.chuica.catalogo.ui.theme.TextMuted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pantalla "Catálogo en PDF": elige una marca, genera un PDF con sus dulces,
 * precios y descripciones, y permite compartirlo o guardarlo en Descargas.
 */
@Composable
fun PdfCatalogScreen(
    meta: CatalogMeta,
    repository: CatalogRepository,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedBrandId by rememberSaveable { mutableStateOf<String?>(null) }
    var includeOutOfStock by rememberSaveable { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }
    var generating by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedBrand = meta.brand(selectedBrandId)

    fun runGeneration(brand: Brand, saveOnly: Boolean) {
        if (generating) return
        generating = true
        message = null
        error = null
        scope.launch {
            try {
                val allProducts = repository.allProductsOfBrand(brand.id)
                val products = if (includeOutOfStock) {
                    allProducts
                } else {
                    allProducts.filter { it.inStock }
                }
                if (products.isEmpty()) {
                    error = if (allProducts.isEmpty()) {
                        "La marca ${brand.name} aún no tiene dulces en el catálogo."
                    } else {
                        "No hay dulces disponibles de ${brand.name}. Activa «Incluir agotados» o agrega productos."
                    }
                    return@launch
                }

                val bytes = withContext(Dispatchers.IO) {
                    BrandCatalogPdf.generate(
                        context = context,
                        brand = brand,
                        products = products,
                        meta = meta,
                    )
                }
                val fileName = BrandCatalogPdf.fileNameFor(brand)

                if (saveOnly) {
                    val location = withContext(Dispatchers.IO) {
                        PdfShare.saveToDownloads(context, fileName, bytes)
                    }
                    message = "PDF guardado en $location"
                } else {
                    val file = withContext(Dispatchers.IO) {
                        PdfShare.writeToCache(context, fileName, bytes)
                    }
                    PdfShare.share(
                        context = context,
                        file = file,
                        subject = "Catálogo ${brand.name} - CHUICA",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "No se pudo generar el PDF: ${e.toUserMessage()}"
            } finally {
                generating = false
            }
        }
    }

    val cardShape = MaterialTheme.shapes.large

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(
                text = "Catálogo en PDF",
                style = MaterialTheme.typography.headlineMedium,
                color = OilerNavy,
            )
            Text(
                text = "Genera un PDF con los dulces y precios de una marca para compartirlo o guardarlo.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        }

        // 1 y 2: marca + opciones
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Color.White)
                .border(1.dp, CardBorder, cardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "1 · Elige la marca",
                style = MaterialTheme.typography.titleMedium,
                color = OilerNavy,
            )

            if (meta.brands.isEmpty()) {
                Text(
                    text = "No hay marcas en el catálogo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            } else {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                            .clickable { menuExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selectedBrand != null) {
                            BrandLogoBadge(brand = selectedBrand, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = selectedBrand.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = OilerNavy,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Text(
                                text = "Elegir marca...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Icon(
                            imageVector = ChuicaIcons.KeyboardArrowDown,
                            contentDescription = "Elegir marca",
                            tint = TextMuted,
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.widthIn(min = 260.dp),
                    ) {
                        meta.brands.forEach { brand ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        BrandLogoBadge(brand = brand, size = 28.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = brand.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OilerNavy,
                                        )
                                    }
                                },
                                onClick = {
                                    selectedBrandId = brand.id
                                    menuExpanded = false
                                    message = null
                                    error = null
                                },
                            )
                        }
                    }
                }

                val brandCount = selectedBrandId?.let { meta.productCountByBrand(it) } ?: 0
                if (selectedBrand != null && brandCount > 0) {
                    Text(
                        text = "$brandCount ${if (brandCount == 1) "dulce registrado" else "dulces registrados"} para esta marca.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CardBorder)
            )

            Text(
                text = "2 · Opciones",
                style = MaterialTheme.typography.titleMedium,
                color = OilerNavy,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { includeOutOfStock = !includeOutOfStock }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = includeOutOfStock,
                    onCheckedChange = { includeOutOfStock = it },
                    colors = CheckboxDefaults.colors(checkedColor = SunsetOrange),
                )
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Incluir productos agotados",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = OilerNavy,
                    )
                    Text(
                        text = "Los agotados aparecen en el PDF marcados como «Agotado».",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }

            Text(
                text = "Cada dulce incluye: foto, nombre, tipo, precio en soles, estado y descripción.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }

        // 3: acciones
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Color.White)
                .border(1.dp, CardBorder, cardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "3 · Genera el PDF",
                style = MaterialTheme.typography.titleMedium,
                color = OilerNavy,
            )

            val canGenerate = selectedBrand != null && !generating

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(if (canGenerate) SunsetOrange else Color(0xFFF4C7B0))
                    .clickable(enabled = canGenerate) {
                        selectedBrand?.let { runGeneration(it, saveOnly = false) }
                    }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (generating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Generando PDF...",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                } else {
                    Icon(
                        imageVector = ChuicaIcons.Share,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Compartir PDF",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .border(1.dp, CardBorder, RoundedCornerShape(50))
                    .clickable(enabled = canGenerate) {
                        selectedBrand?.let { runGeneration(it, saveOnly = true) }
                    }
                    .padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ChuicaIcons.Download,
                    contentDescription = null,
                    tint = if (canGenerate) OilerNavy else TextMuted,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Guardar en Descargas",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canGenerate) OilerNavy else TextMuted,
                )
            }

            if (selectedBrand == null) {
                Text(
                    text = "Selecciona una marca para continuar.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }

            message?.let { text ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE1F4F3))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ChuicaIcons.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = OilerNavy,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            error?.let { text ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFDECEA))
                        .padding(12.dp)
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF8F2A1D),
                    )
                }
            }
        }

        Text(
            text = "El PDF se genera en la tablet con los datos del catálogo; también funciona sin conexión con la información ya guardada.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
    }
}
