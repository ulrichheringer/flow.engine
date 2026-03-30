package dev.heringer.core.transition

import dev.heringer.core.workflow.WorkflowContext

data class TransitionExecution<S : Enum<S>, A : Enum<A>, C : WorkflowContext>(
    val action: A,
    val from: S,
    val to: S,
    val context: C
)
