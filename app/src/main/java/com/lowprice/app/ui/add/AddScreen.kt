package com.lowprice.app.ui.add

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.lowprice.app.ui.theme.isDarkScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.domain.DateFormats
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.PriceFormatter
import com.lowprice.app.domain.PriceMath
import com.lowprice.app.domain.PriceParser
import com.lowprice.app.domain.PriceSource
import com.lowprice.app.ui.components.PrimaryButton
import com.lowprice.app.ui.components.ProductImage
import com.lowprice.app.ui.components.RecordDateField
import com.lowprice.app.ui.components.ScreenHeading
import com.lowprice.app.ui.components.AddTagDialog
import com.lowprice.app.ui.components.TagFlow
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
import com.lowprice.app.ui.theme.ShadowBlack
import com.lowprice.app.ui.theme.SoftLine
import com.lowprice.app.ui.theme.StrongInk
import kotlinx.coroutines.launch

@Composable
fun AddRoute(
    onSaved: (Long) -> Unit,
    onBack: () -> Unit
) {
    val viewModel: AddViewModel = viewModel(factory = rememberAppViewModelFactory())
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingImage by remember { mutableStateOf<Uri?>(null) }
    var showTagDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pendingImage = uri }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AddEvent.Saved -> onSaved(event.productId)
                is AddEvent.Message -> scope.launch {
                    snackbarHostState.showSnackbar(event.text)
                }
            }
        }
    }

    val imageStore = com.lowprice.app.ui.appContainer().imageStore

    BackHandler {
        viewModel.discard()
        onBack()
    }

    if (pendingImage != null) {
        Dialog(
            onDismissRequest = { pendingImage = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ImageCropScreen(
                uri = pendingImage!!,
                imageStore = imageStore,
                onCancel = { pendingImage = null },
                onCropped = { path ->
                    viewModel.setImage(path)
                    pendingImage = null
                }
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AddScreen(
            uiState = uiState,
            onNameChange = viewModel::setName,
            onAddSpec = viewModel::addSpec,
            onRemoveSpec = viewModel::removeSpec,
            onSpecNameChange = viewModel::setSpecName,
            onSpecPriceChange = viewModel::setSpecPrice,
            onSpecQuantityChange = viewModel::setSpecQuantity,
            onSpecSourceChange = viewModel::setSpecSource,
            onSpecMerchantChange = viewModel::setSpecMerchant,
            onPlatformChange = viewModel::setPlatform,
            onTagChange = viewModel::setTag,
            onAddTagClick = { showTagDialog = true },
            onUrlChange = viewModel::setUrl,
            onDateChange = viewModel::setRecordedAt,
            onPickImage = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveImage = viewModel::removeImage,
            onDismissShareHint = viewModel::dismissShareHint,
            onDiscardShare = {
                viewModel.discard()
                viewModel.dismissShareHint()
                onBack()
            },
            onSave = viewModel::save
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = Dimens.ScreenPadding, vertical = 16.dp)
        )
        if (showTagDialog) {
            AddTagDialog(
                existing = uiState.customTags,
                onDismiss = { showTagDialog = false },
                onConfirm = { tag ->
                    viewModel.addCustomTag(tag)
                    viewModel.setTag(tag)
                }
            )
        }
    }
}

@Composable
private fun AddScreen(
    uiState: AddUiState,
    onNameChange: (String) -> Unit,
    onAddSpec: () -> Unit,
    onRemoveSpec: (Int) -> Unit,
    onSpecNameChange: (Int, String) -> Unit,
    onSpecPriceChange: (Int, String) -> Unit,
    onSpecQuantityChange: (Int, String) -> Unit,
    onSpecSourceChange: (Int, PriceSource?) -> Unit,
    onSpecMerchantChange: (Int, String) -> Unit,
    onPlatformChange: (Platform) -> Unit,
    onTagChange: (String?) -> Unit,
    onAddTagClick: () -> Unit,
    onUrlChange: (String) -> Unit,
    onDateChange: (Long) -> Unit,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onDismissShareHint: () -> Unit,
    onDiscardShare: () -> Unit,
    onSave: () -> Unit
) {
    val pageTop = if (MaterialTheme.colorScheme.isDarkScheme()) {
        MaterialTheme.colorScheme.background
    } else {
        Color(0xFFFFFCF8)
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to pageTop,
                    0.18f to MaterialTheme.colorScheme.background,
                    1f to MaterialTheme.colorScheme.background
                )
            )
            .statusBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = 10.dp,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeading(
                eyebrow = "NEW ITEM · 新增价格档案",
                title = "添加商品",
                subtitle = "同一商品可建立多个规格，每个规格独立记录价格。"
            )
        }

        if (uiState.fromShare) {
            item {
                ShareHint(
                    hasName = uiState.nameInput.isNotBlank(),
                    onDismiss = onDismissShareHint,
                    onDiscard = onDiscardShare
                )
            }
        }

        item {
            FormCard(index = "01", eyebrow = "PRODUCT", title = "商品信息") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        Surface(
                            onClick = onPickImage,
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(modifier = Modifier.size(96.dp)) {
                                if (uiState.imagePath != null) {
                                    ProductImage(
                                        path = uiState.imagePath,
                                        platform = uiState.platform,
                                        modifier = Modifier.fillMaxSize(),
                                        cornerRadius = 18.dp,
                                        decodeSize = 96.dp,
                                        useThumbnail = true
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "添加图片",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        if (uiState.imagePath != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(5.dp)
                                    .size(26.dp)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                                    .clickable(onClick = onPickImage),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = "更换图片",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.imagePath == null) "一张清楚的商品图" else "图片已就绪",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "从相册选择，进入裁剪后可缩放调整。图片仅保存在本机。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.imagePath != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "移除图片",
                                modifier = Modifier.clickable(onClick = onRemoveImage),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                FormLabel("商品名称", required = true)
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = uiState.nameInput,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("例如：无线降噪耳机", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    isError = uiState.nameError != null,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors()
                )
                if (uiState.nameError != null) {
                    FieldError(uiState.nameError)
                }

                Spacer(Modifier.height(16.dp))
                FormLabel("所属平台")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Platform.entries.forEach { platform ->
                        PlatformChoice(
                            platform = platform,
                            selected = platform == uiState.platform,
                            onClick = { onPlatformChange(platform) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                FormLabel("商品标签", hint = "选填，仅用于分类筛选")
                Spacer(Modifier.height(7.dp))
                TagFlow(
                    tags = uiState.customTags,
                    selected = uiState.tag,
                    onSelect = onTagChange,
                    onAddTag = onAddTagClick,
                    allLabel = "无标签"
                )

                Spacer(Modifier.height(16.dp))
                FormLabel("商品链接", hint = "选填")
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = uiState.urlInput,
                    onValueChange = onUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("粘贴淘宝、拼多多等商品链接", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors()
                )
            }
        }

        item {
            FormCard(index = "02", eyebrow = "SPECS", title = "规格与价格") {
                uiState.specs.forEachIndexed { index, spec ->
                    SpecEditor(
                        index = index,
                        spec = spec,
                        canRemove = uiState.specs.size > 1,
                        onNameChange = { value -> onSpecNameChange(spec.id, value) },
                        onPriceChange = { value -> onSpecPriceChange(spec.id, value) },
                        onQuantityChange = { value -> onSpecQuantityChange(spec.id, value) },
                        onSourceChange = { source -> onSpecSourceChange(spec.id, source) },
                        onMerchantChange = { value -> onSpecMerchantChange(spec.id, value) },
                        onRemove = { onRemoveSpec(spec.id) }
                    )
                    if (index != uiState.specs.lastIndex) {
                        Spacer(Modifier.height(12.dp))
                    }
                }
                if (uiState.specsError != null) {
                    FieldError(uiState.specsError)
                }
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onAddSpec) {
                    Text("＋ 添加规格", color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = "每条规格会保存一条独立的首笔价格记录，之后可在详情页继续补记。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            FormCard(index = "03", eyebrow = "DATE", title = "记录日期") {
                RecordDateField(timestamp = uiState.recordedAt, onChange = onDateChange)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "所有规格的首笔记录都会使用这个日期。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            PrimaryButton(
                text = if (uiState.isSaving) "正在保存…" else "保存商品",
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving,
                loading = uiState.isSaving
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "所有数据保存在本机，无需登录。",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun SpecEditor(
    index: Int,
    spec: SpecInput,
    canRemove: Boolean,
    onNameChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onSourceChange: (PriceSource?) -> Unit,
    onMerchantChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val unitPrice = PriceParser.parseToCents(spec.priceInput)?.let { price ->
        spec.quantityInput.toDoubleOrNull()?.let { quantity ->
            PriceMath.unitPriceCents(price, quantity)
        }
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "规格 ${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                if (canRemove) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除规格",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = spec.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (canRemove) "规格名称" else "规格名称（选填）") },
                placeholder = { Text("如：标准版 / 2 件装") },
                singleLine = true,
                isError = spec.nameError != null,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors()
            )
            if (spec.nameError != null) FieldError(spec.nameError)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = spec.merchant,
                onValueChange = onMerchantChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("商家（选填）") },
                placeholder = { Text("如：商家1 / 官方旗舰店") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = spec.quantityInput,
                    onValueChange = onQuantityChange,
                    modifier = Modifier.width(104.dp),
                    label = { Text("数量") },
                    suffix = { Text("件", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    isError = spec.quantityError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors()
                )
                OutlinedTextField(
                    value = spec.priceInput,
                    onValueChange = onPriceChange,
                    modifier = Modifier.weight(1f),
                    label = { Text("价格") },
                    placeholder = { Text("0.00") },
                    prefix = { Text("¥", color = MaterialTheme.colorScheme.primary) },
                    singleLine = true,
                    isError = spec.priceError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors()
                )
            }
            if (spec.quantityError != null) FieldError(spec.quantityError)
            if (spec.priceError != null) FieldError(spec.priceError)
            if (unitPrice != null && (spec.quantityInput.toDoubleOrNull() ?: 1.0) != 1.0) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "折合每件 ¥${PriceFormatter.compact(unitPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            var sourceMenu by remember { mutableStateOf(false) }
            TextButton(
                onClick = { sourceMenu = true },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "低价来源：${spec.source?.label ?: "未标注"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (spec.source == null) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "选择低价来源",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (sourceMenu) {
                AlertDialog(
                    onDismissRequest = { sourceMenu = false },
                    title = { Text("低价来源") },
                    text = {
                        Column {
                            SourceChoice(
                                label = "未标注",
                                selected = spec.source == null,
                                onClick = {
                                    onSourceChange(null)
                                    sourceMenu = false
                                }
                            )
                            PriceSource.entries.forEach { source ->
                                SourceChoice(
                                    label = source.label,
                                    selected = spec.source == source,
                                    onClick = {
                                        onSourceChange(source)
                                        sourceMenu = false
                                    }
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { sourceMenu = false }) { Text("取消") }
                    }
                )
            }
        }
    }
}

@Composable
private fun SourceChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
        if (selected) {
            Text(
                text = "已选",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ShareHint(
    hasName: Boolean,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "已从分享链接导入",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (hasName) {
                        "链接、平台和名称已填好，请确认价格后保存。"
                    } else {
                        "链接和平台已填好，请补充商品名称与价格。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "放弃这次导入",
                    modifier = Modifier.clickable(onClick = onDiscard),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "关闭提示",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FormCard(
    index: String,
    eyebrow: String,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(Dimens.CardRadius),
                clip = false,
                ambientColor = ShadowBlack.copy(alpha = 0.07f),
                spotColor = ShadowBlack.copy(alpha = 0.09f)
            ),
        shape = RoundedCornerShape(Dimens.CardRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = index,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun FormLabel(text: String, required: Boolean = false, hint: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (required) {
            Text(
                text = " *",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (hint != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FieldError(message: String) {
    Spacer(Modifier.height(5.dp))
    Text(
        text = message,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun PlatformChoice(
    platform: Platform,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(platform.accent, CircleShape)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = platform.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Visible
            )
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
)
