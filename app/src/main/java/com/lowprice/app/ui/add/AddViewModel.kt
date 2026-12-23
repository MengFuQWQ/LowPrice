package com.lowprice.app.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowprice.app.data.NewProduct
import com.lowprice.app.data.NewSpec
import com.lowprice.app.data.ProductRepository
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.PriceParser
import com.lowprice.app.domain.PriceSource
import com.lowprice.app.domain.ShareInbox
import com.lowprice.app.domain.SharedProductDraft
import com.lowprice.app.images.ImageStore
import java.io.File
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SpecInput(
    val id: Int,
    val name: String = "",
    val priceInput: String = "",
    val quantityInput: String = "1",
    val merchant: String = "",
    val source: PriceSource? = null,
    val nameError: String? = null,
    val priceError: String? = null,
    val quantityError: String? = null
)

data class AddUiState(
    val nameInput: String = "",
    val specs: List<SpecInput> = listOf(SpecInput(id = 0)),
    val platform: Platform = Platform.TAOBAO,
    val urlInput: String = "",
    val recordedAt: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val tag: String? = null,
    val customTags: List<String> = emptyList(),
    val nameError: String? = null,
    val specsError: String? = null,
    val isSaving: Boolean = false,
    val fromShare: Boolean = false
)

sealed interface AddEvent {
    data class Saved(val productId: Long) : AddEvent
    data class Message(val text: String) : AddEvent
}

