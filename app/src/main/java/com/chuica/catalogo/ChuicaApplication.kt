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
     *
     * 512 MB: el catálogo completo puede superar los 100 MB de imágenes (hoy
     * ~134 MB); con 96 MB la caché se llenaba y borraba las fotos más antiguas.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("chuica_images"))
                .maxSizeBytes(512L * 1024 * 1024)
                .build()
        }
        .respectCacheHeaders(false)
        .build()
}
