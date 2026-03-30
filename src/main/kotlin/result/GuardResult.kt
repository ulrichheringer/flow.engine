package dev.heringer.result

sealed interface GuardResult {
    data object Allowed : GuardResult
    data class Rejected(val reason: String) : GuardResult
}