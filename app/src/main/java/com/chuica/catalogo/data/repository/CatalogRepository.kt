package com.chuica.catalogo.data.repository

import com.chuica.catalogo.data.cache.CachedMeta
import com.chuica.catalogo.data.cache.CatalogCache
import com.chuica.catalogo.data.cache.ImageDownloadStats
import com.chuica.catalogo.data.model.Brand
import com.chuica.catalogo.data.model.CandyType
import com.chuica.catalogo.data.model.CatalogBanner
import com.chuica.catalogo.data.model.Category
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.model.ProductBadge
import com.chuica.catalogo.data.model.ProductFilter
import com.chuica.catalogo.data.model.ProductSort
import com.chuica.catalogo.data.model.defaultBanners
import com.chuica.catalogo.data.remote.SupabaseRestClient
import com.chuica.catalogo.data.remote.SupabaseNetworkException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/**
 * Categorías, tipos de dulce, marcas, banners y contadores de productos: la
 * información "de apoyo" que la app necesita además de los productos.
 */
data class CatalogMeta(
    val categories: List<Category>,
    val types: List<CandyType>,
    val brands: List<Brand>,
    val banners: List<CatalogBanner> = defaultBanners,
    val categoryCounts: Map<String, Int> = emptyMap(),
    val typeCounts: Map<String, Int> = emptyMap(),
    val brandCounts: Map<String, Int> = emptyMap(),
) {
    private val categoriesById = categories.associateBy { it.id }
    private val typesById = types.associateBy { it.id }
    private val brandsById = brands.associateBy { it.id }

    fun category(id: String?): Category? = id?.let { categoriesById[it] }
    fun type(id: String?): CandyType? = id?.let { typesById[it] }
    fun brand(id: String?): Brand? = id?.let { brandsById[it] }

    fun typesOf(categoryId: String): List<CandyType> =
        types.filter { it.categoryId == categoryId }

    fun productCount(categoryId: String): Int = categoryCounts[categoryId] ?: 0
    fun productCountByType(typeId: String): Int = typeCounts[typeId] ?: 0
    fun productCountByBrand(brandId: String): Int = brandCounts[brandId] ?: 0
}

private data class Counts(
    val categories: Map<String, Int>,
    val types: Map<String, Int>,
    val brands: Map<String, Int>,
)

data class ProductPage(
    val items: List<Product>,
    val total: Int,
)

/** Etapas de la descarga completa para uso sin conexión (pantalla Actualizaciones). */
enum class DownloadPhase {
    CONNECTING,
    META,
    PRODUCTS,
    SAVING,
    IMAGES,
}

/** Avance de [CatalogRepository.downloadAllForOffline]. */
data class DownloadProgress(
    val phase: DownloadPhase,
    val current: Int = 0,
    val total: Int = 0,
)

/** Resumen de una descarga completa guardada en la tablet. */
data class DownloadSummary(
    val categories: Int,
    val types: Int,
    val brands: Int,
    val banners: Int,
    val products: Int,
    val imagesTotal: Int,
    val imagesDownloaded: Int,
    val imagesFailed: Int,
)

/**
 * Fuente única de datos del catálogo.
 *
 * - Con internet: lee de Supabase y va guardando todo en [CatalogCache].
 * - Sin internet: usa la caché local (metadatos, productos e imágenes), así
 *   que la app sigue siendo navegable y buscable sin conexión. Detecta la falta
 *   de conexión con [isOnline] para no perder segundos esperando timeouts.
 */
