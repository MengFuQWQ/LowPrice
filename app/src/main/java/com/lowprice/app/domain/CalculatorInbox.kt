package com.lowprice.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CalculatorSeed(
    val productName: String,
    val specName: String,
    val priceCents: Long,
    val quantity: Double,
    val originalPriceCents: Long? = null
)

/** One-shot hand-off from a specification row to the calculator tab. */
object CalculatorInbox {
    private val _seed = MutableStateFlow<CalculatorSeed?>(null)
    val seed: StateFlow<CalculatorSeed?> = _seed.asStateFlow()

    fun publish(seed: CalculatorSeed) {
        _seed.value = seed
    }

    fun consume(): CalculatorSeed? {
        val current = _seed.value
        _seed.value = null
        return current
    }
}
