package com.kingtech1120.gravity.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        ProjectEntity::class,
        ProjectSettingsEntity::class,
        PermissionPolicyEntity::class,
        PermissionAuditEventEntity::class,
        ProviderConfigEntity::class,
        ModelConfigEntity::class,
        AgentTaskEntity::class,
        AgentActivityEventEntity::class,
        MemoryMetadataEntity::class,
        SkillMetadataEntity::class,
        WorkspaceConfigEntity::class,
        BoardTaskEntity::class,
        McpServerEntity::class,
        HttpIntegrationEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class GravityDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun projectDao(): ProjectDao
    abstract fun permissionPolicyDao(): PermissionPolicyDao
    abstract fun providerAndModelDao(): ProviderAndModelDao
    abstract fun memoryAndSkillDao(): MemoryAndSkillDao
    abstract fun boardTaskDao(): BoardTaskDao
    abstract fun mcpAndIntegrationDao(): McpAndIntegrationDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE provider_configs ADD COLUMN providerKind TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE provider_configs ADD COLUMN endpointUrl TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE provider_configs ADD COLUMN priority INTEGER NOT NULL DEFAULT 10")
            db.execSQL("ALTER TABLE provider_configs ADD COLUMN isEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE provider_configs ADD COLUMN monthlyTokenLimit INTEGER")
            db.execSQL("ALTER TABLE provider_configs ADD COLUMN cooldownUntilEpochMs INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE memory_metadata ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE memory_metadata ADD COLUMN embeddingRef TEXT")
            db.execSQL("ALTER TABLE memory_metadata ADD COLUMN updatedAtEpochMs INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE skill_metadata ADD COLUMN instructions TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE skill_metadata ADD COLUMN category TEXT NOT NULL DEFAULT 'GENERAL'")
            db.execSQL("ALTER TABLE skill_metadata ADD COLUMN requiredCapabilitiesJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE skill_metadata ADD COLUMN requiredPermissionsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE skill_metadata ADD COLUMN source TEXT NOT NULL DEFAULT 'BUILTIN'")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `board_tasks` (`id` TEXT NOT NULL, `parentTaskId` TEXT, `projectId` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `assignedRole` TEXT NOT NULL, `status` TEXT NOT NULL, `dependencyIdsJson` TEXT NOT NULL, `findings` TEXT NOT NULL, `progressSummary` TEXT NOT NULL, `result` TEXT NOT NULL, `errorDetail` TEXT, `recommendation` TEXT NOT NULL, `depth` INTEGER NOT NULL, `estimatedTokensUsed` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_tasks_projectId` ON `board_tasks` (`projectId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_board_tasks_status` ON `board_tasks` (`status`)")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `mcp_servers` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `transport` TEXT NOT NULL, `endpointOrCommand` TEXT NOT NULL, `authType` TEXT NOT NULL, `authHeaderName` TEXT NOT NULL, `timeoutSeconds` INTEGER NOT NULL, `isEnabled` INTEGER NOT NULL, `isTrustedForPrivateProjects` INTEGER NOT NULL, `connectionStatus` TEXT NOT NULL, `lastError` TEXT, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `http_integrations` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `baseUrl` TEXT NOT NULL, `authType` TEXT NOT NULL, `authHeaderName` TEXT NOT NULL, `timeoutSeconds` INTEGER NOT NULL, `isEnabled` INTEGER NOT NULL, `isTrustedForPrivateProjects` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
        }
    }

    @Provides
    @Singleton
    fun provideGravityDatabase(
        @ApplicationContext context: Context,
    ): GravityDatabase = Room.databaseBuilder(
        context,
        GravityDatabase::class.java,
        "gravity_app.db",
    )
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
        .build()

    @Provides fun provideConversationDao(db: GravityDatabase): ConversationDao = db.conversationDao()
    @Provides fun provideMessageDao(db: GravityDatabase): MessageDao = db.messageDao()
    @Provides fun provideProjectDao(db: GravityDatabase): ProjectDao = db.projectDao()
    @Provides fun providePermissionPolicyDao(db: GravityDatabase): PermissionPolicyDao = db.permissionPolicyDao()
    @Provides fun provideProviderAndModelDao(db: GravityDatabase): ProviderAndModelDao = db.providerAndModelDao()
    @Provides fun provideMemoryAndSkillDao(db: GravityDatabase): MemoryAndSkillDao = db.memoryAndSkillDao()
    @Provides fun provideBoardTaskDao(db: GravityDatabase): BoardTaskDao = db.boardTaskDao()
    @Provides fun provideMcpAndIntegrationDao(db: GravityDatabase): McpAndIntegrationDao = db.mcpAndIntegrationDao()
}
