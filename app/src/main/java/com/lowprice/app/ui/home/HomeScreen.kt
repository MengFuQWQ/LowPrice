package com.lowprice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.lowprice.app.ui.theme.isDarkScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.domain.ProductSummary
import com.lowprice.app.ui.components.EmptyState
import com.lowprice.app.ui.components.TagFlow
import com.lowprice.app.ui.components.AddTagDialog
import com.lowprice.app.ui.components.LowPriceSearchField
import com.lowprice.app.ui.components.PlatformFilterRow
import com.lowprice.app.ui.components.ProductCard
import com.lowprice.app.ui.components.ScreenHeading
import com.lowprice.app.ui.components.SectionTitle
import com.lowprice.app.ui.components.SortMenu
import com.lowprice.app.ui.share.ExportPickerDialog
import com.lowprice.app.ui.share.ExportResultDialog
import com.lowprice.app.ui.share.ImportCodeDialog
import com.lowprice.app.ui.share.ShareMenuDialog
import com.lowprice.app.ui.rememberAppViewModelFactory
import com.lowprice.app.ui.theme.CanvasWhite
import com.lowprice.app.ui.theme.ChampagneDeep
import com.lowprice.app.ui.theme.ChampagneLine
import com.lowprice.app.ui.theme.ChampagneWash
import com.lowprice.app.ui.theme.Dimens
import com.lowprice.app.ui.theme.MutedInk
import com.lowprice.app.ui.theme.StrongInk

