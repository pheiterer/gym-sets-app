package com.example.wearostrainingmanagement.presentation

import android.Manifest
import android.os.Build
import androidx.test.rule.GrantPermissionRule

/**
 * A utility class to create permission rules for testing.
 * This prevents permission dialogs from blocking test execution.
 */
class TestPermissionRule {
    companion object {
        fun grant(): GrantPermissionRule {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                GrantPermissionRule.grant(
                    Manifest.permission.POST_NOTIFICATIONS,
                    Manifest.permission.VIBRATE,
                    Manifest.permission.WAKE_LOCK
                )
            } else {
                GrantPermissionRule.grant(
                    Manifest.permission.VIBRATE,
                    Manifest.permission.WAKE_LOCK
                )
            }
        }
    }
}
