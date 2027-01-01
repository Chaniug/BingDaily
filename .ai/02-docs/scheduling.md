# 定时调度与离线补偿

## 1. 调度链路

- `ExactAlarmScheduler`：每天 `hour:minute` 精确闹钟（`setExactAndAllowWhileIdle`，无权限时降级），到点后重排次日。
- `ExactAlarmReceiver`：在 8 秒唤醒窗口内直接跑 `WallpaperActions.runAutoTask(SCHEDULED_ALARM)`；仅超时或 `RetryLater` 时排一次性 WorkManager 补偿任务。
- `WorkScheduler.enqueueCatchUpOnce`：网络约束 `CONNECTED`（或 `UNMETERED`），策略 **`REPLACE`**，避免旧任务占坑。
- `ScheduleRestoreReceiver`：开机 / 覆盖更新后恢复调度并挂一次性补偿。
- `MainViewModel.onAppResumed()`：回前台刷新权限状态、重排闹钟，并执行 `runStartupCatchUpIfNeeded()`（带 `AtomicBoolean` 并发保护）。

## 2. 日期判重语义

| 模式 | 检查 | 用途 |
| :--- | :--- | :--- |
| `SCHEDULED_ALARM` | 仅检查 `autoChangeEnabled` | 到点准点触发，不被当天手动换过拦截 |
| `CATCH_UP` | 检查 `lastAppliedDate == today` 且已过设定时间 | 补漏 / 失败重试 / 前台恢复 |
| `FORCE` | 无检查 | 显式强制 |

## 3. 1.2.0 关键 Bug 修复

**症状**：设置 00:15 换壁纸，当时断网；7 点联网亮屏后壁纸没换好。

**根因**：`SCHEDULED_ALARM` 断网时进入旧缓存兜底并调用 `recordApplied(cachedKey, today)`，把当天标记为已正式换壁纸且返回 `Success`，既不排补偿任务，也堵死后续所有 `CATCH_UP`。

**修复**：`WallpaperActions.runAutoTask` 的异常分支改为：
1. 缓存图仅临时展示（不写 `lastAppliedDate`）；
2. 始终返回 `RetryLater`，触发带网络约束的一次性补偿任务；
3. `WorkScheduler` 改 `REPLACE`，`onAppResumed()` 补一次日期补偿。

回归测试：`WallpaperActionsOfflineTest.offlineCacheFallbackMustNotBlockOnlineCatchUp`。
