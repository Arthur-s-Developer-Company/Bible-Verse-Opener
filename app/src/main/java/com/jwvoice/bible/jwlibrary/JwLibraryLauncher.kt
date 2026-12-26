package com.jwvoice.bible.jwlibrary

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.jwvoice.bible.reference.BibleReference

object JwLibraryLauncher {
    const val JW_LIBRARY_PACKAGE = "org.jw.jwlibrary.mobile"

    enum class LaunchOutcome {
        OPENED_JW_LIBRARY,
        OPENED_BROWSER_FALLBACK,
        FAILED
    }

    fun isJwLibraryInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    JW_LIBRARY_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(JW_LIBRARY_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun openScripture(context: Context, reference: BibleReference): LaunchOutcome {
        val uri = Uri.parse(reference.toJwLibraryUrl())

        // 1. Prefer launching JW Library directly so there is no browser disambiguation dialog
        val directIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(JW_LIBRARY_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(directIntent)
            return LaunchOutcome.OPENED_JW_LIBRARY
        } catch (_: ActivityNotFoundException) {
            // Fall through to generic ACTION_VIEW
        }

        // 2. Fallback to browser / system handler if JW Library is not installed
        val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(fallbackIntent)
            LaunchOutcome.OPENED_BROWSER_FALLBACK
        } catch (_: Exception) {
            LaunchOutcome.FAILED
        }
    }
}
