package com.bikemanager.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CurrentUsageTest {
    private fun done(value: Float) = Maintenance(name = "done", value = value, isDone = true, bikeId = "b")
    private fun todo() = Maintenance(name = "todo", bikeId = "b")

    @Test
    fun `is the highest value of the done maintenances`() {
        assertEquals(12_000f, listOf(done(8_000f), done(12_000f), done(10_000f)).currentUsage())
    }

    @Test
    fun `ignores maintenances to do`() {
        assertEquals(500f, listOf(done(500f), todo()).currentUsage())
    }

    @Test
    fun `is zero without done maintenance, never -1`() {
        assertEquals(0f, listOf(todo(), todo()).currentUsage())
        assertEquals(0f, emptyList<Maintenance>().currentUsage())
    }
}
