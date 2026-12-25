package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

/**
 * Extensible capability descriptors for future Android & device-control tools.
 * Every capability maps to a Gravity PermissionType and must pass PermissionEvaluator.
 */
@Serializable
enum class DeviceCapability(
    val toolId: String,
    val displayName: String,
    val requiredPermission: PermissionType,
    val defaultRisk: OperationRisk,
) {
    READ_DEVICE_INFO("device_info", "Read Android device info", PermissionType.FOLDER_ACCESS, OperationRisk.LOW),
    RUN_TERMINAL("terminal_exec", "Run authorized terminal commands", PermissionType.TERMINAL_COMMAND, OperationRisk.HIGH),
    OPEN_APP("open_app", "Open installed application", PermissionType.BACKGROUND_OPERATION, OperationRisk.MEDIUM),
    OPEN_URL("open_url", "Open website in browser", PermissionType.NETWORK_REQUEST, OperationRisk.MEDIUM),
    OPEN_LOCALHOST("open_localhost", "Open localhost dev server", PermissionType.NETWORK_REQUEST, OperationRisk.LOW),
    INSPECT_BROWSER("inspect_browser", "Inspect browser prototype", PermissionType.NETWORK_REQUEST, OperationRisk.MEDIUM),
    TEST_ANDROID_APP("test_android_app", "Test generated Android app", PermissionType.TERMINAL_COMMAND, OperationRisk.HIGH),
    MANAGE_FILES("manage_files", "Manage AI_Workspace project files", PermissionType.FILE_EDIT, OperationRisk.MEDIUM),
    DEBUG_BUILD("debug_build", "Debug Gradle/build failures", PermissionType.TERMINAL_COMMAND, OperationRisk.MEDIUM),
    GIT_OPERATIONS("git_ops", "Interact with Git repositories", PermissionType.GIT_OPERATION, OperationRisk.MEDIUM),
}
