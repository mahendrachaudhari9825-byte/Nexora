package com.example.domain.entitlement

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class NexoraFeature {
    HANDOFF_BRIDGE,
    DECISION_LOG,
    SMART_STACKS,
    STUCK_SOLVER,
    AUTO_DRAFT,
    UNLIMITED_PROJECTS
}

sealed interface EntitlementState {
    /** Every feature is unlocked without subscription or time limit. */
    data object AllAccess : EntitlementState
}

/**
 * Clean abstraction for future subscription/tier gating without timers or locks today.
 */
@Singleton
class EntitlementManager @Inject constructor() {
    private val _state = MutableStateFlow<EntitlementState>(EntitlementState.AllAccess)
    val state: StateFlow<EntitlementState> = _state.asStateFlow()

    fun isFeatureUnlocked(@Suppress("UNUSED_PARAMETER") feature: NexoraFeature): Boolean = true

    fun badgeLabel(): String = "ALL ACCESS"
}
