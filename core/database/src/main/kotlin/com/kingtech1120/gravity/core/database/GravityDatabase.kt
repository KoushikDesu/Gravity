package com.kingtech1120.gravity.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    @Provides
    @Singleton
    fun provideGravityDatabase(
        @ApplicationContext context: Context,
    ): GravityDatabase = Room.databaseBuilder(
        context,
        GravityDatabase::class.java,
        "gravity_app.db",
    )
        .fallbackToDestructiveMigrationFrom(1, 2, 3)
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
