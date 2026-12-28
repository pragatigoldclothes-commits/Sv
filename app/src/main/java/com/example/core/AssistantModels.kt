package com.example.core

enum class AssistantState(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    VERIFYING_OWNER("Verifying Owner"),
    THINKING("Thinking"),
    SPEAKING("Speaking"),
    EXECUTING("Executing"),
    BLOCKED("Blocked")
}

enum class AssistantLanguage(val code: String, val label: String, val localeTag: String) {
    HINGLISH("hinglish", "Hinglish", "en-IN"),
    ENGLISH("en", "English", "en-IN"),
    HINDI("hi", "हिंदी", "hi-IN")
}

enum class ExecutionMode(val label: String) {
    CONFIRM_FIRST("Confirm First"),
    AUTONOMOUS("Autonomous")
}

enum class ActionTier(val badge: String, val title: String) {
    TIER_1_DIRECT("TIER 1", "Direct App / Intent"),
    TIER_2_GUIDED("TIER 2", "Assisted / Guided"),
    TIER_3_BRIDGE("TIER 3", "Device / Telephony Bridge")
}

enum class VerificationCaller(val label: String) {
    OWNER("Owner"),
    INTRUDER("Intruder")
}

enum class DashboardTab(val label: String) {
    CHAT("Chat"),
    MEMORY("Memory"),
    TASKS("Tasks"),
    LOGS("Logs"),
    SYSTEM("System")
}

enum class DiagnosticStatus(val label: String) {
    WORKING("Working"),
    NEEDS_SETUP("Needs Setup"),
    OS_RESTRICTED("OS Restricted")
}

data class PermissionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val permissionName: String?,
    val status: DiagnosticStatus,
    val settingsAction: String,
    val isRuntimePermission: Boolean
)

data class DiagnosticTestResult(
    val id: String,
    val name: String,
    val tier: String,
    val status: DiagnosticStatus,
    val detail: String,
    val latencyMs: Long
)

data class OwnerVoiceSettings(
    val isEnrolled: Boolean = false,
    val ownerName: String = "Owner",
    val voiceprintEmbedding: List<Float> = emptyList(),
    val enrolledPhrasesCount: Int = 0,
    val lastEnrolledAt: Long = 0L,
    val sensitivityThreshold: Float = 0.72f,
    val pinFallbackEnabled: Boolean = true,
    val pinHash: String = "",
    val biometricFallbackEnabled: Boolean = false,
    val continuousVoiceEnabled: Boolean = false,
    val executionMode: ExecutionMode = ExecutionMode.CONFIRM_FIRST,
    val language: AssistantLanguage = AssistantLanguage.HINGLISH,
    val simulatedCaller: VerificationCaller = VerificationCaller.OWNER,
    val speechRate: Float = 1.28f,
    val speechPitch: Float = 1.12f,
    val speechVolume: Float = 1.0f
)

data class EnrollmentPhrase(
    val index: Int,
    val english: String,
    val hinglish: String,
    val hindi: String
) {
    fun textFor(language: AssistantLanguage): String = when (language) {
        AssistantLanguage.ENGLISH -> english
        AssistantLanguage.HINGLISH -> hinglish
        AssistantLanguage.HINDI -> hindi
    }
}

val DefaultEnrollmentPhrases = listOf(
    EnrollmentPhrase(
        index = 0,
        english = "Hey Beauty, unlock with my voice.",
        hinglish = "Hey Beauty, meri awaaz se unlock karo.",
        hindi = "हे ब्यूटी, मेरी आवाज़ से अनलॉक करो।"
    ),
    EnrollmentPhrase(
        index = 1,
        english = "Beauty, remind me about my evening walk.",
        hinglish = "Beauty, shaam ki walk yaad dila dena.",
        hindi = "ब्यूटी, शाम की वॉक याद दिला देना।"
    ),
    EnrollmentPhrase(
        index = 2,
        english = "Only follow commands from the verified owner.",
        hinglish = "Sirf verified owner ka hi command maanna.",
        hindi = "सिर्फ़ वेरिफ़ाइड ओनर का ही कमांड मानना।"
    )
)

sealed interface VoiceVerificationResult {
    data class Verified(val scorePercent: Int, val source: String) : VoiceVerificationResult
    data class Mismatch(val scorePercent: Int, val source: String) : VoiceVerificationResult
}

data class PendingDraft(
    val messageId: Long,
    val channel: String,
    val recipient: String,
    val body: String
)

data class AiStreamState(
    val isStreaming: Boolean = false,
    val error: String? = null
)
