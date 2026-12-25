package com.kingtech1120.gravity.di

import com.kingtech1120.gravity.core.agent.AgentConnection
import com.kingtech1120.gravity.core.agent.AgentRuntime
import com.kingtech1120.gravity.core.agent.HermesGatewayRuntime
import com.kingtech1120.gravity.core.agent.HermesToolRegistry
import com.kingtech1120.gravity.core.agent.McpClientTransport
import com.kingtech1120.gravity.core.agent.StreamableHttpMcpClient
import com.kingtech1120.gravity.core.agent.ToolExecutor
import com.kingtech1120.gravity.core.agent.ToolRegistry
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindAgentRuntime(impl: HermesGatewayRuntime): AgentRuntime

    @Binds
    @Singleton
    abstract fun bindAgentConnection(impl: HermesGatewayRuntime): AgentConnection

    @Binds
    @Singleton
    abstract fun bindToolRegistry(impl: HermesToolRegistry): ToolRegistry

    @Binds
    @Singleton
    abstract fun bindToolExecutor(impl: HermesToolRegistry): ToolExecutor

    @Binds
    @Singleton
    abstract fun bindMcpClientTransport(impl: StreamableHttpMcpClient): McpClientTransport
}
