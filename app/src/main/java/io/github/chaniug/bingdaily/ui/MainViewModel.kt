package io.github.chaniug.bingdaily.ui

import android.app.Application
import android.os.PowerManager
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.chaniug.bingdaily.R
import io.github.chaniug.bingdaily.data.AppSettings
import io.github.chaniug.bingdaily.data.SettingsRepository
import io.github.chaniug.bingdaily.data.SourceId
import io.github.chaniug.bingdaily.data.SourceRouter
import io.github.chaniug.bingdaily.data.WallpaperItem
import io.github.chaniug.bingdaily.data.WallpaperTarget
import io.github.chaniug.bingdaily.wallpaper.WallpaperActions
import io.github.chaniug.bingdaily.work.ExactAlarmScheduler
import io.github.chaniug.bingdaily.work.WorkScheduler
import coil.imageLoader
import coil.request.ImageRequest
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean

data class UiMessage(
    val id: Long,
    @param:StringRes val resId: Int,
    val arg: String = "",
)

data class MainUiState(
    val images: List<WallpaperItem> = emptyList(),
    val selectedKey: String? = null,
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    val applying: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val exactAlarmAllowed: Boolean = true,
    val batteryOptimizationIgnored: Boolean = true,
    val paletteColors: WallpaperColors? = null,
    val message: UiMessage? = null,
) {
    val selectedImage: WallpaperItem?
        get() = images.firstOrNull { it.key == selectedKey } ?: images.firstOrNull()

    val activeSource: SourceId get() = settings.selectedSource
    val activeCategory: String get() = settings.categoryFor(settings.selectedSource)
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val appContext = app.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val sourceRouter = SourceRouter()
    private val actions = WallpaperActions.fromContext(appContext)
    private val catchUpGuard = AtomicBoolean(false)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    private var paletteJob: kotlinx.coroutines.Job? = null
    private var paletteJobKey: String? = null

    /** 当前选中图变化后重新取色（缓存命中时几乎瞬时）；失败回退默认主题 */
    private fun refreshPaletteFor(item: WallpaperItem?) {
        if (item == null) return
        WallpaperPaletteCache.get(item.key)?.let { cached ->
            _uiState.update { it.copy(paletteColors = cached) }
            return
        }
        if (paletteJobKey == item.key && paletteJob?.isActive == true) return
        paletteJob?.cancel()
        paletteJobKey = item.key
        paletteJob = viewModelScope.launch(Dispatchers.IO) {
            // 优先使用取色专用小图（~40KB）；失败回退预览图，保证任何源都能取到色
            val colors = extractWallpaperColors(
                imageLoader = appContext.imageLoader,
                requestFactory = { block -> ImageRequest.Builder(appContext).apply(block).build() },
                url = item.tintUrl ?: item.previewUrl,
            ) ?: extractWallpaperColors(
                imageLoader = appContext.imageLoader,
                requestFactory = { block -> ImageRequest.Builder(appContext).apply(block).build() },
                url = item.previewUrl,
            )
            if (colors != null) {
                WallpaperPaletteCache.put(item.key, colors)
                runCatching {
                    settingsRepo.saveLastPalette(
                        "${item.key}|${colors.accent.toArgb().toLong()},${colors.muted.toArgb().toLong()}," +
                            "${colors.dominant.toArgb().toLong()}",
                    )
                }
            }
            // 只在用户仍停留在这张图时应用，避免快速滑动画廊时颜色闪烁
            _uiState.update { st ->
                if (st.selectedImage?.key == item.key) st.copy(paletteColors = colors ?: st.paletteColors) else st
            }
        }
    }

    private fun parseSavedPalette(payload: String): WallpaperColors? = runCatching {
        val parts = payload.split("|")
        if (parts.size != 2) return null
        val channels = parts[1].split(",").map { Color(it.trim().toLong().toInt()) }
        if (channels.size != 3) return null
        WallpaperColors(accent = channels[0], muted = channels[1], dominant = channels[2])
            .also { WallpaperPaletteCache.put(parts[0], it) }
    }.getOrNull()

    init {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        // 启动首帧直接应用上次取色，避免出现系统主题的闪变
        viewModelScope.launch(Dispatchers.IO) {
            val saved = runCatching { settingsRepo.lastPaletteFlow().firstOrNull() }.getOrNull()
            val colors = saved?.let { parseSavedPalette(it) }
            if (colors != null) {
                _uiState.update { st -> if (st.paletteColors == null) st.copy(paletteColors = colors) else st }
            }
        }
        loadImages()
        refreshReliabilityStatus()
        syncScheduleAndCatchUp()
    }

    /** 从系统设置页返回或回到前台时刷新权限状态、补齐调度并执行联网后的日期补偿 */
    fun onAppResumed() {
        refreshReliabilityStatus()
        syncScheduleAndCatchUp()
    }

    private fun syncScheduleAndCatchUp() {
        viewModelScope.launch(Dispatchers.IO) {
            val s = settingsRepo.current()
            if (s.autoChangeEnabled) {
                WorkScheduler.applySchedule(appContext, true, s.hour, s.minute, s.wifiOnly)
            }
            if (!catchUpGuard.compareAndSet(false, true)) return@launch
            try {
                val caughtUp = runCatching { actions.runStartupCatchUpIfNeeded() }.getOrDefault(false)
                if (caughtUp) {
                    postMessage(R.string.msg_applied)
                    loadImages()
                }
            } finally {
                catchUpGuard.set(false)
            }
        }
    }

    fun refreshReliabilityStatus() {
        val exactAllowed = ExactAlarmScheduler.canScheduleExact(appContext)
        val pm = appContext.getSystemService(PowerManager::class.java)
        val batteryIgnored = try {
            pm?.isIgnoringBatteryOptimizations(appContext.packageName) ?: true
        } catch (_: Exception) {
            true
        }
        _uiState.update {
            it.copy(exactAlarmAllowed = exactAllowed, batteryOptimizationIgnored = batteryIgnored)
        }
    }

    fun applyTodayLatest() {
        runApplying {
            val latest = actions.applyTodayLatest()
            _uiState.update { st -> st.copy(selectedKey = latest.key) }
            refreshPaletteFor(_uiState.value.selectedImage)
            postMessage(R.string.msg_applied)
        }
    }

    fun loadImages() {
        if (_uiState.value.loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, loadFailed = false) }
            try {
                val settings = settingsRepo.current()
                val list = sourceRouter.fetchPool(settings, limit = 16)
                _uiState.update { st ->
                    val keepSelection = st.selectedKey != null && list.any { it.key == st.selectedKey }
                    st.copy(
                        images = list,
                        loading = false,
                        loadFailed = false,
                        selectedKey = if (keepSelection) st.selectedKey else list.firstOrNull()?.key,
                    )
                }
                refreshPaletteFor(_uiState.value.selectedImage)
            } catch (_: Exception) {
                _uiState.update { it.copy(loading = false, loadFailed = it.images.isEmpty()) }
            }
        }
    }

    fun selectImage(key: String) {
        _uiState.update { it.copy(selectedKey = key) }
        refreshPaletteFor(_uiState.value.selectedImage)
    }

    fun selectSource(source: SourceId) {
        if (_uiState.value.activeSource == source) return
        viewModelScope.launch {
            settingsRepo.setSelectedSource(source)
            _uiState.update { it.copy(images = emptyList(), selectedKey = null) }
            loadImages()
        }
    }

    fun selectCategory(source: SourceId, category: String) {
        if (source == SourceId.BING) return // 每日必应壁纸始终完整分类，不细分
        if (_uiState.value.settings.categoryFor(source) == category) return
        viewModelScope.launch {
            settingsRepo.setCategory(source, category)
            _uiState.update { it.copy(images = emptyList(), selectedKey = null) }
            loadImages()
        }
    }

    fun applySelected() {
        val target = _uiState.value.selectedImage
        if (target == null) {
            postMessage(R.string.msg_no_image)
            return
        }
        runApplying {
            actions.applySpecific(target)
            postMessage(R.string.msg_applied)
        }
    }

    fun randomAndApply() {
        val exclude = _uiState.value.selectedKey ?: _uiState.value.settings.lastAppliedKey
        runApplying {
            val newKey = actions.randomAndApply(avoidKey = exclude)
            _uiState.update { st ->
                val matched = st.images.firstOrNull { it.key == newKey }
                if (matched != null) st.copy(selectedKey = matched.key) else st
            }
            refreshPaletteFor(_uiState.value.selectedImage)
            postMessage(R.string.msg_applied)
        }
    }

    private fun runApplying(block: suspend () -> Unit) {
        if (_uiState.value.applying) return
        viewModelScope.launch {
            _uiState.update { it.copy(applying = true) }
            try {
                block()
            } catch (e: Exception) {
                postMessage(R.string.msg_apply_failed, e.message ?: e.javaClass.simpleName)
            } finally {
                _uiState.update { it.copy(applying = false) }
            }
        }
    }

    fun setAutoEnabled(enabled: Boolean) = updateAndSyncSchedule {
        settingsRepo.setAutoEnabled(enabled)
    }

    fun setSchedule(hour: Int, minute: Int) = updateAndSyncSchedule {
        settingsRepo.setSchedule(hour, minute)
    }

    fun setTarget(target: WallpaperTarget) {
        viewModelScope.launch { settingsRepo.setTarget(target) }
    }

    fun setWifiOnly(enabled: Boolean) = updateAndSyncSchedule {
        settingsRepo.setWifiOnly(enabled)
    }

    fun setRandomMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setRandomMode(enabled) }
    }

    fun setVerticalBias(bias: Float) {
        viewModelScope.launch { settingsRepo.setVerticalBias(bias) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun updateAndSyncSchedule(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
            refreshReliabilityStatus()
            val s = settingsRepo.current()
            WorkScheduler.applySchedule(appContext, s.autoChangeEnabled, s.hour, s.minute, s.wifiOnly)
            if (s.autoChangeEnabled) {
                WorkScheduler.enqueueCatchUpOnce(appContext, s.wifiOnly)
            }
        }
    }

    private fun postMessage(resId: Int, arg: String = "") {
        _uiState.update {
            it.copy(message = UiMessage(id = Instant.now().toEpochMilli() + (Math.random() * 1000).toLong(), resId = resId, arg = arg))
        }
    }
}
