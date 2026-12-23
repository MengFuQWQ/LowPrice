package com.lowprice.app.domain

import com.google.common.truth.Truth.assertThat
import com.lowprice.app.data.ProductEntity
import com.lowprice.app.data.ProductStatsRow
import com.lowprice.app.data.toProductSummary
import com.lowprice.app.ui.calculator.CalculatorUiState
import org.junit.Assert.assertThrows
import org.junit.Test

class RegressionTest {
    @Test fun tagsIgnoreOptionalHashPrefix() {
        assertThat(listOf(" 数码 ", "#数码", "＃数码").map { it.normalizedTag() }.distinct())
            .containsExactly("数码")
        assertThat("#".normalizedTag()).isEmpty()
    }

    @Test fun calculatorUsesTheSameRoundingAndRejectsInvalidQuantities() {
        val input = CalculatorUiState(aInput = "20", cInput = "3")
        assertThat(input.resultText).isEqualTo("¥6.67")
        assertThat(PriceMath.unitPriceCents(2000, 3.0)).isEqualTo(667L)
        assertThat(PriceMath.totalPriceCents(101, 0.5)).isEqualTo(51L)
        listOf("0", "", "1..2").forEach { assertThat(input.copy(cInput = it).resultText).isNull() }
    }

    @Test fun cardUsesPricesFromOneSpecAndPreservesFractions() {
        fun row(id: Long, price: Long, min: Long, time: Long) = ProductStatsRow(
            ProductEntity(id, "牛奶", null, "jd", null, 1, 1, "g", "规格$id", quantity = 0.5),
            price, min, time, 1
        )
        val rows = listOf(row(1, 600, 500, 1), row(2, 1000, 900, 2))
        for (order in listOf(rows, rows.reversed())) {
            val card = order.toProductSummary()
            assertThat(card.currentPriceCents).isEqualTo(1000L)
            assertThat(card.lowestPriceCents).isEqualTo(900L)
            assertThat(card.unitPriceCents).isEqualTo(2000L)
            assertThat(card.gapToLowestCents).isEqualTo(100L)
        }
    }

    @Test fun oldCodeStillImports() {
        val old = "LP1.BzjPTHtSjI1duNqnA5nHRk6SKfQm257w43GYDvtOzz-3lvPCp7Jqq4yKC23XX76XmD9HHLJxaXXfE0Mf3Ap4cpBa6h9BNfN-3s1dOZU"
        val product = ShareCodec.decode(old).products.single()
        assertThat(product.tag).isEqualTo("Food")
        assertThat(product.specs.single().records.single().priceCents).isEqualTo(2099L)
    }

    @Test fun roundTripPreservesIdsSubMinuteTimesAndSameNameProducts() {
        fun product(id: String) = ShareProduct("牛奶", Platform.JD, "", List(101) { i ->
            ShareSpec("默认规格", "", 0.5, List(2) { j ->
                ShareRecord(999, 1710000000123L + j, "备注$j", PriceSource.HOME, "$id-$i-$j")
            }, "$id-$i")
        }, "食品", id)
        val bundle = ShareBundle(listOf(product("A"), product("B")))
        assertThat(ShareCodec.decode(ShareCodec.encode(bundle))).isEqualTo(bundle)
        val tooLarge = product("A").copy(specs = List(1001) { bundle.products.first().specs.first() })
        assertThrows(IllegalArgumentException::class.java) {
            ShareCodec.encode(ShareBundle(listOf(tooLarge)))
        }
    }
}
