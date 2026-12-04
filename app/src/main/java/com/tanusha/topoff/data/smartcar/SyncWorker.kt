package com.tanusha.topoff.data.smartcar

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The background job: Android wakes it about every 15 minutes (when there's internet) to check the car. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!TokenStore(applicationContext).isConnected) return Result.success()
        return try {
            val outcome = SyncUseCase(applicationContext).run()
            if (outcome is SyncUseCase.Outcome.FillUpSaved) {
                FillUpNotifier.notifyFillUp(applicationContext, outcome.fillUp)
            }
            Result.success()
        } catch (e: IOException) {
            Result.retry()      // network hiccup: try again soon
        } catch (e: Exception) {
            Result.success()    // e.g. Smartcar said no; the next 15-minute run will try again
        }
    }
}

/** Starts and stops the background job. "Unique" means there's only ever one copy of it. */
object SyncScheduler {
    private const val WORK_NAME = "car-sync"

    fun start(context: Context) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun stop(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
