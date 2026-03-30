package dev.heringer.builder

import dev.heringer.core.transition.Transition
import dev.heringer.core.workflow.WorkflowContext
import dev.heringer.guard.Guard
import dev.heringer.hook.Hook
import kotlin.reflect.KClass

class TransitionBuilder<S : Enum<S>, A : Enum<A>, C : WorkflowContext>(
    private val action: A,
    private val from: S,
    private val to: S,
    private val contextType: KClass<C>
) {
    private val guards = mutableListOf<Guard<S, C>>()
    private val preHooks = mutableListOf<Hook<S, A, C>>()
    private val postHooks = mutableListOf<Hook<S, A, C>>()
    private val excludedPreHooksIds = mutableListOf<String>()
    private val excludedPostHooksIds = mutableListOf<String>()

    fun guard(guard: Guard<S, C>) {
        guards.add(guard)
    }

    fun preHook(hook: Hook<S, A, C>) {
        preHooks.add(hook)
    }

    fun postHook(hook: Hook<S, A, C>) {
        postHooks.add(hook)
    }

    fun excludedPreHooksIds(id: String) {
        excludedPreHooksIds.add(id)
    }

    fun excludedPostHooksIds(id: String) {
        excludedPostHooksIds.add(id)
    }

    fun build(): Transition<S, A, C> {
        return Transition(
            action = action,
            from = from,
            to = to,
            contextType = contextType,
            guards = guards.toList(),
            preHooks = preHooks.toList(),
            postHooks = postHooks.toList(),
            excludedPreHooksIds = excludedPreHooksIds.toSet(),
            excludedPostHooksIds = excludedPostHooksIds.toSet()
        )
    }
}
