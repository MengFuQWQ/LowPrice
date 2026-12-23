package com.lowprice.app.ui.cart

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lowprice.app.data.ShoppingMemo
import com.lowprice.app.ui.components.ScreenHeading
import com.lowprice.app.ui.theme.Dimens
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun CartScreen(cart: CartViewModel, onExit: () -> Unit) {
    val state by cart.state.collectAsStateWithLifecycle()
    val count = state.rows.size - state.leaving.size
    var draft by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var edited by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val colors = MaterialTheme.colorScheme
    val first = state.rows.firstOrNull()?.id
    var previous by remember { mutableStateOf(first) }
    LaunchedEffect(first) {
        if (first != null && previous != null && first > previous!!) list.animateScrollToItem(0)
        previous = first
    }
    fun submit() {
        if (draft.isBlank()) return
        cart.save(null, draft)
        draft = ""
    }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(0f to colors.primaryContainer.copy(alpha = 0.55f),
                0.42f to colors.background, 1f to colors.background))
            .statusBarsPadding().imePadding().padding(horizontal = Dimens.ScreenPadding)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ScreenHeading(
                eyebrow = "SHOPPING  ·  快捷备忘录",
                title = "购物车",
                subtitle = if (count == 0) "想到什么，随手记下。" else "还有 $count 件待买",
                modifier = Modifier.weight(1f)
            )
            ExitButton(onExit)
        }
        Spacer(Modifier.height(19.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.take(200) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            placeholder = { Text("要买什么？") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
                unfocusedBorderColor = colors.outline
            ),
            trailingIcon = {
                FilledIconButton(onClick = ::submit, enabled = draft.isNotBlank(),
                    modifier = Modifier.padding(end = 6.dp).size(38.dp)) {
                    Icon(Icons.Rounded.Add, "添加备忘")
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() })
        )
        Spacer(Modifier.height(14.dp))
        if (state.loaded && state.rows.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Box(Modifier.size(78.dp).background(colors.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ShoppingCart, null, Modifier.size(34.dp), tint = colors.primary)
                }
                Spacer(Modifier.height(16.dp))
                Text("购物车是空的", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("也可以从商品规格加入", style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
                Spacer(Modifier.height(66.dp))
            }
        } else {
            LazyColumn(
                state = list, modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.rows, key = { it.id }) { memo ->
                    MemoRow(memo, memo.id in state.leaving,
                        onComplete = { cart.complete(memo) },
                        onEdit = { editing = memo.id; edited = memo.text },
                        modifier = Modifier.animateItem(fadeOutSpec = null))
                }
            }
        }
    }
    editing?.let { id ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("编辑备忘") },
            text = {
                OutlinedTextField(value = edited, onValueChange = { edited = it.take(200) },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(enabled = edited.isNotBlank(),
                    onClick = { cart.save(id, edited); editing = null }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun ExitButton(onExit: () -> Unit) {
    var lastTap by remember { mutableLongStateOf(0L) }
    var closing by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(lastTap) {
        if (lastTap == 0L) return@LaunchedEffect
        shake.snapTo(0f)
        shake.animateTo(0f, keyframes {
            durationMillis = 180
            -3f at 32
            3f at 72
            -1.8f at 112
            1f at 148
        })
        if (closing) onExit() else {
            delay((EXIT_WINDOW_MS - (SystemClock.elapsedRealtime() - lastTap)).coerceAtLeast(0L))
            lastTap = 0L
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            modifier = Modifier.size(48.dp).graphicsLayer {
                translationX = shake.value.dp.toPx()
                rotationZ = shake.value * 1.5f
            },
            onClick = {
                if (!closing) {
                    val now = SystemClock.elapsedRealtime()
                    closing = lastTap != 0L && now - lastTap <= EXIT_WINDOW_MS
                    lastTap = now
                }
            }
        ) {
            Icon(Icons.Rounded.PowerSettingsNew, "双击退出软件")
        }
        Text(if (lastTap == 0L) "双击退出" else if (closing) "正在退出" else "再点退出",
            style = MaterialTheme.typography.labelSmall, fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private class Mote(random: Random) {
    val x = random.nextFloat()
    val y = random.nextFloat()
    val lift = 8 + random.nextFloat() * 21
    val drift = 3 + random.nextFloat() * 14
    val radius = 0.7f + random.nextFloat() * 1.6f
}

@Composable
private fun MemoRow(memo: ShoppingMemo, leaving: Boolean, onComplete: () -> Unit,
                    onEdit: () -> Unit, modifier: Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(leaving) {
        if (leaving) progress.animateTo(1f, tween(DISSOLVE_MS, easing = LinearEasing))
        else progress.snapTo(0f)
    }
    val colors = MaterialTheme.colorScheme
    val motes = remember(leaving) {
        val random = Random(memo.id)
        if (leaving) List(145) { Mote(random) } else emptyList()
    }
    Box(modifier.fillMaxWidth().drawWithContent {
        val p = progress.value
        if (p == 0f) {
            drawContent()
        } else {
            // A moving edge turns the row into drifting flecks, from the checkmark outward.
            val edge = ((p - 0.12f) / 0.62f).coerceIn(0f, 1f)
            if (edge < 1f) clipRect(left = size.width * edge) { this@drawWithContent.drawContent() }
            motes.forEachIndexed { i, m ->
                val age = (p - 0.12f - m.x * 0.62f) / 0.26f
                if (age in 0f..1f) {
                    drawCircle(if (i % 3 == 0) colors.primary else colors.tertiary,
                        radius = m.radius.dp.toPx() * (1f - age),
                        center = Offset(size.width * m.x + m.drift.dp.toPx() * age,
                            size.height * m.y - m.lift.dp.toPx() * age * age),
                        alpha = 0.82f * (1f - age))
                }
            }
        }
    }) {
        Surface(shape = RoundedCornerShape(17.dp), color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onComplete, enabled = !leaving,
                    modifier = Modifier.semantics { contentDescription = "完成：${memo.text}" }) {
                    Surface(Modifier.size(24.dp), shape = CircleShape,
                        color = if (leaving) colors.tertiary else colors.surface,
                        border = BorderStroke(1.5.dp, if (leaving) colors.tertiary else colors.primary)) {
                        if (leaving) Icon(Icons.Rounded.Check, null, Modifier.padding(3.dp), tint = colors.onTertiary)
                    }
                }
                Text(memo.text, modifier = Modifier.weight(1f).clickable(enabled = !leaving, onClick = onEdit)
                    .padding(start = 4.dp, end = 12.dp, top = 17.dp, bottom = 17.dp),
                    style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
            }
        }
    }
}
