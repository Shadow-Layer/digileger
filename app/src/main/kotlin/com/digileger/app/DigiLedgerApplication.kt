package com.digileger.app

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import com.digileger.app.data.local.MIGRATION_2_3
import com.digileger.app.data.local.LocalDatabase
import com.digileger.app.data.local.MIGRATION_1_2
import com.digileger.app.data.local.RoomAssessmentRepository
import com.digileger.app.data.local.RoomContinuityRepository
import com.digileger.app.data.local.RoomLedgerRepository
import com.digileger.app.data.local.RoomRecommendationRepository
import com.digileger.app.data.local.RoomReconciliationRepository
import com.digileger.app.data.local.RoomSynchronizationRepository
import com.digileger.app.data.local.RoomWorkspaceRepository
import com.digileger.app.data.security.FirebaseWorkspaceAuthorization
import com.digileger.app.data.sync.AndroidConnectivityMonitor
import com.digileger.app.data.sync.FirestoreSynchronizationBackend
import com.digileger.app.feature.assessment.AssessmentViewModelFactory
import com.digileger.app.feature.continuity.ContinuityViewModelFactory
import com.digileger.app.feature.ledger.LedgerViewModelFactory
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApproverAuthorizer
import com.digileger.domain.ReconcileConflictUseCase
import com.digileger.domain.SynchronizeOutboxUseCase
import com.digileger.app.security.FirebaseAppCheckInstaller
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class DigiLedgerApplication : Application() {
    val firebaseAuth: FirebaseAuth? by lazy {
        if (FirebaseApp.getApps(this).isEmpty()) null else FirebaseAuth.getInstance()
    }

    val firebaseWorkspaceAuthorization by lazy {
        val auth = firebaseAuth ?: error("Firebase must be configured before authorizing cloud synchronization")
        FirebaseWorkspaceAuthorization(auth, FirebaseFirestore.getInstance())
    }

    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            LocalDatabase::class.java,
            "digileger.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    }

    val workspaceRepository by lazy { RoomWorkspaceRepository(database) }
    private val ledgerRepository by lazy { RoomLedgerRepository(database) }
    private val recommendationRepository by lazy { RoomRecommendationRepository(database) }
    val connectivityMonitor by lazy { AndroidConnectivityMonitor(applicationContext) }
    val synchronizeOutboxUseCase by lazy {
        SynchronizeOutboxUseCase(
            repository = RoomSynchronizationRepository(database),
            backend = FirestoreSynchronizationBackend(FirebaseFirestore.getInstance()),
        )
    }
    val reconcileConflictUseCase by lazy {
        ReconcileConflictUseCase(
            repository = RoomReconciliationRepository(database),
            authorizer = ApproverAuthorizer { actor, workspaceId ->
                actor.id.value == "local-human" &&
                    actor.kind == ApprovalActorKind.HUMAN &&
                    actor.workspaceId == workspaceId &&
                    workspaceRepository.find(workspaceId) != null
            },
        )
    }

    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            FirebaseAppCheckInstaller.install()
        }
        connectivityMonitor.start()
    }

    val ledgerViewModelFactory by lazy {
        LedgerViewModelFactory(
            workspaceRepository = workspaceRepository,
            ledgerRepository = ledgerRepository,
        )
    }

    val assessmentViewModelFactory by lazy {
        AssessmentViewModelFactory(
            assessmentRepository = RoomAssessmentRepository(database),
            recommendationRepository = recommendationRepository,
            approvalRepository = recommendationRepository,
            ledgerRepository = ledgerRepository,
            approverAuthorizer = ApproverAuthorizer { actor, workspaceId ->
                actor.id.value == "local-human" &&
                    actor.kind == ApprovalActorKind.HUMAN &&
                    actor.workspaceId == workspaceId &&
                    workspaceRepository.find(workspaceId) != null
            },
        )
    }

    val continuityViewModelFactory by lazy {
        ContinuityViewModelFactory(
            repository = RoomContinuityRepository(database),
            networkAvailable = {
                val connectivityManager = getSystemService(ConnectivityManager::class.java)
                val activeNetwork = connectivityManager.activeNetwork
                activeNetwork != null &&
                    connectivityManager.getNetworkCapabilities(activeNetwork)
                        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            },
        )
    }
}
