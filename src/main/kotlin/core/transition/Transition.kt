package dev.heringer.core.transition

import dev.heringer.core.workflow.WorkflowContext
import dev.heringer.guard.Guard
import dev.heringer.hook.Hook
import kotlin.reflect.KClass

class Transition<S : Enum<S>, A : Enum<A>, C : WorkflowContext>(
    val action: A,
    val from: S,
    val to: S,
    val contextType: KClass<C>,
    val guards: List<Guard<S, C>>,
    val preHooks: List<Hook<S, A, C>>,
    val postHooks: List<Hook<S, A, C>>,
    val excludedPreHooksIds: Set<String>,
    val excludedPostHooksIds: Set<String>,
) {
}
