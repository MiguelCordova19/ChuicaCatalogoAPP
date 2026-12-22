package com.chuica.catalogo.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.model.ProductFilter
import com.chuica.catalogo.data.repository.CatalogMeta
import com.chuica.catalogo.data.remote.SupabaseRealtimeClient
import com.chuica.catalogo.data.repository.CatalogRepository
import com.chuica.catalogo.data.repository.DownloadPhase
import com.chuica.catalogo.data.repository.DownloadProgress
import com.chuica.catalogo.data.repository.DownloadSummary
import com.chuica.catalogo.data.repository.ProductPagingSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mantiene categorías, tipos y marcas para toda la app y coordina la
 * sincronización con Supabase (automática, al volver a la app y manual).
 */
class CatalogViewModel(
    private val repository: CatalogRepository,
    realtime: SupabaseRealtimeClient? = null,
) : ViewModel() {

    private val _state = MutableStateFlow<UiLoad<CatalogMeta>>(UiLoad.Loading)
    val state: StateFlow<UiLoad<CatalogMeta>> = _state.asStateFlow()

    /** true mientras hay una sincronización en curso (para el pull-to-refresh). */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /** Sube cada vez que termina una sincronización: las listas se recargan solas. */
    private val _dataVersion = MutableStateFlow(0)
    val dataVersion: StateFlow<Int> = _dataVersion.asStateFlow()

    init {
        initialLoad()
        // Cambios en Supabase Realtime (dashboard): sincroniza al instante.
        viewModelScope.launch {
            realtime?.changes?.collect { refresh() }
        }
    }

    private fun initialLoad() {
        viewModelScope.launch {
            try {
                // Primero lo que haya en memoria o en la caché local (sin red),
                // o la red si es la primera vez. Así abre rápido y funciona offline.
                val first = repository.meta(forceRefresh = false)
                if (_state.value !is UiLoad.Ready) {
                    _state.value = UiLoad.Ready(first)
                }
                // Después se sincroniza todo en segundo plano.
                refreshImpl()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiLoad.Error(e.toUserMessage())
            }
        }
    }

    fun retry() {
        _state.value = UiLoad.Loading
        initialLoad()
    }

    /**
     * Sincroniza el catálogo completo con Supabase: metadatos, productos e
     * imágenes para uso sin conexión. Si ya hay una sincronización en curso, no
     * lanza otra.
     */
    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            refreshImpl()
        }
    }

    /**
     * Avisa a las pantallas que recarguen desde la caché local (por ejemplo,
     * después de una descarga completa hecha desde Actualizaciones).
     */
    fun notifyCatalogChanged() {
        _dataVersion.value += 1
    }

    private suspend fun refreshImpl() {
        _refreshing.value = true
        try {
            val fresh = repository.syncAll()
            _state.value = UiLoad.Ready(fresh)
            _dataVersion.value += 1
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin conexión: si ya había catálogo en pantalla se mantiene.
            if (_state.value !is UiLoad.Ready) {
                _state.value = UiLoad.Error(e.toUserMessage())
            }
        } finally {
            _refreshing.value = false
        }
    }
}

/** Carga los productos destacados que se muestran en Inicio. */
class HomeViewModel(
    private val repository: CatalogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UiLoad<List<Product>>>(UiLoad.Loading)
    val state: StateFlow<UiLoad<List<Product>>> = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private var loadJob: Job? = null

    fun retry() = load(showLoading = true)

    /** Recarga los destacados sin tapar los que ya se están mostrando. */
    fun refresh() = load(showLoading = _state.value !is UiLoad.Ready)

    private fun load(showLoading: Boolean) {
        if (loadJob?.isActive == true) return
        if (showLoading) _state.value = UiLoad.Loading
        loadJob = viewModelScope.launch {
            _refreshing.value = true
            try {
                _state.value = UiLoad.Ready(repository.popularProducts())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value !is UiLoad.Ready) {
                    _state.value = UiLoad.Error(e.toUserMessage())
                }
            } finally {
                _refreshing.value = false
            }
        }
    }
}

/** Crea el flujo paginado de productos (20 por página) para la grilla. */
class ProductsViewModel(
    private val repository: CatalogRepository,
) : ViewModel() {

    val totalProducts: StateFlow<Int?> = repository.totalProducts

    fun pagingFlow(
        filter: ProductFilter,
        favoriteIds: Set<String>,
    ): Flow<PagingData<Product>> {
        val effectiveFilter = filter.copy(
            onlyIds = if (filter.onlyFavorites) favoriteIds else null,
        )
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                initialLoadSize = PAGE_SIZE,
                prefetchDistance = 4,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = { ProductPagingSource(repository, effectiveFilter) },
        ).flow.cachedIn(viewModelScope)
    }

    companion object {
        const val PAGE_SIZE = 20
    }
}

/** Estado de la pantalla Actualizaciones. */
sealed interface UpdatesUiState {
    data object Idle : UpdatesUiState
    data class Running(val progress: DownloadProgress) : UpdatesUiState
    data class Done(val summary: DownloadSummary, val label: String) : UpdatesUiState
    data class Error(val message: String) : UpdatesUiState
}

/**
 * Descarga completa del catálogo para uso sin conexión, con avance en vivo
 * para la pantalla de Actualizaciones.
 */
class UpdatesViewModel(
    private val repository: CatalogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UpdatesUiState>(UpdatesUiState.Idle)
    val state: StateFlow<UpdatesUiState> = _state.asStateFlow()

    fun startDownload() {
        if (_state.value is UpdatesUiState.Running) return
        _state.value = UpdatesUiState.Running(DownloadProgress(DownloadPhase.CONNECTING))
        viewModelScope.launch {
            try {
                val summary = repository.downloadAllForOffline { progress ->
                    _state.value = UpdatesUiState.Running(progress)
                }
                val label = "Hoy, " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                _state.value = UpdatesUiState.Done(summary, label)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UpdatesUiState.Error(e.toUserMessage())
            }
        }
    }

    fun reset() {
        if (_state.value !is UpdatesUiState.Running) _state.value = UpdatesUiState.Idle
    }
}

fun updatesViewModelFactory(repository: CatalogRepository): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { UpdatesViewModel(repository) }
    }

fun catalogViewModelFactory(
    repository: CatalogRepository,
    realtime: SupabaseRealtimeClient?,
): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { CatalogViewModel(repository, realtime) }
    }

fun homeViewModelFactory(repository: CatalogRepository): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { HomeViewModel(repository) }
    }

fun productsViewModelFactory(repository: CatalogRepository): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { ProductsViewModel(repository) }
    }
