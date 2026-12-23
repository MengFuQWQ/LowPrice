package com.lowprice.app.ui.components

import com.lowprice.app.domain.normalizedTag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun EditTagDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var input by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置商品标签") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(8) },
                singleLine = true,
                label = { Text("标签名") },
                placeholder = { Text("留空表示无标签") },
                supportingText = { Text("${input.length}/8 · 仅用于分类筛选和展示") }
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(input.normalizedTag())
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
