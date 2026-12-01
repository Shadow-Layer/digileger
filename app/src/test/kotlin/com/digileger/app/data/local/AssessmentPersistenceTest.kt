package com.digileger.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.digileger.domain.ApprovalActor
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApprovalDecision
import com.digileger.domain.ApproverAuthorizer
import com.digileger.domain.Assessment
import com.digileger.domain.EvidenceStatus
import com.digileger.domain.Finding
import com.digileger.domain.FindingSeverity
import com.digileger.domain.Freshness
import com.digileger.domain.ImplementationDocumentGenerator
import com.digileger.domain.LedgerRecord
import com.digileger.domain.Provenance
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.Recommendation
import com.digileger.domain.RecommendationStatus
import com.digileger.domain.ReviewRecommendationUseCase
import com.digileger.domain.Verification
import com.digileger.domain.Workspace
import com.digileger.domain.WorkspaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AssessmentPersistenceTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun assessmentEvidenceRecommendationAndHumanDecisionPersistAndStayWorkspaceScoped() {
        val databaseName = "assessment-approval.db"
        context.deleteDatabase(databaseName)
        val workspaceA = WorkspaceId("workspace-a")
        val workspaceB = WorkspaceId("workspace-b")
        val assessment = Assessment(RecordId("assessment-1"), workspaceA, "Readiness review", 42L)
        val missingEvidenceId = RecordId("missing-evidence")
        val finding = Finding(
            record = record("finding-1", workspaceA, RecordState.PENDING_APPROVAL),
            evidenceIds = listOf(missingEvidenceId),
            title = "Recovery ownership is unknown",
            description = "No owner was confirmed.",
            severity = FindingSeverity.UNKNOWN,
            unknownData = listOf("Recovery owner has not been identified."),
            linkedLedgerRecordIds = listOf(RecordId("unknown-ledger-record")),
            evidenceStatuses = mapOf(missingEvidenceId to EvidenceStatus.MISSING),
            assessmentId = assessment.id,
        )
        val recommendation = Recommendation(
            record = record("recommendation-1", workspaceA, RecordState.PENDING_APPROVAL),
            findingIds = listOf(finding.record.id),
            decision = null,
            title = "Name a recovery owner",
            description = "Assign and document a responsible person.",
            status = RecommendationStatus.PROPOSED,
            assessmentId = assessment.id,
        )

        withDatabase(databaseName) { database ->
            val workspaces = RoomWorkspaceRepository(database)
            workspaces.save(Workspace(workspaceA, "Acme"))
            workspaces.save(Workspace(workspaceB, "Contoso"))
            RoomAssessmentRepository(database).apply {
                saveAssessment(assessment)
                saveFinding(finding)
            }
            val recommendations = RoomRecommendationRepository(database)
            recommendations.save(recommendation)
            ReviewRecommendationUseCase(
                recommendationRepository = recommendations,
                approvalRepository = recommendations,
                approverAuthorizer = ApproverAuthorizer { actor, workspace ->
                    actor.kind == ApprovalActorKind.HUMAN && actor.workspaceId == workspace
                },
                idGenerator = { RecordId("approval-1") },
                clock = { 99L },
            ).execute(
                workspaceId = workspaceA,
                recommendationId = recommendation.record.id,
                actor = ApprovalActor(RecordId("human-1"), workspaceA, ApprovalActorKind.HUMAN),
                decision = ApprovalDecision.APPROVE,
            )
        }

        withDatabase(databaseName) { reopened ->
            val assessments = RoomAssessmentRepository(reopened)
            val recommendations = RoomRecommendationRepository(reopened)
            val approved = recommendations.find(workspaceA, recommendation.record.id)!!
            assertEquals(listOf(assessment), assessments.assessments(workspaceA))
            assertEquals(listOf(finding), assessments.findings(workspaceA))
            assertEquals(RecommendationStatus.APPROVED, approved.status)
            assertEquals(RecordState.APPROVED, approved.record.state)
            assertEquals(1, recommendations.approvals(workspaceA).size)
            assertEquals(ApprovalActorKind.HUMAN, recommendations.approvals(workspaceA).single().actorKind)
            assertTrue(assessments.assessments(workspaceB).isEmpty())
            assertTrue(assessments.findings(workspaceB).isEmpty())
            assertTrue(recommendations.recommendations(workspaceB).isEmpty())

            val document = ImplementationDocumentGenerator.generate(
                title = assessment.title,
                recommendations = recommendations.recommendations(workspaceA),
                findings = assessments.findings(workspaceA),
                approvals = recommendations.approvals(workspaceA),
            )
            assertTrue(document.contains("missing-evidence · MISSING"))
            assertTrue(document.contains("unknown-ledger-record"))
            assertTrue(document.contains("Recovery owner has not been identified."))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun recommendationCannotLinkFindingFromAnotherWorkspace() {
        val databaseName = "cross-workspace-finding.db"
        context.deleteDatabase(databaseName)
        val workspaceA = WorkspaceId("workspace-a")
        val workspaceB = WorkspaceId("workspace-b")
        val assessmentA = Assessment(RecordId("assessment-a"), workspaceA, "Assessment A", 1L)
        val assessmentB = Assessment(RecordId("assessment-b"), workspaceB, "Assessment B", 2L)
        val findingB = Finding(
            record = record("finding-b", workspaceB, RecordState.ACTIVE),
            evidenceIds = emptyList(),
            title = "Finding in workspace B",
            assessmentId = assessmentB.id,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).apply {
                save(Workspace(workspaceA, "Acme"))
                save(Workspace(workspaceB, "Contoso"))
            }
            RoomAssessmentRepository(database).apply {
                saveAssessment(assessmentA)
                saveAssessment(assessmentB)
                saveFinding(findingB)
            }
            assertRejected {
                RoomRecommendationRepository(database).save(
                    recommendation(workspaceA, assessmentA.id, findingB.record.id),
                )
            }
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun recommendationCannotLinkFindingFromAnotherAssessment() {
        val databaseName = "cross-assessment-finding.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val assessmentA = Assessment(RecordId("assessment-a"), workspaceId, "Assessment A", 1L)
        val assessmentB = Assessment(RecordId("assessment-b"), workspaceId, "Assessment B", 2L)
        val findingB = Finding(
            record = record("finding-b", workspaceId, RecordState.ACTIVE),
            evidenceIds = emptyList(),
            title = "Finding in assessment B",
            assessmentId = assessmentB.id,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomAssessmentRepository(database).apply {
                saveAssessment(assessmentA)
                saveAssessment(assessmentB)
                saveFinding(findingB)
            }
            assertRejected {
                RoomRecommendationRepository(database).save(
                    recommendation(workspaceId, assessmentA.id, findingB.record.id),
                )
            }
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun versionOneLedgerSurvivesAssessmentSchemaMigration() {
        val databaseName = "assessment-upgrade.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-before-upgrade")
        val record = record("service-before-upgrade", workspaceId, RecordState.ACTIVE)
        createVersionOneDatabase(databaseName, workspaceId, record)

        withDatabase(databaseName) { upgraded ->
            assertEquals(Workspace(workspaceId, "Acme"), RoomWorkspaceRepository(upgraded).find(workspaceId))
            assertEquals(record, RoomLedgerRepository(upgraded).find(workspaceId, record.id)?.record)
            assertTrue(RoomAssessmentRepository(upgraded).assessments(workspaceId).isEmpty())
            assertTrue(RoomRecommendationRepository(upgraded).recommendations(workspaceId).isEmpty())
        }
        context.deleteDatabase(databaseName)
    }

    private fun withDatabase(name: String, block: (LocalDatabase) -> Unit) {
        val database = Room.databaseBuilder(context, LocalDatabase::class.java, name)
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
            )
            .allowMainThreadQueries()
            .build()
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun createVersionOneDatabase(
        name: String,
        workspaceId: WorkspaceId,
        record: LedgerRecord,
    ) {
        val databaseFile = context.getDatabasePath(name)
        databaseFile.parentFile?.mkdirs()
        val legacy = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        try {
            listOf(
                """
                CREATE TABLE workspaces (
                    id TEXT NOT NULL,
                    name TEXT NOT NULL,
                    PRIMARY KEY(id)
                )
                """,
                """
                CREATE TABLE ledger_records (
                    id TEXT NOT NULL,
                    workspaceId TEXT NOT NULL,
                    provenance TEXT NOT NULL,
                    verification TEXT NOT NULL,
                    freshness TEXT NOT NULL,
                    state TEXT NOT NULL,
                    kind TEXT NOT NULL,
                    payload TEXT NOT NULL,
                    PRIMARY KEY(workspaceId, id),
                    FOREIGN KEY(workspaceId) REFERENCES workspaces(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """,
                """
                CREATE TABLE continuity_records (
                    workspaceId TEXT NOT NULL,
                    recordId TEXT NOT NULL,
                    last_synchronized_at_millis INTEGER,
                    payload TEXT NOT NULL,
                    PRIMARY KEY(workspaceId, recordId),
                    FOREIGN KEY(workspaceId, recordId) REFERENCES ledger_records(workspaceId, id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """,
                """
                CREATE TABLE outbox_operations (
                    operationId TEXT NOT NULL,
                    workspaceId TEXT NOT NULL,
                    sync_state TEXT NOT NULL,
                    payload TEXT NOT NULL,
                    PRIMARY KEY(operationId),
                    FOREIGN KEY(workspaceId) REFERENCES workspaces(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """,
                """
                CREATE TABLE sync_conflicts (
                    conflictId TEXT NOT NULL,
                    workspaceId TEXT NOT NULL,
                    recordId TEXT NOT NULL,
                    local_payload TEXT NOT NULL,
                    remote_payload TEXT NOT NULL,
                    occurred_at_millis INTEGER NOT NULL,
                    PRIMARY KEY(workspaceId, conflictId),
                    FOREIGN KEY(workspaceId) REFERENCES workspaces(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """,
            ).forEach(legacy::execSQL)
            listOf(
                "CREATE INDEX index_ledger_records_workspaceId ON ledger_records(workspaceId)",
                "CREATE INDEX index_continuity_records_workspaceId ON continuity_records(workspaceId)",
                "CREATE INDEX index_outbox_operations_workspaceId ON outbox_operations(workspaceId)",
                "CREATE INDEX index_sync_conflicts_workspaceId ON sync_conflicts(workspaceId)",
            ).forEach(legacy::execSQL)
            legacy.execSQL(
                "INSERT INTO workspaces (id, name) VALUES (?, ?)",
                arrayOf(workspaceId.value, "Acme"),
            )
            legacy.execSQL(
                "INSERT INTO ledger_records " +
                    "(id, workspaceId, provenance, verification, freshness, state, kind, payload) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf(
                    record.id.value,
                    workspaceId.value,
                    record.provenance.name,
                    record.verification.name,
                    record.freshness.name,
                    record.state.name,
                    "service",
                    "legacy ledger data",
                ),
            )
            legacy.version = 1
        } finally {
            legacy.close()
        }
    }

    private fun record(id: String, workspaceId: WorkspaceId, state: RecordState) = LedgerRecord(
        id = RecordId(id),
        workspaceId = workspaceId,
        provenance = Provenance.AI,
        verification = Verification.PROPOSED,
        freshness = Freshness.UNKNOWN,
        state = state,
    )

    private fun recommendation(
        workspaceId: WorkspaceId,
        assessmentId: RecordId,
        findingId: RecordId,
    ) = Recommendation(
        record = record("recommendation-${findingId.value}", workspaceId, RecordState.PENDING_APPROVAL),
        findingIds = listOf(findingId),
        decision = null,
        title = "Recommendation",
        status = RecommendationStatus.PROPOSED,
        assessmentId = assessmentId,
    )

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Invalid recommendation finding links should be rejected")
        } catch (_: IllegalArgumentException) {
            Unit
        }
    }
}
