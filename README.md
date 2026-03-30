# flow.engine

`flow.engine` is a small Kotlin library for building type-safe workflows with enum-based states and enum-based actions.

Instead of identifying transitions by arbitrary strings, the API uses compile-time types for both status and action. That makes workflows easier to refactor, safer to evolve, and simpler to validate.

## Core Idea

A workflow is defined by:

- a status enum, representing where an entity currently is
- an action enum, representing what the caller wants to do
- one or more transitions, each describing `from -> to`
- an optional typed context object passed at execution time
- optional guards and hooks

`flow.engine` resolves a transition by the pair `(currentStatus, action)`.

## Main Types

### `Workflow<S, A>`

The central object that holds all transitions and default hooks.

Use it to:

- declare a workflow name
- register transitions
- execute transitions with `currentStatus`, `action`, and `context`

### `Transition<S, A, C>`

Represents a single allowed move in the workflow.

Each transition contains:

- `action`: the enum action that triggers it
- `from`: the source status
- `to`: the target status
- `contextType`: the expected context type
- `guards`: validations that can block execution
- `preHooks` and `postHooks`: callbacks around execution

### `WorkflowContext`

Marker interface for typed transition payloads.

Each transition declares the specific context class it expects, such as:

```kotlin
data class ApproveOrderContext(
    val approvedBy: Long,
    val amount: BigDecimal
) : WorkflowContext
```

### `Guard<S, C>`

A guard decides whether a transition may proceed.

It receives:

- source status
- target status
- typed context

It returns either:

- `GuardResult.Allowed`
- `GuardResult.Rejected(reason)`

### `Hook<S, A, C>`

A hook runs around a successful transition execution.

- `preHook` runs before post hooks
- `postHook` runs after pre hooks
- default hooks can be registered at workflow level
- a transition may exclude default hooks by id

Hooks receive a `TransitionExecution<S, A, C>` object with:

- the action
- source status
- target status
- typed context

### `TransitionResult<S, A>`

Execution returns one of:

- `Success`
- `TransitionNotFound`
- `InvalidContext`
- `GuardRejected`

## Defining a Workflow

```kotlin
enum class OrderStatus {
    CREATED,
    APPROVED,
    REJECTED
}

enum class OrderAction {
    APPROVE,
    REJECT
}

data class ApproveContext(
    val approvedBy: Long,
    val amount: Long
) : WorkflowContext

class MinimumAmountGuard : Guard<OrderStatus, ApproveContext> {
    override fun evaluate(
        from: OrderStatus,
        to: OrderStatus,
        context: ApproveContext
    ): GuardResult {
        return if (context.amount >= 10) {
            GuardResult.Allowed
        } else {
            GuardResult.Rejected("Amount must be at least 10.")
        }
    }
}

class AuditHook : Hook<OrderStatus, OrderAction, ApproveContext> {
    override val id: String = "audit"

    override fun execute(
        execution: TransitionExecution<OrderStatus, OrderAction, ApproveContext>
    ) {
        println(
            "action=${execution.action}, from=${execution.from}, to=${execution.to}"
        )
    }
}

val workflow = workflow<OrderStatus, OrderAction>("order-workflow") {
    transition<ApproveContext>(
        action = OrderAction.APPROVE,
        from = OrderStatus.CREATED,
        to = OrderStatus.APPROVED
    ) {
        guard(MinimumAmountGuard())
        postHook(AuditHook())
    }
}
```

## Executing a Transition

```kotlin
val result = workflow.execute(
    currentStatus = OrderStatus.CREATED,
    action = OrderAction.APPROVE,
    context = ApproveContext(
        approvedBy = 1,
        amount = 42
    )
)
```

Typical handling:

```kotlin
when (result) {
    is TransitionResult.Success -> println("Moved to ${result.to}")
    is TransitionResult.TransitionNotFound -> println("Action not available")
    is TransitionResult.InvalidContext -> println("Wrong context type")
    is TransitionResult.GuardRejected -> println(result.reason)
}
```

## Default Hooks

Default hooks are useful for cross-cutting behavior such as audit logs, metrics, tracing, or notifications.

```kotlin
val workflow = workflow<OrderStatus, OrderAction>("order-workflow") {
    defaultPostHook(AuditHook())

    transition<ApproveContext>(
        action = OrderAction.APPROVE,
        from = OrderStatus.CREATED,
        to = OrderStatus.APPROVED
    )
}
```

If a specific transition should not run a default hook, exclude it by id:

```kotlin
transition<ApproveContext>(
    action = OrderAction.APPROVE,
    from = OrderStatus.CREATED,
    to = OrderStatus.APPROVED
) {
    excludedPostHooksIds("audit")
}
```

## Validation Rules

The library currently enforces:

- workflow name must not be blank
- a workflow cannot contain duplicate transitions for the same `(action, from)` pair
- execution context must match the transition context type

## Installation

After publication to Maven Central, consumers can add the package with:

```kotlin
implementation("lat.heringer:flow.engine:<version>")
```

Using Gradle:

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("lat.heringer:flow.engine:<version>")
}
```

## Testing

Run the test suite with:

```bash
./gradlew test
```

The current tests cover workflow execution, invalid contexts, guard rejection, hook behavior, builder output, and duplicate transition validation.

## Release Notes

For Maven Central publication, configure these values in `~/.gradle/gradle.properties`:

- `signingKey`: the armored private key content
- `signingKeyFile`: a path to the armored private key file
- `signingPublicKeyFile`: optional path to the armored public key file

Along with:

- `signingPassword`
- `centralUsername`
- `centralPassword`

Using `signingKeyFile` is usually the simplest local setup because it avoids newline escaping in `gradle.properties`.

Example:

```properties
centralUsername=<central-portal-token-user>
centralPassword=<central-portal-token-password>
signingKeyFile=/Users/heringer/.keys/flow-engine-private.asc
signingPublicKeyFile=/Users/heringer/.keys/flow-engine-public.asc
signingPassword=<pgp-passphrase>
```

Release flow:

```bash
./gradlew jreleaserConfig
./gradlew releaseToMavenCentral
```

`publish` stages artifacts in `build/staging-deploy`, and `jreleaserDeploy` uploads them to Maven Central through the Central Publisher Portal.
