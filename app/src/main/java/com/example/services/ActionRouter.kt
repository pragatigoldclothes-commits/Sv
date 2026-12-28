package com.example.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import com.example.core.ActionTier
import com.example.core.AssistantLanguage
import java.net.URLEncoder

sealed interface RoutedAction {
    data object CancelCommand : RoutedAction
    data class SetTimer(val seconds: Int, val label: String) : RoutedAction
    data class SetAlarm(val timeLabel: String, val label: String) : RoutedAction
    data class AddReminder(val title: String) : RoutedAction
    data class AddNote(val title: String, val content: String) : RoutedAction
    data class AddMemory(val title: String, val content: String, val category: String, val tags: String) : RoutedAction
    data class SearchMemory(val query: String) : RoutedAction
    data class DeleteMemory(val query: String) : RoutedAction
    data class WebSearch(val query: String) : RoutedAction
    data class LaunchApp(val appName: String) : RoutedAction
    data class ShareText(val text: String) : RoutedAction
    data class DraftMessage(val channel: String, val recipient: String, val body: String) : RoutedAction
    data class Tier3Call(val recipient: String) : RoutedAction
    data object Tier3LockScreen : RoutedAction
    data class Tier3Automation(val rule: String) : RoutedAction
    data object ConversationFallback : RoutedAction
}

