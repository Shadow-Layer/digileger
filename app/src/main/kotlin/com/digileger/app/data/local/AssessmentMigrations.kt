package com.digileger.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `assessments` (
                `id` TEXT NOT NULL,
                `workspaceId` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `createdAtMillis` INTEGER NOT NULL,
                PRIMARY KEY(`workspaceId`, `id`),
                FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_assessments_workspaceId` ON `assessments` (`workspaceId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `assessment_findings` (
                `id` TEXT NOT NULL,
                `workspaceId` TEXT NOT NULL,
                `assessmentId` TEXT,
                `provenance` TEXT NOT NULL,
                `verification` TEXT NOT NULL,
                `freshness` TEXT NOT NULL,
                `state` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `severity` TEXT NOT NULL,
                `evidenceIds` TEXT NOT NULL,
                `evidenceStatuses` TEXT NOT NULL,
                `unknownData` TEXT NOT NULL,
                `linkedLedgerRecordIds` TEXT NOT NULL,
                PRIMARY KEY(`workspaceId`, `id`),
                FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`workspaceId`, `assessmentId`) REFERENCES `assessments`(`workspaceId`, `id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_assessment_findings_workspaceId` ON `assessment_findings` (`workspaceId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_assessment_findings_workspaceId_assessmentId` ON `assessment_findings` (`workspaceId`, `assessmentId`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `recommendations` (
                `id` TEXT NOT NULL,
                `workspaceId` TEXT NOT NULL,
                `assessmentId` TEXT,
                `provenance` TEXT NOT NULL,
                `verification` TEXT NOT NULL,
                `freshness` TEXT NOT NULL,
                `recordState` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `findingIds` TEXT NOT NULL,
                `decision` TEXT,
                `status` TEXT NOT NULL,
                PRIMARY KEY(`workspaceId`, `id`),
                FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`workspaceId`, `assessmentId`) REFERENCES `assessments`(`workspaceId`, `id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_recommendations_workspaceId` ON `recommendations` (`workspaceId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_recommendations_workspaceId_assessmentId` ON `recommendations` (`workspaceId`, `assessmentId`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `approval_records` (
                `id` TEXT NOT NULL,
                `workspaceId` TEXT NOT NULL,
                `targetId` TEXT NOT NULL,
                `decision` TEXT NOT NULL,
                `actorId` TEXT NOT NULL,
                `actorKind` TEXT NOT NULL,
                `createdAtMillis` INTEGER NOT NULL,
                PRIMARY KEY(`workspaceId`, `id`),
                FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`workspaceId`, `targetId`) REFERENCES `recommendations`(`workspaceId`, `id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_approval_records_workspaceId` ON `approval_records` (`workspaceId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_approval_records_workspaceId_targetId` ON `approval_records` (`workspaceId`, `targetId`)",
        )
    }

}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `sync_conflicts` ADD COLUMN `resolution` TEXT")
        db.execSQL("ALTER TABLE `sync_conflicts` ADD COLUMN `resolved_by` TEXT")
        db.execSQL("ALTER TABLE `sync_conflicts` ADD COLUMN `resolved_at_millis` INTEGER")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `incident_records` (
                `id` TEXT NOT NULL,
                `workspaceId` TEXT NOT NULL,
                `provenance` TEXT NOT NULL,
                `verification` TEXT NOT NULL,
                `freshness` TEXT NOT NULL,
                `state` TEXT NOT NULL,
                `cause` TEXT NOT NULL,
                `causeExplanation` TEXT NOT NULL,
                `causeProvenance` TEXT NOT NULL,
                `causeVerification` TEXT NOT NULL,
                `createdAtMillis` INTEGER NOT NULL,
                `updatedAtMillis` INTEGER NOT NULL,
                `reportedByActorId` TEXT NOT NULL,
                `payload` TEXT NOT NULL,
                PRIMARY KEY(`workspaceId`, `id`),
                FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_incident_records_workspaceId` " +
                "ON `incident_records` (`workspaceId`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `incident_assessment_links` (
                `workspaceId` TEXT NOT NULL,
                `assessmentId` TEXT NOT NULL,
                `incidentId` TEXT NOT NULL,
                PRIMARY KEY(`workspaceId`, `assessmentId`),
                FOREIGN KEY(`workspaceId`, `assessmentId`)
                    REFERENCES `assessments`(`workspaceId`, `id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`workspaceId`, `incidentId`)
                    REFERENCES `incident_records`(`workspaceId`, `id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_incident_assessment_links_workspaceId_incidentId` " +
                "ON `incident_assessment_links` (`workspaceId`, `incidentId`)",
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `impact_proposals` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `incidentId` TEXT, `functionName` TEXT NOT NULL, `processName` TEXT, `relationshipKind` TEXT NOT NULL, `explanation` TEXT NOT NULL, `verification` TEXT NOT NULL, `status` TEXT NOT NULL, `editedName` TEXT, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_impact_proposals_workspaceId` ON `impact_proposals`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_impact_proposals_incidentId` ON `impact_proposals`(`incidentId`)")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `recovery_options` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `incidentId` TEXT, `type` TEXT NOT NULL, `providerName` TEXT, `problemAddressed` TEXT NOT NULL, `proposedSolution` TEXT NOT NULL, `payload` TEXT NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recovery_options_workspaceId` ON `recovery_options`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recovery_options_incidentId` ON `recovery_options`(`incidentId`)")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `contingency_tasks` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `planId` TEXT NOT NULL, `description` TEXT NOT NULL, `owner` TEXT, `payload` TEXT NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_tasks_workspaceId` ON `contingency_tasks`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_tasks_planId` ON `contingency_tasks`(`planId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `contingency_task_approvals` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `taskId` TEXT NOT NULL, `actorId` TEXT NOT NULL, `decision` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_task_approvals_workspaceId` ON `contingency_task_approvals`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_task_approvals_taskId` ON `contingency_task_approvals`(`taskId`)")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `business_functions` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `name` TEXT NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `registered_processes` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `name` TEXT NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `registry_services` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `criticality` TEXT NOT NULL, `providerName` TEXT, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `service_relationships` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `targetId` TEXT NOT NULL, `relationshipKind` TEXT NOT NULL, `verification` TEXT NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_business_functions_workspaceId` ON `business_functions`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_registered_processes_workspaceId` ON `registered_processes`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_registry_services_workspaceId` ON `registry_services`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_relationships_workspaceId` ON `service_relationships`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_relationships_sourceId` ON `service_relationships`(`sourceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_relationships_targetId` ON `service_relationships`(`targetId`)")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `contingency_plans` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `serviceId` TEXT NOT NULL, `failureScenario` TEXT NOT NULL, `payload` TEXT NOT NULL, `priorityScore` INTEGER NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_plans_workspaceId` ON `contingency_plans`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_plans_serviceId` ON `contingency_plans`(`serviceId`)")
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `contingency_readiness` (`id` TEXT NOT NULL, `workspaceId` TEXT NOT NULL, `planId` TEXT NOT NULL, `status` TEXT NOT NULL, `preparationStatus` TEXT NOT NULL, `verificationStatus` TEXT NOT NULL, `verificationDateMillis` INTEGER, `reviewDueAtMillis` INTEGER, `responsiblePerson` TEXT, `payload` TEXT NOT NULL, PRIMARY KEY(`workspaceId`,`id`), FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_readiness_workspaceId` ON `contingency_readiness`(`workspaceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contingency_readiness_planId` ON `contingency_readiness`(`planId`)")
    }
}
