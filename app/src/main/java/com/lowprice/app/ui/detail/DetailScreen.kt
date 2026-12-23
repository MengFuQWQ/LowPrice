package com.lowprice.app.ui.detail

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lowprice.app.ui.add.ImageCropScreen
import com.lowprice.app.ui.appContainer
import com.lowprice.app.ui.theme.isDarkScheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.domain.CalculatorInbox
import com.lowprice.app.domain.CalculatorSeed
import com.lowprice.app.domain.DateFormats
import com.lowprice.app.domain.PriceFormatter
import com.lowprice.app.domain.PriceParser
import com.lowprice.app.domain.PricePoint
import com.lowprice.app.domain.PriceSource
import com.lowprice.app.domain.ProductDetailData
import com.lowprice.app.ui.components.EmptyState
import com.lowprice.app.ui.components.EditTagDialog
import com.lowprice.app.ui.components.GapTag
import com.lowprice.app.ui.components.LowPriceTopBar
import com.lowprice.app.ui.components.PlatformBadge
import com.lowprice.app.ui.components.PriceText
import com.lowprice.app.ui.components.PrimaryButton
import com.lowprice.app.ui.components.ProductImage
import com.lowprice.app.ui.components.RecordDateField
import com.lowprice.app.ui.components.SoftDivider
import com.lowprice.app.ui.rememberAppViewModelFactory
import com.lowprice.app.ui.theme.CanvasWhite
import com.lowprice.app.ui.theme.Champagne
import com.lowprice.app.ui.theme.ChampagneDeep
import com.lowprice.app.ui.theme.ChampagneInk
import com.lowprice.app.ui.theme.ChampagneLine
import com.lowprice.app.ui.theme.ChampagneWash
import com.lowprice.app.ui.theme.Dimens
import com.lowprice.app.ui.theme.Ink
import com.lowprice.app.ui.theme.MutedInk
import com.lowprice.app.ui.theme.Paper
import com.lowprice.app.ui.theme.Sage
import com.lowprice.app.ui.theme.SageWash
import com.lowprice.app.ui.theme.ShadowBlack
import com.lowprice.app.ui.theme.SoftLine
import com.lowprice.app.ui.theme.StrongInk
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DetailRoute(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onOpenCalculator: () -> Unit,
    onAddToCart: (com.lowprice.app.domain.Product) -> Unit
) {
    val viewModel: DetailViewModel = viewModel(factory = rememberAppViewModelFactory())
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showAddSheet by remember { mutableStateOf(false) }
    var showAddSpec by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var recordToDelete by remember { mutableStateOf<PricePoint?>(null) }
    var recordToEdit by remember { mutableStateOf<PricePoint?>(null) }
    var pendingImage by remember { mutableStateOf<Uri?>(null) }
    var showDeleteProduct by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    val imageStore = appContainer().imageStore
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pendingImage = uri
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                DetailEvent.PriceAdded -> {
                    isSubmitting = false
                    showAddSheet = false
                    snackbarHostState.showSnackbar("已记录一条新价格")
                }

                DetailEvent.RecordUpdated -> {
                    isSubmitting = false
                    recordToEdit = null
                    snackbarHostState.showSnackbar("已保存记录修改")
                }

                DetailEvent.ImageUpdated -> {
                    snackbarHostState.showSnackbar("商品图片已更新")
                }

                DetailEvent.RecordDeleted -> {
                    snackbarHostState.showSnackbar("已删除该条价格记录")
                }

                DetailEvent.ProductDeleted -> onDeleted()

                is DetailEvent.SpecAdded -> {
                    showAddSpec = false
                    viewModel.selectSpec(event.productId)
                }

                is DetailEvent.Message -> {
                    isSubmitting = false
                    snackbarHostState.showSnackbar(event.text)
                }
            }
        }
    }

    val detail = uiState.detail

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (detail != null) 86.dp else 12.dp)
            )
        },
        bottomBar = {
            if (detail != null) {
                DetailBottomBar(
                    recordCount = detail.records.size,
                    onAdd = { showAddSheet = true },
                    onOpenCalculator = {
                        CalculatorInbox.publish(
                            CalculatorSeed(
                                productName = detail.product.name,
                                specName = detail.product.specName,
                                priceCents = detail.currentPriceCents ?: 0L,
                                quantity = detail.product.quantity
                            )
                        )
                        onOpenCalculator()
                    }
                )
            }
        }
    ) { innerPadding ->
        when {
            !uiState.loaded -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                }
            }

            detail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    LowPriceTopBar(title = "商品详情", onBack = onBack)
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Rounded.DeleteOutline,
                            title = "找不到这件商品",
                            message = "它可能已经被删除。",
                            actionLabel = "返回",
                            onAction = onBack
                        )
                    }
                }
            }

            else -> {
                val openLink = {
                    val url = detail.product.productUrl
                    if (!url.isNullOrBlank()) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("无法打开这个链接") }
                        }
                    }
                }

                DetailScreen(
                    detail = detail,
                    onBack = onBack,
                    onOpenLink = openLink,
                    onDeleteProduct = { showDeleteProduct = true },
                    onEditTag = { showTagDialog = true },
                    onDeleteRecord = { recordToDelete = it },
                    onEditRecord = { recordToEdit = it },
                    onChangeImage = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenSpec = viewModel::selectSpec,
                    onAddSpec = { showAddSpec = true },
                    onAddToCart = {
                        onAddToCart(detail.product)
                        scope.launch { snackbarHostState.showSnackbar("已加入购物车") }
                    },
                    bottomPadding = innerPadding.calculateBottomPadding()
                )
            }
        }
    }

    if (showAddSpec && detail != null) {
        AddSpecDialog(
            onDismiss = { showAddSpec = false },
            onSave = { name, quantity, price, merchant ->
                viewModel.addSpec(
                    name = name,
                    quantity = quantity,
                    price = price,
                    recordedAt = System.currentTimeMillis(),
                    merchant = merchant
                )
            }
        )
    }

    if (showTagDialog && detail != null) {
        EditTagDialog(
            current = detail.product.tag,
            onDismiss = { showTagDialog = false },
            onConfirm = viewModel::updateTag
        )
    }

    if ((showAddSheet || recordToEdit != null) && detail != null) {
        val editing = recordToEdit
        AddPriceSheet(
            productName = detail.product.name,
            currentCents = detail.currentPriceCents,
            lowestCents = detail.lowestPriceCents,
            submitting = isSubmitting,
            editing = editing,
            onDismiss = {
                if (!isSubmitting) {
                    showAddSheet = false
                    recordToEdit = null
                }
            },
            onSave = { price, recordedAt, note, source ->
                isSubmitting = true
                if (editing == null) {
                    viewModel.addPrice(price, recordedAt, note, source)
                } else {
                    viewModel.updateRecord(editing.id, price, recordedAt, note, source)
                }
            }
        )
    }

    pendingImage?.let { uri ->
        Dialog(
            onDismissRequest = { pendingImage = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ImageCropScreen(
                uri = uri,
                imageStore = imageStore,
                onCancel = { pendingImage = null },
                onCropped = { path ->
                    pendingImage = null
                    viewModel.updateImage(path)
                }
            )
        }
    }

    recordToDelete?.let { record ->
        ConfirmDialog(
            title = "删除这条价格记录？",
            message = "${DateFormats.day(record.recordedAt)} 的 ¥${PriceFormatter.detailed(record.priceCents)} 会被移除，历史最低价将重新计算。",
            confirmLabel = "删除记录",
            onConfirm = {
                recordToDelete = null
                viewModel.deleteRecord(record.id)
            },
            onDismiss = { recordToDelete = null }
        )
    }

    if (showDeleteProduct && detail != null) {
        ConfirmDialog(
            title = "删除这件商品？",
            message = "「${detail.product.name}」的全部 ${detail.specs.size} 个规格、${detail.specs.sumOf { it.recordCount }} 条价格记录及关联图片将一并删除，且无法恢复。",
            confirmLabel = "删除商品",
            onConfirm = {
                showDeleteProduct = false
                viewModel.deleteProduct()
            },
            onDismiss = { showDeleteProduct = false }
        )
    }
}

