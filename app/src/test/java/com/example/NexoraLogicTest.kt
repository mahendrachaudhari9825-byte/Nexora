package com.example

import com.example.data.ai.StudioAiConfig
import com.example.domain.entitlement.EntitlementManager
import com.example.domain.model.AccentKey
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.domain.model.DailyTask
import com.example.domain.model.DecisionEntry
import com.example.domain.model.EffortLevel
import com.example.domain.model.FocusTimerState
import com.example.domain.model.GroundingSource
import com.example.domain.model.ProjectItem
import com.example.domain.model.SolveSource
import com.example.domain.model.StudioMessage
import com.example.domain.model.StudioModelOption
import com.example.domain.model.TimelineEventType
import com.example.domain.plugins.PluginCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NexoraLogicTest {

    @Test
    fun contrastRatio_blackOnWhiteIs21() {
        val ratio = PluginCatalog.contrastRatio(0x000000, 0xFFFFFF)
        assertEquals(21.0, ratio, 0.05)
        assertEquals("AAA", PluginCatalog.wcagBadge(ratio))
    }

    @Test
    fun contrastRatio_identicalColorsIs1() {
        val ratio = PluginCatalog.contrastRatio(0x8B7CFF, 0x8B7CFF)
        assertEquals(1.0, ratio, 0.001)
        assertEquals("Low", PluginCatalog.wcagBadge(ratio))
    }

    @Test
    fun contrastRatio_inkOnAmberPassesAAA() {
        val ratio = PluginCatalog.contrastRatio(0x14121A, 0xFFC24D)
        assertTrue("Expected high contrast ink on amber, got $ratio", ratio >= 7.0)
        assertEquals("AAA", PluginCatalog.wcagBadge(ratio))
    }

    @Test
    fun composeColorKotlin_formatsHexAndSanitizesName() {
        assertEquals("val BrandViolet = Color(0xFF8B7CFF)", PluginCatalog.composeColorKotlin("Brand Violet!", 0x8B7CFF))
        assertEquals("val TokenColor = Color(0xFF00000A)", PluginCatalog.composeColorKotlin("!!!", 0x00000A))
    }

    @Test
    fun builtInPluginsAndTemplates_areCompleteAndUnique() {
        assertEquals(5, PluginCatalog.builtInPlugins.size)
        assertEquals(5, PluginCatalog.builtInPlugins.map { it.id }.toSet().size)

        assertEquals(6, PluginCatalog.workflowTemplates.size)
        assertEquals(6, PluginCatalog.workflowTemplates.map { it.id }.toSet().size)
        PluginCatalog.workflowTemplates.forEach { tpl ->
            assertTrue("Template ${tpl.id} must have stack apps", tpl.stackApps.isNotEmpty())
            assertEquals("Template ${tpl.id} should seed 3 starter tasks", 3, tpl.starterTasks.size)
            assertTrue("Template ${tpl.id} must have notes", tpl.notes.isNotBlank())
        }
    }

    @Test
    fun markdownExporters_produceStructuredMarkdown() {
        val project = ProjectItem(
            id = "p1",
            title = "Brand Film",
            initials = "BF",
            accentKey = AccentKey.VIOLET.name,
            progress = 75L,
            summary = "Hero launch video",
            stackApps = listOf("Figma", "Premiere"),
            notes = "Keep hook sharp"
        )
        val task = DailyTask(id = "t1", title = "Export v2", completed = true)
        val decision = DecisionEntry(
            id = "d1",
            title = "Use Space Grotesk",
            decisionMade = "Space Grotesk display font",
            rationale = "Bold neo-brutalist voice",
            alternatives = "Roboto",
            aiSummary = "Strong legibility."
        )
        val asset = AssetItem(id = "a1", title = "Palette", category = AssetCategory.CODE.name, content = "val x = 1")

        val projMd = PluginCatalog.exportProjectMarkdown(project)
        assertTrue(projMd.contains("# Brand Film (BF)"))
        assertTrue(projMd.contains("Progress: 75%"))
        assertTrue(projMd.contains("Figma, Premiere"))

        val decMd = PluginCatalog.exportDecisionMarkdown(decision)
        assertTrue(decMd.contains("# Decision: Use Space Grotesk"))
        assertTrue(decMd.contains("Strong legibility."))

        val wsMd = PluginCatalog.exportWorkspaceMarkdown(listOf(project), listOf(task), listOf(decision), listOf(asset))
        assertTrue(wsMd.contains("# NEXORA Workspace Digest"))
        assertTrue(wsMd.contains("Tasks done: 1/1"))
        assertTrue(wsMd.contains("- [x] Export v2"))
        assertTrue(wsMd.contains("- [CODE] Palette"))
    }

    @Test
    fun focusTimerState_formatsAndTracksProgress() {
        val idle = FocusTimerState(totalSeconds = 1500, remainingSeconds = 1500, isRunning = false)
        assertEquals("25:00", idle.formattedTime())
        assertEquals(0f, idle.progress, 0.001f)
        assertFalse(idle.isActiveOrPaused)

        val running = idle.copy(remainingSeconds = 750, isRunning = true)
        assertEquals("12:30", running.formattedTime())
        assertEquals(0.5f, running.progress, 0.001f)
        assertTrue(running.isActiveOrPaused)

        val paused = running.copy(isRunning = false)
        assertTrue(paused.isActiveOrPaused)
    }

    @Test
    fun enumFromRaw_fallsBackSafely() {
        assertEquals(AccentKey.VIOLET, AccentKey.fromRaw("UNKNOWN"))
        assertEquals(AccentKey.CORAL, AccentKey.fromRaw("CORAL"))
        assertEquals(AssetCategory.STACK, AssetCategory.fromRaw(null))
        assertEquals(AssetCategory.SPEC, AssetCategory.fromRaw("SPEC"))
        assertEquals(SolveSource.STUCK_SOLVER, SolveSource.fromRaw("MISSING"))
        assertEquals(TimelineEventType.PROJECT, TimelineEventType.fromRaw("NOPE"))
    }

    @Test
    fun entitlementManager_grantsAllAccess() {
        val manager = EntitlementManager()
        assertEquals("ALL ACCESS", manager.badgeLabel())
        assertEquals(com.example.domain.entitlement.EntitlementState.AllAccess, manager.state.value)
        com.example.domain.entitlement.NexoraFeature.entries.forEach { feature ->
            assertTrue("Expected $feature unlocked", manager.isFeatureUnlocked(feature))
        }
    }

    @Test
    fun studioModels_areDistinctAndMultiProvider() {
        val models = StudioModelOption.entries
        assertEquals(27, models.size)
        assertEquals(27, models.map { it.modelId }.toSet().size)
        assertEquals(StudioModelOption.HYDROGEN, StudioModelOption.fromId("gemini-4-hydrogen"))
        assertEquals(StudioModelOption.HELIUM, StudioModelOption.fromId("gemini-helium"))
        assertEquals(StudioModelOption.FLASH_38, StudioModelOption.fromId("gemini-3.8-flash"))
        assertEquals(StudioModelOption.FLASH_LITE, StudioModelOption.fromId("gemini-3.5-flash-lite"))
        assertEquals(StudioModelOption.OPENROUTER_FREE, StudioModelOption.fromId("openrouter/free"))
        assertEquals(StudioModelOption.OR_LLAMA_33, StudioModelOption.fromId("meta-llama/llama-3.3-70b-instruct:free"))
        assertEquals(StudioModelOption.OR_DEEPSEEK_R1, StudioModelOption.fromId("deepseek/deepseek-r1:free"))
        assertEquals(StudioModelOption.GROQ_LLAMA_33, StudioModelOption.fromId("llama-3.3-70b-versatile"))
        assertEquals(StudioModelOption.GROQ_DEEPSEEK_R1, StudioModelOption.fromId("deepseek-r1-distill-llama-70b"))
        assertEquals(StudioModelOption.HYDROGEN, StudioModelOption.fromId("unknown-model"))

        val providers = models.map { it.provider }.toSet()
        assertEquals(12, providers.size)
        assertEquals(com.example.domain.model.AiProvider.entries.toSet(), providers)

        val externalProviders = providers.filter { it.requiresKey }
        assertEquals(11, externalProviders.size)
        externalProviders.forEach { provider ->
            assertTrue("${provider.name} endpoint must use HTTPS", provider.defaultEndpoint.startsWith("https://"))
            assertTrue("${provider.name} envKeyName must not be blank", provider.envKeyName.isNotBlank())
            assertTrue("${provider.name} keyPortalUrl must use HTTPS", provider.keyPortalUrl.startsWith("https://"))
        }
    }

    @Test
    fun agentForge_rolesAndModesAreConfigured() {
        assertEquals(4, com.example.domain.model.AgentRole.entries.size)
        assertEquals(5, com.example.domain.model.ForgeMode.entries.size)

        val roles = com.example.domain.model.AgentRole.entries
        assertTrue(roles.any { it == com.example.domain.model.AgentRole.ARCHITECT })
        assertTrue(roles.any { it == com.example.domain.model.AgentRole.CHALLENGER })
        assertTrue(roles.any { it == com.example.domain.model.AgentRole.REASONER })
        assertTrue(roles.any { it == com.example.domain.model.AgentRole.SYNTHESIS })
    }

    @Test
    fun thinkingLevelName_neverSendsMinimalToUnsupportedModels() {
        EffortLevel.entries.forEach { effort ->
            assertNotEquals("MINIMAL", StudioAiConfig.thinkingLevelName(StudioModelOption.HYDROGEN, effort))
            assertNotEquals("MINIMAL", StudioAiConfig.thinkingLevelName(StudioModelOption.FLASH_38, effort))
        }
        assertEquals("LOW", StudioAiConfig.thinkingLevelName(StudioModelOption.HYDROGEN, EffortLevel.LOW))
        assertEquals("MEDIUM", StudioAiConfig.thinkingLevelName(StudioModelOption.HYDROGEN, EffortLevel.HIGH))
        assertEquals("HIGH", StudioAiConfig.thinkingLevelName(StudioModelOption.HYDROGEN, EffortLevel.MAX))
        assertEquals("MINIMAL", StudioAiConfig.thinkingLevelName(StudioModelOption.FLASH_LITE, EffortLevel.LOW))
        assertEquals("HIGH", StudioAiConfig.thinkingLevelName(StudioModelOption.HELIUM, EffortLevel.MAX))
    }

    @Test
    fun studioMessages_exportMarkdownIncludesThoughtsAndSources() {
        val messages = listOf(
            StudioMessage(
                id = "u1",
                role = "user",
                text = "Compare Compose vs XML",
                attachmentLabels = listOf("Image: mockup.png")
            ),
            StudioMessage(
                id = "m1",
                role = "model",
                text = "Compose is declarative and concise.",
                thoughtSummary = "Evaluated state hoisting and tooling.",
                modelId = StudioModelOption.HELIUM.modelId,
                effortKey = EffortLevel.MAX.name,
                groundingSources = listOf(
                    GroundingSource(title = "Android Docs", url = "https://developer.android.com/compose", domain = "developer.android.com")
                )
            )
        )
        val md = StudioAiConfig.exportSessionMarkdown("Compose Review", "App Redesign", messages)
        assertTrue(md.contains("# Compose Review"))
        assertTrue(md.contains("**Project:** App Redesign"))
        assertTrue(md.contains("Image: mockup.png"))
        assertTrue(md.contains("Gemini Helium (MAX)"))
        assertTrue(md.contains("Evaluated state hoisting and tooling."))
        assertTrue(md.contains("https://developer.android.com/compose"))
    }

    @Test
    fun guestSandbox_seedsAreValidAndPopulated() {
        val projects = com.example.data.repository.NexoraRepository.seedGuestProjects()
        assertEquals(3, projects.size)
        assertTrue(projects.all { it.id.isNotBlank() && it.title.isNotBlank() })

        val tasks = com.example.data.repository.NexoraRepository.seedGuestTasks()
        assertEquals(3, tasks.size)
        assertTrue(tasks.all { it.id.isNotBlank() && it.title.isNotBlank() })

        val drafts = com.example.data.repository.NexoraRepository.seedGuestDrafts()
        assertEquals(1, drafts.size)
        assertTrue(drafts.first().title.isNotBlank())

        val assets = com.example.data.repository.NexoraRepository.seedGuestAssets()
        assertEquals(2, assets.size)

        val decisions = com.example.data.repository.NexoraRepository.seedGuestDecisions()
        assertEquals(1, decisions.size)

        val timeline = com.example.data.repository.NexoraRepository.seedGuestTimeline()
        assertEquals(2, timeline.size)
    }

    @Test
    fun creatorVibe_cyclesAndHasSemitones() {
        val vibes = com.example.ui.components.CreatorVibe.entries
        assertEquals(5, vibes.size)
        assertEquals(5, vibes.map { it.semitone }.toSet().size)

        val first = com.example.ui.components.CreatorVibe.HYPER_FOCUS
        val second = first.next()
        assertEquals(com.example.ui.components.CreatorVibe.ZEN_FLOW, second)
        val looped = vibes.last().next()
        assertEquals(first, looped)
    }

    @Test
    fun nexoraTabs_matchFiveWorkbenchDestinations() {
        val tabs = com.example.ui.viewmodel.NexoraTab.entries
        assertEquals(
            listOf("LAB", "CRAFT", "FORGE", "HUB", "ME"),
            tabs.map { it.name }
        )
    }

    @Test
    fun workshopDiffAndFormatter_behaveAccurately() {
        val diff = com.example.data.workshop.AndroidWorkspaceManager.computeSimpleDiff(
            "val a = 1\nval b = 2",
            "val a = 1\nval b = 3\nval c = 4"
        )
        assertTrue(diff.contains(" " to "val a = 1"))
        assertTrue(diff.contains("-" to "val b = 2"))
        assertTrue(diff.contains("+" to "val b = 3"))
        assertTrue(diff.contains("+" to "val c = 4"))

        val formatted = com.example.data.workshop.AndroidWorkspaceManager.formatCodeBasic(
            "fun hello() {\nval x = 1\nif (x > 0) {\nprintln(x)\n}\n}"
        )
        assertTrue(formatted.contains("    val x = 1"))
        assertTrue(formatted.contains("        println(x)"))
    }

    @Test
    fun workshopValidators_enforceCleanInputs() {
        assertEquals(null, com.example.data.workshop.AndroidWorkspaceManager.validateProjectName("PulseNotes"))
        assertEquals(null, com.example.data.workshop.AndroidWorkspaceManager.validateProjectName("Pulse Notes 2"))
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validateProjectName(" ") != null)
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validateProjectName("A") != null)

        assertEquals(null, com.example.data.workshop.AndroidWorkspaceManager.validatePackageName("com.example.pulsenotes"))
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validatePackageName("com..bad") != null)
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validatePackageName("Com.Bad") != null)
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validatePackageName("single") != null)
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validatePackageName("com.1bad.app") != null)

        assertEquals(null, com.example.data.workshop.AndroidWorkspaceManager.validateDependencyCoordinate("com.squareup.retrofit2:retrofit:2.11.0"))
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validateDependencyCoordinate("bad coordinate") != null)
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.validateDependencyCoordinate("onlygroup") != null)
    }

    @Test
    fun workshopStaticChecks_ignoreBracesInStringsAndMultilineSelfClosingXml() {
        val ktSample = """
            fun demo() {
                val msg = "open brace { inside string ("
                // trailing comment with unmatched } )
                println(msg)
            }
        """.trimIndent()
        val stripped = com.example.data.workshop.AndroidWorkspaceManager.stripCommentsAndStrings(ktSample)
        assertEquals(stripped.count { it == '{' }, stripped.count { it == '}' })
        assertEquals(stripped.count { it == '(' }, stripped.count { it == ')' })

        val validManifest = """
            <?xml version="1.0" encoding="utf-8"?>
            <!-- sample comment with <fake> tag -->
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-permission
                    android:name="android.permission.INTERNET" />
                <application android:label="@string/app_name">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true" />
                </application>
            </manifest>
        """.trimIndent()
        assertEquals(null, com.example.data.workshop.AndroidWorkspaceManager.checkXmlTagBalance(validManifest))

        val brokenXml = "<manifest><application></manifest>"
        assertTrue(com.example.data.workshop.AndroidWorkspaceManager.checkXmlTagBalance(brokenXml) != null)
    }
}
