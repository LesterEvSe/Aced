package app.aced.core.practice

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/** Starts a call that may wait. The function in the result gives its value or throws its exception. */
internal fun <T> start(block: suspend () -> T): () -> T {
    var result: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })

    return { checkNotNull(result) { "The call is still waiting" }.getOrThrow() }
}

/** For calls that never wait for something from outside. */
internal fun <T> await(block: suspend () -> T): T = start(block)()
