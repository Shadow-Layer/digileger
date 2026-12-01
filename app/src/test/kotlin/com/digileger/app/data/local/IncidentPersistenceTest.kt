package com.digileger.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.digileger.domain.AffectedUserScope
import com.digileger.domain.Assessment
import com.digileger.domain.FindingSeverity
import com.digileger.domain.Freshness
import com.digileger.domain.Incident
import com.digileger.domain.IncidentCause
import com.digileger.domain.IncidentCauseAssessment
import com.digileger.domain.IncidentIntermittency
import com.digileger.domain.IncidentReport
import com.digileger.domain.IncidentServiceCategory
import com.digileger.domain.LedgerRecord
import com.digileger.domain.Provenance
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.Verification
import com.digileger.domain.Workspace
import com.digileger.domain.WorkspaceId
import com.digileger.domain.RegistryCriticality
import com.digileger.domain.RegistryService
import com.digileger.domain.ContingencyTask
import com.digileger.domain.ContingencyTaskStatus
import com.digileger.domain.ReadinessStatus
import com.digileger.domain.ContingencyReadiness
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class IncidentPersistenceTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun incidentRoundTripsWithSkippedAnswersAfterDatabaseRestart() {
        val databaseName = "incident-restart.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val report = IncidentReport(
            serviceCategory = IncidentServiceCategory.EMAIL,
            providerName = null,
            reportedFailure = "Email is unavailable",
        )
        val incident = incident("incident-1", workspaceId, report)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomIncidentRepository(database).save(incident)
        }

        withDatabase(databaseName) { reopened ->
            val repository = RoomIncidentRepository(reopened)
            assertEquals(incident, repository.find(workspaceId, incident.record.id))
            val restoredReport = repository.incidents(workspaceId).single().report
            assertNull(restoredReport.providerName)
            assertNull(restoredReport.approximateStartTimeMillis)
            assertEquals(AffectedUserScope.UNKNOWN, restoredReport.affectedUserScope)
            assertNull(restoredReport.affectedUserDetails)
            assertEquals(FindingSeverity.UNKNOWN, restoredReport.severity)
            assertNull(restoredReport.affectedActivities)
            assertNull(restoredReport.otherInternetServicesAvailable)
            assertEquals(IncidentIntermittency.UNKNOWN, restoredReport.intermittency)
            assertNull(restoredReport.sameAccountWorksOnAnotherDevice)
            assertNull(restoredReport.diagnosticClues)
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun incidentsAndAssessmentLinksAreIsolatedByWorkspace() {
        val databaseName = "incident-workspace-isolation.db"
        context.deleteDatabase(databaseName)
        val workspaceA = WorkspaceId("workspace-a")
        val workspaceB = WorkspaceId("workspace-b")
        val report = IncidentReport(
            serviceCategory = IncidentServiceCategory.EMAIL,
            reportedFailure = "Email is unavailable",
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).apply {
                save(Workspace(workspaceA, "Acme"))
                save(Workspace(workspaceB, "Contoso"))
            }
            val incidents = RoomIncidentRepository(database)
            incidents.save(incident("shared-id", workspaceA, report))
            incidents.save(incident("shared-id", workspaceB, report))
            val assessment = Assessment(
                id = RecordId("assessment-a"),
                workspaceId = workspaceA,
                title = "Incident assessment",
                createdAtMillis = 10L,
                incidentId = RecordId("shared-id"),
            )
            RoomAssessmentRepository(database).saveAssessment(assessment)

            assertEquals(incident("shared-id", workspaceA, report), incidents.find(workspaceA, RecordId("shared-id")))
            assertEquals(incident("shared-id", workspaceB, report), incidents.find(workspaceB, RecordId("shared-id")))
            assertTrue(incidents.incidents(WorkspaceId("workspace-c")).isEmpty())
            assertEquals(listOf(assessment), RoomAssessmentRepository(database).assessments(workspaceA))
            assertTrue(RoomAssessmentRepository(database).assessments(workspaceB).isEmpty())
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun incidentAssessmentLinkRejectsMissingAndCrossWorkspaceRows() {
        val databaseName = "incident-link-validation.db"
        context.deleteDatabase(databaseName)
        val workspaceA = WorkspaceId("workspace-a")
        val workspaceB = WorkspaceId("workspace-b")
        val report = IncidentReport(
            serviceCategory = IncidentServiceCategory.EMAIL,
            reportedFailure = "Email is unavailable",
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).apply {
                save(Workspace(workspaceA, "Acme"))
                save(Workspace(workspaceB, "Contoso"))
            }
            RoomIncidentRepository(database).save(incident("incident-b", workspaceB, report))
            val assessments = RoomAssessmentRepository(database)

            assertRejected {
                assessments.saveAssessment(
                    Assessment(RecordId("missing"), workspaceA, "Missing incident", 1L, RecordId("absent")),
                )
            }
            assertRejected {
                assessments.saveAssessment(
                    Assessment(RecordId("cross-workspace"), workspaceA, "Cross workspace", 2L, RecordId("incident-b")),
                )
            }
            assertTrue(assessments.assessments(workspaceA).isEmpty())
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migration3To4PreservesExistingRecordsAndRelationships() {
        val databaseName = "incident-v3-upgrade.db"
        context.deleteDatabase(databaseName)
        createVersionThreeDatabase(databaseName)

        withDatabase(databaseName) { upgraded ->
            val workspaceId = WorkspaceId("workspace-a")
            assertEquals(Workspace(workspaceId, "Acme"), RoomWorkspaceRepository(upgraded).find(workspaceId))
            assertEquals(1, count(upgraded, "ledger_records"))
            assertEquals(1, count(upgraded, "continuity_records"))
            assertEquals(1, count(upgraded, "outbox_operations"))
            assertEquals(1, count(upgraded, "sync_conflicts"))
            assertEquals(1, count(upgraded, "assessments"))
            assertEquals(1, count(upgraded, "assessment_findings"))
            assertEquals(1, count(upgraded, "recommendations"))
            assertEquals(1, count(upgraded, "approval_records"))
            assertEquals(
                "legacy-ledger-payload",
                singleString(upgraded, "SELECT payload FROM ledger_records WHERE id = 'service-1'"),
            )
            assertEquals(
                "legacy-continuity-payload",
                singleString(upgraded, "SELECT payload FROM continuity_records WHERE recordId = 'service-1'"),
            )
            assertEquals(
                "legacy-outbox-payload",
                singleString(upgraded, "SELECT payload FROM outbox_operations WHERE operationId = 'operation-1'"),
            )
            assertEquals(
                "legacy-conflict-local",
                singleString(upgraded, "SELECT local_payload FROM sync_conflicts WHERE conflictId = 'conflict-1'"),
            )
            assertEquals(
                "legacy-assessment",
                singleString(upgraded, "SELECT title FROM assessments WHERE id = 'assessment-1'"),
            )
            assertEquals(
                "legacy-finding",
                singleString(upgraded, "SELECT title FROM assessment_findings WHERE id = 'finding-1'"),
            )
            assertEquals(
                "legacy-recommendation",
                singleString(upgraded, "SELECT title FROM recommendations WHERE id = 'recommendation-1'"),
            )
            assertEquals(
                "local-human",
                singleString(upgraded, "SELECT actorId FROM approval_records WHERE id = 'approval-1'"),
            )
            assertEquals(0, foreignKeyViolations(upgraded))

            val incident = incident(
                "incident-after-upgrade",
                workspaceId,
                IncidentReport(IncidentServiceCategory.EMAIL, reportedFailure = "Email is unavailable"),
            )
            RoomIncidentRepository(upgraded).save(incident)
            assertEquals(incident, RoomIncidentRepository(upgraded).find(workspaceId, incident.record.id))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun incidentSaveDoesNotCreateUnversionedSyncOperation() {
        val databaseName = "incident-no-sync.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomIncidentRepository(database).save(
                incident(
                    "incident-local-only",
                    workspaceId,
                    IncidentReport(IncidentServiceCategory.EMAIL, reportedFailure = "Email is unavailable"),
                ),
            )
            assertEquals(0, count(database, "outbox_operations"))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun continuityExtensionsRoundTripAndRemainWorkspaceScoped() {
        val databaseName = "continuity-extensions.db"
        context.deleteDatabase(databaseName)
        val workspaceA = WorkspaceId("workspace-a")
        val workspaceB = WorkspaceId("workspace-b")

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).apply {
                save(Workspace(workspaceA, "Acme"))
                save(Workspace(workspaceB, "Contoso"))
            }
            val registry = RoomServiceRegistryRepository(database)
            registry.saveService(
                RegistryService(
                    id = RecordId("mail"),
                    workspaceId = workspaceA,
                    name = "Email",
                    category = "Email",
                    criticality = RegistryCriticality.CRITICAL,
                    providerName = "User-entered provider",
                ),
            )
            val tasks = RoomContingencyTaskRepository(database)
            tasks.saveTask(
                ContingencyTask(
                    id = RecordId("task-1"),
                    workspaceId = workspaceA,
                    planId = RecordId("plan-1"),
                    description = "Prepare alternate email",
                    owner = "Owner",
                    prerequisites = listOf("Account available"),
                    status = ContingencyTaskStatus.AWAITING_VERIFICATION,
                    supportingEvidence = emptyList(),
                    completionNotes = null,
                    verificationRequirements = listOf("Send test email"),
                ),
            )
            val readiness = RoomReadinessRepository(database)
            readiness.save(
                ContingencyReadiness(
                    id = RecordId("readiness-1"),
                    workspaceId = workspaceA,
                    planId = RecordId("plan-1"),
                    status = ReadinessStatus.BLOCKED,
                    prerequisites = listOf("Account available"),
                    satisfiedPrerequisites = emptyList(),
                    preparationStatus = ContingencyTaskStatus.AWAITING_VERIFICATION,
                    verificationStatus = "PENDING",
                    evidence = emptyList(),
                    verificationDateMillis = null,
                    reviewDueAtMillis = null,
                    responsiblePerson = "Owner",
                    outstandingRequirements = listOf("Test email"),
                ),
            )

            assertEquals(1, registry.services(workspaceA).size)
            assertTrue(registry.services(workspaceB).isEmpty())
            assertEquals(1, tasks.tasks(workspaceA, null).size)
            assertTrue(tasks.tasks(workspaceB, null).isEmpty())
            assertEquals(ReadinessStatus.BLOCKED, readiness.find(workspaceA, RecordId("readiness-1"))?.status)
        }

        withDatabase(databaseName) { reopened ->
            assertEquals(1, RoomServiceRegistryRepository(reopened).services(workspaceA).size)
            assertEquals(1, RoomContingencyTaskRepository(reopened).tasks(workspaceA, null).size)
            assertEquals(
                ReadinessStatus.BLOCKED,
                RoomReadinessRepository(reopened).find(workspaceA, RecordId("readiness-1"))?.status,
            )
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

    private fun createVersionThreeDatabase(name: String) {
        val stream = checkNotNull(
            javaClass.getResourceAsStream("/com.digileger.app.data.local.LocalDatabase/3.json"),
        ) { "Exported Room v3 schema must be available to migration tests" }
        val schema = JSONObject(stream.bufferedReader().use { it.readText() }).getJSONObject("database")
        val identityHash = schema.getString("identityHash")
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(
                object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        val entities = schema.getJSONArray("entities")
                        for (index in 0 until entities.length()) {
                            val entity = entities.getJSONObject(index)
                            val table = entity.getString("tableName")
                            db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                            val indices = entity.getJSONArray("indices")
                            for (index in 0 until indices.length()) {
                                val sql = indices.getJSONObject(index).getString("createSql")
                                db.execSQL(sql.replace("\${TABLE_NAME}", table))
                            }
                        }
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS room_master_table " +
                                "(id INTEGER PRIMARY KEY, identity_hash TEXT)",
                        )
                        db.execSQL(
                            "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, ?)",
                            arrayOf(identityHash),
                        )
                        insertV3Rows(db)
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                },
            )
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        helper.writableDatabase
        helper.close()
    }

    private fun insertV3Rows(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO workspaces (id, name) VALUES ('workspace-a', 'Acme')")
        db.execSQL(
            "INSERT INTO ledger_records VALUES " +
                "('service-1', 'workspace-a', 'USER', 'UNVERIFIED', 'UNKNOWN', 'ACTIVE', 'service', 'legacy-ledger-payload')",
        )
        db.execSQL(
            "INSERT INTO continuity_records VALUES " +
                "('workspace-a', 'service-1', 17, 'legacy-continuity-payload')",
        )
        db.execSQL(
            "INSERT INTO outbox_operations VALUES " +
                "('operation-1', 'workspace-a', 'PENDING', 'legacy-outbox-payload')",
        )
        db.execSQL(
            "INSERT INTO sync_conflicts " +
                "(conflictId, workspaceId, recordId, local_payload, remote_payload, occurred_at_millis) " +
                "VALUES ('conflict-1', 'workspace-a', 'service-1', 'legacy-conflict-local', 'legacy-conflict-remote', 23)",
        )
        db.execSQL(
            "INSERT INTO assessments VALUES ('assessment-1', 'workspace-a', 'legacy-assessment', 29)",
        )
        db.execSQL(
            "INSERT INTO assessment_findings VALUES " +
                "('finding-1', 'workspace-a', 'assessment-1', 'USER', 'UNVERIFIED', 'UNKNOWN', 'ACTIVE', " +
                "'legacy-finding', 'finding description', 'UNKNOWN', 'digileger-assessment-v1\\n', " +
                "'digileger-assessment-v1\\n', 'digileger-assessment-v1\\n', 'digileger-assessment-v1\\n')",
        )
        db.execSQL(
            "INSERT INTO recommendations VALUES " +
                "('recommendation-1', 'workspace-a', 'assessment-1', 'USER', 'PROPOSED', 'UNKNOWN', " +
                "'PENDING_APPROVAL', 'legacy-recommendation', 'recommendation description', " +
                "'digileger-assessment-v1\\n', NULL, 'PROPOSED')",
        )
        db.execSQL(
            "INSERT INTO approval_records VALUES " +
                "('approval-1', 'workspace-a', 'recommendation-1', 'APPROVE', 'local-human', 'HUMAN', 31)",
        )
    }

    private fun incident(id: String, workspaceId: WorkspaceId, report: IncidentReport) = Incident(
        record = LedgerRecord(
            id = RecordId(id),
            workspaceId = workspaceId,
            provenance = Provenance.USER,
            verification = Verification.UNVERIFIED,
            freshness = Freshness.UNKNOWN,
            state = RecordState.ACTIVE,
        ),
        report = report,
        causeAssessment = IncidentCauseAssessment(
            cause = IncidentCause.UNKNOWN,
            explanation = "The available information does not distinguish a likely cause.",
        ),
        createdAtMillis = 41L,
        updatedAtMillis = 41L,
        reportedByActorId = RecordId("local-device-user"),
    )

    private fun count(database: LocalDatabase, table: String): Int =
        database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM `$table`").use {
            assertTrue(it.moveToFirst())
            it.getInt(0)
        }

    private fun singleString(database: LocalDatabase, query: String): String? =
        database.openHelper.writableDatabase.query(query).use {
            assertTrue(it.moveToFirst())
            it.getString(0)
        }

    private fun foreignKeyViolations(database: LocalDatabase): Int =
        database.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { cursor ->
            var violations = 0
            while (cursor.moveToNext()) violations++
            violations
        }

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Invalid incident-to-assessment links must be rejected")
        } catch (_: IllegalArgumentException) {
            Unit
        }
    }
}
