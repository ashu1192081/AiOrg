package com.example.ui.components

import com.example.data.TaskFrequency
import kotlin.math.abs

/**
 * Tasteful, light Gen Z meme copy — used sparingly for charm, never cluttering controls.
 */
object VibeCopy {
    private val dailyWins = listOf(
        "W! Daily locked in",
        "Aura +100 — ate that",
        "Consistent era unlocked",
        "Big W, no cap"
    )

    private val monthlyWins = listOf(
        "Monthly boss defeated",
        "Major W — legend moves",
        "That's main character energy"
    )

    private val onceWins = listOf(
        "Task cooked to perfection",
        "Big W! Cracked it",
        "Done & dusted, slay"
    )

    private val shieldRoasts = listOf(
        "Nice try bestie — back to the grind.",
        "Caught you trying to doomscroll.",
        "Even the WiFi is judging you right now.",
        "Not now. Future you says thank you."
    )

    private val heroLines = listOf(
        "POV: you actually locked in today.",
        "No doomscroll zone activated.",
        "Less scrolling, more main character energy."
    )

    fun pickWinMessage(frequency: TaskFrequency, count: Int, title: String): String {
        val pool = when (frequency) {
            TaskFrequency.DAILY -> dailyWins
            TaskFrequency.MONTHLY -> monthlyWins
            TaskFrequency.ONCE -> onceWins
        }
        val line = pool[abs(count + title.hashCode()) % pool.size]
        return if (frequency != TaskFrequency.ONCE && count > 0) {
            "$line (#$count)"
        } else {
            "$line • $title"
        }
    }

    fun pickShieldRoast(appName: String): String {
        return shieldRoasts[abs(appName.hashCode()) % shieldRoasts.size]
    }

    fun pickHeroLine(dayIndex: Int): String {
        return heroLines[abs(dayIndex) % heroLines.size]
    }
}
