package io.github.chaniug.bingdaily.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.net.toUri
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import io.github.chaniug.bingdaily.R
import io.github.chaniug.bingdaily.data.AppSettings
import io.github.chaniug.bingdaily.data.SourceId
import io.github.chaniug.bingdaily.data.WallpaperCategories
import io.github.chaniug.bingdaily.data.WallpaperItem
import io.github.chaniug.bingdaily.data.WallpaperTarget
import io.github.chaniug.bingdaily.work.SchedulePlanner
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BingDailyApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val themedScheme = state.paletteColors.applyToCurrentTheme(MaterialTheme.colorScheme)
    MaterialTheme(colorScheme = themedScheme) {
    BingDailyAppContent(state, viewModel)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun BingDailyAppContent(state: MainUiState, viewModel: MainViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAbout by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        viewModel.onAppResumed()
        onPauseOrDispose { }
    }

    val msg = state.message
    val messageText = if (msg != null) {
        if (msg.arg.isNotEmpty()) stringResource(msg.resId, msg.arg) else stringResource(msg.resId)
    } else {
        null
    }

    LaunchedEffect(state.message?.id) {
        val text = messageText ?: return@LaunchedEffect
        viewModel.consumeMessage()
        scope.launch { snackbarHostState.showSnackbar(text) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = { showAbout = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.about_title))
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Outlined.Wallpaper, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_today)) },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_settings)) },
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            if (tab == 0) {
                TodayScreen(state = state, viewModel = viewModel)
            } else {
                SettingsScreen(state = state, viewModel = viewModel)
            }
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(R.string.about_title)) },
            text = { Text(stringResource(R.string.about_text)) },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text(stringResource(R.string.ok))
                }
            },
        )
    }
}