class CatalogRepository(
    private val api: SupabaseRestClient,
    private val cache: CatalogCache,
    private val isOnline: () -> Boolean = { true },
    private val prefetchImages: (List<String>) -> Unit = {},
    private val downloadImages: suspend (
        urls: List<String>,
        onProgress: (processed: Int, total: Int, failed: Int) -> Unit,
    ) -> ImageDownloadStats = { _, _ -> ImageDownloadStats(0, 0, 0) },
) {
    private val metaMutex = Mutex()
    private val syncMutex = Mutex()

    @Volatile
    private var cachedMeta: CatalogMeta? = null

    private val _totalProducts = MutableStateFlow<Int?>(null)

    /** Total de productos que cumplen el último filtro consultado. */
    val totalProducts: StateFlow<Int?> = _totalProducts.asStateFlow()

    private fun offlineException() = SupabaseNetworkException(IOException("Sin conexión a internet"))

    /**
     * Devuelve los metadatos: primero los de memoria, luego los de disco y, si
     * no hay nada guardado, los descarga de Supabase.
     */
    suspend fun meta(forceRefresh: Boolean = false): CatalogMeta {
        if (!forceRefresh) {
            cachedMeta?.let { return it }
            loadCachedMeta()?.let {
                cachedMeta = it
                return it
            }
        }
        return metaMutex.withLock {
            if (!forceRefresh) cachedMeta?.let { return it }
            try {
                fetchMetaFromNetwork().also { cachedMeta = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                cachedMeta ?: loadCachedMeta()?.also { cachedMeta = it } ?: throw e
            }
        }
    }

    private suspend fun loadCachedMeta(): CatalogMeta? {
        val cached = cache.loadMeta() ?: return null
        return try {
            val storedCounts = cached.countsJson?.let { parseCounts(it) }
            val activeCounts = cache.countInStockProducts()
            CatalogMeta(
                categories = parseArray(cached.categoriesJson, ::parseCategory),
                types = parseArray(cached.typesJson, ::parseCandyType),
                brands = parseArray(cached.brandsJson, ::parseBrand),
                banners = cached.bannersJson
                    ?.let { parseArray(it, ::parseBanner) }
                    ?.ifEmpty { null }
                    ?: defaultBanners,
                categoryCounts = activeCounts?.categories ?: storedCounts?.categories ?: emptyMap(),
                typeCounts = activeCounts?.types ?: storedCounts?.types ?: emptyMap(),
                brandCounts = activeCounts?.brands ?: storedCounts?.brands ?: emptyMap(),
            )
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchMetaFromNetwork(): CatalogMeta = coroutineScope {
        if (!isOnline()) throw offlineException()
        val categoriesRequest = async {
            api.get(
                path = "categories",
                query = listOf(
                    "select" to "*",
                    "order" to "sort_order.asc,name.asc",
                ),
            )
        }
        val typesRequest = async {
            api.get(
                path = "candy_types",
                query = listOf(
                    "select" to "*",
                    "order" to "sort_order.asc,name.asc",
                ),
            )
        }
        val brandsRequest = async {
            api.get(
                path = "brands",
                query = listOf(
                    "select" to "*",
                    "order" to "sort_order.asc,name.asc",
                ),
            )
        }
        // Banners y contadores son opcionales: si la base de datos aún no tiene
        // la migración aplicada, la app sigue funcionando con valores locales.
        val bannersRequest = async {
            try {
                api.get(
                    path = "banners",
                    query = listOf(
                        "select" to "*",
                        "is_active" to "eq.true",
                        "order" to "sort_order.asc,title.asc",
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
        val countsRequest = async {
            try {
                api.get(
                    path = "catalog_counts",
                    query = listOf("select" to "*"),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

        val categoriesResponse = categoriesRequest.await()
        val typesResponse = typesRequest.await()
        val brandsResponse = brandsRequest.await()
        val bannersResponse = bannersRequest.await()
        val countsResponse = countsRequest.await()

        // Guardar la respuesta tal cual para el modo sin conexión.
        cache.saveMeta(
            categoriesJson = categoriesResponse.body,
            typesJson = typesResponse.body,
            brandsJson = brandsResponse.body,
            bannersJson = bannersResponse?.body,
            countsJson = countsResponse?.body,
        )

        val banners = bannersResponse
            ?.let { parseArray(it.body, ::parseBanner) }
            ?.ifEmpty { null }
            ?: defaultBanners
        val counts = countsResponse?.let { parseCounts(it.body) }

        CatalogMeta(
            categories = parseArray(categoriesResponse.body, ::parseCategory),
            types = parseArray(typesResponse.body, ::parseCandyType),
            brands = parseArray(brandsResponse.body, ::parseBrand),
            banners = banners,
            categoryCounts = counts?.categories ?: emptyMap(),
            typeCounts = counts?.types ?: emptyMap(),
            brandCounts = counts?.brands ?: emptyMap(),
        )
    }

    /**
     * Sincroniza el catálogo con Supabase.
     *
     * - Descarga los metadatos frescos (categorías, tipos, marcas, banners y
     *   contadores; son listas pequeñas).
     * - Productos: **sincronización incremental**. La primera vez (o cada
     *   [FULL_SYNC_INTERVAL_MS] o si se pide [forceFull]) descarga todo; las
     *   demás veces solo pide los productos con `updated_at` mayor que el
     *   último punto de control y luego concilia los IDs para detectar
     *   eliminaciones.
     * - Precarga en la caché de imágenes las fotos/logos nuevos.
     *
     * Lanza excepción si no hay conexión con Supabase (para que la UI sepa que
     * sigue sin red).
     */
    suspend fun syncAll(forceFull: Boolean = false): CatalogMeta = syncMutex.withLock {
        if (!isOnline()) throw offlineException()

        val meta = metaMutex.withLock {
            val fresh = fetchMetaFromNetwork()
            cachedMeta = fresh
            fresh
        }

        try {
            val checkpoint = cache.lastProductSyncAt()
            val lastFull = cache.lastFullSyncAt()
            val now = System.currentTimeMillis()
            val fullSync = forceFull ||
                checkpoint == null ||
                cache.productCount() == 0 ||
                (now - lastFull) > FULL_SYNC_INTERVAL_MS

            val changedRaw: List<JSONObject>
            if (fullSync) {
                changedRaw = fetchAllProductsRaw()
                val array = JSONArray()
                changedRaw.forEach { array.put(it) }
                cache.replaceProducts(array.toString())
                cache.setLastFullSyncAt(now)
                cache.setLastProductSyncAt(maxUpdatedAt(changedRaw))
            } else {
                changedRaw = fetchProductsUpdatedSince(checkpoint!!)
                if (changedRaw.isNotEmpty()) {
                    val array = JSONArray()
                    changedRaw.forEach { array.put(it) }
                    cache.upsertProducts(array.toString())
                    maxUpdatedAt(changedRaw)?.let { cache.setLastProductSyncAt(it) }
                }
                // Reconciliación de eliminaciones: quita de la caché lo que ya
                // no existe en el servidor.
                val remoteIds = fetchAllProductIds()
                cache.removeProductsNotIn(remoteIds)
            }

            // Solo se precargan las imágenes nuevas o modificadas (y los logos y
            // banners). Se hace en segundo plano para no frenar la sincronización.
            prefetchImages(collectImageUrls(changedRaw, meta).distinct())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Se actualizaron los metadatos pero no se pudo completar la parte
            // de productos: se conserva lo que ya había en la caché.
        }
        // Los contadores se calculan con la caché local usando solo productos
        // disponibles, para que no incluyan los marcados como agotados.
        val activeCounts = cache.countInStockProducts()
        val synced = if (activeCounts != null) {
            meta.copy(
                categoryCounts = activeCounts.categories,
                typeCounts = activeCounts.types,
                brandCounts = activeCounts.brands,
            )
        } else {
            meta
        }
        cachedMeta = synced
        synced
    }

    /**
     * Descarga TODO el catálogo para uso sin conexión y espera a que termine:
     * metadatos, todos los productos, su guardado en disco y todas las imágenes
     * (productos, logos de marcas y banners). Informa el avance con [onProgress].
     *
     * A diferencia de [syncAll], no se traga los errores: si algo falla (por
     * ejemplo, se corta el internet) lanza la excepción para que la pantalla de
     * Actualizaciones muestre que la descarga no se completó.
     */
    suspend fun downloadAllForOffline(
        onProgress: (DownloadProgress) -> Unit,
    ): DownloadSummary = syncMutex.withLock {
        onProgress(DownloadProgress(DownloadPhase.CONNECTING))
        if (!isOnline()) throw offlineException()

        // 1) Metadatos: categorías, tipos, marcas, banners y contadores.
        onProgress(DownloadProgress(DownloadPhase.META))
        val meta = metaMutex.withLock {
            val fresh = fetchMetaFromNetwork()
            cachedMeta = fresh
            fresh
        }

        // 2) Todos los productos, página por página, informando el avance.
        val raw = fetchAllProductsRaw { downloaded, total ->
            onProgress(DownloadProgress(DownloadPhase.PRODUCTS, downloaded, total))
        }

        // 3) Guardar productos y puntos de control en la caché local.
        onProgress(DownloadProgress(DownloadPhase.SAVING, raw.size, raw.size))
        val array = JSONArray()
        raw.forEach { array.put(it) }
        val now = System.currentTimeMillis()
        cache.replaceProducts(array.toString())
        cache.setLastFullSyncAt(now)
        cache.setLastProductSyncAt(maxUpdatedAt(raw))

        // 4) Imágenes (productos, logos y banners), esperando a que terminen.
        val urls = collectImageUrls(raw, meta).distinct()
        onProgress(DownloadProgress(DownloadPhase.IMAGES, 0, urls.size))
        val stats = downloadImages(urls) { processed, _, _ ->
            onProgress(DownloadProgress(DownloadPhase.IMAGES, processed, urls.size))
        }

        // 5) Contadores en memoria a partir de la caché recién guardada.
        val activeCounts = cache.countInStockProducts()
        val synced = if (activeCounts != null) {
            meta.copy(
                categoryCounts = activeCounts.categories,
                typeCounts = activeCounts.types,
                brandCounts = activeCounts.brands,
            )
        } else {
            meta
        }
        cachedMeta = synced

        DownloadSummary(
            categories = meta.categories.size,
            types = meta.types.size,
            brands = meta.brands.size,
            banners = meta.banners.size,
            products = raw.size,
            imagesTotal = stats.total,
            imagesDownloaded = stats.downloaded,
            imagesFailed = stats.failed,
        )
    }

    private suspend fun fetchProductsUpdatedSince(since: String): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var offset = 0
        while (true) {
            val response = api.get(
                path = "products",
                query = listOf(
                    "select" to "*",
                    "updated_at" to "gt.$since",
                    "order" to "updated_at.asc,id.asc",
                    "limit" to SNAPSHOT_PAGE_SIZE.toString(),
                    "offset" to offset.toString(),
                ),
            )
            val array = JSONArray(response.body)
            val count = array.length()
            for (index in 0 until count) {
                result += array.getJSONObject(index)
            }
            offset += count
            if (count < SNAPSHOT_PAGE_SIZE) break
        }
        return result
    }

    private suspend fun fetchAllProductIds(): Set<String> {
        val ids = HashSet<String>()
        var offset = 0
        while (true) {
            val response = api.get(
                path = "products",
                query = listOf(
                    "select" to "id",
                    "order" to "id.asc",
                    "limit" to SNAPSHOT_PAGE_SIZE.toString(),
                    "offset" to offset.toString(),
                ),
            )
            val array = JSONArray(response.body)
            val count = array.length()
            for (index in 0 until count) {
                val id = array.getJSONObject(index).optString("id")
                if (id.isNotEmpty()) ids.add(id)
            }
            offset += count
            if (count < SNAPSHOT_PAGE_SIZE) break
        }
        return ids
    }

    private fun maxUpdatedAt(products: List<JSONObject>): String? =
        products.mapNotNull { it.nullableString("updated_at") }.maxOrNull()

    private suspend fun fetchAllProductsRaw(
        onProgress: (downloaded: Int, total: Int) -> Unit = { _, _ -> },
    ): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var offset = 0
        var knownTotal = 0
        while (true) {
            val response = api.get(
                path = "products",
                query = listOf(
                    "select" to "*",
                    "order" to "name.asc",
                    "limit" to SNAPSHOT_PAGE_SIZE.toString(),
                    "offset" to offset.toString(),
                ),
                countExact = offset == 0,
            )
            val array = JSONArray(response.body)
            val count = array.length()
            if (offset == 0) knownTotal = response.totalCount ?: count
            for (index in 0 until count) {
                result += array.getJSONObject(index)
            }
            offset += count
            val total = if (knownTotal > 0) knownTotal else offset
            onProgress(minOf(offset, total), total)
            if (count < SNAPSHOT_PAGE_SIZE) break
        }
        return result
    }

    /** Productos destacados que muestra la pantalla de inicio. */
    suspend fun popularProducts(limit: Int = 8): List<Product> {
        if (!isOnline()) {
            return cachedPopularProducts(limit) ?: throw offlineException()
        }
        return try {
            val response = api.get(
                path = "products",
                query = listOf(
                    "select" to "*",
                    "in_stock" to "eq.true",
                    "badge" to "in.(NEW,POPULAR,SEASONAL)",
                    "order" to "name.asc",
                    "limit" to limit.toString(),
                ),
            )
            cache.upsertProducts(response.body)
            parseArray(response.body, ::parseProduct)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            cachedPopularProducts(limit) ?: throw e
        }
    }

    /** Destacados desde la caché local; null si todavía no hay productos guardados. */
    private suspend fun cachedPopularProducts(limit: Int): List<Product>? = try {
        val meta = meta()
        val cached = readCachedProducts()
        if (cached == null) {
            null
        } else {
            filterAndSortLocally(
                cached.filter { it.inStock && it.badge != null },
                ProductFilter(),
                meta,
            ).take(limit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /**
     * Una página de productos. Con internet, filtra/ordena/pagina Supabase y
     * guarda lo recibido en la caché. Sin internet, responde con la caché local
     * aplicando los mismos filtros y el mismo orden.
     */
    suspend fun productsPage(
        filter: ProductFilter,
        limit: Int,
        offset: Int,
    ): ProductPage {
        val meta = meta()
        val onlyIds = filter.onlyIds
        if (onlyIds != null && onlyIds.isEmpty()) {
            _totalProducts.value = 0
            return ProductPage(items = emptyList(), total = 0)
        }
        if (!isOnline()) {
            return offlineProductPage(filter, limit, offset, meta) ?: throw offlineException()
        }

        return try {
            val response = api.get(
                path = "products",
                query = buildProductsQuery(filter, meta, limit, offset),
                countExact = true,
            )
            cache.upsertProducts(response.body)
            val items = parseArray(response.body, ::parseProduct)
            val total = response.totalCount ?: items.size
            _totalProducts.value = total
            ProductPage(items = items, total = total)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            offlineProductPage(filter, limit, offset, meta) ?: throw e
        }
    }

    suspend fun productsByIds(ids: Set<String>): List<Product> {
        if (ids.isEmpty()) return emptyList()
        if (!isOnline()) {
            val cached = readCachedProducts() ?: throw offlineException()
            return cached.filter { it.id in ids && it.inStock }.sortedBy { it.name.lowercase() }
        }
        return try {
            val response = api.get(
                path = "products",
                query = listOf(
                    "select" to "*",
                    "id" to "in.(${ids.joinToString(",") { sanitizeId(it) }})",
                    "in_stock" to "eq.true",
                    "order" to "name.asc",
                    "limit" to ids.size.toString(),
                ),
            )
            cache.upsertProducts(response.body)
            parseArray(response.body, ::parseProduct)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = readCachedProducts() ?: throw e
            cached.filter { it.id in ids && it.inStock }.sortedBy { it.name.lowercase() }
        }
    }

    /**
     * Todos los productos de una marca (se usa para generar el catálogo en PDF).
     * Con internet los pide por páginas; sin internet los saca de la caché local.
     */
    suspend fun allProductsOfBrand(brandId: String): List<Product> {
        val meta = meta()
        val filter = ProductFilter(brandId = brandId, sort = ProductSort.NAME)
        if (!isOnline()) {
            val cached = readCachedProducts() ?: throw offlineException()
            return filterAndSortLocally(cached, filter, meta)
        }
        return try {
            val result = mutableListOf<Product>()
            var offset = 0
            while (true) {
                val response = api.get(
                    path = "products",
                    query = buildProductsQuery(filter, meta, SNAPSHOT_PAGE_SIZE, offset),
                )
                cache.upsertProducts(response.body)
                val items = parseArray(response.body, ::parseProduct)
                result += items
                offset += items.size
                if (items.size < SNAPSHOT_PAGE_SIZE) break
            }
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = readCachedProducts() ?: throw e
            filterAndSortLocally(cached, filter, meta)
        }
    }

    // ---------------------------------------------------------------------
    // Modo sin conexión (caché local)
    // ---------------------------------------------------------------------

    private suspend fun readCachedProducts(): List<Product>? {
        val json = cache.readProductsJson() ?: return null
        return try {
            parseArray(json, ::parseProduct)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun offlineProductPage(
        filter: ProductFilter,
        limit: Int,
        offset: Int,
        meta: CatalogMeta,
    ): ProductPage? {
        val all = readCachedProducts() ?: return null
        val filtered = filterAndSortLocally(all, filter, meta)
        val page = filtered.drop(offset).take(limit)
        _totalProducts.value = filtered.size
        return ProductPage(items = page, total = filtered.size)
    }

    private fun filterAndSortLocally(
        products: List<Product>,
        filter: ProductFilter,
        meta: CatalogMeta,
    ): List<Product> {
        val q = filter.query.trim().lowercase()
        val filtered = products.filter { product ->
            if (!product.inStock) return@filter false
            val matchesQuery = q.isEmpty() ||
                product.name.lowercase().contains(q) ||
                product.description.lowercase().contains(q) ||
                (meta.brand(product.brandId)?.name?.lowercase()?.contains(q) == true) ||
                (meta.type(product.typeId)?.name?.lowercase()?.contains(q) == true)
            matchesQuery &&
                (filter.categoryId == null || product.categoryId == filter.categoryId) &&
                (filter.typeId == null || product.typeId == filter.typeId) &&
                (filter.brandId == null || product.brandId == filter.brandId) &&
                (filter.onlyIds == null || product.id in filter.onlyIds)
        }
        return when (filter.sort) {
            ProductSort.RECOMMENDED, ProductSort.NAME -> filtered.sortedBy { it.name.lowercase() }
            ProductSort.PRICE_LOW -> filtered.sortedBy { it.price }
            ProductSort.PRICE_HIGH -> filtered.sortedByDescending { it.price }
            ProductSort.BRAND -> filtered.sortedWith(
                compareBy<Product> { meta.brand(it.brandId)?.name?.lowercase() ?: "" }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    private fun collectImageUrls(rawProducts: List<JSONObject>, meta: CatalogMeta): List<String> =
        buildList {
            meta.banners.forEach { banner ->
                banner.imageUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            meta.brands.forEach { brand ->
                brand.logoUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            rawProducts.forEach { obj ->
                obj.optJSONArray("image_urls")?.let { array ->
                    for (index in 0 until array.length()) {
                        if (!array.isNull(index)) {
                            val url = array.optString(index)
                            if (url.isNotBlank()) add(url)
                        }
                    }
                }
                obj.nullableString("image_url")?.let { add(it) }
            }
        }

    // ---------------------------------------------------------------------
    // Consultas PostgREST
    // ---------------------------------------------------------------------

    private fun buildProductsQuery(
        filter: ProductFilter,
        meta: CatalogMeta,
        limit: Int,
        offset: Int,
    ): List<Pair<String, String>> = buildList {
        val sortByBrand = filter.sort == ProductSort.BRAND
        add("select" to if (sortByBrand) "*,brand:brands(name)" else "*")
        add("order" to orderClause(filter.sort))
        // Los productos agotados (in_stock = false) no se muestran en la app.
        add("in_stock" to "eq.true")
        filter.categoryId?.let { add("category_id" to "eq.${sanitizeId(it)}") }
        filter.typeId?.let { add("type_id" to "eq.${sanitizeId(it)}") }
        filter.brandId?.let { add("brand_id" to "eq.${sanitizeId(it)}") }
        filter.onlyIds?.let { ids ->
            add("id" to "in.(${ids.joinToString(",") { sanitizeId(it) }})")
        }
        searchOrClause(filter.query, meta)?.let { add("or" to it) }
        add("limit" to limit.toString())
        add("offset" to offset.toString())
    }

    private fun orderClause(sort: ProductSort): String = when (sort) {
        ProductSort.RECOMMENDED, ProductSort.NAME -> "name.asc"
        ProductSort.PRICE_LOW -> "price.asc"
        ProductSort.PRICE_HIGH -> "price.desc"
        // Ordena por el nombre de la marca usando el recurso embebido "brand".
        ProductSort.BRAND -> "brand(name).asc,name.asc"
    }

    /**
     * Construye el filtro `or=(...)` de PostgREST. Busca por nombre,
     * descripción, marca y tipo de dulce (aunque no se haya pulsado el filtro).
     */
    private fun searchOrClause(rawQuery: String, meta: CatalogMeta): String? {
        val safe = sanitizeSearch(rawQuery)
        if (safe.isEmpty()) return null
        val pattern = "*$safe*"
        val conditions = mutableListOf(
            "name.ilike.$pattern",
            "description.ilike.$pattern",
        )
        val matchingBrandIds = meta.brands
            .filter { it.name.contains(safe, ignoreCase = true) }
            .map { sanitizeId(it.id) }
        if (matchingBrandIds.isNotEmpty()) {
            conditions += "brand_id.in.(${matchingBrandIds.joinToString(",")})"
        }
        val matchingTypeIds = meta.types
            .filter { it.name.contains(safe, ignoreCase = true) }
            .map { sanitizeId(it.id) }
        if (matchingTypeIds.isNotEmpty()) {
            conditions += "type_id.in.(${matchingTypeIds.joinToString(",")})"
        }
        return "(" + conditions.joinToString(",") + ")"
    }

    /** Quita caracteres que tienen significado especial dentro de `or=(...)`. */
    private fun sanitizeSearch(text: String): String =
        text.trim()
            .replace(SPECIAL_CHARS, " ")
            .replace(WHITESPACE, " ")
            .trim()

    private fun sanitizeId(id: String): String = id.replace(SPECIAL_CHARS, "")

    private fun <T> parseArray(body: String, parser: (JSONObject) -> T): List<T> {
        val array = JSONArray(body)
        return buildList(array.length()) {
            for (index in 0 until array.length()) {
                add(parser(array.getJSONObject(index)))
            }
        }
    }

    private fun parseCategory(obj: JSONObject) = Category(
        id = obj.getString("id"),
        name = obj.getString("name"),
        softColor = parseHexColor(obj.nullableString("soft_color"), FALLBACK_SOFT_COLOR),
        accentColor = parseHexColor(obj.nullableString("accent_color"), FALLBACK_ACCENT_COLOR),
    )

    private fun parseCandyType(obj: JSONObject) = CandyType(
        id = obj.getString("id"),
        name = obj.getString("name"),
        categoryId = obj.getString("category_id"),
    )

    private fun parseBrand(obj: JSONObject): Brand {
        val name = obj.getString("name")
        return Brand(
            id = obj.getString("id"),
            name = name,
            initials = obj.nullableString("initials") ?: initialsFromName(name),
            color = parseHexColor(obj.nullableString("color"), FALLBACK_BRAND_COLOR),
            logoUrl = obj.nullableString("logo_url"),
        )
    }

    private fun parseBanner(obj: JSONObject) = CatalogBanner(
        id = obj.getString("id"),
        tag = obj.nullableString("tag").orEmpty(),
        title = obj.nullableString("title").orEmpty(),
        subtitle = obj.nullableString("subtitle").orEmpty(),
        startColor = parseHexColor(obj.nullableString("start_color"), 0xFFF36B2E),
        endColor = parseHexColor(obj.nullableString("end_color"), 0xFFF59A1E),
        bannerType = obj.nullableString("banner_type") ?: "text",
        imageUrl = obj.nullableString("image_url"),
    )

    private fun parseCounts(body: String): Counts {
        val categories = HashMap<String, Int>()
        val types = HashMap<String, Int>()
        val brands = HashMap<String, Int>()
        val array = JSONArray(body)
        for (index in 0 until array.length()) {
            val obj = array.optJSONObject(index) ?: continue
            val id = obj.optString("entity_id")
            if (id.isEmpty()) continue
            val count = obj.optInt("product_count", 0)
            when (obj.optString("entity_type")) {
                "category" -> categories[id] = count
                "type" -> types[id] = count
                "brand" -> brands[id] = count
            }
        }
        return Counts(categories = categories, types = types, brands = brands)
    }

    private fun parseProduct(obj: JSONObject): Product {
        val price = obj.optDouble("price", 0.0)
        return Product(
            id = obj.getString("id"),
            name = obj.getString("name"),
            description = obj.nullableString("description").orEmpty(),
            price = if (price.isFinite()) price else 0.0,
            categoryId = obj.getString("category_id"),
            typeId = obj.nullableString("type_id").orEmpty(),
            brandId = obj.getString("brand_id"),
            wholesalePrice = parseOptionalPrice(obj, "wholesale_price"),
            inStock = obj.optBoolean("in_stock", true),
            badge = parseBadge(obj.nullableString("badge")),
            imageUrls = parseImageUrls(obj),
            sortOrder = obj.optInt("sort_order", 0),
        )
    }

    /**
     * Lee las fotos desde `image_urls` (lista). Si la base de datos todavía no
     * tiene la migración aplicada, usa `image_url` como respaldo.
     */
    private fun parseImageUrls(obj: JSONObject): List<String> {
        val array = obj.optJSONArray("image_urls")
        val urls = buildList {
            if (array != null) {
                for (index in 0 until array.length()) {
                    if (!array.isNull(index)) {
                        val value = array.optString(index)
                        if (value.isNotBlank()) add(value)
                    }
                }
            }
        }
        return urls.ifEmpty { listOfNotNull(obj.nullableString("image_url")) }
    }

    private fun parseBadge(value: String?): ProductBadge? =
        value?.let { raw -> ProductBadge.entries.firstOrNull { it.name == raw.trim().uppercase() } }

    /** Lee un precio opcional; devuelve null si no existe, es inválido o es negativo. */
    private fun parseOptionalPrice(obj: JSONObject, name: String): Double? {
        if (!obj.has(name) || obj.isNull(name)) return null
        val value = obj.optDouble(name, Double.NaN)
        return value.takeIf { it.isFinite() && it >= 0.0 }
    }

    private fun JSONObject.nullableString(name: String): String? {
        if (!has(name) || isNull(name)) return null
        return optString(name).takeIf { it.isNotBlank() }
    }

    /** Acepta "#RRGGBB" o "#AARRGGBB" y lo convierte al Long que usa Compose. */
    private fun parseHexColor(value: String?, fallback: Long): Long {
        val hex = value?.trim()?.removePrefix("#") ?: return fallback
        if (hex.length != 6 && hex.length != 8) return fallback
        val parsed = hex.toLongOrNull(16) ?: return fallback
        return if (hex.length == 6) 0xFF000000L or parsed else parsed
    }

    private fun initialsFromName(name: String): String =
        name.split(' ')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "?" }

    private companion object {
        const val SNAPSHOT_PAGE_SIZE = 200

        /** Cada cuánto se hace una descarga completa de productos (reconciliación). */
        const val FULL_SYNC_INTERVAL_MS = 15 * 60 * 1000L
        const val FALLBACK_SOFT_COLOR = 0xFFFFF1E6
        const val FALLBACK_ACCENT_COLOR = 0xFFF36B2E
        const val FALLBACK_BRAND_COLOR = 0xFF1B3A93
        val SPECIAL_CHARS = Regex("[,()\"*\\\\]")
        val WHITESPACE = Regex("\\s+")
    }
}
