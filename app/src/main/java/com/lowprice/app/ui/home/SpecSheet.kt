package com.lowprice.app.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lowprice.app.domain.PriceFormatter
import com.lowprice.app.domain.ProductSummary
import com.lowprice.app.domain.SpecSummary
import com.lowprice.app.ui.components.GapTag
import com.lowprice.app.ui.components.PlatformBadge
import com.lowprice.app.ui.components.PriceText
import com.lowprice.app.ui.components.ProductImage
import com.lowprice.app.ui.theme.Dimens
import kotlinx.coroutines.launch
import kotlin.math.abs

private val PEEK = 0.27f
private val HALF = 0.55f
private val FULL = 0.92f

@Composable
fun HomeSpecSheet(
    summary: ProductSummary,
    onDismiss: () -> Unit,
    onOpenSpec: (Long) -> Unit,
    onAddToCart: (com.lowprice.app.domain.Product) -> Unit
) {
    var fraction by remember(summary.product.id) { mutableFloatStateOf(PEEK) }
    val scope = rememberCoroutineScope()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val totalPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        fun settle(target: Float) {
            scope.launch {
                animate(
                    initialValue = fraction,
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { value, _ -> fraction = value }
            }
        }

        fun nearest(velocity: Float): Float {
            val projected = (fraction - velocity / totalPx * 0.12f).coerceIn(0.18f, 0.96f)
            return listOf(PEEK, HALF, FULL).minBy { abs(it - projected) }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.34f))
                .clickable(onClick = onDismiss)
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * fraction),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                fraction = (fraction - delta / totalPx).coerceIn(0.18f, 0.96f)
                            },
                            onDragStopped = { velocity -> settle(nearest(velocity)) }
                        )
                        .padding(top = 10.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(5.dp)
                            .background(
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(50)
                            )
                    )
                }

                Row(
                    modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductImage(
                        path = summary.product.imagePath,
                        platform = summary.product.platform,
                        modifier = Modifier.size(54.dp),
                        cornerRadius = 14.dp,
                        decodeSize = 64.dp,
                        useThumbnail = true
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary.product.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlatformBadge(platform = summary.product.platform)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "${summary.specCount} 个规格",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.ScreenPadding, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "选择规格",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "上拉查看更多",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = Dimens.ScreenPadding,
                        end = Dimens.ScreenPadding,
                        top = 3.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(summary.specs, key = { it.product.id }) { spec ->
                        SpecSheetRow(
                            spec = spec,
                            onClick = { onOpenSpec(spec.product.id) },
                            onAddToCart = { onAddToCart(spec.product) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecSheetRow(
    spec: SpecSummary,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = spec.product.quantityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.product.specName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("${spec.product.merchantLabel} · ${spec.product.quantityLabel} 件")
                        spec.unitPriceCents?.let {
                            append(" · 每件 ¥")
                            append(PriceFormatter.compact(it))
                        }
                        append(" · ${spec.recordCount} 次记录")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                PriceText(
                    cents = spec.currentPriceCents,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                GapTag(
                    currentCents = spec.currentPriceCents,
                    lowestCents = spec.lowestPriceCents
                )
            }
            IconButton(onClick = onAddToCart, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingCart,
                    contentDescription = "加入购物车",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