@Composable
private fun TodayScreen(state: MainUiState, viewModel: MainViewModel) {
    val selected = state.selectedImage
    val settings = state.settings
    val targetLabel = when (settings.target) {
        WallpaperTarget.BOTH -> stringResource(R.string.target_both)
        WallpaperTarget.SYSTEM -> stringResource(R.string.target_system)
        WallpaperTarget.LOCK -> stringResource(R.string.target_lock)
    }
    val summary = if (settings.autoChangeEnabled) {
        stringResource(
            R.string.summary_auto_on,
            SchedulePlanner.formatTime(settings.hour, settings.minute),
            targetLabel,
        )
    } else {
        stringResource(R.string.summary_auto_off, targetLabel)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Text(stringResource(R.string.source_section), style = MaterialTheme.typography.titleSmall)
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SourceId.entries.toList(), key = { it.name }) { src ->
                    val active = state.activeSource == src
                    FilterChip(
                        selected = active,
                        onClick = { viewModel.selectSource(src) },
                        label = { Text(sourceLabel(src), fontWeight = if (active) FontWeight.Bold else null) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }

        // 约束：每日必应壁纸保持完整分类，不做细节拆分；仅其他图源显示细节分类
        if (state.activeSource != SourceId.BING) {
            item {
                Text(
                    text = stringResource(R.string.category_prefix, sourceLabel(state.activeSource)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WallpaperCategories.categoriesFor(state.activeSource), key = { it }) { cat ->
                        FilterChip(
                            selected = state.activeCategory == cat,
                            onClick = { viewModel.selectCategory(state.activeSource, cat) },
                            label = { Text(categoryLabel(cat), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (selected != null) {
                        AsyncImage(
                            model = selected.previewUrl,
                            contentDescription = selected.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // 底部渐变遮罩：标题与版权直接覆盖在图上，省一行高度、更沉浸
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(110.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.62f),
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = selected.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!selected.copyright.isNullOrBlank()) {
                                Text(
                                    text = selected.copyright,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.38f),
                            modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                        ) {
                            Text(
                                text = if (selected == state.images.firstOrNull() && state.activeSource == SourceId.BING) {
                                    stringResource(R.string.today_badge) + " · " + selected.date
                                } else {
                                    selected.date
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (state.loading) {
                                CircularProgressIndicator()
                            } else {
                                TextButton(onClick = { viewModel.loadImages() }) {
                                    Text(stringResource(R.string.network_error))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.applySelected() },
                    enabled = !state.applying && selected != null,
                    modifier = Modifier.weight(1.15f).height(50.dp),
                    shape = CircleShape,
                ) {
                    if (state.applying) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.set_wallpaper), maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.randomAndApply() },
                    enabled = !state.applying,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = CircleShape,
                ) {
                    Text(stringResource(R.string.random_one), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            AutoChangeSwitchCard(
                settings = settings,
                summary = summary,
                onToggle = { viewModel.setAutoEnabled(it) },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.recent_gallery), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    TextButton(
                        onClick = { viewModel.applyTodayLatest() },
                        enabled = !state.applying,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Outlined.Today, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.apply_today_short), style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = { viewModel.loadImages() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.refresh_short), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.images, key = { it.key }) { img ->
                    ThumbnailItem(
                        image = img,
                        selected = img.key == selected?.key,
                        onClick = { viewModel.selectImage(img.key) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ThumbnailItem(image: WallpaperItem, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.94f,
        animationSpec = tween(durationMillis = 180),
        label = "thumbScale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "thumbBorder",
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .size(width = 92.dp, height = 162.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clickable(onClick = onClick)
            .border(width = 2.5.dp, color = borderColor, shape = RoundedCornerShape(18.dp)),
    ) {
        AsyncImage(
            model = image.previewUrl,
            contentDescription = image.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun sourceLabel(source: SourceId): String = when (source) {
    SourceId.BING -> stringResource(R.string.source_bing)
    SourceId.NASA -> stringResource(R.string.source_nasa)
    SourceId.UNSPLASH -> stringResource(R.string.source_unsplash)
}

@Composable
private fun categoryLabel(category: String): String = when (category) {
    WallpaperCategories.ALL -> stringResource(R.string.category_all)
    WallpaperCategories.NASA_NEBULA -> stringResource(R.string.cat_nebula)
    WallpaperCategories.NASA_PLANET -> stringResource(R.string.cat_planet)
    WallpaperCategories.NASA_METEOR -> stringResource(R.string.cat_meteor)
    WallpaperCategories.NASA_LAUNCH -> stringResource(R.string.cat_launch)
    WallpaperCategories.NASA_EARTH -> stringResource(R.string.cat_earth)
    WallpaperCategories.NASA_OTHER -> stringResource(R.string.cat_other)
    WallpaperCategories.UNSPLASH_LANDSCAPE -> stringResource(R.string.cat_landscape)
    WallpaperCategories.UNSPLASH_FOREST -> stringResource(R.string.cat_forest)
    WallpaperCategories.UNSPLASH_COSMOS -> stringResource(R.string.cat_cosmos)
    WallpaperCategories.UNSPLASH_CITY -> stringResource(R.string.cat_city)
    WallpaperCategories.UNSPLASH_WILDLIFE -> stringResource(R.string.cat_wildlife)
    WallpaperCategories.UNSPLASH_OCEAN -> stringResource(R.string.cat_ocean)
    else -> category
}

@Composable
private fun AutoChangeSwitchCard(
    settings: AppSettings,
    summary: String,
    onToggle: (Boolean) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.auto_change), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = settings.autoChangeEnabled, onCheckedChange = onToggle)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    state: MainUiState,
    viewModel: MainViewModel,
) {
    val settings = state.settings
    var showTimePicker by remember { mutableStateOf(false) }
    var biasSlider by remember(settings.verticalBias) { mutableFloatStateOf(settings.verticalBias) }

    val targetLabel = when (settings.target) {
        WallpaperTarget.BOTH -> stringResource(R.string.target_both)
        WallpaperTarget.SYSTEM -> stringResource(R.string.target_system)
        WallpaperTarget.LOCK -> stringResource(R.string.target_lock)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(stringResource(R.string.target_section), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    WallpaperTarget.entries.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.setTarget(option) }
                                .padding(vertical = 6.dp),
                        ) {
                            RadioButton(
                                selected = settings.target == option,
                                onClick = { viewModel.setTarget(option) },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when (option) {
                                    WallpaperTarget.BOTH -> stringResource(R.string.target_both)
                                    WallpaperTarget.SYSTEM -> stringResource(R.string.target_system)
                                    WallpaperTarget.LOCK -> stringResource(R.string.target_lock)
                                },
                            )
                        }
                    }
                }
            }
        }

        item {
            AutoChangeSwitchCard(
                settings = settings,
                summary = if (settings.autoChangeEnabled) {
                    stringResource(
                        R.string.summary_auto_on,
                        SchedulePlanner.formatTime(settings.hour, settings.minute),
                        targetLabel,
                    )
                } else {
                    stringResource(R.string.summary_auto_off, targetLabel)
                },
                onToggle = { viewModel.setAutoEnabled(it) },
            )
        }

        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showTimePicker = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.schedule_section), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = SchedulePlanner.formatTime(settings.hour, settings.minute),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    SettingSwitchRow(
                        title = stringResource(R.string.wifi_only),
                        subtitle = stringResource(R.string.wifi_only_summary),
                        checked = settings.wifiOnly,
                        onCheckedChange = { viewModel.setWifiOnly(it) },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.random_mode),
                        subtitle = stringResource(R.string.random_mode_summary),
                        checked = settings.randomMode,
                        onCheckedChange = { viewModel.setRandomMode(it) },
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.source_section), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.current_source_summary, sourceLabel(settings.selectedSource)),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (settings.selectedSource != SourceId.BING) {
                        Text(
                            text = stringResource(R.string.current_category_summary, categoryLabel(state.activeCategory)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.source_bing_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            ReliabilityCard(
                exactAlarmAllowed = state.exactAlarmAllowed,
                batteryOptimizationIgnored = state.batteryOptimizationIgnored,
            )
        }

        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(stringResource(R.string.vertical_bias), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Slider(
                        value = biasSlider,
                        onValueChange = { biasSlider = it },
                        onValueChangeFinished = { viewModel.setVerticalBias(biasSlider) },
                        valueRange = 0f..1f,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.bias_top), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.bias_center), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.bias_bottom), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.vertical_bias_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.source_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.perm_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = settings.hour,
            initialMinute = settings.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.pick_time)) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setSchedule(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun ReliabilityCard(
    exactAlarmAllowed: Boolean,
    batteryOptimizationIgnored: Boolean,
) {
    val context = LocalContext.current
    val packageUri = "package:${context.packageName}".toUri()

    fun openExactAlarmSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
            } catch (_: Exception) {
                // 系统设置页不可用时静默忽略
            }
        }
    }

    @SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings() {
        try {
            context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri))
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                try {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
                } catch (_: Exception) {
                    // 系统设置页不可用时静默忽略
                }
            }
        }
    }

    Card(shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.reliability_section), style = MaterialTheme.typography.titleSmall)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.exact_alarm_title), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(if (exactAlarmAllowed) R.string.exact_alarm_on else R.string.exact_alarm_off),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (exactAlarmAllowed) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
                if (!exactAlarmAllowed) {
                    TextButton(onClick = { openExactAlarmSettings() }) {
                        Text(stringResource(R.string.exact_alarm_action))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.battery_whitelist_title), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(
                            if (batteryOptimizationIgnored) R.string.battery_whitelist_on else R.string.battery_whitelist_off,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!batteryOptimizationIgnored) {
                    TextButton(onClick = { openBatteryOptimizationSettings() }) {
                        Text(stringResource(R.string.battery_whitelist_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
