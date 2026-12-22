package com.chuica.catalogo.data.cache

import android.content.Context
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger

/** Resultado de descargar imágenes para la caché local. */
data class ImageDownloadStats(
    val total: Int,
    val downloaded: Int,
    val failed: Int,
)

/**
 * Descarga fotos y logos por adelantado para que queden en la caché de disco de
 * Coil. Así, cuando la tablet no tenga internet, las imágenes ya guardadas se
 * siguen mostrando desde la caché.
 */
object ImagePrefetcher {

    /** Cuántas descargas de imágenes se hacen a la vez. */
    private const val MAX_PARALLEL_DOWNLOADS = 6

    /** Dispara la descarga en segundo plano sin esperar a que termine. */
    fun prefetch(context: Context, urls: List<String>) {
        if (urls.isEmpty()) return
        val appContext = context.applicationContext
        val loader = appContext.imageLoader
        urls.asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { url ->
                val request = ImageRequest.Builder(appContext)
                    .data(url)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
                // Sin target: solo interesa dejar la imagen en la caché de disco.
                loader.enqueue(request)
            }
    }

    /**
     * Descarga todas las imágenes indicadas y espera a que terminen, informando
     * el avance con [onProgress] (`processed`, `total`, `failed`).
     *
     * Las imágenes que ya estaban en la caché de disco se resuelven al instante;
     * las fallidas (sin internet, 404, etc.) se cuentan en `failed` sin cortar
     * el resto de la descarga.
     */
    suspend fun download(
        context: Context,
        urls: List<String>,
        onProgress: (processed: Int, total: Int, failed: Int) -> Unit = { _, _, _ -> },
    ): ImageDownloadStats {
        val unique = urls.filter { it.isNotBlank() }.distinct()
        val total = unique.size
        if (total == 0) return ImageDownloadStats(total = 0, downloaded = 0, failed = 0)

        val appContext = context.applicationContext
        val loader = appContext.imageLoader
        val processed = AtomicInteger(0)
        val failed = AtomicInteger(0)
        val semaphore = Semaphore(MAX_PARALLEL_DOWNLOADS)

        coroutineScope {
            unique.map { url ->
                async {
                    semaphore.withPermit {
                        val request = ImageRequest.Builder(appContext)
                            .data(url)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build()
                        val ok = try {
                            loader.execute(request) is SuccessResult
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            false
                        }
                        if (!ok) failed.incrementAndGet()
                        onProgress(processed.incrementAndGet(), total, failed.get())
                    }
                }
            }.awaitAll()
        }

        val failedCount = failed.get()
        return ImageDownloadStats(
            total = total,
            downloaded = total - failedCount,
            failed = failedCount,
        )
    }
}
