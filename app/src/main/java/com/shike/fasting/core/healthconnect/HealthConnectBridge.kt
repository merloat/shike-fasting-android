package com.shike.fasting.core.healthconnect

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

enum class HealthConnectAvailability {
    AVAILABLE,
    NOT_INSTALLED,
    NOT_SUPPORTED
}

enum class HealthConnectDataType(val label: String) {
    WEIGHT("体重"),
    HYDRATION("饮水"),
    SLEEP("睡眠"),
    STEPS("步数")
}

/**
 * Architectural seam for Android Health Connect integration.
 * - First release works 100% locally without requiring Health Connect.
 * - Strictly refuses reading or writing health data unless explicit user authorization is granted.
 */
interface HealthConnectBridge {
    fun checkAvailability(): HealthConnectAvailability
    fun hasUserGrantedPermissions(): Boolean
    suspend fun syncIfAuthorized(enabledTypes: Set<HealthConnectDataType>): Result<String>
}

class LocalHealthConnectBridge(private val context: Context) : HealthConnectBridge {
    @Volatile
    private var explicitUserConsentGranted: Boolean = false

    override fun checkAvailability(): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return HealthConnectAvailability.NOT_SUPPORTED
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return HealthConnectAvailability.AVAILABLE
        }
        return runCatching {
            context.packageManager.getPackageInfo("com.google.android.apps.healthdata", PackageManager.GET_ACTIVITIES)
            HealthConnectAvailability.AVAILABLE
        }.getOrDefault(HealthConnectAvailability.NOT_INSTALLED)
    }

    override fun hasUserGrantedPermissions(): Boolean = explicitUserConsentGranted

    override suspend fun syncIfAuthorized(enabledTypes: Set<HealthConnectDataType>): Result<String> {
        if (!explicitUserConsentGranted) {
            return Result.failure(IllegalStateException("尚未获得用户的 Health Connect 授权，不会读取或写入任何系统健康数据。"))
        }
        return Result.success("已就绪，待连接系统权限后同步：${enabledTypes.joinToString { it.label }}")
    }
}
