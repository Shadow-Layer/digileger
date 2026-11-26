package com.digileger.app.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.digileger.app.DigiLedgerApplication
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OutboxSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val application = applicationContext as? DigiLedgerApplication ?: return@withContext Result.failure()
        val firebaseAuth = application.firebaseAuth ?: return@withContext Result.success()
        if (firebaseAuth.currentUser == null) return@withContext Result.retry()
        if (!application.connectivityMonitor.state.value.canSynchronize) return@withContext Result.retry()

        try {
            application.workspaceRepository.workspaces().forEach { workspace ->
                if (!application.firebaseWorkspaceAuthorization.canSynchronize(workspace.id.value)) {
                    return@forEach
                }
                val report = application.synchronizeOutboxUseCase.execute(
                    workspace.id,
                    application.connectivityMonitor.state.value,
                )
                if (report.retryable || report.deferred) return@withContext Result.retry()
            }
            Result.success()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object OutboxSyncScheduler {
    private const val IMMEDIATE_WORK = "digileger-outbox-sync"
    private const val PERIODIC_WORK = "digileger-periodic-outbox-sync"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val manager = WorkManager.getInstance(context)
        manager.enqueueUniqueWork(
            IMMEDIATE_WORK,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<OutboxSyncWorker>()
                .setConstraints(constraints)
                .build(),
        )
        manager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<OutboxSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build(),
        )
    }
}
