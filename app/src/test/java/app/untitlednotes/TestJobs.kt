package app.untitlednotes

import android.content.Context
import androidx.work.Configuration
import androidx.work.Worker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper

/**
 * A WorkManager for a test that starts the app: its jobs (the daily backup) end at once, doing
 * nothing. Left unfinished, one would be cleaned up during a later test and fail it.
 */
fun startTestJobs(context: Context) = WorkManagerTestInitHelper.initializeTestWorkManager(
    context,
    Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(object : WorkerFactory() {
        override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters) = object : Worker(appContext, workerParameters) {
            override fun doWork() = Result.success()
        }
    }).build(),
)
