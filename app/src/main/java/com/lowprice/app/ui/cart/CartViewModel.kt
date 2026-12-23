package com.lowprice.app.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowprice.app.data.CartDao
import com.lowprice.app.data.ShoppingMemo
import com.lowprice.app.domain.Product
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val DISSOLVE_MS = 560
internal const val EXIT_WINDOW_MS = 1500L

internal fun Product.memoText(): String = listOfNotNull(
    name, specName.takeUnless { isDefaultSpec || it.isBlank() }, merchant.takeIf { it.isNotBlank() }
).joinToString(" · ")

data class CartState(
    val rows: List<ShoppingMemo> = emptyList(),
    val leaving: Set<Long> = emptySet(),
    val loaded: Boolean = false
)

class CartViewModel(private val dao: CartDao) : ViewModel() {
    // Keep a visual copy only until the animation finishes. The deletion never waits for the UI.
    private val leaving = MutableStateFlow<Map<Long, ShoppingMemo>>(emptyMap())
    val state = combine(dao.observe(), leaving) { saved, pending ->
        val rows = if (pending.isEmpty()) saved else
            (saved + pending.values).distinctBy { it.id }.sortedByDescending { it.id }
        CartState(rows, pending.keys, true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CartState())

    fun addProduct(product: Product) = save(null, product.memoText())

    fun save(id: Long?, raw: String) {
        val text = raw.trim()
        if (text.isBlank()) return
        viewModelScope.launch {
            if (id == null) dao.insert(ShoppingMemo(text = text)) else dao.edit(id, text)
        }
    }

    fun complete(memo: ShoppingMemo) {
        if (memo.id in leaving.value) return
        leaving.update { it + (memo.id to memo) }
        viewModelScope.launch {
            try {
                dao.complete(memo.id)
                delay(DISSOLVE_MS.toLong() + 60)
            } finally {
                leaving.update { it - memo.id }
            }
        }
    }
}
