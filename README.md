# flow.engine

`flow.engine` is a small Kotlin workflow library focused on type-safe transitions driven by enum states and enum actions.

## Usage

```kotlin
enum class OrderStatus {
    CREATED,
    APPROVED
}

enum class OrderAction {
    APPROVE
}

data class ApproveContext(val userId: Long) : WorkflowContext

val workflow = workflow<OrderStatus, OrderAction>("order-workflow") {
    transition<ApproveContext>(
        action = OrderAction.APPROVE,
        from = OrderStatus.CREATED,
        to = OrderStatus.APPROVED
    ) {
        // guards and hooks
    }
}

val result = workflow.execute(
    currentStatus = OrderStatus.CREATED,
    action = OrderAction.APPROVE,
    context = ApproveContext(userId = 1)
)
```

## Publishing

GitHub Packages publishing is configured through Gradle `maven-publish`.

Use either Gradle properties:

```properties
githubPackagesOwner=<owner>
githubPackagesRepo=<repo>
gpr.user=<github-user>
gpr.key=<github-token>
```

Or environment variables:

- `GITHUB_REPOSITORY_OWNER`
- `GITHUB_REPOSITORY`
- `GITHUB_ACTOR`
- `GITHUB_TOKEN`

Then publish with:

```bash
./gradlew publish
```
