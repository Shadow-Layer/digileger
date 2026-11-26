package com.digileger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.digileger.app.feature.ledger.LedgerEntryDetailScreen
import com.digileger.app.feature.ledger.LedgerEntryFormScreen
import com.digileger.app.feature.ledger.LedgerOverviewScreen
import com.digileger.app.feature.ledger.LedgerViewModel
import com.digileger.app.feature.continuity.ContinuityScreen
import com.digileger.app.feature.continuity.ContinuityViewModel
import com.digileger.app.feature.assessment.AssessmentScreen
import com.digileger.app.feature.assessment.AssessmentViewModel
import com.digileger.app.data.sync.OutboxSyncScheduler
import com.digileger.domain.LedgerCategory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OutboxSyncScheduler.schedule(this)
        val viewModel = ViewModelProvider(
            this,
            (application as DigiLedgerApplication).ledgerViewModelFactory,
        )[LedgerViewModel::class.java]
        val assessmentViewModel = ViewModelProvider(
            this,
            (application as DigiLedgerApplication).assessmentViewModelFactory,
        )[AssessmentViewModel::class.java]
        val continuityViewModel = ViewModelProvider(
            this,
            (application as DigiLedgerApplication).continuityViewModelFactory,
        )[ContinuityViewModel::class.java]
        setContent {
            MaterialTheme {
                DigiLedgerNavigation(viewModel, assessmentViewModel, continuityViewModel)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun DigiLedgerNavigation(
    viewModel: LedgerViewModel,
    assessmentViewModel: AssessmentViewModel,
    continuityViewModel: ContinuityViewModel,
) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsState()
    val assessmentState by assessmentViewModel.state.collectAsState()
    val continuityState by continuityViewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LaunchedEffect(assessmentViewModel, state.workspace?.id) {
        assessmentViewModel.refresh(state.workspace?.id)
    }

    NavHost(navController = navController, startDestination = "ledger") {
        composable("ledger") {
            LedgerOverviewScreen(
                state = state,
                viewModel = viewModel,
                onDiscover = { category -> navController.navigate("discover/${category.name}") },
                onOpenEntry = { recordId -> navController.navigate("entry/${recordId.value}") },
                onAssess = {
                    assessmentViewModel.refresh(state.workspace?.id)
                    navController.navigate("assessment")
                },
                onContinuity = { navController.navigate("continuity") },
            )
        }
        composable("continuity") {
            ContinuityScreen(
                workspaceId = state.workspace?.id,
                state = continuityState,
                viewModel = continuityViewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable("assessment") {
            AssessmentScreen(
                state = assessmentState,
                viewModel = assessmentViewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable("discover/{category}") { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category")
                ?.let { name -> LedgerCategory.entries.firstOrNull { it.name == name && it.guided } }
            if (category == null) {
                TextButton(onClick = { navController.popBackStack() }) {
                    Text("Unknown discovery category · Back")
                }
            } else {
                LedgerEntryFormScreen(
                    state = state,
                    viewModel = viewModel,
                    category = category,
                    onSaved = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable("entry/{recordId}") { backStackEntry ->
            val recordId = backStackEntry.arguments?.getString("recordId")
            val entry = state.entries.firstOrNull { it.record.id.value == recordId }
            LedgerEntryDetailScreen(
                state = state,
                viewModel = viewModel,
                entry = entry,
                onEdit = entry?.let { record ->
                    { navController.navigate("edit/${record.record.id.value}") }
                } ?: {},
                onRelatedEntry = { related -> navController.navigate("entry/${related.value}") },
                onBack = { navController.popBackStack() },
            )
        }
        composable("edit/{recordId}") { backStackEntry ->
            val recordId = backStackEntry.arguments?.getString("recordId")
            val entry = state.entries.firstOrNull { it.record.id.value == recordId }
            if (entry == null) {
                LedgerEntryDetailScreen(
                    state = state,
                    viewModel = viewModel,
                    entry = null,
                    onEdit = {},
                    onRelatedEntry = { related -> navController.navigate("entry/${related.value}") },
                    onBack = { navController.popBackStack() },
                )
            } else {
                LedgerEntryFormScreen(
                    state = state,
                    viewModel = viewModel,
                    category = entry.category,
                    existingEntry = entry,
                    onSaved = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
