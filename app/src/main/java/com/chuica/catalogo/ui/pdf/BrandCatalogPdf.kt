package com.chuica.catalogo.ui.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.chuica.catalogo.R
import com.chuica.catalogo.data.model.Brand
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.repository.CatalogMeta
import java.io.ByteArrayOutputStream
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Genera un catálogo de precios en PDF (A4) con los dulces de una marca.
 *
 * Usa `PdfDocument` nativo de Android (sin librerías externas) y dibuja:
 * cabecera con logo/nombre de la marca, tabla con nombre, tipo, precio, estado
 * y descripción de cada dulce, y pie con el número de página.
 */
object BrandCatalogPdf {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    private const val FOOTER_AREA = 36f
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 36f - FOOTER_AREA

    private val NAVY = 0xFF19244E.toInt()
    private val ORANGE = 0xFFF36B2E.toInt()
    private val MUTED = 0xFF6B7280.toInt()
    private val GRAY = 0xFF8A8F9C.toInt()
    private val BORDER = 0xFFE8E2D8.toInt()
    private val SOFT = 0xFFF6F4F0.toInt()
    private val GREEN = 0xFF177E75.toInt()

    /** Nombre de archivo sugerido: CHUICA_<Marca>_<fecha>.pdf */
    fun fileNameFor(brand: Brand, now: Date = Date()): String {
        val normalized = Normalizer.normalize(brand.name, Normalizer.Form.NFD)
        val slug = normalized
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "Marca" }
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        return "CHUICA_${slug}_$date.pdf"
    }

    suspend fun generate(
        context: Context,
        brand: Brand,
        products: List<Product>,
        meta: CatalogMeta,
        includeDescription: Boolean = true,
        now: Date = Date(),
    ): ByteArray {
        // Logo de la marca y foto de portada de cada dulce (desde la caché de Coil).
        val logo = loadImage(context, brand.logoUrl, 160)
        val productImages = HashMap<String, Bitmap?>(products.size)
        products.forEach { product ->
            productImages[product.id] = loadImage(context, product.coverImageUrl, 160)
        }

        val fonts = Fonts(
            regular = font(context, R.font.plus_jakarta_sans_regular, Typeface.DEFAULT),
            medium = font(context, R.font.plus_jakarta_sans_medium, Typeface.DEFAULT),
            semibold = font(context, R.font.plus_jakarta_sans_semibold, Typeface.DEFAULT_BOLD),
            bold = font(context, R.font.plus_jakarta_sans_bold, Typeface.DEFAULT_BOLD),
            extraBold = font(context, R.font.plus_jakarta_sans_extrabold, Typeface.DEFAULT_BOLD),
        )
        val renderer = Renderer(
            brand = brand,
            meta = meta,
            fonts = fonts,
            logo = logo,
            productImages = productImages,
            now = now,
            includeDescription = includeDescription,
        )
        return renderer.render(products)
    }

    private fun font(context: Context, resId: Int, fallback: Typeface): Typeface =
        try {
            ResourcesCompat.getFont(context, resId) ?: fallback
        } catch (_: Exception) {
            fallback
        }

    /** Carga una imagen desde Coil (memoria o caché de disco); null si no existe. */
    private suspend fun loadImage(context: Context, url: String?, size: Int): Bitmap? {
        if (url.isNullOrBlank()) return null
        return try {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(size)
                .allowHardware(false)
                .build()
            when (val result = context.imageLoader.execute(request)) {
                is SuccessResult -> {
                    val drawable = result.drawable
                    if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                        val bitmap = drawable.toBitmap()
                        if (bitmap.width > 0 && bitmap.height > 0) bitmap else null
                    } else {
                        null
                    }
                }

                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private data class Fonts(
        val regular: Typeface,
        val medium: Typeface,
        val semibold: Typeface,
        val bold: Typeface,
        val extraBold: Typeface,
    )

    private class Renderer(
        private val brand: Brand,
        private val meta: CatalogMeta,
        private val fonts: Fonts,
        private val logo: Bitmap?,
        private val productImages: Map<String, Bitmap?>,
        private val now: Date,
        private val includeDescription: Boolean,
    ) {
        private val document = PdfDocument()
        private val brandColor = brand.color.toInt()

        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }

        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var pageNumber = 0
        private var y = 0f

        private val tagPaint = textPaint(8.5f, fonts.bold, ORANGE)
        private val subtitlePaint = textPaint(9.5f, fonts.regular, MUTED)
        private val productNamePaint = textPaint(11.5f, fonts.bold, NAVY)
        private val productMetaPaint = textPaint(9f, fonts.medium, MUTED)
        private val productMetaBoldPaint = textPaint(9f, fonts.bold, GREEN)
        private val pricePaint = textPaint(11.5f, fonts.bold, ORANGE)
        private val priceGrayPaint = textPaint(11.5f, fonts.bold, GRAY)
        private val descPaint = textPaint(9f, fonts.regular, MUTED)
        private val tableHeadPaint = textPaint(8f, fonts.bold, MUTED)
        private val tableHeadRightPaint = textPaint(8f, fonts.bold, MUTED).apply {
            textAlign = Paint.Align.RIGHT
        }
        private val footerPaint = textPaint(8f, fonts.regular, MUTED)
        private val footerRightPaint = textPaint(8f, fonts.semibold, MUTED).apply {
            textAlign = Paint.Align.RIGHT
        }
        private val pageBrandPaint = textPaint(11f, fonts.bold, brandColor)
        private val pageRightPaint = textPaint(8.5f, fonts.medium, MUTED).apply {
            textAlign = Paint.Align.RIGHT
        }

        private fun textPaint(size: Float, typeface: Typeface, color: Int): TextPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.typeface = typeface
                this.color = color
            }

        fun render(products: List<Product>): ByteArray {
            startFirstPage(products.size)
            products.forEach { product -> drawProduct(product) }
            finishCurrentPage()

            val output = ByteArrayOutputStream()
            document.writeTo(output)
            document.close()
            return output.toByteArray()
        }

        private fun startFirstPage(totalProducts: Int) {
            val newPage = beginPage()
            val c = newPage.canvas

            // Barra superior con el color de la marca
            fill.color = brandColor
            c.drawRoundRect(RectF(MARGIN, 34f, PAGE_WIDTH - MARGIN, 40f), 3f, 3f, fill)

            val logoLeft = MARGIN
            val logoTop = 56f
            val logoSize = 62f
            drawBrandMark(c, logoLeft, logoTop, logoSize)

            val textLeft = logoLeft + logoSize + 16f
            val textWidth = (PAGE_WIDTH - MARGIN - textLeft).toInt().coerceAtLeast(120)
            c.drawText("CHUICA  ·  CATÁLOGO DE PRECIOS", textLeft, logoTop + 11f, tagPaint)

            val titlePaint = textPaint(23f, fonts.extraBold, brandColor)
            val titleLayout = StaticLayout.Builder
                .obtain(brand.name, 0, brand.name.length, titlePaint, textWidth)
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
            c.save()
            c.translate(textLeft, logoTop + 18f)
            titleLayout.draw(c)
            c.restore()

            val date = SimpleDateFormat(
                "dd/MM/yyyy",
                Locale.Builder().setLanguage("es").setRegion("PE").build(),
            ).format(now)
            val countText = if (totalProducts == 1) "1 dulce" else "$totalProducts dulces"
            val infoBaseline = logoTop + 18f + titleLayout.height + 12f
            c.drawText("$countText  ·  Generado el $date", textLeft, infoBaseline, subtitlePaint)

            y = maxOf(logoTop + logoSize, infoBaseline + 4f) + 16f
            fill.color = BORDER
            c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 1f, fill)
            y += 14f
            drawTableHeader(c)
        }

        private fun beginPage(): PdfDocument.Page {
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val newPage = document.startPage(info)
            page = newPage
            canvas = newPage.canvas
            return newPage
        }

        private fun startNextPage() {
            val newPage = beginPage()
            val c = newPage.canvas
            drawBrandMark(c, MARGIN, 32f, 26f)
            c.drawText(brand.name, MARGIN + 34f, 49f, pageBrandPaint)
            c.drawText("Catálogo de precios", PAGE_WIDTH - MARGIN, 49f, pageRightPaint)
            y = 68f
            fill.color = BORDER
            c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 1f, fill)
            y += 10f
            drawTableHeader(c)
        }

        private fun finishCurrentPage() {
            val currentPage = page ?: return
            val c = canvas ?: return
            val lineY = PAGE_HEIGHT - 36f
            fill.color = BORDER
            c.drawRect(MARGIN, lineY, PAGE_WIDTH - MARGIN, lineY + 0.8f, fill)
            val baseline = lineY + 14f
            c.drawText(
                "CHUICA  ·  Precios en soles (S/) referenciales",
                MARGIN,
                baseline,
                footerPaint,
            )
            c.drawText("Página $pageNumber", PAGE_WIDTH - MARGIN, baseline, footerRightPaint)
            document.finishPage(currentPage)
            page = null
            canvas = null
        }

        private fun drawBrandMark(c: Canvas, left: Float, top: Float, size: Float) {
            val bitmap = logo
            if (bitmap != null) {
                val rect = RectF(left, top, left + size, top + size)
                fill.color = AndroidColor.WHITE
                c.drawRoundRect(rect, size * 0.26f, size * 0.26f, fill)
                stroke.color = BORDER
                c.drawRoundRect(rect, size * 0.26f, size * 0.26f, stroke)
                val pad = size * 0.16f
                val box = size - pad * 2f
                val scale = minOf(box / bitmap.width, box / bitmap.height)
                val w = bitmap.width * scale
                val h = bitmap.height * scale
                val dest = RectF(
                    left + (size - w) / 2f,
                    top + (size - h) / 2f,
                    left + (size + w) / 2f,
                    top + (size + h) / 2f,
                )
                c.drawBitmap(bitmap, null, dest, bitmapPaint)
            } else {
                fill.color = brandColor
                c.drawCircle(left + size / 2f, top + size / 2f, size / 2f, fill)
                val initials = brand.initials.ifBlank { "?" }
                val p = textPaint(size * 0.34f, fonts.extraBold, AndroidColor.WHITE).apply {
                    textAlign = Paint.Align.CENTER
                }
                val baseline = top + size / 2f - (p.ascent() + p.descent()) / 2f
                c.drawText(initials, left + size / 2f, baseline, p)
            }
        }

        private fun drawTableHeader(c: Canvas) {
            val top = y
            fill.color = SOFT
            c.drawRoundRect(RectF(MARGIN, top, PAGE_WIDTH - MARGIN, top + 22f), 6f, 6f, fill)
            val baseline = top + 15f
            c.drawText("DULCE", MARGIN + 10f, baseline, tableHeadPaint)
            c.drawText("PRECIO", PAGE_WIDTH - MARGIN - 10f, baseline, tableHeadRightPaint)
            y = top + 22f + 10f
        }

        private fun drawProduct(product: Product) {
            val typeName = meta.type(product.typeId)?.name
                ?: meta.category(product.categoryId)?.name
                ?: "Sin tipo"
            val priceText = "S/ " + String.format(Locale.US, "%.2f", product.price)
            val priceTextPaint = if (product.inStock) pricePaint else priceGrayPaint
            priceTextPaint.textAlign = Paint.Align.RIGHT
            val priceWidth = priceTextPaint.measureText(priceText)

            // Columna izquierda: miniatura de la foto del dulce.
            val thumbSize = 52f
            val textLeft = MARGIN + thumbSize + 12f
            val textWidth = PAGE_WIDTH - MARGIN - textLeft

            val nameWidth = (textWidth - priceWidth - 16f).toInt().coerceAtLeast(100)
            val nameLayout = StaticLayout.Builder
                .obtain(product.name, 0, product.name.length, productNamePaint, nameWidth)
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()

            val description = product.description.trim()
            val descLayout = if (includeDescription && description.isNotEmpty()) {
                StaticLayout.Builder
                    .obtain(description, 0, description.length, descPaint, textWidth.toInt() - 2)
                    .setMaxLines(3)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setLineSpacing(1.5f, 1.0f)
                    .build()
            } else {
                null
            }

            val metaLineHeight = 14f
            val textBlockHeight = 8f + nameLayout.height + 3f + metaLineHeight +
                (descLayout?.let { 3f + it.height } ?: 0f)
            val thumbBlockHeight = 8f + thumbSize
            val rowHeight = maxOf(textBlockHeight, thumbBlockHeight) + 9f

            if (y + rowHeight > BOTTOM_LIMIT) {
                finishCurrentPage()
                startNextPage()
            }
            val c = canvas ?: return
            val rowTop = y
            val textTop = rowTop + 8f

            // Foto del dulce (o su inicial si no tiene foto) junto a la información
            drawThumbnail(
                c = c,
                image = productImages[product.id],
                productName = product.name,
                accentColor = brandColor,
                left = MARGIN,
                top = textTop,
                size = thumbSize,
            )

            // Nombre del dulce (hasta 2 líneas) y precio alineado a la derecha
            c.save()
            c.translate(textLeft, textTop)
            nameLayout.draw(c)
            c.restore()
            c.drawText(
                priceText,
                PAGE_WIDTH - MARGIN,
                textTop + nameLayout.getLineBaseline(0),
                priceTextPaint,
            )

            // Tipo de dulce + estado
            var cursorY = textTop + nameLayout.height + 3f
            val metaBaseline = cursorY + 10f
            c.drawText(typeName, textLeft, metaBaseline, productMetaPaint)
            val typeWidth = productMetaPaint.measureText(typeName)
            val separator = "  ·  "
            c.drawText(separator, textLeft + typeWidth, metaBaseline, productMetaPaint)
            val separatorWidth = productMetaPaint.measureText(separator)
            val statusText = if (product.inStock) "Disponible" else "Agotado"
            val statusPaint = if (product.inStock) {
                productMetaBoldPaint
            } else {
                textPaint(9f, fonts.bold, GRAY)
            }
            c.drawText(statusText, textLeft + typeWidth + separatorWidth, metaBaseline, statusPaint)
            cursorY += metaLineHeight

            // Descripción (hasta 3 líneas)
            if (descLayout != null) {
                cursorY += 3f
                c.save()
                c.translate(textLeft, cursorY)
                descLayout.draw(c)
                c.restore()
                cursorY += descLayout.height
            }

            // Línea separadora
            val separatorY = maxOf(cursorY, textTop + thumbSize) + 8f
            fill.color = BORDER
            c.drawRect(MARGIN, separatorY, PAGE_WIDTH - MARGIN, separatorY + 0.8f, fill)
            y = separatorY + 9f
        }

        /**
         * Dibuja la miniatura cuadrada del dulce: la foto completa (sin recortar)
         * sobre un fondo suave; si el dulce no tiene foto, muestra su inicial.
         */
        private fun drawThumbnail(
            c: Canvas,
            image: Bitmap?,
            productName: String,
            accentColor: Int,
            left: Float,
            top: Float,
            size: Float,
        ) {
            val rect = RectF(left, top, left + size, top + size)
            val radius = 9f
            fill.color = SOFT
            c.drawRoundRect(rect, radius, radius, fill)

            if (image != null) {
                val pad = 2.5f
                val box = size - pad * 2f
                val scale = minOf(box / image.width, box / image.height)
                val w = image.width * scale
                val h = image.height * scale
                val dest = RectF(
                    left + (size - w) / 2f,
                    top + (size - h) / 2f,
                    left + (size + w) / 2f,
                    top + (size + h) / 2f,
                )
                val clipPath = Path().apply {
                    addRoundRect(rect, radius, radius, Path.Direction.CW)
                }
                c.save()
                c.clipPath(clipPath)
                c.drawBitmap(image, null, dest, bitmapPaint)
                c.restore()
            } else {
                val initial = productName.trim().firstOrNull()?.uppercase() ?: "?"
                val initialPaint = textPaint(size * 0.38f, fonts.extraBold, accentColor).apply {
                    textAlign = Paint.Align.CENTER
                }
                val baseline = top + size / 2f -
                    (initialPaint.ascent() + initialPaint.descent()) / 2f
                c.drawText(initial, left + size / 2f, baseline, initialPaint)
            }
        }
    }
}