@Composable
private fun DetailScreen(
    detail: ProductDetailData,
    onBack: () -> Unit,
    onOpenLink: () -> Unit,
    onDeleteProduct: () -> Unit,
    onEditTag: () -> Unit,
    onDeleteRecord: (PricePoint) -> Unit,
    onEditRecord: (PricePoint) -> Unit,
    onChangeImage: () -> Unit,
    onOpenSpec: (Long) -> Unit,
    onAddSpec: () -> Unit,
    onAddToCart: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val view = LocalView.current
    val darkTheme = MaterialTheme.colorScheme.isDarkScheme()
    DisposableEffect(darkTheme) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        if (controller != null) controller.isAppearanceLightStatusBars = !darkTheme
        onDispose {
            if (controller != null && previous != null) {
                controller.isAppearanceLightStatusBars = previous
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(bottom = bottomPadding + 26.dp)
    ) {
        item {
            DetailHeader(
                detail = detail,
                onBack = onBack,
                onOpenLink = onOpenLink,
                onDeleteProduct = onDeleteProduct,
                onEditTag = onEditTag,
                onChangeImage = onChangeImage
            )
        }

        item {
            SpecStrip(
                detail = detail,
                onOpenSpec = onOpenSpec,
                onAddSpec = onAddSpec,
                onAddToCart = onAddToCart
            )
        }

        item {
            PriceChartCard(
                records = detail.chronologicalRecords,
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 18.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.ScreenPadding)
                    .padding(top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "价格记录",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "由新到旧 · 共 ${detail.records.size} 条",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (detail.records.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Link,
                    title = "还没有价格记录",
                    message = "点下方的按钮，记录第一笔价格。",
                    modifier = Modifier.padding(vertical = 30.dp)
                )
            }
        } else {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.ScreenPadding),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        detail.records.forEachIndexed { index, record ->
                            PriceRecordRow(
                                record = record,
                                isCurrent = index == 0,
                                isLowest = record.priceCents == detail.lowestPriceCents,
                                lowestCents = detail.lowestPriceCents,
                                onEdit = { onEditRecord(record) },
                                onDelete = { onDeleteRecord(record) }
                            )
                            if (index != detail.records.lastIndex) {
                                SoftDivider(Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "历史最低价始终根据全部有效记录计算",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.ScreenPadding, vertical = 18.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DetailHeader(
    detail: ProductDetailData,
    onBack: () -> Unit,
    onOpenLink: () -> Unit,
    onDeleteProduct: () -> Unit,
    onEditTag: () -> Unit,
    onChangeImage: () -> Unit
) {
    val product = detail.product
    var menuExpanded by remember { mutableStateOf(false) }
    val host = remember(product.productUrl) {
        runCatching { Uri.parse(product.productUrl.orEmpty()).host }
            .getOrNull()
            ?.removePrefix("www.")
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(368.dp)
            ) {
                if (product.imagePath != null) {
                    ProductImage(
                        path = product.imagePath,
                        platform = product.platform,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 0.dp,
                        decodeSize = 420.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.surface,
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = product.platform.shortName,
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 148.sp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        )
                        Column(
                            modifier = Modifier.padding(top = 120.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "暂无商品图片",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "之后可在记录时补充",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(onClick = onChangeImage)
                )

                Surface(
                    onClick = onChangeImage,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 46.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (product.imagePath == null) "添加图片" else "更换图片",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(
                                    alpha = if (MaterialTheme.colorScheme.isDarkScheme()) 0.55f else 0.30f
                                ),
                                0.28f to Color.Transparent,
                                0.68f to Color.Transparent,
                                1f to MaterialTheme.colorScheme.surface
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleAction(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        description = "返回",
                        onClick = onBack
                    )
                    Spacer(Modifier.weight(1f))
                    if (!product.productUrl.isNullOrBlank()) {
                        CircleAction(
                            icon = Icons.Rounded.OpenInNew,
                            description = "打开商品链接",
                            onClick = onOpenLink
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Box {
                        CircleAction(
                            icon = Icons.Rounded.MoreVert,
                            description = "更多",
                            onClick = { menuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "设置标签",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditTag()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "删除商品",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteProduct()
                                }
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 338.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        clip = false,
                        ambientColor = ShadowBlack.copy(alpha = 0.10f),
                        spotColor = ShadowBlack.copy(alpha = 0.10f)
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlatformBadge(platform = product.platform)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = detail.latestRecordedAt?.let {
                                "最后记录 ${DateFormats.relativeDay(it)}"
                            } ?: "尚未记录价格",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "收录 ${DateFormats.day(product.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }

                    Spacer(Modifier.height(11.dp))
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp,
                            lineHeight = 32.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = buildString {
                            append(product.merchantLabel)
                            if (product.tag.isNotBlank()) append(" · #${product.tag}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${product.specName} · ${product.quantityLabel} 件",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = detail.selectedSpec?.unitPriceCents?.let {
                            "折合每件 ¥${PriceFormatter.compact(it)}"
                        } ?: "折合每件 —",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!product.productUrl.isNullOrBlank()) {
                        Spacer(Modifier.height(11.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenLink)
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "打开原商品链接",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!host.isNullOrBlank()) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = host,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "当前记录价",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            PriceText(
                                cents = detail.currentPriceCents,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "历史最低",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            PriceText(
                                cents = detail.lowestPriceCents,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    GapStrip(detail = detail)
                }
            }
        }
    }

@Composable
private fun SpecStrip(
    detail: ProductDetailData,
    onOpenSpec: (Long) -> Unit,
    onAddSpec: () -> Unit,
    onAddToCart: () -> Unit
) {
    Column(modifier = Modifier.padding(top = 16.dp, bottom = 2.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "规格",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "${detail.specCount} 个",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onAddToCart, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("加入购物车", style = MaterialTheme.typography.labelSmall)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(detail.specs, key = { it.product.id }) { spec ->
                val selected = spec.product.id == detail.product.id
                Surface(
                    onClick = { onOpenSpec(spec.product.id) },
                    shape = RoundedCornerShape(15.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .width(168.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = spec.product.specName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = spec.product.merchantLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = spec.currentPriceCents?.let {
                                "¥${PriceFormatter.compact(it)}"
                            } ?: "暂无价格",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${spec.product.quantityLabel} 件" + spec.unitPriceCents.let {
                                if (it != null && spec.product.quantity != 1.0) {
                                    " · 每件 ¥${PriceFormatter.compact(it)}"
                                } else {
                                    ""
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            item {
                Surface(
                    onClick = onAddSpec,
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .height(78.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "添加规格",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "加规格",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSpecDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var price by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加规格") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("规格名称") },
                    placeholder = { Text("如：2 件装 / 标准版") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it.take(24) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("商家（选填）") },
                    placeholder = { Text("如：商家1 / 官方旗舰店") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { input ->
                            quantity = input.filter { it.isDigit() || it == '.' }.take(7)
                        },
                        modifier = Modifier.width(108.dp),
                        label = { Text("数量") },
                        suffix = { Text("件") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = PriceParser.normalizeInput(it).take(11) },
                        modifier = Modifier.weight(1f),
                        label = { Text("价格") },
                        prefix = { Text("¥") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, quantity, price, merchant) },
                enabled = name.isNotBlank() && price.isNotBlank()
            ) { Text("保存规格") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun GapStrip(detail: ProductDetailData) {
    val atLowest = detail.isAtLowest
    val hasPrice = detail.currentPriceCents != null
    val background = when {
        !hasPrice -> MaterialTheme.colorScheme.surfaceContainerLow
        atLowest -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val foreground = when {
        !hasPrice -> MaterialTheme.colorScheme.onSurfaceVariant
        atLowest -> Sage
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val icon = if (hasPrice && !atLowest) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown
    val text = when {
        !hasPrice -> "还没有价格记录"
        atLowest -> "当前正是历史最低价，可以再观察一段时间。"
        else -> {
            val gap = detail.gapToLowestCents ?: 0L
            val percent = detail.lowestPriceCents
                ?.takeIf { it > 0L }
                ?.let { gap * 100.0 / it }
            if (percent != null) {
                "比历史最低高 ¥${PriceFormatter.compact(gap)}（+${String.format(Locale.CHINA, "%.1f", percent)}%）"
            } else {
                "比历史最低高 ¥${PriceFormatter.compact(gap)}"
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        color = background
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = foreground
            )
        }
    }
}

@Composable
private fun PriceChartCard(
    records: List<PricePoint>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "价格走势",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (records.isEmpty()) "等待记录" else "${records.size} 次记录",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "记录价格后，这里会出现走势",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Column
            }

            val minPrice = records.minOf { it.priceCents }
            val maxPrice = records.maxOf { it.priceCents }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "最高 ¥${PriceFormatter.compact(maxPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "最低 ¥${PriceFormatter.compact(minPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(6.dp))

            PriceLineChart(
                records = records,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
            )

            Spacer(Modifier.height(7.dp))
            Row {
                Text(
                    text = DateFormats.monthDay(records.first().recordedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                if (records.size > 1) {
                    Text(
                        text = DateFormats.monthDay(records.last().recordedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (records.size == 1) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "再记录一次，就能看到价格变化。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun PriceLineChart(
    records: List<PricePoint>,
    modifier: Modifier = Modifier
) {
    val minPrice = records.minOf { it.priceCents }
    val maxPrice = records.maxOf { it.priceCents }
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    val dotRing = MaterialTheme.colorScheme.surface
    Canvas(modifier = modifier) {
        val left = 7.dp.toPx()
        val right = size.width - 7.dp.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - 12.dp.toPx()
        val span = max(1L, maxPrice - minPrice)
        val chartHeight = bottom - top

        for (index in 0..2) {
            val y = top + chartHeight * index / 2f
            drawLine(
                color = outline,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f))
            )
        }

        fun x(index: Int): Float =
            if (records.size == 1) {
                (left + right) / 2f
            } else {
                left + (right - left) * index / (records.size - 1).toFloat()
            }

        fun y(price: Long): Float =
            top + chartHeight * (maxPrice - price).toFloat() / span.toFloat()

        val points = records.mapIndexed { index, record ->
            Offset(x(index), y(record.priceCents))
        }

        if (points.size == 1) {
            val point = points.first()
            drawLine(
                color = Champagne.copy(alpha = 0.55f),
                start = Offset(left, point.y),
                end = Offset(right, point.y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f))
            )
            drawCircle(dotRing, radius = 6.dp.toPx(), center = point)
            drawCircle(primary, radius = 4.dp.toPx(), center = point)
            return@Canvas
        }

        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { point -> lineTo(point.x, point.y) }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, bottom)
            lineTo(points.first().x, bottom)
            close()
        }

        drawPath(
            path = area,
            brush = Brush.verticalGradient(
                colors = listOf(Champagne.copy(alpha = 0.24f), Champagne.copy(alpha = 0.01f)),
                startY = top,
                endY = bottom
            )
        )
        drawPath(
            path = line,
            color = primary,
            style = Stroke(
                width = 2.3.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )

        points.forEachIndexed { index, point ->
            val isLatest = index == points.lastIndex
            val isLowest = records[index].priceCents == minPrice
            if (isLatest || isLowest) {
                drawCircle(dotRing, radius = 5.5.dp.toPx(), center = point)
                drawCircle(
                    color = if (isLowest) primary else Champagne,
                    radius = 3.5.dp.toPx(),
                    center = point
                )
            } else {
                drawCircle(dotRing, radius = 3.6.dp.toPx(), center = point)
                drawCircle(primary.copy(alpha = 0.55f), radius = 2.2.dp.toPx(), center = point)
            }
        }
    }
}

@Composable
private fun PriceRecordRow(
    record: PricePoint,
    isCurrent: Boolean,
    isLowest: Boolean,
    lowestCents: Long?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val gap = lowestCents?.let { (record.priceCents - it).coerceAtLeast(0L) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = DateFormats.day(record.recordedAt),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = DateFormats.time(record.recordedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isCurrent) {
                    Spacer(Modifier.width(7.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "当前",
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            if (record.source != null) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = record.source.label,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            if (!record.note.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = record.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            PriceText(
                cents = record.priceCents,
                style = MaterialTheme.typography.titleLarge,
                color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(3.dp))
            if (isLowest) {
                Text(
                    text = "历史最低",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sage
                )
            } else if (gap != null && gap > 0) {
                Text(
                    text = "+¥${PriceFormatter.compact(gap)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "记录操作",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "修改记录",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "删除记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun DetailBottomBar(
    recordCount: Int,
    onAdd: () -> Unit,
    onOpenCalculator: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "共 $recordCount 条价格记录",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "每次记录都会完整保留",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenCalculator, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("算价", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(4.dp))
            PrimaryButton(
                text = "记录新价格",
                onClick = onAdd,
                icon = Icons.Rounded.Add,
                modifier = Modifier.width(142.dp)
            )
        }
    }
}

@Composable
private fun CircleAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(42.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPriceSheet(
    productName: String,
    currentCents: Long?,
    lowestCents: Long?,
    submitting: Boolean,
    editing: PricePoint? = null,
    onDismiss: () -> Unit,
    onSave: (String, Long, String?, PriceSource?) -> Unit
) {
    var priceInput by remember(editing) {
        mutableStateOf(editing?.let { PriceFormatter.inputValue(it.priceCents) } ?: "")
    }
    var noteInput by remember(editing) { mutableStateOf(editing?.note.orEmpty()) }
    var source by remember(editing) { mutableStateOf(editing?.source) }
    var sourceMenu by remember { mutableStateOf(false) }
    var recordedAt by remember(editing) { mutableStateOf(editing?.recordedAt ?: System.currentTimeMillis()) }
    var priceError by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(editing) {
        delay(320)
        runCatching { focusRequester.requestFocus() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editing == null) "记录新价格" else "修改价格记录",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = productName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(15.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "上次 ¥${currentCents?.let { PriceFormatter.compact(it) } ?: "—"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "历史最低 ¥${lowestCents?.let { PriceFormatter.compact(it) } ?: "—"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "本次价格",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(7.dp))
            OutlinedTextField(
                value = priceInput,
                onValueChange = {
                    priceInput = PriceParser.normalizeInput(it).take(11)
                    priceError = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                placeholder = { Text("0.00", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)) },
                prefix = {
                    Text(
                        text = "¥",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                singleLine = true,
                isError = priceError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )
            if (priceError != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = priceError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(15.dp))
            Text(
                text = "记录日期",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(7.dp))
            RecordDateField(timestamp = recordedAt, onChange = { recordedAt = it })

            Spacer(Modifier.height(15.dp))
            Text(
                text = "低价来源",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(7.dp))
            Box {
                OutlinedButton(
                    onClick = { sourceMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = source?.label ?: "未标注",
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(expanded = sourceMenu, onDismissRequest = { sourceMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("未标注") },
                        onClick = {
                            source = null
                            sourceMenu = false
                        }
                    )
                    PriceSource.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                source = option
                                sourceMenu = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(15.dp))
            Text(
                text = "备注",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(7.dp))
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it.take(60) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("例如：满减后价格、直播间价", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = if (submitting) "正在保存…" else if (editing == null) "保存这条价格" else "保存修改",
                onClick = {
                    val cents = PriceParser.parseToCents(priceInput)
                    if (cents == null) {
                        priceError = "请输入有效价格，最多两位小数"
                    } else {
                        onSave(
                            priceInput,
                            recordedAt,
                            noteInput.trim().ifBlank { null },
                            source
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !submitting,
                loading = submitting
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (editing == null) "新记录会追加到历史中，不会覆盖已有价格。" else "修改后会重新计算该规格的历史最低价。",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "取消",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
