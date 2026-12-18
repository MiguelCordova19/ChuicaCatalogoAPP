package com.chuica.catalogo.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.model.ProductFilter
import kotlinx.coroutines.CancellationException

/**
 * Fuente de paginación para Paging 3: pide a Supabase una página de productos
 * (LIMIT/OFFSET) cada vez que la grilla se acerca al final del listado.
 */
class ProductPagingSource(
    private val repository: CatalogRepository,
    private val filter: ProductFilter,
) : PagingSource<Int, Product>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Product> {
        val offset = params.key ?: 0
        return try {
            val page = repository.productsPage(
                filter = filter,
                limit = params.loadSize,
                offset = offset,
            )
            val nextOffset = offset + page.items.size
            LoadResult.Page(
                data = page.items,
                prevKey = if (offset == 0) null else (offset - params.loadSize).coerceAtLeast(0),
                nextKey = if (page.items.isEmpty() || nextOffset >= page.total) null else nextOffset,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Product>): Int? {
        val anchor = state.anchorPosition ?: return null
        val page = state.closestPageToPosition(anchor) ?: return null
        return page.prevKey?.plus(state.config.pageSize)
            ?: page.nextKey?.minus(state.config.pageSize)
    }
}
