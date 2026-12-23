package com.lowprice.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowprice.app.data.ProductRepository
import com.lowprice.app.data.LibraryFilter
import com.lowprice.app.domain.ImportSummary
import com.lowprice.app.domain.LibraryStats
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.ProductSummary
import com.lowprice.app.domain.ShareCodec
import com.lowprice.app.domain.SortOption
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.SharingStarted

data class HomeFilters(
    val query: String = "",
    val platform: Platform? = null,
    val tag: String? = null,
    val sort: SortOption = SortOption.RECENT
)

data class HomeUiState(
    val filters: HomeFilters = HomeFilters(),
    val products: List<ProductSummary> = emptyList(),
    val stats: LibraryStats = LibraryStats(0, 0),
    val productsReady: Boolean = false,
    val customTags: List<String> = emptyList()
)

class HomeViewModel(private val repository: ProductRepository) : ViewModel() {

    private val filters = MutableStateFlow(HomeFilters())
    private val productsReady = MutableStateFlow(false)

    private val products = repository.observeLibrary(
        filters.map { LibraryFilter(it.query, it.platform, it.tag, it.sort) }
    )
        .onEach { productsReady.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val stats = repository.observeLibraryStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryStats(0, 0))

    private val customTags = repository.customTags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<HomeUiState> =
        combine(products, stats, filters, productsReady, customTags) { list, totals, current, ready, tags ->
            HomeUiState(
                filters = current,
                products = list,
                stats = totals,
                productsReady = ready,
                customTags = tags
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch {
            val defaults = repository.settings.first()
            filters.update { current ->
                if (current.sort == SortOption.RECENT) {
                    current.copy(sort = defaults.defaultSort)
                } else {
                    current
                }
            }
        }
    }

    fun setQuery(value: String) = filters.update { it.copy(query = value) }

    fun setPlatform(value: Platform?) = filters.update {
        it.copy(platform = value, tag = null)
    }

    fun setTag(value: String?) = filters.update {
        it.copy(tag = value, platform = null)
    }

    fun addCustomTag(tag: String) {
        viewModelScope.launch { repository.addCustomTag(tag) }
    }

    fun setSort(value: SortOption) = filters.update { it.copy(sort = value) }

    fun exportProducts(ids: Set<Long>, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { withContext(Dispatchers.Default) { repository.exportProducts(ids) } })
        }
    }

    fun importCode(raw: String, onResult: (Result<ImportSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching {
                val bundle = withContext(Dispatchers.Default) { ShareCodec.decode(raw) }
                repository.importBundle(bundle)
            })
        }
    }
}
