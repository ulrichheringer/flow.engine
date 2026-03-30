package dev.heringer.result

sealed interface TransitionResult<S : Enum<S>, A : Enum<A>> {
    data class Success<S : Enum<S>, A : Enum<A>>(
        val action: A,
        val from: S,
        val to: S
    ) : TransitionResult<S, A>

    data class TransitionNotFound<S : Enum<S>, A : Enum<A>>(
        val currentStatus: S,
        val action: A
    ) : TransitionResult<S, A>

    data class InvalidContext<S : Enum<S>, A : Enum<A>>(
        val action: A,
        val expectedContext: String,
        val receivedContext: String
    ) : TransitionResult<S, A>

    data class GuardRejected<S : Enum<S>, A : Enum<A>>(
        val action: A,
        val from: S,
        val to: S,
        val reason: String
    ) : TransitionResult<S, A>
}
