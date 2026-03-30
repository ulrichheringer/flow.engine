package dev.heringer.guard

import dev.heringer.core.workflow.WorkflowContext
import dev.heringer.result.GuardResult

interface Guard<S : Enum<S>, C : WorkflowContext> {
    fun evaluate(from: S, to: S, context: C): GuardResult
}