package com.lowprice.app.ui.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.lowprice.app.ui.theme.isDarkScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.domain.AppSettings
import com.lowprice.app.domain.LibraryStats
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.SortOption
import com.lowprice.app.domain.ThemeMode
import com.lowprice.app.ui.components.IconCircle
import com.lowprice.app.ui.components.ScreenHeading
import com.lowprice.app.ui.components.SectionTitle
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
import com.lowprice.app.ui.theme.ShadowBlack
import com.lowprice.app.ui.theme.SoftLine
import com.lowprice.app.ui.theme.StrongInk

@Composable
fun SettingsRoute() {
    val viewModel: SettingsViewModel = viewModel(factory = rememberAppViewModelFactory())
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        stats = stats,
        onDefaultPlatform = viewModel::setDefaultPlatform,
        onDefaultSort = viewModel::setDefaultSort,
        onThemeMode = viewModel::setThemeMode
    )
}

@Composable
private fun SettingsScreen(
    settings: AppSettings,
    stats: LibraryStats,
    onDefaultPlatform: (Platform) -> Unit,
    onDefaultSort: (SortOption) -> Unit,
    onThemeMode: (ThemeMode) -> Unit
) {
    var cialloOrigin by remember { mutableStateOf(Offset.Zero) }
    var playing by remember { mutableStateOf(false) }
    if (playing) CialloCelebration(cialloOrigin) { playing = false }
    val pageTop = if (MaterialTheme.colorScheme.isDarkScheme()) {
        MaterialTheme.colorScheme.background
    } else {
        Color(0xFFFBF7F2)
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to pageTop,
                    0.32f to MaterialTheme.colorScheme.background,
                    1f to MaterialTheme.colorScheme.background
                )
            )
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = 20.dp,
            bottom = 104.dp
        )
    ) {
        item {
            ScreenHeading(
                eyebrow = "SETTINGS · 本地偏好",
                title = "设置",
                subtitle = "记录偏好、主题与本地数据。"
            )
        }

        item { Spacer(Modifier.height(22.dp)) }

        item { ArchiveCard(stats = stats) }

        item { Spacer(Modifier.height(26.dp)) }

        item { SectionTitle(title = "记录偏好") }
        item { Spacer(Modifier.height(10.dp)) }

        item {
            SettingsCard {
                ChoiceSettingRow(
                    icon = Icons.Rounded.Tune,
                    title = "默认平台",
                    subtitle = "新增商品时预先选中",
                    current = settings.defaultPlatform,
                    options = Platform.entries,
                    optionLabel = { it.displayName },
                    onSelect = onDefaultPlatform
                )
                SoftDivider(Modifier.padding(start = 62.dp))
                ChoiceSettingRow(
                    icon = Icons.Rounded.Sort,
                    title = "默认排序",
                    subtitle = "打开首页时的商品顺序",
                    current = settings.defaultSort,
                    options = SortOption.entries,
                    optionLabel = { it.label },
                    onSelect = onDefaultSort
                )
                SoftDivider(Modifier.padding(start = 62.dp))
                ChoiceSettingRow(
                    icon = Icons.Rounded.Info,
                    title = "主题",
                    subtitle = "跟随系统，或固定深浅外观",
                    current = settings.themeMode,
                    options = ThemeMode.entries,
                    optionLabel = { it.label },
                    onSelect = onThemeMode
                )
            }
        }

        item { Spacer(Modifier.height(20.dp)) }

        item {
            Surface(
                onClick = { playing = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
                    Text(
                        text = GREETING,
                        modifier = Modifier.onGloballyPositioned {
                            val bounds = it.boundsInWindow()
                            cialloOrigin = Offset(bounds.left + bounds.height / 4f, bounds.center.y)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "历史价格不会被覆盖，最低价始终按全部记录重新计算。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                }
            }
        }

        item { Spacer(Modifier.height(22.dp)) }

        item {
            Text(
                text = "LOW PRICE  ·  本地比价工具  ·  无需账号",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ArchiveCard(stats: LibraryStats) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = RoundedCornerShape(22.dp),
                clip = false,
                ambientColor = ShadowBlack.copy(alpha = 0.10f),
                spotColor = ShadowBlack.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(
                    icon = Icons.Rounded.Inventory2,
                    background = MaterialTheme.colorScheme.surface,
                    size = 40.dp
                )
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "本地价格档案",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "关闭 App 后数据也不会丢失",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "LOCAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArchiveStat(
                    value = stats.productCount.toString(),
                    label = "件商品",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                ArchiveStat(
                    value = stats.recordCount.toString(),
                    label = "条价格记录",
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 18.dp)
                )
            }
        }
    }
}

@Composable
private fun ArchiveStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp),
                clip = false,
                ambientColor = ShadowBlack.copy(alpha = 0.07f),
                spotColor = ShadowBlack.copy(alpha = 0.05f)
            ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(content = { content() })
    }
}

@Composable
private fun <T> ChoiceSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    current: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircle(icon = icon, size = 34.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = optionLabel(current),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            options.forEach { option ->
                val selected = option == current
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    trailingIcon = {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon = icon, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = trailing,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
        )
    }
}
