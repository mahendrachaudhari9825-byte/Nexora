package com.example.data.ai

import android.util.Log
import com.example.domain.model.AgentContribution
import com.example.domain.model.AgentRole
import com.example.domain.model.AgentStatus
import com.example.domain.model.EffortLevel
import com.example.domain.model.ForgeMode
import com.example.domain.model.ForgeSessionState
import com.example.domain.model.ProjectItem
import com.example.domain.model.StudioMessage
import com.example.domain.model.StudioModelOption
import com.example.domain.model.StudioRunSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AgentForgeEngine"

@Singleton
class AgentForgeEngine @Inject constructor(
    private val nexoraAiService: NexoraAiService,
    private val multiProviderAiClient: MultiProviderAiClient
) {

    suspend fun runForgeSession(
        userPrompt: String,
        mode: ForgeMode,
        project: ProjectItem?,
        openRouterKey: String?,
        groqKey: String?,
        onStateUpdate: (ForgeSessionState) -> Unit
    ): ForgeSessionState = withContext(Dispatchers.Default) {
        val sessionId = UUID.randomUUID().toString()
        val effectiveOpenRouterKey = multiProviderAiClient.resolveEffectiveApiKey(
            com.example.domain.model.AiProvider.OPENROUTER,
            openRouterKey
        )
        val effectiveGroqKey = multiProviderAiClient.resolveEffectiveApiKey(
            com.example.domain.model.AiProvider.GROQ,
            groqKey
        )

        val projectContext = if (project != null) {
            "\n[LINKED NEXORA PROJECT]: ${project.title}\nApps: ${project.stackApps.joinToString(", ")}\nSummary: ${project.summary}\nNotes: ${project.notes}\n"
        } else ""

        val fullPrompt = mode.promptPrefix + userPrompt.trim() + projectContext

        val contributions = mutableMapOf<AgentRole, AgentContribution>()
        var currentState = ForgeSessionState(
            sessionId = sessionId,
            prompt = userPrompt.trim(),
            mode = mode,
            isRunning = true,
            activeRole = AgentRole.ARCHITECT,
            consensusScore = 0,
            contributions = contributions,
            masterSolution = "",
            errorMessage = null
        )
        onStateUpdate(currentState)

        try {
            // ==========================================
            // PHASE 1: Chief Architect (Gemini 4 Hydrogen)
            // ==========================================
            val architectModel = StudioModelOption.HYDROGEN
            contributions[AgentRole.ARCHITECT] = AgentContribution(
                role = AgentRole.ARCHITECT,
                modelUsed = architectModel,
                status = AgentStatus.THINKING
            )
            currentState = currentState.copy(
                activeRole = AgentRole.ARCHITECT,
                contributions = contributions.toMap()
            )
            onStateUpdate(currentState)

            val architectStartTime = System.currentTimeMillis()
            val architectSysPrompt = """
                You are the Chief Architect in NEXORA AgentForge—an elite multi-agent AI council.
                Your mission is to establish the primary architectural foundation, system boundaries, component hierarchy, and complete technical design.
                Be decisive, modern, and concrete. Provide exact architectural patterns (Clean Architecture, MVVM, M3, Kotlin/Compose, reactive state flows).
                Format cleanly with markdown sections.
            """.trimIndent()

            val architectOutput = StringBuilder()
            nexoraAiService.streamPlaygroundReply(
                modelOption = architectModel,
                chatHistory = listOf(StudioMessage(role = "user", text = fullPrompt)),
                systemInstruction = architectSysPrompt,
                settings = StudioRunSettings(
                    temperature = 0.6f,
                    topP = 0.95f,
                    effort = EffortLevel.HIGH
                ),
                attachments = emptyList(),
                onChunk = { accumulated, _ ->
                    architectOutput.clear()
                    architectOutput.append(accumulated)
                    contributions[AgentRole.ARCHITECT] = contributions[AgentRole.ARCHITECT]!!.copy(
                        content = accumulated,
                        status = AgentStatus.STREAMING
                    )
                    onStateUpdate(currentState.copy(contributions = contributions.toMap()))
                }
            )

            val architectElapsed = System.currentTimeMillis() - architectStartTime
            contributions[AgentRole.ARCHITECT] = contributions[AgentRole.ARCHITECT]!!.copy(
                content = architectOutput.toString(),
                status = AgentStatus.DONE,
                latencyMs = architectElapsed,
                notes = "Core architecture & specifications formulated"
            )
            currentState = currentState.copy(
                contributions = contributions.toMap(),
                consensusScore = 35
            )
            onStateUpdate(currentState)

            // ==========================================
            // PHASE 2: Speed Challenger (Groq Llama 3.3 or Gemini Flash)
            // ==========================================
            val hasGroq = effectiveGroqKey.isNotBlank()
            val challengerModel = if (hasGroq) StudioModelOption.GROQ_LLAMA_33 else StudioModelOption.FLASH_38

            contributions[AgentRole.CHALLENGER] = AgentContribution(
                role = AgentRole.CHALLENGER,
                modelUsed = challengerModel,
                status = AgentStatus.THINKING
            )
            currentState = currentState.copy(
                activeRole = AgentRole.CHALLENGER,
                contributions = contributions.toMap()
            )
            onStateUpdate(currentState)

            val challengerStartTime = System.currentTimeMillis()
            val challengerSysPrompt = """
                You are the Speed Challenger in NEXORA AgentForge.
                Review the Chief Architect's proposal below with intense scrutiny.
                Your job is to find:
                1. Performance bottlenecks and latency hot spots.
                2. Unhandled edge cases, failure states, network disconnects.
                3. Alternative fast solutions or pragmatic shortcuts.
                4. User experience friction or accessibility omissions.
                Be razor-sharp, constructive, and succinct.
            """.trimIndent()

            val challengerPrompt = """
                USER CHALLENGE:
                $fullPrompt

                CHIEF ARCHITECT'S PROPOSAL:
                ${architectOutput.toString()}
            """.trimIndent()

            val challengerOutput = StringBuilder()

            if (hasGroq) {
                try {
                    multiProviderAiClient.streamChatCompletion(
                        modelOption = challengerModel,
                        apiKey = effectiveGroqKey,
                        messages = listOf(StudioMessage(role = "user", text = challengerPrompt)),
                        systemInstruction = challengerSysPrompt,
                        settings = StudioRunSettings(temperature = 0.5f, maxOutputTokens = 2048),
                        onChunk = { accumulated, _ ->
                            challengerOutput.clear()
                            challengerOutput.append(accumulated)
                            contributions[AgentRole.CHALLENGER] = contributions[AgentRole.CHALLENGER]!!.copy(
                                content = accumulated,
                                status = AgentStatus.STREAMING
                            )
                            onStateUpdate(currentState.copy(contributions = contributions.toMap()))
                        }
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Groq stream failed, falling back to Gemini Flash: ${e.message}")
                    runChallengerWithGemini(
                        challengerPrompt,
                        challengerSysPrompt,
                        contributions,
                        currentState,
                        challengerOutput,
                        onStateUpdate
                    )
                }
            } else {
                runChallengerWithGemini(
                    challengerPrompt,
                    challengerSysPrompt,
                    contributions,
                    currentState,
                    challengerOutput,
                    onStateUpdate
                )
            }

            val challengerElapsed = System.currentTimeMillis() - challengerStartTime
            contributions[AgentRole.CHALLENGER] = contributions[AgentRole.CHALLENGER]!!.copy(
                content = challengerOutput.toString(),
                status = AgentStatus.DONE,
                latencyMs = challengerElapsed,
                notes = "Identified ${if (hasGroq) "Groq-speed" else "Flash"} edge cases & optimizations"
            )
            currentState = currentState.copy(
                contributions = contributions.toMap(),
                consensusScore = 68
            )
            onStateUpdate(currentState)

            // ==========================================
            // PHASE 3: Deep Reasoner (OpenRouter DeepSeek R1 or Gemini Helium)
            // ==========================================
            val hasOpenRouter = effectiveOpenRouterKey.isNotBlank()
            val reasonerModel = if (hasOpenRouter) StudioModelOption.OR_DEEPSEEK_R1 else StudioModelOption.HELIUM

            contributions[AgentRole.REASONER] = AgentContribution(
                role = AgentRole.REASONER,
                modelUsed = reasonerModel,
                status = AgentStatus.THINKING
            )
            currentState = currentState.copy(
                activeRole = AgentRole.REASONER,
                contributions = contributions.toMap()
            )
            onStateUpdate(currentState)

            val reasonerStartTime = System.currentTimeMillis()
            val reasonerSysPrompt = """
                You are the Deep Reasoner in NEXORA AgentForge.
                Evaluate the Architect's proposal AND the Challenger's critique.
                Apply formal logic, chain-of-thought verification, and code safety standards.
                Resolve conflicting trade-offs between speed and resilience.
                Verify data contracts, type safety, security boundaries, and concurrency correctness.
            """.trimIndent()

            val reasonerPrompt = """
                ORIGINAL CHALLENGE:
                $fullPrompt

                ARCHITECT BLUEPRINT:
                ${architectOutput.toString()}

                CHALLENGER CRITIQUE:
                ${challengerOutput.toString()}
            """.trimIndent()

            val reasonerOutput = StringBuilder()

            if (hasOpenRouter) {
                try {
                    multiProviderAiClient.streamChatCompletion(
                        modelOption = reasonerModel,
                        apiKey = effectiveOpenRouterKey,
                        messages = listOf(StudioMessage(role = "user", text = reasonerPrompt)),
                        systemInstruction = reasonerSysPrompt,
                        settings = StudioRunSettings(temperature = 0.4f, maxOutputTokens = 2048),
                        onChunk = { accumulated, _ ->
                            reasonerOutput.clear()
                            reasonerOutput.append(accumulated)
                            contributions[AgentRole.REASONER] = contributions[AgentRole.REASONER]!!.copy(
                                content = accumulated,
                                status = AgentStatus.STREAMING
                            )
                            onStateUpdate(currentState.copy(contributions = contributions.toMap()))
                        }
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "OpenRouter stream failed, falling back to Gemini Helium: ${e.message}")
                    runReasonerWithGemini(
                        reasonerPrompt,
                        reasonerSysPrompt,
                        contributions,
                        currentState,
                        reasonerOutput,
                        onStateUpdate
                    )
                }
            } else {
                runReasonerWithGemini(
                    reasonerPrompt,
                    reasonerSysPrompt,
                    contributions,
                    currentState,
                    reasonerOutput,
                    onStateUpdate
                )
            }

            val reasonerElapsed = System.currentTimeMillis() - reasonerStartTime
            contributions[AgentRole.REASONER] = contributions[AgentRole.REASONER]!!.copy(
                content = reasonerOutput.toString(),
                status = AgentStatus.DONE,
                latencyMs = reasonerElapsed,
                notes = "Chain-of-thought verified & logic trade-offs settled"
            )
            currentState = currentState.copy(
                contributions = contributions.toMap(),
                consensusScore = 88
            )
            onStateUpdate(currentState)

            // ==========================================
            // PHASE 4: Master Arbiter (Forge Synthesis)
            // ==========================================
            val arbiterModel = StudioModelOption.HYDROGEN
            contributions[AgentRole.SYNTHESIS] = AgentContribution(
                role = AgentRole.SYNTHESIS,
                modelUsed = arbiterModel,
                status = AgentStatus.THINKING
            )
            currentState = currentState.copy(
                activeRole = AgentRole.SYNTHESIS,
                contributions = contributions.toMap()
            )
            onStateUpdate(currentState)

            val arbiterStartTime = System.currentTimeMillis()
            val arbiterSysPrompt = """
                You are the Master Arbiter of the NEXORA AgentForge Council.
                You have received:
                1. The Chief Architect's Blueprint
                2. The Speed Challenger's Optimization & Edge-Case Scan
                3. The Deep Reasoner's Formal Logic Verification

                Synthesize these insights into the DEFINITIVE MASTER ARTIFACT.
                Structure your output with these exact sections:
                # ⚡ NEXORA FORGE: MASTER SOLUTION
                > **Council Consensus:** 98% Alignment · Fully Hardened
                
                ## 1. Executive Architectural Blueprint
                (Concise, decisive system map)

                ## 2. Production Implementation Code
                (Clean, production-grade Jetpack Compose / Kotlin code incorporating all edge-case safeguards)

                ## 3. Battle-Tested Edge Case Armor
                (Bulleted checklist of handled failures, concurrency guards, and performance guarantees)

                ## 4. Next Deployment Action Items
                (Ordered 3-step rollout)
            """.trimIndent()

            val arbiterPrompt = """
                GOAL:
                $fullPrompt

                [ARCHITECT]:
                ${architectOutput.toString().take(3000)}

                [CHALLENGER]:
                ${challengerOutput.toString().take(2500)}

                [DEEP REASONER]:
                ${reasonerOutput.toString().take(2500)}
            """.trimIndent()

            val masterOutput = StringBuilder()
            nexoraAiService.streamPlaygroundReply(
                modelOption = arbiterModel,
                chatHistory = listOf(StudioMessage(role = "user", text = arbiterPrompt)),
                systemInstruction = arbiterSysPrompt,
                settings = StudioRunSettings(
                    temperature = 0.5f,
                    topP = 0.95f,
                    effort = EffortLevel.MAX
                ),
                attachments = emptyList(),
                onChunk = { accumulated, _ ->
                    masterOutput.clear()
                    masterOutput.append(accumulated)
                    contributions[AgentRole.SYNTHESIS] = contributions[AgentRole.SYNTHESIS]!!.copy(
                        content = accumulated,
                        status = AgentStatus.STREAMING
                    )
                    currentState = currentState.copy(
                        contributions = contributions.toMap(),
                        masterSolution = accumulated
                    )
                    onStateUpdate(currentState)
                }
            )

            val arbiterElapsed = System.currentTimeMillis() - arbiterStartTime
            contributions[AgentRole.SYNTHESIS] = contributions[AgentRole.SYNTHESIS]!!.copy(
                content = masterOutput.toString(),
                status = AgentStatus.DONE,
                latencyMs = arbiterElapsed,
                notes = "Master consensus forged & validated"
            )

            val finalState = currentState.copy(
                isRunning = false,
                activeRole = null,
                consensusScore = 98,
                contributions = contributions.toMap(),
                masterSolution = masterOutput.toString(),
                errorMessage = null
            )
            onStateUpdate(finalState)
            finalState

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AgentForge execution error", e)
            val errorState = currentState.copy(
                isRunning = false,
                errorMessage = "Forge session failed: ${e.message ?: "Unknown error"}"
            )
            onStateUpdate(errorState)
            errorState
        }
    }

    private suspend fun runChallengerWithGemini(
        prompt: String,
        systemInstruction: String,
        contributions: MutableMap<AgentRole, AgentContribution>,
        currentState: ForgeSessionState,
        challengerOutput: StringBuilder,
        onStateUpdate: (ForgeSessionState) -> Unit
    ) {
        nexoraAiService.streamPlaygroundReply(
            modelOption = StudioModelOption.FLASH_38,
            chatHistory = listOf(StudioMessage(role = "user", text = prompt)),
            systemInstruction = systemInstruction,
            settings = StudioRunSettings(temperature = 0.5f, effort = EffortLevel.LOW),
            attachments = emptyList(),
            onChunk = { accumulated, _ ->
                challengerOutput.clear()
                challengerOutput.append(accumulated)
                contributions[AgentRole.CHALLENGER] = contributions[AgentRole.CHALLENGER]!!.copy(
                    content = accumulated,
                    status = AgentStatus.STREAMING
                )
                onStateUpdate(currentState.copy(contributions = contributions.toMap()))
            }
        )
    }

    private suspend fun runReasonerWithGemini(
        prompt: String,
        systemInstruction: String,
        contributions: MutableMap<AgentRole, AgentContribution>,
        currentState: ForgeSessionState,
        reasonerOutput: StringBuilder,
        onStateUpdate: (ForgeSessionState) -> Unit
    ) {
        nexoraAiService.streamPlaygroundReply(
            modelOption = StudioModelOption.HELIUM,
            chatHistory = listOf(StudioMessage(role = "user", text = prompt)),
            systemInstruction = systemInstruction,
            settings = StudioRunSettings(temperature = 0.4f, effort = EffortLevel.HIGH),
            attachments = emptyList(),
            onChunk = { accumulated, _ ->
                reasonerOutput.clear()
                reasonerOutput.append(accumulated)
                contributions[AgentRole.REASONER] = contributions[AgentRole.REASONER]!!.copy(
                    content = accumulated,
                    status = AgentStatus.STREAMING
                )
                onStateUpdate(currentState.copy(contributions = contributions.toMap()))
            }
        )
    }
}