@Composable
fun HomeRoute(
    onAddProduct: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    onAddToCart: (com.lowprice.app.domain.Product) -> Unit
) {
    val viewModel: HomeViewModel = viewModel(factory = rememberAppViewModelFactory())
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var sheetSummary by remember { mutableStateOf<ProductSummary?>(null) }
    var shareMenuOpen by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    var exportCode by remember { mutableStateOf<String?>(null) }
    var importOpen by remember { mutableStateOf(false) }
    var importBusy by remember { mutableStateOf(false) }
    var importResult by remember { mutableStateOf<com.lowprice.app.domain.ImportSummary?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var showAddTag by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            uiState = uiState,
            onQueryChange = viewModel::setQuery,
            onPlatformChange = viewModel::setPlatform,
            onTagChange = viewModel::setTag,
            onAddTagClick = { showAddTag = true },
            onSortChange = viewModel::setSort,
            onAddProduct = onAddProduct,
            onShare = { shareMenuOpen = true },
            onOpenProduct = { sheetSummary = it },
            searchFocused = searchFocused,
            onSearchFocusChange = { searchFocused = it },
            onDismissSearch = {
                keyboard?.hide()
                focusManager.clearFocus()
                searchFocused = false
            }
        )
        sheetSummary?.let { summary ->
            Dialog(
                onDismissRequest = { sheetSummary = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                HomeSpecSheet(
                    summary = summary,
                    onDismiss = { sheetSummary = null },
                    onOpenSpec = { specId ->
                        sheetSummary = null
                        onOpenProduct(specId)
                    },
                    onAddToCart = { product ->
                        onAddToCart(product)
                        sheetSummary = null
                    }
                )
            }
        }
        if (shareMenuOpen) {
            ShareMenuDialog(
                onDismiss = { shareMenuOpen = false },
                onImport = {
                    shareMenuOpen = false
                    importResult = null
                    importError = null
                    importOpen = true
                },
                onExport = {
                    shareMenuOpen = false
                    exportOpen = true
                }
            )
        }
        if (exportOpen) {
            ExportPickerDialog(
                products = uiState.products,
                onDismiss = { exportOpen = false },
                onConfirm = { ids ->
                    exportOpen = false
                    viewModel.exportProducts(ids) { result ->
                        result.onSuccess { exportCode = it }
                            .onFailure { actionError = it.message ?: "导出失败" }
                    }
                }
            )
        }
        exportCode?.let { code ->
            ExportResultDialog(code = code, onDismiss = { exportCode = null })
        }
        if (importOpen) {
            ImportCodeDialog(
                busy = importBusy,
                result = importResult,
                error = importError,
                onDismiss = {
                    if (!importBusy) {
                        importOpen = false
                        importResult = null
                        importError = null
                    }
                },
                onImport = { raw ->
                    if (importResult != null) {
                        importOpen = false
                        importResult = null
                        importError = null
                    } else {
                        importBusy = true
                        importError = null
                        viewModel.importCode(raw) { result ->
                            importBusy = false
                            result.onSuccess { importResult = it }
                                .onFailure { importError = it.message ?: "导入失败" }
                        }
                    }
                }
            )
        }
        actionError?.let { message ->
            AlertDialog(
                onDismissRequest = { actionError = null },
                title = { Text("操作未完成") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { actionError = null }) { Text("知道了") }
                }
            )
        }
        if (showAddTag) {
            AddTagDialog(
                existing = uiState.customTags,
                onDismiss = { showAddTag = false },
                onConfirm = { tag ->
                    viewModel.addCustomTag(tag)
                    viewModel.setTag(tag)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onQueryChange: (String) -> Unit,
    onPlatformChange: (com.lowprice.app.domain.Platform?) -> Unit,
    onTagChange: (String?) -> Unit,
    onAddTagClick: () -> Unit,
    onSortChange: (com.lowprice.app.domain.SortOption) -> Unit,
    onAddProduct: () -> Unit,
    onShare: () -> Unit,
    onOpenProduct: (ProductSummary) -> Unit,
    searchFocused: Boolean,
    onSearchFocusChange: (Boolean) -> Unit,
    onDismissSearch: () -> Unit
) {
    BackHandler(enabled = searchFocused, onBack = onDismissSearch)
    val imeVisible = WindowInsets.isImeVisible
    var imeWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible, searchFocused) {
        if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible && searchFocused) {
            imeWasVisible = false
            onDismissSearch()
        }
    }
    val filtered = uiState.filters.query.isNotBlank() ||
        uiState.filters.platform != null ||
        uiState.filters.tag != null
    val pageTop = if (MaterialTheme.colorScheme.isDarkScheme()) {
        MaterialTheme.colorScheme.background
    } else {
        Color(0xFFFFFCF8)
    }
    val blankInteraction = remember { MutableInteractionSource() }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = blankInteraction,
                indication = null
            ) { if (searchFocused) onDismissSearch() }
            .background(
                Brush.verticalGradient(
                    0f to pageTop,
                    0.22f to MaterialTheme.colorScheme.background,
                    1f to MaterialTheme.colorScheme.background
                )
            )
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = 10.dp,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.Top) {
                ScreenHeading(
                    eyebrow = "LOW PRICE · 本地价格档案",
                    title = "我的比价",
                    subtitle = "已记录 ${uiState.stats.productCount} 件商品 · ${uiState.stats.recordCount} 条价格",
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Surface(
                    onClick = onShare,
                    modifier = Modifier.padding(top = 6.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = "分享与备份",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onAddProduct,
                    modifier = Modifier.padding(top = 6.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "添加商品",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            LowPriceSearchField(
                value = uiState.filters.query,
                onValueChange = onQueryChange,
                placeholder = "搜索商品名称或链接",
                onFocusChanged = onSearchFocusChange
            )
        }

        if (searchFocused && (uiState.customTags.isNotEmpty() || uiState.filters.tag != null)) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "按标签筛选",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "收起",
                                modifier = Modifier.clickable(onClick = onDismissSearch),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        TagFlow(
                            tags = uiState.customTags,
                            selected = uiState.filters.tag,
                            onSelect = {
                                onTagChange(it)
                                onDismissSearch()
                            },
                            onAddTag = onAddTagClick,
                            allLabel = "全部标签"
                        )
                    }
                }
            }
        }

        item {
            ArchiveSummary(
                productCount = uiState.stats.productCount,
                recordCount = uiState.stats.recordCount
            )
        }

        item {
            Spacer(Modifier.height(6.dp))
            SectionTitle(
                title = "我的商品",
                trailing = {
                    SortMenu(
                        selected = uiState.filters.sort,
                        onSelect = onSortChange
                    )
                }
            )
        }

        item {
            PlatformFilterRow(
                selected = uiState.filters.platform,
                onSelect = { platform ->
                    onPlatformChange(platform)
                    onDismissSearch()
                },
                modifier = Modifier.offset(y = (-2).dp),
                selectedTag = uiState.filters.tag, // Kept visible when selected from search.
                tags = uiState.customTags,
                onSelectTag = { tag ->
                    onTagChange(tag)
                    onDismissSearch()
                },
                onAddTag = onAddTagClick
            )
        }

        if (!uiState.productsReady) {
            item { Spacer(Modifier.height(180.dp)) }
        } else if (uiState.products.isEmpty()) {
            item {
                if (uiState.stats.productCount == 0) {
                    EmptyState(
                        icon = Icons.Rounded.LocalMall,
                        title = "从第一件商品开始",
                        message = "记录一次价格，慢慢建立自己的历史低价库。",
                        modifier = Modifier.padding(top = 34.dp),
                        actionLabel = "添加商品",
                        onAction = onAddProduct
                    )
                } else {
                    EmptyState(
                        icon = Icons.Rounded.LocalMall,
                        title = "没有匹配的商品",
                        message = "换个关键词，或选择其他平台看看。",
                        modifier = Modifier.padding(top = 34.dp),
                        actionLabel = "清除筛选",
                        onAction = {
                            onQueryChange("")
                            onPlatformChange(null)
                            onTagChange(null)
                        }
                    )
                }
            }
        } else {
            items(
                items = uiState.products,
                key = { it.product.id },
                contentType = { "product" }
            ) { summary ->
                ProductCell(summary = summary, onClick = { onOpenProduct(summary) })
            }
        }

        if (filtered && uiState.products.isNotEmpty()) {
            item {
                Text(
                    text = "共 ${uiState.products.size} 件符合条件的商品",
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProductCell(summary: ProductSummary, onClick: () -> Unit) {
    ProductCard(
        summary = summary,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ArchiveSummary(productCount: Int, recordCount: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "已记录商品",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "$productCount 件",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(32.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "价格记录",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "$recordCount 条",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrendingDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
