package com.kingtech1120.gravity.di

import com.kingtech1120.gravity.core.agent.AgentRuntime
import com.kingtech1120.gravity.core.agent.UnconfiguredAgentRuntime
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAgentRuntime(): AgentRuntime = UnconfiguredAgentRuntime()
}
