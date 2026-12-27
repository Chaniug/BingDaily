package io.github.chaniug.bingdaily.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.chaniug.bingdaily.wallpaper.AutoTaskResult
import io.github.chaniug.bingdaily.wallpaper.WallpaperActions

class DailyWallpaperWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val force = inputData.getBoolean(KEY_FORCE, false)
        val actions = WallpaperActions(applicationContext)
        return when (actions.runAutoTask(force)) {
            AutoTaskResult.Success,
            AutoTaskResult.SkippedAlreadyApplied -> Result.success()

            AutoTaskResult.RetryLater -> if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_FORCE: String = "force"
    }
}
