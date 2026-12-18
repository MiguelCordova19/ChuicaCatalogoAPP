package com.chuica.catalogo.data.cache

import android.content.Context
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest

/**
 * Descarga fotos y logos por adelantado para que queden en la caché de disco de
 * Coil. Así, cuando la tablet no tenga internet, las imágenes ya guardadas se
 * siguen mostrando desde la caché.
 */
object ImagePrefetcher {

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
}
