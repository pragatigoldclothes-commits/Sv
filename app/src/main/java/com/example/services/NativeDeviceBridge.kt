package com.example.services

import android.content.Context
import com.example.core.DiagnosticStatus

data class BridgeExecutionResult(
    val executed: Boolean,
    val status: DiagnosticStatus,
    val title: String,
    val diagnosticMessage: String,
    val recommendedModule: String
)

/**
 * Explicit Tier 3 native Android bridge contract for privileged device actions
 * (direct telephony, lock screen, system automation).
 */
interface NativeDeviceBridge {
    fun placeDirectCall(recipient: String): BridgeExecutionResult
    fun lockDeviceScreen(): BridgeExecutionResult
    fun runBackgroundAutomation(ruleName: String): BridgeExecutionResult
}

/**
 * Safe default bridge implementation that reports clear diagnostics instead of
 * silently failing or crashing when privileged modules/permissions are not bound.
 */
class DefaultNativeDeviceBridge(private val context: Context) : NativeDeviceBridge {
    override fun placeDirectCall(recipient: String): BridgeExecutionResult {
        val perms = PermissionsDiagnostics(context)
        val phoneReady = perms.isCallPhoneGranted()
        return if (!phoneReady) {
            BridgeExecutionResult(
                executed = false,
                status = DiagnosticStatus.NEEDS_SETUP,
                title = "Phone Call Bridge — $recipient",
                diagnosticMessage = "Requires Native Module / OS Permission (CALL_PHONE). Tap Open Dialer to complete safely or grant Phone permission in System.",
                recommendedModule = "TelecomManager / Intent.ACTION_CALL"
            )
        } else {
            BridgeExecutionResult(
                executed = false,
                status = DiagnosticStatus.OS_RESTRICTED,
                title = "Direct Call Ready — $recipient",
                diagnosticMessage = "Requires verified phone number contact lookup or confirmation to place call to $recipient. Use Open Dialer to place safely.",
                recommendedModule = "Intent.ACTION_DIAL (safe default)"
            )
        }
    }

    override fun lockDeviceScreen(): BridgeExecutionResult =
        BridgeExecutionResult(
            executed = false,
            status = DiagnosticStatus.OS_RESTRICTED,
            title = "Screen Lock Bridge",
            diagnosticMessage = "Requires Native Module / OS Permission (AccessibilityService GLOBAL_ACTION_LOCK_SCREEN or DevicePolicyManager.lockNow()).",
            recommendedModule = "BeautyAccessibilityService"
        )

    override fun runBackgroundAutomation(ruleName: String): BridgeExecutionResult =
        BridgeExecutionResult(
            executed = false,
            status = DiagnosticStatus.OS_RESTRICTED,
            title = "Automation Bridge — $ruleName",
            diagnosticMessage = "Requires Native Module / OS Permission (Accessibility + Battery Optimization Exemption + Foreground Service).",
            recommendedModule = "BeautyAutomationService / WorkManager"
        )
}
