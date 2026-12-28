package com.lobito.core.utils

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import java.io.File

object LobitoIntegrityChecker {

    private const val TAG = "LobitoIntegrity"

    // Paths comunes de binarios root
    private val ROOT_PATHS = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su"
    )

    // Apps de root conocidas
    private val ROOT_PACKAGES = listOf(
        "com.topjohnwu.magisk",
        "com.noshufou.android.su",
        "com.koushikdutta.superuser",
        "eu.chainfire.supersu",
        "com.zachspong.temprootremovejb",
        "com.ramdroid.appquarantine"
    )

    fun isRooted(): Boolean {
        return checkRootBinaries() || checkBuildTags() || checkRootPackages(null)
    }

    fun isRooted(context: Context): Boolean {
        return checkRootBinaries() || checkBuildTags() || checkRootPackages(context)
    }

    private fun checkRootBinaries(): Boolean {
        return ROOT_PATHS.any { File(it).exists() }
    }

    private fun checkBuildTags(): Boolean {
        val buildTags = android.os.Build.TAGS
        return buildTags != null && buildTags.contains("test-keys")
    }

    private fun checkRootPackages(context: Context?): Boolean {
        context ?: return false
        return ROOT_PACKAGES.any { pkg ->
            try {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }
        }
    }

    fun getIntegrityReport(context: Context): IntegrityReport {
        val rooted = isRooted(context)
        val testKeys = checkBuildTags()
        val rootBinaries = checkRootBinaries()
        val rootApps = checkRootPackages(context)

        if (rooted) {
            Log.w(TAG, "⚠️ Dispositivo rooteado detectado — testKeys=$testKeys binaries=$rootBinaries apps=$rootApps")
        }

        return IntegrityReport(
            isRooted = rooted,
            hasTestKeys = testKeys,
            hasRootBinaries = rootBinaries,
            hasRootApps = rootApps
        )
    }

    data class IntegrityReport(
        val isRooted: Boolean,
        val hasTestKeys: Boolean,
        val hasRootBinaries: Boolean,
        val hasRootApps: Boolean
    ) {
        val riskLevel: RiskLevel get() = when {
            isRooted -> RiskLevel.HIGH
            hasTestKeys -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
    }

    enum class RiskLevel { LOW, MEDIUM, HIGH }
}
