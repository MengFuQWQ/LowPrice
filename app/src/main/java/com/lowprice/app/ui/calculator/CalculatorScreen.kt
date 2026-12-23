package com.lowprice.app.ui.calculator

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.domain.CalculatorInbox
import com.lowprice.app.domain.DateFormats
import com.lowprice.app.ui.components.PrimaryButton
import com.lowprice.app.ui.components.ScreenHeading
import com.lowprice.app.ui.rememberAppViewModelFactory
import com.lowprice.app.ui.theme.Dimens
import com.lowprice.app.ui.theme.isDarkScheme

@Composable
fun CalculatorRoute() {
    val viewModel: CalculatorViewModel = viewModel(factory = rememberAppViewModelFactory())
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val seed by CalculatorInbox.seed.collectAsStateWithLifecycle()

    LaunchedEffect(seed) {
        seed?.let {
            viewModel.applySeed(it)
            CalculatorInbox.consume()
        }
    }

    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showClear by remember { mutableStateOf(false) }

    val pageTop = if (MaterialTheme.colorScheme.isDarkScheme()) {
        MaterialTheme.colorScheme.background
    } else {
        Color(0xFFFFFCF8)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to pageTop,
                    0.22f to MaterialTheme.colorScheme.background,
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
                eyebrow = "TOOLS · 快捷算价",
                title = "计算器",
                subtitle = "选一种算法，算单价、总价、折扣或数量。"
            )
        }

        if (state.importedName != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = "已带入「${state.importedName}」${state.importedSpec?.let { " · $it" } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalculatorMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { viewModel.setMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(17.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "价格信息",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = viewModel::reset) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.width(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("重置")
                        }
                    }
                    InputField(
                        value = state.aInput,
                        onValueChange = viewModel::setA,
                        label = when (state.mode) {
                            CalculatorMode.TOTAL -> "每件单价"
                            CalculatorMode.DISCOUNT -> "原价"
                            CalculatorMode.QUANTITY -> "总价"
                            CalculatorMode.UNIT -> "总价"
                        },
                        prefix = "¥"
                    )
                    if (state.mode == CalculatorMode.DISCOUNT || state.mode == CalculatorMode.QUANTITY) {
                        Spacer(Modifier.height(10.dp))
                        InputField(
                            value = state.bInput,
                            onValueChange = viewModel::setB,
                            label = if (state.mode == CalculatorMode.DISCOUNT) "到手价" else "每件单价",
                            prefix = "¥"
                        )
                    }
                    if (state.mode == CalculatorMode.UNIT || state.mode == CalculatorMode.TOTAL) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.cInput,
                            isError = state.quantity == null,
                            onValueChange = viewModel::setC,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("数量") },
                            suffix = { Text("件") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
                    Text(
                        text = state.mode.resultLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = state.resultText ?: "—",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.expression,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                }
            }
        }

        item {
            PrimaryButton(
                text = "保存计算",
                onClick = viewModel::saveCurrent,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.resultText != null
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "计算历史",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    selectionMode = !selectionMode
                    if (!selectionMode) selected = emptySet()
                }) {
                    Text(if (selectionMode) "完成" else "管理")
                }
                TextButton(onClick = { showClear = true }) {
                    Text("清空")
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Text(
                    text = "还没有计算记录。保存一次计算后会显示在这里。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(history, key = { it.id }) { record ->
                val checked = record.id in selected
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (selectionMode) {
                                selected = if (checked) selected - record.id else selected + record.id
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectionMode) {
                            Checkbox(checked = checked, onCheckedChange = {
                                selected = if (checked) selected - record.id else selected + record.id
                            })
                            Spacer(Modifier.width(4.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${record.mode} · ${record.expression}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = DateFormats.dayTime(record.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = record.result,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (selectionMode) {
                item {
                    TextButton(
                        onClick = {
                            viewModel.deleteHistory(selected.toList())
                            selected = emptySet()
                        },
                        enabled = selected.isNotEmpty()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("删除选中（${selected.size}）")
                    }
                }
            }
        }
    }

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            title = { Text("清空计算历史？") },
            text = { Text("全部 ${history.size} 条记录会被删除。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    selected = emptySet()
                    showClear = false
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { showClear = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    prefix: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        prefix = { Text(prefix, color = MaterialTheme.colorScheme.primary) },
        placeholder = { Text("0.00") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}
