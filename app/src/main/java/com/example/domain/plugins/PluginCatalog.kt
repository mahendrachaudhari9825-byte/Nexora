package com.example.domain.plugins

import com.example.domain.model.AccentKey
import com.example.domain.model.AssetItem
import com.example.domain.model.DailyTask
import com.example.domain.model.DecisionEntry
import com.example.domain.model.NexoraPluginId
import com.example.domain.model.PluginInfo
import com.example.domain.model.ProjectItem
import com.example.domain.model.WorkflowTemplate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object PluginCatalog {

    val builtInPlugins: List<PluginInfo> = listOf(
        PluginInfo(
            id = NexoraPluginId.FOCUS_TIMER,
            title = "Focus Timer",
            tagline = "Pomodoro countdown with completion chime & timeline log",
            badge = "FLOW",
            accent = AccentKey.CORAL
        ),
        PluginInfo(
            id = NexoraPluginId.VOICE_CAPTURE,
            title = "Voice Capture",
            tagline = "Dictate ideas straight into Command Bar, Tasks or Stuck Solver",
            badge = "VOICE",
            accent = AccentKey.SKY
        ),
        PluginInfo(
            id = NexoraPluginId.TEMPLATE_VAULT,
            title = "Template Vault",
            tagline = "6 one-tap project stacks that seed tasks & auto-drafts",
            badge = "RECIPES",
            accent = AccentKey.VIOLET
        ),
        PluginInfo(
            id = NexoraPluginId.COLOR_TOKEN_LAB,
            title = "Color Token Lab",
            tagline = "WCAG 2.1 contrast checker & Compose Color() exporter",
            badge = "TOKENS",
            accent = AccentKey.AMBER
        ),
        PluginInfo(
            id = NexoraPluginId.EXPORT_HUB,
            title = "Export & Share Hub",
            tagline = "Send Markdown digests, specs & briefs via Android Share",
            badge = "SHARE",
            accent = AccentKey.MINT
        )
    )

    val workflowTemplates: List<WorkflowTemplate> = listOf(
        WorkflowTemplate(
            id = "youtube_edit",
            title = "YouTube Edit",
            summary = "End-to-end cut, sound design, thumbnail & upload stack.",
            accent = AccentKey.CORAL,
            stackApps = listOf("Premiere Pro", "After Effects", "Figma", "Descript"),
            starterTasks = listOf(
                "Lock A-roll rough cut",
                "Design high-contrast thumbnail",
                "Export captions & upload draft"
            ),
            notes = "Keep hook under 8 seconds. Check audio LUFS at -14."
        ),
        WorkflowTemplate(
            id = "compose_launch",
            title = "Compose Launch",
            summary = "Android app ship sprint from polish to release bundle.",
            accent = AccentKey.VIOLET,
            stackApps = listOf("Android Studio", "Figma", "GitHub", "Play Console"),
            starterTasks = listOf(
                "Verify dark & light lamp theme",
                "Run unit tests & release check",
                "Prepare store screenshots & notes"
            ),
            notes = "Confirm App Check and Firestore rules before shipping."
        ),
        WorkflowTemplate(
            id = "brand_kit",
            title = "Brand Identity",
            summary = "Visual system, typography pairing, palette tokens & handoff.",
            accent = AccentKey.AMBER,
            stackApps = listOf("Figma", "Illustrator", "Coolors", "Notion"),
            starterTasks = listOf(
                "Finalize display & body font pair",
                "Check WCAG contrast on CTA tokens",
                "Export adaptive logo kit"
            ),
            notes = "Use 3.dp ink borders and hard offset shadows consistently."
        ),
        WorkflowTemplate(
            id = "bug_triage",
            title = "Bug Triage Sprint",
            summary = "Fast isolate, reproduce, fix & regression-test pipeline.",
            accent = AccentKey.SKY,
            stackApps = listOf("GitHub", "Android Studio", "Firebase", "Linear"),
            starterTasks = listOf(
                "Reproduce top crash path",
                "Patch root cause with test",
                "Log fix decision & close issue"
            ),
            notes = "Never swallow CancellationException or mute real API errors."
        ),
        WorkflowTemplate(
            id = "client_deck",
            title = "Client Proposal",
            summary = "Sharp scope, milestones, timeline & pricing pitch deck.",
            accent = AccentKey.MINT,
            stackApps = listOf("Figma", "Slides", "Notion", "Stripe"),
            starterTasks = listOf(
                "Draft 3-bullet problem framing",
                "Outline deliverable milestones",
                "Send PDF link & follow-up"
            ),
            notes = "Keep slides scannable: one headline + one proof visual."
        ),
        WorkflowTemplate(
            id = "weekly_retro",
            title = "Weekly Retro",
            summary = "Capture wins, blockers killed, and next week's Top 3.",
            accent = AccentKey.VIOLET,
            stackApps = listOf("NEXORA", "Notion", "Calendar", "Slack"),
            starterTasks = listOf(
                "Archive completed Top 3 items",
                "Log one key trade-off decision",
                "Pick Monday's first momentum step"
            ),
            notes = "Celebrate shipped work before planning the next cycle."
        )
    )

    // --- Real WCAG 2.1 Contrast Math ---
    fun relativeLuminance(rgbInt: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = (rgbInt shr 16) and 0xFF
        val g = (rgbInt shr 8) and 0xFF
        val b = rgbInt and 0xFF
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun contrastRatio(fgRgb: Int, bgRgb: Int): Double {
        val l1 = relativeLuminance(fgRgb)
        val l2 = relativeLuminance(bgRgb)
        val light = max(l1, l2)
        val dark = min(l1, l2)
        return (light + 0.05) / (dark + 0.05)
    }

    fun wcagBadge(ratio: Double): String = when {
        ratio >= 7.0 -> "AAA"
        ratio >= 4.5 -> "AA"
        ratio >= 3.0 -> "AA Large"
        else -> "Low"
    }

    fun composeColorKotlin(name: String, rgbInt: Int): String {
        val hex = "%06X".format(rgbInt and 0xFFFFFF)
        val cleanName = name.filter { it.isLetterOrDigit() }.ifBlank { "TokenColor" }
        return "val $cleanName = Color(0xFF$hex)"
    }

    // --- Real Markdown Exporters ---
    fun exportProjectMarkdown(project: ProjectItem): String = buildString {
        appendLine("# ${project.title} (${project.initials})")
        appendLine("- Progress: ${project.progress}%")
        appendLine("- Accent: ${project.accentKey}")
        if (project.stackApps.isNotEmpty()) {
            appendLine("- Stack: ${project.stackApps.joinToString(", ")}")
        }
        if (project.summary.isNotBlank()) {
            appendLine()
            appendLine("## Summary")
            appendLine(project.summary)
        }
        if (project.notes.isNotBlank()) {
            appendLine()
            appendLine("## Working Notes")
            appendLine(project.notes)
        }
    }.trim()

    fun exportWorkspaceMarkdown(
        projects: List<ProjectItem>,
        tasks: List<DailyTask>,
        decisions: List<DecisionEntry>,
        assets: List<AssetItem>
    ): String = buildString {
        appendLine("# NEXORA Workspace Digest")
        appendLine("Projects: ${projects.size} | Tasks done: ${tasks.count { it.completed }}/${tasks.size} | Decisions: ${decisions.size} | Assets: ${assets.size}")
        appendLine()
        if (tasks.isNotEmpty()) {
            appendLine("## Daily Top 3")
            tasks.forEach { task ->
                val mark = if (task.completed) "x" else " "
                appendLine("- [$mark] ${task.title}")
            }
            appendLine()
        }
        if (projects.isNotEmpty()) {
            appendLine("## Projects")
            projects.forEach { p ->
                appendLine("- **${p.title}** (${p.progress}%) — ${p.stackApps.joinToString(", ").ifBlank { "No apps" }}")
            }
            appendLine()
        }
        if (decisions.isNotEmpty()) {
            appendLine("## Decisions Logged")
            decisions.forEach { d ->
                appendLine("- **${d.title}**: ${d.decisionMade} *(Why: ${d.rationale})*")
            }
            appendLine()
        }
        if (assets.isNotEmpty()) {
            appendLine("## Assets")
            assets.take(20).forEach { a ->
                appendLine("- [${a.category}] ${a.title}")
            }
        }
    }.trim()

    fun exportDecisionMarkdown(decision: DecisionEntry): String = buildString {
        appendLine("# Decision: ${decision.title}")
        appendLine("**Chosen:** ${decision.decisionMade}")
        appendLine("**Why:** ${decision.rationale}")
        if (decision.alternatives.isNotBlank()) {
            appendLine("**Alternatives:** ${decision.alternatives}")
        }
        if (!decision.aiSummary.isNullOrBlank()) {
            appendLine()
            appendLine("**AI Trade-off Check:** ${decision.aiSummary}")
        }
    }.trim()
}
