package com.chuica.catalogo.data.cache

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Conteo de productos disponibles (en stock) agrupado por entidad. */
data class CachedProductCounts(
    val categories: Map<String, Int>,
    val types: Map<String, Int>,
    val brands: Map<String, Int>,
)

/** Metadatos guardados en disco (JSON tal como llegó de Supabase). */
data class CachedMeta(
    val categoriesJson: String,
    val typesJson: String,
    val brandsJson: String,
    val bannersJson: String?,
    val countsJson: String?,
)

/**
 * Caché local del catálogo en un archivo JSON dentro de la app.
 *
 * Guarda las respuestas tal como llegan de Supabase (categorías, tipos, marcas,
 * banners, contadores y productos) para poder mostrar el catálogo sin conexión.
 * También guarda el punto de control de la sincronización incremental
 * (`last_product_sync_at`) y la fecha de la última sincronización completa.
 */
class CatalogCache(context: Context) {

    private val file = File(context.filesDir, FILE_NAME)
    private val lock = Any()
    private var root: JSONObject? = null

    private fun loadLocked(): JSONObject {
        root?.let { return it }
        val loaded = try {
            if (file.exists()) JSONObject(file.readText()) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        root = loaded
        return loaded
    }

    private fun persistLocked(data: JSONObject) {
        try {
            val temp = File(file.parentFile, "$FILE_NAME.tmp")
            temp.writeText(data.toString())
            if (file.exists()) file.delete()
            if (!temp.renameTo(file)) {
                file.writeText(data.toString())
                temp.delete()
            }
        } catch (_: Exception) {
            // Si falla la escritura seguimos con la copia en memoria.
        }
    }

    suspend fun saveMeta(
        categoriesJson: String,
        typesJson: String,
        brandsJson: String,
        bannersJson: String?,
        countsJson: String?,
    ) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val data = loadLocked()
            data.put("categories", JSONArray(categoriesJson))
            data.put("candy_types", JSONArray(typesJson))
            data.put("brands", JSONArray(brandsJson))
            if (bannersJson != null) data.put("banners", JSONArray(bannersJson))
            if (countsJson != null) data.put("catalog_counts", JSONArray(countsJson))
            data.put("updated_at", System.currentTimeMillis())
            persistLocked(data)
        }
    }

    suspend fun loadMeta(): CachedMeta? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val data = loadLocked()
            val categories = data.optJSONArray("categories") ?: return@synchronized null
            val types = data.optJSONArray("candy_types") ?: return@synchronized null
            val brands = data.optJSONArray("brands") ?: return@synchronized null
            CachedMeta(
                categoriesJson = categories.toString(),
                typesJson = types.toString(),
                brandsJson = brands.toString(),
                bannersJson = data.optJSONArray("banners")?.toString(),
                countsJson = data.optJSONArray("catalog_counts")?.toString(),
            )
        }
    }

    /** Agrega o actualiza productos sin borrar los que ya estaban guardados. */
    suspend fun upsertProducts(productsJson: String) = withContext(Dispatchers.IO) {
        val incoming = try {
            JSONArray(productsJson)
        } catch (_: Exception) {
            return@withContext
        }
        if (incoming.length() == 0) return@withContext

        synchronized(lock) {
            val data = loadLocked()
            val byId = LinkedHashMap<String, JSONObject>()
            data.optJSONArray("products")?.let { existing ->
                for (index in 0 until existing.length()) {
                    val obj = existing.optJSONObject(index) ?: continue
                    val id = obj.optString("id")
                    if (id.isNotEmpty()) byId[id] = obj
                }
            }
            for (index in 0 until incoming.length()) {
                val obj = incoming.optJSONObject(index) ?: continue
                val id = obj.optString("id")
                if (id.isNotEmpty()) byId[id] = obj
            }
            data.put("products", JSONArray(byId.values))
            data.put("updated_at", System.currentTimeMillis())
            persistLocked(data)
        }
    }

    /** Reemplaza la lista completa de productos (sincronización total). */
    suspend fun replaceProducts(productsJson: String) = withContext(Dispatchers.IO) {
        val incoming = try {
            JSONArray(productsJson)
        } catch (_: Exception) {
            JSONArray()
        }
        synchronized(lock) {
            val data = loadLocked()
            data.put("products", incoming)
            data.put("updated_at", System.currentTimeMillis())
            persistLocked(data)
        }
    }

    suspend fun readProductsJson(): String? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val products = loadLocked().optJSONArray("products")
            if (products == null || products.length() == 0) null else products.toString()
        }
    }

    suspend fun productCount(): Int = withContext(Dispatchers.IO) {
        synchronized(lock) { loadLocked().optJSONArray("products")?.length() ?: 0 }
    }

    /**
     * Cuenta solo los productos con `in_stock = true` de la caché local, para
     * que los contadores de categorías, tipos y marcas no incluyan agotados.
     * Devuelve null si todavía no hay productos guardados.
     */
    suspend fun countInStockProducts(): CachedProductCounts? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val products = loadLocked().optJSONArray("products") ?: return@synchronized null
            if (products.length() == 0) return@synchronized null
            val categories = HashMap<String, Int>()
            val types = HashMap<String, Int>()
            val brands = HashMap<String, Int>()
            for (index in 0 until products.length()) {
                val obj = products.optJSONObject(index) ?: continue
                if (!obj.optBoolean("in_stock", true)) continue
                obj.optString("category_id").takeIf { it.isNotBlank() }?.let {
                    categories[it] = (categories[it] ?: 0) + 1
                }
                obj.optString("type_id").takeIf { it.isNotBlank() }?.let {
                    types[it] = (types[it] ?: 0) + 1
                }
                obj.optString("brand_id").takeIf { it.isNotBlank() }?.let {
                    brands[it] = (brands[it] ?: 0) + 1
                }
            }
            CachedProductCounts(categories = categories, types = types, brands = brands)
        }
    }

    suspend fun readProductIds(): Set<String> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val result = HashSet<String>()
            loadLocked().optJSONArray("products")?.let { products ->
                for (index in 0 until products.length()) {
                    val id = products.optJSONObject(index)?.optString("id").orEmpty()
                    if (id.isNotEmpty()) result.add(id)
                }
            }
            result
        }
    }

    /** Quita de la caché los productos que ya no existen en el servidor. */
    suspend fun removeProductsNotIn(keepIds: Set<String>) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val data = loadLocked()
            val existing = data.optJSONArray("products") ?: return@synchronized
            val kept = JSONArray()
            for (index in 0 until existing.length()) {
                val obj = existing.optJSONObject(index) ?: continue
                val id = obj.optString("id")
                if (id in keepIds) kept.put(obj)
            }
            data.put("products", kept)
            data.put("updated_at", System.currentTimeMillis())
            persistLocked(data)
        }
    }

    /** Último `updated_at` de producto ya sincronizado (punto de control delta). */
    suspend fun lastProductSyncAt(): String? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            loadLocked().optString(KEY_LAST_PRODUCT_SYNC).takeIf { it.isNotBlank() }
        }
    }

    suspend fun setLastProductSyncAt(value: String?) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val data = loadLocked()
            if (value == null || value.isBlank()) data.remove(KEY_LAST_PRODUCT_SYNC)
            else data.put(KEY_LAST_PRODUCT_SYNC, value)
            persistLocked(data)
        }
    }

    /** Momento (reloj del dispositivo) de la última sincronización completa. */
    suspend fun lastFullSyncAt(): Long = withContext(Dispatchers.IO) {
        synchronized(lock) { loadLocked().optLong(KEY_LAST_FULL_SYNC, 0L) }
    }

    suspend fun setLastFullSyncAt(value: Long) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            loadLocked().put(KEY_LAST_FULL_SYNC, value)
            persistLocked(loadLocked())
        }
    }

    private companion object {
        const val FILE_NAME = "catalog-cache.json"
        const val KEY_LAST_PRODUCT_SYNC = "last_product_sync_at"
        const val KEY_LAST_FULL_SYNC = "last_full_sync_at"
    }
}
