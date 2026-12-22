package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ActiveRacePauseTest {
    @get:Rule
    val compose = createComposeRule()

    private class FakeLifecycleOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private class FakeWindowInfo(initialFocus: Boolean) : WindowInfo {
        var focused by mutableStateOf(initialFocus)
        override val isWindowFocused: Boolean get() = focused
    }

    @Test
    fun lifecycle_pause_requests_pause() {
        val owner = FakeLifecycleOwner().apply { registry.currentState = Lifecycle.State.RESUMED }
        val windowInfo = FakeWindowInfo(true)
        var pauseRequests = 0

        compose.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides owner,
                LocalWindowInfo provides windowInfo
            ) {
                AutoPauseOnWindowLeave { pauseRequests++ }
            }
        }

        compose.runOnIdle { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE) }

        assertEquals(1, pauseRequests)
    }

    @Test
    fun window_focus_loss_requests_pause_after_initial_focus() {
        val windowInfo = FakeWindowInfo(true)
        var pauseRequests = 0

        compose.setContent {
            CompositionLocalProvider(LocalWindowInfo provides windowInfo) {
                AutoPauseOnWindowLeave { pauseRequests++ }
            }
        }
        compose.waitForIdle()

        windowInfo.focused = false
        compose.waitForIdle()

        assertEquals(1, pauseRequests)
    }

    @Test
    fun initially_unfocused_window_does_not_pause_until_focus_was_held() {
        val windowInfo = FakeWindowInfo(false)
        var pauseRequests = 0

        compose.setContent {
            CompositionLocalProvider(LocalWindowInfo provides windowInfo) {
                AutoPauseOnWindowLeave { pauseRequests++ }
            }
        }
        compose.waitForIdle()
        assertEquals(0, pauseRequests)

        windowInfo.focused = true
        compose.waitForIdle()
        windowInfo.focused = false
        compose.waitForIdle()

        assertEquals(1, pauseRequests)
    }
}
