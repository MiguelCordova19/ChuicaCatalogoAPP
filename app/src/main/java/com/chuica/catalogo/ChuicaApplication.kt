package com.chuica.catalogo

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import com.chuica.catalogo.data.AppContainer

class ChuicaApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /**
     * Caché de imágenes propia (Coil): se guarda una copia en disco de fotos y
     * logos y no se respetan las cabeceras de expiración, para que las imágenes
     * ya descargadas sigan disponibles cuando la tablet esté sin internet.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("chuica_images"))
                .maxSizeBytes(96L * 1024 * 1024)
                .build()
        }
        .respectCacheHeaders(false)
        .build()
}
