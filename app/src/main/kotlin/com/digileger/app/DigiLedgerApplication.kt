package com.digileger.app

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import com.digileger.app.data.local.LocalDatabase
import com.digileger.app.data.local.MIGRATION_1_2
import com.digileger.app.data.local.RoomAssessmentRepository
import com.digileger.app.data.local.RoomContinuityRepository
import com.digileger.app.data.local.RoomLedgerRepository
import com.digileger.app.data.local.RoomRecommendationRepository
import com.digileger.app.data.local.RoomWorkspaceRepository
import com.digileger.app.feature.assessment.AssessmentViewModelFactory
import com.digileger.app.feature.continuity.ContinuityViewModelFactory
import com.digileger.app.feature.ledger.LedgerViewModelFactory
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApproverAuthorizer

class DigiLedgerApplication : Application() {
    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            LocalDatabase::class.java,
            "digileger.db",
        ).addMigrations(MIGRATION_1_2).build()
    }

    private val workspaceRepository by lazy { RoomWorkspaceRepository(database) }
    private val ledgerRepository by lazy { RoomLedgerRepository(database) }
    private val recommendationRepository by lazy { RoomRecommendationRepository(database) }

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
