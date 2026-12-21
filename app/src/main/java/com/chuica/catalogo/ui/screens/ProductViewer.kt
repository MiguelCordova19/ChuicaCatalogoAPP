package com.chuica.catalogo.ui.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.repository.ProductPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Sesión de navegación del detalle de producto.
 *
 * Guarda la lista de productos en el mismo orden en que se estaban viendo en
 * la pantalla de origen (grilla de Productos, Favoritos o destacados de Inicio)
 * y la posición del producto tocado. Así el detalle permite deslizar hacia los
 * lados para pasar al producto anterior/siguiente sin volver atrás.
 *
 * Si la lista de origen viene paginada (Productos), [fetchNextPage] pide las
 * páginas siguientes conforme el usuario se acerca al final.
 */
@Stable
class ProductViewer(
    initialProducts: List<Product>,
    initialIndex: Int,
    initialTotal: Int = initialProducts.size,
    private val fetchNextPage: (suspend (offset: Int, limit: Int) -> ProductPage?)? = null,
) {
    val products = mutableStateListOf<Product>().also { it.addAll(initialProducts) }

    /** Posición inicial dentro de [products] (el producto que se tocó). */
    val initialPage: Int = initialIndex.coerceIn(0, (initialProducts.size - 1).coerceAtLeast(0))

    /** Total de productos del listado (puede ser mayor que los ya cargados). */
    var total by mutableIntStateOf(maxOf(initialTotal, initialProducts.size))
        private set

    var isLoadingMore by mutableStateOf(false)
        private set

    private var nextOffset = initialProducts.size
    private var endReached = fetchNextPage == null

    /** Pide la siguiente página si aún no se está cargando ni se llegó al final. */
    fun loadMore(scope: CoroutineScope, limit: Int) {
        val fetch = fetchNextPage ?: return
        if (endReached || isLoadingMore) return
        isLoadingMore = true
        scope.launch {
            try {
                val page = fetch(nextOffset, limit)
                if (page == null || page.items.isEmpty()) {
                    endReached = true
                } else {
                    val knownIds = products.mapTo(HashSet()) { it.id }
                    products.addAll(page.items.filter { it.id !in knownIds })
                    nextOffset += page.items.size
                    total = maxOf(total, page.total, products.size)
                    if (nextOffset >= page.total) endReached = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Se reintentará cuando el usuario vuelva a acercarse al final.
            } finally {
                isLoadingMore = false
            }
        }
    }
}
