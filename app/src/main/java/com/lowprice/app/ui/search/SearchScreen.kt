package com.lowprice.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.SortOption
import com.lowprice.app.ui.components.EmptyState
import com.lowprice.app.ui.components.LowPriceSearchField
import com.lowprice.app.ui.components.PlatformFilterRow
import com.lowprice.app.ui.components.ProductCard
import com.lowprice.app.ui.components.ScreenHeading
import com.lowprice.app.ui.components.SectionTitle
import com.lowprice.app.ui.components.SortMenu
import com.lowprice.app.ui.rememberAppViewModelFactory
import com.lowprice.app.ui.theme.CanvasWhite
import com.lowprice.app.ui.theme.Dimens
import com.lowprice.app.ui.theme.MutedInk

@Composable
fun SearchRoute(
    onAddProduct: () -> Unit,
    onOpenProduct: (Long) -> Unit
) {
    val viewModel: SearchViewModel = viewModel(factory = rememberAppViewModelFactory())
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        uiState = uiState,
        onQueryChange = viewModel::setQuery,
        onPlatformChange = viewModel::setPlatform,
        onSortChange = viewModel::setSort,
        onAddProduct = onAddProduct,
        onOpenProduct = onOpenProduct
    )
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onPlatformChange: (Platform?) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onAddProduct: () -> Unit,
    onOpenProduct: (Long) -> Unit
) {
    val hasFilter = uiState.filters.query.isNotBlank() || uiState.filters.platform != null
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = 10.dp,
            bottom = 30.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeading(
                eyebrow = "SEARCH · 本地价格库",
                title = "搜索",
                subtitle = "按名称或链接查找，再按平台与价格排序。"
            )
        }

        item {
            Spacer(Modifier.height(2.dp))
            LowPriceSearchField(
                value = uiState.filters.query,
                onValueChange = onQueryChange,
                placeholder = "输入商品名称或链接"
            )
        }

        item {
            PlatformFilterRow(
                selected = uiState.filters.platform,
                onSelect = onPlatformChange
            )
        }

        item {
            Spacer(Modifier.height(6.dp))
            SectionTitle(
                title = if (hasFilter) "搜索结果" else "全部商品",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${uiState.products.size} 件",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        SortMenu(
                            selected = uiState.filters.sort,
                            onSelect = onSortChange
                        )
                    }
                }
            )
        }

        if (uiState.products.isEmpty()) {
            item {
                if (hasFilter) {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "没有找到商品",
                        message = "换个关键词，或清除平台筛选再试试。",
                        modifier = Modifier.padding(top = 42.dp),
                        actionLabel = "清除筛选",
                        onAction = {
                            onQueryChange("")
                            onPlatformChange(null)
                        }
                    )
                } else {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "还没有可搜索的商品",
                        message = "添加商品并记录价格后，就能在这里快速查找。",
                        modifier = Modifier.padding(top = 42.dp),
                        actionLabel = "添加商品",
                        onAction = onAddProduct
                    )
                }
            }
        } else {
            items(uiState.products, key = { it.product.id }) { summary ->
                ProductCard(
                    summary = summary,
                    onClick = { onOpenProduct(summary.product.id) }
                )
            }
        }
    }
}
