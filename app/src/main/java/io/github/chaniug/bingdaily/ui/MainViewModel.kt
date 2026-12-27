package io.github.chaniug.bingdaily.ui

import android.app.Application
import android.os.PowerManager
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.chaniug.bingdaily.R
import io.github.chaniug.bingdaily.data.AppSettings
import io.github.chaniug.bingdaily.data.BingImage
import io.github.chaniug.bingdaily.data.BingRepository
import io.github.chaniug.bingdaily.data.SettingsRepository
import io.github.chaniug.bingdaily.data.WallpaperTarget
import io.github.chaniug.bingdaily.wallpaper.WallpaperActions
import io.github.chaniug.bingdaily.work.ExactAlarmScheduler
import io.github.chaniug.bingdaily.work.WorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

data class UiMessage(
    val id: Long,
    @param:StringRes val resId: Int,
    val arg: String = "",
)

data class MainUiState(
    val images: List<BingImage> = emptyList(),
    val selectedKey: String? = null,
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    val applying: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val exactAlarmAllowed: Boolean = true,
    val batteryOptimizationIgnored: Boolean = true,
    val message: UiMessage? = null,
) {
    val selectedImage: BingImage?
        get() = images.firstOrNull { it.key == selectedKey } ?: images.firstOrNull()
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val appContext = app.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val bingRepo = BingRepository()
    private val actions = WallpaperActions(appContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        loadImages()
        refreshReliabilityStatus()
        // 后台定时任务错过时，打开应用做日期补偿并确保调度已同步
        viewModelScope.launch(Dispatchers.IO) {
            val s = settingsRepo.current()
            if (s.autoChangeEnabled) {
                WorkScheduler.applySchedule(appContext, true, s.hour, s.minute, s.wifiOnly)
            }
            val caughtUp = runCatching { actions.runStartupCatchUpIfNeeded() }.getOrDefault(false)
            if (caughtUp) {
                postMessage(R.string.msg_applied)
            }
        }
    }

    /** 从系统设置页返回或回到前台时刷新权限状态，并补齐精确闹钟排程 */
    fun onAppResumed() {
        refreshReliabilityStatus()
        viewModelScope.launch(Dispatchers.IO) {
            val s = settingsRepo.current()
            if (s.autoChangeEnabled) {
                ExactAlarmScheduler.scheduleNext(appContext, s.hour, s.minute)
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
            val todayImage = actions.applyTodayLatest()
            _uiState.update { st -> st.copy(selectedKey = todayImage.key) }
            postMessage(R.string.msg_applied)
        }
    }

    fun loadImages() {
        if (_uiState.value.loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, loadFailed = false) }
            try {
                val list = bingRepo.fetchRecent(16)
                _uiState.update { st ->
                    val keepSelection = st.selectedKey != null && list.any { it.key == st.selectedKey }
                    st.copy(
                        images = list,
                        loading = false,
                        loadFailed = false,
                        selectedKey = if (keepSelection) st.selectedKey else list.firstOrNull()?.key,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(loading = false, loadFailed = it.images.isEmpty()) }
            }
        }
    }

    fun selectImage(key: String) {
        _uiState.update { it.copy(selectedKey = key) }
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
            // 若随机到的是列表中的图，同步预览选中态
            _uiState.update { st ->
                val matched = st.images.firstOrNull { it.key == newKey }
                if (matched != null) st.copy(selectedKey = matched.key) else st
            }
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
