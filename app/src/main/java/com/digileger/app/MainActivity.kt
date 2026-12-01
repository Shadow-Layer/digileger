package com.digileger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.digileger.app.feature.auth.FirebaseAuthenticationGate
import com.digileger.app.feature.incident.IncidentScreen
import com.digileger.app.feature.incident.IncidentViewModel
import com.digileger.app.feature.continuity.ContinuityProgramScreen
import com.digileger.app.feature.continuity.ContinuityProgramViewModel
import com.digileger.domain.RecordId
import com.digileger.domain.LedgerCategory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val digiLedgerApplication = application as DigiLedgerApplication
        val viewModel = ViewModelProvider(
            this,
            digiLedgerApplication.ledgerViewModelFactory,
        )[LedgerViewModel::class.java]
        val assessmentViewModel = ViewModelProvider(
            this,
            digiLedgerApplication.assessmentViewModelFactory,
        )[AssessmentViewModel::class.java]
        val continuityViewModel = ViewModelProvider(
            this,
            digiLedgerApplication.continuityViewModelFactory,
        )[ContinuityViewModel::class.java]
        val incidentViewModel = ViewModelProvider(
            this,
            digiLedgerApplication.incidentViewModelFactory,
        )[IncidentViewModel::class.java]
        val continuityProgramViewModel = ViewModelProvider(
            this,
            digiLedgerApplication.continuityProgramViewModelFactory,
        )[ContinuityProgramViewModel::class.java]
        val firebaseAuth = digiLedgerApplication.firebaseAuth
        setContent {
            MaterialTheme {
                if (firebaseAuth == null) {
                    DigiLedgerNavigation(
                        viewModel,
                        assessmentViewModel,
                        continuityViewModel,
                        incidentViewModel,
                        continuityProgramViewModel,
                    )
                } else {
                    FirebaseAuthenticationGate(
                        auth = firebaseAuth,
                        onAuthenticated = { onSignInRequested ->
                            DigiLedgerNavigation(
                                viewModel,
                                assessmentViewModel,
                                continuityViewModel,
                                incidentViewModel,
                                continuityProgramViewModel,
                                onSignOut = { firebaseAuth.signOut() },
                                onSignIn = onSignInRequested,
                            )
                        },
                        onSignedIn = { OutboxSyncScheduler.schedule(this@MainActivity) },
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun DigiLedgerNavigation(
    viewModel: LedgerViewModel,
    assessmentViewModel: AssessmentViewModel,
    continuityViewModel: ContinuityViewModel,
    incidentViewModel: IncidentViewModel,
    continuityProgramViewModel: ContinuityProgramViewModel,
    onSignOut: (() -> Unit)? = null,
    onSignIn: (() -> Unit)? = null,
) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsState()
    val assessmentState by assessmentViewModel.state.collectAsState()
    val continuityState by continuityViewModel.state.collectAsState()
    val continuityProgramState by continuityProgramViewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LaunchedEffect(assessmentViewModel, state.workspace?.id) {
        assessmentViewModel.refresh(state.workspace?.id)
    }
    LaunchedEffect(continuityProgramViewModel, state.workspace?.id) {
        continuityProgramViewModel.refresh(state.workspace?.id)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        onSignOut?.let { signOut ->
            TextButton(
                onClick = signOut,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Sign out")
            }
        }
        onSignIn?.let { signIn ->
            TextButton(
                onClick = signIn,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Sign in to sync")
            }
        }
        NavHost(
            navController = navController,
            startDestination = "ledger",
            modifier = Modifier.weight(1f),
        ) {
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
                    onReportIncident = { navController.navigate("incident") },
                    onContinuityProgram = { navController.navigate("continuity-program") },
                )
            }
            composable("incident") {
                IncidentScreen(
                    workspaceId = state.workspace?.id,
                    viewModel = incidentViewModel,
                    onContinueToAssessment = { incidentId ->
                        assessmentViewModel.refresh(state.workspace?.id)
                        assessmentViewModel.createAssessment(
                            title = "Incident impact assessment",
                            incidentId = incidentId,
                        )
                        navController.navigate("assessment")
                    },
                    onBack = { navController.popBackStack() },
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
            composable("continuity-program") {
                ContinuityProgramScreen(
                    state = continuityProgramState,
                    viewModel = continuityProgramViewModel,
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
}
