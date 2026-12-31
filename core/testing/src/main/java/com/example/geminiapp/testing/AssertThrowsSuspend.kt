package com.example.geminiapp.testing

/** [block] が [T] を投げることを確認し、その例外を返す。 */
suspend inline fun <reified T : Throwable> assertThrowsSuspend(block: suspend () -> Unit): T {
    val thrown = try {
        block()
        null
    } catch (e: Throwable) {
        e
    }
    return thrown as? T
        ?: throw AssertionError("Expected ${T::class.simpleName} but was $thrown", thrown)
}
