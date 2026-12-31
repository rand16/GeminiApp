package com.example.geminiapp.testing

import android.util.Log
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** JVM では動かない android.util.Log を差し替える。 */
class MockAndroidLogRule : TestWatcher() {
    override fun starting(description: Description) {
        mockkStatic(Log::class)
        every { Log.w(any(), any<String>(), any()) } returns 0
    }

    override fun finished(description: Description) = unmockkStatic(Log::class)
}
