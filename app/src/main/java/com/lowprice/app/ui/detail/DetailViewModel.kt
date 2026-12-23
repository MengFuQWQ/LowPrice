package com.lowprice.app.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowprice.app.data.NewPrice
import com.lowprice.app.data.ProductRepository
import com.lowprice.app.domain.PriceParser
import com.lowprice.app.domain.PriceSource
import com.lowprice.app.domain.ProductDetailData
import com.lowprice.app.images.ImageStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val detail: ProductDetailData? = null,
    val loaded: Boolean = false
)

sealed interface DetailEvent {
    data object PriceAdded : DetailEvent
    data object RecordUpdated : DetailEvent
    data object ImageUpdated : DetailEvent
    data object RecordDeleted : DetailEvent
    data object ProductDeleted : DetailEvent
    data class SpecAdded(val productId: Long) : DetailEvent
    data class Message(val text: String) : DetailEvent
}

class DetailViewModel(
    private val repository: ProductRepository,
    private val imageStore: ImageStore,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val selectedProductId = MutableStateFlow(
        savedStateHandle.get<Long>("productId") ?: -1L
    )

    val productId: Long
        get() = selectedProductId.value

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DetailUiState> = selectedProductId
        .flatMapLatest { id -> repository.observeProductDetail(id) }
        .map { DetailUiState(detail = it, loaded = true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    /** Switch the displayed specification in place instead of pushing another detail page. */
    fun selectSpec(id: Long) {
        if (id > 0 && id != selectedProductId.value) {
            selectedProductId.value = id
        }
    }

    private val _events = Channel<DetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun addPrice(rawPrice: String, recordedAt: Long, note: String?, source: PriceSource? = null) {
        val cents = PriceParser.parseToCents(rawPrice)
        if (cents == null) {
            viewModelScope.launch {
                _events.send(DetailEvent.Message("请输入有效价格，最多两位小数"))
            }
            return
        }
        val safeDate = recordedAt.coerceAtMost(System.currentTimeMillis())
        viewModelScope.launch {
            runCatching {
                repository.addPrice(
                    NewPrice(
                        productId = productId,
                        priceCents = cents,
                        recordedAt = safeDate,
                        note = note,
                        source = source
                    )
                )
            }.onSuccess {
                _events.send(DetailEvent.PriceAdded)
            }.onFailure { error ->
                _events.send(DetailEvent.Message(error.message ?: "记录失败，请重试"))
            }
        }
    }

    fun deleteRecord(recordId: Long) {
        viewModelScope.launch {
            runCatching {
                repository.deleteRecord(recordId, productId)
            }.onSuccess {
                _events.send(DetailEvent.RecordDeleted)
            }.onFailure { error ->
                _events.send(DetailEvent.Message(error.message ?: "删除失败，请重试"))
            }
        }
    }

    fun addSpec(
        name: String,
        quantity: String,
        price: String,
        recordedAt: Long,
        merchant: String = ""
    ) {
        val quantityValue = quantity.trim().toDoubleOrNull()
        val cents = PriceParser.parseToCents(price)
        val error = when {
            name.isBlank() -> "请填写规格名称"
            quantityValue == null || quantityValue <= 0.0 || quantityValue > 9999.0 -> "请输入有效数量"
            cents == null -> "请输入有效价格，最多两位小数"
            else -> null
        }
        if (error != null) {
            viewModelScope.launch { _events.send(DetailEvent.Message(error)) }
            return
        }
        viewModelScope.launch {
            runCatching {
                repository.addSpec(
                    baseProductId = productId,
                    specName = name,
                    quantity = quantityValue!!,
                    priceCents = cents!!,
                    recordedAt = recordedAt.coerceAtMost(System.currentTimeMillis()),
                    merchant = merchant
                )
            }.onSuccess { id ->
                _events.send(DetailEvent.SpecAdded(id))
            }.onFailure { error ->
                _events.send(DetailEvent.Message(error.message ?: "添加规格失败"))
            }
        }
    }

    fun updateImage(path: String) {
        viewModelScope.launch {
            runCatching {
                val old = repository.setGroupImage(productId, path)
                if (old != null && old != path) imageStore.delete(old)
            }.onSuccess {
                _events.send(DetailEvent.ImageUpdated)
            }.onFailure {
                _events.send(DetailEvent.Message("图片更新失败，请重试"))
            }
        }
    }

    fun updateRecord(
        recordId: Long,
        rawPrice: String,
        recordedAt: Long,
        note: String?,
        source: PriceSource?
    ) {
        val cents = PriceParser.parseToCents(rawPrice)
        if (cents == null) {
            viewModelScope.launch {
                _events.send(DetailEvent.Message("请输入有效价格，最多两位小数"))
            }
            return
        }
        viewModelScope.launch {
            runCatching {
                repository.updateRecord(
                    recordId = recordId,
                    priceCents = cents,
                    recordedAt = recordedAt.coerceAtMost(System.currentTimeMillis()),
                    note = note,
                    source = source
                )
            }.onSuccess { updated ->
                if (updated) {
                    _events.send(DetailEvent.RecordUpdated)
                } else {
                    _events.send(DetailEvent.Message("记录不存在"))
                }
            }.onFailure {
                _events.send(DetailEvent.Message(it.message ?: "修改失败，请重试"))
            }
        }
    }

    fun updateTag(tag: String) {
        viewModelScope.launch {
            runCatching { repository.setGroupTag(productId, tag) }
                .onFailure { _events.send(DetailEvent.Message(it.message ?: "标签保存失败")) }
        }
    }

    fun deleteProduct() {
        viewModelScope.launch {
            runCatching {
                val imagePath = repository.deleteProduct(productId)
                imageStore.delete(imagePath)
            }.onSuccess {
                _events.send(DetailEvent.ProductDeleted)
            }.onFailure { error ->
                _events.send(DetailEvent.Message(error.message ?: "删除失败，请重试"))
            }
        }
    }
}
