package com.lowprice.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowprice.app.data.ProductRepository
import com.lowprice.app.data.LibraryFilter
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.ProductSummary
import com.lowprice.app.domain.SortOption
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchFilters(
    val query: String = "",
    val platform: Platform? = null,
    val sort: SortOption = SortOption.RECENT
)

data class SearchUiState(
    val filters: SearchFilters = SearchFilters(),
    val products: List<ProductSummary> = emptyList()
)

class SearchViewModel(private val repository: ProductRepository) : ViewModel() {

    private val filters = MutableStateFlow(SearchFilters())

    private val products = repository.observeLibrary(
        filters.map { LibraryFilter(it.query, it.platform, null, it.sort) }
    )
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<SearchUiState> =
        combine(products, filters) { list, current ->
            SearchUiState(filters = current, products = list)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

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

    fun setPlatform(value: Platform?) = filters.update { it.copy(platform = value) }

    fun setSort(value: SortOption) = filters.update { it.copy(sort = value) }

    fun clearQuery() = filters.update { it.copy(query = "") }
}
