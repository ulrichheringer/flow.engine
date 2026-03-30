package dev.heringer.builder

import dev.heringer.core.transition.Transition
import dev.heringer.core.workflow.Workflow
import dev.heringer.core.workflow.WorkflowContext
import dev.heringer.hook.Hook

class WorkflowBuilder<S : Enum<S>, A : Enum<A>>(
    private val name: String
) {
    @PublishedApi
    internal val transitions = mutableListOf<Transition<S, A, out WorkflowContext>>()

    @PublishedApi
    internal val defaultPreHooks = mutableListOf<Hook<S, A, out WorkflowContext>>()

    @PublishedApi
    internal val defaultPostHooks = mutableListOf<Hook<S, A, out WorkflowContext>>()

    fun <C : WorkflowContext> defaultPreHook(hook: Hook<S, A, C>) {
        defaultPreHooks.add(hook)
    }

    fun <C : WorkflowContext> defaultPostHook(hook: Hook<S, A, C>) {
        defaultPostHooks.add(hook)
    }

    inline fun <reified C : WorkflowContext> transition(
        action: A,
        from: S,
        to: S,
        noinline block: TransitionBuilder<S, A, C>.() -> Unit = {}
    ) {
        val builder = TransitionBuilder<S, A, C>(action, from, to, C::class)
        builder.block()
        transitions.add(builder.build())
    }

    fun build(): Workflow<S, A> {
        return Workflow(
            name = name,
            transitions = transitions,
            defaultPreHooks = defaultPreHooks,
            defaultPostHooks = defaultPostHooks,
        )
    }
}

fun <S : Enum<S>, A : Enum<A>> workflow(
    name: String,
    block: WorkflowBuilder<S, A>.() -> Unit
): Workflow<S, A> {
    val builder = WorkflowBuilder<S, A>(name)
    builder.block()
    return builder.build()
}
