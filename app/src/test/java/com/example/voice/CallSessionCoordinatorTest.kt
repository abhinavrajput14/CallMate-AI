package com.example.voice

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallSessionCoordinatorTest {

    @After
    fun tearDown() {
        CallSessionCoordinator.markCallEnded(-1L)
    }

    @Test
    fun answeredCallInvalidatesInFlightRingTokenAndBlocksNewRinging() {
        val token = CallSessionCoordinator.beginIncomingRing(reminderId = 42L)
        assertNotNull(token)
        assertTrue(CallSessionCoordinator.isRingGenerationValid(token!!, 42L))

        // User answers the call
        CallSessionCoordinator.markCallAnswered(42L)

        // Any in-flight service work from before answer must now abort
        assertFalse(CallSessionCoordinator.isRingGenerationValid(token, 42L))
        assertTrue(CallSessionCoordinator.isAnyCallActive())
        assertTrue(CallSessionCoordinator.isReminderActive(42L))

        // Subsequent alarm for same or different reminder cannot start ringing over active call
        assertNull(CallSessionCoordinator.beginIncomingRing(42L))
        assertNull(CallSessionCoordinator.beginIncomingRing(99L))

        // Ending the call allows future calls to ring again
        CallSessionCoordinator.markCallEnded(42L)
        assertFalse(CallSessionCoordinator.isAnyCallActive())
        assertNotNull(CallSessionCoordinator.beginIncomingRing(99L))
    }

    @Test
    fun stopRingInvalidatesPreviousTokenEvenBeforeAnswer() {
        val token1 = CallSessionCoordinator.beginIncomingRing(reminderId = 10L)
        assertNotNull(token1)

        CallSessionCoordinator.markRingStopped(10L)
        assertFalse(CallSessionCoordinator.isRingGenerationValid(token1!!, 10L))
    }
}