class ActionRouter(
    private val context: Context,
    private val nativeBridge: NativeDeviceBridge = DefaultNativeDeviceBridge(context)
) {

    fun route(rawInput: String): RoutedAction {
        val text = rawInput.trim()
        val lower = text.lowercase()

        // Instant command cancellation
        if (lower in listOf("stop", "cancel", "ruko", "bas", "chup", "quiet", "abort", "बंद करो", "रुको")) {
            return RoutedAction.CancelCommand
        }

        // Timer
        if (lower.contains("timer") || lower.contains("टाइमर")) {
            val sec = extractSeconds(lower)
            return RoutedAction.SetTimer(
                seconds = sec,
                label = "Beauty Timer (${formatDuration(sec)})"
            )
        }

        // Alarm
        if (lower.contains("alarm") || lower.contains("अलार्म")) {
            val timeMatch = Regex("\\b(\\d{1,2}(?::\\d{2})?\\s?(?:am|pm)?)\\b", RegexOption.IGNORE_CASE).find(text)
            val label = timeMatch?.value?.uppercase() ?: "7:00 AM"
            return RoutedAction.SetAlarm(timeLabel = label, label = "Beauty Alarm")
        }

        // Memory Delete
        if ((lower.contains("forget") || lower.contains("delete memory") || lower.contains("bhool jao")) &&
            lower.length > 7
        ) {
            val query = text
                .replace(Regex("(?i)(forget|delete memory|bhool jao|remove memory|that|about)"), "")
                .trim()
            return RoutedAction.DeleteMemory(query.ifBlank { text })
        }

        // Memory Search / Recall
        if (lower.contains("what do you remember") ||
            lower.contains("search memory") ||
            lower.contains("recall") ||
            lower.contains("kya yaad hai") ||
            lower.contains("yaad hai")
        ) {
            val query = text
                .replace(Regex("(?i)(what do you remember about|what do you remember|search memory|recall|kya yaad hai|yaad hai)"), "")
                .trim()
            return RoutedAction.SearchMemory(query)
        }

        // Memory Add
        if (lower.startsWith("remember ") ||
            lower.contains("yaad rakhna") ||
            lower.contains("save memory")
        ) {
            val body = text
                .replace(Regex("(?i)^(remember that|remember|save memory|beauty remember)"), "")
                .replace(Regex("(?i)(yaad rakhna|yaad rakho)"), "")
                .trim()
                .ifBlank { text }
            val title = body.split(" ").take(5).joinToString(" ").replaceFirstChar { it.uppercase() }
            val category = when {
                lower.contains("work") || lower.contains("office") || lower.contains("meeting") -> "Work"
                lower.contains("wifi") || lower.contains("code") || lower.contains("pin") -> "Prefs"
                else -> "Personal"
            }
            return RoutedAction.AddMemory(title = title, content = body, category = category, tags = "voice,owner")
        }

        // Reminder
        if (lower.contains("remind") || lower.contains("reminder") || lower.contains("yaad dila") || lower.contains("रिमाइंडर")) {
            val clean = text
                .replace(Regex("(?i)(remind me to|remind me|set a reminder to|set reminder|reminder|yaad dila dena|yaad dilana)"), "")
                .trim()
                .ifBlank { text }
            return RoutedAction.AddReminder(title = clean.replaceFirstChar { it.uppercase() })
        }

        // Note
        if (lower.startsWith("note ") || lower.contains("take a note") || lower.contains("save note") || lower.contains("likh lo")) {
            val clean = text
                .replace(Regex("(?i)(take a note|save note|make a note|note:|note|likh lo)"), "")
                .trim()
                .ifBlank { text }
            return RoutedAction.AddNote(
                title = clean.split(" ").take(4).joinToString(" ").replaceFirstChar { it.uppercase() },
                content = clean
            )
        }

        // Tier 2: WhatsApp / SMS Draft
        if (lower.contains("whatsapp") || lower.contains("sms") || lower.contains("message ") || lower.contains("reply ")) {
            val channel = if (lower.contains("whatsapp")) "WhatsApp" else "SMS"
            val toRegex = Regex("(?i)(?:to|ko)\\s+([A-Za-z]+)")
            val recipient = toRegex.find(text)?.groupValues?.getOrNull(1) ?: "Contact"
            val bodyMatch = Regex("(?i)(?:saying|that|msg|message|:)\\s+(.+)$").find(text)
            val body = bodyMatch?.groupValues?.getOrNull(1)?.trim()
                ?: "Hey! I'm on it — will update you shortly."
            return RoutedAction.DraftMessage(channel = channel, recipient = recipient, body = body)
        }

        // Tier 3: Phone Call
        if (lower.startsWith("call ") || lower.contains("phone lagao") || lower.contains("dial ")) {
            val target = text
                .replace(Regex("(?i)(call|dial|phone lagao|ko)"), "")
                .trim()
                .ifBlank { "Mom" }
            return RoutedAction.Tier3Call(recipient = target)
        }

        // Tier 3: Lock Screen
        if (lower.contains("lock screen") || lower.contains("lock phone") || lower.contains("screen lock") || lower.contains("unlock")) {
            return RoutedAction.Tier3LockScreen
        }

        // Tier 3: Automation
        if (lower.contains("automation") || lower.contains("routine") || lower.contains("night mode")) {
            return RoutedAction.Tier3Automation(rule = text)
        }

        // Tier 1: Web Search
        if (lower.startsWith("search ") || lower.contains("google ") || lower.contains("search for")) {
            val q = text
                .replace(Regex("(?i)^(search for|search|google)"), "")
                .trim()
                .ifBlank { text }
            return RoutedAction.WebSearch(query = q)
        }

        // Tier 1: App Launch
        if (lower.startsWith("open ") || lower.contains("launch ") || lower.contains("kholo")) {
            val app = text
                .replace(Regex("(?i)(open|launch|kholo|app)"), "")
                .trim()
                .ifBlank { "Settings" }
            return RoutedAction.LaunchApp(appName = app)
        }

        // Tier 1: Share
        if (lower.startsWith("share ")) {
            val body = text.removePrefix("share").removePrefix("Share").trim().ifBlank { text }
            return RoutedAction.ShareText(text = body)
        }

        return RoutedAction.ConversationFallback
    }

    fun executeBridgeAction(action: RoutedAction): BridgeExecutionResult = when (action) {
        is RoutedAction.Tier3Call -> nativeBridge.placeDirectCall(action.recipient)
        RoutedAction.Tier3LockScreen -> nativeBridge.lockDeviceScreen()
        is RoutedAction.Tier3Automation -> nativeBridge.runBackgroundAutomation(action.rule)
        else -> BridgeExecutionResult(
            executed = false,
            status = com.example.core.DiagnosticStatus.NEEDS_SETUP,
            title = "Unsupported Bridge Call",
            diagnosticMessage = "No Tier 3 bridge handler for this request.",
            recommendedModule = "BeautyNativeBridge"
        )
    }

    fun launchSystemTimerIntent(seconds: Int, label: String): Boolean = runCatching {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun launchWebSearchIntent(query: String): Boolean = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun launchShareIntent(text: String): Boolean = runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, "Share via Beauty").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun launchMessageDraftIntent(channel: String, recipient: String, body: String): Boolean = runCatching {
        val intent = if (channel.equals("WhatsApp", ignoreCase = true)) {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, body)
                `package` = "com.whatsapp"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
        true
    }.getOrElse {
        launchShareIntent("$channel draft to $recipient: $body")
    }

    fun launchDialerIntent(recipient: String): Boolean = runCatching {
        val digits = recipient.filter { it.isDigit() || it == '+' }
        val uri = if (digits.isNotBlank()) Uri.parse("tel:$digits") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun launchAppByName(appName: String): Boolean {
        val target = appName.lowercase()
        val packageMap = mapOf(
            "whatsapp" to "com.whatsapp",
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "maps" to "com.google.android.apps.maps",
            "camera" to "com.android.camera",
            "settings" to "com.android.settings"
        )
        val pkg = packageMap.entries.firstOrNull { target.contains(it.key) }?.value
        if (pkg == "com.android.settings") {
            return runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        }
        if (pkg != null) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                return runCatching {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    true
                }.getOrDefault(false)
            }
        }
        return false
    }

    fun tierLabel(action: RoutedAction): ActionTier = when (action) {
        is RoutedAction.DraftMessage -> ActionTier.TIER_2_GUIDED
        is RoutedAction.Tier3Call,
        RoutedAction.Tier3LockScreen,
        is RoutedAction.Tier3Automation -> ActionTier.TIER_3_BRIDGE
        else -> ActionTier.TIER_1_DIRECT
    }

    fun mismatchReply(language: AssistantLanguage): String = when (language) {
        AssistantLanguage.HINDI -> "मालिक की आवाज़ मेल नहीं खाई। सुरक्षा कारणों से यह कमांड ब्लॉक कर दिया गया है।"
        AssistantLanguage.HINGLISH -> "Owner voice mismatch. Security ke liye ye command block kar diya gaya hai."
        AssistantLanguage.ENGLISH -> "Owner voice mismatch. Execution blocked and logged for your security."
    }

    private fun extractSeconds(lower: String): Int {
        val minMatch = Regex("(\\d+)\\s*(min|minute|minutes|मिनट)").find(lower)
        if (minMatch != null) return (minMatch.groupValues[1].toIntOrNull() ?: 1) * 60
        val secMatch = Regex("(\\d+)\\s*(sec|second|seconds|सेकंड)").find(lower)
        if (secMatch != null) return secMatch.groupValues[1].toIntOrNull() ?: 30
        val hrMatch = Regex("(\\d+)\\s*(hr|hour|hours|घंटे)").find(lower)
        if (hrMatch != null) return (hrMatch.groupValues[1].toIntOrNull() ?: 1) * 3600
        return 60
    }

    companion object {
        fun formatDuration(seconds: Int): String {
            val m = seconds / 60
            val s = seconds % 60
            return if (m >= 60) {
                val h = m / 60
                val remM = m % 60
                "%dh %02dm %02ds".format(h, remM, s)
            } else {
                "%02d:%02d".format(m, s)
            }
        }
    }
}
