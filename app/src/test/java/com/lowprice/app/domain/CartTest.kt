package com.lowprice.app.domain

import com.google.common.truth.Truth.assertThat
import com.lowprice.app.data.CartDao
import com.lowprice.app.cartPosition
import com.lowprice.app.CartWidget
import com.lowprice.app.CART_LAUNCH_MS
import com.lowprice.app.data.ShoppingMemo
import com.lowprice.app.ui.cart.CartViewModel
import com.lowprice.app.ui.cart.memoText
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CartTest {
    private class FakeDao : CartDao {
        val rows = MutableStateFlow(emptyList<ShoppingMemo>())
        var next = 1L
        override fun observe() = rows
        override fun observeCount() = rows.map { it.size }
        override suspend fun insert(memo: ShoppingMemo) {
            rows.value = listOf(memo.copy(id = next++)) + rows.value
        }
        override suspend fun edit(id: Long, text: String) {
            rows.value = rows.value.map { if (it.id == id) it.copy(text = text) else it }
        }
        override suspend fun complete(id: Long) {
            rows.value = rows.value.filterNot { it.id == id }
        }
    }

    @Test fun widgetFrameBudgetAdaptsToTheScreen() {
        assertThat(CartWidget.frameScale(1080, 2376)).isEqualTo(2)
        assertThat(CartWidget.frameScale(480, 800)).isEqualTo(1)
    }

    @Test fun widgetBuildsSpeedThenStopsAtTheCount() {
        assertThat(CART_LAUNCH_MS).isEqualTo(1000L)
        for (impact in listOf(66f, 85f)) {
            assertThat(cartPosition(0f, impact)).isEqualTo(37f)
            assertThat(cartPosition(0.14f, impact)).isLessThan(37f)
            val xs = (14..100).map { cartPosition(it / 100f, impact) }
            assertThat(xs).isInOrder()
            assertThat(cartPosition(0.56f, impact)).isWithin(0.001f).of(impact)
            assertThat(xs.last()).isEqualTo(111f)
        }
    }

    @Test fun memoUsesPlainText() {
        val p = Product(1, "牛奶", null, Platform.JD, null, 1, 1, "g", Product.DEFAULT_SPEC_NAME, 1.0)
        assertThat(p.memoText()).isEqualTo("牛奶")
        assertThat(p.copy(specName = "12盒", merchant = "超市").memoText()).isEqualTo("牛奶 · 12盒 · 超市")
    }

    @Test fun completionDeletesImmediatelyButAllowsAnimation() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val dao = FakeDao()
        val vm = CartViewModel(dao)
        try {
            backgroundScope.launch { vm.state.collect() }
            vm.save(null, "  ")
            vm.save(null, "  纸巾  ")
            vm.save(null, "牛奶")
            runCurrent()
            assertThat(dao.rows.value.map { it.text }).containsExactly("纸巾", "牛奶")
            vm.save(1, "抽纸")
            runCurrent()
            val row = dao.rows.value.first()
            vm.complete(row)
            vm.complete(row)
            runCurrent()
            assertThat(dao.rows.value.single().text).isEqualTo("抽纸")
            assertThat(vm.state.value.leaving).containsExactly(row.id)
            advanceTimeBy(1000)
            runCurrent()
            assertThat(vm.state.value.rows).isEqualTo(dao.rows.value)
            assertThat(vm.state.value.leaving).isEmpty()
        } finally {
            backgroundScope.cancel()
            vm.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }
}