class AddViewModel(
    private val repository: ProductRepository,
    private val imageStore: ImageStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddUiState())
    val uiState: StateFlow<AddUiState> = _uiState.asStateFlow()

    private val _events = Channel<AddEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var platformChosen = false
    private var shareApplied = false
    private var committed = false
    private var nextSpecId = 1

    init {
        viewModelScope.launch {
            val defaults = repository.settings.first()
            if (!platformChosen) {
                _uiState.update { it.copy(platform = defaults.defaultPlatform) }
            }
        }
        viewModelScope.launch {
            ShareInbox.draft.filterNotNull().collect { draft ->
                if (!shareApplied) applyShare(draft)
            }
        }
        viewModelScope.launch {
            repository.customTags.collect { tags ->
                _uiState.update { it.copy(customTags = tags) }
            }
        }
    }

    private fun applyShare(draft: SharedProductDraft) {
        shareApplied = true
        platformChosen = true
        _uiState.update { current ->
            current.copy(
                nameInput = current.nameInput.ifBlank { draft.suggestedName.orEmpty() },
                urlInput = current.urlInput.ifBlank { draft.url },
                platform = draft.platform,
                fromShare = true,
                nameError = null
            )
        }
    }

    fun setName(value: String) = _uiState.update {
        it.copy(nameInput = value.take(80), nameError = null)
    }

    fun setTag(tag: String?) = _uiState.update { it.copy(tag = tag) }

    fun addCustomTag(tag: String) {
        viewModelScope.launch {
            repository.addCustomTag(tag)
            _uiState.update { it.copy(tag = tag.trim().take(8)) }
        }
    }

    fun addSpec() {
        _uiState.update { state ->
            state.copy(
                specs = state.specs + SpecInput(id = nextSpecId++, name = "规格 ${state.specs.size + 1}"),
                specsError = null
            )
        }
    }

    fun removeSpec(id: Int) {
        _uiState.update { state ->
            if (state.specs.size <= 1) {
                state
            } else {
                state.copy(specs = state.specs.filterNot { it.id == id })
            }
        }
    }

    fun setSpecName(id: Int, value: String) = updateSpec(id) {
        it.copy(name = value.take(32), nameError = null)
    }

    fun setSpecPrice(id: Int, value: String) = updateSpec(id) {
        it.copy(
            priceInput = PriceParser.normalizeInput(value).take(11),
            priceError = null
        )
    }

    fun setSpecQuantity(id: Int, value: String) = updateSpec(id) {
        it.copy(quantityInput = normalizeQuantity(value), quantityError = null)
    }

    fun setSpecSource(id: Int, source: PriceSource?) = updateSpec(id) {
        it.copy(source = source)
    }

    fun setSpecMerchant(id: Int, value: String) = updateSpec(id) {
        it.copy(merchant = value.take(24))
    }

    private fun updateSpec(id: Int, transform: (SpecInput) -> SpecInput) {
        _uiState.update { state ->
            state.copy(
                specs = state.specs.map { if (it.id == id) transform(it) else it },
                specsError = null
            )
        }
    }

    fun setPlatform(value: Platform) {
        platformChosen = true
        _uiState.update { it.copy(platform = value) }
    }

    fun setUrl(value: String) = _uiState.update {
        it.copy(urlInput = value.take(2048))
    }

    fun setRecordedAt(value: Long) = _uiState.update {
        it.copy(recordedAt = value)
    }

    fun setImage(path: String) {
        val previous = _uiState.value.imagePath
        _uiState.update { it.copy(imagePath = path) }
        if (previous != null && previous != path) {
            viewModelScope.launch { imageStore.delete(previous) }
        }
    }

    fun removeImage() {
        val previous = _uiState.value.imagePath
        _uiState.update { it.copy(imagePath = null) }
        viewModelScope.launch { imageStore.delete(previous) }
    }

    fun dismissShareHint() = _uiState.update { it.copy(fromShare = false) }

    fun save() {
        val current = _uiState.value
        val name = current.nameInput.trim()
        val nameError = if (name.isEmpty()) "请输入商品名称" else null

        val validatedSpecs = current.specs.mapIndexed { index, spec ->
            val price = PriceParser.parseToCents(spec.priceInput)
            val quantity = spec.quantityInput.trim().toDoubleOrNull()
            spec.copy(
                nameError = if (current.specs.size > 1 && spec.name.isBlank()) {
                    "请填写规格名称"
                } else {
                    null
                },
                priceError = if (price == null) "请输入有效价格，最多两位小数" else null,
                quantityError = if (quantity == null || quantity <= 0.0 || quantity > 9999.0) {
                    "请输入有效数量"
                } else {
                    null
                }
            )
        }
        val specsError = if (validatedSpecs.isEmpty()) "至少保留一个规格" else null
        val hasSpecError = validatedSpecs.any {
            it.nameError != null || it.priceError != null || it.quantityError != null
        }
        if (nameError != null || specsError != null) {
            _uiState.update {
                it.copy(
                    specs = validatedSpecs,
                    nameError = nameError,
                    specsError = specsError
                )
            }
            return
        }
        if (hasSpecError) {
            _uiState.update { it.copy(specs = validatedSpecs) }
            return
        }
        if (current.isSaving) return

        val url = current.urlInput.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            if (raw.startsWith("http://", ignoreCase = true) ||
                raw.startsWith("https://", ignoreCase = true)
            ) {
                raw
            } else {
                "https://$raw"
            }
        }

        val newSpecs = validatedSpecs.mapIndexed { index, spec ->
            NewSpec(
                name = spec.name.trim().ifEmpty {
                    if (validatedSpecs.size == 1) "默认规格" else "规格 ${index + 1}"
                },
                quantity = spec.quantityInput.trim().toDouble(),
                priceCents = PriceParser.parseToCents(spec.priceInput)!!,
                merchant = spec.merchant,
                source = spec.source
            )
        }

        _uiState.update { it.copy(isSaving = true, specs = validatedSpecs) }
        viewModelScope.launch {
            runCatching {
                repository.createProduct(
                    NewProduct(
                        name = name,
                        imagePath = current.imagePath,
                        platform = current.platform,
                        productUrl = url,
                        recordedAt = current.recordedAt,
                        specs = newSpecs,
                        tag = current.tag.orEmpty()
                    )
                )
            }.onSuccess { id ->
                committed = true
                ShareInbox.consume()
                _uiState.update { it.copy(isSaving = false) }
                _events.send(AddEvent.Saved(id))
            }.onFailure { error ->
                _uiState.update { it.copy(isSaving = false) }
                _events.send(AddEvent.Message(error.message ?: "保存失败，请重试"))
            }
        }
    }

    /** Called when the form is left without saving. */
    fun discard() {
        if (committed) return
        val path = _uiState.value.imagePath ?: return
        if (File(path).exists()) {
            viewModelScope.launch { imageStore.delete(path) }
        }
    }

    private fun normalizeQuantity(raw: String): String {
        val filtered = raw.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        val singleDot = if (firstDot < 0) {
            filtered
        } else {
            filtered.substring(0, firstDot + 1) +
                filtered.substring(firstDot + 1).replace(".", "")
        }
        val parts = singleDot.split(".")
        return if (parts.size == 2) {
            parts[0].take(4) + "." + parts[1].take(3)
        } else {
            singleDot.take(4)
        }
    }
}
