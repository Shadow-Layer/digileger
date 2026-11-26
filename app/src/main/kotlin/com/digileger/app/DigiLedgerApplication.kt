package com.digileger.app

import android.app.Application
import androidx.room.Room
import com.digileger.app.data.local.LocalDatabase
import com.digileger.app.data.local.RoomLedgerRepository
import com.digileger.app.data.local.RoomWorkspaceRepository
import com.digileger.app.feature.ledger.LedgerViewModelFactory

class DigiLedgerApplication : Application() {
    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            LocalDatabase::class.java,
            "digileger.db",
        ).build()
    }

    val ledgerViewModelFactory by lazy {
        LedgerViewModelFactory(
            workspaceRepository = RoomWorkspaceRepository(database),
            ledgerRepository = RoomLedgerRepository(database),
        )
    }
}
