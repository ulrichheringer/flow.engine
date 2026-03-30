package dev.heringer.hook

import dev.heringer.core.transition.TransitionExecution
import dev.heringer.core.workflow.WorkflowContext

interface Hook<S : Enum<S>, A : Enum<A>, C : WorkflowContext> {
    val id: String
    fun execute(execution: TransitionExecution<S, A, C>)
}
