package com.lowprice.app.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowprice.app.data.ProductRepository
import com.lowprice.app.domain.CalculationRecord
import com.lowprice.app.domain.CalculatorSeed
import com.lowprice.app.domain.PriceFormatter
import com.lowprice.app.domain.PriceParser
import com.lowprice.app.domain.PriceMath
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CalculatorMode(val label: String, val resultLabel: String) {
    UNIT("单价", "每件"),
    TOTAL("总价", "总计"),
    DISCOUNT("折扣", "折扣"),
    QUANTITY("数量", "数量")
}

data class CalculatorUiState(
    val mode: CalculatorMode = CalculatorMode.UNIT,
    val aInput: String = "",
    val bInput: String = "",
    val cInput: String = "1",
    val importedName: String? = null,
    val importedSpec: String? = null
) {
    val aCents: Long? get() = PriceParser.parseToCents(aInput)
    val bCents: Long? get() = PriceParser.parseToCents(bInput)
    val quantity: Double? get() = cInput.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

    val resultText: String?
        get() = when (mode) {
            CalculatorMode.UNIT, CalculatorMode.TOTAL -> quantity?.let { count ->
                aCents?.let { cents ->
                    if (mode == CalculatorMode.UNIT) PriceMath.unitPriceCents(cents, count)
                    else PriceMath.totalPriceCents(cents, count)
                }?.let { "¥" + PriceFormatter.detailed(it) }
            }
            CalculatorMode.DISCOUNT -> {
                val original = aCents
                val current = bCents
                if (original != null && current != null && original > 0) {
                    val tenths = current.toDouble() / original * 10.0
                    val saved = (original - current).coerceAtLeast(0L)
                    val discount = if (abs(tenths - tenths.toInt()) < 0.05) "${tenths.toInt()} 折"
                    else String.format(Locale.CHINA, "%.1f 折", tenths)
                    "$discount · 省 ¥${PriceFormatter.compact(saved)}"
                } else null
            }
            CalculatorMode.QUANTITY -> {
                val total = aCents
                val unit = bCents
                if (total != null && unit != null && unit > 0) {
                    val qty = total.toDouble() / unit
                    String.format(Locale.CHINA, "%.2f 件", qty)
                } else null
            }
        }

    val expression: String
        get() = when (mode) {
            CalculatorMode.UNIT -> "总价 ¥${PriceFormatter.compact(aCents ?: 0)} ÷ ${quantity?.let(::formatQuantity) ?: "—"} 件"
            CalculatorMode.TOTAL -> "单价 ¥${PriceFormatter.compact(aCents ?: 0)} × ${quantity?.let(::formatQuantity) ?: "—"} 件"
            CalculatorMode.DISCOUNT -> "原价 ¥${PriceFormatter.compact(aCents ?: 0)} · 到手 ¥${PriceFormatter.compact(bCents ?: 0)}"
            CalculatorMode.QUANTITY -> "总价 ¥${PriceFormatter.compact(aCents ?: 0)} ÷ 单价 ¥${PriceFormatter.compact(bCents ?: 0)}"
        }
}

class CalculatorViewModel(private val repository: ProductRepository) : ViewModel() {
    private val _state = MutableStateFlow(CalculatorUiState())
    val state: StateFlow<CalculatorUiState> = _state.asStateFlow()

    val history: StateFlow<List<CalculationRecord>> = repository.observeCalculations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setMode(mode: CalculatorMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun setA(value: String) {
        _state.update { it.copy(aInput = PriceParser.normalizeInput(value).take(11)) }
    }

    fun setB(value: String) {
        _state.update { it.copy(bInput = PriceParser.normalizeInput(value).take(11)) }
    }

    fun setC(value: String) {
        _state.update {
            it.copy(cInput = value.filter { ch -> ch.isDigit() || ch == '.' }.take(8))
        }
    }

    fun applySeed(seed: CalculatorSeed) {
        _state.update {
            it.copy(
                mode = CalculatorMode.UNIT,
                aInput = if (seed.priceCents > 0) PriceFormatter.inputValue(seed.priceCents) else "",
                cInput = formatQuantity(seed.quantity),
                importedName = seed.productName,
                importedSpec = seed.specName
            )
        }
    }

    fun saveCurrent() {
        val current = _state.value
        val result = current.resultText ?: return
        viewModelScope.launch {
            repository.saveCalculation(current.mode.label, current.expression, result)
        }
    }

    fun deleteHistory(ids: List<Long>) {
        viewModelScope.launch { repository.deleteCalculations(ids) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearCalculations() }
    }

    fun reset() {
        _state.value = CalculatorUiState()
    }
}

private fun formatQuantity(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
