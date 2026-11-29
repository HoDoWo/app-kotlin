package com.hodowo.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The AR screen must stop calling the AI while its dynamic quota is exhausted. */
class ArRateLimitTest {

    private fun guidedViewModel(): ArGuideViewModel = ArGuideViewModel().apply {
        onPermissionResult(granted = true)
        start(
            steps = listOf(
                ManualStep(1, "Open", "", StepPin(0.2f, 0.2f)),
                ManualStep(2, "Unplug", "", StepPin(0.8f, 0.8f))
            ),
            autoAlignAvailable = true
        )
        // start() resets tracking: the camera starts tracking only when ARCore says so.
        onCameraTracking(true)
        onTrackingIssue(ArTrackingIssue.NONE)
    }

    @Test
    fun scanRateLimitIsShownAndClearedWhenTheWindowOpens() {
        val vm = guidedViewModel().apply { start(scanAvailable = true) }
        vm.onCameraTracking(true)
        val retryAt = System.currentTimeMillis() + 120_000L

        vm.onScanStarted()
        vm.onScanRateLimited(retryAt)

        assertEquals(ScanStatus.RATE_LIMITED, vm.state.value.scanStatus)
        assertEquals(retryAt, vm.state.value.rateLimitedUntilMillis)
        assertEquals(listOf(ArLine(ArText.SCAN_RATE_LIMITED)), vm.state.value.message)
        assertFalse(vm.state.value.canScan)

        vm.clearRateLimit()

        assertEquals(ScanStatus.IDLE, vm.state.value.scanStatus)
        assertEquals(null, vm.state.value.rateLimitedUntilMillis)
        assertTrue(vm.state.value.canScan)
    }

    @Test
    fun autoAlignRateLimitIsShownAndBlocksAnotherSearch() {
        val vm = guidedViewModel()
        val retryAt = System.currentTimeMillis() + 120_000L

        vm.onAutoAlignStarted()
        vm.onAutoAlignRateLimited(retryAt)

        assertFalse(vm.state.value.searching)
        assertEquals(AutoAlignResult.RATE_LIMITED, vm.state.value.autoResult)
        assertTrue(vm.state.value.message.any { it.text == ArText.AUTO_RATE_LIMITED })
        assertFalse(vm.state.value.canAutoAlign)

        vm.clearRateLimit()

        assertEquals(null, vm.state.value.autoResult)
        assertTrue(vm.state.value.canAutoAlign)
    }

    @Test
    fun resetKeepsTheDeadlineSoTheUserCannotSidestepTheLimit() {
        val vm = guidedViewModel()
        val retryAt = System.currentTimeMillis() + 120_000L
        vm.onScanRateLimited(retryAt)

        vm.resetSession()

        assertEquals(retryAt, vm.state.value.rateLimitedUntilMillis)
        assertEquals(ScanStatus.RATE_LIMITED, vm.state.value.scanStatus)
    }
}
