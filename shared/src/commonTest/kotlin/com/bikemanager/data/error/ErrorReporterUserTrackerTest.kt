package com.bikemanager.data.error

import com.bikemanager.fake.FakeErrorReporter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ErrorReporterUserTrackerTest {
    @Test
    fun `follows sign-in, sign-out and a restored session`() = runTest {
        val uids = MutableStateFlow<String?>("restored-uid")
        val reporter = FakeErrorReporter()
        ErrorReporterUserTracker(uids, reporter, backgroundScope + UnconfinedTestDispatcher(testScheduler))

        assertEquals("restored-uid", reporter.userId)
        uids.value = null
        assertEquals("", reporter.userId)
        uids.value = "apple-uid"
        assertEquals("apple-uid", reporter.userId)
    }
}
