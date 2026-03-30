package dev.heringer.core.workflow

import dev.heringer.core.transition.Transition
import dev.heringer.core.transition.TransitionExecution
import dev.heringer.hook.Hook
import dev.heringer.result.GuardResult
import dev.heringer.result.TransitionResult

class Workflow<S : Enum<S>, A : Enum<A>>(
    val name: String,
    private val transitions: List<Transition<S, A, out WorkflowContext>>,
    private val defaultPreHooks: List<Hook<S, A, out WorkflowContext>> = emptyList(),
    private val defaultPostHooks: List<Hook<S, A, out WorkflowContext>> = emptyList(),
) {
    init {
        require(name.isNotBlank()) {
            "Workflow name must not be blank."
        }

        val duplicateTransitions = transitions
            .groupBy { it.action to it.from }
            .filterValues { it.size > 1 }

        require(duplicateTransitions.isEmpty()) {
            "Workflow '$name' contains duplicate transitions for the same action and source status."
        }
    }

    fun execute(
        currentStatus: S,
        action: A,
        context: WorkflowContext
    ): TransitionResult<S, A> {
        val transition = transitions.firstOrNull {
            it.action == action && it.from == currentStatus
        } ?: return TransitionResult.TransitionNotFound(
            currentStatus = currentStatus,
            action = action
        )

        return executeTypedTransition(transition, context)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <C : WorkflowContext> executeTypedTransition(
        transition: Transition<S, A, C>,
        context: WorkflowContext
    ): TransitionResult<S, A> {

        if (!transition.contextType.isInstance(context)) {
            return TransitionResult.InvalidContext(
                action = transition.action,
                expectedContext = transition.contextType.simpleName ?: "unknown",
                receivedContext = context::class.simpleName ?: "unknown"
            )
        }

        val typedContext = context as C

        val guardResult = executeGuards(transition, typedContext)
        if (guardResult is TransitionResult.GuardRejected) {
            return guardResult
        }

        val execution = TransitionExecution(
            action = transition.action,
            from = transition.from,
            to = transition.to,
            context = typedContext
        )

        executePreHooks(transition, execution)

        executePostHooks(transition, execution)

        return TransitionResult.Success(
            action = transition.action,
            from = transition.from,
            to = transition.to
        )
    }

    private fun <C : WorkflowContext> executeGuards(
        transition: Transition<S, A, C>,
        context: C
    ): TransitionResult<S, A>? {

        for (guard in transition.guards) {
            when (val result = guard.evaluate(transition.from, transition.to, context)) {
                is GuardResult.Allowed -> continue
                is GuardResult.Rejected -> {
                    return TransitionResult.GuardRejected(
                        action = transition.action,
                        from = transition.from,
                        to = transition.to,
                        reason = result.reason
                    )
                }
            }
        }

        return null
    }

    @Suppress("UNCHECKED_CAST")
    private fun <C : WorkflowContext> executePreHooks(
        transition: Transition<S, A, C>,
        execution: TransitionExecution<S, A, C>
    ) {
        val hooks = buildPreHooks(transition)

        hooks.forEach {
            (it as Hook<S, A, C>).execute(execution)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <C : WorkflowContext> executePostHooks(
        transition: Transition<S, A, C>,
        execution: TransitionExecution<S, A, C>
    ) {
        val hooks = buildPostHooks(transition)

        hooks.forEach {
            (it as Hook<S, A, C>).execute(execution)
        }
    }

    private fun <C : WorkflowContext> buildPreHooks(
        transition: Transition<S, A, C>
    ): List<Hook<S, A, out WorkflowContext>> {
        val defaults = defaultPreHooks
            .filter { it.id !in transition.excludedPreHooksIds }
        return defaults + transition.preHooks
    }

    private fun <C : WorkflowContext> buildPostHooks(
        transition: Transition<S, A, C>
    ): List<Hook<S, A, out WorkflowContext>> {
        val defaults = defaultPostHooks
            .filter { it.id !in transition.excludedPostHooksIds }
        return defaults + transition.postHooks
    }

}
