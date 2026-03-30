package dev.heringer.workflow

import dev.heringer.builder.TransitionBuilder
import dev.heringer.core.workflow.WorkflowContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TransitionBuilderTest {

    @Test
    fun `build creates immutable transition snapshot`() {
        val builder = TransitionBuilder<TestStatus, TestAction, ApproveContext>(
            action = TestAction.APPROVE,
            from = TestStatus.CREATED,
            to = TestStatus.APPROVED,
            contextType = ApproveContext::class
        )

        builder.excludedPreHooksIds("default-pre")
        builder.excludedPostHooksIds("default-post")

        val transition = builder.build()

        assertEquals(TestAction.APPROVE, transition.action)
        assertEquals(TestStatus.CREATED, transition.from)
        assertEquals(TestStatus.APPROVED, transition.to)
        assertEquals(ApproveContext::class, transition.contextType)
        assertTrue(transition.guards.isEmpty())
        assertTrue(transition.preHooks.isEmpty())
        assertTrue(transition.postHooks.isEmpty())
        assertEquals(setOf("default-pre"), transition.excludedPreHooksIds)
        assertEquals(setOf("default-post"), transition.excludedPostHooksIds)
    }

    private enum class TestStatus {
        CREATED,
        APPROVED
    }

    private enum class TestAction {
        APPROVE
    }

    private data class ApproveContext(val value: Int) : WorkflowContext
}
