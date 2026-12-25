package com.kingtech1120.gravity.navigation

object GravityDestinations {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val CHAT = "chat"
    const val PROJECTS = "projects"
    const val AGENT_ACTIVITY = "agent_activity"
    const val SKILLS = "skills"
    const val MEMORY = "memory"
    const val WORKSPACE = "workspace"
    const val LIVE = "live"
    const val SETTINGS_HUB = "settings_hub"
    const val SETTINGS_DETAIL = "settings_detail/{categoryId}"
    const val PROJECT_PERMISSIONS = "project_permissions/{projectId}"
    const val MODELS_ROUTING = "models_routing"
    const val AGENT_INTELLIGENCE = "agent_intelligence"
    const val DEVICE_CONTROL = "device_control"
    const val INTEGRATIONS = "integrations"

    fun settingsDetail(categoryId: String): String = "settings_detail/$categoryId"
    fun projectPermissions(projectId: String): String = "project_permissions/$projectId"
}
