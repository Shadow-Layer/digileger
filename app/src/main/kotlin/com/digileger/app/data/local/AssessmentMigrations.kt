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
