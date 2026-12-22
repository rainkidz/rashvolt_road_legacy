package com.example.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SerializedTaskQueueTest {
    @Test
    fun tasks_run_in_enqueue_order_one_at_a_time() = runTest {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val queue = SerializedTaskQueue(scope)
        val events = mutableListOf<String>()
        var active = 0
        var maxActive = 0

        queue.enqueue {
            active++
            maxActive = maxOf(maxActive, active)
            delay(50)
            events += "first"
            active--
        }
        queue.enqueue {
            active++
            maxActive = maxOf(maxActive, active)
            events += "second"
            active--
        }
        advanceUntilIdle()

        assertEquals(listOf("first", "second"), events)
        assertEquals(1, maxActive)
        scope.cancel()
    }

    @Test
    fun failed_task_is_reported_and_queue_keeps_running() = runTest {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val errors = mutableListOf<String>()
        val queue = SerializedTaskQueue(scope) { errors += it.message ?: "unknown" }
        val events = mutableListOf<String>()

        queue.enqueue { error("boom") }
        queue.enqueue { events += "after" }
        advanceUntilIdle()

        assertEquals(listOf("boom"), errors)
        assertEquals(listOf("after"), events)
        scope.cancel()
    }
}
