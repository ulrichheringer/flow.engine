package dev.heringer.workflow

import dev.heringer.builder.workflow
import dev.heringer.core.transition.TransitionExecution
import dev.heringer.core.workflow.Workflow
import dev.heringer.core.workflow.WorkflowContext
import dev.heringer.guard.Guard
import dev.heringer.hook.Hook
import dev.heringer.result.GuardResult
import dev.heringer.result.TransitionResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WorkflowExecutionTest {

    @Test
    fun `executes matching transition and returns success`() {
        val events = mutableListOf<String>()
        val workflow = workflow<TestStatus, TestAction>("order-workflow") {
            defaultPreHook(RecordingHook("default-pre", events))
            defaultPostHook(RecordingHook("default-post", events))

            transition<ApproveContext>(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED
            ) {
                preHook(RecordingHook("transition-pre", events))
                postHook(RecordingHook("transition-post", events))
            }
        }

        val result = workflow.execute(
            currentStatus = TestStatus.CREATED,
            action = TestAction.APPROVE,
            context = ApproveContext(amount = 100)
        )

        assertEquals(
            TransitionResult.Success(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED
            ),
            result
        )
        assertEquals(
            listOf("default-pre", "transition-pre", "default-post", "transition-post"),
            events
        )
    }

    @Test
    fun `returns transition not found when action does not exist for current status`() {
        val workflow = workflow<TestStatus, TestAction>("order-workflow") {
            transition<ApproveContext>(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED
            )
        }

        val result = workflow.execute(
            currentStatus = TestStatus.APPROVED,
            action = TestAction.APPROVE,
            context = ApproveContext(amount = 100)
        )

        assertEquals(
            TransitionResult.TransitionNotFound(
                currentStatus = TestStatus.APPROVED,
                action = TestAction.APPROVE
            ),
            result
        )
    }

    @Test
    fun `matches transitions by action and current status`() {
        val workflow = workflow<TestStatus, TestAction>("order-workflow") {
            transition<ApproveContext>(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED
            )
            transition<ApproveContext>(
                action = TestAction.APPROVE,
                from = TestStatus.REVIEW,
                to = TestStatus.APPROVED
            )
        }

        val result = workflow.execute(
            currentStatus = TestStatus.REVIEW,
            action = TestAction.APPROVE,
            context = ApproveContext(amount = 100)
        )

        assertEquals(
            TransitionResult.Success(
                action = TestAction.APPROVE,
                from = TestStatus.REVIEW,
                to = TestStatus.APPROVED
            ),
            result
        )
    }

    @Test
    fun `returns invalid context when provided context does not match transition type`() {
        val workflow = workflow<TestStatus, TestAction>("order-workflow") {
            transition<ApproveContext>(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED
            )
        }

        val result = workflow.execute(
            currentStatus = TestStatus.CREATED,
            action = TestAction.APPROVE,
            context = RejectContext(reason = "missing docs")
        )

        assertEquals(
            TransitionResult.InvalidContext(
                action = TestAction.APPROVE,
                expectedContext = "ApproveContext",
                receivedContext = "RejectContext"
            ),
            result
        )
    }

    @Test
    fun `returns guard rejected and skips hooks`() {
        val events = mutableListOf<String>()
        val workflow = workflow<TestStatus, TestAction>("order-workflow") {
            defaultPreHook(RecordingHook("default-pre", events))

            transition<ApproveContext>(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED
            ) {
                guard(MinimumAmountGuard(minimum = 10))
                postHook(RecordingHook("transition-post", events))
            }
        }

        val result = workflow.execute(
            currentStatus = TestStatus.CREATED,
            action = TestAction.APPROVE,
            context = ApproveContext(amount = 5)
        )

        assertEquals(
            TransitionResult.GuardRejected(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED,
                reason = "Amount must be at least 10."
            ),
            result
        )
        assertEquals(emptyList(), events)
    }

    @Test
    fun `excludes default hooks by id`() {
        val events = mutableListOf<String>()
        val workflow = workflow<TestStatus, TestAction>("order-workflow") {
            defaultPreHook(RecordingHook("default-pre", events))
            defaultPostHook(RecordingHook("default-post", events))

            transition<ApproveContext>(
                action = TestAction.APPROVE,
                from = TestStatus.CREATED,
                to = TestStatus.APPROVED
            ) {
                excludedPreHooksIds("default-pre")
                excludedPostHooksIds("default-post")
                preHook(RecordingHook("transition-pre", events))
                postHook(RecordingHook("transition-post", events))
            }
        }

        workflow.execute(
            currentStatus = TestStatus.CREATED,
            action = TestAction.APPROVE,
            context = ApproveContext(amount = 100)
        )

        assertEquals(
            listOf("transition-pre", "transition-post"),
            events
        )
    }

    @Test
    fun `rejects duplicate action and source status pairs`() {
        assertFailsWith<IllegalArgumentException> {
            workflow<TestStatus, TestAction>("order-workflow") {
                transition<ApproveContext>(
                    action = TestAction.APPROVE,
                    from = TestStatus.CREATED,
                    to = TestStatus.REVIEW
                )
                transition<ApproveContext>(
                    action = TestAction.APPROVE,
                    from = TestStatus.CREATED,
                    to = TestStatus.APPROVED
                )
            }
        }
    }

    @Test
    fun `rejects blank workflow names`() {
        assertFailsWith<IllegalArgumentException> {
            Workflow<TestStatus, TestAction>(
                name = " ",
                transitions = emptyList()
            )
        }
    }

    private enum class TestStatus {
        CREATED,
        REVIEW,
        APPROVED
    }

    private enum class TestAction {
        APPROVE
    }

    private data class ApproveContext(val amount: Int) : WorkflowContext

    private data class RejectContext(val reason: String) : WorkflowContext

    private class MinimumAmountGuard(
        private val minimum: Int
    ) : Guard<TestStatus, ApproveContext> {

        override fun evaluate(
            from: TestStatus,
            to: TestStatus,
            context: ApproveContext
        ): GuardResult {
            return if (context.amount >= minimum) {
                GuardResult.Allowed
            } else {
                GuardResult.Rejected("Amount must be at least $minimum.")
            }
        }
    }

    private class RecordingHook(
        override val id: String,
        private val events: MutableList<String>
    ) : Hook<TestStatus, TestAction, ApproveContext> {

        override fun execute(execution: TransitionExecution<TestStatus, TestAction, ApproveContext>) {
            events += id
        }
    }
}
