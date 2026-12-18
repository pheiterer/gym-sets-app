package com.example.wearostrainingmanagement.data.workout

import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutStatusRepositoryTest {

    private class FakeStore(
        var status: WorkoutStatus = WorkoutStatus.Idle,
        var block: LastBlock? = null,
    ) : WorkoutStatusStore {
        override fun loadStatus() = status
        override fun saveStatus(status: WorkoutStatus) { this.status = status }
        override fun loadLastBlock() = block
        override fun saveLastBlock(block: LastBlock) { this.block = block }
    }

    private val resting = WorkoutStatus.Resting(1, 3, 60_000L, null, null, 60_000L)

    @Test
    fun `publishing saves the status and asks for a redraw once per change`() {
        val store = FakeStore()
        var redraws = 0
        val repository = WorkoutStatusRepository(store) { redraws++ }

        repository.publish(resting)
        repository.publish(resting)

        assertEquals(resting, store.status)
        assertEquals(resting, repository.status.value)
        assertEquals(1, redraws)
    }

    @Test
    fun `the last block is saved and redrawn`() {
        val store = FakeStore()
        var redraws = 0
        val repository = WorkoutStatusRepository(store) { redraws++ }
        val block = LastBlock(3, 60_000L, MuscleTargets(MuscleGroup.BACK))

        repository.saveLastBlock(block)

        assertEquals(block, store.block)
        assertEquals(block, repository.lastBlock.value)
        assertEquals(1, redraws)
    }

    @Test
    fun `a rest left by a dead process is dropped, a completed block is kept`() {
        val repository = WorkoutStatusRepository(FakeStore(status = resting))
        repository.dropRestFromDeadProcess()
        assertEquals(WorkoutStatus.Idle, repository.status.value)

        val completed = WorkoutStatus.Completed(null, 3, 5L)
        val other = WorkoutStatusRepository(FakeStore(status = completed))
        other.dropRestFromDeadProcess()
        assertEquals(completed, other.status.value)
    }

    @Test
    fun `targets survive encoding, unknown muscles are dropped`() {
        val targets = MuscleTargets(MuscleGroup.CHEST, setOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS))
        val encoded = SharedPrefsWorkoutStatusStore.encodeTargets(targets)
        assertEquals(targets, SharedPrefsWorkoutStatusStore.decodeTargets(encoded))
        assertEquals("", SharedPrefsWorkoutStatusStore.encodeTargets(null))
        assertNull(SharedPrefsWorkoutStatusStore.decodeTargets(""))
        assertNull(SharedPrefsWorkoutStatusStore.decodeTargets("NECK|"))
        assertEquals(
            MuscleTargets(MuscleGroup.BACK),
            SharedPrefsWorkoutStatusStore.decodeTargets("BACK|NECK"),
        )
    }
}
